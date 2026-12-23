package dev.octoclient.integration.oneconfig

import dev.octoclient.module.Module
import dev.octoclient.module.ModuleCategory
import dev.octoclient.module.ModuleManager
import dev.octoclient.module.cosmetics.CosmeticPart
import dev.octoclient.module.integration.JoruAdapter
import dev.octoclient.module.integration.NoRiskModules
import dev.octoclient.module.visuals.VisualsModule
import java.util.ArrayList
import java.util.Locale
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage

private final val JORU_TABS: Map<String, MenuTab> =
   MapsKt.mapOf(
      new Pair[]{
         TuplesKt.to("fight_preset", MenuTab.COMBAT),
         TuplesKt.to("totem_counter", MenuTab.COMBAT),
         TuplesKt.to("duraguard", MenuTab.COMBAT),
         TuplesKt.to("crosshair", MenuTab.VISUALS),
         TuplesKt.to("hit_color", MenuTab.VISUALS),
         TuplesKt.to("kill_effects", MenuTab.VISUALS),
         TuplesKt.to("stream_effects", MenuTab.VISUALS),
         TuplesKt.to("particle_studio", MenuTab.VISUALS),
         TuplesKt.to("sky_studio", MenuTab.VISUALS),
         TuplesKt.to("texture_studio", MenuTab.VISUALS),
         TuplesKt.to("skin_studio", MenuTab.VISUALS),
         TuplesKt.to("rename_studio", MenuTab.VISUALS),
         TuplesKt.to("macro", MenuTab.WORLD),
         TuplesKt.to("mapart", MenuTab.WORLD),
         TuplesKt.to("schematics", MenuTab.WORLD),
         TuplesKt.to("rtp_tracker", MenuTab.WORLD),
         TuplesKt.to("sound_muffler", MenuTab.WORLD),
         TuplesKt.to("auctions", MenuTab.WORLD),
         TuplesKt.to("giveaways", MenuTab.WORLD),
         TuplesKt.to("lootboxes", MenuTab.WORLD),
         TuplesKt.to("advent_calendar", MenuTab.WORLD),
         TuplesKt.to("tpa_gui", MenuTab.WORLD),
         TuplesKt.to("streamer_mode", MenuTab.PLAYER),
         TuplesKt.to("twitch_chat", MenuTab.PLAYER),
         TuplesKt.to("second_chat", MenuTab.PLAYER),
         TuplesKt.to("adblocker", MenuTab.PLAYER),
         TuplesKt.to("tooltips", MenuTab.PLAYER),
         TuplesKt.to("timer", MenuTab.PLAYER),
         TuplesKt.to("fake_check", MenuTab.PLAYER),
         TuplesKt.to("invsee_counter", MenuTab.PLAYER),
         TuplesKt.to("calculator", MenuTab.PLAYER),
         TuplesKt.to("lyrics", MenuTab.PLAYER),
         TuplesKt.to("minigames", MenuTab.PLAYER),
         TuplesKt.to("browser", MenuTab.PLAYER)
      }
   )

public fun modulesOf(tab: MenuTab): List<Module> {
   var modules: java.util.List = ModuleManager.get().getModules();
   var var35: java.util.List;
   switch (MenuTabsKt.WhenMappings.$EnumSwitchMapping$0[tab.ordinal()]) {
      case 1:
         var var13: java.lang.Iterable = modules;
         var var19: java.util.Collection = new ArrayList();

         for (Object element$iv$ivxx : $this$filter$iv) {
            if ((`element$iv$ivxx` as Module).getCategory() === ModuleCategory.COSMETICS) {
               var19.add(`element$iv$ivxx`);
            }
         }

         var35 = var19 as java.util.List;
         break;
      case 2:
         var var12: java.lang.Iterable = modules;
         var var18: java.util.Collection = new ArrayList();

         for (Object element$iv$ivx : $this$filter$iv) {
            if ((`element$iv$ivx` as Module).getCategory() === ModuleCategory.HUD) {
               var18.add(`element$iv$ivx`);
            }
         }

         var35 = var18 as java.util.List;
         break;
      case 3:
         var var11: java.lang.Iterable = modules;
         var var17: java.util.Collection = new ArrayList();

         for (Object element$iv$iv : $this$filter$iv) {
            var var29: Module = var26 as Module;
            if (tabOf(var29) === MenuTab.VISUALS) {
               var17.add(var26);
            }
         }

         var35 = var17 as java.util.List;
         break;
      default:
         var `$this$filter$iv`: java.lang.Iterable = modules;
         var `destination$iv$iv`: java.util.Collection = new ArrayList();

         for (Object element$iv$iv : $this$filter$iv) {
            label55: {
               var it: Module = `element$iv$iv` as Module;
               if ((`element$iv$iv` as Module).getCategory() != ModuleCategory.COSMETICS && (`element$iv$iv` as Module).getCategory() != ModuleCategory.SECRET) {
                  if (tabOf(it) === tab) {
                     var10000 = true;
                     break label55;
                  }
               }

               var10000 = false;
            }

            if (var10000) {
               `destination$iv$iv`.add(`element$iv$iv`);
            }
         }

         var35 = `destination$iv$iv` as java.util.List;
   }

   return var35;
}

