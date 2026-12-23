package dev.octoclient.module.cosmetics;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.Setting;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class CosmeticHeight {
   public static final String SETTING = "Height Offset";
   private static final Map<Integer, NumberSetting> CATALOG = new ConcurrentHashMap<>();

   private CosmeticHeight() {
   }

   public static NumberSetting create() {
      return new NumberSetting("Height Offset", "Move this cosmetic up or down (model pixels)", 0.0, -4.0, 4.0, 0.25);
   }

   public static void registerCatalog(int id, NumberSetting setting) {
      CATALOG.put(id, setting);
   }

   public static float catalog(int id) {
      NumberSetting setting = CATALOG.get(id);
      return setting == null ? 0.0F : setting.getFloat();
   }

   public static float active(Class<? extends Module> type) {
      for (Module module : ModuleManager.get().getModules()) {
         if (type.isInstance(module) && module.isEnabled()) {
            return of(module);
         }
      }

      return 0.0F;
   }

   public static float of(Module module) {
      if (module == null) {
         return 0.0F;
      } else {
         for (Setting<?> setting : module.getSettings()) {
            if (setting instanceof NumberSetting number && number.getName().equals("Height Offset")) {
               return number.getFloat();
            }
         }

         return 0.0F;
      }
   }
}
