package dev.beli.skylyrics.render;

final class Constellations {
   private static final float DEG = (float) (Math.PI / 180.0);
   private static final int STAR_RGB = 16441855;
   private static final int LINE_RGB = 13482480;
   private static final float STAR_ALPHA = 0.95F;
   private static final float LINE_ALPHA = 0.4F;
   private static final float STAR_PIXELS = 1.5F;
   private static final float LINE_PIXELS = 1.3F;
   static final Constellations.Pattern[] PATTERNS = new Constellations.Pattern[]{
      new Constellations.Pattern(
         16.0F, 27.0F, 0.0F, 1.3F, new float[]{0.0F, 0.0F, 1.6F, 2.6F, 3.7F, 1.1F, 5.3F, 4.0F, 7.7F, 2.3F}, new int[]{0, 1, 1, 2, 2, 3, 3, 4}
      ),
      new Constellations.Pattern(
         78.0F,
         38.0F,
         15.0F,
         1.4F,
         new float[]{0.0F, 0.0F, 2.5F, 3.0F, 5.5F, 4.5F, 2.0F, -3.0F, 5.0F, -4.0F, -3.5F, 0.5F},
         new int[]{0, 1, 1, 2, 0, 3, 3, 4, 0, 5}
      ),
      new Constellations.Pattern(150.0F, 30.0F, -10.0F, 1.5F, new float[]{0.0F, 0.0F, 4.0F, 1.0F, 5.0F, 4.0F, 1.0F, 3.0F}, new int[]{0, 1, 1, 2, 2, 3, 3, 0}),
      new Constellations.Pattern(
         -75.0F,
         40.0F,
         20.0F,
         1.2F,
         new float[]{0.0F, 0.0F, 3.0F, 0.5F, 5.5F, 0.0F, 7.5F, -1.5F, 8.0F, -4.5F, 11.5F, -4.8F, 11.0F, -1.6F},
         new int[]{0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 3}
      ),
      new Constellations.Pattern(
         -140.0F, 26.0F, 0.0F, 1.4F, new float[]{0.0F, 0.0F, 3.0F, 2.0F, 6.0F, 0.0F, 3.0F, -2.5F, 3.0F, -6.0F}, new int[]{0, 1, 1, 2, 2, 3, 3, 0, 3, 4}
      )
   };
   private static final float[][] TAN_X = new float[PATTERNS.length][];
   private static final float[][] TAN_Y = new float[PATTERNS.length][];
   private static final float[] REACH;
   private final SkyCanvas.SkyFrame frame = new SkyCanvas.SkyFrame();

   void draw(SkyCanvas c, float radius, float baseYaw, float level, double time, float pixel) {
      this.draw(c, radius, baseYaw, level, time, pixel, SkyView.ALL);
   }

   void draw(SkyCanvas c, float radius, float baseYaw, float level, double time, float pixel, SkyView view) {
      this.draw(c, radius, baseYaw, level, 1.0F, time, pixel, view, null);
   }

   void drawOver(SkyCanvas c, float radius, float baseYaw, float level, float show, double time, float pixel, SkyView view, int[][] behind) {
      this.draw(c, radius, baseYaw, level, show, time, pixel, view, behind);
   }

   static int[][] behind(SkyMesh.Paint sky) {
      int[][] out = new int[PATTERNS.length][];
      SkyCanvas.SkyFrame f = new SkyCanvas.SkyFrame();

      for (int p = 0; p < PATTERNS.length; p++) {
         f.aim(PATTERNS[p].yaw(), PATTERNS[p].elev());
         out[p] = new int[TAN_X[p].length];

         for (int i = 0; i < out[p].length; i++) {
            float a = TAN_X[p][i];
            float b = TAN_Y[p][i];
            float x = f.dx + a * f.ux + b * f.vx;
            float y = f.dy + a * f.uy + b * f.vy;
            float z = f.dz + a * f.uz + b * f.vz;
            float l = (float)Math.sqrt((double)(x * x + y * y + z * z));
            out[p][i] = sky.at(x / l, y / l, z / l);
         }
      }

      return out;
   }

