package dev.octoclient.module.setting;

import java.util.Objects;

public abstract class Setting<T> {
   private final String name;
   private final String description;
   private T value;
   private final T defaultValue;
   private Runnable changeListener;

   protected Setting(String name, String description, T defaultValue) {
      this.name = name;
      this.description = description;
      this.defaultValue = defaultValue;
      this.value = defaultValue;
   }

   public String getName() {
      return this.name;
   }

   public String getDescription() {
      return this.description;
   }

   public T getValue() {
      return this.value;
   }

   public T getDefaultValue() {
      return this.defaultValue;
   }

   public void setValue(T value) {
      if (Objects.equals(this.value, value)) {
         return;
      }

      this.value = value;
      if (this.changeListener != null) {
         this.changeListener.run();
      }
   }

   public void setChangeListener(Runnable changeListener) {
      this.changeListener = changeListener;
   }

   public void reset() {
      this.setValue(this.defaultValue);
   }
}
