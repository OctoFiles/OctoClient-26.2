package dev.octoclient.module.integration;

import de.joru.styles.JoruStylesClient;
import de.xjoru.jorumod.JoruModClient;
import de.xjoru.jorumod.config.JoruConfig;
import de.xjoru.jorumod.module.JoruModule;
import de.xjoru.jorumod.module.ModuleRegistry;
import de.xjoru.jorumod.module.ModuleRuntime;
import dev.octoclient.integration.oneconfig.OctoOneConfig;
import dev.octoclient.heriumui.JoruGuiScreen;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.Setting;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class JoruAdapter extends Module {
   private static final String TEXTURE_STUDIO = "texture_studio";
   private static final Map<String, String> PLACEHOLDERS = Map.ofEntries(
      Map.entry("Advent Calendar", "advent_calendar"),
      Map.entry("Calculator", "calculator"),
      Map.entry("Crosshair Customizer", "crosshair"),
      Map.entry("Dura Guard", "duraguard"),
      Map.entry("Kill Effects", "kill_effects"),
      Map.entry("Lootboxes", "lootboxes"),
      Map.entry("Minigames", "minigames"),
      Map.entry("Particle Studio", "particle_studio"),
      Map.entry("Sell Macro", "macro"),
      Map.entry("Stream Effects", "stream_effects"),
      Map.entry("TPA Requests", "tpa_gui")
   );
   /** Joru modules that have their own tool screen (editor, browser, ...). All other Joru modules open the custom Herium window. */
   private static final Set<String> JORU_TOOL_SCREENS = Set.of(
      "advent_calendar", "auctions", "browser", "calculator", "fight_preset", "giveaways",
      "invsee_counter", "kill_effects", "lootboxes", "mapart", "minigames", "particle_studio",
      "rename_studio", "rtp_tracker", "schematics", "skin_studio", "sky_studio", "sound_muffler",
      "texture_studio", "tpa_gui"
   );
   private final JoruModule delegate;
   private static boolean installed;
   private static boolean unavailable;
   private static boolean failureLogged;

   private JoruAdapter(JoruModule delegate, String name) {
      super(name, delegate.description() == null ? "" : delegate.description(), ModuleCategory.UTILITY, '•');
      this.delegate = delegate;
      this.withIconItem(iconFor(delegate));
      this.addSetting(
         new ActionSetting("Open Joru GUI", "Open this module in Joru's own screen", "Open GUI", this::openFeature)
      );
      JoruSettingsMirror.addTo(this, delegate.id());
   }

   public static boolean installed() {
      return installed;
   }

   public static boolean unavailable() {
      return unavailable;
   }

   public static int install() {
      if (installed) {
         return 0;
      } else {
         int added = 0;

         try {
            if (JoruModClient.config() == null) {
               return 0;
            }

            for (JoruModule module : ModuleRegistry.all()) {
               JoruAdapter adapter = new JoruAdapter(module, module.displayName());
               if (!ModuleManager.get().replaceWithExternal(adapter, true) && !ModuleManager.get().addExternalIfAbsent(adapter)) {
                  JoruAdapter disambiguated = new JoruAdapter(module, module.displayName() + " (Joru)");
                  if (ModuleManager.get().addExternalIfAbsent(disambiguated)) {
                     added++;
                  }
               } else {
                  added++;
               }
            }
         } catch (NoClassDefFoundError var6) {
            unavailable = true;
            logFailure(var6);
            return 0;
         } catch (Throwable var7) {
            logFailure(var7);
            return 0;
         }

         dropPlaceholders();
         installed = true;
         if (added > 0) {
            System.out.println("[OctoClient] Joru modules added: " + added);

            try {
               OctoOneConfig.requestRebuild();
            } catch (Throwable var5) {
            }
         }

         return added;
      }
   }

   private static void logFailure(Throwable t) {
      if (!failureLogged) {
         failureLogged = true;
         System.out.println("[OctoClient] Joru modules unavailable: " + t);
         t.printStackTrace();
      }
   }

   private static void dropPlaceholders() {
      for (Entry<String, String> entry : PLACEHOLDERS.entrySet()) {
         if (moduleFor(entry.getValue()) != null && ModuleManager.get().dropPlaceholder(entry.getKey())) {
            System.out.println("[OctoClient] dropped placeholder \"" + entry.getKey() + "\"; Joru's " + entry.getValue() + " is the real feature");
         }
      }
   }

   public String id() {
      return this.delegate.id();
   }

   public boolean hasSwitch() {
      return this.delegate.toggleable() || "texture_studio".equals(this.delegate.id());
   }

   void addMirrored(Setting<?> setting) {
      this.addSetting(setting);
   }

   public static Module moduleFor(String joruId) {
      if (joruId == null) {
         return null;
      } else {
         for (Module module : ModuleManager.get().getModules()) {
            if (module instanceof JoruAdapter adapter && joruId.equals(adapter.id())) {
               return module;
            }
         }

         return null;
      }
   }

   public static boolean hasSwitch(String joruId) {
      if (moduleFor(joruId) instanceof JoruAdapter adapter && adapter.hasSwitch()) {
         return true;
      }

      return false;
   }

   public static void openStudio(String joruId) {
      if (moduleFor(joruId) instanceof JoruAdapter adapter) {
         adapter.openFeature();
      }
   }

   public void openFeature() {
      Minecraft client = Minecraft.getInstance();
      client.execute(() -> {
         try {
            if (!JORU_TOOL_SCREENS.contains(this.delegate.id())) {
               client.setScreenAndShow(new JoruGuiScreen(client.gui.screen(), this));
               return;
            }

            ModuleRuntime.openModuleMenu(this.delegate.id(), client.gui.screen());
         } catch (Throwable var3) {
            System.out.println("[OctoClient] could not open Joru feature " + this.delegate.id() + ": " + var3);
         }
      });
   }

   @Override
   public boolean isEnabled() {
      try {
         if ("texture_studio".equals(this.delegate.id())) {
            JoruStylesClient styles = JoruStylesClient.INSTANCE;
            return styles != null && styles.enabled();
         } else {
            JoruConfig config = JoruModClient.config();
            return config != null && config.isEnabled(this.delegate);
         }
      } catch (Throwable var2) {
         return false;
      }
   }

   @Override
   public void setEnabled(boolean enabled) {
      try {
         if ("texture_studio".equals(this.delegate.id())) {
            JoruStylesClient styles = JoruStylesClient.INSTANCE;
            if (styles != null) {
               styles.setEnabled(enabled, () -> {
               });
            }

            return;
         }

         JoruConfig config = JoruModClient.config();
         if (config != null) {
            config.setEnabled(this.delegate, enabled);
         }
      } catch (Throwable var3) {
         System.out.println("[OctoClient] Joru toggle failed for " + this.delegate.id() + ": " + var3);
      }
   }

   @Override
   public void toggle() {
      if (!this.hasSwitch()) {
         this.openFeature();
      } else {
         this.setEnabled(!this.isEnabled());
      }
   }

   @Override
   public String statusLine() {
      if (!this.hasSwitch()) {
         return "Open";
      } else {
         return this.isEnabled() ? "Active" : "Idle";
      }
   }

   private static Item iconFor(JoruModule module) {
      String id = module.id() == null ? "" : module.id();

      return switch (id) {
         case "fight_preset", "totem_counter", "duraguard" -> Items.NETHERITE_SWORD;
         case "crosshair", "hit_color", "kill_effects", "stream_effects" -> Items.ENDER_EYE;
         case "particle_studio", "sky_studio" -> Items.GLOWSTONE_DUST;
         case "texture_studio", "skin_studio", "rename_studio" -> Items.PAINTING;
         case "macro", "mapart", "schematics" -> Items.REDSTONE;
         case "auctions", "giveaways", "lootboxes" -> Items.EMERALD;
         case "twitch_chat", "second_chat", "adblocker", "lyrics" -> Items.OAK_SIGN;
         case "calculator" -> Items.COMPARATOR;
         case "browser" -> Items.MAP;
         case "timer" -> Items.CLOCK;
         case "tooltips", "fake_check" -> Items.NAME_TAG;
         case "sound_muffler" -> Items.NOTE_BLOCK;
         case "tpa_gui" -> Items.ENDER_PEARL;
         case "rtp_tracker" -> Items.COMPASS;
         case "minigames", "advent_calendar" -> Items.CAKE;
         default -> {
            String category = module.category() == null ? "" : module.category().name().toLowerCase(Locale.ROOT);
            yield switch (category) {
               case "pvp" -> Items.NETHERITE_SWORD;
               case "streamer" -> Items.AMETHYST_SHARD;
               case "automation" -> Items.REDSTONE;
               case "community" -> Items.CAKE;
               default -> Items.BOOK;
            };
         }
      };
   }
}
