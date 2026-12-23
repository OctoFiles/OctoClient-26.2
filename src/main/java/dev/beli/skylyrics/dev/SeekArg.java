package dev.beli.skylyrics.dev;

final class SeekArg {
   private SeekArg() {
   }

   static long targetMs(String arg, long nowMs, long lengthMs) {
      boolean relative = arg.startsWith("+") || arg.startsWith("-");

      double seconds;
      try {
         seconds = Double.parseDouble(arg);
      } catch (NumberFormatException var12) {
         throw new IllegalArgumentException("seek needs seconds like 12.5, -3 or +3: '" + arg + "'", var12);
      }

      if (!Double.isFinite(seconds)) {
         throw new IllegalArgumentException("seek needs seconds like 12.5, -3 or +3: '" + arg + "'");
      } else {
         long ms = Math.round(seconds * 1000.0);
         long target = relative ? nowMs + ms : ms;
         return Math.max(0L, Math.min(target, lengthMs - 1L));
      }
   }
}
