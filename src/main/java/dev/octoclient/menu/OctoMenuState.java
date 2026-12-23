package dev.octoclient.menu

import androidx.compose.runtime.SnapshotStateKt
import androidx.compose.runtime.State
import androidx.compose.runtime.internal.StabilityInferred
import dev.octoclient.config.ConfigManager
import dev.octoclient.integration.oneconfig.MenuTab
import dev.octoclient.module.Module
import dev.octoclient.module.ModuleManager
import dev.octoclient.module.setting.KeybindSetting
import java.util.Locale
import kotlin.jvm.internal.SourceDebugExtension

@StabilityInferred(parameters = 1)
@SourceDebugExtension(["SMAP\nOctoMenu.kt\nKotlin\n*S Kotlin\n*F\n+ 1 OctoMenu.kt\ndev/octoclient/menu/OctoMenuState\n+ 2 SnapshotState.kt\nandroidx/compose/runtime/SnapshotStateKt__SnapshotStateKt\n+ 3 _Collections.kt\nkotlin/collections/CollectionsKt___CollectionsKt\n*L\n1#1,1470:1\n85#2:1471\n117#2,2:1472\n85#2:1474\n117#2,2:1475\n85#2:1477\n117#2,2:1478\n85#2:1482\n117#2,2:1483\n296#3,2:1480\n296#3,2:1485\n*S KotlinDebug\n*F\n+ 1 OctoMenu.kt\ndev/octoclient/menu/OctoMenuState\n*L\n126#1:1471\n126#1:1472,2\n220#1:1474\n220#1:1475,2\n224#1:1477\n224#1:1478,2\n272#1:1482\n272#1:1483,2\n242#1:1480,2\n298#1:1485,2\n*E\n"])
object OctoMenuState private constructor() {
   @JvmStatic
   public OctoMenuState INSTANCE = new OctoMenuState();
   @JvmField
   @JvmStatic
   public int $stable;

   public final var page: MenuPage by SnapshotStateKt.mutableStateOf$default(INSTANCE.initialPage(), null, 2, null)
      public final get() {
         return (page$delegate as State).getValue() as MenuPage;
      }

      public final set(<set-?>) {
         page$delegate.setValue(var1);
      }

   public final var openFade: Float
      internal set
   private final var pageFadePage: MenuPage?
   private final var pageFadeValue: Float
   public final var settingsModule: String? by SnapshotStateKt.mutableStateOf$default(null, null, 2, null)
      public final get() {
         return (settingsModule$delegate as State).getValue() as java.lang.String;
      }

      public final set(<set-?>) {
         settingsModule$delegate.setValue(var1);
      }

   public final var settingsModuleRef: Module? by SnapshotStateKt.mutableStateOf$default(null, null, 2, null)
      public final get() {
         return (settingsModuleRef$delegate as State).getValue() as Module;
      }

      public final set(<set-?>) {
         settingsModuleRef$delegate.setValue(var1);
      }

   public final var capturingKey: KeybindSetting? by SnapshotStateKt.mutableStateOf$default(null, null, 2, null)
      public final get() {
         return (capturingKey$delegate as State).getValue() as KeybindSetting;
      }

      public final set(<set-?>) {
         capturingKey$delegate.setValue(var1);
      }



   @JvmStatic
   public fun pageFade(target: MenuPage): Float {
      return if (pageFadePage == target) pageFadeValue else 0.0F;
   }

   @JvmStatic
   public fun storePageFade(target: MenuPage, value: Float) {
      pageFadePage = target;
      pageFadeValue = value;
   }

   @JvmStatic
   public fun resetFades() {
      openFade = 0.0F;
      pageFadePage = null;
      pageFadeValue = 0.0F;
   }

   @JvmStatic
   public fun openTab(tab: MenuTab) {
      INSTANCE.leaveModuleSettings();
      ModsMenuState.INSTANCE.setCategory(tab.getTitle());
      INSTANCE.setPage(MenuPage.Mods.INSTANCE);
   }

   @JvmStatic
   public fun openMods() {
      INSTANCE.leaveModuleSettings();
      INSTANCE.setPage(MenuPage.Mods.INSTANCE);
   }

   @JvmStatic
   public fun openCosmetics() {
      INSTANCE.leaveModuleSettings();
      INSTANCE.setPage(MenuPage.Cosmetics.INSTANCE);
   }

   @JvmStatic
   public fun openHome() {
      openMods();
   }

   @JvmStatic
   public fun openFriends() {
      openMods();
   }

   @JvmStatic
   public fun openStudios() {
      openMods();
   }

   @JvmStatic
   public fun openSecret() {
      INSTANCE.leaveModuleSettings();
      INSTANCE.setPage(MenuPage.Secret.INSTANCE);
   }

