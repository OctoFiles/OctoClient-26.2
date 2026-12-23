package dev.octoclient.module.render;

import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.visuals.VisualsModule;

public final class ItemPhysics extends VisualsModule {
   private final NumberSetting scale = new NumberSetting("Scale", "Size of dropped items.", 1.0, 0.1, 2.0, 0.05);
   private final NumberSetting spinSpeed = new NumberSetting("Spin Speed", "How fast items tumble in the air.", 1.0, 0.1, 3.0, 0.1);

   public ItemPhysics() {
      super("ItemPhysics", "Dropped items tumble, spin and lie flat like physical objects.", 'P');
      this.addSetting(this.scale);
      this.addSetting(this.spinSpeed);
   }

   public float scale() {
      return this.scale.getFloat();
   }

   public float spinSpeed() {
      return this.spinSpeed.getFloat();
   }
}
