package dev.octoclient.module.integration;

import dev.octoclient.integration.oneconfig.OctoOneConfig;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.ModuleSection;
import dev.octoclient.module.secret.SecretTabUnlock;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.world.item.Items;

public final class ExternalModules {
   private static final List<String> REJECTS_SHARED_WITH_GLAZED = List.of("anticope.rejects.modules.AimAssist", "anticope.rejects.modules.SkeletonESP");
   private static boolean installed;
   private static boolean meteorInstalled;
   private static boolean unlockHookRegistered;
   private static boolean tickHookRegistered;
   private static boolean meteorHudSuppressed;
   private static final List<dev.octoclient.module.Module> parkedMeteorAdapters = new ArrayList<>();
   private static final Set<String> restoreMeteorActive = new HashSet<>();

   private ExternalModules() {
   }

   public static boolean installed() {
      return installed;
   }

   public static boolean install() {
      if (!installed) {
         Modules meteor;
         try {
            meteor = Modules.get();
         } catch (Throwable var10) {
            return false;
         }

         if (meteor == null) {
            return false;
         } else {
            hideMeteorTitleCredits();
            int joru = JoruAdapter.install();
            NoRiskModules.install();

            try {
               if (ModuleManager.get().byName("Phone").isEmpty()) {
                  ModuleManager.get().register(new PhoneModule());
               }
            } catch (Throwable var11) {
               System.out.println("[OctoClient] Phone module registration failed: " + var11);
            }

            installed = true;
            registerUnlockHook();
            registerTickHook();
            System.out
               .println(
                  "[OctoClient] catalog: "
                     + joru
                     + " Joru modules added, "
                     + NoRiskModules.installedRows()
                     + " NoRisk rows with "
                     + NoRiskModules.installedSettings()
                     + " settings"
               );
         }
      }

      syncMeteor();
      return true;
   }

   private static void registerUnlockHook() {
      if (!unlockHookRegistered) {
         unlockHookRegistered = true;

         try {
            SecretTabUnlock.onUnlockChanged(() -> {
               if (SecretTabUnlock.isUnlocked()) {
                  SixSevenAdapter.applySavedState();
               } else {
                  SixSevenAdapter.saveNow();
               }

               syncMeteor();
               refreshCatalog();
               OctoOneConfig.requestRebuild();
            });
         } catch (Throwable var1) {
            System.out.println("[OctoClient] could not hook the ??? tab unlock: " + var1);
         }
      }
   }

