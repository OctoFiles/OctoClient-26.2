package dev.beli.skylyrics.render;

import com.ibm.icu.text.ArabicShaping;
import com.ibm.icu.text.ArabicShapingException;
import dev.beli.skylyrics.SkyLyricsClient;
import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.beli.skylyrics.util.GlyphMode;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.util.FormattedCharSequence;

public final class LyricsFont {
   public static final FontDescription SMOOTH = font("lyrics");
   public static final FontDescription BOLD = font("bold");
   public static final FontDescription SCRIPT = font("script");
   public static final FontDescription ROUND = font("round");
   static final FontDescription WORLD = font("world");
   static final FontDescription WORLD_BOLD = font("world_bold");
   static final FontDescription WORLD_SCRIPT = font("world_script");
   static final FontDescription WORLD_ROUND = font("world_round");
   private static final Style S_SMOOTH = of(SMOOTH);
   private static final Style S_BOLD = of(BOLD);
   private static final Style S_SCRIPT = of(SCRIPT);
   private static final Style S_ROUND = of(ROUND);
   private static final Style S_WORLD = of(WORLD);
   private static final Style S_WORLD_BOLD = of(WORLD_BOLD);
   private static final Style S_WORLD_SCRIPT = of(WORLD_SCRIPT);
   private static final Style S_WORLD_ROUND = of(WORLD_ROUND);
   private static final WidthCache WIDTHS = new WidthCache(256);
   private static final String CANARY = "Mw0♪漢א ع";
   private static final Style[] CANARY_STYLES = new Style[]{Style.EMPTY, S_SMOOTH, S_BOLD, S_SCRIPT, S_ROUND};
   private static final long PROBE_GAP_NS = 250000000L;
   private static long lastProbe;
   private static boolean probed;
   static int canaryMeasures;

   private LyricsFont() {
   }

   private static FontDescription font(String name) {
      return new Resource(SkyLyricsClient.id(name));
   }

   private static Style of(FontDescription font) {
      return Style.EMPTY.withFont(font);
   }

   public static Style base(SkyLyricsConfig cfg) {
      return cfg.smoothFont ? S_SMOOTH : Style.EMPTY;
   }

   public static Style sky(SkyLyricsConfig cfg) {
      if (cfg.smoothFont && cfg.scriptFont) {
         return S_SCRIPT;
      } else if (cfg.smoothFont && cfg.roundFont) {
         return S_ROUND;
      } else {
         return cfg.smoothFont && cfg.boldFont ? S_BOLD : base(cfg);
      }
   }

   public static Style world(SkyLyricsConfig cfg) {
      if (!cfg.smoothFont) {
         return Style.EMPTY;
      } else {
         return cfg.scriptFont ? S_WORLD_SCRIPT : (cfg.roundFont ? S_WORLD_ROUND : (cfg.boldFont ? S_WORLD_BOLD : S_WORLD));
      }
   }

   public static float width(Font font, Style style, String text) {
      return width(font.getSplitter(), style, text);
   }

   static float width(StringSplitter splitter, Style style, String text) {
      return splitter.stringWidth(FormattedText.of(stripMarks(text), style));
   }

   public static float drawnWidth(Font font, Style style, String text) {
      return drawnWidth(font.getSplitter(), style, text);
   }

   public static float drawnWidth(StringSplitter splitter, Style style, String text) {
      return width(splitter, style, joined(text));
   }

   static String joined(String text) {
      for (int i = 0; i < text.length(); i++) {
         char c = text.charAt(i);
         if (c >= 1536 && c <= 1791 || c >= 1872 && c <= 1919 || c >= 2208 && c <= 2303 || c >= 'ﹰ' && c <= 'ﻼ') {
            try {
               return new ArabicShaping(8).shape(text);
            } catch (ArabicShapingException var4) {
               return text;
            }
         }
      }

      return text;
   }

   public static boolean isMark(int cp) {
      return cp == 8206 || cp == 8207 || cp == 1564 || cp >= 8234 && cp <= 8238 || cp >= 8294 && cp <= 8297;
   }

   public static String stripMarks(String text) {
      int n = text.length();
      int i = 0;

      while (i < n) {
         int cp = text.codePointAt(i);
         if (isMark(cp)) {
            break;
         }

         i += Character.charCount(cp);
      }

      if (i == n) {
         return text;
      } else {
         StringBuilder out = new StringBuilder(n).append(text, 0, i);

         while (i < n) {
            int cp = text.codePointAt(i);
            if (!isMark(cp)) {
               out.appendCodePoint(cp);
            }

            i += Character.charCount(cp);
         }

         return out.toString();
      }
   }

   public static FormattedCharSequence dropMarks(FormattedCharSequence seq) {
      return sink -> seq.accept((i, st, cp) -> isMark(cp) || sink.accept(i, st, cp));
   }

   public static String ltrNumber(String text) {
      return text.codePoints().anyMatch(Character::isLetter) ? text : ltr(text);
   }

   public static String ltr(String text) {
      return "\u200e" + text + "\u200e";
   }

   public static float cachedWidth(Font font, Style style, String text) {
      return WIDTHS.get(font, style, text, Language.getInstance(), LyricsFont::measure);
   }

   private static float measure(Object font, Object style, String text) {
      return drawnWidth((Font)font, (Style)style, text);
   }

   static void checkFonts(Font font) {
      WIDTHS.mode(GlyphMode.current());
      checkFonts(font.getSplitter(), System.nanoTime());
   }

   static void checkFonts(StringSplitter splitter, long now) {
      WIDTHS.language(Language.getInstance());
      if (!probed || now - lastProbe >= 250000000L) {
         probed = true;
         lastProbe = now;
         float sum = 0.0F;

         for (Style style : CANARY_STYLES) {
            canaryMeasures++;
            sum = sum * 1.0009F + width(splitter, style, "Mw0♪漢א ع");
         }

         WIDTHS.probe(sum);
      }
   }

   static void resetProbeGate() {
      probed = false;
   }

   static void fontsReloaded() {
      probed = false;
      WIDTHS.invalidate();
   }

   static long reloadCount() {
      return WIDTHS.epoch();
   }
}
