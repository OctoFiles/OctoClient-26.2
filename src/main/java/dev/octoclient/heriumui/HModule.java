package dev.octoclient.heriumui;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.Module;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.Setting;

/** One OctoClient or Purxiy module as shown in the Herium panel. */
public final class HModule {
   public final String name;
   public final String description;
   public final HCategory category;
   public final Module backing;
   public final boolean purxiy;
   public final boolean secret;

   public HModule(String name, String description, HCategory category, Module backing, boolean purxiy, boolean secret) {
      this.name = name;
      this.description = description == null ? "" : description;
      this.category = category;
      this.backing = backing;
      this.purxiy = purxiy;
      this.secret = secret;
   }

   public boolean isActive() {
      return this.backing.isEnabled();
   }

   public boolean cardBackgroundEnabled() {
      return this.backing.cardBackgroundEnabled();
   }

   public void toggle() {
      this.backing.toggle();
      ConfigManager.save();
   }

   public int getKey() {
      int code = this.backing.toggleKeySetting().getKeyCode();
      return code == 0 ? -1 : code;
   }

   public void setKey(int key) {
      this.backing.toggleKeySetting().setValue(key == 0 || key == -1 ? 0 : key);
   }

   public boolean bindable() {
      return true;
   }

   public java.util.List<Setting<?>> settings() {
      return this.backing.getSettings();
   }

   public void resetSettings() {
      this.backing.resetToDefaults();
      ConfigManager.save();
   }

   public static String keyNameOf(KeybindSetting setting) {
      return setting.getDisplayName();
   }
}
