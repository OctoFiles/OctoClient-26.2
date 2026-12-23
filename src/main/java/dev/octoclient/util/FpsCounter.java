package dev.octoclient.util;

public final class FpsCounter {
   private static final FpsCounter INSTANCE = new FpsCounter();
   private static final long NANOS_PER_MS = 1000000L;
   private long windowStart = System.nanoTime();
   private long windowNanos = 500000000L;
   private int frames;
   private int fps;

   private FpsCounter() {
   }

   public static FpsCounter get() {
      return INSTANCE;
   }

   public void setWindowMillis(int millis) {
      this.windowNanos = (long)Math.max(50, millis) * 1000000L;
   }

   public void onFrame() {
      this.frames++;
      long now = System.nanoTime();
      long elapsed = now - this.windowStart;
      if (elapsed >= this.windowNanos) {
         this.fps = (int)Math.round((double)this.frames * 1.0E9 / (double)elapsed);
         this.frames = 0;
         this.windowStart = now;
      }
   }

   public int getFps() {
      return this.fps;
   }
}
