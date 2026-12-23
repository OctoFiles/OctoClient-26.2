package dev.octoclient.heriumui;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

final class SharpTexture {
   private static final float STEP = 0.84F;
   private final Identifier source;
   private final String key;
   private final Map<Integer, Identifier> levels = new HashMap<>();
   private final Map<Integer, int[]> sizes = new HashMap<>();
   private NativeImage image;
   private boolean failed;

   SharpTexture(String path) {
      this.source = Identifier.fromNamespaceAndPath("sober", path);
      this.key = path.replace('/', '_').replace(".png", "");
   }

   private boolean load() {
      if (this.image != null) {
         return true;
      }

      if (this.failed) {
         return false;
      }

      try (InputStream stream = Minecraft.getInstance().getResourceManager().open(this.source)) {
         this.image = NativeImage.read(stream);
         return true;
      } catch (Exception e) {
         this.failed = true;
         System.err.println("HeriumUI: could not load " + this.source + ": " + e);
         return false;
      }
   }

   float aspect() {
      return this.load() ? (float)this.image.getHeight() / this.image.getWidth() : 1.0F;
   }

   void draw(GuiGraphics context, float x, float y, float w, float h, int color) {
      this.draw(context, x, y, w, h, w, color);
   }

   void draw(GuiGraphics context, float x, float y, float w, float h, float levelWidth, int color) {
      if (color >>> 24 != 0 && !(w <= 0.0F) && !(h <= 0.0F) && this.load()) {
         Matrix3x2fStack matrices = context.pose();
         float scale = (float)Math.sqrt(matrices.m00() * matrices.m00() + matrices.m01() * matrices.m01());
         float pixels = levelWidth * scale * Minecraft.getInstance().getWindow().getGuiScale();
         int level = pixels >= this.image.getWidth() ? 0 : Math.max(0, (int)Math.floor(Math.log(pixels / this.image.getWidth()) / Math.log(0.84F)));
         Identifier id = this.levels.get(level);
         if (id == null) {
            id = this.create(level);
         }

         int[] size = this.sizes.get(level);
         matrices.pushMatrix();
         matrices.translate(x, y);
         matrices.scale(w / size[0], h / size[1]);
         context.blit(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0.0F, 0.0F, size[0], size[1], size[0], size[1], size[0], size[1], color);
         matrices.popMatrix();
      }
   }

   private Identifier create(int level) {
      int w = Math.max(1, Math.round(this.image.getWidth() * (float)Math.pow(0.84F, level)));
      int h = Math.max(1, Math.round(this.image.getHeight() * (float)Math.pow(0.84F, level)));
      NativeImage scaled;
      if (level == 0) {
         scaled = new NativeImage(this.image.getWidth(), this.image.getHeight(), false);
         scaled.copyFrom(this.image);
         w = this.image.getWidth();
         h = this.image.getHeight();
      } else {
         scaled = downscale(this.image, w, h);
      }

      Identifier id = Identifier.fromNamespaceAndPath("sober", "dynamic/" + this.key + "_" + level);
      Smooth.register(id, scaled);
      this.levels.put(level, id);
      this.sizes.put(level, new int[]{w, h});
      return id;
   }

   static NativeImage downscale(NativeImage source, int width, int height) {
      int sw = source.getWidth();
      int sh = source.getHeight();
      float rx = (float)sw / width;
      float ry = (float)sh / height;
      NativeImage out = new NativeImage(width, height, false);

      for (int oy = 0; oy < height; oy++) {
         float y0 = oy * ry;
         float y1 = y0 + ry;

         for (int ox = 0; ox < width; ox++) {
            float x0 = ox * rx;
            float x1 = x0 + rx;
            double a = 0.0;
            double r = 0.0;
            double g = 0.0;
            double b = 0.0;
            double total = 0.0;

            for (int sy = (int)y0; sy < Math.min(sh, (int)Math.ceil(y1)); sy++) {
               float wy = Math.min(y1, sy + 1) - Math.max(y0, sy);

               for (int sx = (int)x0; sx < Math.min(sw, (int)Math.ceil(x1)); sx++) {
                  float weight = wy * (Math.min(x1, sx + 1) - Math.max(x0, sx));
                  int argb = source.getPixel(sx, sy);
                  double alpha = (argb >>> 24) / 255.0 * weight;
                  a += alpha;
                  r += (argb >> 16 & 0xFF) * alpha;
                  g += (argb >> 8 & 0xFF) * alpha;
                  b += (argb & 0xFF) * alpha;
                  total += weight;
               }
            }

            if (!(a <= 0.0) && !(total <= 0.0)) {
               int alpha = (int)Math.round(Math.min(1.0, a / total) * 255.0);
               out.setPixel(ox, oy, alpha << 24 | (int)Math.round(r / a) << 16 | (int)Math.round(g / a) << 8 | (int)Math.round(b / a));
            } else {
               out.setPixel(ox, oy, 0);
            }
         }
      }

      return out;
   }
}
