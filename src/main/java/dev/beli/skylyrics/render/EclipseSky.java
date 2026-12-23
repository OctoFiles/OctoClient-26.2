package dev.beli.skylyrics.render;

final class EclipseSky {
   static final float DEG = (float) (Math.PI / 180.0);
   static final float BAND = 1.0F;
   static final float CORONA = 0.95F;
   static final float SUN_YAW = 3.0F;
   static final float SUN_ELEV = 13.0F;
   static final float HORIZON_FADE = 3.0F;
   static final int DISC_RGB = 197382;
   static final float DISC_LAYER = 0.995F;
   static final int DISC_STEP = 3;
   static final float SUN_RADIUS = 2.5F;
   private static final float[] CORONA_AT = new float[]{1.0F, 1.05F, 1.1F, 1.3F, 1.6F, 2.0F, 2.5F, 3.0F, 4.0F, 5.0F};
   private static final int[] CORONA_RGB = new int[]{14203016, 15256480, 15774830, 15312468, 12609076, 8010270, 4595726, 2494986, 656386, 0};
   private static final float STREAK_TILT = -5.0F;
   private static final float[] LEFT_AT = new float[]{1.0F, 2.25F, 3.0F, 4.0F, 5.0F, 6.2F};
   private static final int[] LEFT_RGB = new int[]{16302718, 16173190, 15643228, 14183223, 7021839, 0};
   private static final float[] RIGHT_AT = new float[]{1.0F, 2.0F, 3.0F, 4.0F, 4.8F};
   private static final int[] RIGHT_RGB = new int[]{15772270, 15109205, 11557424, 5908500, 0};
   private static final float STREAK_HALF = 1.0F;
   private static final float STREAK_TIP = 0.15F;
   private static final float[][] RAYS = new float[][]{
      {-90.0F, 0.42F, 4.3F},
      {-118.0F, 0.36F, 4.1F},
      {-140.0F, 0.3F, 3.6F},
      {-68.0F, 0.28F, 3.4F},
      {-40.0F, 0.18F, 3.0F},
      {95.0F, 0.3F, 3.7F},
      {128.0F, 0.2F, 3.1F},
      {60.0F, 0.2F, 3.0F},
      {-165.0F, 0.15F, 2.8F},
      {20.0F, 0.12F, 2.6F}
   };
   private static final int RAY_RGB = 15764550;
   private static final float RAY_WIDTH = 13.0F;
   static final float[] RINGS = new float[]{1.0F, 1.04F, 1.08F, 1.14F, 1.25F, 1.4F, 1.6F, 1.8F, 2.05F, 2.35F, 2.7F, 3.1F, 3.6F, 4.2F, 4.9F, 5.6F, 6.4F, 7.2F};
   static final int SEGMENTS = 144;
   static final float BAND_YAW = 3.0F;
   static final float BAND_ELEV = 33.0F;
   static final float BAND_SLOPE = -8.0F;
   static final int BAND_RGB = 13156070;
   private static final float BAND_PEAK = 0.16F;
   private static final float BAND_SIGMA = 6.0F;
   static final int BAND_SEGMENTS = 144;
   static final int BAND_ROWS = 12;
   private static final float BAND_HALF = 16.0F;
   static final float[] WEDGE_FWD = new float[144];
   static final float[] WEDGE_RIGHT = new float[144];
   static final float[] WEDGE_UP = new float[144];
   static final float[] WEDGE_RADIUS = new float[144];
   static final int[] CORONA_GRID = new int[RINGS.length * 145];
   static final float[] RING_COS = new float[145];
   static final float[] RING_SIN = new float[145];
   static final float[] BAND_GRID = new float[1885];
   static final float[] ALONG_COS = new float[145];
   static final float[] ALONG_SIN = new float[145];
   static final float[] ACROSS_COS = new float[13];
   static final float[] ACROSS_SIN = new float[13];
   static final float CORONA_REACH;
   static final float DISC_REACH = 0.04581489F;
   static final float BAND_REACH = 0.33903018F;
   private final SkyCanvas.SkyFrame frame = new SkyCanvas.SkyFrame();
   private final boolean[] wedgeShown = new boolean[144];
   private final boolean[] bandShown = new boolean[144];
   private final float[] axisA = new float[3];
   private final float[] axisB = new float[3];
   private final float[] pole = new float[3];
   private final KeptQuads coronaQuads = new KeptQuads((RINGS.length - 1) * 144);
   private final KeptQuads bandQuads = new KeptQuads(1728);
   private final KeptQuads discQuads = new KeptQuads(48);
   private float coronaYaw = Float.NaN;
   private float coronaRadius = Float.NaN;
   private float bandYaw = Float.NaN;
   private float bandRadius = Float.NaN;
   private float discYaw = Float.NaN;
   private float discRadius = Float.NaN;
   private final int[] bandArgb = new int[BAND_GRID.length];
   private float bandLevel = Float.NaN;
   int bandTints;
   private static final int[] DISC_COLOUR;

