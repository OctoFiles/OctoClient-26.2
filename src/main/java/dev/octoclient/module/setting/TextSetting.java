package dev.octoclient.module.setting;

public class TextSetting extends Setting<String> {
   private final int maxLength;

   public TextSetting(String name, String description, String defaultValue, int maxLength) {
      super(name, description, defaultValue);
      this.maxLength = Math.max(1, maxLength);
   }

   public int getMaxLength() {
      return this.maxLength;
   }

   public void setValue(String value) {
      super.setValue(value == null ? "" : value.substring(0, Math.min(value.length(), this.maxLength)));
   }
}
