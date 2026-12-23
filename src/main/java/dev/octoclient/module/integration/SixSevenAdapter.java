package dev.octoclient.module.integration;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.octoclient.integration.oneconfig.OctoOneConfig;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.ModuleSection;
import dev.octoclient.module.port.PortedModule;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class SixSevenAdapter extends Module implements Module.Tickable {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static boolean installed;
   private static boolean missingLogged;
   private static boolean stopHookRegistered;
   private static boolean dirty;
   private static long dirtyAt;
   private static boolean applying;
   private static final List<SixSevenAdapter> adapters = new ArrayList<>();
   private final Object delegate;
   private Field freeLookYaw;
   private Field freeLookPitch;
   private Ref freeLookMode;
   private boolean freeLookSync;
   private boolean hasFreeLookLast;
   private float freeLookLastYaw;
   private float freeLookLastPitch;

   private SixSevenAdapter(Object delegate, String name, String description, ModuleSection section, Item icon) {
      super(name, description, ModuleCategory.SECRET, '•');
      this.delegate = delegate;
      this.withSection(section);
      this.withIconItem(icon);
      this.mirror();
      this.initFreeLookSync();
   }

   public Object delegate() {
      return this.delegate;
   }

   public static boolean install() {
      if (installed) {
         return true;
      }

      Object manager;
      try {
         Class<?> main = Class.forName("com.drdonut.SixSevenClient");
         manager = main.getMethod("modules").invoke(null);
      } catch (ClassNotFoundException var13) {
         if (!missingLogged) {
            missingLogged = true;
            System.out.println("[OctoClient] 67Client backend not loaded; 67Client modules stay empty");
         }

         installed = true;
         return false;
      } catch (Throwable var14) {
         return false;
      }

      if (manager == null) {
         return false;
      }

      List<?> modules;
      try {
         Object value = manager.getClass().getMethod("all").invoke(manager);
         if (!(value instanceof List<?> list)) {
            return false;
         }

         modules = list;
      } catch (Throwable var12) {
         return false;
      }

      if (modules.isEmpty()) {
         return false;
      }

      suppressInternal(modules);
      int replacementCount = 0;
      int addedCount = 0;
      int skippedCount = 0;
      int settingCount = 0;
      int unsupportedSettings = 0;

      for (Object module : modules) {
         try {
            String name = stringOf(call(module, "getName"));
            if (name == null || name.isBlank()) {
               skippedCount++;
               continue;
            }

            String description = stringOf(call(module, "getDescription"));
            ModuleSection section = sectionFor(module);
            Item icon = iconFor(module);
            Optional<Module> existing = ModuleManager.get().byName(name);
            if (existing.isPresent() && !isReplaceable(existing.get())) {
               skippedCount++;
               continue;
            }

            String displayName = name.contains("67") ? name : "67 " + name;
            SixSevenAdapter adapter = new SixSevenAdapter(module, displayName, description == null ? "" : description, section, icon);
            boolean handled;
            if (existing.isPresent()) {
               handled = removePlaceholder(existing.get()) && registerAdapter(adapter);
            } else {
               handled = ModuleManager.get().addExternalIfAbsent(adapter);
            }

            if (handled) {
               adapters.add(adapter);
               settingCount += adapter.getSettings().size();
               unsupportedSettings += adapter.unsupportedSettings;
               if (existing.isPresent()) {
                  replacementCount++;
               } else {
                  addedCount++;
               }
            } else {
               skippedCount++;
            }
         } catch (Throwable var11) {
            skippedCount++;
            System.err.println("[OctoClient] 67Client module bridge failed: " + var11);
         }
      }

      installed = true;
      System.out
         .println(
            "[OctoClient] 67Client bridge: "
               + replacementCount
               + " modules replaced placeholders, "
               + addedCount
               + " added, "
               + skippedCount
               + " skipped, "
               + settingCount
               + " settings ("
               + unsupportedSettings
               + " unsupported)"
         );
      applySavedState();
      registerStopHook();
      saveNow();

      try {
         OctoOneConfig.requestRebuild();
      } catch (Throwable var10) {
         System.err.println("[OctoClient] could not rebuild config for 67Client modules: " + var10);
      }

      return true;
   }

   private int unsupportedSettings;

   private static Path saveFile() {
      return FabricLoader.getInstance().getConfigDir().resolve("octoclient-sixseven.json");
   }

   private static void markDirty() {
      if (!applying) {
         dirty = true;
         dirtyAt = System.currentTimeMillis();
      }
   }

   private static void registerStopHook() {
      if (stopHookRegistered) {
         return;
      }

      stopHookRegistered = true;

      try {
         ClientLifecycleEvents.CLIENT_STOPPING.register(client -> saveNow());
      } catch (Throwable var1) {
         System.err.println("[OctoClient] could not hook 67Client save on stop: " + var1);
      }
   }

   public static void tickSave() {
      if (installed && dirty && System.currentTimeMillis() - dirtyAt >= 750L) {
         saveNow();
      }
   }

   public static void saveNow() {
      if (!installed || adapters.isEmpty()) {
         return;
      }

      try {
         JsonObject root = new JsonObject();
         JsonObject modules = new JsonObject();

         for (SixSevenAdapter adapter : adapters) {
            JsonObject entry = new JsonObject();
            entry.addProperty("enabled", adapter.isEnabled());
            JsonObject settings = new JsonObject();

            for (Setting<?> setting : adapter.getSettings()) {
               if (setting instanceof ActionSetting) {
                  continue;
               }

               if (setting instanceof BooleanSetting b) {
                  settings.addProperty(setting.getName(), b.getValue());
               } else if (setting instanceof NumberSetting n) {
                  settings.addProperty(setting.getName(), n.getValue());
               } else if (setting instanceof ModeSetting m) {
                  settings.addProperty(setting.getName(), m.getValue());
               } else if (setting instanceof ColorSetting c) {
                  settings.addProperty(setting.getName(), c.getValue());
               } else if (setting instanceof TextSetting t) {
                  settings.addProperty(setting.getName(), t.getValue());
               } else if (setting instanceof KeybindSetting k) {
                  settings.addProperty(setting.getName(), k.getKeyCode());
               }
            }

            entry.add("settings", settings);
            modules.add(adapter.getName(), entry);
         }

         root.add("modules", modules);
         Files.createDirectories(saveFile().getParent());
         Files.writeString(saveFile(), GSON.toJson(root));
         dirty = false;
      } catch (Throwable var8) {
         System.err.println("[OctoClient] could not save 67Client modules: " + var8);
      }
   }

   private static JsonObject readSavedRoot() {
      Path file = saveFile();
      if (!Files.exists(file)) {
         return null;
      }

      try {
         JsonElement parsed = GSON.fromJson(Files.readString(file), JsonElement.class);
         return parsed != null && parsed.isJsonObject() ? parsed.getAsJsonObject() : null;
      } catch (Throwable var1) {
         System.err.println("[OctoClient] could not load 67Client modules: " + var1.getMessage());
         return null;
      }
   }

   public static void applySavedState() {
      if (!installed || adapters.isEmpty()) {
         return;
      }

      JsonObject root = readSavedRoot();
      if (root == null || !root.has("modules") || !root.get("modules").isJsonObject()) {
         return;
      }

      JsonObject modules = root.getAsJsonObject("modules");
      applying = true;

      try {
         for (SixSevenAdapter adapter : adapters) {
            JsonElement entry = modules.get(adapter.getName());
            if (entry != null && entry.isJsonObject()) {
               adapter.applySaved(entry.getAsJsonObject());
            }
         }
      } finally {
         applying = false;
      }

      dirty = false;
   }

   private void applySaved(JsonObject entry) {
      if (entry.has("settings") && entry.get("settings").isJsonObject()) {
         JsonObject savedSettings = entry.getAsJsonObject("settings");

         for (Setting<?> setting : this.getSettings()) {
            if (setting instanceof ActionSetting) {
               continue;
            }

            JsonElement value = savedSettings.get(setting.getName());
            if (value == null || value.isJsonNull()) {
               continue;
            }

            try {
               if (setting instanceof BooleanSetting b) {
                  b.setValue(value.getAsBoolean());
               } else if (setting instanceof NumberSetting n) {
                  n.setValue(value.getAsDouble());
               } else if (setting instanceof ModeSetting m) {
                  String mode = value.getAsString();
                  if (m.getOptions().contains(mode)) {
                     m.setValue(mode);
                  }
               } else if (setting instanceof ColorSetting c) {
                  c.setValue(value.getAsInt());
               } else if (setting instanceof TextSetting t) {
                  t.setValue(value.getAsString());
               } else if (setting instanceof KeybindSetting k) {
                  k.setValue(value.getAsInt());
               }
            } catch (Throwable var6) {
            }
         }
      }

      if (entry.has("enabled") && entry.get("enabled").isJsonPrimitive()) {
         boolean wanted = entry.get("enabled").getAsBoolean();

         try {
            if (wanted != this.isEnabled()) {
               callWithBoolean(this.delegate, "setEnabled", wanted);
            }
         } catch (Throwable var5) {
         }
      }
   }

   private static boolean isReplaceable(Module existing) {
      return existing instanceof PortedModule || "dev.octoclient.module.secret.Freecam".equals(existing.getClass().getName());
   }

   private void initFreeLookSync() {
      if (!"FreeLookModule".equals(this.delegate.getClass().getSimpleName())) {
         return;
      }

      try {
         Field yaw = this.delegate.getClass().getDeclaredField("cameraYaw");
         Field pitch = this.delegate.getClass().getDeclaredField("cameraPitch");
         yaw.setAccessible(true);
         pitch.setAccessible(true);
         Object settings = call(this.delegate, "getSettings");
         if (settings instanceof List<?> list) {
            for (Object setting : list) {
               if ("Mode".equalsIgnoreCase(stringOf(call(setting, "getName")))) {
                  this.freeLookYaw = yaw;
                  this.freeLookPitch = pitch;
                  this.freeLookMode = new Ref(setting);
                  this.freeLookSync = true;
                  return;
               }
            }
         }
      } catch (Throwable var5) {
         System.err.println("[OctoClient] could not hook 67 FreeLook: " + var5);
      }
   }

   @Override
   public void onTick(Minecraft client) {
      if (!this.freeLookSync) {
         return;
      }

      if (client == null || client.player == null || !this.isEnabled()) {
         this.hasFreeLookLast = false;
         return;
      }

      Object mode = this.freeLookMode.get();
      if (!(mode instanceof String value) || !"Player".equalsIgnoreCase(value)) {
         this.hasFreeLookLast = false;
         return;
      }

      float yaw = client.player.getYRot();
      float pitch = client.player.getXRot();

      try {
         if (!this.hasFreeLookLast) {
            this.freeLookYaw.setFloat(this.delegate, yaw);
            this.freeLookPitch.setFloat(this.delegate, pitch);
            this.freeLookLastYaw = yaw;
            this.freeLookLastPitch = pitch;
            this.hasFreeLookLast = true;
         } else {
            float yawDelta = yaw - this.freeLookLastYaw;

            while (yawDelta > 180.0F) {
               yawDelta -= 360.0F;
            }

            while (yawDelta < -180.0F) {
               yawDelta += 360.0F;
            }

            float pitchDelta = pitch - this.freeLookLastPitch;
            if (yawDelta != 0.0F || pitchDelta != 0.0F) {
               float cameraYaw = this.freeLookYaw.getFloat(this.delegate) + yawDelta;
               float cameraPitch = Math.max(-90.0F, Math.min(90.0F, this.freeLookPitch.getFloat(this.delegate) + pitchDelta));
               this.freeLookYaw.setFloat(this.delegate, cameraYaw);
               this.freeLookPitch.setFloat(this.delegate, cameraPitch);
               this.freeLookLastYaw = yaw;
               this.freeLookLastPitch = pitch;
            }
         }
      } catch (Throwable var8) {
      }
   }

   private static boolean removePlaceholder(Module placeholder) {
      try {
         Field modulesField = ModuleManager.class.getDeclaredField("modules");
         modulesField.setAccessible(true);
         Object value = modulesField.get(ModuleManager.get());
         if (value instanceof List<?> list && list.remove(placeholder)) {
            return true;
         }
      } catch (Throwable var3) {
         System.err.println("[OctoClient] could not remove 67Client placeholder: " + var3);
      }

      return false;
   }

   private static boolean registerAdapter(SixSevenAdapter adapter) {
      try {
         ModuleManager.get().register(adapter);
         return true;
      } catch (Throwable var2) {
         System.err.println("[OctoClient] could not register 67Client module: " + var2);
         return false;
      }
   }

   private static void suppressInternal(List<?> modules) {
      for (Object module : modules) {
         try {
            String name = stringOf(call(module, "getName"));
            Object keybind = call(module, "getKeybind");
            if (keybind != null) {
               setSourceValue(keybind, Integer.valueOf(-1));
            }

            if ("HUD".equalsIgnoreCase(name)) {
               callWithBoolean(module, "setEnabled", false);
               Object settings = call(module, "getSettings");
               if (settings instanceof List<?> list) {
                  for (Object setting : list) {
                     if ("Notifications".equalsIgnoreCase(stringOf(call(setting, "getName")))) {
                        setSourceValue(setting, Boolean.FALSE);
                     }
                  }
               }
            } else if ("SpotifyHUD".equalsIgnoreCase(name)) {
               callWithBoolean(module, "setEnabled", false);
            }
         } catch (Throwable var6) {
         }
      }
   }

   private void mirror() {
      Object settings;
      try {
         settings = call(this.delegate, "getSettings");
      } catch (Throwable var3) {
         return;
      }

      if (settings instanceof List<?> list) {
         for (Object setting : list) {
            try {
               dev.octoclient.module.setting.Setting<?> wrapped = this.wrap(setting);
               if (wrapped != null) {
                  this.addSetting(wrapped);
               } else {
                  this.unsupportedSettings++;
               }
            } catch (Throwable var5) {
               this.unsupportedSettings++;
            }
         }
      }
   }

   private dev.octoclient.module.setting.Setting<?> wrap(Object source) throws Exception {
      String type = source.getClass().getSimpleName();
      String name = stringOf(call(source, "getName"));
      String description = stringOf(call(source, "getDescription"));
      if (name == null || name.isBlank()) {
         name = "Setting";
      }

      if (description == null) {
         description = "";
      }

      if ("KeybindSetting".equals(type)) {
         return null;
      }

      Ref ref = new Ref(source);
      return switch (type) {
         case "BooleanSetting" -> new Bool(name, description, ref);
         case "SliderSetting" -> new Num(
            name,
            description,
            ref,
            doubleOf(call(source, "getMin"), 0.0),
            doubleOf(call(source, "getMax"), 100.0),
            doubleOf(call(source, "getStep"), 1.0)
         );
         case "ModeSetting" -> {
            Object modesValue = call(source, "getModes");
            if (!(modesValue instanceof List<?> raw) || raw.isEmpty()) {
               yield null;
            }

            List<String> modes = new ArrayList<>();
            for (Object mode : raw) {
               if (mode != null) {
                  modes.add(mode.toString());
               }
            }

            if (modes.isEmpty()) {
               yield null;
            }

            yield new Mode(name, description, ref, modes);
         }
         case "ColorSetting" -> new Color(name, description, ref);
         case "StringSetting" -> {
            int maxLength = (int)doubleOf(call(source, "getMaxLength"), 256.0);
            yield new Text(name, description, ref, Math.max(1, maxLength));
         }
         default -> null;
      };
   }

   @Override
   public boolean isEnabled() {
      try {
         Object active = call(this.delegate, "isEnabled");
         return active instanceof Boolean bool && bool;
      } catch (Throwable var2) {
         return false;
      }
   }

   @Override
   public void setEnabled(boolean enabled) {
      try {
         if (enabled != this.isEnabled()) {
            callWithBoolean(this.delegate, "setEnabled", enabled);
            markDirty();
         }
      } catch (Throwable var3) {
         System.err.println("[OctoClient] could not toggle 67Client module " + this.getName() + ": " + var3);
      }
   }

   @Override
   public void toggle() {
      this.setEnabled(!this.isEnabled());
   }

   private static ModuleSection sectionFor(Object module) {
      String category = "MISC";
      try {
         Object cat = call(module, "getCategory");
         if (cat instanceof Enum<?> e) {
            category = e.name();
         }
      } catch (Throwable var3) {
      }

      return switch (category.toUpperCase(Locale.ROOT)) {
         case "COMBAT" -> ModuleSection.COMBAT;
         case "RENDER" -> ModuleSection.RENDER;
         case "VISUALS" -> ModuleSection.RENDER;
         default -> ModuleSection.WORLD;
      };
   }

   private static Item iconFor(Object module) {
      String category = "MISC";
      try {
         Object cat = call(module, "getCategory");
         if (cat instanceof Enum<?> e) {
            category = e.name();
         }
      } catch (Throwable var3) {
      }

      return switch (category.toUpperCase(Locale.ROOT)) {
         case "COMBAT" -> Items.NETHERITE_SWORD;
         case "RENDER", "VISUALS" -> Items.ENDER_EYE;
         case "CLIENT" -> Items.PAPER;
         default -> Items.GRASS_BLOCK;
      };
   }

   private static Object call(Object target, String methodName) throws Exception {
      return target.getClass().getMethod(methodName).invoke(target);
   }

   private static void callWithBoolean(Object target, String methodName, boolean value) throws Exception {
      target.getClass().getMethod(methodName, boolean.class).invoke(target, value);
   }

   private static void setSourceValue(Object setting, Object value) throws Exception {
      new Ref(setting).set(value);
   }

   private static String stringOf(Object value) {
      return value == null ? null : value.toString();
   }

   private static double doubleOf(Object value, double fallback) {
      return value instanceof Number number ? number.doubleValue() : fallback;
   }

   private static final class Ref {
      private final Object target;
      private final Method getter;
      private final Method setter;

      private Ref(Object target) throws Exception {
         this.target = target;
         this.getter = findNoArg(target.getClass(), "get");
         this.setter = findSetter(target.getClass());
      }

      private Object get() {
         try {
            return this.getter.invoke(this.target);
         } catch (Throwable var2) {
            return null;
         }
      }

      private void set(Object value) {
         try {
            this.setter.invoke(this.target, value);
         } catch (Throwable var3) {
         }
      }

      private static Method findNoArg(Class<?> type, String name) throws NoSuchMethodException {
         return type.getMethod(name);
      }

      private static Method findSetter(Class<?> type) throws NoSuchMethodException {
         Method fallback = null;
         for (Method method : type.getMethods()) {
            if (method.getName().equals("set") && method.getParameterCount() == 1) {
               if (method.getParameterTypes()[0] == Object.class) {
                  return method;
               }

               if (fallback == null) {
                  fallback = method;
               }
            }
         }

         if (fallback != null) {
            return fallback;
         }

         throw new NoSuchMethodException(type.getName() + ".set");
      }
   }

   private static final class Bool extends BooleanSetting {
      private final Ref source;

      private Bool(String name, String description, Ref source) {
         super(name, description, Boolean.TRUE.equals(source.get()));
         this.source = source;
      }

      @Override
      public Boolean getValue() {
         Object value = this.source.get();
         return value instanceof Boolean bool ? bool : false;
      }

      @Override
      public void setValue(Boolean value) {
         this.source.set(Boolean.TRUE.equals(value));
         markDirty();
      }
   }

   private static final class Num extends NumberSetting {
      private final Ref source;

      private Num(String name, String description, Ref source, double min, double max, double step) {
         super(name, description, number(source.get()), min, max, step <= 0.0 ? 1.0 : step);
         this.source = source;
      }

      @Override
      public Double getValue() {
         return number(this.source.get());
      }

      @Override
      public void setValue(Double value) {
         if (value != null) {
            this.source.set(value);
            markDirty();
         }
      }

      private static double number(Object value) {
         return value instanceof Number n ? n.doubleValue() : 0.0;
      }
   }

   private static final class Mode extends ModeSetting {
      private final Ref source;

      private Mode(String name, String description, Ref source, List<String> modes) {
         super(name, description, defaultValue(source, modes), modes);
         this.source = source;
      }

      private static String defaultValue(Ref source, List<String> modes) {
         Object value = source.get();
         return value instanceof String s && modes.contains(s) ? s : modes.get(0);
      }

      @Override
      public String getValue() {
         Object value = this.source.get();
         return value == null ? super.getValue() : value.toString();
      }

      @Override
      public void setValue(String value) {
         if (value != null) {
            this.source.set(value);
            markDirty();
         }
      }
   }

   private static final class Color extends ColorSetting {
      private final Ref source;

      private Color(String name, String description, Ref source) {
         super(name, description, color(source.get()));
         this.source = source;
      }

      @Override
      public Integer getValue() {
         Object value = this.source.get();
         return value instanceof Number n ? n.intValue() : 0;
      }

      @Override
      public void setValue(Integer value) {
         if (value != null) {
            this.source.set(value);
            markDirty();
         }
      }

      private static int color(Object value) {
         return value instanceof Number n ? n.intValue() : -1;
      }
   }

   private static final class Text extends TextSetting {
      private final Ref source;

      private Text(String name, String description, Ref source, int maxLength) {
         super(name, description, string(source.get()), maxLength);
         this.source = source;
      }

      @Override
      public String getValue() {
         Object value = this.source.get();
         return value == null ? "" : value.toString();
      }

      @Override
      public void setValue(String value) {
         this.source.set(value == null ? "" : value);
         markDirty();
      }

      private static String string(Object value) {
         return value == null ? "" : value.toString();
      }
   }
}
