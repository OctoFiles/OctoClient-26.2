package dev.beli.skylyrics.render;

final class MoonlitSky {
   static final float DEG = (float) (Math.PI / 180.0);
   static final float DOME = 1.0F;
   static final float GLOW_SKY = 0.975F;
   static final float CLOUDS = 0.95F;
   static final float STARS = 0.935F;
   static final float DISC = 0.92F;
   static final float MOON_YAW = -32.0F;
   static final float MOON_ELEV = 25.0F;
   static final float MOON_RADIUS = 4.5F;
   private static final float TAN_MOON = (float)Math.tan(0.07853982F);
   private static final SkyCanvas.SkyFrame MOON_FRAME = new SkyCanvas.SkyFrame().aim(-32.0F, 25.0F);
   private static final float[] SKY_AT = new float[]{0.0F, 8.0F, 20.0F, 40.0F, 65.0F, 90.0F};
   private static final int[] SKY_RGB = new int[]{2835560, 1913171, 1319745, 923953, 660006, 461853};
   static final float HORIZON_FADE = 3.0F;
   private static final float[] DOME_ROWS = new float[]{-3.0F, 0.0F, 4.0F, 8.0F, 14.0F, 20.0F, 30.0F, 40.0F, 52.0F, 65.0F, 78.0F, 90.0F};
   private static final int DOME_COLUMNS = 36;
   private static final int MOON_RGB = 15987174;
   private static final int SEA_RGB = 11120570;
   private static final float SEA_DEPTH = 0.55F;
   private static final float LIMB = 0.18F;
   private static final int DISC_RINGS = 14;
   private static final int DISC_SEGMENTS = 56;
   private static final int GLOW_RGB = 11518950;
   private static final float GLOW_NEAR = 0.55F;
   private static final float GLOW_NEAR_REACH = 0.35F;
   private static final float GLOW_FAR = 0.3F;
   private static final float GLOW_FAR_REACH = 1.4F;
   static final float GLOW_END = 4.0F;
   private static final int GLOW_RINGS = 28;
   private static final int GLOW_SEGMENTS = 64;
   static final float CLOUD_LOW = 0.5F;
   static final float CLOUD_HIGH = 9.0F;
   static final float CLOUD_TOP = 15.0F;
   private static final int CLOUD_FAR_RGB = 1778489;
   private static final int CLOUD_LIT_RGB = 10332874;
   static final float CLOUD_DRIFT = 0.4F;
   private static final float CLOUD_LIT_REACH = 30.0F;
   static final float[] CLOUD_ROWS = new float[]{-3.0F, 0.0F, 1.5F, 3.0F, 4.5F, 6.0F, 7.5F, 9.0F, 10.5F, 12.0F, 13.5F, 15.0F};
   static final int CLOUD_COLUMNS = 120;
   static final int STAR_COUNT = 240;
   static final int STAR_RGB = 15134207;
   private static final float STAR_CLEAR = 1.6F;
   static final SkyMesh DOME_MESH;
   static final SkyMesh GLOW_MESH;
   static final SkyMesh DISC_MESH;
   static final SkyMesh DOME_WHOLE = SkyMesh.dome(DOME_ROWS, 36, (x, y, z) -> skyColor((float)Math.toDegrees(Math.asin((double)y))));
   static final SkyMesh GLOW_WHOLE;
   static final float[] STAR_YAW = new float[240];
   static final float[] STAR_ELEV = new float[240];
   static final float[] STAR_SIZE = new float[240];
   static final float[] STAR_ALPHA = new float[240];
   static final int[] STAR_SKY = new int[240];
   static final float[] STAR_X = new float[240];
   static final float[] STAR_Y = new float[240];
   static final float[] STAR_Z = new float[240];
   static final float STAR_REACH = 0.02F;
   static final int[][] CONSTELLATIONS_BEHIND;
   private final SkyCanvas.SkyFrame frame = new SkyCanvas.SkyFrame();
   private final KeptQuads starQuads = new KeptQuads(240);
   private float starsYaw = Float.NaN;
   private float starsPixel = Float.NaN;
   private float starsRadius = Float.NaN;
   private final int[] starArgb = new int[240];
   final SkyMesh clouds = SkyMesh.dome(CLOUD_ROWS, 120, MoonlitSky::background);
   private final int[] cloudClear = new int[this.clouds.rgb.length];
   private final float[] cloudYaw = new float[this.cloudClear.length];
   private final float[] cloudElev = new float[this.cloudClear.length];
   private final float[] cloudLit = new float[this.cloudClear.length];
   private float drift;
   static final int REPAINT_PARTS = 4;
   static final float REPAINT_STEP = 0.05F;
   private final DriftRepaint repaint = new DriftRepaint(0.05F, 4);
   static int wholeColours;

