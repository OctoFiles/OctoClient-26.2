package dev.octoclient.network;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.cosmetics.Accessory;
import dev.octoclient.module.cosmetics.Aura;
import dev.octoclient.module.cosmetics.Bandana;
import dev.octoclient.module.cosmetics.Cape;
import dev.octoclient.module.cosmetics.CatalogCosmetic;
import dev.octoclient.module.cosmetics.CosmeticCatalog;
import dev.octoclient.module.cosmetics.Halo;
import dev.octoclient.module.cosmetics.Hat;
import dev.octoclient.module.cosmetics.HatDesign;
import dev.octoclient.module.cosmetics.Wings;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Publishes the loadout chosen in the phone app for any Minecraft IGN to the
 * public OctoClient cosmetics API, so every OctoClient user sees the cosmetics
 * on that player.
 */
public final class SharedLoadoutPublisher {
   private static final String DEFAULT_API_URL = "https://octoclient-api.octofiles.workers.dev";
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).build();
   private static final Map<String, String[]> UUID_CACHE = new ConcurrentHashMap<>();
   private static final Object LOCK = new Object();
   private static final Path STATE_FILE = ConfigManager.MAIN_CONFIG.resolveSibling("octoclient_mobile_shared.json");
   private static volatile String lastUuid = "";

   private SharedLoadoutPublisher() {
   }

   public static void publish(String ign, List<String> tokens) {
      String target = ign == null ? "" : ign.trim();
      List<String> selected = tokens == null ? List.of() : new ArrayList<>(tokens);
      Thread thread = new Thread(() -> {
         try {
            synchronized (LOCK) {
               if (selected.isEmpty()) {
                  String remove = lastUuid.isEmpty() ? readLastUuid() : lastUuid;
                  if (!remove.isEmpty()) {
                     if (send("DELETE", "/v1/loadouts/" + remove, null)) {
                        System.out.println("[OctoClient] Shared API: Loadout entfernt fuer " + remove);
                        lastUuid = "";
                        saveLastUuid("");
                     }
                  }
                  return;
               }
               if (target.isEmpty()) {
                  return;
               }
               String[] profile = resolveUuid(target);
               if (profile == null) {
                  System.err.println("[OctoClient] Shared API: IGN nicht gefunden: " + target);
                  return;
               }
               CosmeticLoadout loadout = buildLoadout(selected);
               if (loadout.isEmpty()) {
                  return;
               }
               String encoded = loadout.encodeShared();
               JsonObject body = new JsonObject();
               body.addProperty("uuid", profile[0]);
               body.addProperty("name", profile[1]);
               body.addProperty("loadout", encoded);
               if (send("POST", "/v1/loadouts", body.toString())) {
                  lastUuid = profile[0];
                  saveLastUuid(profile[0]);
                  System.out.println("[OctoClient] Shared API: Loadout fuer " + profile[1] + " veroeffentlicht (" + encoded + ")");
               }
            }
         } catch (Throwable failure) {
            System.err.println("[OctoClient] Shared API: " + failure);
         }
      }, "OctoClient-SharedApi");
      thread.setDaemon(true);
      thread.start();
   }

   private static CosmeticLoadout buildLoadout(List<String> tokens) {
      List<Module> modules = ModuleManager.get().getModules();
      String bandana = "";
      String wings = "";
      String cape = "";
      String accessory = "";
      String hatDesign = "";
      boolean hat = false;
      boolean halo = false;
      boolean aura = false;
      String auraShape = CosmeticLoadout.DEFAULT_AURA_SHAPE;
      List<CosmeticCatalog.Entry> catalog = new ArrayList<>();

      for (String token : tokens) {
         if (token == null || token.isEmpty()) {
            continue;
         }
         if (token.startsWith("BUILTIN:")) {
            String rest = token.substring("BUILTIN:".length());
            int sep = rest.indexOf(':');
            if (sep <= 0 || sep >= rest.length() - 1) {
               continue;
            }
            String group = rest.substring(0, sep);
            String name = rest.substring(sep + 1);
            switch (group) {
               case "CAPE" -> {
                  Cape module = find(modules, Cape.class, name);
                  if (module != null) {
                     cape = module.fileName();
                  }
               }
               case "BANDANA" -> {
                  Bandana module = find(modules, Bandana.class, name);
                  if (module != null) {
                     bandana = module.getName();
                  }
               }
               case "WINGS" -> {
                  Wings module = find(modules, Wings.class, name);
                  if (module != null) {
                     wings = module.designName();
                  }
               }
               case "ACCESSORY" -> {
                  Accessory module = find(modules, Accessory.class, name);
                  if (module != null) {
                     accessory = module.designName();
                  }
               }
               case "HAT" -> {
                  HatDesign design = find(modules, HatDesign.class, name);
                  if (design != null) {
                     hatDesign = design.designName();
                     hat = true;
                  } else if (find(modules, Hat.class, name) != null) {
                     hat = true;
                  }
               }
               case "AURA" -> {
                  Aura module = find(modules, Aura.class, name);
                  if (module != null) {
                     aura = true;
                     auraShape = module.designName();
                  }
               }
               case "HALO" -> {
                  if (find(modules, Halo.class, name) != null) {
                     halo = true;
                  }
               }
               default -> {
               }
            }
         } else {
            int sep = token.indexOf(':');
            if (sep > 0 && sep < token.length() - 1) {
               try {
                  CosmeticCatalog.Entry entry = CosmeticCatalog.byKey(token.substring(0, sep), Integer.parseInt(token.substring(sep + 1)));
                  if (entry != null) {
                     catalog.add(entry);
                  }
               } catch (NumberFormatException ignored) {
               }
            }
         }
      }

      String catalogSelection = catalog.isEmpty() ? "" : CosmeticCatalog.encodeSelection(catalog);
      return new CosmeticLoadout(bandana, wings, hat, 0, halo, 0, aura, 0, auraShape, cape, accessory, hatDesign, "", catalogSelection);
   }

   private static <T extends Module> T find(List<Module> modules, Class<T> type, String name) {
      for (Module module : modules) {
         if (type.isInstance(module) && module.getName().equalsIgnoreCase(name)) {
            return type.cast(module);
         }
      }

      return null;
   }

   private static String[] resolveUuid(String ign) {
      String cacheKey = ign.toLowerCase(Locale.ROOT);
      String[] cached = UUID_CACHE.get(cacheKey);
      if (cached != null) {
         return cached;
      }

      try {
         HttpRequest request = HttpRequest.newBuilder(
               URI.create("https://api.mojang.com/users/profiles/minecraft/" + URLEncoder.encode(ign, StandardCharsets.UTF_8))
            )
            .timeout(Duration.ofSeconds(8L))
            .header("User-Agent", "OctoClient/2.3")
            .GET()
            .build();
         HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
         if (response.statusCode() != 200) {
            return null;
         }

         JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
         String id = root.get("id").getAsString();
         String name = root.has("name") ? root.get("name").getAsString() : ign;
         String uuid = id.length() == 32
            ? id.substring(0, 8)
               + "-"
               + id.substring(8, 12)
               + "-"
               + id.substring(12, 16)
               + "-"
               + id.substring(16, 20)
               + "-"
               + id.substring(20)
            : id;
         String[] result = new String[]{uuid, name};
         UUID_CACHE.put(cacheKey, result);
         return result;
      } catch (Throwable failure) {
         return null;
      }
   }

   private static boolean send(String method, String path, String body) throws Exception {
      HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(apiUrl() + path)).timeout(Duration.ofSeconds(10L))
         .header("User-Agent", "OctoClient/2.3");
      String token = apiToken();
      if (!token.isEmpty()) {
         builder.header("Authorization", "Bearer " + token);
      }
      if (body != null) {
         builder.header("Content-Type", "application/json")
            .method(method, HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
      } else {
         builder.method(method, HttpRequest.BodyPublishers.noBody());
      }

      HttpResponse<String> response = HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      if (response.statusCode() / 100 != 2) {
         System.err.println("[OctoClient] Shared API: HTTP " + response.statusCode() + " " + response.body());
         return false;
      }

      return true;
   }

   private static JsonObject apiConfig() {
      try {
         Path file = ConfigManager.MAIN_CONFIG.resolveSibling("octoclient_api.json");
         if (Files.isRegularFile(file)) {
            return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
         }
      } catch (Throwable ignored) {
      }

      return new JsonObject();
   }

   private static String apiUrl() {
      String url = "";
      try {
         JsonObject root = apiConfig();
         if (root.has("url") && root.get("url").isJsonPrimitive()) {
            url = root.get("url").getAsString().trim();
         }
      } catch (Throwable ignored) {
      }

      while (url.endsWith("/")) {
         url = url.substring(0, url.length() - 1);
      }

      return url.isEmpty() ? DEFAULT_API_URL : url;
   }

   private static String apiToken() {
      try {
         JsonObject root = apiConfig();
         if (root.has("token") && root.get("token").isJsonPrimitive()) {
            return root.get("token").getAsString().trim();
         }
      } catch (Throwable ignored) {
      }

      return "";
   }

   private static String readLastUuid() {
      try {
         if (!Files.isRegularFile(STATE_FILE)) {
            return "";
         }

         JsonObject root = JsonParser.parseString(Files.readString(STATE_FILE)).getAsJsonObject();
         return root.has("uuid") ? root.get("uuid").getAsString() : "";
      } catch (Throwable failure) {
         return "";
      }
   }

   private static void saveLastUuid(String uuid) {
      try {
         JsonObject root = new JsonObject();
         root.addProperty("uuid", uuid);
         Files.createDirectories(STATE_FILE.getParent());
         Files.writeString(STATE_FILE, root.toString());
      } catch (Throwable ignored) {
      }
   }
}
