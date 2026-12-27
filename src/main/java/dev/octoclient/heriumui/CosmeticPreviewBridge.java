package dev.octoclient.heriumui;

import dev.octoclient.config.ExternalCosmetics;
import dev.octoclient.module.cosmetics.CosmeticCatalog;
import dev.octoclient.render.CatalogPreviewRenderer;
import java.io.InputStream;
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
   private static volatile Object indexedFrom;
   private static volatile Map<String, HModule> byLowerName = Map.of();
   private static volatile Map<String, HModule> byNormalizedName = Map.of();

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
         for (HModule module : all) {
            if (module.name == null) {
               continue;
            }

            exact.putIfAbsent(module.name.toLowerCase(Locale.ROOT), module);
            loose.putIfAbsent(normalize(module.name), module);
         }

         byLowerName = exact;
         byNormalizedName = loose;
         indexedFrom = all;
      }
   }

   private static HModule find(String moduleName) {
      ensureIndex();
      HModule exact = byLowerName.get(moduleName.toLowerCase(Locale.ROOT));
      if (exact != null) {
         return exact;
      }

      String key = normalize(moduleName);
      return key.isEmpty() ? null : byNormalizedName.get(key);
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
