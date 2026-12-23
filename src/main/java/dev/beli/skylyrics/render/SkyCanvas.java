package dev.beli.skylyrics.render;

abstract class SkyCanvas {
   private final float[] qx = new float[4];
   private final float[] qy = new float[4];
   private final float[] qz = new float[4];
   private final int[] qc = new int[4];
   private int corner;
   private float horizonFade;
   private boolean fadeEvenly;
   private int freshQuads;

   final void reset() {
      this.corner = 0;
   }

   protected abstract void put(float var1, float var2, float var3, int var4);

   final float horizonFade() {
      return this.horizonFade;
   }

   final boolean fadesEvenly() {
      return this.fadeEvenly;
   }

   final int freshQuads() {
      return this.freshQuads;
   }

   final void passOn(float x, float y, float z, int argb) {
      this.put(x, y, z, argb);
   }

   final void fadeBelowHorizon(float degrees) {
      this.horizonFade = (float)Math.sin(Math.toRadians((double)degrees));
      this.fadeEvenly = false;
   }

   final void fadeBelowHorizonEvenly(float degrees) {
      this.fadeBelowHorizon(degrees);
      this.fadeEvenly = true;
   }

   static float keep(float below, float fade, boolean evenly) {
      return 1.0F - (evenly ? SkyColors.clamp01(below / fade) : SkyColors.smooth(below / fade));
   }

   final void vertex(float x, float y, float z, int argb) {
      if (this.horizonFade > 0.0F && y < 0.0F) {
         float below = -y / (float)Math.sqrt((double)(x * x + y * y + z * z));
         float keep = keep(below, this.horizonFade, this.fadeEvenly);
         argb = Math.round((float)(argb >>> 24) * keep) << 24 | argb & 16777215;
      }

      this.qx[this.corner] = x;
      this.qy[this.corner] = y;
      this.qz[this.corner] = z;
      this.qc[this.corner] = argb;
      if (++this.corner >= 4) {
         this.corner = 0;
         this.freshQuads++;
         if (facesOrigin(this.qx, this.qy, this.qz)) {
            for (int i = 0; i < 4; i++) {
               this.put(this.qx[i], this.qy[i], this.qz[i], this.qc[i]);
            }
         } else {
            for (int i = 3; i >= 0; i--) {
               this.put(this.qx[i], this.qy[i], this.qz[i], this.qc[i]);
            }
         }
      }
   }

   static boolean facesOrigin(float[] x, float[] y, float[] z) {
      float ax = x[2] - x[0];
      float ay = y[2] - y[0];
      float az = z[2] - z[0];
      float bx = x[3] - x[1];
      float by = y[3] - y[1];
      float bz = z[3] - z[1];
      float nx = ay * bz - az * by;
      float ny = az * bx - ax * bz;
      float nz = ax * by - ay * bx;
      float cx = x[0] + x[1] + x[2] + x[3];
      float cy = y[0] + y[1] + y[2] + y[3];
      float cz = z[0] + z[1] + z[2] + z[3];
      return nx * cx + ny * cy + nz * cz < 0.0F;
   }

   final void sky(float yawDeg, float elevDeg, float radius, int argb) {
      float yaw = (float)Math.toRadians((double)yawDeg);
      float elev = (float)Math.toRadians((double)elevDeg);
      float h = radius * (float)Math.cos((double)elev);
      this.vertex(-h * (float)Math.sin((double)yaw), radius * (float)Math.sin((double)elev), h * (float)Math.cos((double)yaw), argb);
   }

   final void at(SkyCanvas.SkyFrame frame, float a, float b, float radius, int argb) {
      float x = frame.dx + a * frame.ux + b * frame.vx;
      float y = frame.dy + a * frame.uy + b * frame.vy;
      float z = frame.dz + a * frame.uz + b * frame.vz;
      float k = radius / (float)Math.sqrt((double)(x * x + y * y + z * z));
      this.vertex(x * k, y * k, z * k, argb);
   }

   static final class SkyFrame {
      float dx;
      float dy;
      float dz;
      float ux;
      float uy;
      float uz;
      float vx;
      float vy;
      float vz;

      SkyCanvas.SkyFrame aim(float yawDeg, float elevDeg) {
         float yaw = (float)Math.toRadians((double)yawDeg);
         float elev = (float)Math.toRadians((double)elevDeg);
         float c = (float)Math.cos((double)elev);
         return this.aim(-c * (float)Math.sin((double)yaw), (float)Math.sin((double)elev), c * (float)Math.cos((double)yaw));
      }

      SkyCanvas.SkyFrame aim(float x, float y, float z) {
         float l = (float)Math.sqrt((double)(x * x + y * y + z * z));
         this.dx = x / l;
         this.dy = y / l;
         this.dz = z / l;
         float h = (float)Math.sqrt((double)(this.dx * this.dx + this.dz * this.dz));
         this.ux = -this.dz / h;
         this.uy = 0.0F;
         this.uz = this.dx / h;
         this.vx = -this.dx * this.dy / h;
         this.vy = h;
         this.vz = -this.dz * this.dy / h;
         return this;
      }
   }
}
