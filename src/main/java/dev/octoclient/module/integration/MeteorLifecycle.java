package dev.octoclient.module.integration;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.integration.oneconfig.OctoOneConfig;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.ModuleSection;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.Systems;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.Items;

/**
 * Loads the bundled Meteor Client (plus Glazed and Rejects) when the RShift menu opens.
 * Enabled modules stay active after the menu closes; Meteor's HUD stays menu-only.
 */
public final class MeteorLifecycle {
   private static final List<String> REJECTS_SHARED_WITH_GLAZED = List.of(
      "anticope.rejects.modules.AimAssist", "anticope.rejects.modules.SkeletonESP"
   );
   private static final String SNAPSHOT_DIR = ".octoclient-save";
   private static boolean hooksRegistered;
   private static boolean freshInstall;
   private static boolean bootParked;
   private static boolean loaded;
   private static boolean adaptersInstalled;
   private static boolean hudSuppressed;
   private static boolean errorLogged;
   private static boolean closing;
   private static boolean closedSaved;
   private static int adapterCount;

   private MeteorLifecycle() {
   }

   public static void install() {
      if (hooksRegistered) {
         return;
      }

      hooksRegistered = true;

      try {
         ClientLifecycleEvents.CLIENT_STOPPING.register(client -> saveAll());
      } catch (Throwable var1) {
         System.err.println("[OctoClient] could not register the Meteor stop hook: " + var1);
      }

      System.out.println("[OctoClient] Meteor lifecycle armed: loads when the RShift menu opens, enabled modules stay active");
   }

   public static boolean isLoaded() {
      return loaded;
   }

   /** Marks this start as a fresh install without any saved config. */
   public static void markFreshInstall() {
      freshInstall = true;
   }

   public static void loadForMenuOpen() {
      closing = false;
      if (!isReady()) {
         System.out.println("[OctoClient] Meteor is not ready yet; loading on the next tick");
         return;
      }

      if (!bootParked) {
         parkOnStartup();
      }

      if (!loaded) {
         load();
      }
   }

   public static void tick(net.minecraft.client.Minecraft client, boolean secretTabOpen) {
      if (!isReady()) {
         return;
      }

      if (!bootParked) {
         parkOnStartup();
      }

      if (secretTabOpen) {
         closing = false;
         closedSaved = false;
         if (!loaded) {
            load();
         }

         if (loaded) {
            restoreHud();
         }
      } else {
         closing = false;
         if (loaded && !closedSaved) {
            unload();
         }
      }
   }

   /**
    * Saves every config (Meteor, Glazed, Rejects, OctoClient and Purxiy) when the RShift
    * menu closes. Enabled Meteor modules keep running outside the menu.
    */
   public static void saveAndUnload() {
      closing = true;
      if (loaded) {
         unload();
      } else {
         try {
            ConfigManager.save();
         } catch (Throwable var1) {
            logError("OctoClient save on menu close failed", var1);
         }

         savePurxiyConfig();
      }
   }

   private static boolean isReady() {
      try {
         return MeteorClient.INSTANCE != null
            && Systems.get(Modules.class) != null
            && Systems.get(Config.class) != null
            && Systems.get(Hud.class) != null;
      } catch (Throwable var1) {
         return false;
      }
   }

   private static void parkOnStartup() {
      bootParked = true;

      try {
         boolean fresh = freshInstall || !hasSnapshot();

         // Restore the last saved Meteor state in case Meteor auto-saved a parked state at shutdown.
         if (!fresh) {
            restoreSnapshot();
            Systems.load();
         }

         Modules meteor = Modules.get();
         if (fresh) {
            // Fresh install: no Meteor module and no HUD on by default.
            disableActive(meteor);
            suppressHud();
            Systems.save();
            snapshotConfigs();
         } else {
            // Snapshot keeps the enabled modules so the next menu open restores them,
            // but stop them now: nothing from Meteor may run until the ??? tab opens.
            suppressHud();
            Systems.save();
            snapshotConfigs();
            disableActive(meteor);
         }

         hideMeteorTitleCredits();
         disablePurxiyModulesOnFresh();
         // Install the Meteor adapters here so opening the RShift menu later does not freeze the game.
         if (!adaptersInstalled) {
            installAdapters();
         }

         int total = meteor == null ? 0 : meteor.getAll().size();
         int glazed = 0;
         int rejects = 0;
         if (meteor != null) {
            for (meteordevelopment.meteorclient.systems.modules.Module module : meteor.getAll()) {
               if (isGlazed(module)) {
                  glazed++;
               } else if (isRejects(module)) {
                  rejects++;
               }
            }
         }

         System.out
            .println(
               "[OctoClient] Meteor unloaded at startup: configs saved ("
                  + total
                  + " modules: "
                  + (total - glazed - rejects)
                  + " Meteor, "
                  + glazed
                  + " Glazed, "
                  + rejects
                  + " Rejects); waiting for the RShift menu"
            );
      } catch (Throwable var6) {
         logError("startup park failed", var6);
      }
   }

