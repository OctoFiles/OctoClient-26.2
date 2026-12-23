package dev.octoclient.module.cosmetics;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;

public class Hat extends Module implements CosmeticPart {
   public final ColorSetting color = new ColorSetting("Color", "Hat colour", -14006);
   public final NumberSetting size = new NumberSetting("Size", "How wide the hat sits", 1.0, 0.8, 1.4, 0.05);
   public final NumberSetting heightOffset = CosmeticHeight.create();

   public Hat() {
      super("Hat", "Wear a client-side hat", 'H');
      this.addSetting(this.color);
      this.addSetting(this.size);
      this.addSetting(this.heightOffset);
   }

   @Override
   protected void onEnable() {
      CatalogCosmetic.disableCatalogType("HAT", this);

      for (Module module : ModuleManager.get().getModules()) {
         if (module instanceof HatDesign) {
            HatDesign design = (HatDesign)module;
            if (design.isEnabled()) {
               design.setEnabled(false);
            }
         }
      }
   }

   @Override
   public CosmeticKind kind() {
      return CosmeticKind.HAT;
   }
}
