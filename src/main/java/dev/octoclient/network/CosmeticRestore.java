package dev.octoclient.network;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.cosmetics.Accessory;
import dev.octoclient.module.cosmetics.Aura;
import dev.octoclient.module.cosmetics.Bandana;
import dev.octoclient.module.cosmetics.Cape;
import dev.octoclient.module.cosmetics.CatalogCosmetic;
import dev.octoclient.module.cosmetics.CosmeticCatalog;
import dev.octoclient.module.cosmetics.Halo;
import dev.octoclient.module.cosmetics.Hat;
import dev.octoclient.module.cosmetics.HatDesign;
import dev.octoclient.module.cosmetics.Wings;
import dev.octoclient.module.render.Nametags;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.Setting;
import dev.octoclient.module.setting.TextSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class CosmeticRestore {
   private CosmeticRestore() {
   }

   public static void apply(CosmeticLoadout loadout) {
      if (loadout != null && !loadout.isEmpty()) {
         List<Module> modules = ModuleManager.get().getModules();
         List<Module> targets = new ArrayList<>();
         Bandana bandana = find(modules, Bandana.class, module -> module.getName().equals(loadout.bandana()));
         Wings wings = find(modules, Wings.class, module -> module.designName().equals(loadout.wings()));
         Cape cape = find(modules, Cape.class, module -> module.fileName().equals(loadout.cape()));
         Accessory accessory = find(modules, Accessory.class, module -> module.designName().equals(loadout.accessory()));
         Aura aura = find(modules, Aura.class, module -> module.designName().equals(loadout.auraShape()));
         if (aura == null && loadout.aura()) {
            aura = find(modules, Aura.class, module -> true);
         }

         HatDesign hatDesign = loadout.hatDesign().isEmpty() ? null : find(modules, HatDesign.class, module -> module.designName().equals(loadout.hatDesign()));
         Hat hat = hatDesign == null && loadout.hat() ? find(modules, Hat.class, module -> true) : null;
         if (!loadout.bandana().isEmpty() && bandana != null) {
            targets.add(bandana);
         }

         if (!loadout.wings().isEmpty() && wings != null) {
            targets.add(wings);
         }

         if (!loadout.cape().isEmpty() && cape != null) {
            targets.add(cape);
         }

         if (hatDesign != null) {
            targets.add(hatDesign);
         } else if (hat != null) {
            targets.add(hat);
         }

         if (loadout.halo()) {
            Halo halo = find(modules, Halo.class, module -> true);
            if (halo != null) {
               halo.color.setValue(Integer.valueOf(loadout.haloColor()));
               targets.add(halo);
            }
         }

         if (loadout.aura() && aura != null) {
            aura.color.setValue(Integer.valueOf(loadout.auraColor()));
            targets.add(aura);
         }

         if (!loadout.accessory().isEmpty() && accessory != null) {
            targets.add(accessory);
         }

         for (CosmeticCatalog.Entry entry : CosmeticCatalog.fromSelection(loadout.catalogSelection())) {
            CatalogCosmetic catalog = find(modules, CatalogCosmetic.class, module -> module.entry().key().equals(entry.key()));
            if (catalog != null) {
               targets.add(catalog);
            }
         }

         for (Module module : modules) {
            if (isSelectable(module) && module.isEnabled() && !targets.contains(module)) {
               module.setEnabled(false);
            }
         }

         for (Module target : targets) {
            target.setEnabled(true);
         }

         if (hat != null) {
            hat.color.setValue(Integer.valueOf(loadout.hatColor()));
         }

         if (accessory != null && !loadout.minimeSkinUser().isEmpty()) {
            applyMinecraftUser(accessory, loadout.minimeSkinUser());
         }

         if (cape != null) {
            applyCapeSettings(cape, loadout.capeSettings());
         }

         applyNametags(loadout);
         ConfigManager.save();
      }
   }

   private static boolean isSelectable(Module module) {
      return module instanceof Cape
         || module instanceof Bandana
         || module instanceof Wings
         || module instanceof Accessory
         || module instanceof Hat
         || module instanceof HatDesign
         || module instanceof Halo
         || module instanceof Aura
         || module instanceof CatalogCosmetic;
   }

   private static <T extends Module> T find(List<Module> modules, Class<T> type, Predicate<T> match) {
      for (Module module : modules) {
         if (type.isInstance(module)) {
            T candidate = (T)type.cast(module);
            if (match.test(candidate)) {
               return candidate;
            }
         }
      }

      return null;
   }

   private static void applyMinecraftUser(Accessory accessory, String user) {
      for (Setting<?> setting : accessory.getSettings()) {
         if (setting instanceof TextSetting text && text.getName().equals("Minecraft User")) {
            text.setValue(user);
            return;
         }
      }
   }

   private static void applyCapeSettings(Cape cape, String encoded) {
      if (encoded != null && !encoded.isEmpty()) {
         CapeSettings settings = CapeSettings.decode(encoded);
         cape.style.select(settings.style());
         cape.windMode.select(settings.windMode());
         cape.movement.select(settings.movement());
         cape.gravity.setRaw((double)settings.gravity());
         cape.heightMultiplier.setRaw((double)settings.heightMultiplier());
         cape.computeGravityVector.setValue(Boolean.valueOf(settings.computeGravityVector()));
      }
   }

   private static void applyNametags(CosmeticLoadout loadout) {
      Nametags nametags = ModuleManager.get().byName("Nametags-Effekte", Nametags.class).orElse(null);
      if (nametags != null) {
         nametags.setEnabled(loadout.nametagEnabled());
         if (loadout.nametagEnabled()) {
            if (loadout.nametagColor() != -1) {
               nametags.setting("Start Color", ColorSetting.class).setValue(Integer.valueOf(loadout.nametagColor()));
            }
            String animation = loadout.nametagAnimation();
            if (animation != null) {
               nametags.setting("Animation", ModeSetting.class).select(animation);
            }
            NumberSetting height = nametags.setting("Animation Height", NumberSetting.class);
            height.setRaw((double)loadout.nametagAnimationHeight());
         }
      }
   }
}