   private static float[] cornerAt(int ring, int j) {
      float a = RINGS[ring] * (float)Math.tan(0.04363323F) * RING_COS[j];
      float b = RINGS[ring] * (float)Math.tan(0.04363323F) * RING_SIN[j];
      float l = (float)Math.sqrt((double)(1.0F + a * a + b * b));
      return new float[]{1.0F / l, a / l, b / l};
   }

   private static void wedges() {
      for (int j = 0; j < 144; j++) {
         float sx = 0.0F;
         float sy = 0.0F;
         float sz = 0.0F;

         for (int i = 0; i < RINGS.length; i++) {
            for (int k = j; k <= j + 1; k++) {
               float[] p = cornerAt(i, k);
               sx += p[0];
               sy += p[1];
               sz += p[2];
            }
         }

         float l = (float)Math.sqrt((double)(sx * sx + sy * sy + sz * sz));
         sx /= l;
         sy /= l;
         sz /= l;
         float least = 1.0F;

         for (int i = 0; i < RINGS.length; i++) {
            for (int k = j; k <= j + 1; k++) {
               float[] p = cornerAt(i, k);
               least = Math.min(least, sx * p[0] + sy * p[1] + sz * p[2]);
            }
         }

         WEDGE_FWD[j] = sx;
         WEDGE_RIGHT[j] = sy;
         WEDGE_UP[j] = sz;
         WEDGE_RADIUS[j] = (float)Math.acos((double)Math.max(-1.0F, least)) + 0.005F;
      }
   }

   private boolean wedgeVisible(int j, SkyView view) {
      float f = WEDGE_FWD[j];
      float r = WEDGE_RIGHT[j];
      float u = WEDGE_UP[j];
      return view.capVisible(
         f * this.frame.dx + r * this.frame.ux + u * this.frame.vx,
         f * this.frame.dy + r * this.frame.uy + u * this.frame.vy,
         f * this.frame.dz + r * this.frame.uz + u * this.frame.vz,
         WEDGE_RADIUS[j]
      );
   }

   static int light(float x, float y) {
      float r = (float)Math.sqrt((double)(x * x + y * y));
      if (r < 1.0F) {
         return 0;
      } else {
         int corona = SkyColors.ramp(CORONA_AT, CORONA_RGB, r);
         float tilt = -0.08726646F;
         float s = x * (float)Math.cos((double)tilt) + y * (float)Math.sin((double)tilt);
         float q = -x * (float)Math.sin((double)tilt) + y * (float)Math.cos((double)tilt);
         float[] at = s < 0.0F ? LEFT_AT : RIGHT_AT;
         int[] rgb = s < 0.0F ? LEFT_RGB : RIGHT_RGB;
         float len = at[at.length - 1];
         float d = Math.abs(s);
         float taper = (float)Math.pow((double)Math.max(0.0F, 1.0F - d / len * (d / len)), 0.3);
         float half = 1.0F * taper + 0.15F;
         float across = (float)Math.exp((double)(-(q / half) * (q / half)));
         int streak = SkyColors.sub(SkyColors.ramp(at, rgb, d), SkyColors.ramp(CORONA_AT, CORONA_RGB, d));
         int out = SkyColors.add(corona, SkyColors.scale(streak, across));
         float angle = (float)Math.toDegrees(Math.atan2((double)y, (double)x));
         float rays = 0.0F;

         for (float[] ray : RAYS) {
            float diff = Math.abs(angle - ray[0]) % 360.0F;
            diff = Math.min(diff, 360.0F - diff);
            float reach = SkyColors.clamp01(1.0F - (r - 1.0F) / (ray[2] - 1.0F));
            rays += ray[1] * (float)Math.exp((double)(-(diff / 13.0F) * (diff / 13.0F))) * reach * reach;
         }

         return SkyColors.add(out, SkyColors.scale(15764550, rays));
      }
   }

   static float band(float along, float across) {
      float body = (float)Math.exp((double)(-0.5F * (across / 6.0F) * (across / 6.0F)));
      float wisp = 0.7F + 0.6F * roundNoise(along, across, 9.0F, 6.0F, 17);
      float dust = SkyColors.smooth((roundNoise(along, across, 7.0F, 4.0F, 29) - 0.45F) / 0.25F);
      float lane = (float)Math.exp((double)(-0.5F * (across / 4.2F) * (across / 4.2F)));
      return 0.16F * body * wisp * (1.0F - 0.85F * dust * lane);
   }

