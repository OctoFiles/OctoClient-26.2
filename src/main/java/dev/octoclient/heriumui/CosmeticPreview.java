package dev.octoclient.heriumui;

import com.mojang.blaze3d.platform.NativeImage;
import dev.octoclient.config.ExternalCosmetics;
import dev.octoclient.module.cosmetics.CatalogCosmetic;
import dev.octoclient.module.cosmetics.CosmeticCatalog;
import dev.octoclient.module.cosmetics.CosmeticKind;
import dev.octoclient.module.cosmetics.CosmeticPart;
import dev.octoclient.render.CatalogPreviewRenderer;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Renders previews of cosmetics off the render thread. Shows the cosmetic alone, without a player skin. */
final class CosmeticPreview {
   private static final int THUMB = 96;
   private static final int LARGE = 256;
   private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();
   private static final Set<String> QUEUED = ConcurrentHashMap.newKeySet();
   private static final AtomicInteger TEXTURE_IDS = new AtomicInteger();
   private static final Map<String, NativeImage> READY = new ConcurrentHashMap<>();
   private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(task -> {
      Thread thread = new Thread(task, "octoclient-cosmetic-preview");
      thread.setDaemon(true);
      return thread;
   });
   private static final Map<String, Preview> CACHE = new LinkedHashMap<>(16, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Map.Entry<String, Preview> eldest) {
         if (this.size() > 256) {
            try {
               Minecraft.getInstance().getTextureManager().release(eldest.getValue().id());
            } catch (Throwable ignored) {
            }
            return true;
         }
         return false;
      }
   };
   private static final Map<Object, CosmeticKind> KIND_CACHE = new IdentityHashMap<>();

   private CosmeticPreview() {
   }

   record Preview(Identifier id, int width, int height) {
   }

   /** Kind of a cosmetic module, also for Purxiy modules that do not implement CosmeticPart. */
   static CosmeticKind kindFor(HModule module) {
      if (module == null) {
         return null;
      }

      if (module.backing instanceof CosmeticPart part) {
         return part.kind();
      }

      if (module.backing instanceof CatalogCosmetic catalog) {
         return catalog.entry().kind();
      }

      CosmeticKind cached = KIND_CACHE.get(module.backing);
      if (cached != null) {
         return cached;
      }

      CosmeticKind guessed = guessKind(module.name);
      if (guessed != null) {
         KIND_CACHE.put(module.backing, guessed);
      }
      return guessed;
   }

   private static CosmeticKind guessKind(String moduleName) {
      String name = moduleName.toLowerCase(Locale.ROOT);
      if (name.contains("bandana")) {
         return CosmeticKind.BANDANA;
      } else if (name.contains("cape") || name.contains("skin")) {
         return CosmeticKind.CAPE;
      } else if (name.contains("wing")) {
         return CosmeticKind.WINGS;
      } else if (name.contains("hat") || name.contains("halo")) {
         return CosmeticKind.HAT;
      } else if (name.contains("aura") || name.contains("trail") || name.contains("jump")) {
         return CosmeticKind.AURA;
      } else if (name.contains("knive") || name.contains("accessory")) {
         return CosmeticKind.ACCESSORY;
      } else if (name.contains("pet")) {
         return CosmeticKind.PET;
      } else if (name.contains("shield")) {
         return CosmeticKind.SHIELD;
      } else {
         return name.contains("tag") || name.contains("name") ? CosmeticKind.NAMETAG : null;
      }
   }

   /** Catalog entry of this module, or null for old cosmetics without a catalog item. */
   static CosmeticCatalog.Entry entryFor(HModule module) {
      return module != null && module.backing instanceof CatalogCosmetic catalog ? catalog.entry() : null;
   }

   /** True if the item has its own 3D model that can be shown without a player. */
   static boolean showsModel(HModule module) {
      CosmeticCatalog.Entry entry = entryFor(module);
      return entry != null ? hasOwnModel(entry) : LegacyPreviewRenderer.supports(module);
   }

   private static String legacyKey(HModule module, int size) {
      return "legacy:" + module.name + "|" + size;
   }

   /** Preview at thumbnail or large size: the cosmetic alone, no player skin. */
   /** Registers a small number of finished previews per frame so texture uploads do not stall the menu. */
   static void pump() {
      drainReady(2);
   }

   static Preview forModule(HModule module, int size) {
      if (module == null) {
         return null;
      }

      int wanted = size > THUMB + 16 ? LARGE : THUMB;
      CosmeticCatalog.Entry entry = entryFor(module);
      String key;
      if (entry != null) {
         key = key(entry, wanted);
      } else if (LegacyPreviewRenderer.supports(module)) {
         key = legacyKey(module, wanted);
      } else {
         return null;
      }

      Preview cached = CACHE.get(key);
      if (cached != null) {
         return cached;
      }

      cached = CACHE.get(key);
      if (cached == null && !FAILED.contains(key)) {
         if (entry != null) {
            queue(entry, wanted, key);
         } else {
            queueLegacy(module, wanted, key);
         }
      }

      return cached;
   }

   private static String key(CosmeticCatalog.Entry entry, int size) {
      boolean model = hasOwnModel(entry);
      return model ? entry.key() + "|" + size : entry.key() + "|tex";
   }

   private static boolean hasOwnModel(CosmeticCatalog.Entry entry) {
      CosmeticKind kind = entry.kind();
      if (entry.modelPaths().isEmpty()) {
         return kind == CosmeticKind.CAPE;
      }
      return true;
   }

   private static void queue(CosmeticCatalog.Entry entry, int size, String key) {
      if (CACHE.containsKey(key) || READY.containsKey(key) || FAILED.contains(key) || QUEUED.size() >= 8 || !QUEUED.add(key)) {
         return;
      }

      WORKER.submit(() -> {
         try {
            byte[] png = null;
            if (hasOwnModel(entry)) {
               png = switch (entry.kind()) {
                  case CAPE -> CatalogPreviewRenderer.capes(entry, size);
                  case WINGS -> CatalogPreviewRenderer.wings(entry, size);
                  case BANDANA -> CatalogPreviewRenderer.bandanas(entry, size);
                  default -> CatalogPreviewRenderer.model(entry, size);
               };
            }

            if (png == null) {
               png = rawTexture(entry);
            }

            if (png == null) {
               FAILED.add(key);
               return;
            }

            NativeImage image = NativeImage.read(new ByteArrayInputStream(png));
            READY.put(key, image);
         } catch (Throwable failure) {
            FAILED.add(key);
            System.err.println("[OctoClient] could not render cosmetic preview " + key + ": " + failure);
         } finally {
            QUEUED.remove(key);
         }
      });
   }

   private static void queueLegacy(HModule module, int size, String key) {
      if (CACHE.containsKey(key) || READY.containsKey(key) || FAILED.contains(key) || QUEUED.size() >= 8 || !QUEUED.add(key)) {
         return;
      }

      WORKER.submit(() -> {
         try {
            byte[] png = LegacyPreviewRenderer.render(module, size);
            if (png == null) {
               FAILED.add(key);
               return;
            }
            NativeImage image = NativeImage.read(new ByteArrayInputStream(png));
            READY.put(key, image);
         } catch (Throwable failure) {
            FAILED.add(key);
            System.err.println("[OctoClient] could not render legacy cosmetic preview " + key + ": " + failure);
         } finally {
            QUEUED.remove(key);
         }
      });
   }

   private static void drainReady(int limit) {
      if (READY.isEmpty()) {
         return;
      }

      int done = 0;
      for (String key : READY.keySet()) {
         if (done >= limit) {
            break;
         }

         NativeImage image = READY.remove(key);
         if (image == null) {
            continue;
         }

         done++;

         if (CACHE.containsKey(key)) {
            image.close();
            continue;
         }

         try {
            Identifier id = Identifier.fromNamespaceAndPath("sober", "dynamic/cos_preview/" + TEXTURE_IDS.incrementAndGet());
            Smooth.register(id, image);
            CACHE.put(key, new Preview(id, image.getWidth(), image.getHeight()));
         } catch (Throwable failure) {
            image.close();
            System.err.println("[OctoClient] could not register cosmetic preview " + key + ": " + failure);
         }
      }
   }

   private static byte[] rawTexture(CosmeticCatalog.Entry entry) {
      try (InputStream stream = ExternalCosmetics.openIfPresent("/assets/octoclient/textures/cosmetics/" + entry.texturePath())) {
         return stream == null ? null : stream.readAllBytes();
      } catch (Throwable failure) {
         return null;
      }
   }
}