   private static void load() {
      if (loaded) {
         return;
      }

      try {
         if (hasSnapshot()) {
            restoreSnapshot();
            Systems.load();
         }

         hideMeteorTitleCredits();
         restoreHud();
         if (!adaptersInstalled) {
            installAdapters();
         }

         Modules meteor = Modules.get();
         int total = meteor == null ? 0 : meteor.getAll().size();
         int active = meteor == null ? 0 : meteor.getActive().size();
         loaded = true;
         closedSaved = false;
         System.out
            .println(
               "[OctoClient] Meteor loaded: "
                  + total
                  + " modules ("
                  + adapterCount
                  + " adapters in the ??? tab), active="
                  + active
                  + "; configs loaded"
            );
      } catch (Throwable var4) {
         logError("Meteor load failed", var4);
      }
   }

   private static void unload() {
      if (!loaded) {
         return;
      }

      try {
         Modules meteor = Modules.get();
         int active = meteor == null ? 0 : meteor.getActive().size();
         suppressHud();
         Systems.save();
         snapshotConfigs();
         if (meteor != null) {
            meteor.disableAll();
         }

         loaded = false;
         closedSaved = true;
         hideMeteorTitleCredits();
         ConfigManager.save();
         savePurxiyConfig();
         System.out
            .println(
               "[OctoClient] Meteor unloaded: ??? tab closed, " + active + " active modules stopped (state kept for the next open)"
            );
      } catch (Throwable var4) {
         logError("Meteor unload failed", var4);
      }
   }

   private static void disableActive(Modules meteor) {
      if (meteor == null) {
         return;
      }

      try {
         meteor.disableAll();
      } catch (Throwable var2) {
         logError("disableAll failed", var2);
      }
   }

   private static void suppressHud() {
      try {
         Hud hud = Hud.get();
         if (hud != null && hud.active) {
            hudSuppressed = true;
            hud.active = false;
         }
      } catch (Throwable var1) {
      }
   }

   private static void restoreHud() {
      if (hudSuppressed) {
         hudSuppressed = false;

         try {
            Hud hud = Hud.get();
            if (hud != null) {
               hud.active = true;
            }
         } catch (Throwable var1) {
         }
      }
   }

   private static void hideMeteorTitleCredits() {
      try {
         Config config = Config.get();
         if (config != null && config.titleScreenCredits != null) {
            config.titleScreenCredits.set(false);
         }
      } catch (Throwable var1) {
      }
   }

