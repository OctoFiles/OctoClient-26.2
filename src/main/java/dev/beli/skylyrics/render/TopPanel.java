package dev.beli.skylyrics.render;

import org.jspecify.annotations.Nullable;

public final class TopPanel {
   static final float GAP = 3.0F;
   static final long FRESH_NS = 250000000L;
   private static final float[][] PANELS = new float[TopPanel.Source.values().length][];
   private static final long[] AT = new long[TopPanel.Source.values().length];

   private TopPanel() {
   }

   public static void drawn(TopPanel.Source source, float x, float y, float width, float height) {
      PANELS[source.ordinal()] = new float[]{x, y, x + width, y + height};
      AT[source.ordinal()] = System.nanoTime();
   }

   public static void drawnScaled(TopPanel.Source source, float x, float y, float width, float height, float scale) {
      float s = Math.max(0.01F, scale);
      drawn(source, x * s, y * s, width * s, height * s);
   }

   static float clearBelow(float barLeft, float barRight, long now) {
      return clearBelow(PANELS, AT, now, barLeft, barRight);
   }

   static float clearBelow(float[][] panels, long[] drawnAt, long now, float barLeft, float barRight) {
      float below = 0.0F;

      for (int i = 0; i < panels.length; i++) {
         below = Math.max(below, clearBelow(panels[i], drawnAt[i], now, barLeft, barRight));
      }

      return below;
   }

   static float clearBelow(@Nullable float[] panel, long drawnAt, long now, float barLeft, float barRight) {
      return panel != null && now - drawnAt <= 250000000L && !(panel[2] <= barLeft) && !(panel[0] >= barRight) ? panel[3] + 3.0F : 0.0F;
   }

   public static enum Source {
      JADE,
      WTHIT;
   }
}
