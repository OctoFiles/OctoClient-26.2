package dev.octoclient.network;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dev.octoclient.config.ConfigManager;
import dev.octoclient.config.ExternalCosmetics;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.cosmetics.Accessory;
import dev.octoclient.module.cosmetics.Aura;
import dev.octoclient.module.cosmetics.Bandana;
import dev.octoclient.module.cosmetics.Cape;
import dev.octoclient.module.cosmetics.CatalogCosmetic;
import dev.octoclient.module.cosmetics.ColoredName;
import dev.octoclient.module.cosmetics.CosmeticCatalog;
import dev.octoclient.module.cosmetics.CosmeticPart;
import dev.octoclient.render.CatalogPreviewRenderer;
import dev.octoclient.module.cosmetics.Halo;
import dev.octoclient.module.cosmetics.Hat;
import dev.octoclient.module.cosmetics.HatDesign;
import dev.octoclient.module.cosmetics.NameText;
import dev.octoclient.module.cosmetics.Wings;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.Minecraft;

/**
 * Tiny local web app for the phone: lists every usable cosmetic of this client
 * and switches them instantly through the launcher loadout file.
 */
public final class MobileCompanionServer {
   private static final int DEFAULT_PORT = 8765;
   private static final int DISCOVERY_PORT = 8766;
   private static final String DISCOVERY_REQUEST = "OCTOCLIENT_DISCOVER";
   private static final String DISCOVERY_REPLY = "OCTOCLIENT_DEV:";
   private static final String RESOURCE_ROOT = "/assets/octoclient/mobile/";
   private static final String[] GROUP_ORDER = new String[]{
      "CAPE", "BANDANA", "WINGS", "HAT", "ACCESSORY", "AURA", "HALO", "COLORED_NAME", "NAME_TEXT"
   };
   private static final Map<String, String> LABELS = new LinkedHashMap<>();
   private static final Map<String, String> STATIC_FILES = new LinkedHashMap<>();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Object LOCK = new Object();
   private static volatile String stateJson = "{\"ok\":false,\"groups\":[]}";
   private static volatile int port = DEFAULT_PORT;
   private static volatile boolean started;
   private static volatile boolean restartRequired;
   private static volatile String targetIgn = "";
   private static volatile DatagramSocket discoverySocket;
   private static HttpServer server;
   private static int refreshTicks;
   private static boolean stateDirty = true;
   private static long lastSignature;

   private MobileCompanionServer() {
   }

   public static void initialize() {
      if (started) {
         return;
      }

      started = true;
      try {
         targetIgn = readTargetIgn();
         try {
            HttpServer created = HttpServer.create(new InetSocketAddress(DEFAULT_PORT), 0);
            created.createContext("/", MobileCompanionServer::handle);
            created.setExecutor(Executors.newFixedThreadPool(2, task -> {
               Thread thread = new Thread(task, "OctoClient-Mobile");
               thread.setDaemon(true);
               return thread;
            }));
            created.start();
            server = created;
            port = DEFAULT_PORT;
         } catch (IOException busy) {
            System.out.println("[OctoClient] Mobile App: Steuerungsdienst belegt Port " + DEFAULT_PORT + " bereits - Mod-Server wird uebersprungen.");
            started = false;
            return;
         }

         refresh();
         startDiscovery();
         TunnelManager.start(port);
         Set<String> initialTokens = loadoutTokens();
         if (initialTokens != null) {
            SharedLoadoutPublisher.publish(targetIgn, new ArrayList<>(initialTokens));
         }
         ClientLifecycleEvents.CLIENT_STOPPING.register(client -> stop());
         StringBuilder urls = new StringBuilder();
         for (String url : localUrls()) {
            if (!urls.isEmpty()) {
               urls.append(", ");
            }
            urls.append(url);
         }
         System.out.println("[OctoClient] Mobile App 'OctoClient Dev' läuft: " + (urls.isEmpty() ? "http://localhost:" + port : urls));
         System.out.println("[OctoClient] Mobile App: Handy im gleichen WLAN öffnen und URL im Browser aufrufen");
      } catch (Throwable failure) {
         started = false;
         System.err.println("[OctoClient] Mobile App konnte nicht gestartet werden: " + failure);
      }
   }

