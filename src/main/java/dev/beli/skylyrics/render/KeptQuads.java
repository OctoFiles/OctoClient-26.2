package dev.beli.skylyrics.render;

final class KeptQuads {
   private final int quads;
   private float[] x;
   private float[] y;
   private float[] z;
   private float[] keep;
   private int[] colour;
   private boolean[] faded;
   private final float[] cx = new float[4];
   private final float[] cy = new float[4];
   private final float[] cz = new float[4];
   private final int[] cc = new int[4];
   private int placed;
   private float fade = Float.NaN;
   private float placing;
   private boolean placingEvenly;
   private boolean evenly;
   int layouts;

   KeptQuads(int quads) {
      this.quads = quads;
   }

   static boolean same(float a, float b) {
      return Float.floatToIntBits(a) == Float.floatToIntBits(b);
   }

   float fade() {
      return this.fade;
   }

   boolean fadesEvenly() {
      return this.evenly;
   }

   void begin(float horizonFade) {
      this.begin(horizonFade, false);
   }

   void begin(float horizonFade, boolean fadeEvenly) {
      if (this.x == null) {
         this.x = new float[this.quads * 4];
         this.y = new float[this.quads * 4];
         this.z = new float[this.quads * 4];
         this.keep = new float[this.quads * 4];
         this.colour = new int[this.quads * 4];
         this.faded = new boolean[this.quads * 4];
      }

      this.fade = Float.NaN;
      this.placing = horizonFade;
      this.placingEvenly = fadeEvenly;
      this.placed = 0;
      this.layouts++;
   }

   void corner(float px, float py, float pz, int colourIndex) {
      int m = this.placed & 3;
      this.cx[m] = px;
      this.cy[m] = py;
      this.cz[m] = pz;
      this.cc[m] = colourIndex;
      if (++this.placed % 4 == 0) {
         int base = this.placed - 4;
         boolean front = SkyCanvas.facesOrigin(this.cx, this.cy, this.cz);

         for (int i = 0; i < 4; i++) {
            int from = front ? i : 3 - i;
            int k = base + i;
            this.x[k] = this.cx[from];
            this.y[k] = this.cy[from];
            this.z[k] = this.cz[from];
            this.colour[k] = this.cc[from];
            this.faded[k] = this.placing > 0.0F && this.cy[from] < 0.0F;
            if (this.faded[k]) {
               float below = -this.cy[from]
                  / (float)Math.sqrt((double)(this.cx[from] * this.cx[from] + this.cy[from] * this.cy[from] + this.cz[from] * this.cz[from]));
               this.keep[k] = SkyCanvas.keep(below, this.placing, this.placingEvenly);
            }
         }

         if (this.placed == this.quads * 4) {
            this.fade = this.placing;
            this.evenly = this.placingEvenly;
         }
      }
   }

   void at(SkyCanvas.SkyFrame frame, float a, float b, float radius, int colourIndex) {
      float px = frame.dx + a * frame.ux + b * frame.vx;
      float py = frame.dy + a * frame.uy + b * frame.vy;
      float pz = frame.dz + a * frame.uz + b * frame.vz;
      float k = radius / (float)Math.sqrt((double)(px * px + py * py + pz * pz));
      this.corner(px * k, py * k, pz * k, colourIndex);
   }

   void draw(SkyCanvas c, int q, int alpha, int[] rgb) {
      int k = q * 4;

      for (int end = k + 4; k < end; k++) {
         this.pass(c, k, alpha | rgb[this.colour[k]] & 16777215);
      }
   }

   void draw(SkyCanvas c, int q, int[] argb) {
      int k = q * 4;

      for (int end = k + 4; k < end; k++) {
         this.pass(c, k, argb[this.colour[k]]);
      }
   }

   private void pass(SkyCanvas c, int k, int argb) {
      if (this.faded[k]) {
         argb = Math.round((float)(argb >>> 24) * this.keep[k]) << 24 | argb & 16777215;
      }

      c.passOn(this.x[k], this.y[k], this.z[k], argb);
   }
}
