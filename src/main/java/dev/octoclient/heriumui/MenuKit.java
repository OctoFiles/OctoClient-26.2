package dev.octoclient.heriumui;

import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Herium menu helpers: colors, text fitting, tooltips and icons. */
final class MenuKit {
   private static final Map<String, Float> WIDTHS = lru(6000);
   private static final Map<String, String> FITS = lru(2000);
   private static final Map<String, List<String>> WRAPS = lru(600);

   private MenuKit() {
   }

   private static <V> Map<String, V> lru(final int max) {
      return new LinkedHashMap<String, V>(256, 0.75F, true) {
         @Override
         protected boolean removeEldestEntry(Map.Entry<String, V> eldest) {
            return this.size() > max;
         }
      };
   }

   static int accent() {
      return 0xFF000000 | Theme.accent();
   }

   static int alpha(int color, float opacity) {
      int a = Math.round((color >>> 24) * Math.max(0.0F, Math.min(1.0F, opacity)));
      return a << 24 | color & 16777215;
   }

   static int withAlpha(int rgb, int alpha) {
      return (Math.max(0, Math.min(255, alpha)) & 0xFF) << 24 | rgb & 16777215;
   }

   static int lerp(int from, int to, float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      int a0 = from >>> 24;
      int r0 = from >> 16 & 0xFF;
      int g0 = from >> 8 & 0xFF;
      int b0 = from & 0xFF;
      int a1 = to >>> 24;
      int r1 = to >> 16 & 0xFF;
      int g1 = to >> 8 & 0xFF;
      int b1 = to & 0xFF;
      return Math.round(a0 + (a1 - a0) * t) << 24
         | Math.round(r0 + (r1 - r0) * t) << 16
         | Math.round(g0 + (g1 - g0) * t) << 8
         | Math.round(b0 + (b1 - b0) * t);
   }

   static float approach(float value, float target, float speed, float delta) {
      float next = value + (target - value) * (1.0F - (float)Math.exp(-speed * delta * Theme.animationSpeed()));
      return Math.abs(next - target) < 0.002F ? target : next;
   }

   static void text(GuiGraphics context, String text, float x, float y, float size, int color, boolean bold) {
      CrispText.draw(context, text, bold ? "geist-semibold.ttf" : "geist-medium.ttf", x, y, size, 0.0F, color);
   }

   static float width(String text, float size, boolean bold) {
      if (text == null || text.isEmpty()) {
         return 0.0F;
      }

      String file = bold ? "geist-semibold.ttf" : "geist-medium.ttf";
      String key = file + "|" + size + "|" + text;
      Float cached = WIDTHS.get(key);
      if (cached != null) {
         return cached;
      }

      float width = CrispText.width(text, file, size, 0.0F);
      WIDTHS.put(key, width);
      return width;
   }

   static String fit(String text, float maxWidth, float size, boolean bold) {
      if (text == null) {
         return "";
      }

      if (maxWidth < 8.0F) {
         return "";
      }

      if (width(text, size, bold) <= maxWidth) {
         return text;
      }

      String key = size + "|" + Math.round(maxWidth * 2.0F) + "|" + bold + "|" + text;
      String cached = FITS.get(key);
      if (cached != null) {
         return cached;
      }

      int low = 0;
      int high = text.length();
      while (low < high) {
         int mid = (low + high + 1) / 2;
         if (width(text.substring(0, mid).trim() + "...", size, bold) <= maxWidth) {
            low = mid;
         } else {
            high = mid - 1;
         }
      }

      String result = text.substring(0, low).trim() + "...";
      FITS.put(key, result);
      return result;
   }

   static List<String> wrap(String text, float maxWidth, float size, boolean bold) {
      if (text == null || text.isEmpty()) {
         return new ArrayList<>();
      }

      String key = size + "|" + Math.round(maxWidth * 2.0F) + "|" + bold + "|" + text;
      List<String> cached = WRAPS.get(key);
      if (cached != null) {
         return cached;
      }

      List<String> lines = new ArrayList<>();
      StringBuilder line = new StringBuilder();
      for (String word : text.split(" ")) {
         String next = line.isEmpty() ? word : line + " " + word;
         if (width(next, size, bold) > maxWidth && !line.isEmpty()) {
            lines.add(line.toString());
            line = new StringBuilder(word);
         } else {
            line = new StringBuilder(next);
         }
      }

      if (!line.isEmpty()) {
         lines.add(line.toString());
      }

      WRAPS.put(key, lines);
      return lines;
   }

