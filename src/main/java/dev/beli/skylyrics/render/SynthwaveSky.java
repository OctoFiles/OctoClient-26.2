package dev.beli.skylyrics.render;

import java.util.Arrays;

final class SynthwaveSky {
   static final float DEG = (float) (Math.PI / 180.0);
   static final float DOME = 1.0F;
   static final float SWIRL = 0.975F;
   static final float SUN_SKY = 0.95F;
   static final float STARS = 0.93F;
   static final float DISC = 0.91F;
   static final float SUN_YAW = 26.0F;
   static final float SUN_ELEV = 6.5F;
   static final float SUN_RADIUS = 11.5F;
   private static final float SWIRL_ELEV = 62.0F;
   private static final float[] SKY_AT = new float[]{0.0F, 10.0F, 21.0F, 32.0F, 42.0F, 56.0F, 90.0F};
   private static final int[] SKY_RGB = new int[]{11616447, 7348862, 4921183, 3739982, 3215174, 2690367, 1968692};
   static final float HORIZON_FADE = 3.0F;
   private static final float[] DOME_ROWS = new float[]{-3.0F, 0.0F, 3.0F, 6.0F, 10.0F, 15.0F, 21.0F, 26.0F, 32.0F, 42.0F, 56.0F, 70.0F, 90.0F};
   private static final int DOME_COLUMNS = 36;
   private static final int SWIRL_INK = 525086;
   private static final float SWIRL_DARK = 0.75F;
   private static final float SWIRL_REACH = 38.0F;
   private static final float RING_PERIOD = 2.8F;
   private static final float RING_DEPTH = 0.28F;
   private static final int SWIRL_RINGS = 57;
   private static final int SWIRL_SEGMENTS = 40;
   private static final float SWIRL_STEP = 0.7F;
   static final int STAR_COUNT = 320;
   static final int STAR_RGB = 16051455;
   private static final float STAR_CLEAR = 1.3F;
   private static final float[] FACE_AT = new float[]{0.0F, 0.25F, 0.5F, 1.0F};
   private static final int[] FACE_RGB = new int[]{16766583, 16754790, 16678505, 16733065};
   static final float GAP_START = 0.28F;
   static final float GAP_PITCH = 0.085F;
   static final float GAP_WIDTH = 0.014F;
   static final float GAP_GROWTH = 0.005F;
   private static final int FACE_ROWS = 40;
   private static final int GAP_RGB = 16083651;
   private static final int GLOW_RGB = 16142556;
   private static final int HALO_RGB = 15222998;
   private static final float GLOW_SOLID = 1.06F;
   private static final float GLOW_HALF = 0.26F;
   private static final float GLOW_END = 1.8F;
   private static final float HALO_PEAK = 0.45F;
   private static final float HALO_END = 3.2F;
   private static final float GLOW_STEP = 0.05F;
   private static final float HALO_STEP = 0.1F;
   private static final int SUN_SEGMENTS = 48;
   static final float TAN_SUN = (float)Math.tan(0.20071286F);
   private static final SkyCanvas.SkyFrame SUN_FRAME = new SkyCanvas.SkyFrame().aim(26.0F, 6.5F);
   private static final SkyCanvas.SkyFrame SWIRL_FRAME = new SkyCanvas.SkyFrame().aim(0.0F, 62.0F);
   static final SkyMesh DOME_MESH;
   static final SkyMesh SWIRL_MESH;
   static final SkyMesh SUN_MESH;
   static final SkyMesh DOME_WHOLE = new SkyMesh(DOME_ROWS.length, 37).asDome(DOME_ROWS, 36);
   static final SkyMesh SWIRL_WHOLE;
   static final SkyMesh SUN_WHOLE;
   static final float[] STAR_YAW = new float[320];
   static final float[] STAR_ELEV = new float[320];
   static final float[] STAR_SIZE = new float[320];
   static final float[] STAR_ALPHA = new float[320];
   static final int[] STAR_SKY = new int[320];
   static final float[] STAR_X = new float[320];
   static final float[] STAR_Y = new float[320];
   static final float[] STAR_Z = new float[320];
   static final float STAR_REACH = 0.02F;
   static final float SUN_REACH = 0.2107485F;
   static final float[] FACE_T;
   static final boolean[] FACE_FILL;
   static final int[] FACE_ROW_RGB;
   static final int[][] CONSTELLATIONS_BEHIND;
   private final SkyCanvas.SkyFrame frame = new SkyCanvas.SkyFrame();
   private final KeptQuads starQuads = new KeptQuads(320);
   private float starsYaw = Float.NaN;
   private float starsPixel = Float.NaN;
   private float starsRadius = Float.NaN;
   private final int[] starArgb = new int[320];
   private final KeptQuads faceQuads;
   private float faceYaw;
   private float faceRadius;
   private static final int FACE_STRIPES;

