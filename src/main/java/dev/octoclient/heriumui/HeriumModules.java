package dev.octoclient.heriumui;

import dev.octoclient.integration.oneconfig.MenuTabsKt;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.integration.JoruAdapter;
import dev.octoclient.module.port.PurxiyModules;
import dev.octoclient.module.secret.SecretTabUnlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** All modules of both clients sorted into the Herium tabs. */
public final class HeriumModules {
   private static List<HModule> all;

   private HeriumModules() {
   }

   static synchronized List<HModule> all() {
      if (all != null) {
         return all;
      }

      List<HModule> items = new ArrayList<>();
      Set<Module> backed = PurxiyModules.backedModules();
      java.util.Set<String> seen = new java.util.HashSet<>();

      for (PurxiyModules.Entry entry : PurxiyModules.ENTRIES) {
         Module module = PurxiyModules.backing(entry);
         if (module != null && seen.add(PurxiyModules.normalize(entry.name()))) {
            boolean secret = entry.category() == ModuleCategory.SECRET;
            HCategory cat = secret ? HCategory.SECRET : map(displayCategory(entry.purxiyCategory()));
            items.add(new HModule(entry.name(), entry.description(), cat, module, true, secret));
         }
      }

      for (Module module : ModuleManager.get().getModules()) {
         if (backed.contains(module) || !seen.add(PurxiyModules.normalize(module.getName()))) {
            continue;
         }

         boolean secret = module.getCategory() == ModuleCategory.SECRET;
         HCategory cat = secret ? HCategory.SECRET : catOf(module);
         if ("Client Settings".equals(module.getName())) {
            cat = HCategory.CLIENT;
         }
         if ("Fullbright".equalsIgnoreCase(module.getName())) {
            // Fullbright belongs in the normal Render tab, not behind the secret tab.
            secret = false;
            cat = HCategory.RENDER;
         }

         items.add(new HModule(module.getName(), module.getDescription(), cat, module, false, secret));
      }

      all = List.copyOf(items);
      return all;
   }

   private static String displayCategory(String purxiyCategory) {
      return PurxiyModules.displayCategory(purxiyCategory);
   }

   private static HCategory catOf(Module module) {
      if (module instanceof JoruAdapter) {
         return switch (MenuTabsKt.tabOf(module).getTitle()) {
            case "Combat" -> HCategory.COMBAT;
            case "Visuals" -> HCategory.RENDER;
            case "World" -> HCategory.WORLD;
            case "Player" -> HCategory.PLAYER;
            default -> HCategory.UTILITY;
         };
      }
      ModuleCategory category = module.getCategory();
      if (category == ModuleCategory.RENDER) {
         return HCategory.RENDER;
      }
      if (category == ModuleCategory.HUD) {
         return HCategory.HUD;
      }
      if (category == ModuleCategory.COSMETICS) {
         return HCategory.COSMETICS;
      }
      if (category == ModuleCategory.UTILITY) {
         return HCategory.UTILITY;
      }
      String tab = MenuTabsKt.tabOf(module).getTitle();
      return switch (tab) {
         case "Combat" -> HCategory.COMBAT;
         case "Movement" -> HCategory.MOVEMENT;
         case "Visuals" -> HCategory.RENDER;
         case "Player" -> HCategory.PLAYER;
         case "World" -> HCategory.WORLD;
         case "HUD" -> HCategory.HUD;
         case "Skin" -> HCategory.COSMETICS;
         default -> map(PurxiyModules.categoryOf(module));
      };
   }

   private static HCategory map(String name) {
      return switch (name) {
         case "Combat" -> HCategory.COMBAT;
         case "Movement" -> HCategory.MOVEMENT;
         case "Render" -> HCategory.RENDER;
         case "Player" -> HCategory.PLAYER;
         case "World" -> HCategory.WORLD;
         case "HUD" -> HCategory.HUD;
         case "Cosmetics" -> HCategory.COSMETICS;
         case "Client" -> HCategory.CLIENT;
         case "Utility" -> HCategory.UTILITY;
         default -> HCategory.UTILITY;
      };
   }

   static boolean visible(HModule module, HCategory category, String search) {
      if (module.secret) {
         if (category != HCategory.SECRET || !SecretTabUnlock.isUnlocked()) {
            return false;
         }
      } else if (category == HCategory.SECRET) {
         return false;
      }

      if (category == HCategory.ALL && module.category == HCategory.COSMETICS) {
         return false;
      }

      if (!search.isEmpty()) {
         return module.name.toLowerCase(Locale.ROOT).contains(search);
      }

      return category == HCategory.ALL || module.category == category;
   }

   static List<HModule> forTab(HCategory category, String search) {
      String needle = search.toLowerCase(Locale.ROOT).trim();
      List<HModule> out = new ArrayList<>();

      for (HModule module : all()) {
         if (visible(module, category, needle)) {
            out.add(module);
         }
      }

      return out;
   }

   static int count(HCategory category) {
      int count = 0;

      for (HModule module : all()) {
         if (module.secret) {
            if (category == HCategory.SECRET && SecretTabUnlock.isUnlocked()) {
               count++;
            }
         } else if (category != HCategory.SECRET && (category == HCategory.ALL && module.category != HCategory.COSMETICS || module.category == category)) {
            count++;
         }
      }

      return count;
   }

   static int active(HCategory category) {
      int count = 0;

      for (HModule module : all()) {
         if (!module.isActive()) {
            continue;
         }

         if (module.secret) {
            if (category == HCategory.SECRET && SecretTabUnlock.isUnlocked()) {
               count++;
            }
         } else if (category != HCategory.SECRET && (category == HCategory.ALL && module.category != HCategory.COSMETICS || module.category == category)) {
            count++;
         }
      }

      return count;
   }

   public static synchronized void invalidate() {
      all = null;
   }
}
