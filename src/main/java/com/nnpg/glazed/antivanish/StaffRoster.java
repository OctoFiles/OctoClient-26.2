package com.nnpg.glazed.antivanish;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.network.chat.Component;

public final class StaffRoster {
   public static final List<String> DEFAULT_NAMES = List.of(
      "FluffyMaster07",
      "archivePedro",
      "Munkerlich",
      "Frenk_Btw",
      "Napooo_",
      "auzzitech",
      "CryptoDaveYT",
      "W1zoX_",
      "ZEEF69",
      "Showered",
      "CaptainMoose35",
      "BobIsFound",
      "NoahvdAa",
      "0GSummer",
      "LzouzMP5",
      "PastaGamer08",
      "u_vv",
      "Owen1212055",
      "Splaterd",
      "Fallerfly",
      "Frwost",
      "bautiedgar",
      "Itszdeath",
      "DrDonutt"
   );
   private static final Set<Integer> STARS = new HashSet<>();
   private final Set<String> names = new HashSet<>();
   private final Set<String> starred = new HashSet<>();
   private boolean starsEnabled = true;

   public void setNames(Collection<String> values) {
      this.names.clear();
      if (values != null) {
         for (String value : values) {
            if (value != null && !value.isBlank()) {
               this.names.add(value.trim().toLowerCase(Locale.ROOT));
            }
         }
      }
   }

   public void setStarsEnabled(boolean enabled) {
      this.starsEnabled = enabled;
   }

   public void learnFromTab(String name, Component display) {
      if (name != null && display != null) {
         if (hasLeadingStar(display.getString())) {
            this.starred.add(name.toLowerCase(Locale.ROOT));
         }
      }
   }

   public boolean isStaffName(String name) {
      if (name == null) {
         return false;
      } else {
         String key = name.toLowerCase(Locale.ROOT);
         return this.names.contains(key) || this.starsEnabled && this.starred.contains(key);
      }
   }

   public void clearLearned() {
      this.starred.clear();
   }

   public static boolean hasLeadingStar(String text) {
      if (text != null && !text.isEmpty()) {
         String clean = AntiVanishText.stripLegacyCodes(text);
         int i = 0;

         while (i < clean.length()) {
            int cp = clean.codePointAt(i);
            i += Character.charCount(cp);
            if (!Character.isWhitespace(cp) && !Character.isSpaceChar(cp) && cp != 8203 && cp != 65039) {
               return STARS.contains(cp);
            }
         }

         return false;
      } else {
         return false;
      }
   }

   static {
      "★☆✦✧✪✯✰⭐".codePoints().forEach(STARS::add);
   }
}
