package dev.beli.skylyrics.render;

final class SkyPalette {
   private SkyPalette() {
   }

   static float hue(int rgb) {
      float r = (float)(rgb >> 16 & 0xFF) / 255.0F;
      float g = (float)(rgb >> 8 & 0xFF) / 255.0F;
      float b = (float)(rgb & 0xFF) / 255.0F;
      float max = Math.max(r, Math.max(g, b));
      float d = max - Math.min(r, Math.min(g, b));
      if (d <= 0.0F) {
         return 0.0F;
      } else {
         float h = max == r ? (g - b) / d : (max == g ? 2.0F + (b - r) / d : 4.0F + (r - g) / d);
         h /= 6.0F;
         return h < 0.0F ? h + 1.0F : h;
      }
   }

   static float saturation(int rgb) {
      int r = rgb >> 16 & 0xFF;
      int g = rgb >> 8 & 0xFF;
      int b = rgb & 0xFF;
      int max = Math.max(r, Math.max(g, b));
      return max == 0 ? 0.0F : (float)(max - Math.min(r, Math.min(g, b))) / (float)max;
   }

   static int turnHue(int rgb, float turn) {
      int max = Math.max(rgb >> 16 & 0xFF, Math.max(rgb >> 8 & 0xFF, rgb & 0xFF));
      float h = hue(rgb) + turn;
      return hsv(h - (float)Math.floor((double)h), saturation(rgb), (float)max / 255.0F);
   }

   static int recolor(int base, int reference, int tint, float amount) {
      return SkyEffects.mix(base, turnHue(base, hue(tint) - hue(reference)), amount);
   }

   static float follow(int tint) {
      return Math.min(1.0F, saturation(tint) * 3.0F);
   }

   private static int hsv(float h, float s, float v) {
      float h6 = h * 6.0F;
      int sector = (int)h6 % 6;
      float f = h6 - (float)((int)h6);
      float p = v * (1.0F - s);
      float q = v * (1.0F - s * f);
      float t = v * (1.0F - s * (1.0F - f));
      float r;
      float g;
      float b;
      switch (sector) {
         case 0:
            r = v;
            g = t;
            b = p;
            break;
         case 1:
            r = q;
            g = v;
            b = p;
            break;
         case 2:
            r = p;
            g = v;
            b = t;
            break;
         case 3:
            r = p;
            g = q;
            b = v;
            break;
         case 4:
            r = t;
            g = p;
            b = v;
            break;
         default:
            r = v;
            g = p;
            b = q;
      }

      return Math.round(r * 255.0F) << 16 | Math.round(g * 255.0F) << 8 | Math.round(b * 255.0F);
   }
}