   private static void registerTickHook() {
      if (!tickHookRegistered) {
         tickHookRegistered = true;

         try {
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
               try {
                  SixSevenAdapter.install();
                  SixSevenAdapter.tickSave();
               } catch (Throwable var2) {
                  System.err.println("[OctoClient] could not prepare 67Client modules: " + var2);
               }

               if (!SecretTabUnlock.isUnlocked()) {
                  try {
                     enforceMeteorLocked();
                  } catch (Throwable var2) {
                     System.err.println("[OctoClient] could not keep Meteor locked: " + var2);
                  }
               }
            });
         } catch (Throwable var1) {
            System.out.println("[OctoClient] could not hook the Meteor lock tick: " + var1);
         }
      }
   }

   private static void syncMeteor() {
      Modules meteor;
      try {
         meteor = Modules.get();
      } catch (Throwable var2) {
         return;
      }

      if (meteor != null) {
         if (SecretTabUnlock.isUnlocked()) {
            installMeteor(meteor);
         } else {
            enforceMeteorLocked(meteor);
         }
      }
   }

   private static void enforceMeteorLocked() {
      Modules meteor;
      try {
         meteor = Modules.get();
      } catch (Throwable var2) {
         return;
      }

      if (meteor != null) {
         enforceMeteorLocked(meteor);
      }
   }

   private static void enforceMeteorLocked(Modules meteor) {
      if (meteorInstalled) {
         parkMeteorAdapters();
         meteorInstalled = false;
         System.out.println("[OctoClient] ??? tab locked: Meteor modules removed");
         refreshCatalog();
         OctoOneConfig.requestRebuild();
      }

      disableActiveMeteor(meteor);
      suppressMeteorHud();
   }

   private static void installMeteor(Modules meteor) {
      if (meteorInstalled) {
         return;
      }

      if (!parkedMeteorAdapters.isEmpty()) {
         for (dev.octoclient.module.Module adapter : parkedMeteorAdapters) {
            ModuleManager.get().register(adapter);
         }

         parkedMeteorAdapters.clear();
         meteorInstalled = true;
         restoreMeteorActive(meteor);
         restoreMeteorHud();
         System.out.println("[OctoClient] ??? tab unlocked: Meteor modules restored");
         refreshCatalog();
         OctoOneConfig.requestRebuild();
      } else {
         int rejects = 0;
         int rejectsRegistered = 0;

         for (Module module : meteor.getAll()) {
            if (module != null && module.name != null && isRejects(module)) {
               rejectsRegistered++;
               dev.octoclient.module.Module adapter = new MeteorAdapter(module, ModuleSection.REJECTS, MeteorAdapter.iconFor(module));
               if (!ModuleManager.get().replaceWithExternal(adapter, false) && !ModuleManager.get().addExternalIfAbsent(adapter)) {
                  System.out.println("[OctoClient] Rejects module \"" + module.title + "\" skipped: a catalog row of that name already exists");
               } else {
                  rejects++;
               }
            }
         }

         rejects += installRejectsSharingName();
         int replacements = 0;

         for (Module modulex : meteor.getAll()) {
            if (modulex != null && modulex.name != null && !isGlazed(modulex) && !isRejects(modulex)) {
               dev.octoclient.module.Module adapter = new MeteorAdapter(modulex, MeteorAdapter.sectionFor(modulex), MeteorAdapter.iconFor(modulex));
               if (ModuleManager.get().replaceWithExternal(adapter, false)) {
                  replacements++;
               }
            }
         }

         int glazed = 0;

         for (Module modulexx : meteor.getAll()) {
            if (modulexx != null && modulexx.name != null && isGlazed(modulexx)) {
               dev.octoclient.module.Module adapter = new MeteorAdapter(modulexx, ModuleSection.GLAZED, Items.AMETHYST_SHARD);
               if (ModuleManager.get().replaceWithExternal(adapter, false) || ModuleManager.get().addExternalIfAbsent(adapter)) {
                  glazed++;
               }
            }
         }

         meteorInstalled = true;
         restoreMeteorActive(meteor);
         restoreMeteorHud();
         refreshCatalog();
         System.out
            .println(
               "[OctoClient] catalog: "
                  + replacements
                  + " Meteor modules replaced ours, "
                  + glazed
                  + " Glazed modules, "
                  + rejects
                  + " Rejects modules added ("
                  + rejectsRegistered
                  + " in Meteor's registry)"
            );
         OctoOneConfig.requestRebuild();
      }
   }

   private static void refreshCatalog() {
      dev.octoclient.module.port.PurxiyModules.rebind();
      dev.octoclient.menu.PurxiyMenuScreen.invalidateCache();
      dev.octoclient.heriumui.HeriumModules.invalidate();
   }

   private static void parkMeteorAdapters() {
      parkedMeteorAdapters.clear();

      for (dev.octoclient.module.Module module : ModuleManager.get().getModules()) {
         if (module instanceof MeteorAdapter) {
            parkedMeteorAdapters.add(module);
         }
      }

      removeMeteorAdaptersFromManager();
   }

   private static void removeMeteorAdaptersFromManager() {
      ModuleManager manager = ModuleManager.get();

      try {
         Field modulesField = ModuleManager.class.getDeclaredField("modules");
         modulesField.setAccessible(true);
         Object value = modulesField.get(manager);
         if (value instanceof List<?> modules) {
            modules.removeIf(module -> module instanceof MeteorAdapter);
         }

         invalidateCaches(manager);
      } catch (Throwable var4) {
         System.err.println("[OctoClient] could not remove Meteor modules: " + var4);
      }
   }

   private static void invalidateCaches(ModuleManager manager) {
      try {
         setNull(manager, "moduleSnapshot");
         setNull(manager, "hudSnapshot");
         setNull(manager, "nameIndex");
         clearMap(manager, "categorySnapshots");
         clearMap(manager, "typeCache");
         clearMap(manager, "lookups");
      } catch (Throwable var2) {
         System.err.println("[OctoClient] could not refresh the module list: " + var2);
      }
   }

   private static void setNull(ModuleManager manager, String fieldName) throws Exception {
      Field field = ModuleManager.class.getDeclaredField(fieldName);
      field.setAccessible(true);
      field.set(manager, null);
   }

   private static void clearMap(ModuleManager manager, String fieldName) throws Exception {
      Field field = ModuleManager.class.getDeclaredField(fieldName);
      field.setAccessible(true);
      Object value = field.get(manager);
      if (value instanceof Map<?, ?> map) {
         map.clear();
      }
   }

   private static void suppressMeteorHud() {
      try {
         Hud hud = Hud.get();
         if (hud != null && hud.active) {
            meteorHudSuppressed = true;
            hud.active = false;
         }
      } catch (Throwable var1) {
      }
   }

   private static void restoreMeteorHud() {
      if (meteorHudSuppressed) {
         meteorHudSuppressed = false;

         try {
            Hud hud = Hud.get();
            if (hud != null) {
               hud.active = true;
            }
         } catch (Throwable var2) {
         }
      }
   }

   private static void disableActiveMeteor(Modules meteor) {
      for (Module module : meteor.getAll()) {
         try {
                           if (module != null && module.name != null && module.isActive()) {
               restoreMeteorActive.add(module.getClass().getName());
               module.disable();
            }
         } catch (Throwable var4) {
            System.err.println("[OctoClient] could not disable Meteor module " + (module == null ? "null" : module.name) + ": " + var4);
         }
      }
   }

   private static void restoreMeteorActive(Modules meteor) {
      if (!restoreMeteorActive.isEmpty()) {
         Set<String> names = new HashSet<>(restoreMeteorActive);
         restoreMeteorActive.clear();

         for (Module module : meteor.getAll()) {
            try {
               if (module != null && module.name != null && names.contains(module.getClass().getName()) && !module.isActive()) {
                  module.enable();
               }
            } catch (Throwable var5) {
               System.err.println("[OctoClient] could not restore Meteor module " + (module == null ? "null" : module.name) + ": " + var5);
            }
         }
      }
   }

   private static boolean isGlazed(Module module) {
      return module.getClass().getName().startsWith("com.nnpg.glazed.");
   }

   private static boolean isRejects(Module module) {
      return module.getClass().getName().startsWith("anticope.rejects.");
   }

   private static int installRejectsSharingName() {
      int added = 0;

      for (String className : REJECTS_SHARED_WITH_GLAZED) {
         if (!hasAdapterFor(className)) {
            try {
               Object instance = Class.forName(className).getConstructor().newInstance();
               if (instance instanceof Module) {
                  Module module = (Module)instance;
                  dev.octoclient.module.Module adapter = new MeteorAdapter(
                     module, ModuleSection.REJECTS, MeteorAdapter.iconFor(module), module.title + " (Rejects)"
                  );
                  if (ModuleManager.get().addExternalIfAbsent(adapter)) {
                     added++;
                     System.out
                        .println("[OctoClient] Rejects module \"" + module.title + "\" shares its name with Glazed; added as \"" + adapter.getName() + "\"");
                  }
               }
            } catch (Throwable var6) {
               System.out.println("[OctoClient] could not build Rejects module " + className + ": " + var6);
            }
         }
      }

      return added;
   }

   private static boolean hasAdapterFor(String className) {
      for (dev.octoclient.module.Module module : ModuleManager.get().getModules()) {
         if (module instanceof MeteorAdapter adapter && adapter.delegate().getClass().getName().equals(className)) {
            return true;
         }
      }

      return false;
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
}
