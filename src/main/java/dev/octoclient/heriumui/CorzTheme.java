package dev.octoclient.heriumui;

/** The eight Corz menu palettes. Only used by the Corz menu style. */
final class CorzTheme {
   static final String[] NAMES = new String[]{"Crimson", "Rose", "Amethyst", "Sapphire", "Ice", "Emerald", "Blaze", "Gold"};
   private static final int[] COLORS = new int[]{
      -2091988, -49766, -7722008, -14722049, -15415116, -15285163, -34278, -871137
   };
   private static int selected;

   private CorzTheme() {
   }

   static int accent() {
      return COLORS[selected] | 0xFF000000;
   }

   static int colorAt(int index) {
      return COLORS[Math.max(0, Math.min(COLORS.length - 1, index))] | 0xFF000000;
   }

   static int selected() {
      return selected;
   }

   static void select(int index) {
      if (index >= 0 && index < COLORS.length) {
         selected = index;
      }
   }
}
