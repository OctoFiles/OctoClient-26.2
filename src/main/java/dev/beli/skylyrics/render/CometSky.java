package dev.beli.skylyrics.render;

final class CometSky {
   private static final float DEG = (float) (Math.PI / 180.0);
   static final float YAW = 30.0F;
   static final float ELEV = 18.0F;
   static final float HEAD = 5.0F;
   static final float LENGTH = 36.0F;
   static final float TILT = 52.0F;
   static final float BEND = 0.2F;
   static final float ION_TILT = 7.0F;
   static final float LAYER = 0.96F;
   static final float ION_LAYER = 0.995F;
   static final float HEAD_LAYER = 0.99F;
   static final boolean LAYERED = true;
   static final float DRIFT = 0.03F;
   static final float HORIZON_FADE = 3.0F;
   private static final int CORE_RGB = 16055295;
   private static final int COMA_RGB = 7334080;
   private static final int DUST_RGB = 16768432;
   private static final int DUST_TIP_RGB = 16757900;
   private static final int ION_RGB = 6989055;
   private static final float CORE_PEAK = 1.0F;
   private static final float COMA_PEAK = 0.4F;
   private static final float DUST_PEAK = 0.42F;
   private static final float ION_PEAK = 0.36F;
   private static final float DUST_WIDTH = 0.02F;
   private static final float DUST_SPREAD = 0.17F;
   private static final float ION_WIDTH = 0.008F;
   private static final float ION_SPREAD = 0.04F;
   static final int RINGS = 10;
   static final int SEGMENTS = 36;
   static final int STEPS = 40;
   static final int DUST_ACROSS = 12;
   static final int ION_ACROSS = 16;
   private static final float[] STEP_AT = new float[41];
   static final float[] HEAD_A = new float[407];
   static final float[] HEAD_B = new float[HEAD_A.length];
   static final float[] DUST_A = new float[533];
   static final float[] DUST_B = new float[DUST_A.length];
   static final float[] ION_A = new float[697];
   static final float[] ION_B = new float[ION_A.length];
   static final int[] HEAD_GRID = new int[HEAD_A.length];
   static final int[] DUST_GRID = new int[DUST_A.length];
   static final float REACH;
   private final SkyCanvas.SkyFrame frame = new SkyCanvas.SkyFrame();
   final int[] ionGrid = new int[ION_A.length];
   private double ionTime = Double.NaN;
   private final KeptQuads dust = new KeptQuads(480);
   private final KeptQuads ion = new KeptQuads(640);
   private final KeptQuads head = new KeptQuads(360);
   private float keptYaw = Float.NaN;
   private float keptRadius = Float.NaN;
   static final float ION_INTERVAL = 0.033333335F;

   private static float furthest(float[] a, float[] b) {
      float most = 0.0F;

      for (int k = 0; k < a.length; k++) {
         most = Math.max(most, (float)Math.hypot((double)a[k], (double)b[k]));
      }

      return most;
   }

   static boolean streamersDue(double last, double now) {
      return !(Math.abs(now - last) < 0.033333335F);
   }

   static int head(float r) {
      float core = 1.0F * (float)Math.exp((double)(-(r / 0.12F) * (r / 0.12F)));
      float coma = 0.4F * (float)Math.exp((double)(-r / 0.3F)) * SkyColors.smooth((1.0F - r) / 0.4F);
      return SkyColors.add(SkyColors.scale(16055295, core), SkyColors.scale(7334080, coma));
   }

   static float tail(float s, float w) {
      float across = 1.0F - w * w;
      float along = SkyColors.smooth(s / 0.06F) * (1.0F - s) * (1.0F - 0.5F * s);
      return Math.max(0.0F, along) * across * across;
   }

   static float streak(float s, float w, double time) {
      return 0.45F + 1.1F * SkyColors.noise((float)((double)s - time * 0.03F) * 2.5F, (w + 1.0F) * 3.0F, 31);
   }

   private static float across(int j, int columns) {
      return 2.0F * (float)j / (float)columns - 1.0F;
   }

   private static void lay(float tilt, float bend, float width, float spread, int columns, float[] a, float[] b) {
      float length = (float)Math.tan((float) (Math.PI / 5));
      float cos = (float)Math.cos((double)(tilt * (float) (Math.PI / 180.0)));
      float sin = (float)Math.sin((double)(tilt * (float) (Math.PI / 180.0)));

      for (int i = 0; i <= 40; i++) {
         float s = STEP_AT[i];
         float cx = length * (s * cos + bend * s * s * sin);
         float cy = length * (s * sin - bend * s * s * cos);
         float dx = cos + 2.0F * bend * s * sin;
         float dy = sin - 2.0F * bend * s * cos;
         float half = length * (width + spread * s) / (float)Math.sqrt((double)(dx * dx + dy * dy));

         for (int j = 0; j <= columns; j++) {
            float w = across(j, columns);
            int k = i * (columns + 1) + j;
            a[k] = cx - dy * half * w;
            b[k] = cy + dx * half * w;
         }
      }
   }

