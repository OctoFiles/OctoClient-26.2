package dev.octoclient.util;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class Ranks {
   private static final UUID DOCTOFROG = UUID.fromString("da2ef042-b12c-4da4-9605-17a17bb89ae3");
   private static final UUID VOIDWALKER120 = UUID.fromString("b50d1174-36fa-4390-bb78-d9204a200806");
   private static final UUID DOCTOCAPYBARA = UUID.fromString("cab4836d-c40c-4c9d-b6c6-9c6dd51aaad8");
   private static final Ranks.Rank HEAD_DEV_OWNER = new Ranks.Rank("HeadDev/Owner", -15798);
   private static final Ranks.Rank DEV_OWNER = new Ranks.Rank("Dev/Owner", -10177281);
   private static final Ranks.Rank OWNER = new Ranks.Rank("Owner", -38037);
   private static final Ranks.Rank ADMIN = new Ranks.Rank("Admin", -5011201);
   private static final Ranks.Rank DEV = new Ranks.Rank("Dev", -11675456);
   private static final Ranks.Rank STAFF = new Ranks.Rank("Staff", -7416213);
   private static final Map<UUID, Ranks.Rank> BY_ID = Map.of(DOCTOFROG, HEAD_DEV_OWNER, DOCTOCAPYBARA, DEV_OWNER, VOIDWALKER120, OWNER);
   private static final Map<String, Ranks.Rank> BY_NAME = Map.of("doctofrog", HEAD_DEV_OWNER, "doctocapybara", DEV_OWNER, "voidwalker120", OWNER);
   private static final Map<String, Ranks.Rank> BY_ROLE = Map.of(
      "owner", OWNER, "headdev", HEAD_DEV_OWNER, "dev", DEV, "developer", DEV, "admin", ADMIN, "staff", STAFF
   );

   private Ranks() {
   }

   public static Ranks.Rank of(UUID playerId, String playerName) {
      Ranks.Rank rank = playerId == null ? null : BY_ID.get(playerId);
      if (rank == null && playerName != null && !playerName.isEmpty()) {
         rank = BY_NAME.get(playerName.toLowerCase(Locale.ROOT));
      }

      return rank;
   }

   public static Ranks.Rank of(String playerName) {
      return of(null, playerName);
   }

   public static Ranks.Rank byRole(String role) {
      if (role != null && !role.isBlank()) {
         String key = role.trim().toLowerCase(Locale.ROOT).replace(" ", "").replace("/", "");
         if (!key.contains("owner")) {
            return BY_ROLE.get(key);
         } else {
            return !key.contains("head") && !key.contains("dev") ? (key.contains("developer") ? DEV_OWNER : OWNER) : HEAD_DEV_OWNER;
         }
      } else {
         return null;
      }
   }

   public static record Rank(String label, int color) {
   }
}
