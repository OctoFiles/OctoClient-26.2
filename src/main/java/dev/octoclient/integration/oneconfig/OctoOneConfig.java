package dev.octoclient.integration.oneconfig;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.integration.JoruAdapter;
import dev.octoclient.module.secret.SecretTabUnlock;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.Setting;
import dev.octoclient.module.setting.TextSetting;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.polyfrost.compose.render.PolyColor;
import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.Dependencies;
import org.polyfrost.oneconfig.api.config.v1.MetaKeys;
import org.polyfrost.oneconfig.api.config.v1.Properties;
import org.polyfrost.oneconfig.api.config.v1.Property;
import org.polyfrost.oneconfig.api.config.v1.Tree;
import org.polyfrost.oneconfig.api.config.v1.Visualizer;
import org.polyfrost.oneconfig.api.config.v1.Config.Category;
import org.polyfrost.oneconfig.api.config.v1.Visualizer.ButtonVisualizer;
import org.polyfrost.oneconfig.api.config.v1.Visualizer.ColorVisualizer;
import org.polyfrost.oneconfig.api.config.v1.Visualizer.DropdownVisualizer;
import org.polyfrost.oneconfig.api.config.v1.Visualizer.KeybindVisualizer;
import org.polyfrost.oneconfig.api.config.v1.Visualizer.SliderVisualizer;
import org.polyfrost.oneconfig.api.config.v1.Visualizer.SwitchVisualizer;
import org.polyfrost.oneconfig.api.config.v1.Visualizer.TextVisualizer;
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind;

public final class OctoOneConfig extends Config {
   public static final String CONFIG_ID = "octoclient";
   public static final String COSMETICS_CATEGORY = "Cosmetics";
   private static final String ENABLED_ID = "enabled";
   private static final String FAVORITE_ID = "favorite";
   private static boolean rebuildPending;
   private static final String DEFAULT_SUBCATEGORY = "Modules";
   private static OctoOneConfig instance;
   private static boolean rebuilding;
   private final List<Runnable> valueTasks = new ArrayList<>();
   private final List<Runnable> callbackTasks = new ArrayList<>();
   private final Map<String, Property<Boolean>> moduleToggles = new HashMap<>();
   private final Set<String> usedIds = new HashSet<>();
   private final Map<String, Integer> idCounters = new HashMap<>();
   private final Map<String, Tree> moduleGroups = new HashMap<>();
   private static final Set<String> EXPANDED_MODULES = ConcurrentHashMap.newKeySet();
   private static final List<String> EXTRA_ALIASES = List.of(
      "octo", "octoclient", "hud", "modules", "client", "dashboard", "fullbright", "gamma", "bright", "night vision", "esp", "cheat"
   );

   public OctoOneConfig() {
      super("octoclient", "OctoClient", Category.OTHER);
      instance = this;

      for (Module module : ModuleManager.get().getModules()) {
         module.addOnToggle(m -> syncModule(m.getName(), m.isEnabled()));
      }
   }

   private void refreshTree() {
      if (this.tree != null) {
         this.tree = null;
         rebuilding = true;

         try {
            this.initialize(false);
         } finally {
            rebuilding = false;
         }
      }
   }

   protected Tree makeTree() {
      this.valueTasks.clear();
      this.callbackTasks.clear();
      this.moduleToggles.clear();
      this.moduleGroups.clear();
      this.usedIds.clear();
      this.idCounters.clear();
      Tree root = new Tree(this.id, this.title, "OctoClient modules and settings", null);
      root.addMetadata("mod_card_description", "Dark & sleek utility client modules and settings.");
      root.addMetadata("aliases", searchAliases());
      root.addMetadata("oc_no_mc_mirror", true);

      for (Module module : orderedModules()) {
         if (module.getCategory() != ModuleCategory.SECRET || SecretTabUnlock.isUnlocked()) {
            this.addModule(root, module);
         }
      }

      return root;
   }

   private static List<Module> orderedModules() {
      List<Module> ordered = new ArrayList<>(ModuleManager.get().getModules());
      ordered.sort(Comparator.comparingInt(module -> MenuOrder.rank(module.getName())));
      return ordered;
   }

