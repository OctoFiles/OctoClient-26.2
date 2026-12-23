package dev.octoclient.module;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.Setting;
import dev.octoclient.module.settings.ClientSettings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public abstract class Module {
   private final String name;
   private final String description;
   private ModuleCategory category;
   private final List<Setting<?>> settings = new ArrayList<>();
   private boolean enabled;
   private boolean favorited;
   private ModuleSection section;
   private final List<String> requiredItems = new ArrayList<>();
   private Consumer<Module> onToggle = m -> {
   };
   private final List<Consumer<Module>> toggleListeners = new ArrayList<>();
   private final NumberSetting roundness = new NumberSetting("Corner Radius", "How round this module is", 10.0, 0.0, 24.0, 1.0);
   private final KeybindSetting toggleKey = new KeybindSetting("Toggle Key", "Press this key to toggle the module", 0);
   private final KeybindSetting holdKey = new KeybindSetting("Hold Key", "Module is on only while this key is held", 0);
   private boolean holdKeyWasDown;
   private boolean holdEnabled;
   private final BooleanSetting moduleBackground = new BooleanSetting(
      "Module Background", "Show the card background for this module only", true
   );
   private final ModeSetting cardStyle = new ModeSetting(
      "Card Style",
      "Card look for this module only; the OneConfig themes match the RightShift menu",
      "Default",
      Stream.concat(Stream.of("Default"), ClientSettings.CARD_STYLES.stream()).toList()
   );
   private final ColorSetting accentColor = new ColorSetting("Color", "Accent color for this module", -4907020);
   private boolean toggleKeyWasDown;
   private final ActionSetting resetAction = new ActionSetting("Reset", "Restore every setting of this module to its default", "Reset", this::resetToDefaults);
   private final char icon;
   private Item iconItem;
   private ItemStack iconStack;

   protected Module(String name, String description, ModuleCategory category, char icon) {
      this.name = name;
      this.description = description;
      this.category = category;
      this.icon = icon;
      this.addSetting(this.roundness);
      this.addSetting(this.toggleKey);
      this.addSetting(this.holdKey);
      this.addSetting(this.cardStyle);
      this.addSetting(this.moduleBackground);
      this.addSetting(this.accentColor);
   }

   protected Module(String name, String description, char icon) {
      this.name = name;
      this.description = description;
      this.category = null;
      this.icon = icon;
      this.addSetting(this.roundness);
      this.addSetting(this.toggleKey);
      this.addSetting(this.holdKey);
      this.addSetting(this.cardStyle);
      this.addSetting(this.moduleBackground);
      this.addSetting(this.accentColor);
   }

   public BooleanSetting moduleBackgroundSetting() {
      return this.moduleBackground;
   }

   public void setModuleBackground(boolean on) {
      this.moduleBackground.setValue(Boolean.valueOf(on));
   }

   /** True if this module draws its own card background. */
   public boolean cardBackgroundEnabled() {
      return this.moduleBackground.isEnabled();
   }

   public ColorSetting colorSetting() {
      return this.accentColor;
   }

   public int color() {
      Integer value = this.accentColor.getValue();
      return value == null ? -4907020 : value;
   }

   public void applyAccentColor(int argb) {
      this.accentColor.setValue(Integer.valueOf(argb));
   }

   public KeybindSetting holdKey() {
      return this.holdKey;
   }

   private static ModuleCategory categoryFor(Class<?> clazz) {
      String pkg = clazz.getPackageName();
      if (pkg.endsWith(".hud")) {
         return ModuleCategory.HUD;
      } else if (pkg.endsWith(".render")) {
         return ModuleCategory.RENDER;
      } else if (pkg.endsWith(".cosmetics")) {
         return ModuleCategory.COSMETICS;
      } else if (pkg.endsWith(".utility")) {
         return ModuleCategory.UTILITY;
      } else {
         return pkg.endsWith(".secret") ? ModuleCategory.SECRET : ModuleCategory.SETTINGS;
      }
   }

   public String getName() {
      return this.name;
   }

   public String getDescription() {
      return this.description;
   }

   public ModuleCategory getCategory() {
      if (this.category == null) {
         this.category = categoryFor(this.getClass());
      }

      return this.category;
   }

   public char getIcon() {
      return this.icon;
   }

   public ItemStack getIconItem() {
      if (this.iconStack == null && this.iconItem != null) {
         try {
            this.iconStack = new ItemStack(this.iconItem);
         } catch (Exception var2) {
            return ItemStack.EMPTY;
         }
      }

      return this.iconStack == null ? ItemStack.EMPTY : this.iconStack;
   }

   protected Module withIconItem(Item item) {
      this.iconItem = item;
      return this;
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public ModuleSection getSection() {
      return this.section;
   }

   public Module withSection(ModuleSection section) {
      this.section = section;
      return this;
   }

   protected Module requiresItem(String registryPath) {
      this.requiredItems.add(registryPath);
      return this;
   }

   public boolean isAvailable() {
      for (String path : this.requiredItems) {
         Identifier id = path.contains(":") ? Identifier.parse(path) : Identifier.withDefaultNamespace(path);
         if (!BuiltInRegistries.ITEM.containsKey(id)) {
            return false;
         }
      }

      return true;
   }

   public String statusLine() {
      if (!this.isAvailable()) {
         return "Unsupported on this version";
      } else {
         return this.enabled ? "Active" : "Idle";
      }
   }

   public boolean isFavorited() {
      return this.favorited;
   }

   public NumberSetting roundness() {
      return this.roundness;
   }

   public KeybindSetting toggleKeySetting() {
      return this.toggleKey;
   }

   public void setCardStyle(String style) {
      this.cardStyle.select(style);
   }

   public String effectiveCardStyle() {
      if (ClientSettings.matchMenuStyle()) {
         return ClientSettings.dashboardStyle();
      } else {
         String own = this.cardStyle.getValue();
         return own != null && !own.equals("Default") ? own : ClientSettings.moduleStyle();
      }
   }

   public ActionSetting resetAction() {
      return this.resetAction;
   }

   public void resetToDefaults() {
      for (Setting<?> setting : this.settings) {
         setting.reset();
      }

      ConfigManager.save();
   }

   public void pollToggleKey(Minecraft client, boolean allowToggle) {
      int key = this.toggleKey.getKeyCode();
      if (key == 0) {
         this.toggleKeyWasDown = false;
      } else {
         boolean down = InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key);
         if (down && !this.toggleKeyWasDown && allowToggle) {
            this.holdEnabled = false;
            this.toggle();
         }

         this.toggleKeyWasDown = down;
      }

      int hold = this.holdKey.getKeyCode();
      if (hold == 0) {
         this.holdKeyWasDown = false;
      } else {
         boolean down = InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), hold);
         if (down && !this.holdKeyWasDown && allowToggle) {
            this.holdKeyWasDown = true;
            if (!this.enabled) {
               this.toggle();
               this.holdEnabled = true;
            }
         } else if (!down && this.holdKeyWasDown) {
            this.holdKeyWasDown = false;
            if (this.holdEnabled) {
               this.holdEnabled = false;
               if (this.enabled) {
                  this.toggle();
               }
            }
         }
      }
   }

   public int cornerRadiusPx() {
      return ClientSettings.modulesSquare() ? 0 : this.roundness.getInt();
   }

   public void setFavorited(boolean favorited) {
      this.favorited = favorited;
   }

   public List<Setting<?>> getSettings() {
      return Collections.unmodifiableList(this.settings);
   }

   public List<Setting<?>> getConfigSettings() {
      return this.getSettings();
   }

   public void setOnToggle(Consumer<Module> onToggle) {
      this.onToggle = onToggle;
   }

   public void addOnToggle(Consumer<Module> listener) {
      this.toggleListeners.add(listener);
   }

   public void toggle() {
      this.setEnabled(!this.enabled);
   }

   public void setEnabled(boolean enabled) {
      if (this.enabled != enabled) {
         if (!enabled || this.isAvailable()) {
            this.enabled = enabled;
            if (enabled) {
               this.onEnable();
            } else {
               this.onDisable();
            }

            this.onToggle.accept(this);

            for (Consumer<Module> listener : new ArrayList<>(this.toggleListeners)) {
               listener.accept(this);
            }
         }
      }
   }

   protected void addSetting(Setting<?> setting) {
      this.settings.add(setting);
   }

   protected void removeSetting(Setting<?> setting) {
      this.settings.remove(setting);
   }

   public <T extends Setting<?>> T setting(String name, Class<T> type) {
      for (Setting<?> setting : this.settings) {
         if (setting.getName().equals(name)) {
            return type.cast(setting);
         }
      }

      throw new IllegalStateException("Module " + this.name + " has no setting named " + name);
   }

   protected void onEnable() {
   }

   protected void onDisable() {
   }

   public interface Tickable {
      void onTick(Minecraft var1);
   }

   public interface WorldRenderable {
      void onRenderWorld(Minecraft var1);
   }
}
