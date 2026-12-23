package com.nnpg.glazed.settings;

import com.nnpg.glazed.utils.RandomBetweenDouble;
import java.util.function.Consumer;
import meteordevelopment.meteorclient.settings.IVisible;
import meteordevelopment.meteorclient.settings.Setting;
import net.minecraft.nbt.CompoundTag;

public class RandomBetweenDoubleSetting extends Setting<RandomBetweenDouble> {
   public final double absoluteMin;
   public final double absoluteMax;
   public final double sliderMin;
   public final double sliderMax;
   public final boolean noSlider;

   public RandomBetweenDoubleSetting(
      String name,
      String description,
      RandomBetweenDouble defaultValue,
      Consumer<RandomBetweenDouble> onChanged,
      Consumer<Setting<RandomBetweenDouble>> onModuleActivated,
      IVisible visible,
      double absoluteMin,
      double absoluteMax,
      double sliderMin,
      double sliderMax,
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
      this.value = new RandomBetweenDouble(this.defaultValue.min, this.defaultValue.max);
   }

   protected RandomBetweenDouble parseImpl(String str) {
      String[] parts = str.split("-");
      if (parts.length != 2) {
         return null;
      } else {
         try {
            double min = Double.parseDouble(parts[0].trim());
            double max = Double.parseDouble(parts[1].trim());
            return new RandomBetweenDouble(min, max);
         } catch (NumberFormatException var7) {
            return null;
         }
      }
   }

   public boolean set(RandomBetweenDouble value) {
      return !(value.min < this.absoluteMin) && !(value.max > this.absoluteMax) && !(value.min > value.max) ? super.set(value) : false;
   }

   protected boolean isValueValid(RandomBetweenDouble value) {
      return value.min >= this.absoluteMin && value.max <= this.absoluteMax && value.min <= value.max;
   }

   @Override
   public CompoundTag save(CompoundTag tag) {
      tag.putDouble("min", this.get().min);
      tag.putDouble("max", this.get().max);
      return tag;
   }

   public RandomBetweenDouble load(CompoundTag tag) {
      double min = tag.getDoubleOr("min", this.defaultValue.min);
      double max = tag.getDoubleOr("max", this.defaultValue.max);
      return new RandomBetweenDouble(min, max);
   }

   public static class Builder extends Setting.SettingBuilder<RandomBetweenDoubleSetting.Builder, RandomBetweenDouble, RandomBetweenDoubleSetting> {
      private double absoluteMin = Double.NEGATIVE_INFINITY;
      private double absoluteMax = Double.POSITIVE_INFINITY;
      private double sliderMin = 0.0;
      private double sliderMax = 10.0;
      private boolean noSlider = false;

      public Builder() {
         super(new RandomBetweenDouble(0.0, 1.0));
      }

      public RandomBetweenDoubleSetting.Builder min(double min) {
         this.absoluteMin = min;
         return this;
      }

      public RandomBetweenDoubleSetting.Builder max(double max) {
         this.absoluteMax = max;
         return this;
      }

      public RandomBetweenDoubleSetting.Builder range(double min, double max) {
         this.absoluteMin = min;
         this.absoluteMax = max;
         return this;
      }

      public RandomBetweenDoubleSetting.Builder sliderRange(double min, double max) {
         this.sliderMin = min;
         this.sliderMax = max;
         return this;
      }

      public RandomBetweenDoubleSetting.Builder defaultMin(double min) {
         if (this.defaultValue == null) {
            this.defaultValue = new RandomBetweenDouble(min, 1.0);
         } else {
            this.defaultValue = new RandomBetweenDouble(min, this.defaultValue.max);
         }

         return this;
      }

      public RandomBetweenDoubleSetting.Builder defaultMax(double max) {
         if (this.defaultValue == null) {
            this.defaultValue = new RandomBetweenDouble(0.0, max);
         } else {
            this.defaultValue = new RandomBetweenDouble(this.defaultValue.min, max);
         }

         return this;
      }

      public RandomBetweenDoubleSetting.Builder defaultRange(double min, double max) {
         this.defaultValue = new RandomBetweenDouble(min, max);
         return this;
      }

      public RandomBetweenDoubleSetting.Builder noSlider() {
         this.noSlider = true;
         return this;
      }

      public RandomBetweenDoubleSetting build() {
         return new RandomBetweenDoubleSetting(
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
