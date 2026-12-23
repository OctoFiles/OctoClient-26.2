package dev.beli.skylyrics.render;

final class SkyColors {
   private SkyColors() {
   }

   static float clamp01(float v) {
      return v < 0.0F ? 0.0F : Math.min(v, 1.0F);
   }

   static float smooth(float x) {
      float t = clamp01(x);
      return t * t * (3.0F - 2.0F * t);
   }

   static int argb(int rgb, float alpha) {
      return Math.round(clamp01(alpha) * 255.0F) << 24 | rgb & 16777215;
   }

   static int mix(int a, int b, float t) {
      float k = clamp01(t);
      int r = Math.round((float)(a >> 16 & 0xFF) * (1.0F - k) + (float)(b >> 16 & 0xFF) * k);
      int g = Math.round((float)(a >> 8 & 0xFF) * (1.0F - k) + (float)(b >> 8 & 0xFF) * k);
      int bl = Math.round((float)(a & 0xFF) * (1.0F - k) + (float)(b & 0xFF) * k);
      return r << 16 | g << 8 | bl;
   }

   static int scale(int rgb, float k) {
      int r = Math.min(255, Math.round((float)(rgb >> 16 & 0xFF) * Math.max(0.0F, k)));
      int g = Math.min(255, Math.round((float)(rgb >> 8 & 0xFF) * Math.max(0.0F, k)));
      int b = Math.min(255, Math.round((float)(rgb & 0xFF) * Math.max(0.0F, k)));
      return r << 16 | g << 8 | b;
   }

   static float luma(int rgb) {
      return 0.299F * (float)(rgb >> 16 & 0xFF) + 0.587F * (float)(rgb >> 8 & 0xFF) + 0.114F * (float)(rgb & 0xFF);
   }

   static int add(int a, int b) {
      int r = Math.min(255, (a >> 16 & 0xFF) + (b >> 16 & 0xFF));
      int g = Math.min(255, (a >> 8 & 0xFF) + (b >> 8 & 0xFF));
      int bl = Math.min(255, (a & 0xFF) + (b & 0xFF));
      return r << 16 | g << 8 | bl;
   }

   static int sub(int a, int b) {
      int r = Math.max(0, (a >> 16 & 0xFF) - (b >> 16 & 0xFF));
      int g = Math.max(0, (a >> 8 & 0xFF) - (b >> 8 & 0xFF));
      int bl = Math.max(0, (a & 0xFF) - (b & 0xFF));
      return r << 16 | g << 8 | bl;
   }

   static int ramp(float[] at, int[] colors, float t) {
      if (t <= at[0]) {
         return colors[0];
      } else {
         for (int i = 1; i < at.length; i++) {
            if (t <= at[i]) {
               return mix(colors[i - 1], colors[i], (t - at[i - 1]) / (at[i] - at[i - 1]));
            }
         }

         return colors[colors.length - 1];
      }
   }

   static float ramp(float[] at, float[] values, float t) {
      if (t <= at[0]) {
         return values[0];
      } else {
         for (int i = 1; i < at.length; i++) {
            if (t <= at[i]) {
               float k = (t - at[i - 1]) / (at[i] - at[i - 1]);
               return values[i - 1] + (values[i] - values[i - 1]) * k;
            }
         }

         return values[values.length - 1];
      }
   }

   static float hash(int n) {
      int h = n * 668265261;
      h ^= h >>> 15;
      h *= -2048144789;
      h ^= h >>> 13;
      return (float)(h >>> 8) / 1.6777216E7F;
   }

   static float noise(float x, float y, int seed) {
      int ix = (int)Math.floor((double)x);
      int iy = (int)Math.floor((double)y);
      float fx = smooth(x - (float)ix);
      float fy = smooth(y - (float)iy);
      float a = hash(ix * 73856093 ^ iy * 19349663 ^ seed);
      float b = hash((ix + 1) * 73856093 ^ iy * 19349663 ^ seed);
      float c = hash(ix * 73856093 ^ (iy + 1) * 19349663 ^ seed);
      float d = hash((ix + 1) * 73856093 ^ (iy + 1) * 19349663 ^ seed);
      return a + (b - a) * fx + (c + (d - c) * fx - (a + (b - a) * fx)) * fy;
   }

   static float noise(float x, float y, int seed, int period) {
      int fl = (int)Math.floor((double)x);
      int iy = (int)Math.floor((double)y);
      int ix = Math.floorMod(fl, period);
      int jx = (ix + 1) % period;
      float fx = smooth(x - (float)fl);
      float fy = smooth(y - (float)iy);
      float a = hash(ix * 73856093 ^ iy * 19349663 ^ seed);
      float b = hash(jx * 73856093 ^ iy * 19349663 ^ seed);
      float c = hash(ix * 73856093 ^ (iy + 1) * 19349663 ^ seed);
      float d = hash(jx * 73856093 ^ (iy + 1) * 19349663 ^ seed);
      return a + (b - a) * fx + (c + (d - c) * fx - (a + (b - a) * fx)) * fy;
   }
}
