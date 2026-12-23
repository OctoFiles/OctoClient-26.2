package dev.octoclient.util;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.resources.Identifier;

public final class NameBadges {
   public static final Identifier FONT = Identifier.fromNamespaceAndPath("octoclient", "badges");
   private static final UUID DOCTOFROG = UUID.fromString("da2ef042-b12c-4da4-9605-17a17bb89ae3");
   private static final UUID VOIDWALKER120 = UUID.fromString("b50d1174-36fa-4390-bb78-d9204a200806");
   private static final UUID DOCTOCAPYBARA = UUID.fromString("cab4836d-c40c-4c9d-b6c6-9c6dd51aaad8");
   private static final Map<UUID, Character> BADGES = Map.of(DOCTOFROG, '\ue020', VOIDWALKER120, '\ue021', DOCTOCAPYBARA, '\ue022');
   private static final Map<String, Character> NAME_BADGES = Map.of("doctofrog", '\ue020', "voidwalker120", '\ue021', "doctocapybara", '\ue022');

   private NameBadges() {
   }

   public static Component mark(UUID playerId) {
      return mark(playerId, null);
   }

   public static Component mark(UUID playerId, String playerName) {
      Character glyph = playerId == null ? null : BADGES.get(playerId);
      if (glyph == null && playerName != null && !playerName.isEmpty()) {
         glyph = NAME_BADGES.get(playerName.toLowerCase(Locale.ROOT));
      }

      return glyph == null ? null : Component.literal(glyph + " ").withStyle(Style.EMPTY.withFont(new Resource(FONT)));
   }

   public static Component prefix(UUID playerId, Component name) {
      return prefix(playerId, null, name);
   }

   public static Component prefix(UUID playerId, String playerName, Component name) {
      Component mark = mark(playerId, playerName);
      if (mark != null && name != null) {
         MutableComponent result = Component.empty();
         result.append(mark);
         result.append(name);
         return result;
      } else {
         return name;
      }
   }
}