   SynthwaveSky() {
      this.faceQuads = new KeptQuads(FACE_STRIPES);
      this.faceYaw = Float.NaN;
      this.faceRadius = Float.NaN;
   }

   private static float[] sunRings() {
      int glow = Math.round(18.0F);
      int halo = Math.round(14.000001F);
      float[] r = new float[1 + glow + 1 + halo];

      for (int i = 0; i <= glow; i++) {
         r[1 + i] = (0.9F + 0.9F * (float)i / (float)glow) * TAN_SUN;
      }

      for (int i = 1; i <= halo; i++) {
         r[1 + glow + i] = (1.8F + 1.4000001F * (float)i / (float)halo) * TAN_SUN;
      }

      return r;
   }

   static int background(float x, float y, float z) {
      float elev = (float)Math.toDegrees(Math.asin((double)Math.max(-1.0F, Math.min(1.0F, y))));
      int rgb = skyColor(elev);
      float toSwirl = x * SWIRL_FRAME.dx + y * SWIRL_FRAME.dy + z * SWIRL_FRAME.dz;
      rgb = SkyColors.mix(rgb, 525086, swirl((float)Math.toDegrees(Math.acos((double)Math.max(-1.0F, Math.min(1.0F, toSwirl))))));
      float r = sunDistance(x, y, z);
      rgb = SkyColors.mix(rgb, 15222998, halo(r));
      int glow = SkyColors.mix(16083651, 16142556, SkyColors.smooth((r - 0.9F) / 0.15F));
      return SkyColors.mix(rgb, glow, glow(r));
   }

   static float sunDistance(float x, float y, float z) {
      float cos = x * SUN_FRAME.dx + y * SUN_FRAME.dy + z * SUN_FRAME.dz;
      return cos <= 0.0F ? Float.MAX_VALUE : (float)Math.sqrt((double)Math.max(0.0F, 1.0F - cos * cos)) / cos / TAN_SUN;
   }

   static float glow(float r) {
      if (r <= 1.06F) {
         return 1.0F;
      } else {
         float k = (r - 1.06F) / 0.26F;
         return r >= 1.8F ? 0.0F : (float)Math.exp(-Math.log(2.0) * (double)k * (double)k);
      }
   }

   static float halo(float r) {
      return 0.45F * (1.0F - SkyColors.smooth((r - 1.0F) / 2.2F));
   }

   static float gapTop(int g) {
      return 0.28F + (float)g * 0.085F;
   }

   static float gapWidth(int g) {
      return 0.014F + (float)g * 0.005F;
   }

   static boolean inGap(float t) {
      if (t < 0.28F) {
         return false;
      } else {
         int g = (int)((t - 0.28F) / 0.085F);
         return t - gapTop(g) < gapWidth(g);
      }
   }

   static float swirl(float r) {
      float body = 0.75F * (1.0F - SkyColors.smooth(r / 38.0F));
      float rings = SkyColors.smooth(r / 6.0F) * (1.0F - SkyColors.smooth((r - 26.0F) / 12.0F));
      return body * (1.0F + 0.28F * rings * (float)Math.sin((Math.PI * 2) * (double)r / 2.8F));
   }

   static int skyColor(float elevDeg) {
      return SkyColors.ramp(SKY_AT, SKY_RGB, elevDeg);
   }

   void draw(SkyCanvas c, float radius, float baseYaw, float level, double time, float pixel) {
      this.draw(c, radius, baseYaw, level, time, pixel, SkyView.ALL);
   }

