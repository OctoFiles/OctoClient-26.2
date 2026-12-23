package dev.octoclient.network;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;

public final class CosmeticApi {
   private static final String DEFAULT_API_URL = "https://octoclient-api.octofiles.workers.dev";
   private static final String LEGACY_API_URL = "https://octoclient1.pythonanywhere.com";
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("octoclient_api.json");
   private static final Map<UUID, CosmeticLoadout> CACHE = new ConcurrentHashMap<>();
   private static final Map<UUID, Long> FETCHED_AT = new ConcurrentHashMap<>();
   private static final AtomicBoolean POLLING = new AtomicBoolean();
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).followRedirects(Redirect.NORMAL).build();
   private static boolean loaded;
   private static boolean enabled;
   private static String baseUrl = "";
   private static String token = "";
   private static int pollSeconds = 1;
   private static CosmeticLoadout lastPosted;
   private static long lastPostAt;
   private static long lastPollAt;
   private static long lastWarnAt;
   private static boolean ownRequested;
   private static volatile boolean ownPending;

   private CosmeticApi() {
   }

   public static CosmeticLoadout cached(UUID playerId) {
      return CACHE.get(playerId);
   }

   public static void reset() {
      CACHE.clear();
      FETCHED_AT.clear();
      lastPosted = null;
      lastPollAt = 0L;
      ownRequested = false;
      ownPending = false;
   }

   public static void tick(Minecraft client) {
      load();
      if (enabled && !baseUrl.isEmpty()) {
         if (client.player != null && client.level != null) {
            long now = System.currentTimeMillis();
            CosmeticLoadout local = CosmeticSyncClient.localLoadout();
            syncOwn(client, local);
            if (!ownPending && (!local.equals(lastPosted) || now - lastPostAt > 60000L)) {
               lastPosted = local;
               lastPostAt = now;
               post(client, local);
            }

            long interval = (long)Math.max(2, pollSeconds) * 1000L;
            if (now - lastPollAt >= interval) {
               lastPollAt = now;
               List<UUID> missing = new ArrayList<>();
               long staleAfter = Math.max(interval, 10000L);

               for (AbstractClientPlayer player : client.level.players()) {
                  UUID id = player.getUUID();
                  if (!id.equals(client.player.getUUID())) {
                     Long fetched = FETCHED_AT.get(id);
                     if (fetched == null || now - fetched > staleAfter) {
                        missing.add(id);
                     }
                  }
               }

               if (!missing.isEmpty()) {
                  fetch(missing);
               }
            }
         } else {
            lastPosted = null;
         }
      }
   }

   private static void post(Minecraft client, CosmeticLoadout loadout) {
      String playerId = client.player.getUUID().toString();
      JsonObject body = new JsonObject();
      body.addProperty("uuid", playerId);
      body.addProperty("name", client.player.getName().getString());
      String encoded = loadout.encodeShared();
      body.addProperty("loadout", encoded);
      Builder request = HttpRequest.newBuilder(URI.create(baseUrl + "/v1/loadouts"))
         .timeout(Duration.ofSeconds(8L))
         .header("Content-Type", "application/json")
         .header("User-Agent", "OctoClient/2.3")
         .POST(BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8));
      authorize(request);
      HTTP.sendAsync(request.build(), BodyHandlers.discarding()).whenComplete((response, error) -> {
         if (error != null) {
            warn("upload failed: " + error.getMessage());
         } else if (response.statusCode() / 100 != 2) {
            warn("upload rejected with HTTP " + response.statusCode());
         } else {
            System.out.println("[OctoClient] Cosmetics API: uploaded " + encoded + " for " + playerId);
         }
      });
   }

   private static void fetch(List<UUID> ids) {
      if (POLLING.compareAndSet(false, true)) {
         StringBuilder query = new StringBuilder();

         for (UUID id : ids) {
            query.append(query.isEmpty() ? "" : "&").append("uuid=").append(URLEncoder.encode(id.toString(), StandardCharsets.UTF_8));
         }

         HttpRequest request;
         try {
            Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + "/v1/loadouts?" + query)).timeout(Duration.ofSeconds(8L)).header("User-Agent", "OctoClient/2.3").GET();
            authorize(builder);
            request = builder.build();
         } catch (IllegalArgumentException var4) {
            POLLING.set(false);
            warn("invalid API url: " + baseUrl);
            return;
         }

         HTTP.sendAsync(request, BodyHandlers.ofString(StandardCharsets.UTF_8)).whenComplete((response, error) -> {
            POLLING.set(false);
            if (error != null) {
               warn("lookup failed: " + error.getMessage());
            } else if (response.statusCode() / 100 != 2) {
               warn("lookup rejected with HTTP " + response.statusCode());
            } else {
               apply(response.body(), ids);
            }
         });
      }
   }

   private static void apply(String body, List<UUID> requested) {
      Map<UUID, CosmeticLoadout> found = new LinkedHashMap<>();

      try {
         JsonObject root = JsonParser.parseString(body).getAsJsonObject();
         JsonObject loadouts = root.getAsJsonObject("loadouts");
         if (loadouts != null) {
            for (Entry<String, JsonElement> entry : loadouts.entrySet()) {
               UUID id;
               try {
                  id = UUID.fromString(entry.getKey());
               } catch (IllegalArgumentException var9) {
                  continue;
               }

               CosmeticLoadout loadout = CosmeticLoadout.decode(entry.getValue().getAsString());
               if (!loadout.isEmpty()) {
                  found.put(id, loadout);
               }
            }
         }
      } catch (RuntimeException var10) {
         warn("bad API response: " + var10.getMessage());
         return;
      }

      long now = System.currentTimeMillis();

      for (UUID idx : requested) {
         FETCHED_AT.put(idx, now);
         CosmeticLoadout loadout = found.get(idx);
         if (loadout == null) {
            CACHE.remove(idx);
         } else {
            CACHE.put(idx, loadout);
         }
      }

      if (!found.isEmpty()) {
         System.out.println("[OctoClient] Cosmetics API: fetched " + found.size() + " of " + requested.size() + " player loadout(s)");
      }
   }

   private static void syncOwn(Minecraft client, CosmeticLoadout local) {
      if (!ownRequested) {
         if (!local.isEmpty()) {
            ownRequested = true;
         } else {
            ownRequested = true;
            UUID playerId = client.player.getUUID();

            HttpRequest request;
            try {
               Builder builder = HttpRequest.newBuilder(
                     URI.create(baseUrl + "/v1/loadouts?uuid=" + URLEncoder.encode(playerId.toString(), StandardCharsets.UTF_8))
                  )
                  .timeout(Duration.ofSeconds(8L))
                  .header("User-Agent", "OctoClient/2.3")
                  .GET();
               authorize(builder);
               request = builder.build();
            } catch (IllegalArgumentException var5) {
               warn("invalid API url: " + baseUrl);
               return;
            }

            ownPending = true;
            HTTP.sendAsync(request, BodyHandlers.ofString(StandardCharsets.UTF_8)).whenComplete((response, error) -> {
               if (error == null && response != null) {
                  if (response.statusCode() / 100 != 2) {
                     warn("own loadout lookup rejected with HTTP " + response.statusCode());
                     ownPending = false;
                  } else {
                     applyOwn(response.body(), playerId, local);
                  }
               } else {
                  warn("own loadout lookup failed: " + (error == null ? "no response" : error.getMessage()));
                  ownPending = false;
               }
            });
         }
      }
   }

   private static void applyOwn(String body, UUID playerId, CosmeticLoadout requested) {
      CosmeticLoadout stored;
      try {
         JsonObject root = JsonParser.parseString(body).getAsJsonObject();
         JsonObject loadouts = root.getAsJsonObject("loadouts");
         JsonElement element = loadouts == null ? null : loadouts.get(playerId.toString());
         stored = element == null ? CosmeticLoadout.EMPTY : CosmeticLoadout.decode(element.getAsString());
      } catch (RuntimeException var7) {
         warn("bad own loadout response: " + var7.getMessage());
         ownPending = false;
         return;
      }

      if (stored.isEmpty()) {
         ownPending = false;
      } else {
         Minecraft.getInstance().execute(() -> {
            try {
               if (Minecraft.getInstance().player == null) {
                  return;
               }

               CosmeticLoadout current = CosmeticSyncClient.localLoadout();
               if (current.isEmpty() || current.equals(requested)) {
                  CosmeticRestore.apply(stored);
                  System.out.println("[OctoClient] Cosmetics API: re-equipped the stored loadout");
                  return;
               }
            } finally {
               ownPending = false;
            }
         });
      }
   }

   private static void authorize(Builder request) {
      if (!token.isEmpty()) {
         request.header("Authorization", "Bearer " + token);
      }
   }

   private static void warn(String message) {
      long now = System.currentTimeMillis();
      if (now - lastWarnAt >= 60000L) {
         lastWarnAt = now;
         System.err.println("[OctoClient] Cosmetics API: " + message);
      }
   }

   private static void load() {
      if (!loaded) {
         loaded = true;

         try {
            if (!Files.exists(CONFIG)) {
               JsonObject defaults = new JsonObject();
               defaults.addProperty("enabled", true);
               defaults.addProperty("url", "https://octoclient-api.octofiles.workers.dev");
               defaults.addProperty("pingUrl", "https://pingsystem.pythonanywhere.com");
               defaults.addProperty("token", "");
               defaults.addProperty("pollSeconds", 1);
               Files.createDirectories(CONFIG.getParent());
               Files.writeString(CONFIG, GSON.toJson(defaults));
               enabled = true;
               baseUrl = "https://octoclient-api.octofiles.workers.dev";
               System.out.println("[OctoClient] Cosmetics API: using default public relay " + baseUrl);
               return;
            }

            JsonObject root = (JsonObject)GSON.fromJson(Files.readString(CONFIG), JsonObject.class);
            enabled = !root.has("enabled") || root.get("enabled").getAsBoolean();
            baseUrl = normalize(root.has("url") ? root.get("url").getAsString() : "");
            token = root.has("token") ? root.get("token").getAsString().trim() : "";
            pollSeconds = root.has("pollSeconds") ? root.get("pollSeconds").getAsInt() : 1;
            if ("http://127.0.0.1:8765".equals(baseUrl) && token.isEmpty()) {
               baseUrl = "https://octoclient-api.octofiles.workers.dev";
               root.addProperty("url", "https://octoclient-api.octofiles.workers.dev");
               Files.writeString(CONFIG, GSON.toJson(root));
            }

            if ("https://octoclient1.pythonanywhere.com".equals(baseUrl) && token.isEmpty()) {
               baseUrl = "https://octoclient-api.octofiles.workers.dev";
               root.addProperty("url", "https://octoclient-api.octofiles.workers.dev");
               Files.writeString(CONFIG, GSON.toJson(root));
            }

            if (pollSeconds == 5) {
               pollSeconds = 1;
               root.addProperty("pollSeconds", 1);
               Files.writeString(CONFIG, GSON.toJson(root));
            }

            if (enabled) {
               System.out.println("[OctoClient] Cosmetics API: " + baseUrl + " (config: " + CONFIG.toAbsolutePath() + ")");
            }
         } catch (RuntimeException | IOException var1) {
            enabled = false;
            System.err.println("[OctoClient] Cosmetics API config unreadable: " + var1.getMessage());
         }
      }
   }

   private static String normalize(String url) {
      String value = url == null ? "" : url.trim();

      while (value.endsWith("/")) {
         value = value.substring(0, value.length() - 1);
      }

      return value;
   }
}
