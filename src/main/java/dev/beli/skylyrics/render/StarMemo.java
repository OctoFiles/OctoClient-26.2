package dev.beli.skylyrics.render;

import java.util.function.DoubleSupplier;

final class StarMemo {
   private Object level;
   private Object camera;
   static final long SETTLE_MS = 120L;
   private long tick;
   private long dayTime;
   private long storedAt;
   private long settledAt;
   private float partial;
   private float value;
   private double x;
   private double y;
   private double z;

   boolean hit(Object level, Object camera, long tick, long dayTime, float partial, double x, double y, double z) {
      return this.level == level
         && this.camera == camera
         && this.tick == tick
         && this.dayTime == dayTime
         && this.partial == partial
         && this.x == x
         && this.y == y
         && this.z == z;
   }

   float get(Object level, Object camera, long tick, long dayTime, float partial, double x, double y, double z, long nowMs, DoubleSupplier read) {
      if (this.hit(level, camera, tick, dayTime, partial, x, y, z) && this.storedAt >= this.settledAt) {
         return this.value;
      } else {
         if (this.level == level && Math.abs(this.dayTime - dayTime) > 1L) {
            this.settledAt = nowMs + 120L;
         }

         float fresh = (float)read.getAsDouble();
         this.store(level, camera, tick, dayTime, partial, x, y, z, fresh);
         this.storedAt = nowMs;
         return fresh;
      }
   }

   float value() {
      return this.value;
   }

   void store(Object level, Object camera, long tick, long dayTime, float partial, double x, double y, double z, float value) {
      this.level = level;
      this.camera = camera;
      this.tick = tick;
      this.dayTime = dayTime;
      this.partial = partial;
      this.x = x;
      this.y = y;
      this.z = z;
      this.value = value;
   }

   void forget() {
      this.settledAt = 0L;
      this.level = null;
      this.camera = null;
   }
}