   public static Tree moduleTree(String moduleName) {
      OctoOneConfig config = instance;
      return config == null ? null : config.moduleGroups.get(moduleName);
   }

   static void rebuild() {
      OctoOneConfig config = instance;
      if (config != null) {
         try {
            config.refreshTree();
         } catch (Throwable var2) {
            System.err.println("[OctoClient] could not rebuild the OneConfig menu: " + var2);
         }
      }
   }

   protected void onInitialized(Tree tree) {
      super.onInitialized(tree);

      for (Runnable task : this.valueTasks) {
         task.run();
      }

      for (Runnable task : this.callbackTasks) {
         task.run();
      }

      this.save();
   }

   public static void syncFromClient() {
      OctoOneConfig config = instance;
      if (config != null) {
         for (Runnable task : config.valueTasks) {
            task.run();
         }
      }
   }

   public static void requestRebuild() {
      rebuildPending = true;
   }

   public static void applyPendingRebuild() {
      if (!rebuildPending) {
         return;
      }
      net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
      if (mc.gui.screen() == null || !org.polyfrost.oneconfig.api.ui.v1.OneConfigUI.isOneConfigScreen(mc.gui.screen())) {
         return;
      }
      rebuildPending = false;
      rebuild();
   }

   private static void syncModule(String moduleName, boolean enabled) {
      OctoOneConfig config = instance;
      if (config != null) {
         Property<Boolean> property = config.moduleToggles.get(moduleName);
         if (property != null && !Objects.equals(property.get(), enabled)) {
            property.set(enabled);
         }
      }
   }

   private void addModule(Tree root, Module module) {
      Tree group = new Tree(this.uniqueId("module." + module.getCategory().id + "." + module.getName()), module.getName(), module.getDescription(), null);
      group.addMetadata(MetaKeys.CATEGORY.getName(), module.getCategory().title);
      group.addMetadata(MetaKeys.SUBCATEGORY.getName(), subcategory(module));
      this.moduleGroups.put(module.getName(), group);
      if (!EXPANDED_MODULES.contains(module.getName())) {
         group.addMetadata(MetaKeys.COLLAPSED.getName(), Boolean.TRUE);
      }

      Property<Boolean> toggle = this.option(
         group,
         "enabled",
         module.getName(),
         module.getDescription(),
         Boolean.class,
         module.isEnabled(),
         module.isEnabled(),
         null,
         module::setEnabled,
         module::isEnabled
      );
      group.addMetadata("enableToggle", toggle);
      this.moduleToggles.put(module.getName(), toggle);
      toggle.addMetadata("octoclient.module", module.getName());
      if (!(module instanceof JoruAdapter) && !"Sky Lyrics".equals(module.getName())) {
         Dependencies.disableAllUnless(group, "enabled");
      }

      this.option(group, "favorite", "Favorite", "Show a star on this module's row", Boolean.class, module.isFavorited(), Boolean.FALSE, null, next -> {
         if (next != null && next != module.isFavorited()) {
            module.setFavorited(next);
            saved();
            requestRebuild();
         }
      }, module::isFavorited);
      int index = 0;

      for (Setting<?> setting : module.getConfigSettings()) {
         if (setting == module.toggleKeySetting()) {
            index++;
         } else {
            this.addSetting(group, setting, index++);
         }
      }

      this.addKeybind(group, module);
      if (!module.getConfigSettings().contains(module.resetAction())) {
         this.addButton(group, module.resetAction(), this.uniqueId("setting." + index + ".reset"));
      }

      root.put(group);
   }

   private static String subcategory(Module module) {
      return module.getCategory() == ModuleCategory.SECRET && module.getSection() != null ? module.getSection().label : "Modules";
   }