   public static void stop() {
      HttpServer current = server;
      if (current != null) {
         try {
            current.stop(0);
         } catch (Throwable ignored) {
         }
      }

      server = null;
      DatagramSocket discovery = discoverySocket;
      if (discovery != null) {
         try {
            discovery.close();
         } catch (Throwable ignored) {
         }
      }

      discoverySocket = null;
      TunnelManager.stop();
      started = false;
   }

   private static void startDiscovery() {
      try {
         DatagramSocket socket = new DatagramSocket((java.net.SocketAddress)null);
         socket.setReuseAddress(true);
         socket.bind(new InetSocketAddress(DISCOVERY_PORT));
         discoverySocket = socket;
         Thread thread = new Thread(() -> {
            byte[] buffer = new byte[256];
            while (!socket.isClosed()) {
               try {
                  DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                  socket.receive(packet);
                  String text = new String(packet.getData(), packet.getOffset(), packet.getLength(), StandardCharsets.US_ASCII).trim();
                  if (!DISCOVERY_REQUEST.equals(text)) {
                     continue;
                  }

                  byte[] reply = (DISCOVERY_REPLY + port).getBytes(StandardCharsets.US_ASCII);
                  socket.send(new DatagramPacket(reply, reply.length, packet.getAddress(), packet.getPort()));
               } catch (IOException failure) {
                  if (socket.isClosed()) {
                     break;
                  }
               } catch (Throwable ignored) {
               }
            }
         }, "OctoClient-Discovery");
         thread.setDaemon(true);
         thread.start();
         System.out.println("[OctoClient] Mobile App: Auto-Erkennung im WLAN aktiv (UDP " + DISCOVERY_PORT + ")");
      } catch (Throwable failure) {
         System.err.println("[OctoClient] Mobile App: UDP-Autoerkennung nicht verfuegbar: " + failure);
      }
   }

   public static void tick() {
      if (!started) {
         return;
      }

      if (++refreshTicks >= 100) {
         refreshTicks = 0;
         stateDirty = true;
      }

      if (stateDirty) {
         long signature = stateSignature();
         if (signature != lastSignature) {
            lastSignature = signature;
            stateDirty = false;
            refresh();
         }
      }
   }

   /** Cheap change check without allocation: only rebuild the phone state when a cosmetic or the IGN changed. */
   private static long stateSignature() {
      long hash = 1469598103934665603L;
      int index = 0;

      for (Module module : ModuleManager.get().getModules()) {
         if (module instanceof CosmeticPart) {
            index++;
            if (module.isEnabled()) {
               hash ^= (long)index * 1099511628211L;
            }
         }
      }

      hash = hash * 31L + targetIgn.hashCode() + (restartRequired ? 1L : 0L);
      return hash;
   }

