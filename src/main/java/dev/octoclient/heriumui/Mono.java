package dev.octoclient.heriumui;

public final class Mono {
   public static final int BG = -15856112;
   public static final int PANEL = -15198181;
   public static final int PANEL_HOVER = -14737629;
   public static final int LINE = -14013906;
   public static final int LINE_HOVER = -12237491;
   public static final int TEXT = -723723;
   public static final int MUTED = -7434602;
   public static final int FAINT = -10724252;
   public static final int RADIUS = 3;
   public static final String FONT = "geist-semibold.ttf";
   public static final String FONT_LIGHT = "geist-medium.ttf";

   private Mono() {
   }

   public static float watermarkWidth(float height) {
      return height;
   }

   public static void watermark(GuiGraphics context, float x, float y, float height, int alpha) {
   }
}
