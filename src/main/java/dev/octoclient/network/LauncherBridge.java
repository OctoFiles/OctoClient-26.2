package dev.octoclient.network;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.octoclient.config.ConfigManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerData.Type;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

public final class LauncherBridge {
   private static final String PRESENCE_FILE = "octoclient_presence.json";
   private static final String JOIN_FILE = "octoclient_join.json";
   private static final int INTERVAL_TICKS = 20;
   private static final long JOIN_WINDOW_MS = 120000L;
   private static int ticks;
   private static long lastJoinAt;
   private static String pendingAddress;
   private static String pendingName;

   private LauncherBridge() {
   }

   private static Path file(String name) {
      return ConfigManager.MAIN_CONFIG.resolveSibling(name);
   }

   public static void tick(Minecraft client) {
      if (pendingAddress != null) {
         connect(client);
      } else if (++ticks >= 20) {
         ticks = 0;
         writePresence(client);
         readJoin(client);
      }
   }

   private static void writePresence(Minecraft client) {
      ServerData data = client.getCurrentServer();
      String server = data != null && data.ip != null ? data.ip.trim() : "";
      String name = data != null && data.name != null ? data.name.trim() : "";
      JsonObject root = new JsonObject();
      root.addProperty("running", true);
      root.addProperty("server", server);
      root.addProperty("name", name.isEmpty() ? server : name);
      root.addProperty("at", System.currentTimeMillis());
      write(file("octoclient_presence.json"), root.toString());
   }

   private static void readJoin(Minecraft client) {
      Path path = file("octoclient_join.json");
      if (Files.isRegularFile(path)) {
         try {
            JsonObject root = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            long at = root.has("at") ? root.get("at").getAsLong() : 0L;
            if (at <= lastJoinAt || System.currentTimeMillis() - at > 120000L) {
               return;
            }

            lastJoinAt = at;
            String host = root.has("host") ? root.get("host").getAsString().trim() : "";
            if (host.isEmpty()) {
               return;
            }

            int port = root.has("port") ? root.get("port").getAsInt() : 25565;
            pendingAddress = host.contains(":") ? host : host + ":" + port;
            pendingName = root.has("name") ? root.get("name").getAsString().trim() : "";
            if (pendingName.isEmpty()) {
               pendingName = pendingAddress;
            }

            System.out.println("[OctoClient] Launcher asks to join " + pendingAddress);
            connect(client);
         } catch (RuntimeException | IOException var7) {
         }
      }
   }

   private static void connect(Minecraft client) {
      if (pendingAddress != null) {
         if (client.getConnection() != null) {
            try {
               client.getConnection().getConnection().disconnect(Component.literal("OctoClient: Server wechseln"));
            } catch (RuntimeException var5) {
               pendingAddress = null;
               pendingName = null;
            }
         } else {
            String address = pendingAddress;
            String name = pendingName;
            pendingAddress = null;
            pendingName = null;

            try {
               ServerAddress parsed = ServerAddress.parseString(address);
               ServerData data = new ServerData(name, address, Type.OTHER);
               ConnectScreen.startConnecting(new TitleScreen(), client, parsed, data, false, null);
            } catch (RuntimeException var6) {
               System.err.println("[OctoClient] Could not join " + address + ": " + var6.getMessage());
            }
         }
      }
   }

   private static void write(Path path, String text) {
      try {
         Files.createDirectories(path.getParent());
         Files.writeString(path, text);
      } catch (IOException var3) {
      }
   }
}
