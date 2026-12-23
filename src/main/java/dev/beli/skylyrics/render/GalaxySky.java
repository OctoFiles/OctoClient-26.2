package dev.beli.skylyrics.render;

final class GalaxySky {
   private static final float DEG = (float) (Math.PI / 180.0);
   static final float YAW = -38.0F;
   static final float ELEV = 46.0F;
   static final float RADIUS = 17.0F;
   static final float LEAN = 58.0F;
   static final float ROLL = -24.0F;
   private static final float LEAN_COS = (float)Math.cos(1.012291F);
   private static final float ROLL_COS = (float)Math.cos(-0.41887903F);
   private static final float ROLL_SIN = (float)Math.sin(-0.41887903F);
   static final float LAYER = 0.97F;
   static final float SPIN = 0.026F;
   private static final float HORIZON_FADE = 3.0F;
   private static final int CORE_RGB = 15916464;
   private static final int DISC_RGB = 7239860;
   private static final int ARM_RGB = 7247615;
   private static final int KNOT_RGB = 16742592;
   private static final float CORE_SCALE = 0.07F;
   private static final float DISC_SCALE = 0.32F;
   private static final float CORE_PEAK = 0.95F;
   private static final float DISC_PEAK = 0.12F;
   private static final float ARM_PEAK = 0.34F;
   private static final float KNOT_PEAK = 0.3F;
   private static final float WIND = 2.2F;
   private static final float ARM_START = 0.08F;
   static final int RINGS = 22;
   static final int SEGMENTS = 120;
   private static final float[] RING_AT = new float[23];
   private static final float[] COS = new float[121];
   private static final float[] SIN = new float[121];
   private static final int[] GRID = new int[2783];
   private final SkyCanvas.SkyFrame frame = new SkyCanvas.SkyFrame();
   private final float[] pointX = new float[2783];
   private final float[] pointY = new float[this.pointX.length];
   private final float[] pointZ = new float[this.pointX.length];
   private final int[] pointArgb = new int[this.pointX.length];
   private final float[] turnedCos = new float[121];
   private final float[] turnedSin = new float[121];
   private final float[] slanted = new float[2];

   static int light(float r, float angle) {
      float core = 0.95F * (float)Math.exp((double)(-(r / 0.07F) * (r / 0.07F)));
      float rim = SkyColors.smooth((1.0F - r) / 0.35F);
      float disc = 0.12F * (float)Math.exp((double)(-r / 0.32F)) * rim;
      int out = SkyColors.add(SkyColors.scale(15916464, core), SkyColors.scale(7239860, disc));
      if (r <= 0.08F) {
         return out;
      } else {
         float arm = arm(r, angle) * rim * SkyColors.smooth((r - 0.08F) / 0.12F);
         float clump = 0.55F + 0.9F * roundNoise(r, angle, 11);
         float knots = SkyColors.smooth((roundNoise(r, angle, 23) - 0.62F) / 0.2F);
         out = SkyColors.add(out, SkyColors.scale(7247615, 0.34F * arm * clump));
         return SkyColors.add(out, SkyColors.scale(16742592, 0.3F * arm * arm * knots));
      }
   }

   static float arm(float r, float angle) {
      float phase = angle * (float) (Math.PI / 180.0) - 2.2F * (float)Math.log((double)(r / 0.08F));
      float wave = 0.5F + 0.5F * (float)Math.cos((double)(2.0F * phase));
      return (float)Math.pow((double)wave, (double)(2.0F + 4.0F * r));
   }

   private static float roundNoise(float r, float angle, int seed) {
      float w = angle / 360.0F;
      float a = SkyColors.noise(angle / 30.0F, r * 9.0F, seed);
      float b = SkyColors.noise((angle - 360.0F) / 30.0F, r * 9.0F, seed);
      return a * (1.0F - w) + b * w;
   }

   void draw(SkyCanvas c, float radius, float baseYaw, float level, double time) {
      this.draw(c, radius, baseYaw, level, time, SkyView.ALL);
   }

   void draw(SkyCanvas c, float radius, float baseYaw, float level, double time, SkyView view) {
      this.frame.aim(baseYaw + -38.0F, 46.0F);
      if (view.capVisible(this.frame.dx, this.frame.dy, this.frame.dz, 0.31154126F)) {
         float spin = SkyClock.phase(time, 0.026F, 0.0);
         float cs = (float)Math.cos((double)spin);
         float sn = (float)Math.sin((double)spin);

         for (int j = 0; j <= 120; j++) {
            this.turnedCos[j] = COS[j] * cs - SIN[j] * sn;
            this.turnedSin[j] = SIN[j] * cs + COS[j] * sn;
         }

         float r = radius * 0.97F;
         float size = (float)Math.tan(0.29670596F);
         c.fadeBelowHorizon(3.0F);

         for (int i = 0; i <= 22; i++) {
            float out = RING_AT[i] * size;

            for (int j = 0; j <= 120; j++) {
               float[] s = this.slant(out * this.turnedCos[j], out * this.turnedSin[j]);
               float x = this.frame.dx + s[0] * this.frame.ux + s[1] * this.frame.vx;
               float y = this.frame.dy + s[0] * this.frame.uy + s[1] * this.frame.vy;
               float z = this.frame.dz + s[0] * this.frame.uz + s[1] * this.frame.vz;
               float k = r / (float)Math.sqrt((double)(x * x + y * y + z * z));
               int n = i * 121 + j;
               this.pointX[n] = x * k;
               this.pointY[n] = y * k;
               this.pointZ[n] = z * k;
               this.pointArgb[n] = SkyColors.argb(GRID[n], level);
            }
         }

         for (int i = 0; i < 22; i++) {
            int row0 = i * 121;
            int row1 = row0 + 120 + 1;

            for (int j = 0; j < 120; j++) {
               c.vertex(this.pointX[row0 + j], this.pointY[row0 + j], this.pointZ[row0 + j], this.pointArgb[row0 + j]);
               c.vertex(this.pointX[row0 + j + 1], this.pointY[row0 + j + 1], this.pointZ[row0 + j + 1], this.pointArgb[row0 + j + 1]);
               c.vertex(this.pointX[row1 + j + 1], this.pointY[row1 + j + 1], this.pointZ[row1 + j + 1], this.pointArgb[row1 + j + 1]);
               c.vertex(this.pointX[row1 + j], this.pointY[row1 + j], this.pointZ[row1 + j], this.pointArgb[row1 + j]);
            }
         }

         c.fadeBelowHorizon(0.0F);
      }
   }

   float[] slant(float x, float y) {
      float squashed = y * LEAN_COS;
      this.slanted[0] = x * ROLL_COS - squashed * ROLL_SIN;
      this.slanted[1] = x * ROLL_SIN + squashed * ROLL_COS;
      return this.slanted;
   }

   static {
      for (int i = 0; i <= 22; i++) {
         float t = (float)i / 22.0F;
         RING_AT[i] = t * t * 0.6F + t * 0.4F;
      }

      for (int j = 0; j <= 120; j++) {
         double a = (Math.PI * 2) * (double)j / 120.0;
         COS[j] = (float)Math.cos(a);
         SIN[j] = (float)Math.sin(a);
      }

      for (int i = 0; i <= 22; i++) {
         for (int j = 0; j <= 120; j++) {
            GRID[i * 121 + j] = light(RING_AT[i], 360.0F * (float)j / 120.0F);
         }
      }
   }
}