   private static void refresh() {
      try {
         List<Item> items = new ArrayList<>();
         Set<String> loadout = loadoutTokens();
         for (Module module : ModuleManager.get().getModules()) {
            if (!(module instanceof CosmeticPart)) {
               continue;
            }

            String group = null;
            String token = null;
            String name = module.getName();
            boolean catalog = false;
            if (module instanceof CatalogCosmetic cosmetic) {
               CosmeticCatalog.Entry entry = cosmetic.entry();
               group = entry.type();
               token = entry.type() + ":" + entry.id();
               name = entry.name();
               catalog = true;
            } else if (module instanceof Cape) {
               group = "CAPE";
               token = "BUILTIN:CAPE:" + module.getName();
            } else if (module instanceof Bandana) {
               group = "BANDANA";
               token = "BUILTIN:BANDANA:" + module.getName();
            } else if (module instanceof Wings) {
               group = "WINGS";
               token = "BUILTIN:WINGS:" + module.getName();
            } else if (module instanceof Accessory) {
               group = "ACCESSORY";
               token = "BUILTIN:ACCESSORY:" + module.getName();
            } else if (module instanceof Hat || module instanceof HatDesign) {
               group = "HAT";
               token = "BUILTIN:HAT:" + module.getName();
            } else if (module instanceof Aura) {
               group = "AURA";
               token = "BUILTIN:AURA:" + module.getName();
            } else if (module instanceof Halo) {
               group = "HALO";
               token = "BUILTIN:HALO:" + module.getName();
            } else if (module instanceof ColoredName) {
               group = "COLORED_NAME";
               token = "BUILTIN:COLORED_NAME:" + module.getName();
            } else if (module instanceof NameText) {
               group = "NAME_TEXT";
               token = "BUILTIN:NAME_TEXT:" + module.getName();
            }

            if (group != null && token != null) {
               boolean active = loadout != null ? loadout.contains(token) : module.isEnabled();
               items.add(new Item(group, token, name, active, catalog));
            }
         }

         items.sort((a, b) -> {
            if (!a.group.equals(b.group)) {
               return groupRank(a.group) - groupRank(b.group);
            }
            if (a.catalog != b.catalog) {
               return a.catalog ? -1 : 1;
            }
            return a.name.compareToIgnoreCase(b.name);
         });

         Map<String, JsonArray> grouped = new LinkedHashMap<>();
         Map<String, String> labels = new LinkedHashMap<>();
         int active = 0;
         for (Item item : items) {
            JsonArray list = grouped.computeIfAbsent(item.group, key -> new JsonArray());
            JsonObject obj = new JsonObject();
            obj.addProperty("token", item.token);
            obj.addProperty("name", item.name);
            obj.addProperty("active", item.active);
            obj.addProperty("catalog", item.catalog);
            list.add(obj);
            labels.putIfAbsent(item.group, label(item.group));
            if (item.active) {
               active++;
            }
         }

         JsonObject root = new JsonObject();
         root.addProperty("ok", true);
         root.addProperty("app", "OctoClient Dev");
         root.addProperty("port", port);
         root.addProperty("updated", System.currentTimeMillis());
         root.addProperty("active", active);
         root.addProperty("total", items.size());
         root.addProperty("externalInstalled", ExternalCosmetics.has("/assets/octoclient/cosmetics/catalog.json"));
         root.addProperty("restartRequired", restartRequired);
         String playerName = currentPlayerName();
         root.addProperty("ign", targetIgn);
         root.addProperty("playerName", playerName);
         root.addProperty("ignMatches", !targetIgn.isEmpty() && targetIgn.equalsIgnoreCase(playerName) && !playerName.isEmpty());
         JsonArray groups = new JsonArray();
         for (String groupId : GROUP_ORDER) {
            JsonArray list = grouped.get(groupId);
            if (list != null && !list.isEmpty()) {
               JsonObject group = new JsonObject();
               group.addProperty("id", groupId);
               group.addProperty("label", labels.getOrDefault(groupId, groupId));
               group.add("items", list);
               groups.add(group);
            }
         }

         for (Map.Entry<String, JsonArray> extra : grouped.entrySet()) {
            if (groupRank(extra.getKey()) < 0) {
               JsonObject group = new JsonObject();
               group.addProperty("id", extra.getKey());
               group.addProperty("label", labels.getOrDefault(extra.getKey(), extra.getKey()));
               group.add("items", extra.getValue());
               groups.add(group);
            }
         }

         root.add("groups", groups);
         JsonArray urls = new JsonArray();
         for (String url : localUrls()) {
            urls.add(url);
         }
         root.add("urls", urls);
         stateJson = root.toString();
      } catch (Throwable failure) {
         stateJson = "{\"ok\":false,\"groups\":[]}";
      }
   }

   private static int groupRank(String group) {
      for (int index = 0; index < GROUP_ORDER.length; index++) {
         if (GROUP_ORDER[index].equals(group)) {
            return index;
         }
      }

      return -1;
   }

   private static String label(String group) {
      return switch (group) {
         case "CAPE" -> "Capes";
         case "BANDANA" -> "Bandanas";
         case "WINGS" -> "Wings";
         case "HAT" -> "Hüte";
         case "ACCESSORY" -> "Accessoires";
         case "AURA" -> "Auren";
         case "HALO" -> "Halo";
         case "COLORED_NAME" -> "Namensfarbe";
         case "NAME_TEXT" -> "Name Text";
         default -> group;
      };
   }