   private static void installAdapters() {
      adaptersInstalled = true;
      Modules meteor = Modules.get();
      if (meteor == null) {
         return;
      }

      List<meteordevelopment.meteorclient.systems.modules.Module> all = new ArrayList<>(meteor.getAll());
      int glazed = 0;
      int rejects = 0;
      int core = 0;
      int skipped = 0;

      for (meteordevelopment.meteorclient.systems.modules.Module module : all) {
         if (module != null && module.name != null && isGlazed(module) && !hasAdapterFor(module)) {
            if (addAdapter(module, ModuleSection.GLAZED, Items.AMETHYST_SHARD, null)) {
               glazed++;
            } else {
               skipped++;
            }
         }
      }

      for (meteordevelopment.meteorclient.systems.modules.Module module : all) {
         if (module != null && module.name != null && isRejects(module) && !hasAdapterFor(module)) {
            if (addAdapter(module, ModuleSection.REJECTS, MeteorAdapter.iconFor(module), null)) {
               rejects++;
            } else {
               skipped++;
            }
         }
      }

      for (String className : REJECTS_SHARED_WITH_GLAZED) {
         if (!hasAdapterFor(className)) {
            try {
               Object instance = Class.forName(className).getConstructor().newInstance();
               if (instance instanceof meteordevelopment.meteorclient.systems.modules.Module module
                  && module.title != null
                  && !hasAdapterFor(module)) {
                  if (addAdapter(module, ModuleSection.REJECTS, MeteorAdapter.iconFor(module), module.title + " (Rejects)")) {
                     rejects++;
                  } else {
                     skipped++;
                  }
               }
            } catch (Throwable var12) {
            }
         }
      }

      for (meteordevelopment.meteorclient.systems.modules.Module module : all) {
         if (module != null && module.name != null && !isGlazed(module) && !isRejects(module) && !hasAdapterFor(module)) {
            if (addAdapter(module, MeteorAdapter.sectionFor(module), MeteorAdapter.iconFor(module), null)) {
               core++;
            } else {
               skipped++;
            }
         }
      }

      adapterCount = glazed + rejects + core;
      System.out
         .println(
            "[OctoClient] Meteor adapters: "
               + adapterCount
               + " added ("
               + glazed
               + " Glazed, "
               + rejects
               + " Rejects, "
               + core
               + " Meteor), "
               + skipped
               + " skipped"
         );
      try {
         JoruAdapter.install();
      } catch (Throwable varJoru) {
      }
      try {
         dev.octoclient.heriumui.HeriumModules.invalidate();
      } catch (Throwable varHerium) {
      }
      try {
         Class.forName("dev.purxiy.gui.menu.OctoBridge").getMethod("rescan").invoke(null);
      } catch (Throwable var13) {
      }

      OctoOneConfig.requestRebuild();
   }

   private static boolean addAdapter(
      meteordevelopment.meteorclient.systems.modules.Module module,
      ModuleSection section,
      net.minecraft.world.item.Item icon,
      String customName
   ) {
      ModuleManager manager = ModuleManager.get();
      String baseName = module.title == null || module.title.isBlank() ? module.name : module.title;

      try {
         if (customName != null) {
            dev.octoclient.module.Module adapter = new MeteorAdapter(module, section, icon, customName);
            return manager.replaceWithExternal(adapter, false) || manager.addExternalIfAbsent(adapter);
         }

         dev.octoclient.module.Module adapter = new MeteorAdapter(module, section, icon, baseName);
         if (manager.replaceWithExternal(adapter, false) || manager.addExternalIfAbsent(adapter)) {
            return true;
         }

         // A different module already owns this title; keep the external one reachable under a suffix.
         if (module.title != null && !hasAdapterFor(module)) {
            String suffix = isRejects(module) ? " (Rejects)" : isGlazed(module) ? " (Glazed)" : " (Meteor)";
            dev.octoclient.module.Module renamed = new MeteorAdapter(module, section, icon, baseName + suffix);
            return manager.addExternalIfAbsent(renamed);
         }
      } catch (Throwable var7) {
         System.err.println("[OctoClient] could not add Meteor adapter for " + baseName + ": " + var7);
      }

      return false;
   }

   private static boolean hasAdapterFor(meteordevelopment.meteorclient.systems.modules.Module delegate) {
      for (dev.octoclient.module.Module module : ModuleManager.get().getModules()) {
         if (module instanceof MeteorAdapter adapter && adapter.delegate() == delegate) {
            return true;
         }
      }

      return false;
   }

   private static boolean hasAdapterFor(String className) {
      for (dev.octoclient.module.Module module : ModuleManager.get().getModules()) {
         if (module instanceof MeteorAdapter adapter && adapter.delegate().getClass().getName().equals(className)) {
            return true;
         }
      }

      return false;
   }

   private static boolean isGlazed(meteordevelopment.meteorclient.systems.modules.Module module) {
      return module.getClass().getName().startsWith("com.nnpg.glazed.");
   }

   private static boolean isRejects(meteordevelopment.meteorclient.systems.modules.Module module) {
      return module.getClass().getName().startsWith("anticope.rejects.");
   }

   private static Path meteorDir() {
      return FabricLoader.getInstance().getGameDir().resolve("meteor-client");
   }

   private static Path snapshotDir() {
      return meteorDir().resolve(SNAPSHOT_DIR);
   }