   MoonlitSky() {
      for (int k = 0; k < this.cloudClear.length; k++) {
         float x = this.clouds.x[k];
         float y = this.clouds.y[k];
         float z = this.clouds.z[k];
         this.cloudElev[k] = elevation(y);
         this.cloudYaw[k] = yawOf(x, z);
         this.cloudClear[k] = clear(x, y, z, this.cloudElev[k]);
         this.cloudLit[k] = moonlight(x, y, z);
      }
   }

   private void repaintClouds(int from, int to) {
      int[] rgb = this.clouds.rgb;

      for (int k = from * this.clouds.cols; k < to * this.clouds.cols; k++) {
         rgb[k] = clouded(this.cloudClear[k], this.cloudYaw[k], this.cloudElev[k], this.cloudLit[k], this.drift);
      }
   }

   static int background(float x, float y, float z) {
      return background(x, y, z, 0.0F);
   }

   static int background(float x, float y, float z, float drift) {
      wholeColours++;
      float elev = elevation(y);
      return clouded(clear(x, y, z, elev), yawOf(x, z), elev, moonlight(x, y, z), drift);
   }

   private static float elevation(float y) {
      return (float)Math.toDegrees(Math.asin((double)Math.max(-1.0F, Math.min(1.0F, y))));
   }

   private static float yawOf(float x, float z) {
      return (float)Math.toDegrees(Math.atan2((double)(-x), (double)z));
   }

   private static int clear(float x, float y, float z, float elev) {
      return SkyColors.mix(skyColor(elev), 11518950, glow(moonDistance(x, y, z)));
   }

   private static float moonlight(float x, float y, float z) {
      float toMoon = x * MOON_FRAME.dx + y * MOON_FRAME.dy + z * MOON_FRAME.dz;
      return (float)Math.exp(-Math.toDegrees(Math.acos((double)Math.max(-1.0F, Math.min(1.0F, toMoon)))) / 30.0);
   }

   private static int clouded(int clear, float yawDeg, float elevDeg, float lit, float drift) {
      float d = cloud(yawDeg, elevDeg, drift);
      if (d <= 0.0F) {
         return clear;
      } else {
         float edge = 4.0F * d * (1.0F - d);
         int cloud = SkyColors.mix(1778489, 10332874, lit * (0.7F + 0.6F * edge));
         return SkyColors.mix(clear, cloud, 0.92F * d);
      }
   }

   private static int face(float x, float y, float z) {
      float cos = x * MOON_FRAME.dx + y * MOON_FRAME.dy + z * MOON_FRAME.dz;
      float a = (x * MOON_FRAME.ux + y * MOON_FRAME.uy + z * MOON_FRAME.uz) / cos / TAN_MOON;
      float b = (x * MOON_FRAME.vx + y * MOON_FRAME.vy + z * MOON_FRAME.vz) / cos / TAN_MOON;
      return moonColor(a, b);
   }

   static int moonColor(float a, float b) {
      float r2 = Math.min(1.0F, a * a + b * b);
      float n = 0.6F * SkyColors.noise(a * 1.8F + 4.3F, b * 1.8F + 2.1F, 31) + 0.4F * SkyColors.noise(a * 4.2F + 1.7F, b * 4.2F + 7.9F, 37);
      int rgb = SkyColors.mix(15987174, 11120570, 0.55F * SkyColors.smooth((n - 0.48F) / 0.2F));
      return SkyColors.scale(rgb, 0.82F + 0.18F * (float)Math.sqrt((double)(1.0F - r2)));
   }

   static float moonDistance(float x, float y, float z) {
      float cos = x * MOON_FRAME.dx + y * MOON_FRAME.dy + z * MOON_FRAME.dz;
      return cos <= 0.0F ? Float.MAX_VALUE : (float)Math.sqrt((double)Math.max(0.0F, 1.0F - cos * cos)) / cos / TAN_MOON;
   }

   static float glow(float r) {
      if (r <= 1.0F) {
         return 1.0F;
      } else if (r >= 4.0F) {
         return 0.0F;
      } else {
         float k = r - 1.0F;
         float g = 0.55F * (float)Math.exp((double)(-k / 0.35F)) + 0.3F * (float)Math.exp((double)(-k / 1.4F));
         return Math.min(1.0F, g) * (1.0F - SkyColors.smooth(k / 3.0F));
      }
   }