   void draw(SkyCanvas c, float radius, float baseYaw, float level, double time, float pixel, SkyView view) {
      float cos = (float)Math.cos((double)(baseYaw * (float) (Math.PI / 180.0)));
      float sin = (float)Math.sin((double)(baseYaw * (float) (Math.PI / 180.0)));
      c.fadeBelowHorizonEvenly(3.0F);
      DOME_MESH.draw(c, cos, sin, radius * 1.0F, level, view);
      SWIRL_MESH.draw(c, cos, sin, radius * 0.975F, level, view);
      SUN_MESH.draw(c, cos, sin, radius * 0.95F, level, view);
      c.fadeBelowHorizon(3.0F);
      this.stars(c, radius * 0.93F, baseYaw, level, time, pixel, view);
      this.frame.aim(baseYaw + 26.0F, 6.5F);
      if (view.capVisible(this.frame.dx, this.frame.dy, this.frame.dz, 0.2107485F)) {
         this.face(c, radius * 0.91F, baseYaw, level);
      }

      c.fadeBelowHorizon(0.0F);
   }

   private void stars(SkyCanvas c, float r, float baseYaw, float level, double time, float pixel, SkyView view) {
      float cos = (float)Math.cos((double)(baseYaw * (float) (Math.PI / 180.0)));
      float sin = (float)Math.sin((double)(baseYaw * (float) (Math.PI / 180.0)));
      if (!KeptQuads.same(baseYaw, this.starsYaw)
         || !KeptQuads.same(pixel, this.starsPixel)
         || !KeptQuads.same(r, this.starsRadius)
         || !KeptQuads.same(c.horizonFade(), this.starQuads.fade())) {
         this.placeStars(c, r, baseYaw, pixel);
      }

      for (int i = 0; i < 320; i++) {
         if (STAR_ALPHA[i] != 0.0F && view.capVisibleTurned(STAR_X[i], STAR_Y[i], STAR_Z[i], cos, sin, 0.02F)) {
            float twinkle = 0.75F + 0.25F * (float)Math.sin((double)SkyClock.phase(time, 0.7 + 0.13 * (double)(i % 7), (double)((float)i * 2.3F)));
            this.starArgb[i] = SkyColors.argb(SkyColors.mix(STAR_SKY[i], 16051455, STAR_ALPHA[i] * twinkle), level);
            this.starQuads.draw(c, i, this.starArgb);
         }
      }
   }

   private void placeStars(SkyCanvas c, float r, float baseYaw, float pixel) {
      this.starQuads.begin(c.horizonFade());

      for (int i = 0; i < 320; i++) {
         float s = STAR_SIZE[i] * pixel;
         this.frame.aim(baseYaw + STAR_YAW[i], STAR_ELEV[i]);
         this.starQuads.at(this.frame, -s, -s, r, i);
         this.starQuads.at(this.frame, s, -s, r, i);
         this.starQuads.at(this.frame, s, s, r, i);
         this.starQuads.at(this.frame, -s, s, r, i);
      }

      this.starsYaw = baseYaw;
      this.starsPixel = pixel;
      this.starsRadius = r;
   }

   private static int stripes() {
      int n = 0;

      for (boolean fill : FACE_FILL) {
         n += fill ? 1 : 0;
      }

      return n;
   }

   private void face(SkyCanvas c, float r, float baseYaw, float level) {
      if (!KeptQuads.same(baseYaw, this.faceYaw) || !KeptQuads.same(r, this.faceRadius) || !KeptQuads.same(c.horizonFade(), this.faceQuads.fade())) {
         this.faceQuads.begin(c.horizonFade());

         for (int i = 0; i < FACE_FILL.length; i++) {
            if (FACE_FILL[i]) {
               float b0 = 1.0F - 2.0F * FACE_T[i];
               float b1 = 1.0F - 2.0F * FACE_T[i + 1];
               float w0 = (float)Math.sqrt((double)Math.max(0.0F, 1.0F - b0 * b0));
               float w1 = (float)Math.sqrt((double)Math.max(0.0F, 1.0F - b1 * b1));
               this.faceQuads.at(this.frame, -w0 * TAN_SUN, b0 * TAN_SUN, r, i);
               this.faceQuads.at(this.frame, w0 * TAN_SUN, b0 * TAN_SUN, r, i);
               this.faceQuads.at(this.frame, w1 * TAN_SUN, b1 * TAN_SUN, r, i + 1);
               this.faceQuads.at(this.frame, -w1 * TAN_SUN, b1 * TAN_SUN, r, i + 1);
            }
         }

         this.faceYaw = baseYaw;
         this.faceRadius = r;
      }

      int alpha = SkyColors.argb(0, level);

      for (int q = 0; q < FACE_STRIPES; q++) {
         this.faceQuads.draw(c, q, alpha, FACE_ROW_RGB);
      }
   }