   private void draw(SkyCanvas c, float radius, float baseYaw, float level, float show, double time, float pixel, SkyView view, int[][] behind) {
      int line = SkyColors.argb(13482480, 0.4F * level);
      float half = 1.3F * pixel / 2.0F;
      float s = 1.5F * pixel;

      for (int p = 0; p < PATTERNS.length; p++) {
         Constellations.Pattern pat = PATTERNS[p];
         this.frame.aim(baseYaw + pat.yaw(), pat.elev());
         if (view.capVisible(this.frame.dx, this.frame.dy, this.frame.dz, REACH[p] + 3.0F * pixel)) {
            float[] xs = TAN_X[p];
            float[] ys = TAN_Y[p];
            int[] lines = pat.lines();

            for (int k = 0; k + 1 < lines.length; k += 2) {
               int from = lines[k];
               int to = lines[k + 1];
               float ax = xs[from];
               float ay = ys[from];
               float bx = xs[to];
               float by = ys[to];
               float len = (float)Math.sqrt((double)((bx - ax) * (bx - ax) + (by - ay) * (by - ay)));
               float nx = -(by - ay) / len * half;
               float ny = (bx - ax) / len * half;
               int lineA = behind == null ? line : SkyColors.argb(SkyColors.mix(behind[p][from], 13482480, 0.4F * show), level);
               int lineB = behind == null ? line : SkyColors.argb(SkyColors.mix(behind[p][to], 13482480, 0.4F * show), level);
               c.at(this.frame, ax + nx, ay + ny, radius, lineA);
               c.at(this.frame, bx + nx, by + ny, radius, lineB);
               c.at(this.frame, bx - nx, by - ny, radius, lineB);
               c.at(this.frame, ax - nx, ay - ny, radius, lineA);
            }

            for (int i = 0; i < xs.length; i++) {
               float twinkle = 0.85F + 0.15F * (float)Math.sin((double)SkyClock.phase(time, 1.3, (double)((float)p * 1.7F + (float)i * 2.9F)));
               int star = behind == null
                  ? SkyColors.argb(16441855, 0.95F * twinkle * level)
                  : SkyColors.argb(SkyColors.mix(behind[p][i], 16441855, 0.95F * twinkle * show), level);
               c.at(this.frame, xs[i] - s, ys[i] - s, radius, star);
               c.at(this.frame, xs[i] + s, ys[i] - s, radius, star);
               c.at(this.frame, xs[i] + s, ys[i] + s, radius, star);
               c.at(this.frame, xs[i] - s, ys[i] + s, radius, star);
            }
         }
      }
   }

   static {
      for (int p = 0; p < PATTERNS.length; p++) {
         Constellations.Pattern pat = PATTERNS[p];
         int n = pat.stars().length / 2;
         float cx = 0.0F;
         float cy = 0.0F;

         for (int i = 0; i < n; i++) {
            cx += pat.stars()[2 * i] / (float)n;
            cy += pat.stars()[2 * i + 1] / (float)n;
         }

         float cos = (float)Math.cos((double)(pat.roll() * (float) (Math.PI / 180.0)));
         float sin = (float)Math.sin((double)(pat.roll() * (float) (Math.PI / 180.0)));
         TAN_X[p] = new float[n];
         TAN_Y[p] = new float[n];

         for (int i = 0; i < n; i++) {
            float x = (pat.stars()[2 * i] - cx) * pat.scale();
            float y = (pat.stars()[2 * i + 1] - cy) * pat.scale();
            TAN_X[p][i] = (float)Math.tan((double)((x * cos - y * sin) * (float) (Math.PI / 180.0)));
            TAN_Y[p][i] = (float)Math.tan((double)((x * sin + y * cos) * (float) (Math.PI / 180.0)));
         }
      }

      REACH = new float[PATTERNS.length];

      for (int p = 0; p < PATTERNS.length; p++) {
         double far = 0.0;

         for (int i = 0; i < TAN_X[p].length; i++) {
            far = Math.max(far, Math.atan(Math.hypot((double)TAN_X[p][i], (double)TAN_Y[p][i])));
         }

         REACH[p] = (float)far * 1.02F;
      }
   }

   static record Pattern(float yaw, float elev, float roll, float scale, float[] stars, int[] lines) {
   }
}