   static float cloud(float yawDeg, float elevDeg, float drift) {
      float band = SkyColors.smooth((elevDeg - 0.5F) / 2.5F) * (1.0F - SkyColors.smooth((elevDeg - 9.0F) / 5.0F));
      if (band <= 0.0F) {
         return 0.0F;
      } else {
         float u = yawDeg + drift;
         float n = 0.62F * SkyColors.noise(u / 15.0F, elevDeg / 2.8F, 51, 24) + 0.38F * SkyColors.noise(u / 9.0F, elevDeg / 1.8F, 57, 40);
         return SkyColors.smooth((n - 0.5F) / 0.22F) * band;
      }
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
      int part = this.repaint.advance((float)(time * 0.4F % 360.0), this.clouds.anyVisible(cos, sin, view));
      if (part != -1) {
         this.drift = this.repaint.target();
         if (part == -2) {
            this.repaintClouds(0, CLOUD_ROWS.length);
         } else {
            this.repaintClouds(part * CLOUD_ROWS.length / 4, (part + 1) * CLOUD_ROWS.length / 4);
         }
      }

      c.fadeBelowHorizon(3.0F);
      DOME_MESH.draw(c, cos, sin, radius * 1.0F, level, view);
      GLOW_MESH.draw(c, cos, sin, radius * 0.975F, level, view);
      this.clouds.draw(c, cos, sin, radius * 0.95F, level, view);
      this.stars(c, radius * 0.935F, baseYaw, level, time, pixel, view);
      DISC_MESH.draw(c, cos, sin, radius * 0.92F, level, view);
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

      for (int i = 0; i < 240; i++) {
         if (STAR_ALPHA[i] != 0.0F && view.capVisibleTurned(STAR_X[i], STAR_Y[i], STAR_Z[i], cos, sin, 0.02F)) {
            float twinkle = 0.7F + 0.3F * (float)Math.sin((double)SkyClock.phase(time, 0.6 + 0.11 * (double)(i % 9), (double)((float)i * 1.7F)));
            this.starArgb[i] = SkyColors.argb(SkyColors.mix(STAR_SKY[i], 15134207, STAR_ALPHA[i] * twinkle), level);
            this.starQuads.draw(c, i, this.starArgb);
         }
      }
   }

   private void placeStars(SkyCanvas c, float r, float baseYaw, float pixel) {
      this.starQuads.begin(c.horizonFade());

      for (int i = 0; i < 240; i++) {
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

   static {
      float[] glow = new float[30];
      glow[0] = 0.96F * TAN_MOON;

      for (int k = 0; k <= 28; k++) {
         float t = (float)k / 28.0F;
         glow[k + 1] = (1.0F + 3.0F * t * t) * TAN_MOON;
      }

      GLOW_WHOLE = SkyMesh.polar(MOON_FRAME, glow, 64, MoonlitSky::background);
      float[] disc = new float[15];

      for (int k = 0; k <= 14; k++) {
         disc[k] = (float)Math.sin((Math.PI / 2) * (double)k / 14.0) * TAN_MOON;
      }

      DISC_MESH = SkyMesh.polar(MOON_FRAME, disc, 56, MoonlitSky::face);
      SkyCut.Cover band = SkyMesh.dome(CLOUD_ROWS, 120, (x, y, z) -> 0).belowTop();
      GLOW_MESH = GLOW_WHOLE.cut(band, DISC_MESH.outline());
      DOME_MESH = DOME_WHOLE.cut(GLOW_WHOLE.outline(), band);
      SkyCanvas.SkyFrame f = new SkyCanvas.SkyFrame();
      float lo = (float)Math.sin((float) (Math.PI / 12));
      float hi = (float)Math.sin(1.43117F);

      for (int i = 0; i < 240; i++) {
         STAR_YAW[i] = SkyColors.hash(i * 3 + 401) * 360.0F;
         STAR_ELEV[i] = (float)Math.toDegrees(Math.asin((double)(lo + (hi - lo) * SkyColors.hash(i * 3 + 402))));
         float k = SkyColors.hash(i * 3 + 403);
         STAR_SIZE[i] = 0.8F + 0.7F * k;
         f.aim(STAR_YAW[i], STAR_ELEV[i]);
         STAR_X[i] = f.dx;
         STAR_Y[i] = f.dy;
         STAR_Z[i] = f.dz;
         float r = moonDistance(f.dx, f.dy, f.dz);
         STAR_ALPHA[i] = r < 1.6F ? 0.0F : (0.15F + 0.4F * k * k) * (1.0F - glow(r));
         STAR_SKY[i] = background(f.dx, f.dy, f.dz);
      }

      CONSTELLATIONS_BEHIND = Constellations.behind(MoonlitSky::background);
   }
}
