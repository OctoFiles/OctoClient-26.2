package dev.beli.skylyrics.gui;

import dev.beli.skylyrics.render.LyricsFont;
import dev.beli.skylyrics.util.GlyphMode;
import dev.beli.skylyrics.util.TextCut;
import java.util.LinkedHashMap;
import java.util.Objects;
import java.util.Map.Entry;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

final class Ui {
   static final int PANEL = -15462375;
   static final int SIDEBAR = -15791083;
   static final int CARD = -14936283;
   static final int CARD_HOVER = -14475986;
   static final int DIVIDER = -14015437;
   static final int TEXT = -856328;
   static final int MUTED = -6515539;
   static final int DIM = -7699805;
   static final int ACCENT = -5867265;
   static final int ACCENT_SOFT = 1084651775;
   static final int TRACK = -12963002;
   static final int CONTROL = -13949642;
   static final int CONTROL_HOVER = -13160635;
   private static final Ui.VisualCache<FormattedCharSequence> VISUAL = new Ui.VisualCache<>(512);
   private static final Ui.ClipCache CLIPS = new Ui.ClipCache(512);

   private Ui() {
   }

   static FormattedCharSequence visual(String text) {
      Language language = Language.getInstance();
      return visual(text, baseRtl(language.isDefaultRightToLeft(), text));
   }

   static FormattedCharSequence visual(String line, boolean rtl) {
      Language language = Language.getInstance();
      return VISUAL.get(language, line, rtl, () -> LyricsFont.dropMarks(language.getVisualOrder(FormattedText.of(marked(line, rtl)))));
   }

   static boolean paragraphRtl(String paragraph) {
      return baseRtl(Language.getInstance().isDefaultRightToLeft(), paragraph);
   }

   static boolean baseRtl(boolean languageRtl, String text) {
      int i = 0;

      while (i < text.length()) {
         int cp = text.codePointAt(i);
         i += Character.charCount(cp);
         byte d = Character.getDirectionality(cp);
         boolean r = d == 1 || d == 2;
         if (r && languageRtl) {
            return true;
         }

         if (!languageRtl && (r || d == 0)) {
            return r;
         }
      }

      return false;
   }

   static String marked(String text, boolean rtl) {
      return (rtl ? "\u200f" : "\u200e") + text;
   }

   static void rect(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
      if (w > 0 && h > 0 && ARGB.alpha(color) != 0) {
         r = Math.min(r, Math.min(w, h) / 2);
         if (r <= 0) {
            g.fill(x, y, x + w, y + h, color);
         } else {
            g.fill(x, y + r, x + w, y + h - r, color);

            for (int i = 0; i < r; i++) {
               float dy = (float)(r - i) - 0.5F;
               int inset = Math.round((float)r - Mth.sqrt((float)(r * r) - dy * dy));
               g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
               g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
            }
         }
      }
   }

   static void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
      r = Math.min(r, Math.min(w, h) / 2);
      int[] inset = new int[Math.max(r, 1)];

      for (int i = 0; i < r; i++) {
         float dy = (float)(r - i) - 0.5F;
         inset[i] = Math.round((float)r - Mth.sqrt((float)(r * r) - dy * dy));
      }

      g.fill(x + inset[0], y, x + w - inset[0], y + 1, color);
      g.fill(x + inset[0], y + h - 1, x + w - inset[0], y + h, color);

      for (int i = 1; i < r; i++) {
         int from = inset[i];
         int to = Math.max(from + 1, inset[i - 1]);
         g.fill(x + from, y + i, x + to, y + i + 1, color);
         g.fill(x + w - to, y + i, x + w - from, y + i + 1, color);
         g.fill(x + from, y + h - 1 - i, x + to, y + h - i, color);
         g.fill(x + w - to, y + h - 1 - i, x + w - from, y + h - i, color);
      }

