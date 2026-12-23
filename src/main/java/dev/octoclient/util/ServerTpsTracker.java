package dev.octoclient.util;

public final class ServerTpsTracker {
   private static long lastGameTime = -1L;
   private static long lastPacketNanos;
   private static double smoothedTps = 20.0;
   private static int samples;

   private ServerTpsTracker() {
   }

   public static synchronized void onTimeUpdate(long gameTime) {
      long now = System.nanoTime();
      if (lastGameTime >= 0L && lastPacketNanos > 0L) {
         long tickDelta = gameTime - lastGameTime;
         double elapsedSeconds = (double)(now - lastPacketNanos) / 1.0E9;
         if (tickDelta > 0L && elapsedSeconds >= 0.1 && elapsedSeconds <= 10.0) {
            double measured = Math.min(20.0, (double)tickDelta / elapsedSeconds);
            smoothedTps = samples == 0 ? measured : smoothedTps * 0.65 + measured * 0.35;
            samples++;
         } else if (tickDelta <= 0L || elapsedSeconds > 10.0) {
            samples = 0;
         }
      }

      lastGameTime = gameTime;
      lastPacketNanos = now;
   }

   public static synchronized double getTps() {
      return samples != 0 && System.nanoTime() - lastPacketNanos <= 5000000000L ? smoothedTps : -1.0;
   }
}
