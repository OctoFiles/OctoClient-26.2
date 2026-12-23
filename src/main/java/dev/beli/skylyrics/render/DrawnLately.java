package dev.beli.skylyrics.render;

final class DrawnLately {
   static final long QUICK_NS = 250000000L;
   static final long MOST_NS = 1000000000L;

   private DrawnLately() {
   }

   static boolean drawn(long now, long at, long before) {
      if (at == 0L) {
         return false;
      } else {
         long window = Math.max(250000000L, Math.min(2L * (at - before), 1000000000L));
         return now - at <= window;
      }
   }
}
