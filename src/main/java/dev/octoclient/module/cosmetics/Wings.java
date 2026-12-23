package dev.octoclient.module.cosmetics;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;

public class Wings extends Module implements CosmeticPart {
   private final String designName;
   public final ColorSetting color = new ColorSetting("Color", "Wing colour", -1512203);
   public final NumberSetting span = new NumberSetting("Span", "How far the wings spread", 1.0, 0.5, 2.0, 0.05);
   public final NumberSetting length = new NumberSetting("Length", "Wing length", 1.0, 0.5, 1.8, 0.05);
   public final NumberSetting flap = new NumberSetting("Flap", "How much the wings beat", 1.0, 0.0, 2.0, 0.05);
   public final NumberSetting speed = new NumberSetting("Speed", "Beats per second", 1.0, 0.2, 3.0, 0.1);
   public final NumberSetting heightOffset = CosmeticHeight.create();

   public Wings() {
      this("Feather");
   }

   public Wings(String designName) {
      super(designName, "Wear these wings; select them like a cape", 'W');
      this.designName = designName;
      this.addSetting(this.color);
      this.addSetting(this.span);
      this.addSetting(this.length);
      this.addSetting(this.flap);
      this.addSetting(this.speed);
      this.addSetting(this.heightOffset);
   }

   public String designName() {
      return this.designName;
   }

   public boolean isBeeStyle() {
      return this.designName.equals("Bee");
   }

   public boolean isProcedural() {
      return this.designName.equals("Feather") || this.isBeeStyle();
   }

   @Override
   public CosmeticKind kind() {
      return CosmeticKind.WINGS;
   }

   @Override
   protected void onEnable() {
      CatalogCosmetic.disableCatalogType("WINGS", this);

      for (Module module : ModuleManager.get().getModules()) {
         if (module instanceof Wings) {
            Wings other = (Wings)module;
            if (other != this && other.isEnabled()) {
               other.setEnabled(false);
            }
         }
      }
   }
}
