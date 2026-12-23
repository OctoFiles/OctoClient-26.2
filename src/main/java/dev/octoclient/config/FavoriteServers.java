package dev.octoclient.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class FavoriteServers {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Path FILE = ConfigManager.MAIN_CONFIG.resolveSibling("octoclient_servers.json");
   private static final int MAX_ENTRIES = 12;

   private FavoriteServers() {
   }

   public static List<FavoriteServers.Server> list() {
      List<FavoriteServers.Server> servers = new ArrayList<>();
      if (!Files.isRegularFile(FILE)) {
         return servers;
      } else {
         try {
            JsonElement parsed = JsonParser.parseString(Files.readString(FILE));
            if (!parsed.isJsonObject()) {
               return servers;
            }

            JsonArray entries = parsed.getAsJsonObject().getAsJsonArray("servers");
            if (entries == null) {
               return servers;
            }

            for (JsonElement element : entries) {
               if (element.isJsonObject()) {
                  JsonObject entry = element.getAsJsonObject();
                  String address = string(entry, "address").trim();
                  if (!address.isEmpty()) {
                     String name = string(entry, "name").trim();
                     servers.add(new FavoriteServers.Server(name.isEmpty() ? address : name, address));
                     if (servers.size() >= 12) {
                        break;
                     }
                  }
               }
            }
         } catch (RuntimeException | IOException var8) {
         }

         return servers;
      }
   }

   public static boolean isFavorite(String address) {
      String wanted = normalize(address);
      if (wanted.isEmpty()) {
         return false;
      } else {
         for (FavoriteServers.Server server : list()) {
            if (normalize(server.address).equals(wanted)) {
               return true;
            }
         }

         return false;
      }
   }

   public static void toggle(String name, String address) {
      String wanted = normalize(address);
      if (!wanted.isEmpty()) {
         List<FavoriteServers.Server> servers = list();
         boolean removed = servers.removeIf(server -> normalize(server.address).equals(wanted));
         if (!removed) {
            if (servers.size() >= 12) {
               servers.remove(servers.size() - 1);
            }

            String label = name == null ? "" : name.trim();
            servers.add(0, new FavoriteServers.Server(label.isEmpty() ? wanted : label, wanted));
         }

         save(servers);
      }
   }

   private static void save(List<FavoriteServers.Server> servers) {
      JsonObject root = new JsonObject();
      JsonArray entries = new JsonArray();

      for (FavoriteServers.Server server : servers) {
         JsonObject entry = new JsonObject();
         entry.addProperty("name", server.name);
         entry.addProperty("address", server.address);
         entries.add(entry);
      }

      root.add("servers", entries);

      try {
         Files.createDirectories(FILE.getParent());
         Files.writeString(FILE, GSON.toJson(root));
      } catch (IOException var6) {
         System.err.println("[OctoClient] Could not save favourite servers: " + var6.getMessage());
      }
   }

   private static String normalize(String address) {
      if (address == null) {
         return "";
      } else {
         String value = address.trim();
         if (value.endsWith(":25565")) {
            value = value.substring(0, value.length() - ":25565".length());
         }

         return value;
      }
   }

   private static String string(JsonObject object, String key) {
      JsonElement element = object.get(key);
      return element != null && !element.isJsonNull() ? element.getAsString() : "";
   }

   public static final class Server {
      public String name = "";
      public String address = "";

      public Server() {
      }

      Server(String name, String address) {
         this.name = name == null ? "" : name;
         this.address = address == null ? "" : address;
      }
   }
}
