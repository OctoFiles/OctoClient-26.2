package com.nnpg.glazed.antivanish;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class SmoothRoundRect {
   private static final int SUPER = 4;
   private static final float AA_GUI = 1.35F;
   private static final int MAX_CACHE = 48;
   private static final int CACHE_VER = 2;
   private static final Map<SmoothRoundRect.CacheKey, SmoothRoundRect.Entry> CACHE = new LinkedHashMap<SmoothRoundRect.CacheKey, SmoothRoundRect.Entry>(
      64, 0.75F, true
   ) {
      @Override
      protected boolean removeEldestEntry(java.util.Map.Entry<SmoothRoundRect.CacheKey, SmoothRoundRect.Entry> eldest) {
         if (this.size() <= 48) {
            return false;
         } else {
            SmoothRoundRect.evict(eldest.getValue());
            return true;
         }
      }
   };

   private SmoothRoundRect() {
   }

   public static void draw(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int argb) {
      Minecraft mc = Minecraft.getInstance();
      if (w > 0 && h > 0 && mc != null) {
         int r = Math.max(2, Math.min(radius, Math.min(w, h) / 2));
         SmoothRoundRect.CacheKey key = new SmoothRoundRect.CacheKey(2, w, h, r, argb);
         SmoothRoundRect.Entry entry = CACHE.get(key);
         if (entry == null) {
            entry = create(key);
            if (entry != null) {
               CACHE.put(key, entry);
            }
         }

         if (entry != null && entry.id != null) {
            g.blit(RenderPipelines.GUI_TEXTURED, entry.id, x, y, 0.0F, 0.0F, w, h, entry.texW, entry.texH, entry.texW, entry.texH);
         } else {
            g.fill(x, y, x + w, y + h, argb);
         }
      }
   }

   public static void clear() {
      for (SmoothRoundRect.Entry entry : CACHE.values()) {
         evict(entry);
      }

      CACHE.clear();
   }

   private static void evict(SmoothRoundRect.Entry e) {
      if (e != null) {
         try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && e.id != null) {
               mc.getTextureManager().release(e.id);
            }
         } catch (Throwable var3) {
         }

         try {
            if (e.texture != null) {
               e.texture.close();
            }
         } catch (Throwable var2) {
         }
      }
   }

   private static SmoothRoundRect.Entry create(SmoothRoundRect.CacheKey key) {
      try {
         int srcA = key.argb >>> 24 & 0xFF;
         int srcR = key.argb >>> 16 & 0xFF;
         int srcG = key.argb >>> 8 & 0xFF;
         int srcB = key.argb & 0xFF;
         int tw = key.w * 4;
         int th = key.h * 4;
         float rw = (float)key.w;
         float rh = (float)key.h;
         float rr = (float)key.r;
         NativeImage image = new NativeImage(tw, th, true);

         for (int py = 0; py < th; py++) {
            for (int px = 0; px < tw; px++) {
               float gx = ((float)px + 0.5F) / 4.0F;
               float gy = ((float)py + 0.5F) / 4.0F;
               float sd = sdRoundRect(gx, gy, rw, rh, rr);
               float cover = smoothstep(1.35F, -1.35F, sd);
               if (cover <= 0.002F) {
                  image.setPixelABGR(px, py, 0);
               } else {
                  int a = Math.max(0, Math.min(255, Math.round((float)srcA * cover)));
                  image.setPixelABGR(px, py, a << 24 | srcB << 16 | srcG << 8 | srcR);
               }
            }
         }

         String name = "rrv2_" + Integer.toHexString(key.hashCode());
         SmoothRoundRect.LinearDynamicTexture texture = new SmoothRoundRect.LinearDynamicTexture(() -> name, image);
         Identifier id = Identifier.fromNamespaceAndPath("glazed", "dynamic/" + name);
         Minecraft.getInstance().getTextureManager().register(id, texture);
         return new SmoothRoundRect.Entry(id, texture, tw, th);
      } catch (Throwable var18) {
         return null;
      }
   }

   private static float sdRoundRect(float x, float y, float w, float h, float r) {
      float px = x - w * 0.5F;
      float py = y - h * 0.5F;
      float bx = w * 0.5F;
      float by = h * 0.5F;
      float qx = Math.abs(px) - bx + r;
      float qy = Math.abs(py) - by + r;
      float mx = Math.max(qx, 0.0F);
      float my = Math.max(qy, 0.0F);
      return (float)Math.sqrt((double)(mx * mx + my * my)) + Math.min(Math.max(qx, qy), 0.0F) - r;
   }

   private static float smoothstep(float edge0, float edge1, float x) {
      float t = Math.max(0.0F, Math.min(1.0F, (x - edge0) / (edge1 - edge0)));
      return t * t * (3.0F - 2.0F * t);
   }

   private static record CacheKey(int ver, int w, int h, int r, int argb) {
   }

   private static final class Entry {
      private final Identifier id;
      private final DynamicTexture texture;
      private final int texW;
      private final int texH;

      private Entry(Identifier id, DynamicTexture texture, int texW, int texH) {
         this.id = id;
         this.texture = texture;
         this.texW = texW;
         this.texH = texH;
      }
   }

   private static final class LinearDynamicTexture extends DynamicTexture {
      private LinearDynamicTexture(Supplier<String> name, NativeImage image) {
         super(name, image);
         this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
      }
   }
}
