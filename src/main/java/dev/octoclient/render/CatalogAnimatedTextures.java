package dev.octoclient.render;

import com.mojang.blaze3d.platform.NativeImage;
import dev.octoclient.config.ExternalCosmetics;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Plays the bundled vertical frame strips for catalog cosmetics that have an animated source texture.
 * Manifest: /assets/octoclient/cosmetics/animated-catalog.txt with lines texturePath|file|frames|delayMillis.
 * Frames are stored as plain pixel arrays, because DynamicTexture owns and closes its NativeImage.
 */
public final class CatalogAnimatedTextures {
   private static final String MANIFEST = "/assets/octoclient/cosmetics/animated-catalog.txt";
   private static final String SHEET_ROOT = "/assets/octoclient/textures/cosmetic/catalog_anim/";
   private static final Map<String, CatalogAnimatedTextures.Clip> CLIPS = new HashMap<>();
   private static final Map<String, CatalogAnimatedTextures.Active> ACTIVE = new HashMap<>();
   private static final List<CatalogAnimatedTextures.Active> TICKING = new ArrayList<>();
   private static boolean loaded;
   private static boolean initialized;

   private CatalogAnimatedTextures() {
   }

   private static void ensureLoaded() {
      if (!loaded) {
         loaded = true;

         try (InputStream stream = CatalogAnimatedTextures.class.getResourceAsStream(MANIFEST)) {
            if (stream != null) {
               parseManifest(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            }
         } catch (IOException var14) {
            System.out.println("[OctoClient] Catalog-Animationen konnten nicht gelesen werden: " + var14);
         }

         if (ExternalCosmetics.has(MANIFEST)) {
            try (InputStream stream = ExternalCosmetics.open(MANIFEST)) {
               parseManifest(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
               System.out.println("[OctoClient] Phone-Cosmetics: Catalog-Animationen geladen");
            } catch (IOException var13) {
               System.out.println("[OctoClient] Phone-Cosmetics: Catalog-Animationen fehlerhaft: " + var13);
            }
         }
      }
   }

   private static void parseManifest(String text) {
      for (String line : text.split("\n")) {
         String trimmed = line.trim();
         if (!trimmed.isEmpty()) {
            String[] parts = trimmed.split("\\|");
            if (parts.length == 4) {
               try {
                  int frames = Integer.parseInt(parts[2]);
                  int delay = Math.max(20, Integer.parseInt(parts[3]));
                  if (frames > 1) {
                     CLIPS.putIfAbsent(parts[0], new CatalogAnimatedTextures.Clip(parts[1], frames, delay));
                  }
               } catch (NumberFormatException var9) {
               }
            }
         }
      }
   }

   public static void initialize() {
      if (!initialized) {
         initialized = true;
         ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
            if (client.gui.screen() != null && client.gui.screen().isPauseScreen()) {
               return;
            }

            for (int i = 0; i < TICKING.size(); i++) {
               TICKING.get(i).tick(client);
            }
         });
         System.out.println("[OctoClient] Catalog-Animationen aktiv");
      }
   }

   public static Identifier textureId(String texturePath) {
      ensureLoaded();
      CatalogAnimatedTextures.Clip clip = CLIPS.get(texturePath);
      if (clip == null) {
         return null;
      }

      Identifier id = Identifier.fromNamespaceAndPath(
         "octoclient", "dynamic/catalog_anim/" + clip.file().substring(0, clip.file().length() - 4)
      );
      Minecraft client = Minecraft.getInstance();
      if (client == null) {
         return id;
      }

      CatalogAnimatedTextures.Active active = ACTIVE.get(texturePath);
      if (active != null) {
         if (client.getTextureManager().getTexture(id) != active.texture) {
            active.register(client);
         } else {
            try {
               active.texture.getTextureView();
            } catch (IllegalStateException var11) {
               active.register(client);
            }
         }

         return id;
      }

      try (InputStream stream = ExternalCosmetics.open(SHEET_ROOT + clip.file())) {
         NativeImage sheet = NativeImage.read(stream);
         int width = sheet.getWidth();
         int frameHeight = sheet.getHeight() / clip.frames();
         if (width <= 0 || frameHeight <= 0) {
            throw new IOException("Bad sheet size " + width + "x" + sheet.getHeight());
         }

         int[][] frames = new int[clip.frames()][];

         for (int i = 0; i < clip.frames(); i++) {
            frames[i] = cutFrame(sheet, width, frameHeight, i * frameHeight);
         }

         sheet.close();
         DynamicTexture texture = new DynamicTexture(() -> "OctoClient catalog anim " + texturePath, toImage(width, frameHeight, frames[0]));
         client.getTextureManager().register(id, texture);
         active = new CatalogAnimatedTextures.Active(clip, id, texture, width, frameHeight, frames);
         ACTIVE.put(texturePath, active);
         TICKING.add(active);
         return id;
      } catch (IOException var12) {
         System.out.println("[OctoClient] Catalog-Animationssheet fehlt (" + texturePath + "): " + var12);
         return null;
      }
   }

   private static int[] cutFrame(NativeImage sheet, int width, int frameHeight, int yOffset) {
      int[] pixels = new int[width * frameHeight];

      for (int y = 0; y < frameHeight; y++) {
         for (int x = 0; x < width; x++) {
            pixels[y * width + x] = sheet.getPixel(x, yOffset + y);
         }
      }

      return pixels;
   }

   private static NativeImage toImage(int width, int height, int[] pixels) {
      NativeImage image = new NativeImage(width, height, false);

      for (int y = 0; y < height; y++) {
         for (int x = 0; x < width; x++) {
            image.setPixel(x, y, pixels[y * width + x]);
         }
      }

      return image;
   }

   private static final class Active {
      private final CatalogAnimatedTextures.Clip clip;
      private final Identifier id;
      private DynamicTexture texture;
      private final int width;
      private final int height;
      private final int[][] frames;
      private int frameIndex;
      private long lastFrameTime = System.currentTimeMillis();

      private Active(CatalogAnimatedTextures.Clip clip, Identifier id, DynamicTexture texture, int width, int height, int[][] frames) {
         this.clip = clip;
         this.id = id;
         this.texture = texture;
         this.width = width;
         this.height = height;
         this.frames = frames;
      }

      private void register(Minecraft client) {
         DynamicTexture replacement = new DynamicTexture(
            () -> "OctoClient catalog anim " + this.id, toImage(this.width, this.height, this.frames[this.frameIndex])
         );
         client.getTextureManager().register(this.id, replacement);
         this.texture = replacement;
      }

      private void tick(Minecraft client) {
         try {
            if (client.getTextureManager().getTexture(this.id) != this.texture) {
               this.register(client);
            }

            long now = System.currentTimeMillis();
            if (now - this.lastFrameTime >= (long)this.clip.delayMillis()) {
               this.lastFrameTime = now;
               this.frameIndex = (this.frameIndex + 1) % this.frames.length;
               this.texture.setPixels(toImage(this.width, this.height, this.frames[this.frameIndex]));
               this.texture.upload();
            }
         } catch (IllegalStateException var3) {
            this.register(client);
         }
      }
   }

   private static record Clip(String file, int frames, int delayMillis) {
   }
}
