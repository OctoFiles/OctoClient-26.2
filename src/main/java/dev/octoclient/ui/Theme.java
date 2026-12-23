package dev.octoclient.ui;

public final class Theme {
   public static final int DARK_950 = -16448250;
   public static final int DARK_900 = -15790319;
   public static final int DARK_850 = -15395561;
   public static final int DARK_800 = -14935009;
   public static final int DARK_750 = -14474458;
   public static final int DARK_700 = -13948113;
   public static final int DARK_650 = -13290183;
   public static final int DARK_600 = -12632252;
   public static final int DARK_500 = -11382186;
   public static final int NEUTRAL_100 = -460552;
   public static final int NEUTRAL_150 = -986896;
   public static final int NEUTRAL_200 = -1513240;
   public static final int NEUTRAL_300 = -2697514;
   public static final int NEUTRAL_400 = -4934476;
   public static final int NEUTRAL_500 = -7697782;
   public static final int NEUTRAL_600 = -9737365;
   public static final int EMERALD = -15681151;
   public static final int EMERALD_GLOW = -13315175;
   public static final int CYAN = -16337196;
   public static final int CYAN_GLOW = -13058568;
   public static final int BLUE = -12877066;
   public static final int PURPLE = -7643914;
   public static final int PINK = -1292135;
   public static final int ORANGE = -680437;
   public static final int YELLOW = -278748;
   public static final int RED = -1096636;
   public static final int RED_GLOW = -495247;
   public static final int ACCENT_START = -789000;
   public static final int ACCENT_MID = -1446154;
   public static final int ACCENT_END = -6642510;
   public static final int CARD_GRAD_TOP = -333702113;
   public static final int CARD_GRAD_BOTTOM = -401666287;
   public static final int CARD_HOVER_TOP = -400284632;
   public static final int CARD_HOVER_BOTTOM = -434760167;
   public static final int WINDOW_BG = -669904364;
   public static final int SCREEN_BG = -1090519040;
   public static final int HEADER_BG = -334228457;
   public static final int SIDEBAR_BG = -334557423;
   public static final int INPUT_BG = -334491630;
   public static final int FOOTER_BG = -334228457;
   public static final int BORDER_SUBTLE = 452984831;
   public static final int BORDER_CARD = 587202559;
   public static final int BORDER_GLOW = 1300978934;
   public static final int BORDER_ACCENT = 1715176182;
   public static final int FROST_BODY_TOP = -15131613;
   public static final int FROST_BODY_BOTTOM = -15724010;
   public static final int FROST_TINT = 13226720;
   public static final int FROST_RIM = 738197503;
   public static final int TEXT_PRIMARY = -460552;
   public static final int TEXT_SECONDARY = -2697514;
   public static final int TEXT_MUTED = -4934476;
   public static final int TEXT_FAINT = -7697782;
   public static final int TOGGLE_OFF_BG = -2139586410;
   public static final int TOGGLE_OFF_BORDER = 536870911;
   public static final int TOGGLE_KNOB_OFF = -1;
   public static final int TOGGLE_ON_BG = -1709842;
   public static final int TOGGLE_ON_BORDER = 536870911;
   public static final int TOGGLE_KNOB_ON = -1;
   public static final int TOGGLE_ON_GLOW = 587202559;
   public static final int HUD_FRAME = -855638017;
   public static final int HUD_FRAME_SELECTED = -1;
   public static final int SNAP_GUIDE = -1724334600;
   public static final int SNAP_GUIDE_GLOW = 859356664;
   public static final int GLOW_PURPLE = 1082875126;
   public static final int GLOW_BLUE = 1077641974;
   public static final int GLOW_CYAN = 1074181844;
   public static final int SHADOW_SOFT = Integer.MIN_VALUE;
   public static final int SHADOW_HARD = -1610612736;

   private Theme() {
   }

   public static int withAlpha(int rgb, int alpha) {
      return (alpha & 0xFF) << 24 | rgb & 16777215;
   }

   public static int cardTop(int row, int rows) {
      float t = rows <= 1 ? 0.0F : (float)row / (float)(rows - 1);
      return mix(-333702113, -401666287, t);
   }

   public static int mix(int from, int to, float t) {
      float f = Math.max(0.0F, Math.min(1.0F, t));
      int a = lerp(from >>> 24 & 0xFF, to >>> 24 & 0xFF, f);
      int r = lerp(from >> 16 & 0xFF, to >> 16 & 0xFF, f);
      int g = lerp(from >> 8 & 0xFF, to >> 8 & 0xFF, f);
      int b = lerp(from & 0xFF, to & 0xFF, f);
      return a << 24 | r << 16 | g << 8 | b;
   }

   private static int lerp(int a, int b, float t) {
      return Math.round((float)a + (float)(b - a) * t);
   }
}
