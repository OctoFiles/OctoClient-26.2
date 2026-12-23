package dev.octoclient.module.cosmetics;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;

public class Halo extends Module implements CosmeticPart {
   public final ColorSetting color = new ColorSetting("Color", "Halo colour", -10133);
   public final NumberSetting size = new NumberSetting("Size", "Halo radius", 1.0, 0.6, 1.8, 0.05);
   public final NumberSetting orbs = new NumberSetting("Orbs", "How many orbs circle the ring", 4.0, 0.0, 8.0, 1.0);
   public final NumberSetting speed = new NumberSetting("Speed", "How fast it spins", 1.0, 0.2, 3.0, 0.1);
   public final BooleanSetting bob = new BooleanSetting("Bob", "Let the orbs bob up and down", true);
   public final NumberSetting heightOffset = CosmeticHeight.create();

   public Halo() {
      super("Halo", "Glowing ring above your head", 'O');
      this.addSetting(this.color);
      this.addSetting(this.size);
      this.addSetting(this.orbs);
      this.addSetting(this.speed);
      this.addSetting(this.bob);
      this.addSetting(this.heightOffset);
   }

   @Override
   public CosmeticKind kind() {
      return CosmeticKind.AURA;
   }
}
