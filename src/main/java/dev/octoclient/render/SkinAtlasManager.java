package dev.octoclient.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.octoclient.module.render.BadOptimization;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.Identifier;

public final class SkinAtlasManager {
   private static final Identifier ATLAS_ID = Identifier.fromNamespaceAndPath("octoclient", "textures/skin_atlas");
   private static final int CELL_SIZE = 64;
   private static final int ATLAS_SIZE = 2048;
   private static final int CELLS_PER_ROW = 32;
   private static final Map<Identifier, TextureAtlasSprite> SPRITES = new HashMap<>();
   private static DynamicTexture atlas;
   private static SpriteContents spriteContents;
   private static int nextSlot;
   private static boolean failed;

   private SkinAtlasManager() {
   }

   public static Identifier texture(Identifier skinTexture) {
      return sprite(skinTexture) == null ? null : ATLAS_ID;
   }

   public static TextureAtlasSprite sprite(Identifier skinTexture) {
      if (BadOptimization.usesSkinAtlas() && !failed && RenderSystem.isOnRenderThread()) {
         TextureAtlasSprite existing = SPRITES.get(skinTexture);
         if (existing != null) {
            return existing;
         } else if (nextSlot >= 1024) {
            return null;
         } else {
            Minecraft client = Minecraft.getInstance();
            if (atlas == null) {
               createAtlas(client);
            }

            if (!failed && atlas != null) {
               if (client.getTextureManager().getTexture(skinTexture) instanceof DynamicTexture source
                  && source.getTexture() != null
                  && source.getPixels() != null
                  && source.getPixels().getWidth() == 64
                  && source.getPixels().getHeight() == 64) {
                  int slot = nextSlot;
                  int x = slot % 32 * 64;
                  int y = slot / 32 * 64;

                  try {
                     RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(source.getTexture(), atlas.getTexture(), 0, 0, 0, x, y, 64, 64);
                  } catch (RuntimeException var8) {
                     failed = true;
                     System.err.println("[OctoClient] Skin atlas disabled after a texture-copy failure: " + var8);
                     return null;
                  }

                  TextureAtlasSprite sprite = new SkinAtlasManager.AtlasSprite(x, y);
                  SPRITES.put(skinTexture, sprite);
                  nextSlot++;
                  return sprite;
               }

               return null;
            } else {
               return null;
            }
         }
      } else {
         return null;
      }
   }

   private static void createAtlas(Minecraft client) {
      NativeImage pixels = new NativeImage(Format.RGBA, 2048, 2048, false);
      pixels.fillRect(0, 0, 2048, 2048, 0);
      atlas = new DynamicTexture(() -> "OctoClient skin atlas", pixels);
      client.getTextureManager().register(ATLAS_ID, atlas);
      NativeImage spriteImage = new NativeImage(Format.RGBA, 64, 64, false);
      spriteImage.fillRect(0, 0, 64, 64, 0);
      spriteContents = new SpriteContents(ATLAS_ID, new FrameSize(64, 64), spriteImage);
   }

   private static final class AtlasSprite extends TextureAtlasSprite {
      private AtlasSprite(int x, int y) {
         super(SkinAtlasManager.ATLAS_ID, SkinAtlasManager.spriteContents, x, y, 2048, 2048, 0);
      }
   }
}
