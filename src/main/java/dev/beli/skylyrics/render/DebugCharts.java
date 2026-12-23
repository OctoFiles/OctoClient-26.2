package dev.beli.skylyrics.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;

final class DebugCharts {
   static final int CHART_H = 69;
   static final int CHART_W = 242;
   static final int PIE_LIFT = 10;
   static final int PIE_H = 139;
   static final int PIE_HALF = 130;

   private DebugCharts() {
   }

   static float[][] lineCharts(int guiW, int guiH) {
      int w = Math.min(242, guiW / 2);
      return new float[][]{{0.0F, (float)(guiH - 69), (float)w, (float)guiH}, {(float)(guiW - w), (float)(guiH - 69), (float)guiW, (float)guiH}};
   }

   static float[] pie(int guiW, int guiH, int lift, int half) {
      return new float[]{(float)(guiW - 10 - 2 * half - 5), (float)(guiH - lift - 139), (float)(guiW - 5), (float)(guiH - lift)};
   }

   static float[] pie121(int guiW, int guiH, double guiScale) {
      float s = (float)guiScale;
      return new float[]{(float)guiW - 330.0F / s, (float)guiH - 416.0F / s, (float)guiW - 10.0F / s, (float)guiH - 211.0F / s};
   }

   static float[] lightmap(int guiW, int guiH) {
      return new float[]{(float)(guiW - 67), (float)(guiH - 67), (float)(guiW - 1), (float)(guiH - 1)};
   }

   static float[][] shown(Minecraft mc, int guiW, int guiH) {
      DebugScreenOverlay f3 = mc.getDebugOverlay();
      boolean lines = f3.showFpsCharts() || f3.showNetworkCharts();
      boolean lightmap = f3.showLightmapTexture();
      return boxes(DebugText.frame(mc, guiW, guiH), (double)mc.getWindow().getGuiScale(), lines, f3.showProfilerChart(), lightmap);
   }

   static float[][] boxes(DebugText.Frame frame, double guiScale, boolean lines, boolean pie, boolean lightmap) {
      return DebugText.inGui(boxes(frame.width(), frame.height(), guiScale, lines, pie, lightmap), frame.shrink());
   }

   static float[][] boxes(int guiW, int guiH, double guiScale, boolean lines, boolean pie, boolean lightmap) {
      float[][] out = new float[(lines ? 2 : 0) + (pie ? 1 : 0) + (lightmap ? 1 : 0)][];
      int k = 0;
      if (lines) {
         float[][] two = lineCharts(guiW, guiH);
         out[k++] = two[0];
         out[k++] = two[1];
      }

      if (pie) {
         out[k++] = pie(guiW, guiH, lines ? 69 : 10, 130);
      }

      if (lightmap) {
         out[k++] = lightmap(guiW, guiH);
      }

      return out;
   }
}
