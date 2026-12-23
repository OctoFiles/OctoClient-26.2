package dev.octoclient.ui;

import dev.octoclient.util.Anim;

public final class ValueAnim {
   private final float speed;
   private float value;

   public ValueAnim(float initial, float speed) {
      this.value = initial;
      this.speed = speed;
   }

   public float to(float target, float tickDelta) {
      this.value = Anim.approach(this.value, target, this.speed, tickDelta);
      return this.value;
   }

   public float get() {
      return this.value;
   }

   public void snap(float v) {
      this.value = v;
   }
}