   static {
      for (int i = 0; i < DOME_ROWS.length; i++) {
         double e = (double)(DOME_ROWS[i] * (float) (Math.PI / 180.0));
         int rgb = skyColor(DOME_ROWS[i]);

         for (int j = 0; j <= 36; j++) {
            double yaw = (Math.PI * 2) * (double)j / 36.0;
            DOME_WHOLE.set(i, j, (float)(-Math.cos(e) * Math.sin(yaw)), (float)Math.sin(e), (float)(Math.cos(e) * Math.cos(yaw)), rgb);
         }
      }

      float[] swirlRings = new float[58];

      for (int i = 0; i <= 57; i++) {
         swirlRings[i] = (float)Math.tan((double)((float)i * 0.7F * (float) (Math.PI / 180.0)));
      }

      SWIRL_WHOLE = SkyMesh.polar(SWIRL_FRAME, swirlRings, 40, SynthwaveSky::background);
      SUN_WHOLE = SkyMesh.polar(SUN_FRAME, sunRings(), 48, SynthwaveSky::background);
      SUN_MESH = SUN_WHOLE.cut(SkyCut.horizon(), SkyCut.belowHorizon(DOME_WHOLE.belowRow(0)));
      SWIRL_MESH = SWIRL_WHOLE.cut(SUN_WHOLE.outline());
      DOME_MESH = DOME_WHOLE.cut(SWIRL_WHOLE.outline(), SUN_WHOLE.outline());
      SkyCanvas.SkyFrame f = new SkyCanvas.SkyFrame();
      float lo = (float)Math.sin((float) (Math.PI / 18));
      float hi = (float)Math.sin((float) (Math.PI * 4.0 / 9.0));

      for (int i = 0; i < 320; i++) {
         STAR_YAW[i] = SkyColors.hash(i * 3 + 101) * 360.0F;
         STAR_ELEV[i] = (float)Math.toDegrees(Math.asin((double)(lo + (hi - lo) * SkyColors.hash(i * 3 + 102))));
         float k = SkyColors.hash(i * 3 + 103);
         STAR_SIZE[i] = 0.9F + 0.7F * k;
         f.aim(STAR_YAW[i], STAR_ELEV[i]);
         STAR_X[i] = f.dx;
         STAR_Y[i] = f.dy;
         STAR_Z[i] = f.dz;
         STAR_ALPHA[i] = sunDistance(f.dx, f.dy, f.dz) < 1.3F ? 0.0F : 0.18F + 0.4F * k * k;
         STAR_SKY[i] = background(f.dx, f.dy, f.dz);
      }

      float[] t = new float[144];
      int n = 0;

      for (int k = 0; k < 40; k++) {
         t[n++] = (float)(1.0 - Math.cos(Math.PI * (double)k / 40.0)) / 2.0F;
      }

      for (int g = 0; gapTop(g) < 1.0F; g++) {
         t[n++] = gapTop(g);
         t[n++] = Math.min(1.0F, gapTop(g) + gapWidth(g));
      }

      t[n++] = 1.0F;
      Arrays.sort(t, 0, n);
      float[] rows = new float[n];
      int m = 0;

      for (int i = 0; i < n; i++) {
         if (m == 0 || t[i] - rows[m - 1] > 1.0E-4F) {
            rows[m++] = t[i];
         }
      }

      FACE_T = Arrays.copyOf(rows, m);
      FACE_FILL = new boolean[m - 1];
      FACE_ROW_RGB = new int[m];

      for (int ix = 0; ix < m; ix++) {
         FACE_ROW_RGB[ix] = SkyColors.ramp(FACE_AT, FACE_RGB, FACE_T[ix]);
         if (ix < m - 1) {
            FACE_FILL[ix] = !inGap((FACE_T[ix] + FACE_T[ix + 1]) / 2.0F);
         }
      }

      CONSTELLATIONS_BEHIND = Constellations.behind(SynthwaveSky::background);
      FACE_STRIPES = stripes();
   }
}
