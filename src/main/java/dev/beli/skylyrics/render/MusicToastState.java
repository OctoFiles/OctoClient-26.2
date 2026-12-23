package dev.beli.skylyrics.render;

public final class MusicToastState {
   static final long WINDOW_NANOS = 500000000L;
   private static volatile long lastDraw;
   private static volatile boolean seen;

   private MusicToastState() {
   }

   public static void drawn() {
      lastDraw = System.nanoTime();
      seen = true;
   }

   public static boolean showing() {
      return showing(seen, lastDraw, System.nanoTime());
   }

   static boolean showing(boolean seen, long lastDrawNanos, long nowNanos) {
      return seen && nowNanos - lastDrawNanos <= 500000000L;
   }
}
