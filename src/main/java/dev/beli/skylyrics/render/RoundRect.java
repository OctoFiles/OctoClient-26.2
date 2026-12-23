package dev.beli.skylyrics.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

final class RoundRect {
   private static final int[] SIZES = new int[]{4, 8, 16, 32, 64, 128};
   private static final Identifier[] IDS = new Identifier[SIZES.length];
   private static final RoundRect.ToGui TO_GUI = new RoundRect.ToGui();

   private RoundRect() {
   }

   static void draw(GuiGraphicsExtractor g, float x, float y, float w, float h, float r, int color) {
      if (color >>> 24 != 0 && !(w <= 0.0F) && !(h <= 0.0F)) {
         int x0 = Math.round(x);
         int y0 = Math.round(y);
         int x1 = Math.round(x + w);
         int y1 = Math.round(y + h);
         int c = corner(x1 - x0, y1 - y0, r);
         int i = sizeIndex(c);
         Identifier id = c <= 0 ? null : texture(i);
         if (id == null) {
            g.fill(x0, y0, x1, y1, color);
         } else {
            RoundRect.ToGui out = TO_GUI;
            out.g = g;
            out.id = id;
            out.t = 2 * SIZES[i];
            out.color = color;

            try {
               pieces(x0, y0, x1, y1, c, SIZES[i], out);
            } finally {
               out.g = null;
            }
         }
      }
   }

   static void pieces(int x0, int y0, int x1, int y1, int c, int q, RoundRect.Pieces out) {
      boolean meetX = x1 - c == x0 + c;
      boolean meetY = y1 - c == y0 + c;
      if (meetX && meetY) {
         out.disc(x0, y0, 2 * c, 2 * c, 0, 0, 2 * q, 2 * q);
      } else if (meetY) {
         out.disc(x0, y0, c, 2 * c, 0, 0, q, 2 * q);
         out.disc(x1 - c, y0, c, 2 * c, q, 0, q, 2 * q);
         out.fill(x0 + c, y0, x1 - c, y1);
      } else if (meetX) {
         out.disc(x0, y0, 2 * c, c, 0, 0, 2 * q, q);
         out.disc(x0, y1 - c, 2 * c, c, 0, q, 2 * q, q);
         out.fill(x0, y0 + c, x1, y1 - c);
      } else {
         out.disc(x0, y0, c, c, 0, 0, q, q);
         out.disc(x1 - c, y0, c, c, q, 0, q, q);
         out.disc(x0, y1 - c, c, c, 0, q, q, q);
         out.disc(x1 - c, y1 - c, c, c, q, q, q, q);
         if (x1 - c > x0 + c) {
            out.fill(x0 + c, y0, x1 - c, y1);
         }

         if (y1 - c > y0 + c) {
            out.fill(x0, y0 + c, x0 + c, y1 - c);
            out.fill(x1 - c, y0 + c, x1, y1 - c);
         }
      }
   }

   static int corner(int w, int h, float r) {
      return Math.min(Math.round(r), Math.min(w, h) / 2);
   }

   static int quarter(int c) {
      return SIZES[sizeIndex(c)];
   }

   static int sizeIndex(int radius) {
      for (int i = 0; i < SIZES.length; i++) {
         if (SIZES[i] >= radius) {
            return i;
         }
      }

      return SIZES.length - 1;
   }

   static float coverage(int px, int py, int diameter) {
      float c = (float)diameter / 2.0F;
      float rr = c * c;
      int inside = 0;

      for (int sy = 0; sy < 4; sy++) {
         for (int sx = 0; sx < 4; sx++) {
            float dx = (float)px + ((float)sx + 0.5F) / 4.0F - c;
            float dy = (float)py + ((float)sy + 0.5F) / 4.0F - c;
            if (dx * dx + dy * dy <= rr) {
               inside++;
            }
         }
      }

      return (float)inside / 16.0F;
   }

   static int[] cornerPixels(int i) {
      int d = 2 * SIZES[i];
      int[] pixels = new int[d * d];

      for (int py = 0; py < d; py++) {
         for (int px = 0; px < d; px++) {
            pixels[py * d + px] = Math.round(coverage(px, py, d) * 255.0F) << 24 | 16777215;
         }
      }

      return pixels;
   }

   static int sizeCount() {
      return SIZES.length;
   }

   @Nullable
   private static Identifier texture(int i) {
      Identifier id = IDS[i];
      if (id != null) {
         return id;
      } else if (!RenderSystem.isOnRenderThread()) {
         return null;
      } else {
         int d = 2 * SIZES[i];
         int[] pixels = cornerPixels(i);
         NativeImage image = new NativeImage(d, d, false);

         for (int py = 0; py < d; py++) {
            for (int px = 0; px < d; px++) {
               image.setPixel(px, py, pixels[py * d + px]);
            }
         }

         id = Identifier.fromNamespaceAndPath("skylyrics", "dynamic/round_" + d);
         Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "SkyLyrics round corner", image) {
            {
               this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
            }
         });
         IDS[i] = id;
         return id;
      }
   }

   interface Pieces {
      void disc(int var1, int var2, int var3, int var4, int var5, int var6, int var7, int var8);

      void fill(int var1, int var2, int var3, int var4);
   }

   private static final class ToGui implements RoundRect.Pieces {
      GuiGraphicsExtractor g;
      Identifier id;
      int t;
      int color;

      @Override
      public void disc(int x, int y, int w, int h, int u, int v, int uw, int vh) {
         this.g.blit(RenderPipelines.GUI_TEXTURED, this.id, x, y, (float)u, (float)v, w, h, uw, vh, this.t, this.t, this.color);
      }

      @Override
      public void fill(int x0, int y0, int x1, int y1) {
         this.g.fill(x0, y0, x1, y1, this.color);
      }
   }
}
