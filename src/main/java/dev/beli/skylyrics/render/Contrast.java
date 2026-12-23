package dev.beli.skylyrics.render;

final class Contrast {
   static final double FLOOR = 3.0;
   private static final double[] LINEAR = new double[256];

   private Contrast() {
   }

   static double luminance(int rgb) {
      return 0.2126 * LINEAR[rgb >> 16 & 0xFF] + 0.7152 * LINEAR[rgb >> 8 & 0xFF] + 0.0722 * LINEAR[rgb & 0xFF];
   }

   static double ratio(int a, int b) {
      double x = luminance(a);
      double y = luminance(b);
      return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
   }

   static int over(int argb, int below) {
      float a = (float)(argb >>> 24) / 255.0F;
      int r = Math.round((float)(argb >> 16 & 0xFF) * a + (float)(below >> 16 & 0xFF) * (1.0F - a));
      int g = Math.round((float)(argb >> 8 & 0xFF) * a + (float)(below >> 8 & 0xFF) * (1.0F - a));
      int b = Math.round((float)(argb & 0xFF) * a + (float)(below & 0xFF) * (1.0F - a));
      return r << 16 | g << 8 | b;
   }

   static int deepen(int rgb, int text, double floor) {
      rgb &= 16777215;
      if (ratio(text, rgb) >= floor) {
         return rgb;
      } else {
         float lo = 0.0F;
         float hi = 1.0F;

         for (int i = 0; i < 16; i++) {
            float k = (lo + hi) / 2.0F;
            if (ratio(text, scaled(rgb, k)) >= floor) {
               lo = k;
            } else {
               hi = k;
            }
         }

         return scaled(rgb, lo);
      }
   }

   static int lighten(int rgb, int behind, double floor) {
      rgb &= 16777215;
      if (ratio(rgb, behind) >= floor) {
         return rgb;
      } else {
         float lo = 0.0F;
         float hi = 1.0F;

         for (int i = 0; i < 16; i++) {
            float t = (lo + hi) / 2.0F;
            if (ratio(mixWhite(rgb, t), behind) >= floor) {
               hi = t;
            } else {
               lo = t;
            }
         }

         return mixWhite(rgb, hi);
      }
   }

   private static int scaled(int rgb, float k) {
      return (int)((float)(rgb >> 16 & 0xFF) * k) << 16 | (int)((float)(rgb >> 8 & 0xFF) * k) << 8 | (int)((float)(rgb & 0xFF) * k);
   }

   private static int mixWhite(int rgb, float t) {
      int r = rgb >> 16 & 0xFF;
      int g = rgb >> 8 & 0xFF;
      int b = rgb & 0xFF;
      return Math.round((float)r + (float)(255 - r) * t) << 16 | Math.round((float)g + (float)(255 - g) * t) << 8 | Math.round((float)b + (float)(255 - b) * t);
   }

   static {
      for (int i = 0; i < 256; i++) {
         double c = (double)i / 255.0;
         LINEAR[i] = c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
      }
   }
}
