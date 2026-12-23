package dev.octoclient.render;

import dev.octoclient.config.ExternalCosmetics;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class CatalogCapeAnimations {
   private static final String MANIFEST = "/assets/octoclient/cosmetics/animated-capes.txt";
   private static final String SHEET_ROOT = "/assets/octoclient/textures/cosmetic/capes/anim/";
   private static final int SLOWDOWN = 4;
   private static final Map<String, CatalogCapeAnimations.Clip> CLIPS = new HashMap<>();
   private static final Map<String, DynamicTexture> TEXTURES = new HashMap<>();
   private static boolean loaded;

   private CatalogCapeAnimations() {
   }

   private static void ensureLoaded() {
      if (!loaded) {
         loaded = true;

         try (InputStream stream = CatalogCapeAnimations.class.getResourceAsStream(MANIFEST)) {
            if (stream != null) {
               parseManifest(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
            }
         } catch (IOException var14) {
            System.out.println("[OctoClient] Cape-Animationen konnten nicht gelesen werden: " + var14);
         }

         if (ExternalCosmetics.has(MANIFEST)) {
            try (InputStream stream = ExternalCosmetics.open(MANIFEST)) {
               parseManifest(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
               System.out.println("[OctoClient] Phone-Cosmetics: Full-Cape-Animationen geladen");
            } catch (IOException var15) {
               System.out.println("[OctoClient] Phone-Cape-Animationen konnten nicht gelesen werden: " + var15);
            }
         }
      }
   }

   private static void parseManifest(String text) {
      for (String line : text.split("\\n")) {
         String trimmed = line.trim();
         if (!trimmed.isEmpty()) {
            String[] parts = trimmed.split("\\|");
            if (parts.length == 4) {
               try {
                  int frames = Integer.parseInt(parts[2]);
                  int delay = Math.max(20, Integer.parseInt(parts[3]));
                  if (frames > 1) {
                     String file = parts[1];
                     Identifier id = Identifier.fromNamespaceAndPath(
                        "octoclient", "dynamic/capes/sheets/" + file.substring(0, file.length() - 4)
                     );
                     CLIPS.putIfAbsent(parts[0], new CatalogCapeAnimations.Clip(id, file, frames, delay));
                  }
               } catch (NumberFormatException var12) {
               }
            }
         }
      }
   }

   public static CatalogCapeAnimations.Clip clip(String texturePath) {
      ensureLoaded();
      return CLIPS.get(texturePath);
   }

   public static Identifier textureId(String texturePath) {
      CatalogCapeAnimations.Clip clip = clip(texturePath);
      if (clip == null) {
         return null;
      } else {
         Minecraft client = Minecraft.getInstance();
         DynamicTexture texture = TEXTURES.get(texturePath);
         if (texture != null && client.getTextureManager().getTexture(clip.id()) == texture) {
            try {
               texture.getTextureView();
               return clip.id();
            } catch (IllegalStateException var11) {
            }
         }

         try {
            Identifier var7;
            try (InputStream stream = ExternalCosmetics.open("/assets/octoclient/textures/cosmetic/capes/anim/" + clip.file())) {
               if (stream == null) {
                  throw new IOException("Missing cape sheet /assets/octoclient/textures/cosmetic/capes/anim/" + clip.file());
               }

               NativeImage image = NativeImage.read(stream);
               DynamicTexture replacement = new DynamicTexture(() -> "OctoClient cape " + texturePath, image);
               client.getTextureManager().register(clip.id(), replacement);
               TEXTURES.put(texturePath, replacement);
               var7 = clip.id();
            }

            return var7;
         } catch (IOException var10) {
            TEXTURES.remove(texturePath);
            System.out.println("[OctoClient] Cape-Sheet fehlt (" + texturePath + "): " + var10);
            return null;
         }
      }
   }

   public static int slowDelay(int delayMillis) {
      return Math.max(1, delayMillis) * 4;
   }

   public static int frame(CatalogCapeAnimations.Clip clip) {
      long step = System.currentTimeMillis() / (long)slowDelay(clip.delayMillis());
      return Math.floorMod(step, clip.frames());
   }

   public static float sheetV(CatalogCapeAnimations.Clip clip, int frame, float localV) {
      return ((float)frame + localV) / (float)clip.frames();
   }

   public static record Clip(Identifier id, String file, int frames, int delayMillis) {
   }
}
