package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.natural.motionblur.config.ConfigEntries;
import net.natural.motionblur.config.ConfigManager;

public class MotionBlur extends Module {
   private final NumberSetting strength = new NumberSetting("Strength", "Motion blur intensity", 1.0, 0.0, 2.0, 0.01);
   private final ModeSetting algorithm = new ModeSetting(
      "Algorithm",
      "Frame blending method",
      "Velocity Based",
      List.of("Velocity Based", "Frame Blending", "Hybrid Blending", "Accumulation Max", "Accumulation Mix")
   );
   private final ModeSetting profile = new ModeSetting("Profile", "How previous frames are blended", "Uniform", List.of("Uniform", "Weighted"));
   private final BooleanSetting refreshRateScaling = new BooleanSetting("Refresh Rate Scaling", "Adjust blur strength to the monitor refresh rate", true);
   private String lastConfigState;
   private boolean missingDependencyLogged;

   public MotionBlur() {
      super("Motion Blur", "Natural Motion Blur by ItsPasi", 'M');
      this.addSetting(this.strength);
      this.addSetting(this.algorithm);
      this.addSetting(this.profile);
      this.addSetting(this.refreshRateScaling);
   }

   public void syncExternalConfig() {
      if (!FabricLoader.getInstance().isModLoaded("naturalmotionblur")) {
         if (!this.missingDependencyLogged) {
            System.err.println("[OctoClient] Natural Motion Blur is not loaded; its controls are inactive.");
            this.missingDependencyLogged = true;
         }
      } else {
         ConfigEntries config = ConfigManager.getConfig();
         Minecraft client = Minecraft.getInstance();
         boolean pauseMenuOpen = client != null && client.level != null && client.gui.screen() != null && client.gui.screen().isPauseScreen();
         config.enabled = this.isEnabled() && !pauseMenuOpen;
         config.motionBlurStrength = this.strength.getFloat();
         String state = this.algorithm.getValue();

         config.blurAlgorithm = switch (state) {
            case "Frame Blending" -> ConfigEntries.BlurAlgorithm.FRAME_BLENDING;
            case "Hybrid Blending" -> ConfigEntries.BlurAlgorithm.HYBRID_BLENDING;
            case "Accumulation Max" -> ConfigEntries.BlurAlgorithm.ACCUMULATION_MAX;
            case "Accumulation Mix" -> ConfigEntries.BlurAlgorithm.ACCUMULATION_MIX;
            default -> ConfigEntries.BlurAlgorithm.VELOCITY_BASED;
         };
         config.blurProfile = this.profile.getValue().equals("Weighted") ? ConfigEntries.BlurProfile.WEIGHTED : ConfigEntries.BlurProfile.UNIFORM;
         config.refreshRateScaling = this.refreshRateScaling.isEnabled();
         state = config.enabled + "|" + config.motionBlurStrength + "|" + config.blurAlgorithm + "|" + config.blurProfile + "|" + config.refreshRateScaling;
         if (!state.equals(this.lastConfigState)) {
            ConfigManager.saveConfig();
            this.lastConfigState = state;
         }
      }
   }
}
