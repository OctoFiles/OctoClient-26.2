package dev.octoclient.module.port;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.Setting;
import dev.octoclient.module.setting.TextSetting;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A live adapter for a real Purxiy module inside the OctoClient menu.
 *
 * Toggles and settings are read from and written to the original Purxiy
 * module, so both RShift menus always show the same values and stay in sync.
 */
public final class PurxiyModule extends Module {
   private static final Object LOCK = new Object();
   private static Class<?> purxiyModuleClass;
   private static Method switchedOn;
   private static Method purxiyToggleable;
   private static Method setPurxiyEnabled;
   private static Method purxiyKey;
   private static Method setPurxiyKey;
   private static Method purxiySettings;
   private static Map<String, Object> nativesById;
   private static boolean resolved;
   private static long dirtyAt;
   private static boolean dirty;

   private final String purxiyId;
   private final String purxiyCategory;
   private final List<Setting<?>> mirrorSettings = new ArrayList<>();
   private KeybindSetting mirrorToggleKey;
   private boolean mirrorBuilt;

   public PurxiyModule(PurxiyModules.Entry entry) {
      super(entry.name(), entry.description(), entry.category(), 'P');
      this.purxiyId = entry.id();
      this.purxiyCategory = entry.purxiyCategory();
      if (entry.section() != null) {
         this.withSection(entry.section());
      }
   }

   public String getPurxiyId() {
      return this.purxiyId;
   }

   public String getPurxiyCategory() {
      return this.purxiyCategory;
   }

   private static synchronized boolean resolve() {
      if (resolved) {
         return purxiyModuleClass != null;
      }

      resolved = true;
      try {
         purxiyModuleClass = Class.forName("dev.purxiy.module.Module");
         switchedOn = purxiyModuleClass.getMethod("switchedOn");
         purxiyToggleable = purxiyModuleClass.getMethod("toggleable");
         setPurxiyEnabled = purxiyModuleClass.getMethod("setEnabled", boolean.class);
         purxiyKey = purxiyModuleClass.getMethod("key");
         setPurxiyKey = purxiyModuleClass.getMethod("setKey", int.class);
         purxiySettings = purxiyModuleClass.getMethod("settings");
      } catch (Throwable failure) {
         purxiyModuleClass = null;
      }

      return purxiyModuleClass != null;
   }

   private static synchronized Map<String, Object> natives() {
      if (nativesById != null) {
         return nativesById;
      }

      Map<String, Object> found = new LinkedHashMap<>();
      if (!resolve()) {
         nativesById = found;
         return found;
      }

      try {
         Class<?> manager = Class.forName("dev.purxiy.module.ModuleManager");
         collectFields(manager, found);
      } catch (Throwable ignored) {
      }

      try {
         Class<?> manager = Class.forName("dev.purxiy.module.ModuleManager");
         Object all = manager.getMethod("all").invoke(null);
         if (all instanceof List<?> list) {
            for (Object module : list) {
               add(found, module);
            }
         }
      } catch (Throwable ignored) {
      }

      try {
         Class<?> hud = Class.forName("dev.purxiy.hud.HudManager");
         collectFields(hud, found);
      } catch (Throwable ignored) {
      }

      nativesById = found;
      return found;
   }