   private static void handle(HttpExchange exchange) throws IOException {
      try {
         String method = exchange.getRequestMethod();
         String path = exchange.getRequestURI().getPath();
         if (path == null) {
            path = "/";
         }

         if ("OPTIONS".equalsIgnoreCase(method)) {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
         }

         if (path.startsWith("/api/")) {
            String host = exchange.getRequestHeaders().getFirst("Host");
            if (!TunnelManager.isLocalHost(host) && !TunnelManager.checkKey(queryValue(exchange, "key"))) {
               JsonObject denied = new JsonObject();
               denied.addProperty("ok", false);
               denied.addProperty("error", "unauthorized");
               sendJson(exchange, denied);
               return;
            }
         }

         if ("/api/state".equals(path) && "GET".equalsIgnoreCase(method)) {
            send(exchange, 200, "application/json; charset=utf-8", stateJson.getBytes(StandardCharsets.UTF_8));
            return;
         }

         if ("/api/ign".equals(path) && "POST".equalsIgnoreCase(method)) {
            JsonObject body = readJson(exchange);
            String ign = body.has("ign") && body.get("ign").isJsonPrimitive() ? body.get("ign").getAsString().trim() : "";
            JsonObject result = new JsonObject();
            if (!ign.matches("[A-Za-z0-9_]{3,16}")) {
               result.addProperty("ok", false);
               result.addProperty("error", "Ungueltige IGN (3-16 Zeichen: Buchstaben, Zahlen, _)");
               sendJson(exchange, result);
               return;
            }
            synchronized (LOCK) {
               targetIgn = ign;
               try {
                  Map<String, List<String>> groups = currentGroups();
                  List<String> tokens = new ArrayList<>(new LinkedHashSet<>(currentSelection(groups).values()));
                  writeSelection(tokens, targetIgn);
                  String playerName = currentPlayerName();
                  result.addProperty("ok", true);
                  result.addProperty("ign", targetIgn);
                  result.addProperty("playerName", playerName);
                  result.addProperty("ignMatches", targetIgn.equalsIgnoreCase(playerName) && !playerName.isEmpty());
                  System.out.println("[OctoClient] Mobile App: IGN gesetzt auf " + targetIgn);
                  SharedLoadoutPublisher.publish(targetIgn, tokens);
               } catch (IOException failure) {
                  result.addProperty("ok", false);
                  result.addProperty("error", failure.getMessage() == null ? "write failed" : failure.getMessage());
               }
            }
            refresh();
            sendJson(exchange, result);
            return;
         }

         if ("/api/preview".equals(path) && "GET".equalsIgnoreCase(method)) {
            String query = exchange.getRequestURI().getRawQuery();
            String token = "";
            int size = 128;
            if (query != null) {
               for (String pair : query.split("&")) {
                  int eq = pair.indexOf('=');
                  if (eq <= 0) {
                     continue;
                  }
                  String key = pair.substring(0, eq);
                  String value = pair.substring(eq + 1);
                  try {
                     value = URLDecoder.decode(value, StandardCharsets.UTF_8);
                  } catch (RuntimeException ignored) {
                  }
                  if ("token".equals(key)) {
                     token = value;
                  } else if ("size".equals(key)) {
                     try {
                        size = Integer.parseInt(value);
                     } catch (NumberFormatException ignored) {
                     }
                  }
               }
            }
            byte[] png = previewPng(token, Math.max(48, Math.min(384, size)));
            if (png == null) {
               send(exchange, 404, "text/plain; charset=utf-8", "No preview".getBytes(StandardCharsets.UTF_8));
            } else {
               exchange.getResponseHeaders().set("Cache-Control", "public, max-age=3600");
               send(exchange, 200, "image/png", png);
            }
            return;
         }

         if ("/api/toggle".equals(path) && "POST".equalsIgnoreCase(method)) {
            JsonObject body = readJson(exchange);
            String token = body.has("token") ? body.get("token").getAsString() : "";
            JsonObject result = toggle(token);
            sendJson(exchange, result);
            return;
         }

         if ("/api/all".equals(path) && "POST".equalsIgnoreCase(method)) {
            sendJson(exchange, selectAll());
            return;
         }

         if ("/api/clear".equals(path) && "POST".equalsIgnoreCase(method)) {
            sendJson(exchange, clear());
            return;
         }

         if ("/api/cosmetics/status".equals(path) && "GET".equalsIgnoreCase(method)) {
            JsonObject status = new JsonObject();
            boolean installed = ExternalCosmetics.has("/assets/octoclient/cosmetics/catalog.json");
            status.addProperty("ok", true);
            status.addProperty("installed", installed);
            status.addProperty("restartRequired", restartRequired && !installed);
            status.addProperty("root", ExternalCosmetics.root().toString());
            sendJson(exchange, status);
            return;
         }

         if ("/api/cosmetics/upload".equals(path) && "POST".equalsIgnoreCase(method)) {
            sendJson(exchange, handleCosmeticsUpload(exchange));
            return;
         }

         if ("GET".equalsIgnoreCase(method)) {
            String resource = staticResource(path);
            if (resource != null) {
               byte[] data = loadResource(resource);
               if (data != null) {
                  send(exchange, 200, contentType(resource), data);
                  return;
               }
            }
         }

         send(exchange, 404, "text/plain; charset=utf-8", "Not found".getBytes(StandardCharsets.UTF_8));
      } catch (Throwable failure) {
         try {
            send(exchange, 500, "application/json; charset=utf-8", "{\"ok\":false,\"error\":\"server\"}".getBytes(StandardCharsets.UTF_8));
         } catch (Throwable ignored) {
         }
      }
   }

