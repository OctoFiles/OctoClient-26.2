package dev.octoclient.network;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.octoclient.module.hud.PingMarkers;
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
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

public final class PingApi {
   public static final String DEFAULT_PING_URL = "https://pingsystem.pythonanywhere.com";
   private static final Gson GSON = new Gson();
   private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("octoclient_api.json");
   private static final long POLL_OVERLAP_MS = 2000L;
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4L)).followRedirects(Redirect.NORMAL).build();
   private static final AtomicBoolean POLLING = new AtomicBoolean();
   private static boolean loaded;
   private static boolean enabled;
   private static String pingBase = "";
   private static volatile String relayBase = "";
   private static String fallbackBase = "";
   private static String token = "";
   private static int pollSeconds = 1;
   private static String lastDimension = "";
   private static long lastPollAt;
   private static long lastWarnAt;

   private PingApi() {
   }

   public static void tick(Minecraft client) {
      load();
      if (enabled && !relayBase.isEmpty() && client.player != null && client.level != null) {
         String dimension = dimension(client.level);
         if (!dimension.equals(lastDimension)) {
            lastDimension = dimension;
            lastPollAt = 0L;
            PingStore.clear();
         }

         long now = System.currentTimeMillis();
         if (now - lastPollAt >= (long)Math.max(1, pollSeconds) * 1000L) {
            lastPollAt = now;
            poll(client, dimension, now);
         }
      } else {
         lastDimension = "";
      }
   }

   public static void send(Ping ping) {
      load();
      if (enabled && !relayBase.isEmpty()) {
         JsonObject body = new JsonObject();
         body.addProperty("uuid", ping.uuid());
         body.addProperty("name", ping.name());
         body.addProperty("dimension", ping.dimension());
         body.addProperty("x", ping.x());
         body.addProperty("y", ping.y());
         body.addProperty("z", ping.z());
         body.addProperty("kind", ping.kind());
         body.addProperty("label", ping.label() == null ? "" : ping.label());
         body.addProperty("icon", ping.icon() == null ? "" : ping.icon());

         Builder request;
         try {
            request = HttpRequest.newBuilder(URI.create(relayBase + "/v1/pings"))
               .timeout(Duration.ofSeconds(6L))
               .header("Content-Type", "application/json")
               .POST(BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8));
         } catch (IllegalArgumentException var4) {
            warn("invalid ping url: " + relayBase);
            return;
         }

         authorize(request);
         HTTP.sendAsync(request.build(), BodyHandlers.discarding()).whenComplete((response, error) -> {
            if (error != null) {
               warn("ping upload failed: " + error.getMessage());
            } else if (response.statusCode() == 404) {
               fallBack("ping upload");
            } else if (response.statusCode() / 100 != 2) {
               warn("ping upload rejected with HTTP " + response.statusCode());
            }
         });
      }
   }

   public static String dimension(Level level) {
      return level.dimension().identifier().toString();
   }

   private static void poll(Minecraft client, String dimension, long now) {
      if (POLLING.compareAndSet(false, true)) {
         double since = (double)Math.max(0L, now - 2000L) / 1000.0;

         Builder builder;
         try {
            builder = HttpRequest.newBuilder(
                  URI.create(
                     relayBase
                        + "/v1/pings?dimension="
                        + URLEncoder.encode(dimension, StandardCharsets.UTF_8)
                        + "&since="
                        + String.format(Locale.ROOT, "%.3f", since)
                  )
               )
               .timeout(Duration.ofSeconds(6L))
               .GET();
         } catch (IllegalArgumentException var8) {
            POLLING.set(false);
            warn("invalid ping url: " + relayBase);
            return;
         }

         authorize(builder);
         String ownId = client.player.getUUID().toString();
         HTTP.sendAsync(builder.build(), BodyHandlers.ofString(StandardCharsets.UTF_8)).whenComplete((response, error) -> {
            POLLING.set(false);
            if (error != null) {
               warn("ping lookup failed: " + error.getMessage());
            } else if (response.statusCode() == 404) {
               fallBack("ping lookup");
            } else if (response.statusCode() / 100 != 2) {
               warn("ping lookup rejected with HTTP " + response.statusCode());
            } else {
               apply(response.body(), ownId);
            }
         });
      }
   }

   private static void apply(String body, String ownId) {
      try {
         JsonObject root = JsonParser.parseString(body).getAsJsonObject();
         JsonArray pings = root.getAsJsonArray("pings");
         if (pings == null) {
            return;
         }

         for (JsonElement element : pings) {
            if (element.isJsonObject()) {
               JsonObject object = element.getAsJsonObject();
               String uuid = string(object, "uuid");
               if (!uuid.isEmpty() && !uuid.equalsIgnoreCase(ownId)) {
                  String dimension = string(object, "dimension");
                  String kind = string(object, "kind");
                  if (!dimension.isEmpty() && !kind.isEmpty()) {
                     long createdAt = Math.round(number(object, "created", 0.0) * 1000.0);
                     double x = number(object, "x", 0.0);
                     double y = number(object, "y", 0.0);
                     double z = number(object, "z", 0.0);
                     boolean added = PingStore.add(
                        new Ping(
                           uuid,
                           string(object, "name"),
                           dimension,
                           x,
                           y,
                           z,
                           kind,
                           string(object, "label"),
                           string(object, "icon"),
                           createdAt <= 0L ? System.currentTimeMillis() : createdAt
                        )
                     );
                     if (added) {
                        PingMarkers.playReceived(x, y, z);
                     }
                  }
               }
            }
         }
      } catch (RuntimeException var19) {
         warn("bad ping response: " + var19.getMessage());
      }
   }

   private static String string(JsonObject object, String key) {
      return object.has(key) && object.get(key).isJsonPrimitive() ? object.get(key).getAsString() : "";
   }

   private static double number(JsonObject object, String key, double fallback) {
      try {
         return object.has(key) ? object.get(key).getAsDouble() : fallback;
      } catch (RuntimeException var5) {
         return fallback;
      }
   }

   private static void authorize(Builder request) {
      if (!token.isEmpty()) {
         request.header("Authorization", "Bearer " + token);
      }
   }

   private static void fallBack(String what) {
      if (!fallbackBase.isEmpty() && !relayBase.equals(fallbackBase)) {
         relayBase = fallbackBase;
         warn(what + ": no ping route on the ping relay, using " + fallbackBase);
      }
   }

   private static void warn(String message) {
      long now = System.currentTimeMillis();
      if (now - lastWarnAt >= 60000L) {
         lastWarnAt = now;
         System.err.println("[OctoClient] Ping API: " + message);
      }
   }

   private static void load() {
      if (!loaded) {
         loaded = true;

         try {
            if (!Files.exists(CONFIG)) {
               return;
            }

            JsonObject root = (JsonObject)GSON.fromJson(Files.readString(CONFIG), JsonObject.class);
            if (root == null) {
               return;
            }

            enabled = !root.has("enabled") || root.get("enabled").getAsBoolean();
            String cosmetics = normalize(root.has("url") ? root.get("url").getAsString() : "");
            String pings = root.has("pingUrl") ? root.get("pingUrl").getAsString() : "https://pingsystem.pythonanywhere.com";
            pingBase = normalize(pings);
            fallbackBase = "";
            if (pingBase.isEmpty()) {
               pingBase = cosmetics;
            } else if (!cosmetics.isEmpty() && !cosmetics.equals(pingBase)) {
               fallbackBase = cosmetics;
            }

            relayBase = pingBase;
            token = root.has("token") ? root.get("token").getAsString().trim() : "";
            pollSeconds = root.has("pollSeconds") ? root.get("pollSeconds").getAsInt() : 1;
         } catch (RuntimeException | IOException var3) {
            enabled = false;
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
