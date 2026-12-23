package dev.beli.skylyrics.render;

public final class SkyClock {
   private static final double TWO_PI = Math.PI * 2;

   private SkyClock() {
   }

   public static float cycle(long nanos, long periodNs) {
      float c = (float)Math.floorMod(nanos, periodNs) / (float)periodNs;
      return c < 1.0F ? c : 0.0F;
   }

   static float phase(double time, double rate, double offset) {
      double p = (time * rate + offset) % (Math.PI * 2);
      return (float)(p < 0.0 ? p + (Math.PI * 2) : p);
   }
}
