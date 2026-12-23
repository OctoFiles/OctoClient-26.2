package dev.octoclient.module.setting;

import java.util.List;

public class ModeSetting extends Setting<String> {
   private final List<String> options;

   public ModeSetting(String name, String description, String defaultValue, List<String> options) {
      super(name, description, defaultValue);
      this.options = List.copyOf(options);
   }

   public List<String> getOptions() {
      return this.options;
   }

   public void cycle() {
      int idx = this.options.indexOf(this.getValue());
      this.setValue(this.options.get((idx + 1) % this.options.size()));
   }

   public void select(String option) {
      if (this.options.contains(option)) {
         this.setValue(option);
      }
   }
}
