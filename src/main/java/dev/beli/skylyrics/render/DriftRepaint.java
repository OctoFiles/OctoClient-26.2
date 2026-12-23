package dev.beli.skylyrics.render;

final class DriftRepaint {
   static final int NONE = -1;
   static final int ALL = -2;
   private static final float JUMP = 20.0F;
   private final float step;
   private final int parts;
   private float painted;
   private float target;
   private int next = -1;
   private boolean stale;

   DriftRepaint(float step, int parts) {
      this.step = step;
      this.parts = parts;
   }

   float target() {
      return this.target;
   }

   int advance(float drift, boolean visible) {
      if (!visible) {
         this.stale = true;
         this.next = -1;
         return -1;
      } else if (this.stale) {
         this.stale = false;
         this.painted = this.target = drift;
         return -2;
      } else if (this.next >= 0) {
         int part = this.next;
         this.next = part + 1 < this.parts ? part + 1 : -1;
         return part;
      } else {
         float apart = Math.abs(drift - this.painted);
         apart = Math.min(apart, 360.0F - apart);
         if (apart > 20.0F * this.step) {
            this.painted = this.target = drift;
            this.next = -1;
            return -2;
         } else if (apart > this.step) {
            this.painted = this.target = drift;
            this.next = this.parts > 1 ? 1 : -1;
            return 0;
         } else {
            return -1;
         }
      }
   }
}
