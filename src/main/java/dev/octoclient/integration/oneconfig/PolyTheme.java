package dev.octoclient.integration.oneconfig;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class PolyTheme {
   public static final String COMPOSER = "Composer";
   public static final String POLYFROSTED = "Polyfrosted";
   public static final String POLYGLASS = "Polyglass";
   public static final String MINECRAFT = "Minecraft";
   public static final String CATPPUCCIN = "Catppuccin";
   public static final String NORD = "Nord";
   public static final List<String> STYLES = List.of("Polyfrosted", "Polyglass", "Minecraft", "Catppuccin", "Nord", "Composer");
   private static final String REGISTRY = "org.polyfrost.oneconfig.internal.ui.themes.ThemeRegistry";
   private static final String CARD_BG = "getModCardBackground-0d7_KjU";
   private static final String BORDER = "getBorderColor-0d7_KjU";
   private static final String TEXT = "getTextColor-0d7_KjU";
   private static final String TEXT_MUTED = "getTextColorSecondary-0d7_KjU";
   private static final Map<String, int[]> CACHE = new ConcurrentHashMap<>();
   private static final int CACHE_LIMIT = 64;

   private PolyTheme() {
   }

   public static boolean isThemeStyle(String style) {
      return style != null && STYLES.contains(style);
   }

   public static PolyTheme.Surface surface(String style) {
      if ("Polyfrosted".equals(style)) {
         return PolyTheme.Surface.FROSTED;
      } else if ("Polyglass".equals(style)) {
         return PolyTheme.Surface.CLEAR;
      } else {
         return "Composer".equals(style) ? PolyTheme.Surface.SMOKED : PolyTheme.Surface.PLATE;
      }
   }

   public static int[] colors(String style) {
      if (!isThemeStyle(style)) {
         return null;
      } else {
         Object theme;
         try {
            theme = resolve(style);
         } catch (Throwable var6) {
            return null;
         }

         if (theme == null) {
            return null;
         } else {
            String key = style + "|" + theme.getClass().getName() + "|" + name(theme);
            int[] cached = CACHE.get(key);
            if (cached != null) {
               return cached;
            } else {
               try {
                  int[] colors = new int[]{
                     argb(theme, "getModCardBackground-0d7_KjU"),
                     argb(theme, "getBorderColor-0d7_KjU"),
                     argb(theme, "getTextColor-0d7_KjU"),
                     argb(theme, "getTextColorSecondary-0d7_KjU")
                  };
                  if (CACHE.size() > 64) {
                     CACHE.clear();
                  }

                  CACHE.put(key, colors);
                  return colors;
               } catch (Throwable var5) {
                  return null;
               }
            }
         }
      }
   }

   public static void report() {
      StringBuilder line = new StringBuilder("[OctoClient] OneConfig palettes:");

      for (String style : STYLES) {
         int[] colors = colors(style);
         line.append(' ').append(style).append('=');
         line.append(colors == null ? "unavailable" : String.format("#%08X", colors[0]));
      }

      System.out.println(line);
   }

   private static Object resolve(String style) throws ReflectiveOperationException {
      Class<?> registry = Class.forName("org.polyfrost.oneconfig.internal.ui.themes.ThemeRegistry");
      Object instance = registry.getField("INSTANCE").get(null);
      Object active = registry.getMethod("getActiveTheme$internal").invoke(instance);
      if ("Composer".equals(style)) {
         return active;
      } else if (!(registry.getMethod("getRegistry$internal").invoke(instance) instanceof Iterable<?> themes)) {
         return null;
      } else {
         boolean activeLight = active != null && lower(name(active)).contains("light");
         String preferred = "Catppuccin".equals(style) ? "mocha" : "dark";
         String fallback = "Catppuccin".equals(style) ? "latte" : "light";
         Object best = null;
         Object worst = null;
         Object first = null;

         for (Object theme : themes) {
            String themeName = lower(name(theme));
            if (themeName != null && themeName.startsWith(lower(style))) {
               if (first == null) {
                  first = theme;
               }

               String want = activeLight ? fallback : preferred;
               String avoid = activeLight ? preferred : fallback;
               if (themeName.contains(want) && best == null) {
                  best = theme;
               } else if (themeName.contains(avoid) && worst == null) {
                  worst = theme;
               }
            }
         }

         if (best != null) {
            return best;
         } else {
            return first != null ? first : worst;
         }
      }
   }

   private static String name(Object theme) {
      try {
         Object value = theme.getClass().getMethod("getName").invoke(theme);
         return value == null ? null : value.toString();
      } catch (Throwable var2) {
         return null;
      }
   }

   private static String lower(String value) {
      return value == null ? null : value.toLowerCase(Locale.ROOT);
   }

   private static int argb(Object theme, String getter) throws ReflectiveOperationException {
      long packed = ((Number)theme.getClass().getMethod(getter).invoke(theme)).longValue();
      return (int)(packed >>> 32);
   }

   public static enum Surface {
      PLATE,
      FROSTED,
      CLEAR,
      SMOKED;
   }
}
