package dev.octoclient.module.setting;

public class BooleanSetting extends Setting<Boolean> {
   public BooleanSetting(String name, String description, boolean defaultValue) {
      super(name, description, defaultValue);
   }

   public boolean isEnabled() {
      return this.getValue();
   }

   public void toggle() {
      this.setValue(Boolean.valueOf(!this.getValue()));
   }
}
