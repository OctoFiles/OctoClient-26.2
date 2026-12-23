package com.nnpg.glazed.settings;

import java.util.function.Consumer;
import meteordevelopment.meteorclient.settings.IVisible;
import meteordevelopment.meteorclient.settings.Setting;
import net.minecraft.nbt.CompoundTag;

public class TextDisplaySetting extends Setting<String> {
   public TextDisplaySetting(
      String name, String description, String defaultValue, Consumer<String> onChanged, Consumer<Setting<String>> onModuleActivated, IVisible visible
   ) {
      super(name, description, defaultValue, onChanged, onModuleActivated, visible);
   }

   public String getTitle() {
      return "";
   }

   @Override
   public void resetImpl() {
      this.value = this.defaultValue;
   }

   protected String parseImpl(String str) {
      return str;
   }

   protected boolean isValueValid(String value) {
      return true;
   }

   @Override
   public CompoundTag save(CompoundTag tag) {
      tag.putString("value", this.get());
      return tag;
   }

   public String load(CompoundTag tag) {
      return tag.getStringOr("value", this.defaultValue);
   }

   public static class Builder extends Setting.SettingBuilder<TextDisplaySetting.Builder, String, TextDisplaySetting> {
      public Builder() {
         super("");
      }

      public TextDisplaySetting build() {
         return new TextDisplaySetting(this.name, this.description, this.defaultValue, this.onChanged, this.onModuleActivated, this.visible);
      }
   }
}
