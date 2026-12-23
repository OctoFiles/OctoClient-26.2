package dev.beli.skylyrics.render;

import dev.beli.skylyrics.config.SkyLyricsConfig;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class CrosshairShape {
   static final int REACH = 7;
   private static final int SIDE = 17;
   private static final int MIDDLE = 8;
   private static final int EDGE = -1342177280;
   static final float FLASH = 0.65F;
   private static final float RING = 5.0F;
   private static final int TIP = 5;
   private static final Map<SkyLyricsConfig.Crosshair, List<int[]>> FACES = new EnumMap<>(SkyLyricsConfig.Crosshair.class);
   private static final Map<SkyLyricsConfig.Crosshair, List<int[]>> EDGES = new EnumMap<>(SkyLyricsConfig.Crosshair.class);

   private CrosshairShape() {
   }

   public static void draw(GuiGraphicsExtractor g, int x, int y, SkyLyricsConfig.Crosshair style, int rgb) {
      for (int[] run : EDGES.computeIfAbsent(style, s -> runs(edge(pixels(s))))) {
         g.fill(x + run[0], y + run[1], x + run[0] + run[2], y + run[1] + 1, -1342177280);
      }

      for (int[] run : FACES.computeIfAbsent(style, s -> runs(pixels(s)))) {
         g.fill(x + run[0], y + run[1], x + run[0] + run[2], y + run[1] + 1, 0xFF000000 | rgb);
      }
   }

   public static int flash(int rgb, float since) {
      if (Float.isNaN(since)) {
         return rgb;
      } else {
         float k = 0.65F * LyricsRenderer.pulse(since);
         if (k <= 0.0F) {
            return rgb;
         } else {
            int r = rgb >> 16 & 0xFF;
            int g = rgb >> 8 & 0xFF;
            int b = rgb & 0xFF;
            r += Math.round((float)(255 - r) * k);
            g += Math.round((float)(255 - g) * k);
            b += Math.round((float)(255 - b) * k);
            return r << 16 | g << 8 | b;
         }
      }
   }

   static boolean[][] pixels(SkyLyricsConfig.Crosshair style) {
      boolean[][] on = new boolean[17][17];

      for (int dy = -7; dy <= 7; dy++) {
         for (int dx = -7; dx <= 7; dx++) {
            int ax = Math.abs(dx);
            int ay = Math.abs(dy);
            boolean dot = ax == 0 && ay == 0;

            on[dy + 8][dx + 8] = switch (style) {
               case NORMAL -> false;
               case DOT -> ax <= 1 && ay <= 1;
               case CROSS -> dot || ax == 0 && ay >= 2 && ay <= 5 || ay == 0 && ax >= 2 && ax <= 5;
               case CIRCLE -> dot || Math.abs((float)Math.sqrt((double)(dx * dx + dy * dy)) - 5.0F) < 0.5F;
               case CORNERS -> dot || ay == 4 && ax >= 2 && ax <= 4 || ax == 4 && ay >= 2 && ay <= 4;
               case NOTE -> note(dx, dy);
               case HEART -> heart(dx, dy);
               case DIAMOND -> dot || ax + ay == 5;
            };
         }
      }

      return on;
   }

   private static boolean note(int dx, int dy) {
      boolean head = dy == -1 && dx >= 0 && dx <= 2 || dy == 0 && dx >= -1 && dx <= 2 || dy == 1 && dx >= -1 && dx <= 1;
      boolean stem = dx == 2 && dy >= -6 && dy <= -1;
      boolean flag = dy == -6 && dx == 3 || dy == -5 && (dx == 3 || dx == 4) || (dy == -4 || dy == -3) && dx == 5;
      return head || stem || flag;
   }

   private static boolean heart(int dx, int dy) {
      int w = Math.abs(dx);
      return dy == -2 && (w == 1 || w == 2) || (dy == -1 || dy == 0) && w <= 3 || dy >= 1 && dy <= 3 && w <= 3 - dy;
   }

   static boolean[][] edge(boolean[][] shape) {
      boolean[][] edge = new boolean[17][17];

      for (int r = 0; r < 17; r++) {
         for (int c = 0; c < 17; c++) {
            for (int k = 0; k < 9 && !shape[r][c] && !edge[r][c]; k++) {
               int nr = r + k / 3 - 1;
               int nc = c + k % 3 - 1;
               edge[r][c] = nr >= 0 && nr < 17 && nc >= 0 && nc < 17 && shape[nr][nc];
            }
         }
      }

      return edge;
   }

   static List<int[]> runs(boolean[][] on) {
      List<int[]> runs = new ArrayList<>();

      for (int r = 0; r < 17; r++) {
         for (int c = 0; c < 17; c++) {
            if (on[r][c]) {
               int start = c;

               while (c + 1 < 17 && on[r][c + 1]) {
                  c++;
               }

               runs.add(new int[]{start - 8, r - 8, c - start + 1});
            }
         }
      }

      return runs;
   }
}
