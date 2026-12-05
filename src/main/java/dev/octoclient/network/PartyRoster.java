package dev.octoclient.network;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.octoclient.config.ConfigManager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Party roster shared with the launcher.
 *
 * <p>The launcher and the game use the same game directory, so the launcher
 * writes {@code octoclient_party.json} next to the client config and the game
 * reads it. Accepted shapes, in order of preference:</p>
 *
 * <pre>
 * {"members": [{"name": "Steve", "uuid": "…"}, …]}
 * {"members": ["Steve", "Alex"]}
 * ["Steve", "Alex"]
 * </pre>
 *
 * <p>The file is re-read at most once a second and a malformed or half-written
 * file keeps the previous roster, so a launcher write can never stutter the
 * game or drop the team for a frame.</p>
 */
public final class PartyRoster {
    private static final Path FILE = ConfigManager.MAIN_CONFIG.resolveSibling("octoclient_party.json");
    private static final long REFRESH_MS = 1_000L;

    private static final Set<String> NAMES = new LinkedHashSet<>();
    private static final Set<UUID> IDS = new LinkedHashSet<>();
    private static long lastRead = -1L;

    private PartyRoster() {
    }

    /** True when the player is in the launcher party (by name or UUID). */
    public static boolean contains(String playerName, UUID playerId) {
        refresh();
        if (playerName != null && NAMES.contains(playerName.toLowerCase(Locale.ROOT))) {
            return true;
        }
        return playerId != null && IDS.contains(playerId);
    }

    private static void refresh() {
        long now = System.currentTimeMillis();
        if (now - lastRead < REFRESH_MS) {
            return;
        }
        lastRead = now;
        if (!Files.isRegularFile(FILE)) {
            NAMES.clear();
            IDS.clear();
            return;
        }
        try {
            String json = Files.readString(FILE);
            JsonElement parsed = JsonParser.parseString(json);
            JsonArray members;
            if (parsed.isJsonArray()) {
                members = parsed.getAsJsonArray();
            } else if (parsed.isJsonObject()) {
                JsonObject root = parsed.getAsJsonObject();
                members = root.has("members") && root.get("members").isJsonArray()
                        ? root.getAsJsonArray("members") : new JsonArray();
            } else {
                return;
            }
            Set<String> names = new LinkedHashSet<>();
            Set<UUID> ids = new LinkedHashSet<>();
            for (JsonElement element : members) {
                if (element.isJsonPrimitive()) {
                    names.add(element.getAsString().trim().toLowerCase(Locale.ROOT));
                    continue;
                }
                if (!element.isJsonObject()) {
                    continue;
                }
                JsonObject member = element.getAsJsonObject();
                if (member.has("name") && member.get("name").isJsonPrimitive()) {
                    names.add(member.get("name").getAsString().trim().toLowerCase(Locale.ROOT));
                }
                if (member.has("uuid") && member.get("uuid").isJsonPrimitive()) {
                    try {
                        ids.add(UUID.fromString(member.get("uuid").getAsString()));
                    } catch (IllegalArgumentException ignored) {
                        // A name-only entry is still enough to mark the teammate.
                    }
                }
            }
            names.remove("");
            NAMES.clear();
            NAMES.addAll(names);
            IDS.clear();
            IDS.addAll(ids);
        } catch (Exception halfWritten) {
            // Keep the previous roster until the launcher finishes writing.
        }
    }
}
