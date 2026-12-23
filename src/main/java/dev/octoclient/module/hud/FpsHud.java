package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.util.Draw;
import net.minecraft.network.chat.Component;

/** FPS stat pill styled like Purxiy's StatHud (icon, value, label and live frame graph). */
public class FpsHud extends HudModule {
   private static final int ACCENT = -4907020;
   private static final int TEXT_COLOR = -592897;
   private static final int LABEL_COLOR = -4936494;
   private static final int VIOLET = -7860231;
   private static final int PINK = -42279;
   private static final float HEIGHT = 20.0F;
   private static final float GRAPH_WIDTH = 32.8F;
   private static final int BARS = 16;
   private static final float PITCH = 2.1F;
   private static final float BAR = 1.3F;
   private final BooleanSetting graph = new BooleanSetting("Graph", "Show a tiny live graph of recent frame times", true);
   private final float[] frameTimes = new float[BARS];
   private long lastFrameNanos;

   public FpsHud() {
      super("FPS", "Frames per second, with a live frame graph", 'F');
      this.x = 4.0F;
      this.y = 4.0F;
      this.height = HEIGHT;
      this.addSetting(this.graph);

      for (int i = 0; i < BARS; i++) {
         this.frameTimes[i] = 1.0F / 60.0F;
      }
   }

   private void sampleFrameTime() {
      long now = System.nanoTime();
      if (this.lastFrameNanos != 0L) {
         float dt = (float)(now - this.lastFrameNanos) / 1.0E9F;
         if (dt > 0.0002F && dt < 0.5F) {
            System.arraycopy(this.frameTimes, 1, this.frameTimes, 0, BARS - 1);
            this.frameTimes[BARS - 1] = dt;
         }
      }

      this.lastFrameNanos = now;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      this.sampleFrameTime();
      String value = Integer.toString(ctx.mc.getFps());
      String stable = stable(value);
      float valueWidth = (float)ctx.textWidth(stable);
      float labelWidth = (float)ctx.textWidth("FPS");
      float totalWidth = 22.0F + valueWidth;
      if (this.graph.isEnabled()) {
         totalWidth += 3.5F + labelWidth;
      }

      float graphX = totalWidth + 7.0F;
      if (this.graph.isEnabled()) {
         totalWidth += 7.0F + GRAPH_WIDTH;
      }

      float w = totalWidth + 7.0F;
      int ix = (int)this.x;
      int iy = (int)this.y;
      int iw = (int)Math.ceil(w);
      int ih = (int)HEIGHT;
      this.width = w;
      this.height = HEIGHT;

      this.drawPanel(ctx, ix, iy, iw, ih, 10, -16119788, 0.55F, 0.0F, 90);
      this.drawPulseIcon(ctx, ix + 12.0F, iy + 10.0F, 10.0F, this.color());
      drawRaw(ctx, value, this.x + 22.0F, this.y + 5.0F, TEXT_COLOR);
      if (this.graph.isEnabled()) {
         drawRaw(ctx, "FPS", this.x + 22.0F + valueWidth + 3.5F, this.y + 5.0F, LABEL_COLOR);
         this.drawGraph(ctx, this.x + graphX, this.y);
      }
   }

   private void drawGraph(HudDrawContext ctx, float x, float top) {
      float average = 0.0F;
      float max = 0.0F;

      for (int i = 0; i < BARS; i++) {
         average += this.frameTimes[i];
         max = Math.max(max, this.frameTimes[i]);
      }

      float frameAverage = average / (float)BARS;
      float reference = Math.max(Math.max(frameAverage * 2.0F, max), 1.0E-4F);
      float span = HEIGHT * 0.5F;
      float topOffset = HEIGHT * 0.25F;

      for (int i = 0; i < BARS; i++) {
         float frame = this.frameTimes[BARS - 1 - i];
         float h = Math.max(1.5F, span * Math.min(1.0F, frame / reference));
         float spike = frameAverage > 0.0F
            ? Math.max(0.0F, Math.min(1.0F, (frame / frameAverage - 1.25F) * 1.5F))
            : 0.0F;
         int color = this.color();
         float alpha = 0.45F + 0.55F * (float)(i + 1) / (float)BARS;
         Draw.shapeF(
            ctx.gfx,
            x + (float)i * PITCH,
            top + topOffset + span - h,
            BAR,
            h,
            0.65F,
            withAlpha(color, alpha)
         );
      }
   }

   private void drawPulseIcon(HudDrawContext ctx, float cx, float cy, float size, int color) {
      float scale = size / 24.0F;
      float x0 = cx - size / 2.0F;
      float y0 = cy - size / 2.0F;
      float[][] points = new float[][]{
         {2.0F, 12.0F}, {6.0F, 12.0F}, {9.0F, 20.0F}, {15.0F, 4.0F}, {18.0F, 12.0F}, {22.0F, 12.0F}
      };
      float thickness = 1.5F;

      for (int i = 0; i < points.length - 1; i++) {
         float ax = x0 + points[i][0] * scale;
         float ay = y0 + points[i][1] * scale;
         float bx = x0 + points[i + 1][0] * scale;
         float by = y0 + points[i + 1][1] * scale;
         float length = (float)Math.sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay));
         int steps = Math.max(1, (int)Math.ceil(length / 0.7F));

         for (int s = 0; s <= steps; s++) {
            float t = (float)s / (float)steps;
            float px = ax + (bx - ax) * t - thickness / 2.0F;
            float py = ay + (by - ay) * t - thickness / 2.0F;
            Draw.shapeF(ctx.gfx, px, py, thickness, thickness, thickness / 2.0F, color);
         }
      }
   }

   private static void drawRaw(HudDrawContext ctx, String text, float x, float y, int argb) {
      ctx.gfx.text(ctx.font(), Component.literal(text), (int)x, (int)y, argb, false);
   }

   private static String stable(String s) {
      StringBuilder b = new StringBuilder(s.length());

      for (int i = 0; i < s.length(); i++) {
         char ch = s.charAt(i);
         b.append(Character.isDigit(ch) ? '0' : ch);
      }

      return b.toString();
   }

   private static int withAlpha(int rgb, float alpha) {
      int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
      return a << 24 | rgb & 16777215;
   }

   private static int lerpColor(int from, int to, float t) {
      float f = Math.max(0.0F, Math.min(1.0F, t));
      int a = Math.round((float)(from >>> 24 & 0xFF) + (float)((to >>> 24 & 0xFF) - (from >>> 24 & 0xFF)) * f);
      int r = Math.round((float)(from >> 16 & 0xFF) + (float)((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * f);
      int g = Math.round((float)(from >> 8 & 0xFF) + (float)((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * f);
      int b = Math.round((float)(from & 0xFF) + (float)((to & 0xFF) - (from & 0xFF)) * f);
      return a << 24 | r << 16 | g << 8 | b;
   }
}
