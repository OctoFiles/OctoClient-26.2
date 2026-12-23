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

public final class PartyRoster {
   private static final Path FILE = ConfigManager.MAIN_CONFIG.resolveSibling("octoclient_party.json");
   private static final long REFRESH_MS = 1000L;
   private static final Set<String> NAMES = new LinkedHashSet<>();
   private static final Set<UUID> IDS = new LinkedHashSet<>();
   private static long lastRead = -1L;

   private PartyRoster() {
   }

   public static boolean contains(String playerName, UUID playerId) {
      refresh();
      return playerName != null && NAMES.contains(playerName.toLowerCase(Locale.ROOT)) ? true : playerId != null && IDS.contains(playerId);
   }

   private static void refresh() {
      long now = System.currentTimeMillis();
      if (now - lastRead >= 1000L) {
         lastRead = now;
         if (!Files.isRegularFile(FILE)) {
            NAMES.clear();
            IDS.clear();
         } else {
            try {
               String json = Files.readString(FILE);
               JsonElement parsed = JsonParser.parseString(json);
               JsonArray members;
               if (parsed.isJsonArray()) {
                  members = parsed.getAsJsonArray();
               } else {
                  if (!parsed.isJsonObject()) {
                     return;
                  }

                  JsonObject root = parsed.getAsJsonObject();
                  members = root.has("members") && root.get("members").isJsonArray() ? root.getAsJsonArray("members") : new JsonArray();
               }

               Set<String> names = new LinkedHashSet<>();
               Set<UUID> ids = new LinkedHashSet<>();

               for (JsonElement element : members) {
                  if (element.isJsonPrimitive()) {
                     names.add(element.getAsString().trim().toLowerCase(Locale.ROOT));
                  } else if (element.isJsonObject()) {
                     JsonObject member = element.getAsJsonObject();
                     if (member.has("name") && member.get("name").isJsonPrimitive()) {
                        names.add(member.get("name").getAsString().trim().toLowerCase(Locale.ROOT));
                     }

                     if (member.has("uuid") && member.get("uuid").isJsonPrimitive()) {
                        try {
                           ids.add(UUID.fromString(member.get("uuid").getAsString()));
                        } catch (IllegalArgumentException var11) {
                        }
                     }
                  }
               }

               names.remove("");
               NAMES.clear();
               NAMES.addAll(names);
               IDS.clear();
               IDS.addAll(ids);
            } catch (Exception var12) {
            }
         }
      }
   }
}
