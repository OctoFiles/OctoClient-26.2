package dev.octoclient.module.cosmetics;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;

public class Aura extends Module implements CosmeticPart {
   private final String designName;
   public final ColorSetting color = new ColorSetting("Color", "Aura colour", -7432252);
   public final NumberSetting width = new NumberSetting("Width", "How wide the aura is", 1.0, 0.5, 2.0, 0.05);
   public final NumberSetting height = new NumberSetting("Height", "How tall the aura is", 1.0, 0.3, 2.0, 0.05);
   public final NumberSetting speed = new NumberSetting("Speed", "How fast it swirls", 1.0, 0.0, 3.0, 0.1);
   public final NumberSetting heightOffset = CosmeticHeight.create();

   public Aura(String designName) {
      super(designName, "Wear this aura", 'A');
      this.designName = designName;
      this.addSetting(this.color);
      this.addSetting(this.width);
      this.addSetting(this.height);
      this.addSetting(this.speed);
      this.addSetting(this.heightOffset);
   }

   public String designName() {
      return this.designName;
   }

   @Override
   public CosmeticKind kind() {
      return CosmeticKind.AURA;
   }

   @Override
   protected void onEnable() {
      CatalogCosmetic.disableCatalogType("AURA", this);

      for (Module module : ModuleManager.get().getModules()) {
         if (module instanceof Aura) {
            Aura other = (Aura)module;
            if (other != this && other.isEnabled()) {
               other.setEnabled(false);
            }
         }
      }
   }
}