   private static float roundNoise(float along, float across, float sizeAlong, float sizeAcross, int seed) {
      float w = along / 360.0F;
      float a = SkyColors.noise(along / sizeAlong, across / sizeAcross, seed);
      float b = SkyColors.noise((along - 360.0F) / sizeAlong, across / sizeAcross, seed);
      return a * (1.0F - w) + b * w;
   }

   void draw(SkyCanvas c, float radius, float baseYaw, float level, double time) {
      this.draw(c, radius, baseYaw, level, time, SkyView.ALL);
   }

   void draw(SkyCanvas c, float radius, float baseYaw, float level, double time, SkyView view) {
      c.fadeBelowHorizon(3.0F);
      this.band(c, radius * 1.0F, baseYaw, level, view);
      this.corona(c, radius * 0.95F, baseYaw, level, time, view);
      c.fadeBelowHorizon(0.0F);
   }

   void drawDisc(SkyCanvas c, float radius, float baseYaw, float level) {
      this.drawDisc(c, radius, baseYaw, level, SkyView.ALL);
   }

   void drawDisc(SkyCanvas c, float radius, float baseYaw, float level, SkyView view) {
      this.frame.aim(baseYaw + 3.0F, 13.0F);
      if (view.capVisible(this.frame.dx, this.frame.dy, this.frame.dz, 0.04581489F)) {
         float r = radius * 0.95F * 0.995F;
         if (!KeptQuads.same(baseYaw, this.discYaw) || !KeptQuads.same(r, this.discRadius) || !KeptQuads.same(c.horizonFade(), this.discQuads.fade())) {
            this.discQuads.begin(c.horizonFade());
            float tanR = (float)Math.tan(0.04363323F);

            for (int j = 0; j < 144; j += 3) {
               int k = Math.min(144, j + 3);
               this.discQuads.at(this.frame, 0.0F, 0.0F, r, 0);
               this.discQuads.at(this.frame, 0.0F, 0.0F, r, 0);
               this.discQuads.at(this.frame, tanR * RING_COS[k], tanR * RING_SIN[k], r, 0);
               this.discQuads.at(this.frame, tanR * RING_COS[j], tanR * RING_SIN[j], r, 0);
            }

            this.discYaw = baseYaw;
            this.discRadius = r;
         }

         int alpha = SkyColors.argb(0, level);

         for (int q = 0; q < 48; q++) {
            this.discQuads.draw(c, q, alpha, DISC_COLOUR);
         }
      }
   }

   private void corona(SkyCanvas c, float r, float baseYaw, float level, double time, SkyView view) {
      this.frame.aim(baseYaw + 3.0F, 13.0F);
      if (view.capVisible(this.frame.dx, this.frame.dy, this.frame.dz, CORONA_REACH)) {
         if (!KeptQuads.same(baseYaw, this.coronaYaw) || !KeptQuads.same(r, this.coronaRadius) || !KeptQuads.same(c.horizonFade(), this.coronaQuads.fade())) {
            this.placeCorona(c, r, baseYaw);
         }

         int alpha = SkyColors.argb(0, level * (0.94F + 0.06F * (float)Math.sin((double)SkyClock.phase(time, 0.8, 0.0))));

         for (int j = 0; j < 144; j++) {
            this.wedgeShown[j] = this.wedgeVisible(j, view);
         }

         for (int i = 0; i + 1 < RINGS.length; i++) {
            for (int j = 0; j < 144; j++) {
               if (this.wedgeShown[j]) {
                  this.coronaQuads.draw(c, i * 144 + j, alpha, CORONA_GRID);
               }
            }
         }
      }
   }

   private void placeCorona(SkyCanvas c, float r, float baseYaw) {
      this.coronaQuads.begin(c.horizonFade());
      float tanR = (float)Math.tan(0.04363323F);

      for (int i = 0; i + 1 < RINGS.length; i++) {
         float a0 = RINGS[i] * tanR;
         float a1 = RINGS[i + 1] * tanR;
         int row0 = i * 145;
         int row1 = row0 + 144 + 1;

         for (int j = 0; j < 144; j++) {
            this.coronaQuads.at(this.frame, a0 * RING_COS[j], a0 * RING_SIN[j], r, row0 + j);
            this.coronaQuads.at(this.frame, a0 * RING_COS[j + 1], a0 * RING_SIN[j + 1], r, row0 + j + 1);
            this.coronaQuads.at(this.frame, a1 * RING_COS[j + 1], a1 * RING_SIN[j + 1], r, row1 + j + 1);
            this.coronaQuads.at(this.frame, a1 * RING_COS[j], a1 * RING_SIN[j], r, row1 + j);
         }
      }

      this.coronaYaw = baseYaw;
      this.coronaRadius = r;
   }

