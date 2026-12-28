package dev.octoclient.heriumui;

import dev.octoclient.config.ExternalCosmetics;
import dev.octoclient.module.cosmetics.CosmeticCatalog;
import dev.octoclient.render.CatalogPreviewRenderer;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Renders rich cosmetic previews (3D model or framed texture) as PNG bytes for the Purxiy menu. */
public final class CosmeticPreviewBridge {
   private static final Map<String, byte[]> CACHE = new ConcurrentHashMap<>();
   private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();
   private static final Map<Class<?>, Method> ENTRY_METHODS = new ConcurrentHashMap<>();
   private static volatile Object indexedFrom;
   private static volatile Map<String, HModule> byLowerName = Map.of();
   private static volatile Map<String, HModule> byNormalizedName = Map.of();
   private static volatile Map<String, HModule> byCleanName = Map.of();

   private CosmeticPreviewBridge() {
   }

   public static byte[] render(String moduleName, int size) {
      return renderFor(null, moduleName, size);
   }

   /**
    * Preview for a cosmetic module from the Purxiy menu. The octo module is matched directly,
    * so cleaned Purxiy names like "Fire Bandana" still find their full OctoClient cosmetic.
    */
   public static byte[] renderFor(Object octo, String moduleName, int size) {
      if (octo == null && (moduleName == null || moduleName.isBlank())) {
         return null;
      }

      int wanted = Math.max(48, Math.min(512, size));
      String name = moduleName == null ? "" : moduleName;
      Object[] resolved = resolve(octo, name);
      HModule module = (HModule)resolved[0];
      CosmeticCatalog.Entry entry = (CosmeticCatalog.Entry)resolved[1];
      String base = entry != null ? entry.key() : (module != null && module.name != null ? module.name : name);
      String key = base + "|" + wanted;
      byte[] cached = CACHE.get(key);
      if (cached != null) {
         return cached;
      }
      if (FAILED.contains(key)) {
         return null;
      }

      try {
         byte[] png = renderEntry(entry, wanted);
         if (png == null && module != null && LegacyPreviewRenderer.supports(module)) {
            png = LegacyPreviewRenderer.render(module, wanted);
         }
         if (png == null && entry != null) {
            png = CatalogPreviewRenderer.textureCard(entry, wanted);
         }
         if (png == null && entry != null && entry.texturePath() != null && !entry.texturePath().isEmpty()) {
            try (InputStream in = ExternalCosmetics.open("/assets/octoclient/textures/cosmetics/" + entry.texturePath())) {
               if (in != null) {
                  png = in.readAllBytes();
               }
            }
         }
         if (png == null) {
            FAILED.add(key);
            return null;
         }
         if (CACHE.size() > 512) {
            CACHE.clear();
         }
         CACHE.put(key, png);
         return png;
      } catch (Throwable failure) {
         FAILED.add(key);
         return null;
      }
   }

   private static byte[] renderEntry(CosmeticCatalog.Entry entry, int size) {
      if (entry == null) {
         return null;
      }

      return switch (entry.kind()) {
         case CAPE -> CatalogPreviewRenderer.capes(entry, size);
         case WINGS -> CatalogPreviewRenderer.wings(entry, size);
         case BANDANA -> CatalogPreviewRenderer.bandanas(entry, size);
         default -> entry.modelPaths().isEmpty() ? null : CatalogPreviewRenderer.model(entry, size);
      };
   }

   private static Object[] resolve(Object octo, String name) {
      HModule module = octo == null ? null : findModule(octo);
      CosmeticCatalog.Entry entry = entryOf(octo);
      if (module == null && !name.isBlank()) {
         module = find(name);
      }
      if (entry == null && module != null) {
         entry = CosmeticPreview.entryFor(module);
      }
      return new Object[]{module, entry};
   }

   private static HModule findModule(Object octo) {
      List<HModule> all = HeriumModules.all();
      for (HModule module : all) {
         if (module != null && module.backing == octo) {
            return module;
         }
      }
      return null;
   }

   private static CosmeticCatalog.Entry entryOf(Object octo) {
      if (octo == null) {
         return null;
      }

      try {
         Method method = ENTRY_METHODS.computeIfAbsent(octo.getClass(), type -> {
            try {
               Method found = type.getMethod("entry");
               found.setAccessible(true);
               return found;
            } catch (Throwable ignored) {
               return null;
            }
         });
         if (method == null) {
            return null;
         }
         Object value = method.invoke(octo);
         return value instanceof CosmeticCatalog.Entry entry ? entry : null;
      } catch (Throwable ignored) {
         return null;
      }
   }

   /** True if the module card of this module should draw its background. */
   public static boolean cardBackground(String moduleName) {
      if (moduleName == null || moduleName.isBlank()) {
         return true;
      }
      try {
         HModule module = find(moduleName);
         return module == null || module.cardBackgroundEnabled();
      } catch (Throwable failure) {
         return true;
      }
   }

   private static void ensureIndex() {
      List<HModule> all = HeriumModules.all();
      if (all == indexedFrom) {
         return;
      }

      synchronized (CosmeticPreviewBridge.class) {
         if (all == indexedFrom) {
            return;
         }

         Map<String, HModule> exact = new HashMap<>(all.size() * 2);
         Map<String, HModule> loose = new HashMap<>(all.size() * 2);
         Map<String, HModule> clean = new HashMap<>(all.size() * 2);
         for (HModule module : all) {
            if (module.name == null) {
               continue;
            }

            exact.putIfAbsent(module.name.toLowerCase(Locale.ROOT), module);
            loose.putIfAbsent(normalize(module.name), module);
            String cleanName = cleanName(module.name);
            clean.putIfAbsent(cleanName.toLowerCase(Locale.ROOT), module);
            clean.putIfAbsent(normalize(cleanName), module);
         }

         byLowerName = exact;
         byNormalizedName = loose;
         byCleanName = clean;
         indexedFrom = all;
      }
   }

   private static String cleanName(String name) {
      String clean = name;
      int hash = clean.lastIndexOf(" (#");
      if (hash > 0 && clean.endsWith(")")) {
         clean = clean.substring(0, hash);
      }
      int colon = clean.indexOf(": ");
      if (colon > 0 && clean.substring(0, colon).equals(clean.substring(0, colon).toUpperCase(Locale.ROOT))) {
         clean = clean.substring(colon + 2);
      }
      return clean.trim();
   }

   private static HModule find(String moduleName) {
      ensureIndex();
      HModule exact = byLowerName.get(moduleName.toLowerCase(Locale.ROOT));
      if (exact != null) {
         return exact;
      }

      String key = normalize(moduleName);
      HModule loose = key.isEmpty() ? null : byNormalizedName.get(key);
      if (loose != null) {
         return loose;
      }

      HModule clean = byCleanName.get(moduleName.toLowerCase(Locale.ROOT));
      if (clean != null) {
         return clean;
      }

      String cleanKey = normalize(moduleName);
      return cleanKey.isEmpty() ? null : byCleanName.get(cleanKey);
   }

   private static String normalize(String value) {
      if (value == null) {
         return "";
      }

      StringBuilder out = new StringBuilder(value.length());
      for (int i = 0; i < value.length(); i++) {
         char c = Character.toLowerCase(value.charAt(i));
         if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9') {
            out.append(c);
         }
      }

      return out.toString();
   }
}
