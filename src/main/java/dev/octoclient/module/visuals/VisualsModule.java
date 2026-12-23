package dev.octoclient.module.visuals;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.Setting;
import java.util.ArrayList;
import java.util.List;

public class VisualsModule extends Module {
   protected VisualsModule(String name, String description, char icon) {
      super(name, description, ModuleCategory.RENDER, icon);
   }

   public static boolean isVisuals(Module module) {
      return module instanceof VisualsModule;
   }

   @Override
   public List<Setting<?>> getConfigSettings() {
      List<Setting<?>> result = new ArrayList<>();

      for (Setting<?> setting : this.getSettings()) {
         String name = setting.getName();
         if (!name.equals("Corner Radius") && !name.equals("Card Style")) {
            result.add(setting);
         }
      }

      return result;
   }

   protected BooleanSetting bool(String name, boolean value) {
      BooleanSetting setting = new BooleanSetting(name, name, value);
      this.addSetting(setting);
      return setting;
   }

   protected NumberSetting num(String name, double value, double min, double max, double step) {
      NumberSetting setting = new NumberSetting(name, name, value, min, max, step);
      this.addSetting(setting);
      return setting;
   }

   protected ModeSetting mode(String name, String value, String... options) {
      ModeSetting setting = new ModeSetting(name, name, value, List.of(options));
      this.addSetting(setting);
      return setting;
   }

   protected KeybindSetting key(String name, int keyCode) {
      KeybindSetting setting = new KeybindSetting(name, "Press this key to activate " + name, keyCode);
      this.addSetting(setting);
      return setting;
   }

   public static VisualsModule active(String name) {
      Module module = ModuleManager.get().byName(name).orElse(null);
      if (module instanceof VisualsModule visuals && visuals.isEnabled()) {
         return visuals;
      }

      return null;
   }

   public boolean flag(String name) {
      return this.setting(name, BooleanSetting.class).getValue();
   }

   public double value(String name) {
      return this.setting(name, NumberSetting.class).getSnapped();
   }

   public int intValue(String name) {
      return this.setting(name, NumberSetting.class).getInt();
   }

   public String option(String name) {
      return this.setting(name, ModeSetting.class).getValue();
   }
}
