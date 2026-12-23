package dev.octoclient.integration.oneconfig;

import dev.octoclient.mixin.ModuleCardHitsAccessor;
import dev.octoclient.module.Module;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ModuleCardTooltip {
   private ModuleCardTooltip() {
   }

   public static Module at(float x, float y) {
      ModuleCardHits hits = ModuleCardHits.INSTANCE;
      ModuleCardHitsAccessor accessor = (ModuleCardHitsAccessor)(Object)hits;
      synchronized (hits) {
         for (Map.Entry<String, float[]> entry : accessor.octoclient$getBounds().entrySet()) {
            float[] bounds = entry.getValue();
            if (bounds.length >= 4 && x >= bounds[0] && x <= bounds[2] && y >= bounds[1] && y <= bounds[3]) {
               return accessor.octoclient$getCards().get(entry.getKey());
            }
         }
      }

      return null;
   }

   public static float[] bounds(String moduleName) {
      ModuleCardHits hits = ModuleCardHits.INSTANCE;
      ModuleCardHitsAccessor accessor = (ModuleCardHitsAccessor)(Object)hits;
      synchronized (hits) {
         LinkedHashMap<String, float[]> bounds = accessor.octoclient$getBounds();
         float[] found = bounds.get(moduleName);
         return found == null ? null : found.clone();
      }
   }
}
