package dev.beli.skylyrics.render;

final class SkyView {
   static final float MARGIN = 12.0F;
   static final SkyView ALL = new SkyView();
   private static final float DEG = (float) (Math.PI / 180.0);
   private boolean known;
   private float fx;
   private float fy;
   private float fz;
   private float yaw;
   private float pitch;
   private float cone;
   private float heightReach;
   private float yawReach;

   SkyView set(float lookX, float lookY, float lookZ, float tanHalfH, float tanHalfV) {
      float l = (float)Math.sqrt((double)(lookX * lookX + lookY * lookY + lookZ * lookZ));
      if (l > 1.0E-6F && tanHalfH > 0.0F && tanHalfV > 0.0F && !Float.isInfinite(tanHalfH + tanHalfV)) {
         this.fx = lookX / l;
         this.fy = lookY / l;
         this.fz = lookZ / l;
         this.yaw = (float)Math.toDegrees(Math.atan2((double)(-this.fx), (double)this.fz));
         this.pitch = (float)Math.toDegrees(Math.asin((double)Math.max(-1.0F, Math.min(1.0F, this.fy))));
         float halfH = (float)Math.toDegrees(Math.atan((double)tanHalfH)) + 12.0F;
         float halfV = (float)Math.toDegrees(Math.atan((double)tanHalfV)) + 12.0F;
         this.yawReach = halfYawRange(this.pitch, halfH, halfV);
         this.cone = !(halfH >= 90.0F) && !(halfV >= 90.0F)
            ? (float)Math.toDegrees(
               Math.atan(Math.hypot(Math.tan((double)(halfH * (float) (Math.PI / 180.0))), Math.tan((double)(halfV * (float) (Math.PI / 180.0)))))
            )
            : 180.0F;
         this.heightReach = this.cone;
         this.known = true;
         return this;
      } else {
         return this.clear();
      }
   }

   SkyView clear() {
      this.known = false;
      return this;
   }

   static float halfYawRange(float pitchDeg, float halfH, float halfV) {
      if (!(halfH >= 90.0F) && !(Math.abs(pitchDeg) + halfV >= 90.0F)) {
         double ahead = Math.cos((double)(pitchDeg * (float) (Math.PI / 180.0)))
            - Math.tan((double)(halfV * (float) (Math.PI / 180.0))) * Math.abs(Math.sin((double)(pitchDeg * (float) (Math.PI / 180.0))));
         return ahead <= 0.0 ? 180.0F : (float)Math.toDegrees(Math.atan2(Math.tan((double)(halfH * (float) (Math.PI / 180.0))), ahead));
      } else {
         return 180.0F;
      }
   }

   boolean yawVisible(float loDeg, float hiDeg) {
      return !this.known || this.yawReach >= 180.0F || yawRangeVisible(loDeg, hiDeg, this.yaw, this.yawReach);
   }

   static boolean yawRangeVisible(float loDeg, float hiDeg, float viewYaw, float reach) {
      float mid = (loDeg + hiDeg) / 2.0F;
      float half = Math.abs(hiDeg - loDeg) / 2.0F;
      float d = Math.abs(wrap(mid - viewYaw));
      return d - half <= reach;
   }

   static float wrap(float deg) {
      float d = deg % 360.0F;
      if (d > 180.0F) {
         d -= 360.0F;
      } else if (d < -180.0F) {
         d += 360.0F;
      }

      return d;
   }

   boolean heightVisible(float loDeg, float hiDeg) {
      return !this.known || hiDeg >= this.pitch - this.heightReach && loDeg <= this.pitch + this.heightReach;
   }

   boolean capVisible(float dx, float dy, float dz, float radius) {
      if (this.known && !(this.cone >= 180.0F)) {
         float reach = this.cone * (float) (Math.PI / 180.0) + radius;
         return (double)reach >= Math.PI ? true : dx * this.fx + dy * this.fy + dz * this.fz >= (float)Math.cos((double)reach);
      } else {
         return true;
      }
   }

   boolean capVisibleTurned(float x, float y, float z, float cos, float sin, float radius) {
      return this.capVisible(x * cos - z * sin, y, z * cos + x * sin, radius);
   }
}