   private static String staticResource(String path) {
      return switch (path) {
         case "/", "/index.html" -> "index.html";
         case "/app.css" -> "app.css";
         case "/app.js" -> "app.js";
         case "/manifest.webmanifest" -> "manifest.webmanifest";
         case "/sw.js" -> "sw.js";
         case "/logo.png" -> "logo.png";
         case "/logo-256.png" -> "logo-256.png";
         case "/icon-192.png" -> "icon-192.png";
         case "/icon-512.png" -> "icon-512.png";
         case "/icon-180.png" -> "icon-180.png";
         case "/icon-maskable-512.png" -> "icon-maskable-512.png";
         default -> null;
      };
   }

   private static String contentType(String name) {
      if (name.endsWith(".html")) {
         return "text/html; charset=utf-8";
      } else if (name.endsWith(".css")) {
         return "text/css; charset=utf-8";
      } else if (name.endsWith(".js")) {
         return "application/javascript; charset=utf-8";
      } else if (name.endsWith(".webmanifest")) {
         return "application/manifest+json; charset=utf-8";
      } else if (name.endsWith(".png")) {
         return "image/png";
      } else {
         return "application/octet-stream";
      }
   }

   private static byte[] loadResource(String name) {
      try (InputStream stream = MobileCompanionServer.class.getResourceAsStream(RESOURCE_ROOT + name)) {
         return stream == null ? null : stream.readAllBytes();
      } catch (IOException failure) {
         return null;
      }
   }

   private static JsonObject handleCosmeticsUpload(HttpExchange exchange) {
      Path staging = ExternalCosmetics.root().resolveSibling("octoclient-mobile-cosmetics-staging");
      int files = 0;
      long bytes = 0L;
      try {
         deleteTree(staging);
         Files.createDirectories(staging);
         try (InputStream raw = new BufferedInputStream(exchange.getRequestBody(), 65536);
              ZipInputStream zip = new ZipInputStream(raw)) {
            ZipEntry entry;
            byte[] buffer = new byte[65536];
            while ((entry = zip.getNextEntry()) != null) {
               if (entry.isDirectory()) {
                  continue;
               }

               String name = entry.getName().replace('\\', '/');
               if (!name.startsWith("assets/octoclient/") || name.contains("..")) {
                  continue;
               }

               String relative = name.substring("assets/octoclient/".length());
               if (!relative.startsWith("cosmetics/") && !relative.startsWith("textures/") && !relative.startsWith("cosmetic/")) {
                  continue;
               }

               Path target = staging.resolve(relative).normalize();
               if (!target.startsWith(staging)) {
                  continue;
               }

               Files.createDirectories(target.getParent());
               try (OutputStream out = Files.newOutputStream(target)) {
                  int read;
                  while ((read = zip.read(buffer)) > 0) {
                     out.write(buffer, 0, read);
                     bytes += read;
                  }
               }
               files++;
            }
         }

         Path catalog = staging.resolve("cosmetics/catalog.json");
         if (files == 0 || !Files.isRegularFile(catalog)) {
            deleteTree(staging);
            JsonObject error = new JsonObject();
            error.addProperty("ok", false);
            error.addProperty("error", "Kein gueltiges Cosmetics-Paket");
            return error;
         }

         Path destination = ExternalCosmetics.root();
         Files.createDirectories(destination);
         mergeTree(staging, destination);
         deleteTree(staging);
         restartRequired = true;
         JsonObject result = new JsonObject();
         result.addProperty("ok", true);
         result.addProperty("installed", true);
         result.addProperty("restartRequired", true);
         result.addProperty("files", files);
         result.addProperty("bytes", bytes);
         System.out.println("[OctoClient] Phone-Cosmetics: " + files + " Dateien (" + Math.round(bytes / 1048576.0) + " MB) nach " + destination + " uebertragen");
         return result;
      } catch (Throwable failure) {
         try {
            deleteTree(staging);
         } catch (Throwable ignored) {
         }

         JsonObject error = new JsonObject();
         error.addProperty("ok", false);
         error.addProperty("error", failure.getMessage() == null ? "upload failed" : failure.getMessage());
         return error;
      }
   }