   private static void collectFields(Class<?> type, Map<String, Object> found) {
      try {
         for (Field field : type.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) || !purxiyModuleClass.isAssignableFrom(field.getType())) {
               continue;
            }

            try {
               field.setAccessible(true);
               add(found, field.get(null));
            } catch (Throwable ignored) {
            }
         }
      } catch (Throwable ignored) {
      }
   }

   private static void add(Map<String, Object> found, Object module) {
      if (module == null || !purxiyModuleClass.isInstance(module)) {
         return;
      }

      try {
         Object id = purxiyModuleClass.getMethod("id").invoke(module);
         if (id != null) {
            found.putIfAbsent(String.valueOf(id), module);
         }
      } catch (Throwable ignored) {
      }
   }

   private Object nativeModule() {
      return natives().get(this.purxiyId);
   }

   private static Object invokeNoArg(Object target, String name) {
      try {
         return target.getClass().getMethod(name).invoke(target);
      } catch (Throwable failure) {
         return null;
      }
   }

   private static void callSetter(Object target, Object value) {
      try {
         Method setter = null;
         for (Method method : target.getClass().getMethods()) {
            if (method.getName().equals("set") && method.getParameterCount() == 1) {
               Class<?> type = method.getParameterTypes()[0];
               if (type == Object.class || (value != null && type.isInstance(value))) {
                  setter = method;
                  if (type != Object.class) {
                     break;
                  }
               } else if (value instanceof Boolean && (type == boolean.class || type == Boolean.class)
                  || value instanceof Number && (type == int.class || type == Integer.class || type == double.class || type == Double.class)) {
                  setter = method;
               }
            }
         }

         if (setter != null) {
            setter.setAccessible(true);
            setter.invoke(target, value);
         }
      } catch (Throwable ignored) {
      }
   }

   private static Object purxiyDefault(Object setting) {
      Object value = invokeNoArg(setting, "defaultValue");
      if (value != null) {
         return value;
      }

      return invokeNoArg(setting, "get");
   }

   private static final java.util.concurrent.ExecutorService SAVE_EXECUTOR = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
      Thread thread = new Thread(r, "OctoClient Purxiy save");
      thread.setDaemon(true);
      return thread;
   });
   private static volatile boolean saveRunning;

   static void markDirty() {
      dirty = true;
      dirtyAt = System.nanoTime();
   }

   public static void tickSave() {
      if (dirty && System.nanoTime() - dirtyAt > 800_000_000L) {
         if (saveRunning) {
            return;
         }

         dirty = false;
         saveRunning = true;
         SAVE_EXECUTOR.execute(() -> {
            try {
               Class.forName("dev.purxiy.config.ConfigManager").getMethod("save").invoke(null);
            } catch (Throwable ignored) {
            } finally {
               saveRunning = false;
            }
         });
      }
   }

   private synchronized void buildMirrors() {
      if (this.mirrorBuilt) {
         return;
      }

      Object nativeModule = this.nativeModule();
      if (nativeModule == null) {
         return;
      }

      this.mirrorBuilt = true;
      this.mirrorToggleKey = new ProxyKeybind("Toggle Key", "Press this key to toggle the module", nativeModule, null);
      this.mirrorSettings.add(this.mirrorToggleKey);

      Object raw = invokeNoArg(nativeModule, "settings");
      if (!(raw instanceof List<?> settings)) {
         return;
      }

      for (Object setting : settings) {
         if (setting == null) {
            continue;
         }

         Setting<?> wrapper = wrap(setting);
         if (wrapper != null) {
            this.mirrorSettings.add(wrapper);
         }
      }
   }

   @SuppressWarnings({"unchecked", "rawtypes"})
   private static Setting<?> wrap(Object setting) {
      String type = setting.getClass().getSimpleName();
      String name = String.valueOf(invokeNoArg(setting, "name"));
      Object described = invokeNoArg(setting, "description");
      String description = described == null ? "" : String.valueOf(described);
      if (name == null || name.isBlank() || name.equals("null")) {
         name = setting.getClass().getSimpleName();
      }

      switch (type) {
         case "BooleanSetting": {
            boolean defaultValue = Boolean.TRUE.equals(purxiyDefault(setting));
            return new ProxyBoolean(name, description, defaultValue, setting);
         }
         case "NumberSetting": {
            double defaultValue = number(purxiyDefault(setting));
            double min = number(invokeNoArg(setting, "min"));
            double max = number(invokeNoArg(setting, "max"));
            double step = number(invokeNoArg(setting, "step"));
            if (max <= min) {
               max = min + 1.0;
            }
            if (step <= 0.0) {
               step = (max - min) / 100.0;
            }
            return new ProxyNumber(name, description, defaultValue, min, max, step, setting);
         }
         case "ModeSetting": {
            Object modes = invokeNoArg(setting, "modes");
            if (!(modes instanceof List<?> list) || list.isEmpty()) {
               return null;
            }
            List<String> options = new ArrayList<>();
            for (Object mode : list) {
               options.add(String.valueOf(mode));
            }
            String defaultValue = String.valueOf(purxiyDefault(setting));
            return new ProxyMode(name, description, defaultValue, List.copyOf(options), setting);
         }
         case "ColorSetting": {
            int defaultValue = (int)number(purxiyDefault(setting));
            return new ProxyColor(name, description, defaultValue, setting);
         }
         case "KeySetting": {
            int defaultValue = (int)number(purxiyDefault(setting));
            return new ProxyKeybind(name, description, null, setting);
         }
         case "TextSetting": {
            String defaultValue = String.valueOf(purxiyDefault(setting));
            return new ProxyText(name, description, defaultValue, 256, setting);
         }
         case "ActionSetting": {
            String label = String.valueOf(purxiyDefault(setting));
            return new ProxyAction(name, description, label, setting);
         }
         default: {
            String summary = summary(setting);
            return new ProxyText(name, description, summary, 256, null);
         }
      }
   }

   private static String summary(Object setting) {
      Object value = invokeNoArg(setting, "get");
      if (value != null) {
         String text = String.valueOf(value);
         return text.length() > 200 ? text.substring(0, 200) : text;
      }
      Object count = invokeNoArg(setting, "count");
      return count == null ? "" : String.valueOf(count);
   }

   private static double number(Object value) {
      return value instanceof Number n ? n.doubleValue() : 0.0;
   }

   @Override
   public void applyAccentColor(int argb) {
      super.applyAccentColor(argb);
      // Only HUD modules follow the global Module Color. Never touch render or effect colors.
      if (this.getCategory() != dev.octoclient.module.ModuleCategory.HUD) {
         return;
      }

      Object nativeModule = this.nativeModule();
      if (nativeModule != null) {
         Object raw = invokeNoArg(nativeModule, "settings");
         if (raw instanceof List<?> settings) {
            for (Object setting : settings) {
               if (setting != null && "ColorSetting".equals(setting.getClass().getSimpleName())) {
                  String id = String.valueOf(invokeNoArg(setting, "id"));
                  if ("hud_color".equals(id)) {
                     callSetter(setting, argb | 0xFF000000);
                  }
               }
            }
         }
      }

      markDirty();
   }

   @Override
   public List<Setting<?>> getSettings() {
      this.buildMirrors();
      if (!this.mirrorSettings.isEmpty()) {
         List<Setting<?>> all = new ArrayList<>(this.mirrorSettings);
         all.add(moduleBackgroundSetting());
         return List.copyOf(all);
      }
      return super.getSettings();
   }

   @Override
   public List<Setting<?>> getConfigSettings() {
      return this.getSettings();
   }

   @Override
   public KeybindSetting toggleKeySetting() {
      this.buildMirrors();
      return this.mirrorToggleKey != null ? this.mirrorToggleKey : super.toggleKeySetting();
   }

   private boolean toggleableKnown;
   private boolean toggleableValue;

   /** A native Purxiy module that is not toggleable (a settings page) ignores setEnabled, so it keeps its own state in this adapter. */
   private boolean nativeToggleable(Object nativeModule) {
      if (this.toggleableKnown) {
         return this.toggleableValue;
      }

      try {
         this.toggleableValue = purxiyToggleable == null || Boolean.TRUE.equals(purxiyToggleable.invoke(nativeModule));
         this.toggleableKnown = true;
      } catch (Throwable failure) {
         return true;
      }

      return this.toggleableValue;
   }

   private boolean nativeEnabled() {
      Object nativeModule = this.nativeModule();
      if (nativeModule == null || !nativeToggleable(nativeModule)) {
         return super.isEnabled();
      }

      try {
         return Boolean.TRUE.equals(switchedOn.invoke(nativeModule));
      } catch (Throwable failure) {
         return super.isEnabled();
      }
   }

   private void setNativeEnabled(boolean enabled) {
      Object nativeModule = this.nativeModule();
      if (nativeModule == null || !nativeToggleable(nativeModule)) {
         return;
      }

      try {
         if (Boolean.TRUE.equals(switchedOn.invoke(nativeModule)) != enabled) {
            setPurxiyEnabled.invoke(nativeModule, enabled);
            markDirty();
         }
      } catch (Throwable ignored) {
      }
   }

   @Override
   public boolean isEnabled() {
      return this.nativeModule() != null ? this.nativeEnabled() : super.isEnabled();
   }

   @Override
   public void toggle() {
      this.setEnabled(!this.isEnabled());
   }

   @Override
   public void setEnabled(boolean enabled) {
      Object nativeModule = this.nativeModule();
      if (nativeModule == null || !nativeToggleable(nativeModule)) {
         super.setEnabled(enabled);
         return;
      }

      if (super.isEnabled() != enabled) {
         super.setEnabled(enabled);
      } else {
         this.setNativeEnabled(enabled);
      }
   }

   @Override
   protected void onEnable() {
      this.setNativeEnabled(true);
   }

   @Override
   protected void onDisable() {
      this.setNativeEnabled(false);
   }

   @Override
   public void resetToDefaults() {
      for (Setting<?> setting : this.getSettings()) {
         if (setting instanceof ProxySetting proxy) {
            proxy.resetNative();
         } else {
            setting.reset();
         }
      }

      markDirty();
   }

   private interface ProxySetting {
      void resetNative();
   }

   private static final class ProxyBoolean extends BooleanSetting implements ProxySetting {
      private final Object target;

      ProxyBoolean(String name, String description, boolean defaultValue, Object target) {
         super(name, description, defaultValue);
         this.target = target;
      }

      @Override
      public Boolean getValue() {
         return Boolean.TRUE.equals(invokeNoArg(this.target, "get"));
      }

      @Override
      public Boolean getDefaultValue() {
         return Boolean.TRUE.equals(purxiyDefault(this.target));
      }

      @Override
      public void setValue(Boolean value) {
         callSetter(this.target, Boolean.TRUE.equals(value));
         markDirty();
         super.setValue(Boolean.TRUE.equals(value));
      }

      @Override
      public void resetNative() {
         this.setValue(this.getDefaultValue());
      }
   }

   private static final class ProxyNumber extends NumberSetting implements ProxySetting {
      private final Object target;

      ProxyNumber(String name, String description, double defaultValue, double min, double max, double step, Object target) {
         super(name, description, defaultValue, min, max, step);
         this.target = target;
      }

      @Override
      public Double getValue() {
         return number(invokeNoArg(this.target, "get"));
      }

      @Override
      public Double getDefaultValue() {
         return number(purxiyDefault(this.target));
      }

      @Override
      public void setValue(Double value) {
         double clamped = Math.max(this.getMin(), Math.min(this.getMax(), value == null ? 0.0 : value));
         callSetter(this.target, clamped);
         markDirty();
         super.setValue(clamped);
      }

      @Override
      public void resetNative() {
         this.setValue(this.getDefaultValue());
      }
   }

   private static final class ProxyMode extends ModeSetting implements ProxySetting {
      private final Object target;

      ProxyMode(String name, String description, String defaultValue, List<String> options, Object target) {
         super(name, description, defaultValue, options);
         this.target = target;
      }

      @Override
      public String getValue() {
         Object value = invokeNoArg(this.target, "get");
         return value == null ? super.getValue() : String.valueOf(value);
      }

      @Override
      public String getDefaultValue() {
         return String.valueOf(purxiyDefault(this.target));
      }

      @Override
      public void setValue(String value) {
         if (value != null && this.getOptions().contains(value)) {
            callSetter(this.target, value);
            markDirty();
            super.setValue(value);
         }
      }

      @Override
      public void resetNative() {
         this.setValue(this.getDefaultValue());
      }
   }

   private static final class ProxyColor extends ColorSetting implements ProxySetting {
      private final Object target;

      ProxyColor(String name, String description, int defaultValue, Object target) {
         super(name, description, defaultValue);
         this.target = target;
      }

      @Override
      public Integer getValue() {
         return (int)number(invokeNoArg(this.target, "get"));
      }

      @Override
      public Integer getDefaultValue() {
         return (int)number(purxiyDefault(this.target));
      }

      @Override
      public void setValue(Integer value) {
         int argb = value == null ? 0 : value;
         callSetter(this.target, argb);
         markDirty();
         super.setValue(argb);
      }

      @Override
      public void resetNative() {
         this.setValue(this.getDefaultValue());
      }
   }

   private static final class ProxyText extends TextSetting implements ProxySetting {
      private final Object target;

      ProxyText(String name, String description, String defaultValue, int maxLength, Object target) {
         super(name, description, defaultValue == null ? "" : defaultValue, maxLength);
         this.target = target;
      }

      @Override
      public String getValue() {
         if (this.target == null) {
            return super.getValue();
         }
         Object value = invokeNoArg(this.target, "get");
         return value == null ? super.getValue() : String.valueOf(value);
      }

      @Override
      public String getDefaultValue() {
         if (this.target == null) {
            return super.getDefaultValue();
         }
         Object value = purxiyDefault(this.target);
         return value == null ? "" : String.valueOf(value);
      }

      @Override
      public void setValue(String value) {
         String text = value == null ? "" : value;
         if (text.length() > this.getMaxLength()) {
            text = text.substring(0, this.getMaxLength());
         }
         if (this.target != null) {
            callSetter(this.target, text);
            markDirty();
         }
         super.setValue(text);
      }

      @Override
      public void resetNative() {
         if (this.target != null) {
            try {
               this.target.getClass().getMethod("reset").invoke(this.target);
               markDirty();
            } catch (Throwable ignored) {
            }
         }
      }
   }

   private static final class ProxyAction extends ActionSetting implements ProxySetting {
      private final Object target;

      ProxyAction(String name, String description, String label, Object target) {
         super(name, description, label, () -> {
            try {
               target.getClass().getMethod("activate").invoke(target);
               markDirty();
            } catch (Throwable ignored) {
            }
         });
         this.target = target;
      }

      @Override
      public String getValue() {
         Object value = invokeNoArg(this.target, "label");
         return value == null ? super.getValue() : String.valueOf(value);
      }

      @Override
      public void resetNative() {
      }
   }

   private static final class ProxyKeybind extends KeybindSetting implements ProxySetting {
      private final Object moduleTarget;
      private final Object settingTarget;

      ProxyKeybind(String name, String description, Object moduleTarget, Object settingTarget) {
         super(name, description, 0);
         this.moduleTarget = moduleTarget;
         this.settingTarget = settingTarget;
      }

      @Override
      public Integer getValue() {
         if (this.moduleTarget != null) {
            try {
               int key = (int)number(purxiyKey.invoke(this.moduleTarget));
               return key == -1 ? 0 : key;
            } catch (Throwable ignored) {
               return 0;
            }
         }

         if (this.settingTarget != null) {
            int key = (int)number(invokeNoArg(this.settingTarget, "get"));
            return key == -1 ? 0 : key;
         }

         return super.getValue();
      }

      @Override
      public Integer getDefaultValue() {
         if (this.settingTarget != null) {
            int key = (int)number(purxiyDefault(this.settingTarget));
            return key == -1 ? 0 : key;
         }
         return 0;
      }

      @Override
      public void setValue(Integer value) {
         int key = value == null ? 0 : value;
         int stored = key == 0 || key == -1 ? -1 : key;
         if (this.moduleTarget != null) {
            try {
               setPurxiyKey.invoke(this.moduleTarget, stored);
               markDirty();
            } catch (Throwable ignored) {
            }
         } else if (this.settingTarget != null) {
            callSetter(this.settingTarget, stored);
            markDirty();
         }
         super.setValue(key);
      }

      @Override
      public void resetNative() {
         this.setValue(this.getDefaultValue());
      }
   }
}
