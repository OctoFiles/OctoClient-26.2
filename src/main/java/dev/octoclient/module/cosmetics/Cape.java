package dev.octoclient.module.cosmetics;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.render.AnimatedCapeTextures;
import java.util.List;
import java.util.Locale;
import net.minecraft.resources.Identifier;

public class Cape extends Module implements CosmeticPart {
   public static final float STANDARD_TEXTURE_U0 = 0.06F;
   public static final float STANDARD_TEXTURE_U1 = 0.49F;
   public static final float STANDARD_TEXTURE_V0 = 0.08F;
   public static final float STANDARD_TEXTURE_V1 = 0.96F;
   public final ModeSetting style = new ModeSetting("Cape Style", "Switch between a smoothly bending and blocky cape", "Smooth", List.of("Blocky", "Smooth"));
   public final ModeSetting windMode = new ModeSetting("Wind Mode", "Add extra movement to the cape", "No Wind", List.of("No Wind", "Waves"));
   public final ModeSetting movement = new ModeSetting(
      "Cape Movement", "Change the way the cape behaves", "Simulation V2", List.of("Classic", "Simulation", "Simulation V2", "Dungeons")
   );
   public final NumberSetting gravity = new NumberSetting("Gravity", "Change the amount of gravity applied to the cape", 25.0, 5.0, 32.0, 1.0);
   public final NumberSetting heightOffset = CosmeticHeight.create();
   public final NumberSetting heightMultiplier = new NumberSetting("Height Multiplier", "Change how extreme the cape reacts to Y movement", 6.0, 4.0, 16.0, 1.0);
   public final BooleanSetting computeGravityVector = new BooleanSetting(
      "Compute Gravity Vector", "Use the player's gravity vector instead of a world-down one", false
   );
   private final String fileName;
   private final boolean vanillaTexture;

   public Cape(String name, String fileName) {
      super(name, "Wear this cape; share it on supported servers", 'C');
      this.fileName = fileName;
      this.vanillaTexture = fileName.equals("skinmc-cape.png");
      this.addSetting(this.style);
      this.addSetting(this.windMode);
      this.addSetting(this.movement);
      this.addSetting(this.gravity);
      this.addSetting(this.heightMultiplier);
      this.addSetting(this.heightOffset);
      this.addSetting(this.computeGravityVector);
   }

   public Identifier texture() {
      return AnimatedCapeTextures.textureId(this.fileName);
   }

   public boolean isAnimated() {
      return this.fileName.toLowerCase(Locale.ROOT).endsWith(".gif");
   }

   public String fileName() {
      return this.fileName;
   }

   public float textureU0() {
      return this.vanillaTexture ? 0.015625F : 0.06F;
   }

   public float textureU1() {
      return this.vanillaTexture ? 0.171875F : 0.49F;
   }

   public float textureV0() {
      return this.vanillaTexture ? 0.03125F : 0.08F;
   }

   public float textureV1() {
      return this.vanillaTexture ? 0.53125F : 0.96F;
   }

   @Override
   protected void onEnable() {
      CatalogCosmetic.disableCatalogType("CAPE", this);

      for (Module module : ModuleManager.get().getModules()) {
         if (module instanceof Cape) {
            Cape other = (Cape)module;
            if (other != this && other.isEnabled()) {
               other.setEnabled(false);
            }
         }
      }
   }

   @Override
   public CosmeticKind kind() {
      return CosmeticKind.CAPE;
   }
}
