package dev.octoclient.network;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.octoclient.config.ConfigManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Small file bridge between a running game and the launcher next to it.
 *
 * <p>The launcher and Minecraft always share one game directory, so two tiny
 * JSON files are enough and neither side needs a socket:</p>
 *
 * <ul>
 *   <li>{@code octoclient_presence.json} — written by the game while it runs;
 *       carries the server the player is connected to. The launcher forwards it
 *       to its party, so friends can join with one click.</li>
 *   <li>{@code octoclient_join.json} — written by the launcher when a party
 *       member clicks “Join”; the game reads it and connects on its own.</li>
 * </ul>
 */
public final class LauncherBridge {
    private static final String PRESENCE_FILE = "octoclient_presence.json";
    private static final String JOIN_FILE = "octoclient_join.json";
    private static final int INTERVAL_TICKS = 20;
    private static final long JOIN_WINDOW_MS = 120_000L;

    private static int ticks;
    private static long lastJoinAt;
    private static String pendingAddress;
    private static String pendingName;

    private LauncherBridge() {
    }

    private static Path file(String name) {
        return ConfigManager.MAIN_CONFIG.resolveSibling(name);
    }

    /** Called every client tick. */
    public static void tick(Minecraft client) {
        // A queued join waits until the old world finished unloading.
        if (pendingAddress != null) {
            connect(client);
            return;
        }
        if (++ticks < INTERVAL_TICKS) {
            return;
        }
        ticks = 0;
        writePresence(client);
        readJoin(client);
    }

    private static void writePresence(Minecraft client) {
        ServerData data = client.getCurrentServer();
        String server = data == null || data.ip == null ? "" : data.ip.trim();
        String name = data == null || data.name == null ? "" : data.name.trim();
        JsonObject root = new JsonObject();
        root.addProperty("running", true);
        root.addProperty("server", server);
        root.addProperty("name", name.isEmpty() ? server : name);
        root.addProperty("at", System.currentTimeMillis());
        write(file(PRESENCE_FILE), root.toString());
    }

    private static void readJoin(Minecraft client) {
        Path path = file(JOIN_FILE);
        if (!Files.isRegularFile(path)) {
            return;
        }
        try {
            JsonObject root = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            long at = root.has("at") ? root.get("at").getAsLong() : 0L;
            if (at <= lastJoinAt || System.currentTimeMillis() - at > JOIN_WINDOW_MS) {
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
        } catch (IOException | RuntimeException exception) {
            // A half-written file simply waits for the next tick.
        }
    }

    private static void connect(Minecraft client) {
        if (pendingAddress == null) {
            return;
        }
        // Leaving a world first: the vanilla connect screen expects a clean
        // client, and the next tick continues once the disconnect is done.
        if (client.getConnection() != null) {
            try {
                client.getConnection().getConnection().disconnect(
                        Component.literal("OctoClient: Server wechseln"));
            } catch (RuntimeException ignored) {
                pendingAddress = null;
                pendingName = null;
            }
            return;
        }
        String address = pendingAddress;
        String name = pendingName;
        pendingAddress = null;
        pendingName = null;
        try {
            ServerAddress parsed = ServerAddress.parseString(address);
            ServerData data = new ServerData(name, address, ServerData.Type.OTHER);
            ConnectScreen.startConnecting(new TitleScreen(), client, parsed, data, false, null);
        } catch (RuntimeException exception) {
            System.err.println("[OctoClient] Could not join " + address + ": " + exception.getMessage());
        }
    }

    private static void write(Path path, String text) {
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, text);
        } catch (IOException exception) {
            // Presence is best effort; the game must never stutter over it.
        }
    }
}