package dev.octoclient.module.cosmetics;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Short-lived cache for "the first enabled module of this type".
 * Render layers ask for this every frame; a full scan over all modules there costs too much.
 */
public final class CosmeticLookup {
   private static final long TTL_NANOS = 250_000_000L;
   private static final ConcurrentMap<Class<?>, CosmeticLookup.Entry> CACHE = new ConcurrentHashMap<>();

   private CosmeticLookup() {
   }

   public static <T extends Module> T firstEnabled(Class<T> type) {
      long now = System.nanoTime();
      CosmeticLookup.Entry cached = CACHE.get(type);
      if (cached != null && now - cached.stamp < TTL_NANOS) {
         return type.cast(cached.module);
      }

      Module found = null;

      for (Module module : ModuleManager.get().getModules()) {
         if (type.isInstance(module) && module.isEnabled()) {
            found = module;
            break;
         }
      }

      CACHE.put(type, new CosmeticLookup.Entry(found, now));
      return type.cast(found);
   }

   private static final class Entry {
      private final Module module;
      private final long stamp;

      private Entry(Module module, long stamp) {
         this.module = module;
         this.stamp = stamp;
      }
   }
}
