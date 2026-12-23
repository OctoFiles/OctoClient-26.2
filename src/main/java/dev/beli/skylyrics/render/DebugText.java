package dev.beli.skylyrics.render;

import dev.beli.skylyrics.config.SkyLyricsConfig;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;

public final class DebugText {
   static final int LINE_H = 9;
   static final int INSET = 2;
   private static volatile float[][] left = new float[0][];
   private static volatile float[][] right = new float[0][];
   private static volatile long leftAt;
   private static volatile long rightAt;
   private static volatile long leftBefore;
   private static volatile long rightBefore;

   private DebugText() {
   }

   public static void drawn(List<String> lines, boolean leftColumn, int guiWidth, ToIntFunction<String> width) {
      Minecraft mc = Minecraft.getInstance();
      if (measures(SkyLyricsConfig.get(), NowPlayingHud.f3Open(mc))) {
         int[] widths = new int[lines.size()];

         for (int i = 0; i < widths.length; i++) {
            String line = lines.get(i);
            widths[i] = line != null && !line.isEmpty() ? width.applyAsInt(line) : -1;
         }

         record(boxes(widths, leftColumn, frame(mc, guiWidth, mc.getWindow().getGuiScaledHeight())), leftColumn, System.nanoTime());
      }
   }

   static int f3Scale(int option, int guiScale, int windowScale) {
      int scale = option == -1 ? guiScale : (option == 0 ? windowScale / 2 : windowScale);
      return scale > 0 && scale < guiScale ? scale : guiScale;
   }

   static DebugText.Frame frame(int guiWidth, int guiHeight, int guiScale, int f3Scale, int windowWidth, int windowHeight) {
      return f3Scale > 0 && f3Scale < guiScale
         ? new DebugText.Frame(windowWidth / f3Scale, windowHeight / f3Scale, (float)f3Scale / (float)guiScale)
         : new DebugText.Frame(guiWidth, guiHeight, 1.0F);
   }

   static DebugText.Frame frame(Minecraft mc, int guiWidth, int guiHeight) {
      return new DebugText.Frame(guiWidth, guiHeight, 1.0F);
   }

   static float[][] boxes(int[] widths, boolean leftColumn, DebugText.Frame frame) {
      return inGui(boxes(widths, leftColumn, frame.width()), frame.shrink());
   }

   static float[][] inGui(float[][] boxes, float shrink) {
      if (shrink != 1.0F) {
         for (float[] box : boxes) {
            for (int i = 0; i < box.length; i++) {
               box[i] *= shrink;
            }
         }
      }

      return boxes;
   }

   static void record(float[][] boxes, boolean leftColumn, long now) {
      if (leftColumn) {
         left = boxes;
         leftBefore = leftAt;
         leftAt = now;
      } else {
         right = boxes;
         rightBefore = rightAt;
         rightAt = now;
      }
   }

   static boolean measures(SkyLyricsConfig cfg, boolean f3Open) {
      boolean bar = cfg.nowPlayingHud && (!f3Open || cfg.barPosition == SkyLyricsConfig.BarPosition.BOTTOM);
      boolean card = cfg.recordCard && (!f3Open || !RecordCard.topCorner(cfg.cardCorner));
      return cfg.enabled && (bar || card);
   }

   static float[][] boxes(int[] widths, boolean leftColumn, int guiWidth) {
      int count = 0;

      for (int w : widths) {
         count += w >= 0 ? 1 : 0;
      }

      float[][] out = new float[count][];
      int k = 0;

      for (int i = 0; i < widths.length; i++) {
         int w = widths[i];
         if (w >= 0) {
            int x = leftColumn ? 2 : guiWidth - 2 - w;
            int y = 2 + 9 * i;
            out[k++] = new float[]{(float)(x - 1), (float)(y - 1), (float)(x + w + 1), (float)(y + 9 - 1)};
         }
      }

      return out;
   }

   @Nullable
   static float[][] recent(long now) {
      boolean l = DrawnLately.drawn(now, leftAt, leftBefore);
      boolean r = DrawnLately.drawn(now, rightAt, rightBefore);
      if (!l && !r) {
         return null;
      } else {
         float[][] a = l ? left : new float[0][];
         float[][] b = r ? right : new float[0][];
         float[][] both = new float[a.length + b.length][];
         System.arraycopy(a, 0, both, 0, a.length);
         System.arraycopy(b, 0, both, a.length, b.length);
         return both;
      }
   }

   static float clearBelow(float[][] lines, float left, float right) {
      float clear = 0.0F;

      for (float[] line : lines) {
         if (line[0] < right && line[2] > left) {
            clear = Math.max(clear, line[3] + 3.0F);
         }
      }

      return clear;
   }

   static boolean covers(float[] box, float[][] lines) {
      for (float[] line : lines) {
         if (TopBarLayout.overlaps(line, box[0], box[1], box[2] - box[0], box[3] - box[1])) {
            return true;
         }
      }

      return false;
   }

   static record Frame(int width, int height, float shrink) {
   }
}
