package dev.octoclient.heriumui;

/** Herium look values: one purple accent, dark window, no rainbow cycling. */
final class Theme {
   private static final int ACCENT = 0xFF8B5CF6;
   private static final float ANIMATION = 1.0F;

   private Theme() {
   }

   static int accent() {
      return ACCENT;
   }

   static int accent(double offset) {
      return ACCENT;
   }

   static boolean liquidGlass() {
      return false;
   }

   static boolean shimmer() {
      return false;
   }

   static int glassTint() {
      return mix(724241, accent(), 0.27F);
   }

   static int glassRim() {
      return mix(16777215, accent(), 0.37F);
   }

   private static int mix(int from, int to, float amount) {
      int r = Math.round((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * amount);
      int g = Math.round((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * amount);
      int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * amount);
      return r << 16 | g << 8 | b;
   }

   static int opacity(int base) {
      return base;
   }

   static int tint(int base) {
      return base;
   }

   static float animationSpeed() {
      return ANIMATION;
   }

   static String label(String value) {
      return value;
   }
}
