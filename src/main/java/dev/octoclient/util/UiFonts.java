package dev.octoclient.util;

import dev.octoclient.module.settings.ClientSettings;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

public final class UiFonts {
   public static final Identifier UI = Identifier.fromNamespaceAndPath("octoclient", "ui_ttf");
   public static final Identifier UI_MC_REGULAR = Identifier.fromNamespaceAndPath("octoclient", "ui_mc_regular");
   public static final Identifier UI_MC_BOLD = Identifier.fromNamespaceAndPath("octoclient", "ui_mc_bold");
   public static final Identifier UI_MC_ITALIC = Identifier.fromNamespaceAndPath("octoclient", "ui_mc_italic");
   public static final Identifier UI_MC_BOLD_ITALIC = Identifier.fromNamespaceAndPath("octoclient", "ui_mc_bold_italic");
   public static final Identifier UI_MC_GALACTIC = Identifier.fromNamespaceAndPath("octoclient", "ui_mc_galactic");
   public static final Identifier UI_MC_ILLAGERALT = Identifier.fromNamespaceAndPath("octoclient", "ui_mc_illageralt");
   public static final Identifier ICONS = Identifier.fromNamespaceAndPath("octoclient", "octo_icons");
   public static final int TEXT_HEIGHT = 8;
   public static final int LINE_HEIGHT = 9;
   public static final int ICON_GAUGE = 63013;
   public static final int ICON_EYE = 61550;
   public static final int ICON_SCREWDRIVER = 63449;
   public static final int ICON_SLIDERS = 61918;
   public static final int ICON_SEARCH = 61442;
   public static final int ICON_SHIELD = 62445;
   public static final int ICON_CHECK = 61528;
   public static final int ICON_XMARK = 61453;
   public static final int ICON_GEAR = 61459;
   public static final int ICON_CHEVRON = 61560;
   public static final int ICON_CHEVRON_UP = 61559;
   public static final int ICON_CHEVRON_LEFT = 61523;
   public static final int ICON_CHEVRON_RIGHT = 61524;
   public static final int ICON_SHIRT = 62803;
   public static final int ICON_STAR = 61445;
   public static final int ICON_INFO = 61530;
   public static final int ICON_KEYBOARD = 61724;
   public static final int ICON_LIST = 61642;
   public static final int ICON_WRENCH = 63449;
   private static final int CACHE_LIMIT = 2048;
   private static final Map<String, FormattedCharSequence> SEQ = new HashMap<>();
   private static final Map<String, FormattedCharSequence> SEQ_BOLD = new HashMap<>();
   private static final Map<String, Integer> WIDTH = new HashMap<>();
   private static final Map<String, Integer> WIDTH_BOLD = new HashMap<>();
   private static final Map<Integer, FormattedCharSequence> ICON_SEQ = new HashMap<>();
   private static final Map<Integer, Integer> ICON_WIDTH = new HashMap<>();
   private static Font cacheFont;
   private static Identifier cacheFace;

   public static Identifier ui() {
      String var0 = ClientSettings.uiFontName();

      return switch (var0) {
         case "Vanilla" -> UI_MC_REGULAR;
         case "Bold" -> UI_MC_BOLD;
         case "Italic" -> UI_MC_ITALIC;
         case "Bold Italic" -> UI_MC_BOLD_ITALIC;
         case "Galactic" -> UI_MC_GALACTIC;
         case "Illageralt" -> UI_MC_ILLAGERALT;
         default -> UI;
      };
   }

   private UiFonts() {
   }

   private static void checkFont() {
      Font font = Minecraft.getInstance().font;
      Identifier face = ui();
      if (font != cacheFont || !face.equals(cacheFace)) {
         cacheFont = font;
         cacheFace = face;
         SEQ.clear();
         SEQ_BOLD.clear();
         WIDTH.clear();
         WIDTH_BOLD.clear();
         ICON_SEQ.clear();
         ICON_WIDTH.clear();
      }
   }

   public static Component component(String text, boolean bold) {
      return Component.literal(text).withStyle(Style.EMPTY.withBold(bold).withFont(new Resource(ui())));
   }

   public static FormattedCharSequence seq(String text, boolean bold) {
      checkFont();
      Map<String, FormattedCharSequence> cache = bold ? SEQ_BOLD : SEQ;
      FormattedCharSequence cached = cache.get(text);
      if (cached != null) {
         return cached;
      } else {
         if (cache.size() >= 2048) {
            cache.clear();
         }

         FormattedCharSequence shaped = component(text, bold).getVisualOrderText();
         cache.put(text, shaped);
         return shaped;
      }
   }

   public static int width(String text, boolean bold) {
      checkFont();
      Map<String, Integer> cache = bold ? WIDTH_BOLD : WIDTH;
      Integer cached = cache.get(text);
      if (cached != null) {
         return cached;
      } else {
         if (cache.size() >= 2048) {
            cache.clear();
         }

         int width = Minecraft.getInstance().font.width(component(text, bold));
         cache.put(text, width);
         return width;
      }
   }

   public static Component iconComponent(int codepoint) {
      return Component.literal(new String(Character.toChars(codepoint))).withStyle(Style.EMPTY.withFont(new Resource(ICONS)));
   }

   public static FormattedCharSequence iconSeq(int codepoint) {
      checkFont();
      FormattedCharSequence cached = ICON_SEQ.get(codepoint);
      if (cached != null) {
         return cached;
      } else {
         FormattedCharSequence shaped = iconComponent(codepoint).getVisualOrderText();
         ICON_SEQ.put(codepoint, shaped);
         return shaped;
      }
   }

   public static int iconWidth(int codepoint) {
      checkFont();
      Integer cached = ICON_WIDTH.get(codepoint);
      if (cached != null) {
         return cached;
      } else {
         int width = Minecraft.getInstance().font.width(iconComponent(codepoint));
         ICON_WIDTH.put(codepoint, width);
         return width;
      }
   }
}