   @JvmStatic
   public fun openSettings() {
      INSTANCE.leaveModuleSettings();
      INSTANCE.setPage(MenuPage.Settings.INSTANCE);
   }

   @JvmStatic
   public fun openConfigs() {
      INSTANCE.leaveModuleSettings();
      INSTANCE.setPage(MenuPage.Configs.INSTANCE);
   }

   @JvmStatic
   public fun openModuleSettings(module: Module) {
      if (INSTANCE.getSettingsModule() != null && INSTANCE.getSettingsModuleRef() != module) {
         ConfigManager.save();
      }

      INSTANCE.setCapturingKey(null);
      INSTANCE.setSettingsModule(module.getName());
      INSTANCE.setSettingsModuleRef(module);
      INSTANCE.setPage(MenuPage.Mods.INSTANCE);
   }

   @JvmStatic
   public fun openModuleSettings(moduleName: String) {
      var var10000: java.util.List = ModuleManager.get().getModules();
      var var4: java.util.Iterator = var10000.iterator();

      while (true) {
         if (var4.hasNext()) {
            var `element$iv`: Any = var4.next();
            if (!((`element$iv` as Module).getName() == moduleName)) {
               continue;
            }

            var10000 = (java.util.List)`element$iv`;
            break;
         }

         var10000 = null;
         break;
      }

      var module: Module = var10000 as Module;
      if (var10000 as Module != null) {
         openModuleSettings(module);
      } else {
         if (INSTANCE.getSettingsModule() != null && !(INSTANCE.getSettingsModule() == moduleName)) {
            ConfigManager.save();
         }

         INSTANCE.setCapturingKey(null);
         INSTANCE.setSettingsModule(moduleName);
         INSTANCE.setSettingsModuleRef(null);
         INSTANCE.setPage(MenuPage.Mods.INSTANCE);
      }
   }

   @JvmStatic
   public fun closeModuleSettings() {
      INSTANCE.leaveModuleSettings();
   }

   private fun leaveModuleSettings() {
      if (this.getSettingsModule() != null) {
         ConfigManager.save();
      }

      this.setCapturingKey(null);
      this.setSettingsModule(null);
      this.setSettingsModuleRef(null);
   }

   @JvmStatic
   public fun beginKeyCapture(setting: KeybindSetting) {
      INSTANCE.setCapturingKey(setting);
   }

   @JvmStatic
   public fun cancelKeyCapture() {
      INSTANCE.setCapturingKey(null);
   }

   public fun activeTab(): MenuTab? {
      return null;
   }

   private fun initialPage(): MenuPage {
      var var10000: java.lang.String = System.getProperty("octoclient.openTab");
      if (var10000 != null) {
         var10000 = StringsKt.trim(var10000).toString();
         if (var10000 != null) {
            var var11: Locale = Locale.ROOT;
            var10000 = var10000.toLowerCase(var11);
            if (var10000 != null) {
               var wanted: java.lang.String = var10000;
               if (var10000 == "settings") {
                  return MenuPage.Settings.INSTANCE;
               }

               if (var10000 == "configs") {
                  return MenuPage.Configs.INSTANCE;
               }

               if (var10000 == "cosmetics") {
                  return MenuPage.Cosmetics.INSTANCE;
               }

               if (!(var10000 == "secret") && !(var10000 == "???")) {
                  switch (var10000.hashCode()) {
                     case -1879142051:
                        if (var10000.equals("studios")) {
                           return MenuPage.Mods.INSTANCE;
                        }
                        break;
                     case -600094315:
                        if (var10000.equals("friends")) {
                           return MenuPage.Mods.INSTANCE;
                        }
                        break;
                     case 3208415:
                        if (var10000.equals("home")) {
                           return MenuPage.Mods.INSTANCE;
                        }
                     default:
                  }

                  var var9: java.util.Iterator = (MenuTab.getEntries() as java.lang.Iterable).iterator();

                  while (true) {
                     if (var9.hasNext()) {
                        var `element$iv`: Any = var9.next();
                        if (!StringsKt.equals((`element$iv` as MenuTab).name(), wanted, true)) {
                           continue;
                        }

                        var10000 = (java.lang.String)`element$iv`;
                        break;
                     }

                     var10000 = null;
                     break;
                  }

                  var tab: MenuTab = var10000 as MenuTab;
                  if (var10000 as MenuTab != null) {
                     ModsMenuState.INSTANCE.setCategory(tab.getTitle());
                  }

                  return MenuPage.Mods.INSTANCE;
               }

               return MenuPage.Secret.INSTANCE;
            }
         }
      }

      return MenuPage.Mods.INSTANCE;
   }
}