   private void band(SkyCanvas c, float r, float baseYaw, float level, SkyView view) {
      this.frame.aim(baseYaw + 3.0F, 33.0F);
      float cs = (float)Math.cos(-0.13962634F);
      float sn = (float)Math.sin(-0.13962634F);
      this.axisA[0] = this.frame.dx;
      this.axisA[1] = this.frame.dy;
      this.axisA[2] = this.frame.dz;
      this.axisB[0] = cs * this.frame.ux + sn * this.frame.vx;
      this.axisB[1] = cs * this.frame.uy + sn * this.frame.vy;
      this.axisB[2] = cs * this.frame.uz + sn * this.frame.vz;
      cross(this.axisA, this.axisB, this.pole);
      boolean any = false;

      for (int j = 0; j < 144; j++) {
         float ca = ALONG_COS[j] + ALONG_COS[j + 1];
         float sa = ALONG_SIN[j] + ALONG_SIN[j + 1];
         float l = (float)Math.sqrt((double)(ca * ca + sa * sa));
         ca /= l;
         sa /= l;
         this.bandShown[j] = view.capVisible(
            ca * this.axisA[0] + sa * this.axisB[0], ca * this.axisA[1] + sa * this.axisB[1], ca * this.axisA[2] + sa * this.axisB[2], 0.33903018F
         );
         any |= this.bandShown[j];
      }

      if (any) {
         if (!KeptQuads.same(baseYaw, this.bandYaw) || !KeptQuads.same(r, this.bandRadius) || !KeptQuads.same(c.horizonFade(), this.bandQuads.fade())) {
            this.bandQuads.begin(c.horizonFade());

            for (int i = 0; i < 12; i++) {
               for (int j = 0; j < 144; j++) {
                  this.bandPoint(j, i, r);
                  this.bandPoint(j + 1, i, r);
                  this.bandPoint(j + 1, i + 1, r);
                  this.bandPoint(j, i + 1, r);
               }
            }

            this.bandYaw = baseYaw;
            this.bandRadius = r;
         }

         if (!KeptQuads.same(level, this.bandLevel)) {
            this.bandLevel = level;
            this.bandTints++;

            for (int g = 0; g < BAND_GRID.length; g++) {
               this.bandArgb[g] = SkyColors.argb(13156070, BAND_GRID[g] * level);
            }
         }

         for (int i = 0; i < 12; i++) {
            for (int j = 0; j < 144; j++) {
               if (this.bandShown[j]) {
                  this.bandQuads.draw(c, i * 144 + j, this.bandArgb);
               }
            }
         }
      }
   }

   private void bandPoint(int j, int i, float r) {
      float ca = ALONG_COS[j];
      float sa = ALONG_SIN[j];
      float cp = ACROSS_COS[i] * r;
      float sp = ACROSS_SIN[i] * r;
      this.bandQuads
         .corner(
            (ca * this.axisA[0] + sa * this.axisB[0]) * cp + this.pole[0] * sp,
            (ca * this.axisA[1] + sa * this.axisB[1]) * cp + this.pole[1] * sp,
            (ca * this.axisA[2] + sa * this.axisB[2]) * cp + this.pole[2] * sp,
            i * 145 + j
         );
   }

   private static void cross(float[] a, float[] b, float[] out) {
      float x = a[1] * b[2] - a[2] * b[1];
      float y = a[2] * b[0] - a[0] * b[2];
      float z = a[0] * b[1] - a[1] * b[0];
      out[0] = x;
      out[1] = y;
      out[2] = z;
   }

   static {
      for (int j = 0; j <= 144; j++) {
         double a = (Math.PI * 2) * (double)j / 144.0;
         RING_COS[j] = (float)Math.cos(a);
         RING_SIN[j] = (float)Math.sin(a);
      }

      for (int i = 0; i < RINGS.length; i++) {
         for (int j = 0; j <= 144; j++) {
            CORONA_GRID[i * 145 + j] = light(RINGS[i] * RING_COS[j], RINGS[i] * RING_SIN[j]);
         }
      }

      wedges();

      for (int j = 0; j <= 144; j++) {
         double a = (Math.PI * 2) * (double)j / 144.0;
         ALONG_COS[j] = (float)Math.cos(a);
         ALONG_SIN[j] = (float)Math.sin(a);
      }

      for (int i = 0; i <= 12; i++) {
         float across = -16.0F + 32.0F * (float)i / 12.0F;
         ACROSS_COS[i] = (float)Math.cos((double)(across * (float) (Math.PI / 180.0)));
         ACROSS_SIN[i] = (float)Math.sin((double)(across * (float) (Math.PI / 180.0)));

         for (int j = 0; j <= 144; j++) {
            float along = 360.0F * (float)j / 144.0F;
            BAND_GRID[i * 145 + j] = band(along, across);
         }
      }

      CORONA_REACH = (float)Math.atan((double)RINGS[RINGS.length - 1] * Math.tan(0.04363323F)) + 0.02F;
      DISC_COLOUR = new int[]{197382};
   }
}
