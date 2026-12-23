package dev.octoclient.module.cosmetics;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.NumberSetting;

public class Bandana extends Module implements CosmeticPart {
   public final NumberSetting heightOffset = CosmeticHeight.create();

   public Bandana(String name) {
      super(name, "Wear this bandana", 'B');
      this.addSetting(this.heightOffset);
   }

   @Override
   public CosmeticKind kind() {
      return CosmeticKind.BANDANA;
   }

   @Override
   protected void onEnable() {
      CatalogCosmetic.disableCatalogType("BANDANA", this);

      for (Module module : ModuleManager.get().getModules()) {
         if (module instanceof Bandana) {
            Bandana other = (Bandana)module;
            if (other != this && other.isEnabled()) {
               other.setEnabled(false);
            }
         }
      }
   }
}
