package dev.octoclient.util;

public final class Anim {
   private Anim() {
   }

   public static float approach(float current, float target, float speed, float partialTicks) {
      float clampedSpeed = clamp01(speed);
      float factor = 1.0F - (float)Math.pow((double)(1.0F - clampedSpeed), (double)(Math.max(partialTicks, 1.0E-4F) * 20.0F));
      return current + (target - current) * factor;
   }

   public static float lerp(float from, float to, float t) {
      return from + (to - from) * t;
   }

   public static int lerp(int from, int to, float t) {
      return Math.round((float)from + (float)(to - from) * t);
   }

   public static float clamp(float v, float min, float max) {
      return Math.max(min, Math.min(max, v));
   }

   public static float clamp01(float v) {
      return clamp(v, 0.0F, 1.0F);
   }

   public static float easeOut(float t) {
      float p = clamp01(t);
      return 1.0F - (1.0F - p) * (1.0F - p) * (1.0F - p);
   }

   public static float easeOutQuad(float t) {
      float p = clamp01(t);
      return 1.0F - (1.0F - p) * (1.0F - p);
   }

   public static float easeOutQuart(float t) {
      float p = clamp01(t);
      return 1.0F - (float)Math.pow((double)(1.0F - p), 4.0);
   }

   public static float easeOutQuint(float t) {
      float p = clamp01(t);
      return 1.0F - (float)Math.pow((double)(1.0F - p), 5.0);
   }

   public static float easeInOut(float t) {
      float p = clamp01(t);
      return p < 0.5F ? 4.0F * p * p * p : 1.0F - (float)Math.pow((double)(-2.0F * p + 2.0F), 3.0) / 2.0F;
   }

   public static float easeInOutBack(float t) {
      float p = clamp01(t);
      float c1 = 1.70158F;
      float c2 = c1 * 1.525F;
      return p < 0.5F
         ? (float)(Math.pow((double)(2.0F * p), 2.0) * (double)((c2 + 1.0F) * 2.0F * p - c2)) / 2.0F
         : (float)(Math.pow((double)(2.0F * p - 2.0F), 2.0) * (double)((c2 + 1.0F) * (p * 2.0F - 2.0F) + c2) + 2.0) / 2.0F;
   }

   public static float easeOutBack(float t) {
      float p = clamp01(t);
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      float q = p - 1.0F;
      return 1.0F + c3 * q * q * q + c1 * q * q;
   }

   public static float easeOutElastic(float t) {
      float p = clamp01(t);
      if (p == 0.0F) {
         return 0.0F;
      } else if (p == 1.0F) {
         return 1.0F;
      } else {
         float c4 = (float) (Math.PI * 2.0 / 3.0);
         return (float)Math.pow(2.0, (double)(-10.0F * p)) * (float)Math.sin((double)((p * 10.0F - 0.75F) * c4)) + 1.0F;
      }
   }

   public static float easeOutExpo(float t) {
      float p = clamp01(t);
      return p >= 1.0F ? 1.0F : 1.0F - (float)Math.pow(2.0, (double)(-10.0F * p));
   }

   public static float smoothstep(float t) {
      float p = clamp01(t);
      return p * p * (3.0F - 2.0F * p);
   }

   public static float smootherstep(float t) {
      float p = clamp01(t);
      return p * p * p * (p * (6.0F * p - 15.0F) + 10.0F);
   }
}