   void draw(SkyCanvas c, float radius, float baseYaw, float level, double time) {
      this.draw(c, radius, baseYaw, level, time, SkyView.ALL);
   }

   void draw(SkyCanvas c, float radius, float baseYaw, float level, double time, SkyView view) {
      this.frame.aim(baseYaw + 30.0F, 18.0F);
      if (view.capVisible(this.frame.dx, this.frame.dy, this.frame.dz, REACH)) {
         if (streamersDue(this.ionTime, time)) {
            this.ionTime = time;

            for (int i = 0; i <= 40; i++) {
               float s = STEP_AT[i];

               for (int j = 0; j <= 16; j++) {
                  float w = across(j, 16);
                  this.ionGrid[i * 17 + j] = SkyColors.scale(6989055, 0.36F * tail(s, w) * streak(s, w, time));
               }
            }
         }

         c.fadeBelowHorizon(3.0F);
         float fade = c.horizonFade();
         if (!KeptQuads.same(baseYaw, this.keptYaw)
            || !KeptQuads.same(radius, this.keptRadius)
            || !KeptQuads.same(fade, this.dust.fade())
            || !KeptQuads.same(fade, this.ion.fade())
            || !KeptQuads.same(fade, this.head.fade())) {
            float[] r = radii(radius, true);
            this.place(this.dust, c, r[0], DUST_A, DUST_B, 40, 12);
            this.place(this.ion, c, r[1], ION_A, ION_B, 40, 16);
            this.place(this.head, c, r[2], HEAD_A, HEAD_B, 10, 36);
            this.keptYaw = baseYaw;
            this.keptRadius = radius;
         }

         int alpha = SkyColors.argb(0, level);
         draw(this.dust, c, alpha, DUST_GRID, 480);
         draw(this.ion, c, alpha, this.ionGrid, 640);
         draw(this.head, c, alpha, HEAD_GRID, 360);
         c.fadeBelowHorizon(0.0F);
      }
   }

   private void place(KeptQuads quads, SkyCanvas c, float r, float[] a, float[] b, int rows, int columns) {
      quads.begin(c.horizonFade());

      for (int i = 0; i < rows; i++) {
         int row0 = i * (columns + 1);
         int row1 = row0 + columns + 1;

         for (int j = 0; j < columns; j++) {
            quads.at(this.frame, a[row0 + j], b[row0 + j], r, row0 + j);
            quads.at(this.frame, a[row0 + j + 1], b[row0 + j + 1], r, row0 + j + 1);
            quads.at(this.frame, a[row1 + j + 1], b[row1 + j + 1], r, row1 + j + 1);
            quads.at(this.frame, a[row1 + j], b[row1 + j], r, row1 + j);
         }
      }
   }

   private static void draw(KeptQuads quads, SkyCanvas c, int alpha, int[] rgb, int count) {
      for (int q = 0; q < count; q++) {
         quads.draw(c, q, alpha, rgb);
      }
   }

   static float[] radii(float radius, boolean depth) {
      float r = radius * 0.96F;
      return depth ? new float[]{r, r * 0.995F, r * 0.99F} : new float[]{r, r, r};
   }

   static {
      for (int i = 0; i <= 40; i++) {
         float t = (float)i / 40.0F;
         STEP_AT[i] = t * t * 0.5F + t * 0.5F;
      }

      float head = (float)Math.tan(0.08726646F);

      for (int i = 0; i <= 10; i++) {
         float r = (float)i / 10.0F;
         int light = head(r);

         for (int j = 0; j <= 36; j++) {
            double a = (Math.PI * 2) * (double)j / 36.0;
            int k = i * 37 + j;
            HEAD_A[k] = r * head * (float)Math.cos(a);
            HEAD_B[k] = r * head * (float)Math.sin(a);
            HEAD_GRID[k] = light;
         }
      }

      lay(52.0F, 0.2F, 0.02F, 0.17F, 12, DUST_A, DUST_B);
      lay(59.0F, 0.0F, 0.008F, 0.04F, 16, ION_A, ION_B);

      for (int i = 0; i <= 40; i++) {
         float s = STEP_AT[i];
         int rgb = SkyColors.mix(16768432, 16757900, s);

         for (int j = 0; j <= 12; j++) {
            DUST_GRID[i * 13 + j] = SkyColors.scale(rgb, 0.42F * tail(s, across(j, 12)));
         }
      }

      REACH = (float)Math.atan((double)Math.max(furthest(HEAD_A, HEAD_B), Math.max(furthest(DUST_A, DUST_B), furthest(ION_A, ION_B)))) + 0.02F;
   }
}