public fun tabOf(module: Module): MenuTab {
   if (module is NoRiskModules.NoRiskAdapter) {
      var var25: MenuTab = (module as NoRiskModules.NoRiskAdapter).tab();
      return var25;
   } else if (module is JoruAdapter) {
      var var24: MenuTab = JORU_TABS.get((module as JoruAdapter).id());
      if (var24 == null) {
         var24 = MenuTab.PLAYER;
      }

      return var24;
   } else if (module is CosmeticPart) {
      return MenuTab.SKIN;
   } else {
      var var10000: ModuleCategory = module.getCategory();
      var var20: MenuTab;
      switch (var10000 == null ? -1 : MenuTabsKt.WhenMappings.$EnumSwitchMapping$1[var10000.ordinal()]) {
         case 1:
            var20 = MenuTab.HUD;
            break;
         case 2:
            if (VisualsModule.isVisuals(module)) {
               var20 = MenuTab.VISUALS;
            } else {
               var var10: java.lang.String = module.getName() + " " + module.getDescription();
               var var21: Locale = Locale.ROOT;
               var var22: java.lang.String = var10.toLowerCase(var21);
               var var9: java.lang.String = var22;
               var var13: java.util.Iterator = (MenuTab.getEntries() as java.lang.Iterable).iterator();

               while (true) {
                  if (!var13.hasNext()) {
                     var10000 = null;
                     break;
                  }

                  var var14: Any = var13.next();
                  if (var14 as MenuTab != MenuTab.HUD
                     && var14 as MenuTab != MenuTab.VISUALS
                     && var14 as MenuTab != MenuTab.SKIN
                     && (var14 as MenuTab).matches$dev_octoclient_octoclient(var9)) {
                     var10000 = (ModuleCategory)var14;
                     break;
                  }
               }

               var20 = var10000 as MenuTab;
               if (var10000 as MenuTab == null) {
                  var20 = MenuTab.WORLD;
               }
            }
            break;
         case 3:
            var20 = MenuTab.SKIN;
            break;
         default:
            var var2: java.lang.String = module.getName() + " " + module.getDescription();
            var var17: Locale = Locale.ROOT;
            var var18: java.lang.String = var2.toLowerCase(var17);
            var haystack: java.lang.String = var18;
            var var5: java.util.Iterator = (MenuTab.getEntries() as java.lang.Iterable).iterator();

            while (true) {
               if (!var5.hasNext()) {
                  var10000 = null;
                  break;
               }

               var `element$iv`: Any = var5.next();
               if (`element$iv` as MenuTab != MenuTab.HUD
                  && `element$iv` as MenuTab != MenuTab.VISUALS
                  && `element$iv` as MenuTab != MenuTab.SKIN
                  && (`element$iv` as MenuTab).matches$dev_octoclient_octoclient(haystack)) {
                  var10000 = (ModuleCategory)`element$iv`;
                  break;
               }
            }

            var20 = var10000 as MenuTab;
            if (var10000 as MenuTab == null) {
               var20 = MenuTab.PLAYER;
            }
      }

      return var20;
   }
}

public fun tabPage(tab: MenuTab): OneConfigPage {
   return new TabOneConfigPage(tab);
}

public fun friendsPage(): OneConfigPage {
   return new FriendsOneConfigPage();
}

@JvmSynthetic
// $VF: Class flags could not be determined
internal class WhenMappings {
   @JvmStatic
   fun {
      var var0: IntArray = new int[MenuTab.values().length];

      try {
         var0[MenuTab.SKIN.ordinal()] = 1;
      } catch (NoSuchFieldError var7) {
      }

      try {
         var0[MenuTab.HUD.ordinal()] = 2;
      } catch (NoSuchFieldError var6) {
      }

      try {
         var0[MenuTab.VISUALS.ordinal()] = 3;
      } catch (NoSuchFieldError var5) {
      }

      $EnumSwitchMapping$0 = var0;
      var0 = new int[ModuleCategory.values().length];

      try {
         var0[ModuleCategory.HUD.ordinal()] = 1;
      } catch (NoSuchFieldError var4) {
      }

      try {
         var0[ModuleCategory.RENDER.ordinal()] = 2;
      } catch (NoSuchFieldError var3) {
      }

      try {
         var0[ModuleCategory.COSMETICS.ordinal()] = 3;
      } catch (NoSuchFieldError var2) {
      }

      $EnumSwitchMapping$1 = var0;
   }
}
