package dev.beli.skylyrics.render;

import java.util.function.LongSupplier;
import org.joml.Vector3f;

public final class LyricsInView {
   private static final long HOLD_NS = 300000000L;
   private static long seenAt = Long.MIN_VALUE;
   static LongSupplier clock = System::nanoTime;
   static final float CULL_MARGIN = 0.3F;

   private LyricsInView() {
   }

   public static void check(Vector3f centre, float halfW, float halfH) {
      float margin = onScreen() ? 0.12F : 0.0F;
      if (ScreenLayer.inView(centre, halfW, halfH, margin)) {
         seenAt = clock.getAsLong();
      }
   }

   static boolean worthDrawing(Vector3f centre, float halfW, float halfH) {
      return !ScreenLayer.ready() || ScreenLayer.inView(centre, halfW, halfH, 0.3F);
   }

   public static boolean onScreen() {
      return seenAt != Long.MIN_VALUE && clock.getAsLong() - seenAt < 300000000L;
   }
}
