package dev.beli.skylyrics.render;

import org.joml.Vector4f;

public final class SkyTint {
   static final float AMOUNT = 0.6F;
   static final float WORDS_ELEVATION = 20.0F;
   private static final int DARKEST = 8;
   private static final int DARK_FADE = 24;
   private static int fog = 8365823;
   private static int painted;
   private static float paintedAmount;

   private SkyTint() {
   }

   public static void fog(Vector4f rgba) {
      fog = Math.round(SkyColors.clamp01(rgba.x) * 255.0F) << 16
         | Math.round(SkyColors.clamp01(rgba.y) * 255.0F) << 8
         | Math.round(SkyColors.clamp01(rgba.z) * 255.0F);
   }

   static void painted(int rgb, float amount) {
      painted = rgb;
      paintedAmount = amount;
   }

   static int sky() {
      return SkyColors.mix(fog, painted, paintedAmount);
   }

   static int tint(int rgb, int sky, float amount) {
      int r = sky >> 16 & 0xFF;
      int g = sky >> 8 & 0xFF;
      int b = sky & 0xFF;
      int max = Math.max(r, Math.max(g, b));
      int min = Math.min(r, Math.min(g, b));
      if (max <= 8) {
         return rgb;
      } else {
         float saturation = (float)Math.sqrt((double)((float)(max - min) / (float)max)) * SkyColors.clamp01((float)(max - 8) / 24.0F);
         int bright = SkyColors.scale(sky, 255.0F / (float)max);
         int mixed = SkyColors.mix(rgb, bright, amount * saturation);
         float lost = Math.max(1.0F, SkyColors.luma(rgb) / Math.max(1.0F, SkyColors.luma(mixed)));
         return SkyColors.scale(mixed, (float)Math.sqrt((double)lost));
      }
   }
}