   private static void mergeTree(Path source, Path destination) throws IOException {
      try (var walk = Files.walk(source)) {
         for (Path path : (Iterable<Path>)walk::iterator) {
            if (Files.isDirectory(path)) {
               continue;
            }

            Path relative = source.relativize(path);
            Path target = destination.resolve(relative.toString());
            Files.createDirectories(target.getParent());
            Files.move(path, target, StandardCopyOption.REPLACE_EXISTING);
         }
      }
   }

   private static void deleteTree(Path root) throws IOException {
      if (!Files.exists(root)) {
         return;
      }

      try (var walk = Files.walk(root)) {
         walk.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
            try {
               Files.deleteIfExists(path);
            } catch (IOException ignored) {
            }
         });
      }
   }

   private static Set<String> loadoutTokens() {
      try {
         Path file = ConfigManager.MAIN_CONFIG.resolveSibling("octoclient_launcher_loadout.json");
         if (!Files.isRegularFile(file)) {
            return null;
         }
         JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
         JsonElement version = root.get("version");
         if (version == null || version.getAsInt() != 1) {
            return null;
         }
         JsonArray selection = root.getAsJsonArray("selection");
         if (selection == null) {
            return null;
         }
         Set<String> tokens = new LinkedHashSet<>();
         for (JsonElement element : selection) {
            if (element != null && element.isJsonPrimitive()) {
               tokens.add(element.getAsString());
            }
         }
         return tokens;
      } catch (Throwable failure) {
         return null;
      }
   }

   private static JsonObject requireIgn() {
      JsonObject error = new JsonObject();
      if (targetIgn == null || targetIgn.isEmpty()) {
         error.addProperty("ok", false);
         error.addProperty("error", "ign_required");
         return error;
      }
      String playerName = currentPlayerName();
      if (!playerName.isEmpty() && !targetIgn.equalsIgnoreCase(playerName)) {
         error.addProperty("ok", false);
         error.addProperty("error", "ign_mismatch");
         error.addProperty("ign", targetIgn);
         error.addProperty("playerName", playerName);
         return error;
      }
      return null;
   }

   private static String currentPlayerName() {
      try {
         net.minecraft.client.User user = Minecraft.getInstance().getUser();
         if (user != null && user.getName() != null) {
            return user.getName();
         }
         var profile = Minecraft.getInstance().getGameProfile();
         return profile == null || profile.name() == null ? "" : profile.name();
      } catch (Throwable failure) {
         return "";
      }
   }

   private static String readTargetIgn() {
      try {
         Path file = ConfigManager.MAIN_CONFIG.resolveSibling("octoclient_launcher_loadout.json");
         if (!Files.isRegularFile(file)) {
            return "";
         }
         JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
         JsonElement ign = root.get("ign");
         return ign != null && ign.isJsonPrimitive() ? ign.getAsString().trim() : "";
      } catch (Throwable failure) {
         return "";
      }
   }

   private static byte[] previewPng(String token, int size) {
      if (token == null || token.isEmpty()) {
         return null;
      }
      try {
         int colon = token.indexOf(':');
         if (colon <= 0 || colon >= token.length() - 1) {
            return null;
         }
         String type = token.substring(0, colon);
         int id = Integer.parseInt(token.substring(colon + 1));
         CosmeticCatalog.Entry entry = CosmeticCatalog.byKey(type, id);
         if (entry == null) {
            return null;
         }
         byte[] png = null;
         switch (entry.type()) {
            case "CAPE" -> png = CatalogPreviewRenderer.capes(entry, size);
            case "WINGS" -> png = CatalogPreviewRenderer.wings(entry, size);
            case "BANDANA" -> png = CatalogPreviewRenderer.bandanas(entry, size);
            default -> {
               if (!entry.modelPaths().isEmpty()) {
                  png = CatalogPreviewRenderer.model(entry, size);
               }
            }
         }
         if (png == null && entry.texturePath() != null && !entry.texturePath().isEmpty()) {
            try (InputStream in = ExternalCosmetics.openIfPresent("/assets/octoclient/textures/cosmetics/" + entry.texturePath())) {
               if (in != null) {
                  png = in.readAllBytes();
               }
            }
         }
         return png;
      } catch (Throwable failure) {
         return null;
      }
   }

   private static String queryValue(HttpExchange exchange, String name) {
      String query = exchange.getRequestURI().getRawQuery();
      if (query == null) {
         return "";
      }

      for (String pair : query.split("&")) {
         int eq = pair.indexOf(61);
         if (eq <= 0) {
            continue;
         }

         if (name.equals(pair.substring(0, eq))) {
            try {
               return URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            } catch (RuntimeException ignored) {
               return pair.substring(eq + 1);
            }
         }
      }

      return "";
   }

   private static JsonObject readJson(HttpExchange exchange) {
      try (InputStream stream = exchange.getRequestBody()) {
         byte[] raw = stream.readNBytes(16384);
         if (raw.length == 0) {
            return new JsonObject();
         }

         JsonElement parsed = JsonParser.parseString(new String(raw, StandardCharsets.UTF_8));
         return parsed != null && parsed.isJsonObject() ? parsed.getAsJsonObject() : new JsonObject();
      } catch (RuntimeException | IOException failure) {
         return new JsonObject();
      }
   }

   private static JsonObject toggle(String token) {
      synchronized (LOCK) {
         Map<String, List<String>> groups = currentGroups();
         String group = null;
         for (Map.Entry<String, List<String>> entry : groups.entrySet()) {
            if (entry.getValue().contains(token)) {
               group = entry.getKey();
               break;
            }
         }

         if (group == null || token.isEmpty()) {
            JsonObject error = new JsonObject();
            error.addProperty("ok", false);
            error.addProperty("error", "unknown cosmetic");
            return error;
         }

         Map<String, String> selection = currentSelection(groups);
         if (token.equals(selection.get(group))) {
            selection.remove(group);
         } else {
            selection.put(group, token);
         }

         return writeResult(selection);
      }
   }

   private static JsonObject selectAll() {
      synchronized (LOCK) {
         Map<String, List<String>> groups = currentGroups();
         Map<String, String> selection = currentSelection(groups);
         for (Map.Entry<String, List<String>> entry : groups.entrySet()) {
            if (!selection.containsKey(entry.getKey()) && !entry.getValue().isEmpty()) {
               selection.put(entry.getKey(), entry.getValue().get(0));
            }
         }

         return writeResult(selection);
      }
   }

   private static JsonObject clear() {
      synchronized (LOCK) {
         return writeResult(Collections.emptyMap());
      }
   }

   private static Map<String, List<String>> currentGroups() {
      Map<String, List<String>> groups = new LinkedHashMap<>();
      try {
         JsonObject root = JsonParser.parseString(stateJson).getAsJsonObject();
         JsonArray array = root.getAsJsonArray("groups");
         if (array != null) {
            for (JsonElement groupEl : array) {
               JsonObject group = groupEl.getAsJsonObject();
               String id = group.get("id").getAsString();
               List<String> tokens = new ArrayList<>();
               JsonArray items = group.getAsJsonArray("items");
               if (items != null) {
                  for (JsonElement itemEl : items) {
                     tokens.add(itemEl.getAsJsonObject().get("token").getAsString());
                  }
               }
               groups.put(id, tokens);
            }
         }
      } catch (RuntimeException ignored) {
      }

      return groups;
   }

   private static Map<String, String> currentSelection(Map<String, List<String>> groups) {
      Map<String, String> selection = new LinkedHashMap<>();
      try {
         JsonObject root = JsonParser.parseString(stateJson).getAsJsonObject();
         JsonArray array = root.getAsJsonArray("groups");
         if (array != null) {
            for (JsonElement groupEl : array) {
               JsonObject group = groupEl.getAsJsonObject();
               String id = group.get("id").getAsString();
               if (groups.containsKey(id)) {
                  JsonArray items = group.getAsJsonArray("items");
                  if (items != null) {
                     for (JsonElement itemEl : items) {
                        JsonObject item = itemEl.getAsJsonObject();
                        if (item.has("active") && item.get("active").getAsBoolean()) {
                           selection.put(id, item.get("token").getAsString());
                           break;
                        }
                     }
                  }
               }
            }
         }
      } catch (RuntimeException ignored) {
      }

      return selection;
   }

   private static JsonObject writeResult(Map<String, String> selection) {
      List<String> tokens = new ArrayList<>(new LinkedHashSet<>(selection.values()));
      JsonObject response = new JsonObject();
      try {
         writeSelection(tokens, targetIgn);
         SharedLoadoutPublisher.publish(targetIgn, tokens);
         response.addProperty("ok", true);
         JsonArray array = new JsonArray();
         for (String token : tokens) {
            array.add(token);
         }
         response.add("selection", array);
         System.out.println("[OctoClient] Mobile App: Loadout gesetzt (" + tokens.size() + "): " + String.join(", ", tokens));
      } catch (IOException failure) {
         response.addProperty("ok", false);
         response.addProperty("error", failure.getMessage() == null ? "write failed" : failure.getMessage());
      }
      return response;
   }

   private static void writeSelection(List<String> tokens, String ign) throws IOException {
      JsonObject root = new JsonObject();
      root.addProperty("version", 1);
      JsonArray selection = new JsonArray();
      for (String token : tokens) {
         selection.add(token);
      }
      root.add("selection", selection);
      if (ign != null && !ign.isEmpty()) {
         root.addProperty("ign", ign);
      }
      Path file = ConfigManager.MAIN_CONFIG.resolveSibling("octoclient_launcher_loadout.json");
      Files.createDirectories(file.getParent());
      Path temp = file.resolveSibling(file.getFileName() + ".mobile.tmp");
      Files.writeString(temp, GSON.toJson(root), StandardCharsets.UTF_8);
      try {
         Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException unsupported) {
         Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
      }
   }

   private static void sendJson(HttpExchange exchange, JsonObject object) throws IOException {
      exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
      exchange.getResponseHeaders().set("Cache-Control", "no-store");
      send(exchange, 200, "application/json; charset=utf-8", object.toString().getBytes(StandardCharsets.UTF_8));
   }

   private static void send(HttpExchange exchange, int status, String type, byte[] body) throws IOException {
      exchange.getResponseHeaders().set("Content-Type", type);
      exchange.getResponseHeaders().set("Cache-Control", "no-cache");
      exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
      exchange.sendResponseHeaders(status, body.length);
      try (OutputStream out = exchange.getResponseBody()) {
         out.write(body);
      }
   }

   private static List<String> localUrls() {
      List<String> urls = new ArrayList<>();
      urls.add("http://localhost:" + port);
      try {
         Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
         while (interfaces.hasMoreElements()) {
            NetworkInterface net = interfaces.nextElement();
            if (net.isLoopback() || !net.isUp()) {
               continue;
            }

            Enumeration<InetAddress> addresses = net.getInetAddresses();
            while (addresses.hasMoreElements()) {
               InetAddress address = addresses.nextElement();
               if (address instanceof Inet4Address && address.isSiteLocalAddress()) {
                  urls.add("http://" + address.getHostAddress() + ":" + port);
               }
            }
         }
      } catch (IOException | RuntimeException ignored) {
      }

      return urls;
   }

   private record Item(String group, String token, String name, boolean active, boolean catalog) {
   }
}