   private static boolean hasSnapshot() {
      try {
         Path dir = snapshotDir();
         if (!Files.isDirectory(dir)) {
            return false;
         }

         try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.nbt")) {
            return stream.iterator().hasNext();
         }
      } catch (Throwable var2) {
         return false;
      }
   }

   private static void snapshotConfigs() {
      try {
         Path dir = meteorDir();
         Path snap = snapshotDir();
         if (!Files.isDirectory(dir)) {
            return;
         }

         Files.createDirectories(snap);
         int copied = 0;
         int failed = 0;

         try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.nbt")) {
            for (Path file : stream) {
               try {
                  Files.copy(file, snap.resolve(file.getFileName().toString()), StandardCopyOption.REPLACE_EXISTING);
                  copied++;
               } catch (Throwable var10) {
                  failed++;
               }
            }
         }

         Path gui = dir.resolve("gui").resolve("gui.nbt");
         if (Files.isRegularFile(gui)) {
            Path snapGui = snap.resolve("gui");
            Files.createDirectories(snapGui);
            Files.copy(gui, snapGui.resolve("gui.nbt"), StandardCopyOption.REPLACE_EXISTING);
         }

         if (failed > 0) {
            System.out.println("[OctoClient] Meteor config snapshot: " + copied + " saved, " + failed + " failed");
         }
      } catch (Throwable var13) {
         logError("config snapshot failed", var13);
      }
   }

   private static void restoreSnapshot() {
      try {
         Path dir = meteorDir();
         Path snap = snapshotDir();
         if (!Files.isDirectory(snap)) {
            return;
         }

         Files.createDirectories(dir);
         try (DirectoryStream<Path> stream = Files.newDirectoryStream(snap, "*.nbt")) {
            for (Path file : stream) {
               Files.copy(file, dir.resolve(file.getFileName().toString()), StandardCopyOption.REPLACE_EXISTING);
            }
         }

         Path snapGui = snap.resolve("gui").resolve("gui.nbt");
         if (Files.isRegularFile(snapGui)) {
            Path guiDir = dir.resolve("gui");
            Files.createDirectories(guiDir);
            Files.copy(snapGui, guiDir.resolve("gui.nbt"), StandardCopyOption.REPLACE_EXISTING);
         }
      } catch (Throwable var6) {
         logError("config restore failed", var6);
      }
   }

   private static void savePurxiyConfig() {
      try {
         Class.forName("dev.purxiy.config.ConfigManager").getMethod("save").invoke(null);
      } catch (Throwable var1) {
      }
   }

   private static void disablePurxiyModulesOnFresh() {
      if (!freshInstall) {
         return;
      }

      try {
         Class<?> moduleType = Class.forName("dev.purxiy.module.Module");
         Object all = Class.forName("dev.purxiy.module.ModuleManager").getMethod("all").invoke(null);
         if (!(all instanceof List<?> modules)) {
            return;
         }

         java.lang.reflect.Method toggleable = moduleType.getMethod("toggleable");
         java.lang.reflect.Method switchedOn = moduleType.getMethod("switchedOn");
         java.lang.reflect.Method setEnabled = moduleType.getMethod("setEnabled", boolean.class);
         int turnedOff = 0;

         for (Object module : modules) {
            if ((Boolean)toggleable.invoke(module) && (Boolean)switchedOn.invoke(module)) {
               setEnabled.invoke(module, false);
               turnedOff++;
            }
         }

         savePurxiyConfig();
         System.out.println("[OctoClient] Fresh install: " + turnedOff + " Purxiy modules disabled");
      } catch (Throwable var7) {
         System.out.println("[OctoClient] Fresh install: could not reset Purxiy modules: " + var7);
      }
   }

   public static void saveAll() {
      try {
         if (loaded) {
            Systems.save();
            snapshotConfigs();
         }
      } catch (Throwable var1) {
         logError("Meteor save on stop failed", var1);
      }

      try {
         ConfigManager.save();
      } catch (Throwable var2) {
         logError("OctoClient save on stop failed", var2);
      }

      savePurxiyConfig();
   }

   private static void logError(String what, Throwable error) {
      if (!errorLogged) {
         errorLogged = true;
         System.err.println("[OctoClient] " + what + ": " + error);
         error.printStackTrace();
      }
   }
}
