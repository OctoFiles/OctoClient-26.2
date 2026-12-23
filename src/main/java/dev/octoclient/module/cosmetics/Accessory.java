package dev.octoclient.module.cosmetics;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;

public class Accessory extends Module implements CosmeticPart {
   private final String designName;
   private final TextSetting minecraftUser;
   public final NumberSetting heightOffset = CosmeticHeight.create();

   public Accessory(String designName) {
      super(designName, "Wear this accessory", 'X');
      this.designName = designName;
      this.addSetting(this.heightOffset);
      if (AccessoryDesigns.usesMinecraftSkin(designName)) {
         this.minecraftUser = new TextSetting("Minecraft User", "Minecraft username whose skin the MiniMe wears", "", 16);
         this.addSetting(this.minecraftUser);
      } else {
         this.minecraftUser = null;
      }
   }

   public String designName() {
      return this.designName;
   }

   public String minecraftUser() {
      return this.minecraftUser == null ? "" : this.minecraftUser.getValue().trim();
   }

   @Override
   public CosmeticKind kind() {
      return CosmeticKind.ACCESSORY;
   }

   @Override
   protected void onEnable() {
      for (Module module : ModuleManager.get().getModules()) {
         if (module instanceof Accessory) {
            Accessory other = (Accessory)module;
            if (other != this && other.isEnabled()) {
               other.setEnabled(false);
            }
         }
      }
   }
}