   private void addSetting(Tree group, Setting<?> setting, int index) {
      String optionId = this.uniqueId("setting." + index + "." + setting.getName());
      String name = setting.getName();
      String description = setting.getDescription();
      if (setting instanceof BooleanSetting value) {
         this.option(
            group,
            optionId,
            name,
            description,
            Boolean.class,
            value.getValue(),
            value.getDefaultValue(),
            SwitchVisualizer.class,
            value::setValue,
            value::getValue
         );
      } else if (setting instanceof NumberSetting value) {
         Property<Double> property = this.option(
            group,
            optionId,
            name,
            description,
            Double.class,
            snapped(value, value.getValue()),
            snapped(value, value.getDefaultValue()),
            SliderVisualizer.class,
            next -> {
               if (next != null) {
                  value.setRaw(next);
                  saved();
               }
            },
            () -> snapped(value, value.getValue())
         );
         property.addMetadata(MetaKeys.MIN.getName(), value.getMin());
         property.addMetadata(MetaKeys.MAX.getName(), value.getMax());
         if (value.getStep() > 0.0) {
            property.addMetadata(MetaKeys.STEP.getName(), value.getStep());
         }
      } else if (setting instanceof ModeSetting value) {
         List<String> options = value.getOptions();
         Property<Integer> property = this.option(
            group,
            optionId,
            name,
            description,
            Integer.class,
            modeIndex(options, value.getValue()),
            modeIndex(options, value.getDefaultValue()),
            DropdownVisualizer.class,
            next -> {
               if (next != null && next >= 0 && next < options.size()) {
                  value.select(options.get(next));
                  saved();
               }
            },
            () -> modeIndex(options, value.getValue())
         );
         property.addMetadata(MetaKeys.OPTIONS.getName(), new ArrayList<>(options));
      } else if (setting instanceof ColorSetting value) {
         this.option(
            group,
            optionId,
            name,
            description,
            PolyColor.class,
            polyColor(value.getValue()),
            polyColor(value.getDefaultValue()),
            ColorVisualizer.class,
            next -> {
               if (next != null) {
                  value.setValue(Integer.valueOf(next.getRawArgb()));
                  saved();
               }
            },
            () -> polyColor(value.getValue())
         );
      } else if (setting instanceof TextSetting value) {
         Property<String> property = this.option(
            group, optionId, name, description, String.class, value.getValue(), value.getDefaultValue(), TextVisualizer.class, next -> {
               value.setValue(next);
               saved();
            }, value::getValue
         );
         property.addMetadata("placeholder", "Enter text");
         property.addMetadata("multiline", false);
         property.addMetadata("regex", "^.{0," + value.getMaxLength() + "}$");
      } else if (setting instanceof KeybindSetting value) {
         this.addKeybindOption(group, optionId, name, description, value);
      } else {
         if (setting instanceof ActionSetting value) {
            this.addButton(group, value, optionId);
         }
      }
   }

   private void addKeybind(Tree group, Module module) {
      this.addKeybindOption(group, this.uniqueId("hotkey." + module.getName()), "Hotkey", "Press this key to toggle the module", module.toggleKeySetting());
   }

   private void addKeybindOption(Tree group, String optionId, String title, String description, KeybindSetting setting) {
      OneConfigKeybind bind = newKeybind(setting.getKeyCode());
      Property<OneConfigKeybind> property = Properties.simple(optionId, title, description, bind, OneConfigKeybind.class);
      property.addMetadata("oc_no_mc_mirror", true);
      property.addMetadata(MetaKeys.VISUALIZER.getName(), KeybindVisualizer.class);
      property.addMetadata("default", newKeybind(setting.getDefaultValue()));
      group.put(property);
      this.valueTasks.add(() -> property.setAsSilently(newKeybind(setting.getKeyCode())));
      this.callbackTasks.add(() -> property.addCallback(next -> {
            if (next == null) {
               return false;
            } else {
               int[] codes = next.getKeyCodes();
               int key = codes != null && codes.length != 0 ? codes[0] : 0;
               if (key != setting.getKeyCode()) {
                  setting.setValue(Integer.valueOf(key));
                  saved();
               }

               return false;
            }
         }));
   }

   private static OneConfigKeybind newKeybind(int keyCode) {
      OneConfigKeybind bind = new OneConfigKeybind(keyCode == 0 ? null : new int[]{keyCode}, null, (byte)0, 0L, pressed -> Boolean.FALSE);
      bind.setMirrorToVanilla(false);
      return bind;
   }

