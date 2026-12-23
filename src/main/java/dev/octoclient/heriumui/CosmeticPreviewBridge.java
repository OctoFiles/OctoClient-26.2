package dev.octoclient.heriumui;

import dev.octoclient.config.ExternalCosmetics;
import dev.octoclient.module.cosmetics.CosmeticCatalog;
import dev.octoclient.render.CatalogPreviewRenderer;
import java.io.InputStream;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Renders rich cosmetic previews (3D model or framed texture) as PNG bytes for the Purxiy menu. */
public final class CosmeticPreviewBridge {
   private static final Map<String, byte[]> CACHE = new ConcurrentHashMap<>();
   private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();

   private CosmeticPreviewBridge() {
   }

   public static byte[] render(String moduleName, int size) {
      if (moduleName == null || moduleName.isBlank()) {
         return null;
      }

      int wanted = Math.max(48, Math.min(512, size));
      String key = moduleName + "|" + wanted;
      byte[] cached = CACHE.get(key);
      if (cached != null) {
         return cached;
      }
      if (FAILED.contains(key)) {
         return null;
      }

      try {
         HModule module = find(moduleName);
         if (module == null) {
            FAILED.add(key);
            return null;
         }

         CosmeticCatalog.Entry entry = CosmeticPreview.entryFor(module);
         byte[] png = null;
         if (entry != null && (entry.kind().name().equals("CAPE") || !entry.modelPaths().isEmpty())) {
            png = switch (entry.kind()) {
               case CAPE -> CatalogPreviewRenderer.capes(entry, wanted);
               case WINGS -> CatalogPreviewRenderer.wings(entry, wanted);
               case BANDANA -> CatalogPreviewRenderer.bandanas(entry, wanted);
               default -> CatalogPreviewRenderer.model(entry, wanted);
            };
         }
         if (png == null && LegacyPreviewRenderer.supports(module)) {
            png = LegacyPreviewRenderer.render(module, wanted);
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
         if (CACHE.size() > 256) {
            CACHE.clear();
         }
         CACHE.put(key, png);
         return png;
      } catch (Throwable failure) {
         FAILED.add(key);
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

   private static HModule find(String moduleName) {
      HModule loose = null;
      for (HModule module : HeriumModules.all()) {
         if (module.name.equalsIgnoreCase(moduleName)) {
            return module;
         }
         if (loose == null && normalize(module.name).equals(normalize(moduleName))) {
            loose = module;
         }
      }
      return loose;
   }

   private static String normalize(String value) {
      return value == null ? "" : value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
   }
}
