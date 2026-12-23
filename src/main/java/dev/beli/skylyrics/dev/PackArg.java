package dev.beli.skylyrics.dev;

import java.util.Locale;

final class PackArg {
   private PackArg() {
   }

   static PackArg.Pack parse(String arg) {
      String[] parts = arg.strip().split("\\s+");
      if (parts.length == 2 && !parts[0].isEmpty()) {
         return new PackArg.Pack(parts[0], onOff(parts[1]));
      } else {
         throw new IllegalArgumentException("pack needs an id and on or off, like 'pack high_contrast on': '" + arg + "'");
      }
   }

   static boolean onOff(String word) {
      String var1 = word.strip().toLowerCase(Locale.ROOT);

      return switch (var1) {
         case "on", "true" -> true;
         case "off", "false" -> false;
         default -> throw new IllegalArgumentException("on or off: '" + word + "'");
      };
   }

   static record Pack(String id, boolean on) {
   }
}
