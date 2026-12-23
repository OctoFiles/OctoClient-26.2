package dev.octoclient.integration.oneconfig;

import dev.octoclient.module.settings.ClientSettings;

/**
 * Pushes the "RShift Button Color" setting into the compiled RightShift menu.
 * The menu keeps its accent colors in static fields of OctoMenuKt; the mixin
 * OctoMenuAccentMixin makes those fields writable and re-applies them here.
 */
public final class MenuAccent {
   private static final int STOCK_ACCENT = -1643019;
   private static final int DARK_INK = -15657444;
   private static final int LIGHT_INK = -1;
   private static int logged = Integer.MIN_VALUE;

   private MenuAccent() {
   }

   /** Compose stores a sRGB color as the ARGB bytes in the upper half of a long. */
   public static long pack(int argb) {
      return (argb & 0xFFFFFFFFL) << 32;
   }

   public static int accentArgb() {
      return ClientSettings.menuButtonAccentArgb();
   }

   public static int inkArgb() {
      return inkFor(accentArgb());
   }

   public static void apply() {
      int accent = accentArgb();
      if (accent == logged) {
         return;
      }

      try {
         java.lang.reflect.Method recolor = Class.forName("dev.octoclient.menu.OctoMenuKt").getDeclaredMethod("octoclient$recolor");
         recolor.setAccessible(true);
         recolor.invoke(null);
         logged = accent;
         System.out.println("[OctoClient] RShift button color: " + Integer.toHexString(accent));
      } catch (Throwable t) {
         System.err.println("[OctoClient] could not color the RShift menu buttons: " + t);
      }
   }

   private static int inkFor(int argb) {
      double r = ((argb >> 16) & 0xFF) / 255.0;
      double g = ((argb >> 8) & 0xFF) / 255.0;
      double b = (argb & 0xFF) / 255.0;
      double luminance = 0.2126 * r + 0.7152 * g + 0.0722 * b;
      return luminance > 0.5 ? DARK_INK : LIGHT_INK;
   }
}
