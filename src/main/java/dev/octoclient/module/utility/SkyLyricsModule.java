package dev.octoclient.module.utility;

import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.setting.Setting;

public class SkyLyricsModule extends Module {
   public SkyLyricsModule() {
      super("Sky Lyrics", "Synced lyrics in the sky, the HUD and a now-playing card", ModuleCategory.UTILITY, '♪');

      for (Setting<?> setting : SkyLyricsSettings.create()) {
         this.addSetting(setting);
      }

      this.addOnToggle(module -> SkyLyricsConfig.get().enabled = module.isEnabled());
   }

   @Override
   protected void onEnable() {
      SkyLyricsConfig.get().enabled = true;
   }

   @Override
   protected void onDisable() {
      SkyLyricsConfig.get().enabled = false;
      SkyLyricsConfig.get().save();
   }
}
