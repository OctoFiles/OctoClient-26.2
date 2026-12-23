package com.nnpg.glazed.settings;

import com.nnpg.glazed.utils.RandomBetweenInt;
import java.util.function.Consumer;
import meteordevelopment.meteorclient.settings.IVisible;
import meteordevelopment.meteorclient.settings.Setting;
import net.minecraft.nbt.CompoundTag;

public class RandomBetweenIntSetting extends Setting<RandomBetweenInt> {
   public final int absoluteMin;
   public final int absoluteMax;
   public final int sliderMin;
   public final int sliderMax;
   public final boolean noSlider;

   public RandomBetweenIntSetting(
      String name,
      String description,
      RandomBetweenInt defaultValue,
      Consumer<RandomBetweenInt> onChanged,
      Consumer<Setting<RandomBetweenInt>> onModuleActivated,
      IVisible visible,
      int absoluteMin,
      int absoluteMax,
      int sliderMin,
      int sliderMax,
      boolean noSlider
   ) {
      super(name, description, defaultValue, onChanged, onModuleActivated, visible);
      this.absoluteMin = absoluteMin;
      this.absoluteMax = absoluteMax;
      this.sliderMin = sliderMin;
      this.sliderMax = sliderMax;
      this.noSlider = noSlider;
   }

   @Override
   public void resetImpl() {
      this.value = new RandomBetweenInt(this.defaultValue.min, this.defaultValue.max);
   }

   protected RandomBetweenInt parseImpl(String str) {
      String[] parts = str.split("-");
      if (parts.length != 2) {
         return null;
      } else {
         try {
            int min = Integer.parseInt(parts[0].trim());
            int max = Integer.parseInt(parts[1].trim());
            return new RandomBetweenInt(min, max);
         } catch (NumberFormatException var5) {
            return null;
         }
      }
   }

   public boolean set(RandomBetweenInt value) {
      return value.min >= this.absoluteMin && value.max <= this.absoluteMax && value.min <= value.max ? super.set(value) : false;
   }

   protected boolean isValueValid(RandomBetweenInt value) {
      return value.min >= this.absoluteMin && value.max <= this.absoluteMax && value.min <= value.max;
   }

   @Override
   public CompoundTag save(CompoundTag tag) {
      tag.putInt("min", this.get().min);
      tag.putInt("max", this.get().max);
      return tag;
   }

   public RandomBetweenInt load(CompoundTag tag) {
      int min = tag.getIntOr("min", this.defaultValue.min);
      int max = tag.getIntOr("max", this.defaultValue.max);
      return new RandomBetweenInt(min, max);
   }

   public static class Builder extends Setting.SettingBuilder<RandomBetweenIntSetting.Builder, RandomBetweenInt, RandomBetweenIntSetting> {
      private int absoluteMin = Integer.MIN_VALUE;
      private int absoluteMax = Integer.MAX_VALUE;
      private int sliderMin = 0;
      private int sliderMax = 100;
      private boolean noSlider = false;

      public Builder() {
         super(new RandomBetweenInt(0, 10));
      }

      public RandomBetweenIntSetting.Builder min(int min) {
         this.absoluteMin = min;
         return this;
      }

      public RandomBetweenIntSetting.Builder max(int max) {
         this.absoluteMax = max;
         return this;
      }

      public RandomBetweenIntSetting.Builder range(int min, int max) {
         this.absoluteMin = min;
         this.absoluteMax = max;
         return this;
      }

      public RandomBetweenIntSetting.Builder sliderRange(int min, int max) {
         this.sliderMin = min;
         this.sliderMax = max;
         return this;
      }

      public RandomBetweenIntSetting.Builder defaultMin(int min) {
         if (this.defaultValue == null) {
            this.defaultValue = new RandomBetweenInt(min, 10);
         } else {
            this.defaultValue = new RandomBetweenInt(min, this.defaultValue.max);
         }

         return this;
      }

      public RandomBetweenIntSetting.Builder defaultMax(int max) {
         if (this.defaultValue == null) {
            this.defaultValue = new RandomBetweenInt(0, max);
         } else {
            this.defaultValue = new RandomBetweenInt(this.defaultValue.min, max);
         }

         return this;
      }

      public RandomBetweenIntSetting.Builder defaultRange(int min, int max) {
         this.defaultValue = new RandomBetweenInt(min, max);
         return this;
      }

      public RandomBetweenIntSetting.Builder noSlider() {
         this.noSlider = true;
         return this;
      }

      public RandomBetweenIntSetting build() {
         return new RandomBetweenIntSetting(
            this.name,
            this.description,
            this.defaultValue,
            this.onChanged,
            this.onModuleActivated,
            this.visible,
            this.absoluteMin,
            this.absoluteMax,
            this.sliderMin,
            this.sliderMax,
            this.noSlider
         );
      }
   }
}
