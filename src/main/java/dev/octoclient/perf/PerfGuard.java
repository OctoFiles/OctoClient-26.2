package dev.octoclient.perf;

import net.minecraft.client.Minecraft;

/**
 * Watches the frame rate and switches the costly menu effects to their cheap
 * path on weak PCs. It turns on below 48 fps and off again above 58 fps, so it
 * does not flip back and forth.
 */
public final class PerfGuard {
   private static final long WINDOW_NANOS = 1_500_000_000L;
   private static final double LOW_FPS = 48.0;
   private static final double HIGH_FPS = 58.0;
   private static long lastFrame;
   private static long windowStart;
   private static int frames;
   private static int lowWindows;
   private static int highWindows;
   private static volatile boolean lowPower;

   private PerfGuard() {
   }

   public static boolean lowPower() {
      return lowPower;
   }

   public static void onFrame() {
      long now = System.nanoTime();
      long previous = lastFrame;
      lastFrame = now;
      if (previous == 0L) {
         windowStart = now;
         return;
      }

      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft == null || minecraft.level == null || minecraft.gui == null || minecraft.gui.screen() != null) {
         frames = 0;
         windowStart = now;
         return;
      }

      frames++;
      long elapsed = now - windowStart;
      if (elapsed >= WINDOW_NANOS) {
         double fps = (double)frames * 1.0E9 / (double)elapsed;
         frames = 0;
         windowStart = now;
         if (fps < LOW_FPS) {
            lowWindows++;
            highWindows = 0;
            if (lowWindows >= 2) {
               lowPower = true;
            }
         } else if (fps > HIGH_FPS) {
            highWindows++;
            lowWindows = 0;
            if (highWindows >= 3) {
               lowPower = false;
            }
         } else {
            lowWindows = 0;
            highWindows = 0;
         }
      }
   }
}
