package dev.beli.skylyrics.dev;

import java.util.Locale;

final class TimedLrc {
   private TimedLrc() {
   }

   static String of(String arg, int stepMs, long lengthMs) {
      if (stepMs <= 0) {
         throw new IllegalArgumentException("step must be above 0 ms: " + stepMs);
      } else {
         String[] parts = arg.split("\\s*\\|\\s*");
         if (parts.length == 0) {
            parts = new String[]{""};
         }

         StringBuilder lrc = new StringBuilder();
         long ms = 0L;

         for (int i = 0; ms < lengthMs; ms += (long)stepMs) {
            lrc.append(String.format(Locale.ROOT, "[%02d:%02d.%02d]%s%n", ms / 60000L, ms / 1000L % 60L, ms / 10L % 100L, parts[i % parts.length]));
            i++;
         }

         return lrc.toString();
      }
   }
}
