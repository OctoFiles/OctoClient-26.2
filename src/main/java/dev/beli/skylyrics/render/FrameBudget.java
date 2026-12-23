package dev.beli.skylyrics.render;

final class FrameBudget {
   static final float SLOW_FPS = 45.0F;
   static final float SMOOTH_FPS = 58.0F;
   static final float SLOW_FOR = 1.5F;
   static final float FIRST_WAIT = 5.0F;
   static final float MOST_WAIT = 120.0F;
   static final float RELAPSE = 30.0F;
   static final float STALL_FACTOR = 4.0F;
   static final float STALL_MIN = 0.05F;
   static final float STALL_APART = 0.5F;
   static final float DIP = 0.5F;
   private float frame;
   private float timer;
   private float wait = 5.0F;
   private float sinceFull = Float.MAX_VALUE;
   private boolean light;
   private float sinceStall = Float.MAX_VALUE;
   private float dip;

   static int target(int limit, boolean vsync, float screenHz) {
      return vsync && screenHz > 0.0F ? Math.min(limit, Math.max(1, Math.round(screenHz))) : limit;
   }

   void update(float dt, int limit) {
      if (!(dt <= 0.0F)) {
         if (this.frame != 0.0F && dt > 4.0F * this.frame && dt > 0.05F && this.sinceStall >= 0.5F) {
            this.sinceStall = 0.0F;
         } else {
            this.sinceStall = Math.min(Float.MAX_VALUE, this.sinceStall + dt);
            this.frame = this.frame == 0.0F ? dt : this.frame + (dt - this.frame) * Math.min(1.0F, dt * 4.0F);
            float fps = 1.0F / this.frame;
            if (!this.light) {
               this.sinceFull = Math.min(Float.MAX_VALUE, this.sinceFull + dt);
               this.timer = fps < Math.min(45.0F, (float)limit * 0.75F) ? this.timer + dt : 0.0F;
               if (this.timer >= 1.5F) {
                  this.light = true;
                  this.timer = 0.0F;
                  this.dip = 0.0F;
                  this.wait = this.sinceFull < 30.0F ? Math.min(120.0F, this.wait * 2.0F) : 5.0F;
               }
            } else {
               if (fps > Math.min(58.0F, (float)limit * 0.9F)) {
                  this.dip = 0.0F;
                  this.timer += dt;
               } else if ((this.dip += dt) >= 0.5F) {
                  this.timer = 0.0F;
               }

               if (this.timer >= this.wait) {
                  this.light = false;
                  this.timer = 0.0F;
                  this.sinceFull = 0.0F;
               }
            }
         }
      }
   }

   void forgive() {
      this.frame = 0.0F;
      this.timer = 0.0F;
      this.wait = 5.0F;
      this.sinceFull = Float.MAX_VALUE;
      this.light = false;
      this.sinceStall = Float.MAX_VALUE;
      this.dip = 0.0F;
   }

   boolean light() {
      return this.light;
   }

   float fps() {
      return this.frame == 0.0F ? 0.0F : 1.0F / this.frame;
   }
}
