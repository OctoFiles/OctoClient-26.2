package dev.octoclient.util;

import java.util.List;
import java.util.Locale;

/** Names of bundled client mods whose translation and keybind keys must look unknown to server probes. */
public final class ProbeStrings {
   private static final List<String> BLOCKED_PARTS = List.of(
      "meteor",
      "anticope",
      "rejects",
      "glazed",
      "purxiy",
      "joru",
      "baritone",
      "wurst",
      "liquidbounce",
      "thunderhack",
      "octoclient"
   );
   private static final List<String> ALLOWED_KEYS = List.of(
      "menu.octoclient.cosmetics",
      "octoclient.page.credits",
      "category.octoclient",
      "category.octoclient.free_look"
   );

   private ProbeStrings() {
   }

   public static boolean blocked(String key) {
      if (key == null || key.isEmpty()) {
         return false;
      }

      if (ALLOWED_KEYS.contains(key)) {
         return false;
      }

      String lower = key.toLowerCase(Locale.ROOT);
      if (lower.startsWith("key.octoclient") || lower.startsWith("key.category.octoclient")) {
         return false;
      }

      for (String part : BLOCKED_PARTS) {
         if (lower.contains(part)) {
            return true;
         }
      }

      return false;
   }
}