   private static List<String> searchAliases() {
      List<String> aliases = new ArrayList<>(EXTRA_ALIASES);

      for (Module module : ModuleManager.get().getModules()) {
         if (!aliases.contains(module.getName())) {
            aliases.add(module.getName());
         }

         if (!aliases.contains(module.getCategory().title)) {
            aliases.add(module.getCategory().title);
         }
      }

      return aliases;
   }

   static void setModuleCollapsed(String moduleName, boolean collapsed) {
      if (collapsed) {
         EXPANDED_MODULES.remove(moduleName);
      } else {
         EXPANDED_MODULES.add(moduleName);
      }

      OctoOneConfig config = instance;
      Tree group = config == null ? null : config.moduleGroups.get(moduleName);
      if (group != null) {
         if (collapsed) {
            group.addMetadata(MetaKeys.COLLAPSED.getName(), Boolean.TRUE);
         } else {
            group.removeMetadata(MetaKeys.COLLAPSED.getName());
         }
      }
   }

   static boolean isModuleCollapsed(String moduleName) {
      return !EXPANDED_MODULES.contains(moduleName);
   }

   private void addButton(Tree group, ActionSetting setting, String optionId) {
      Property<Void> property = Properties.dummy(optionId, setting.getName(), setting.getDescription());
      property.addMetadata("oc_no_mc_mirror", true);
      property.addMetadata(MetaKeys.VISUALIZER.getName(), ButtonVisualizer.class);
      property.addMetadata("text", setting.getValue());
      property.addMetadata("runnable", (Runnable)() -> {
         setting.activate();
         saved();
      });
      group.put(property);
   }

   private <T> Property<T> option(
      Tree group,
      String id,
      String title,
      String description,
      Class<T> type,
      T value,
      T defaultValue,
      Class<? extends Visualizer> visualizer,
      Consumer<T> writer,
      Supplier<T> current
   ) {
      Property<T> property = Properties.simple(id, title, description, value, type);
      if (defaultValue != null) {
         property.addMetadata("default", defaultValue);
      }

      property.addMetadata("oc_no_mc_mirror", true);
      if (visualizer != null) {
         property.addMetadata(MetaKeys.VISUALIZER.getName(), visualizer);
      }

      group.put(property);
      this.valueTasks.add(() -> property.setAsSilently(current.get()));
      this.callbackTasks.add(() -> property.addCallback(next -> {
            writer.accept((T)next);
            saved();
            return false;
         }));
      return property;
   }

   private static void saved() {
      if (!rebuilding) {
         try {
            ConfigManager.save();
         } catch (Throwable var2) {
            System.err.println("[OctoClient] could not save the OneConfig values: " + var2);
         }

         try {
            OctoConfigTheme.refresh();
         } catch (Throwable var1) {
            System.err.println("[OctoClient] could not refresh the OneConfig theme: " + var1);
         }
      }
   }

   private String uniqueId(String base) {
      String clean = slug(base);
      int suffix = Math.max(1, this.idCounters.getOrDefault(clean, 1));
      String candidate = suffix == 1 ? clean : clean + "." + suffix;

      while (!this.usedIds.add(candidate)) {
         suffix++;
         candidate = clean + "." + suffix;
      }

      this.idCounters.put(clean, suffix + 1);
      return candidate;
   }

   private static String slug(String value) {
      String slug = value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
      return slug.isEmpty() ? "item" : slug;
   }

   private static double snapped(NumberSetting setting, double value) {
      double snapped = Math.max(setting.getMin(), Math.min(setting.getMax(), value));
      if (setting.getStep() > 0.0) {
         snapped = setting.getMin() + (double)Math.round((snapped - setting.getMin()) / setting.getStep()) * setting.getStep();
      }

      return Math.max(setting.getMin(), Math.min(setting.getMax(), snapped));
   }

   private static int modeIndex(List<String> options, String value) {
      int index = options.indexOf(value);
      return index < 0 ? 0 : index;
   }

   private static PolyColor polyColor(int packedArgb) {
      return new PolyColor(packedArgb, false, 1.0F);
   }
}