      g.fill(x, y + Math.max(r, 1), x + 1, y + h - Math.max(r, 1), color);
      g.fill(x + w - 1, y + Math.max(r, 1), x + w, y + h - Math.max(r, 1), color);
   }

   static int alpha(int argb, float a) {
      return ARGB.color(Math.round((float)ARGB.alpha(argb) * Mth.clamp(a, 0.0F, 1.0F)), argb & 16777215);
   }

   static int lerp(float t, int a, int b) {
      return ARGB.srgbLerp(Mth.clamp(t, 0.0F, 1.0F), a, b);
   }

   static String clip(Font font, String text, int maxW) {
      return maxW <= 0 ? "" : CLIPS.get(Language.getInstance(), GlyphMode.current(), font, text, maxW, () -> clipDrawn(font.getSplitter(), text, maxW));
   }

   static String clipDrawn(StringSplitter splitter, String text, int maxW) {
      return clipBy(text, maxW, t -> (int)Math.ceil((double)LyricsFont.drawnWidth(splitter, Style.EMPTY, t)));
   }

   static String clip(Font font, String text, int maxW, int textW) {
      if (maxW <= 0) {
         return "";
      } else {
         return textW <= maxW ? text : CLIPS.get(Language.getInstance(), GlyphMode.current(), font, text, maxW, () -> clipBy(text, maxW, font::width));
      }
   }

   static String clipBy(String text, int maxW, ToIntFunction<String> width) {
      if (maxW <= 0) {
         return "";
      } else if (width.applyAsInt(text) <= maxW) {
         return text;
      } else {
         String ellipsis = "…";
         int room = Math.max(0, maxW - width.applyAsInt(ellipsis));
         return TextCut.prefix(text, t -> width.applyAsInt(t) <= room).stripTrailing() + ellipsis;
      }
   }

   static int headerRoom(int textX, int rightX) {
      return Math.max(0, rightX - 6 - textX);
   }

   static boolean inside(double mx, double my, int x, int y, int w, int h) {
      return mx >= (double)x && mx < (double)(x + w) && my >= (double)y && my < (double)(y + h);
   }

   static float approach(float value, float target, float dt, float speed) {
      float k = 1.0F - (float)Math.exp((double)(-dt * speed));
      float next = value + (target - value) * k;
      return Math.abs(target - next) < 0.002F ? target : next;
   }

   static final class ClipCache {
      private final int limit;
      private final LinkedHashMap<Ui.ClipCache.Key, String> map;
      private Object language;
      private int mode;

      ClipCache(int limit) {
         this.limit = limit;
         this.map = new LinkedHashMap<Ui.ClipCache.Key, String>(16, 0.75F, true) {
            {
               Objects.requireNonNull(ClipCache.this);
            }

            @Override
            protected boolean removeEldestEntry(Entry<Ui.ClipCache.Key, String> eldest) {
               return this.size() > ClipCache.this.limit;
            }
         };
      }

      String get(Object language, Object font, String text, int room, Supplier<String> compute) {
         return this.get(language, 0, font, text, room, compute);
      }

      String get(Object language, int mode, Object font, String text, int room, Supplier<String> compute) {
         if (language != this.language || mode != this.mode) {
            this.map.clear();
            this.language = language;
            this.mode = mode;
         }

         Ui.ClipCache.Key key = new Ui.ClipCache.Key(font, text, room);
         String known = this.map.get(key);
         if (known == null) {
            known = compute.get();
            this.map.put(key, known);
         }

         return known;
      }

      int size() {
         return this.map.size();
      }

      private static record Key(Object font, String text, int room) {
      }
   }

   static final class VisualCache<V> {
      private final int limit;
      private final LinkedHashMap<Ui.VisualCache.Key, V> map;
      private Object language;

      VisualCache(int limit) {
         this.limit = limit;
         this.map = new LinkedHashMap<Ui.VisualCache.Key, V>(16, 0.75F, true) {
            {
               Objects.requireNonNull(VisualCache.this);
            }

            @Override
            protected boolean removeEldestEntry(Entry<Ui.VisualCache.Key, V> eldest) {
               return this.size() > VisualCache.this.limit;
            }
         };
      }

      V get(Object language, String text, boolean rtl, Supplier<V> compute) {
         if (language != this.language) {
            this.map.clear();
            this.language = language;
         }

         Ui.VisualCache.Key key = new Ui.VisualCache.Key(text, rtl);
         V known = this.map.get(key);
         if (known == null) {
            known = compute.get();
            this.map.put(key, known);
         }

         return known;
      }

      int size() {
         return this.map.size();
      }

      private static record Key(String text, boolean rtl) {
      }
   }
}