   static void shadow(GuiGraphics context, int x, int y, int w, int h, int radius, float alpha) {
      Smooth.rect(context, x - 6, y + 4, w + 12, h + 8, radius + 4, alpha(withAlpha(0, 90), alpha));
      Smooth.rect(context, x - 3, y + 2, w + 6, h + 6, radius + 2, alpha(withAlpha(0, 110), alpha));
   }

   static void tooltip(GuiGraphics context, String text, int mouseX, int mouseY, int screenW, int screenH, float alpha) {
      if (text == null || text.isEmpty() || alpha <= 0.01F) {
         return;
      }

      List<String> lines = wrap(text, 190.0F, 7.2F, false);
      float maxW = 0.0F;
      for (String line : lines) {
         maxW = Math.max(maxW, width(line, 7.2F, false));
      }

      int boxW = Math.round(maxW + 14.0F);
      int boxH = lines.size() * 10 + 9;
      int x = Math.max(4, Math.min(mouseX + 12, screenW - boxW - 4));
      int y = Math.max(4, Math.min(mouseY + 14, screenH - boxH - 4));
      Smooth.rect(context, x, y + 2, boxW, boxH, 6, alpha(1342177280, alpha));
      Smooth.rect(context, x, y, boxW, boxH, 6, alpha(-182772959, alpha));
      Smooth.outline(context, x, y, boxW, boxH, 6, alpha(654311423, alpha));
      float lineY = y + 5;
      for (String line : lines) {
         text(context, line, x + 7, lineY, 7.2F, alpha(-1644308, alpha), false);
         lineY += 10.0F;
      }
   }

   static void virtualBackground(GuiGraphics context, Minecraft client, int width, int height, float alpha) {
      background(context, client, width, height, alpha, true);
   }

   static void background(GuiGraphics context, Minecraft client, int width, int height, float alpha, boolean blur) {
      if (blur && !dev.octoclient.perf.PerfGuard.lowPower()) {
         context.blurBeforeThisStratum();
      }

      int shade = Math.round(255.0F * 45.0F / 100.0F * alpha);
      context.fill(0, 0, width, height, withAlpha(526861, shade));
   }

   static Icons.Icon icon(HCategory category) {
      if (category == HCategory.COMBAT) {
         return Icons.Icon.SWORD;
      } else if (category == HCategory.MOVEMENT) {
         return Icons.Icon.SPEED;
      } else if (category == HCategory.CLIENT) {
         return Icons.Icon.GEAR;
      } else if (category == HCategory.ALL) {
         return Icons.Icon.GRID;
      } else if (category == HCategory.RENDER) {
         return Icons.Icon.CUBE;
      } else if (category == HCategory.PLAYER) {
         return Icons.Icon.PERSON;
      } else if (category == HCategory.WORLD) {
         return Icons.Icon.CLOUD;
      } else if (category == HCategory.UTILITY) {
         return Icons.Icon.PICKAXE;
      } else if (category == HCategory.HUD) {
         return Icons.Icon.WINDOW;
      } else if (category == HCategory.COSMETICS) {
         return Icons.Icon.CROWN;
      } else if (category == HCategory.SECRET) {
         return Icons.Icon.CHEVRONS;
      } else {
         return Icons.Icon.GEAR;
      }
   }

   static String keyName(int key) {
      if (dev.octoclient.util.KeyState.isMouseKey(key)) {
         return dev.octoclient.util.KeyState.mouseName(key);
      }
      return key < 0 ? "None" : Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
   }

   static void touch(HModule module) {
   }

   static boolean opensMenu(HModule module) {
      return false;
   }

   public static Screen menu() {
      return new HeriumPanelScreen();
   }
}
