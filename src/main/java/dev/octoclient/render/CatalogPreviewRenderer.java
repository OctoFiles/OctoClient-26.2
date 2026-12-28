package dev.octoclient.render;

import dev.octoclient.config.ExternalCosmetics;
import dev.octoclient.module.cosmetics.CosmeticCatalog;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import javax.imageio.ImageIO;

public final class CatalogPreviewRenderer {
   private static final String TEXTURE_ROOT = "/assets/octoclient/textures/cosmetics/";
   private static final int SUPERSAMPLE = 2;
   private static final int CACHE_LIMIT = 48;
   private static final Map<String, byte[]> CACHE = new LinkedHashMap<String, byte[]>(16, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<String, byte[]> eldest) {
         return this.size() > 48;
      }
   };

   private CatalogPreviewRenderer() {
   }

   public static synchronized byte[] wings(CosmeticCatalog.Entry entry, int size) {
      return cached("wings:" + entry.key() + ":" + size, () -> {
         byte[] png = renderWings(entry, size);
         return png != null ? png : renderWingTexture(entry, size);
      });
   }

   /** Wing textures without a 3D model: use one frame of the wing sheet. */
   private static byte[] renderWingTexture(CosmeticCatalog.Entry entry, int size) {
      try (InputStream stream = ExternalCosmetics.open("/assets/octoclient/textures/cosmetics/" + entry.texturePath())) {
         if (stream == null) {
            return null;
         }

         BufferedImage source = ImageIO.read(stream);
         if (source == null || source.getWidth() == 0 || source.getHeight() == 0) {
            return null;
         }

         int w = source.getWidth();
         int h = source.getHeight();
         int[] px = source.getRGB(0, 0, w, h, null, 0, w);
         int y0 = -1;
         int y1 = -1;

         for (int y = 0; y < h; y++) {
            if (!rowEmpty(px, w, y)) {
               if (y0 < 0) {
                  y0 = y;
               }
               y1 = y;
            } else if (y0 >= 0) {
               break;
            }
         }

         if (y0 < 0) {
            return null;
         }

         boolean moreBelow = false;
         for (int y = y1 + 1; y < h; y++) {
            if (!rowEmpty(px, w, y)) {
               moreBelow = true;
               break;
            }
         }

         int x0 = -1;
         int x1 = -1;
         // One square-ish block with no other frames is a UV atlas: use the clean wing part instead.
         if (!moreBelow && y1 - y0 + 1 >= Math.round(w * 0.75F)) {
            x0 = 0;
            x1 = Math.round(w * 0.44F);
            y0 += Math.round((y1 - y0 + 1) * 0.42F);
         } else {
            // Animation strip: only the first frame row, spanning left and right wing.
            for (int x = 0; x < w; x++) {
               for (int y = y0; y <= y1; y++) {
                  int c = px[y * w + x];
                  if ((c >>> 24) > 10 && ((c >> 16 & 0xFF) + (c >> 8 & 0xFF) + (c & 0xFF)) > 30) {
                     if (x0 < 0) {
                        x0 = x;
                     }
                     x1 = x;
                     break;
                  }
               }
            }
         }

         int cw = x1 - x0 + 1;
         int ch = y1 - y0 + 1;
         float scale = (float)(size * 2) / (float)Math.max(cw, ch);
         int outW = Math.max(1, Math.round(cw * scale));
         int outH = Math.max(1, Math.round(ch * scale));
         BufferedImage out = new BufferedImage(outW, outH, 2);
         Graphics2D g = out.createGraphics();
         g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
         g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
         g.drawImage(source.getSubimage(x0, y0, cw, ch), 0, 0, outW, outH, null);
         g.dispose();
         BufferedImage half = new BufferedImage(Math.max(1, outW / 2), Math.max(1, outH / 2), 2);
         Graphics2D g2 = half.createGraphics();
         g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
         g2.drawImage(out, 0, 0, half.getWidth(), half.getHeight(), null);
         g2.dispose();
         try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            ImageIO.write(half, "png", bytes);
            return bytes.toByteArray();
         }
      } catch (IOException | RuntimeException failure) {
         return null;
      }
   }

   private static boolean rowEmpty(int[] px, int w, int y) {
      for (int x = 0; x < w; x++) {
         int c = px[y * w + x];
         if ((c >>> 24) > 10 && ((c >> 16 & 0xFF) + (c >> 8 & 0xFF) + (c & 0xFF)) > 30) {
            return false;
         }
      }
      return true;
   }

   public static synchronized byte[] capes(CosmeticCatalog.Entry entry, int size) {
      return cached("capes:" + entry.key() + ":" + size, () -> renderCapes(entry, size));
   }

   public static synchronized byte[] bandanas(CosmeticCatalog.Entry entry, int size) {
      return cached("bandanas:" + entry.key() + ":" + size, () -> renderBandanas(entry, size));
   }

   /** Renders any modeled cosmetic alone, without a player. */
   public static synchronized byte[] model(CosmeticCatalog.Entry entry, int size) {
      return cached("model:" + entry.key() + ":" + size, () -> renderModel(entry, size));
   }

   /** Plain texture preview for cosmetics without a 3D model: trimmed and scaled to a clean card. */
   public static synchronized byte[] textureCard(CosmeticCatalog.Entry entry, int size) {
      return cached("tex:" + entry.key() + ":" + size, () -> renderTextureCard(entry, size));
   }

   private static byte[] renderTextureCard(CosmeticCatalog.Entry entry, int size) {
      try (InputStream stream = ExternalCosmetics.openIfPresent("/assets/octoclient/textures/cosmetics/" + entry.texturePath())) {
         if (stream == null) {
            return null;
         }

         BufferedImage source = ImageIO.read(stream);
         if (source == null || source.getWidth() == 0 || source.getHeight() == 0) {
            return null;
         }

         int w = source.getWidth();
         int h = source.getHeight();
         // Animated strips: show the first frame.
         if (h > w && h % w == 0) {
            BufferedImage first = new BufferedImage(w, w, 2);
            Graphics2D g = first.createGraphics();
            g.drawImage(source, 0, 0, w, w, 0, 0, w, w, null);
            g.dispose();
            source = first;
            w = source.getWidth();
            h = source.getHeight();
         }

         int[] px = source.getRGB(0, 0, w, h, null, 0, w);
         int minX = w;
         int minY = h;
         int maxX = -1;
         int maxY = -1;
         for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
               if ((px[y * w + x] >>> 24) > 10) {
                  minX = Math.min(minX, x);
                  maxX = Math.max(maxX, x);
                  minY = Math.min(minY, y);
                  maxY = Math.max(maxY, y);
               }
            }
         }
         if (maxX < minX) {
            minX = 0;
            minY = 0;
            maxX = w - 1;
            maxY = h - 1;
         }

         int cw = maxX - minX + 1;
         int ch = maxY - minY + 1;
         int canvas = size * 2;
         float scale = Math.min((float)canvas * 0.9F / cw, (float)canvas * 0.9F / ch);
         int outW = Math.max(1, Math.round(cw * scale));
         int outH = Math.max(1, Math.round(ch * scale));
         BufferedImage big = new BufferedImage(outW, outH, 2);
         Graphics2D g = big.createGraphics();
         g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
         g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
         g.drawImage(source.getSubimage(minX, minY, cw, ch), 0, 0, outW, outH, null);
         g.dispose();
         int[] out = new int[outW * outH];
         big.getRGB(0, 0, outW, outH, out, 0, outW);
         return encode(out, outW, outH);
      } catch (IOException | RuntimeException failure) {
         return null;
      }
   }

   private static float[] rotate(float[] triangles, float yawDegrees, float pitchDegrees) {
      float yaw = (float)Math.toRadians(yawDegrees);
      float pitch = (float)Math.toRadians(pitchDegrees);
      float cy = (float)Math.cos(yaw);
      float sy = (float)Math.sin(yaw);
      float cp = (float)Math.cos(pitch);
      float sp = (float)Math.sin(pitch);
      float[] out = new float[triangles.length];
      for (int i = 0; i < triangles.length; i += 5) {
         float x = triangles[i];
         float y = triangles[i + 1];
         float z = triangles[i + 2];
         float rx = x * cy + z * sy;
         float rz = -x * sy + z * cy;
         float ry = y * cp - rz * sp;
         float rz2 = y * sp + rz * cp;
         out[i] = rx;
         out[i + 1] = ry;
         out[i + 2] = rz2;
         out[i + 3] = triangles[i + 3];
         out[i + 4] = triangles[i + 4];
      }
      return out;
   }

   private static byte[] renderModel(CosmeticCatalog.Entry entry, int size) {
      if (entry.modelPaths().isEmpty()) {
         return null;
      } else {
         float[] mesh = CatalogCosmeticRenderer.previewTriangles(entry);
         CatalogPreviewRenderer.Texture texture = mesh == null ? null : texture(entry);
         if (mesh == null || texture == null) {
            return null;
         } else {
            // Three-quarter view with shading so hats, shields, pets and masks get visible depth.
            float[] turned = rotate(mesh, -26.0F, 12.0F);
            float[] bounds = bounds(turned);
            float spanX = bounds[1] - bounds[0];
            float spanY = bounds[3] - bounds[2];
            if (spanX > 1.0E-4F && spanY > 1.0E-4F) {
               int canvas = size * 2;
               float scale = Math.min((float)canvas * 0.9F / spanX, (float)canvas * 0.9F / spanY);
               return rasterize(
                  turned,
                  canvas,
                  canvas,
                  scale,
                  (float)canvas / 2.0F,
                  (float)canvas / 2.0F,
                  (bounds[0] + bounds[1]) / 2.0F,
                  (bounds[2] + bounds[3]) / 2.0F,
                  1,
                  texture,
                  true
               );
            } else {
               return null;
            }
         }
      }
   }

   private static byte[] cached(String key, CatalogPreviewRenderer.Render render) {
      if (CACHE.containsKey(key)) {
         return CACHE.get(key);
      } else {
         byte[] png = render.render();
         CACHE.put(key, png);
         return png;
      }
   }

   private static byte[] renderWings(CosmeticCatalog.Entry entry, int size) {
      float[] triangles = CatalogCosmeticRenderer.previewTriangles(entry);
      CatalogPreviewRenderer.Texture texture = triangles == null ? null : texture(entry);
      if (texture == null) {
         return null;
      } else {
         float[] bounds = bounds(triangles);
         float halfSpan = Math.max(Math.abs(bounds[0]), Math.abs(bounds[1]));
         float spanY = bounds[3] - bounds[2];
         if (halfSpan > 1.0E-4F && spanY > 1.0E-4F) {
            int canvasWidth = Math.round((float)size * 1.4F) * 2;
            int canvasHeight = size * 2;
            float scale = Math.min((float)canvasWidth * 0.47F / halfSpan, (float)canvasHeight * 0.9F / spanY);
                           return rasterize(
                  triangles,
                  canvasWidth,
                  canvasHeight,
                  scale,
                  (float)canvasWidth / 2.0F,
                  (float)canvasHeight / 2.0F,
                  0.0F,
                  (bounds[2] + bounds[3]) / 2.0F,
                  2,
                  texture,
                  false
               );
         } else {
            return null;
         }
      }
   }

   private static byte[] renderCapes(CosmeticCatalog.Entry entry, int size) {
      if (!entry.modelPaths().isEmpty()) {
         float[] mesh = CatalogCosmeticRenderer.previewTriangles(entry);
         CatalogPreviewRenderer.Texture meshTexture = mesh == null ? null : texture(entry);
         if (mesh != null && meshTexture != null) {
            float[] bounds = bounds(mesh);
            float spanX = bounds[1] - bounds[0];
            float spanY = bounds[3] - bounds[2];
            if (spanX > 1.0E-4F && spanY > 1.0E-4F) {
               int canvas = size * 2;
               float scale = Math.min((float)canvas * 0.9F / spanX, (float)canvas * 0.9F / spanY);
               return rasterize(
                  mesh,
                  canvas,
                  canvas,
                  scale,
                  (float)canvas / 2.0F,
                  (float)canvas / 2.0F,
                  (bounds[0] + bounds[1]) / 2.0F,
                  (bounds[2] + bounds[3]) / 2.0F,
                  1,
                  meshTexture,
                  false
               );
            }
         }
      }

      float[] uv = CatalogCosmeticRenderer.capeUvRect(entry);
      CatalogPreviewRenderer.Texture texture = uv == null ? null : texture(entry);
      if (texture == null) {
         return null;
      } else {
         float u0 = uv[0];
         float v0 = uv[1];
         float u1 = uv[2];
         float v1 = uv[3];
         float artworkWidth = (u1 - u0) * (float)texture.width();
         float artworkHeight = (v1 - v0) * (float)texture.height();
         if (artworkWidth > 1.0F && artworkHeight > 1.0F) {
            float aspect = Math.min(1.45F, Math.max(0.55F, artworkWidth / artworkHeight));
            return renderCapeCloth(u0, v0, u1, v1, aspect, texture, size);
         } else {
            return null;
         }
      }
   }

   /** Hanging cloth cape: curved, folded and seen at a slight angle, so it reads as a cape and not a flat card. */
   private static byte[] renderCapeCloth(float u0, float v0, float u1, float v1, float aspect, CatalogPreviewRenderer.Texture texture, int size) {
      float half = 0.5F * aspect;
      int cols = 10;
      int rows = 14;
      float[] mesh = new float[cols * rows * 6 * 15];
      int index = 0;
      for (int j = 0; j < rows; j++) {
         float f0 = (float)j / (float)rows;
         float f1 = (float)(j + 1) / (float)rows;
         for (int i = 0; i < cols; i++) {
            float g0 = (float)i / (float)cols * 2.0F - 1.0F;
            float g1 = (float)(i + 1) / (float)cols * 2.0F - 1.0F;
            float[] a = capePoint(g0, f0, half, u0, v0, u1, v1);
            float[] b = capePoint(g0, f1, half, u0, v0, u1, v1);
            float[] c = capePoint(g1, f1, half, u0, v0, u1, v1);
            float[] d = capePoint(g1, f0, half, u0, v0, u1, v1);
            index = addCapeTriangle(mesh, index, a, b, c);
            index = addCapeTriangle(mesh, index, a, c, d);
         }
      }

      float cx = 0.0F;
      float cy = 0.0F;
      float cz = 0.0F;
      for (int i = 0; i < mesh.length; i += 5) {
         cx += mesh[i];
         cy += mesh[i + 1];
         cz += mesh[i + 2];
      }
      int count = mesh.length / 5;
      cx /= count;
      cy /= count;
      cz /= count;
      float yaw = (float)Math.toRadians(-24.0);
      float pitch = (float)Math.toRadians(10.0);
      float cosYaw = (float)Math.cos(yaw);
      float sinYaw = (float)Math.sin(yaw);
      float cosPitch = (float)Math.cos(pitch);
      float sinPitch = (float)Math.sin(pitch);
      for (int i = 0; i < mesh.length; i += 5) {
         float x = mesh[i] - cx;
         float y = mesh[i + 1] - cy;
         float z = mesh[i + 2] - cz;
         float rx = x * cosYaw + z * sinYaw;
         float rz = -x * sinYaw + z * cosYaw;
         float ry = y * cosPitch - rz * sinPitch;
         float rz2 = y * sinPitch + rz * cosPitch;
         mesh[i] = rx;
         mesh[i + 1] = ry;
         mesh[i + 2] = rz2;
      }

      float[] bounds = bounds(mesh);
      float spanX = bounds[1] - bounds[0];
      float spanY = bounds[3] - bounds[2];
      if (!(spanX > 1.0E-4F) || !(spanY > 1.0E-4F)) {
         return null;
      }

      int canvas = size * 2;
      float scale = Math.min((float)canvas * 0.9F / spanX, (float)canvas * 0.9F / spanY);
      return rasterize(
         mesh,
         canvas,
         canvas,
         scale,
         (float)canvas / 2.0F,
         (float)canvas / 2.0F,
         (bounds[0] + bounds[1]) / 2.0F,
         (bounds[2] + bounds[3]) / 2.0F,
         1,
         texture,
         true
      );
   }

   private static float[] capePoint(float g, float f, float half, float u0, float v0, float u1, float v1) {
      // Slight shoulder taper, wrapped around the back and with soft vertical folds.
      float x = g * half * (0.9F + 0.1F * f);
      float y = 0.5F - f;
      float z = (1.0F - g * g) * 0.24F;
      z += (float)Math.sin((double)(f * 8.5F + g * 1.3F)) * 0.055F * (0.25F + 0.75F * f);
      z += (float)Math.sin((double)(f * 4.0F)) * 0.09F * f;
      float u = u0 + (g + 1.0F) * 0.5F * (u1 - u0);
      float v = v0 + f * (v1 - v0);
      return new float[]{x, y, z, u, v};
   }

   private static int addCapeTriangle(float[] mesh, int index, float[] a, float[] b, float[] c) {
      System.arraycopy(a, 0, mesh, index, 5);
      index += 5;
      System.arraycopy(b, 0, mesh, index, 5);
      index += 5;
      System.arraycopy(c, 0, mesh, index, 5);
      return index + 5;
   }

   private static byte[] renderBandanas(CosmeticCatalog.Entry entry, int size) {
      float[] triangles = CatalogCosmeticRenderer.previewTriangles(entry);
      CatalogPreviewRenderer.Texture texture = triangles == null ? null : texture(entry);
      if (texture == null) {
         return null;
      } else {
         float[] bounds = bounds(triangles);
         float spanX = bounds[1] - bounds[0];
         float spanY = bounds[3] - bounds[2];
         if (spanX > 1.0E-4F && spanY > 1.0E-4F) {
            int canvasWidth = Math.round((float)size * 1.15F) * 2;
            int canvasHeight = size * 2;
            float scale = Math.min((float)canvasWidth * 0.92F / spanX, (float)canvasHeight * 0.92F / spanY);
            return rasterize(
               triangles,
               canvasWidth,
               canvasHeight,
               scale,
               (float)canvasWidth / 2.0F,
               (float)canvasHeight / 2.0F,
               (bounds[0] + bounds[1]) / 2.0F,
               (bounds[2] + bounds[3]) / 2.0F,
               1,
               texture,
               false
            );
         } else {
            return null;
         }
      }
   }

   private static float[] bounds(float[] triangles) {
      float minX = Float.MAX_VALUE;
      float maxX = -Float.MAX_VALUE;
      float minY = Float.MAX_VALUE;
      float maxY = -Float.MAX_VALUE;

      for (int i = 0; i < triangles.length; i += 5) {
         float x = triangles[i];
         float y = triangles[i + 1];
         minX = Math.min(minX, x);
         maxX = Math.max(maxX, x);
         minY = Math.min(minY, y);
         maxY = Math.max(maxY, y);
      }

      return new float[]{minX, maxX, minY, maxY};
   }

   private static byte[] rasterize(
      float[] triangles,
      int canvasWidth,
      int canvasHeight,
      float scale,
      float centerX,
      float centerY,
      float midX,
      float midY,
      int passes,
      CatalogPreviewRenderer.Texture texture,
      boolean shade
   ) {
      if (triangles != null && triangles.length >= 15) {
         int[] color = new int[canvasWidth * canvasHeight];
         float[] depth = new float[canvasWidth * canvasHeight];
         Arrays.fill(depth, -Float.MAX_VALUE);

         for (int pass = 0; pass < passes; pass++) {
            float mirror = pass == 0 ? 1.0F : -1.0F;

            for (int i = 0; i < triangles.length; i += 15) {
               drawTriangle(triangles, i, mirror, scale, centerX, centerY, midX, midY, canvasWidth, canvasHeight, color, depth, texture, shade);
            }
         }

         return encode(color, canvasWidth, canvasHeight);
      } else {
         return null;
      }
   }

   private static void drawTriangle(
      float[] triangles,
      int offset,
      float mirror,
      float scale,
      float centerX,
      float centerY,
      float midX,
      float midY,
      int canvasWidth,
      int canvasHeight,
      int[] color,
      float[] depth,
      CatalogPreviewRenderer.Texture texture,
      boolean shade
   ) {
      float wx0 = triangles[offset];
      float wy0 = triangles[offset + 1];
      float wz0 = triangles[offset + 2];
      float wx1 = triangles[offset + 5];
      float wy1 = triangles[offset + 6];
      float wz1 = triangles[offset + 7];
      float wx2 = triangles[offset + 10];
      float wy2 = triangles[offset + 11];
      float wz2 = triangles[offset + 12];
      int tint = 255;
      if (shade) {
         float ax = wx1 - wx0;
         float ay = wy1 - wy0;
         float az = wz1 - wz0;
         float bx = wx2 - wx0;
         float by = wy2 - wy0;
         float bz = wz2 - wz0;
         float nx = ay * bz - az * by;
         float ny = az * bx - ax * bz;
         float nz = ax * by - ay * bx;
         float length = (float)Math.sqrt((double)(nx * nx + ny * ny + nz * nz));
         if (length > 1.0E-6F) {
            nx /= length;
            ny /= length;
            nz /= length;
            float lit = Math.abs(nx * 0.32F + ny * 0.62F + nz * -0.72F);
            tint = Math.max(0, Math.min(255, Math.round(255.0F * (0.62F + 0.38F * lit))));
         }
      }
      float x0 = centerX + (triangles[offset] - midX) * mirror * scale;
      float y0 = centerY - (triangles[offset + 1] - midY) * scale;
      float z0 = triangles[offset + 2];
      float u0 = triangles[offset + 3];
      float v0 = triangles[offset + 4];
      float x1 = centerX + (triangles[offset + 5] - midX) * mirror * scale;
      float y1 = centerY - (triangles[offset + 6] - midY) * scale;
      float z1 = triangles[offset + 7];
      float u1 = triangles[offset + 8];
      float v1 = triangles[offset + 9];
      float x2 = centerX + (triangles[offset + 10] - midX) * mirror * scale;
      float y2 = centerY - (triangles[offset + 11] - midY) * scale;
      float z2 = triangles[offset + 12];
      float u2 = triangles[offset + 13];
      float v2 = triangles[offset + 14];
      float area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0);
      if (!(Math.abs(area) < 1.0E-5F)) {
         int minX = Math.max(0, (int)Math.floor((double)Math.min(x0, Math.min(x1, x2))));
         int maxX = Math.min(canvasWidth - 1, (int)Math.ceil((double)Math.max(x0, Math.max(x1, x2))));
         int minY = Math.max(0, (int)Math.floor((double)Math.min(y0, Math.min(y1, y2))));
         int maxY = Math.min(canvasHeight - 1, (int)Math.ceil((double)Math.max(y0, Math.max(y1, y2))));

         for (int y = minY; y <= maxY; y++) {
            float py = (float)y + 0.5F;
            int row = y * canvasWidth;

            for (int x = minX; x <= maxX; x++) {
               float px = (float)x + 0.5F;
               float w0 = ((y1 - y2) * (px - x2) + (x2 - x1) * (py - y2)) / area;
               if (!(w0 < -1.0E-4F) && !(w0 > 1.0001F)) {
                  float w1 = ((y2 - y0) * (px - x2) + (x0 - x2) * (py - y2)) / area;
                  if (!(w1 < -1.0E-4F) && !(w0 + w1 > 1.0001F)) {
                     float w2 = 1.0F - w0 - w1;
                     int texel = texture.sample(w0 * u0 + w1 * u1 + w2 * u2, w0 * v0 + w1 * v1 + w2 * v2);
                     int alpha = texel >>> 24;
                     if (tint != 255 && alpha >= 8) {
                        int r = (texel >> 16 & 0xFF) * tint / 255;
                        int g = (texel >> 8 & 0xFF) * tint / 255;
                        int b = (texel & 0xFF) * tint / 255;
                        texel = alpha << 24 | r << 16 | g << 8 | b;
                     }
                     if (alpha >= 8) {
                        float z = w0 * z0 + w1 * z1 + w2 * z2;
                        int index = row + x;
                        if (!(z < depth[index])) {
                           depth[index] = z;
                           color[index] = blend(color[index], texel, alpha);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static int blend(int dst, int src, int alpha) {
      if (dst == 0) {
         return src;
      } else {
         float a = (float)alpha / 255.0F;
         int sa = Math.max(alpha, dst >>> 24);
         int sr = (int)((float)(src >> 16 & 0xFF) * a + (float)(dst >> 16 & 0xFF) * (1.0F - a));
         int sg = (int)((float)(src >> 8 & 0xFF) * a + (float)(dst >> 8 & 0xFF) * (1.0F - a));
         int sb = (int)((float)(src & 0xFF) * a + (float)(dst & 0xFF) * (1.0F - a));
         return sa << 24 | sr << 16 | sg << 8 | sb;
      }
   }

   private static byte[] encode(int[] color, int width, int height) {
      int outWidth = width / 2;
      int outHeight = height / 2;
      BufferedImage image = new BufferedImage(outWidth, outHeight, 2);
      int[] out = new int[outWidth * outHeight];

      for (int y = 0; y < outHeight; y++) {
         for (int x = 0; x < outWidth; x++) {
            int a = 0;
            int r = 0;
            int g = 0;
            int b = 0;
            int samples = 0;

            for (int sy = 0; sy < 2; sy++) {
               int row = (y * 2 + sy) * width + x * 2;

               for (int sx = 0; sx < 2; sx++) {
                  int pixel = color[row + sx];
                  int alpha = pixel >>> 24;
                  if (alpha != 0) {
                     a += alpha;
                     r += (pixel >> 16 & 0xFF) * alpha;
                     g += (pixel >> 8 & 0xFF) * alpha;
                     b += (pixel & 0xFF) * alpha;
                     samples++;
                  }
               }
            }

            if (samples != 0 && a != 0) {
               out[y * outWidth + x] = a / samples << 24 | r / a << 16 | g / a << 8 | b / a;
            } else {
               out[y * outWidth + x] = 0;
            }
         }
      }

      image.setRGB(0, 0, outWidth, outHeight, out, 0, outWidth);
      image = crop(image);

      try {
         byte[] var24;
         try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", bytes);
            var24 = bytes.toByteArray();
         }

         return var24;
      } catch (IOException var21) {
         return null;
      }
   }

   private static BufferedImage crop(BufferedImage image) {
      int width = image.getWidth();
      int height = image.getHeight();
      int minX = width;
      int minY = height;
      int maxX = -1;
      int maxY = -1;

      for (int y = 0; y < height; y++) {
         for (int x = 0; x < width; x++) {
            if (image.getRGB(x, y) >>> 24 >= 8) {
               minX = Math.min(minX, x);
               maxX = Math.max(maxX, x);
               minY = Math.min(minY, y);
               maxY = Math.max(maxY, y);
            }
         }
      }

      if (maxX >= minX && maxY >= minY) {
         int margin = Math.max(1, Math.round((float)Math.max(maxX - minX, maxY - minY) * 0.02F));
         int left = Math.max(0, minX - margin);
         int top = Math.max(0, minY - margin);
         int right = Math.min(width - 1, maxX + margin);
         int bottom = Math.min(height - 1, maxY + margin);
         return image.getSubimage(left, top, right - left + 1, bottom - top + 1);
      } else {
         return image;
      }
   }

   private static CatalogPreviewRenderer.Texture texture(CosmeticCatalog.Entry entry) {
      String resource = "/assets/octoclient/textures/cosmetics/" + entry.texturePath();

      try {
         Object width;
         try (InputStream stream = ExternalCosmetics.openIfPresent(resource)) {
            if (stream == null) {
               return null;
            }

            BufferedImage image = ImageIO.read(stream);
            if (image != null && image.getWidth() != 0 && image.getHeight() != 0) {
               int widthx = image.getWidth();
               int height = image.getHeight();
               int[] pixels = image.getRGB(0, 0, widthx, height, null, 0, widthx);
               if (entry.flipUVs()) {
                  int[] flipped = new int[pixels.length];

                  for (int y = 0; y < height; y++) {
                     System.arraycopy(pixels, y * widthx, flipped, (height - 1 - y) * widthx, widthx);
                  }

                  pixels = flipped;
               }

               return new CatalogPreviewRenderer.Texture(widthx, height, pixels);
            }

            width = null;
         }

         return (CatalogPreviewRenderer.Texture)width;
      } catch (IOException var11) {
         return null;
      }
   }

   private interface Render {
      byte[] render();
   }

   private static record Texture(int width, int height, int[] pixels) {
      private int sample(float u, float v) {
         int x = Math.round(u * (float)(this.width - 1));
         int y = Math.round(v * (float)(this.height - 1));
         x = Math.max(0, Math.min(this.width - 1, x));
         y = Math.max(0, Math.min(this.height - 1, y));
         return this.pixels[y * this.width + x];
      }
   }
}
