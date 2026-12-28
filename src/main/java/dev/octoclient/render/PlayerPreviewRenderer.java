package dev.octoclient.render;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import javax.imageio.ImageIO;

public final class PlayerPreviewRenderer {
   private static final int SUPERSAMPLE = 2;
   private static final int CACHE_LIMIT = 48;
   private static final int YAW_STEP = 15;
   private static PlayerPreviewRenderer.Tex skin;
   private static final Map<String, byte[]> CACHE = new LinkedHashMap<String, byte[]>(16, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<String, byte[]> eldest) {
         return this.size() > 48;
      }
   };
   private static final int HEAD_COLOR = -3553860;
   private static final int BODY_COLOR = -5195837;
   private static final int LIMB_COLOR = -6643284;
   private static final int EYE_COLOR = -12959924;
   private static final float HEAD_BOTTOM = 24.0F;
   private static final float HEAD_TOP = 32.0F;
   private static final float BODY_BOTTOM = 12.0F;
   private static final float BODY_TOP = 24.0F;

   private PlayerPreviewRenderer() {
   }

   public static synchronized byte[] render(dev.octoclient.module.cosmetics.CosmeticCatalog.Entry entry, String type, float yaw, int size) {
      if (entry != null && type != null && size > 0) {
         int bucket = Math.round(yaw / 15.0F);
         String key = type + ":" + entry.id() + ":" + bucket + ":" + size;
         if (CACHE.containsKey(key)) {
            return CACHE.get(key);
         } else {
            byte[] png = renderUncached(entry, type, bucket * 15, size);
            CACHE.put(key, png);
            return png;
         }
      } else {
         return null;
      }
   }

   public static boolean supports(String type) {
      return "CAPE".equals(type) || "WINGS".equals(type) || "HAT".equals(type) || "BANDANA".equals(type);
   }

   private static byte[] renderUncached(dev.octoclient.module.cosmetics.CosmeticCatalog.Entry entry, String type, float yaw, int size) {
      if (!supports(type)) {
         return null;
      } else {
         List<float[]> triangles = new ArrayList<>(256);
         buildPlayer(triangles);
         PlayerPreviewRenderer.Tex skin = skinTexture();
         PlayerPreviewRenderer.Tex cosmetic = cosmeticTexture(entry);
         if (type.equals("CAPE")) {
            if (!addCape(entry, triangles)) {
               return null;
            }
         } else if (type.equals("WINGS")) {
            if (!addWings(entry, triangles)) {
               return null;
            }
         } else if (type.equals("HAT")) {
            if (!addHat(entry, triangles)) {
               return null;
            }
         } else if (!addBandana(entry, triangles)) {
            return null;
         }

         int canvas = size * 2;
         float[] bounds = bounds(triangles, yaw);
         float spanY = Math.max(1.0F, bounds[3] - bounds[2]);
         float spanX = Math.max(1.0F, bounds[1] - bounds[0]);
         float scale = Math.min(canvas * 0.86F / spanY, canvas * 0.92F / spanX);
         float centerX = canvas / 2.0F - (bounds[0] + bounds[1]) / 2.0F * scale;
         float centerY = canvas / 2.0F + (bounds[2] + bounds[3]) / 2.0F * scale;
         int[] color = new int[canvas * canvas];
         float[] depth = new float[canvas * canvas];
         Arrays.fill(depth, -Float.MAX_VALUE);
         float cos = (float)Math.cos(Math.toRadians(yaw));
         float sin = (float)Math.sin(Math.toRadians(yaw));

         for (float[] triangle : triangles) {
            PlayerPreviewRenderer.Tex texture = triangle[15] > 0.5F ? cosmetic : skin;
            drawTriangle(triangle, texture, cos, sin, scale, centerX, centerY, canvas, color, depth);
         }

         return encode(color, canvas, canvas);
      }
   }

   private static void buildPlayer(List<float[]> out) {
      PlayerPreviewRenderer.Tex skin = skinTexture();
      box(out, skin, -4.0F, 24.0F, -4.0F, 4.0F, 32.0F, 4.0F, 0, 0, 8, 8, 8, false);
      box(out, skin, -4.0F, 12.0F, -2.0F, 4.0F, 24.0F, 2.0F, 16, 16, 8, 12, 4, false);
      box(out, skin, -8.0F, 12.0F, -2.0F, -4.0F, 24.0F, 2.0F, 40, 16, 4, 12, 4, false);
      box(out, skin, 4.0F, 12.0F, -2.0F, 8.0F, 24.0F, 2.0F, 32, 48, 4, 12, 4, false);
      box(out, skin, -4.0F, 0.0F, -2.0F, 0.0F, 12.0F, 2.0F, 0, 16, 4, 12, 4, false);
      box(out, skin, 0.0F, 0.0F, -2.0F, 4.0F, 12.0F, 2.0F, 16, 48, 4, 12, 4, false);
   }

   private static boolean addCape(dev.octoclient.module.cosmetics.CosmeticCatalog.Entry entry, List<float[]> out) {
      if (!entry.modelPaths().isEmpty()) {
         float[] mesh = CatalogCosmeticRenderer.previewTriangles(entry);
         if (mesh != null && mesh.length >= 15) {
            float minX = Float.MAX_VALUE;
            float maxX = -Float.MAX_VALUE;
            float minY = Float.MAX_VALUE;
            float maxY = -Float.MAX_VALUE;

            for (int i = 0; i < mesh.length; i += 5) {
               minX = Math.min(minX, mesh[i]);
               maxX = Math.max(maxX, mesh[i]);
               minY = Math.min(minY, mesh[i + 1]);
               maxY = Math.max(maxY, mesh[i + 1]);
            }

            float spanX = maxX - minX;
            float spanY = maxY - minY;
            if (spanX > 1.0E-4F && spanY > 1.0E-4F) {
               float scale = Math.min(9.0F / spanX, 20.0F / spanY);
               float midX = (minX + maxX) / 2.0F;
               float midY = (minY + maxY) / 2.0F;
               float centerY = 14.0F;

               for (int i = 0; i < mesh.length; i += 15) {
                  float[] triangle = new float[16];

                  for (int vertex = 0; vertex < 3; vertex++) {
                     int base = i + vertex * 5;
                     triangle[vertex * 5] = (mesh[base] - midX) * scale;
                     triangle[vertex * 5 + 1] = centerY + (mesh[base + 1] - midY) * scale;
                     triangle[vertex * 5 + 2] = -2.4F;
                     triangle[vertex * 5 + 3] = mesh[base + 3];
                     triangle[vertex * 5 + 4] = mesh[base + 4];
                  }

                  triangle[15] = 1.0F;
                  out.add(triangle);
               }

               return true;
            }
         }
      }

      float[] uv = CatalogCosmeticRenderer.capeUvRect(entry);
      if (uv == null) {
         return false;
      } else {
         float top = 22.0F;
         float bottom = 6.0F;
         float half = 4.4F;
         float z = -2.4F;
         quad(out, -half, top, z, half, top, z, half, bottom, z, -half, bottom, z, uv[0], uv[1], uv[2], uv[3], true);
         return true;
      }
   }

   private static boolean addWings(dev.octoclient.module.cosmetics.CosmeticCatalog.Entry entry, List<float[]> out) {
      float[] mesh = CatalogCosmeticRenderer.previewTriangles(entry);
      if (mesh != null && mesh.length >= 15) {
         float minX = Float.MAX_VALUE;
         float maxX = -Float.MAX_VALUE;
         float minY = Float.MAX_VALUE;
         float maxY = -Float.MAX_VALUE;

         for (int i = 0; i < mesh.length; i += 5) {
            minX = Math.min(minX, mesh[i]);
            maxX = Math.max(maxX, mesh[i]);
            minY = Math.min(minY, mesh[i + 1]);
            maxY = Math.max(maxY, mesh[i + 1]);
         }

         float spanY = maxY - minY;
         float halfSpanX = Math.max(Math.abs(minX), Math.abs(maxX));
         if (spanY > 1.0E-4F && halfSpanX > 1.0E-4F) {
            float scale = Math.min(20.0F / spanY, 13.0F / halfSpanX);
            float centerY = 20.0F;
            float midY = (minY + maxY) / 2.0F;
            float z = -2.6F;

            for (int passes = 0; passes < 2; passes++) {
               float mirror = passes == 0 ? 1.0F : -1.0F;

               for (int i = 0; i < mesh.length; i += 15) {
                  float[] triangle = new float[16];

                  for (int vertex = 0; vertex < 3; vertex++) {
                     int base = i + vertex * 5;
                     triangle[vertex * 5] = mesh[base] * mirror * scale;
                     triangle[vertex * 5 + 1] = centerY + (mesh[base + 1] - midY) * scale;
                     triangle[vertex * 5 + 2] = z;
                     triangle[vertex * 5 + 3] = mesh[base + 3];
                     triangle[vertex * 5 + 4] = mesh[base + 4];
                  }

                  triangle[15] = 1.0F;
                  out.add(triangle);
               }
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean addHat(dev.octoclient.module.cosmetics.CosmeticCatalog.Entry entry, List<float[]> out) {
      if (addAttachedMesh(entry, out, 30.0F, 11.0F, -0.5F, true)) {
         return true;
      } else {
         PlayerPreviewRenderer.Tex tex = cosmeticTexture(entry);
         if (tex == null) {
            return false;
         } else {
            int[] region = headRegion(tex);
            box(out, tex, -4.6F, 30.5F, -4.6F, 4.6F, 36.5F, 4.6F, region[0], region[1], region[2], region[3], region[2], true);
            return true;
         }
      }
   }

   private static boolean addBandana(dev.octoclient.module.cosmetics.CosmeticCatalog.Entry entry, List<float[]> out) {
      if (addAttachedMesh(entry, out, 29.5F, 11.0F, -0.5F, false)) {
         return true;
      } else {
         PlayerPreviewRenderer.Tex tex = cosmeticTexture(entry);
         if (tex == null) {
            return false;
         } else {
            int[] region = headRegion(tex);
            float bottom = 27.5F;
            float top = 31.0F;
            float x = 4.35F;
            float z = 4.35F;
            quad(
               out,
               -x,
               top,
               z,
               x,
               top,
               z,
               x,
               bottom,
               z,
               -x,
               bottom,
               z,
               pixelU(tex, region[0]),
               pixelV(tex, region[1]),
               pixelU(tex, region[0] + region[2]),
               pixelV(tex, region[1] + region[3]),
               true
            );
            quad(
               out,
               x,
               top,
               -z,
               -x,
               top,
               -z,
               -x,
               bottom,
               -z,
               x,
               bottom,
               -z,
               pixelU(tex, region[0]),
               pixelV(tex, region[1]),
               pixelU(tex, region[0] + region[2]),
               pixelV(tex, region[1] + region[3]),
               true
            );
            quad(
               out,
               x,
               top,
               z,
               x,
               top,
               -z,
               x,
               bottom,
               -z,
               x,
               bottom,
               z,
               pixelU(tex, region[0]),
               pixelV(tex, region[1]),
               pixelU(tex, region[0] + region[2]),
               pixelV(tex, region[1] + region[3]),
               true
            );
            quad(
               out,
               -x,
               top,
               -z,
               -x,
               top,
               z,
               -x,
               bottom,
               z,
               -x,
               bottom,
               -z,
               pixelU(tex, region[0]),
               pixelV(tex, region[1]),
               pixelU(tex, region[0] + region[2]),
               pixelV(tex, region[1] + region[3]),
               true
            );
            return true;
         }
      }
   }

   private static boolean addAttachedMesh(
      dev.octoclient.module.cosmetics.CosmeticCatalog.Entry entry, List<float[]> out, float centerY, float size, float zOffset, boolean anchorBottom
   ) {
      float[] mesh = CatalogCosmeticRenderer.previewTriangles(entry);
      if (mesh != null && mesh.length >= 15) {
         float minX = Float.MAX_VALUE;
         float maxX = -Float.MAX_VALUE;
         float minY = Float.MAX_VALUE;
         float maxY = -Float.MAX_VALUE;
         float minZ = Float.MAX_VALUE;
         float maxZ = -Float.MAX_VALUE;

         for (int i = 0; i < mesh.length; i += 5) {
            minX = Math.min(minX, mesh[i]);
            maxX = Math.max(maxX, mesh[i]);
            minY = Math.min(minY, mesh[i + 1]);
            maxY = Math.max(maxY, mesh[i + 1]);
            minZ = Math.min(minZ, mesh[i + 2]);
            maxZ = Math.max(maxZ, mesh[i + 2]);
         }

         float spanX = maxX - minX;
         float spanY = maxY - minY;
         if (spanX > 1.0E-4F && spanY > 1.0E-4F) {
            float scale = Math.min(size / spanX, size / spanY);
            float midX = (minX + maxX) / 2.0F;
            float midY = anchorBottom ? minY : (minY + maxY) / 2.0F;
            float midZ = (minZ + maxZ) / 2.0F;

            for (int i = 0; i < mesh.length; i += 15) {
               float[] triangle = new float[16];

               for (int vertex = 0; vertex < 3; vertex++) {
                  int base = i + vertex * 5;
                  triangle[vertex * 5] = (mesh[base] - midX) * scale;
                  triangle[vertex * 5 + 1] = centerY + (mesh[base + 1] - midY) * scale;
                  triangle[vertex * 5 + 2] = zOffset + (mesh[base + 2] - midZ) * scale;
                  triangle[vertex * 5 + 3] = mesh[base + 3];
                  triangle[vertex * 5 + 4] = mesh[base + 4];
               }

               triangle[15] = 1.0F;
               out.add(triangle);
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static int[] headRegion(PlayerPreviewRenderer.Tex tex) {
      if (tex.width() % 64 == 0 && tex.height() % 64 == 0) {
         return new int[]{40, 8, 8, 8};
      } else {
         return tex.width() % 32 == 0 && tex.height() % 32 == 0 ? new int[]{8, 8, 8, 8} : new int[]{0, 0, tex.width(), tex.height()};
      }
   }

   private static void box(
      List<float[]> out,
      PlayerPreviewRenderer.Tex tex,
      float x0,
      float y0,
      float z0,
      float x1,
      float y1,
      float z1,
      int u,
      int v,
      int w,
      int h,
      int d,
      boolean cosmetic
   ) {
      if (w > 0 && h > 0 && d > 0) {
         face(out, tex, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, u + d, v + d, w, h, cosmetic);
         face(out, tex, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, u + 2 * d + w, v + d, w, h, cosmetic);
         face(out, tex, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, u + d + w, v + d, d, h, cosmetic);
         face(out, tex, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, u, v + d, d, h, cosmetic);
         face(out, tex, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, u + d, v, w, d, cosmetic);
         face(out, tex, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, u + d + w, v, w, d, cosmetic);
      }
   }

   private static void face(
      List<float[]> out,
      PlayerPreviewRenderer.Tex tex,
      float ax,
      float ay,
      float az,
      float bx,
      float by,
      float bz,
      float cx,
      float cy,
      float cz,
      float dx,
      float dy,
      float dz,
      int tu,
      int tv,
      int tw,
      int th,
      boolean cosmetic
   ) {
      quad(out, ax, ay, az, bx, by, bz, cx, cy, cz, dx, dy, dz, pixelU(tex, tu), pixelV(tex, tv), pixelU(tex, tu + tw), pixelV(tex, tv + th), cosmetic);
   }

   private static void quad(
      List<float[]> out,
      float ax,
      float ay,
      float az,
      float bx,
      float by,
      float bz,
      float cx,
      float cy,
      float cz,
      float dx,
      float dy,
      float dz,
      float u0,
      float v0,
      float u1,
      float v1,
      boolean cosmetic
   ) {
      float flag = cosmetic ? 1.0F : 0.0F;
      out.add(new float[]{ax, ay, az, u0, v0, bx, by, bz, u0, v1, cx, cy, cz, u1, v1, flag});
      out.add(new float[]{ax, ay, az, u0, v0, cx, cy, cz, u1, v1, dx, dy, dz, u1, v0, flag});
   }

   private static float pixelU(PlayerPreviewRenderer.Tex tex, float pixel) {
      return pixel / Math.max(1.0F, tex.width() - 1.0F);
   }

   private static float pixelV(PlayerPreviewRenderer.Tex tex, float pixel) {
      return pixel / Math.max(1.0F, tex.height() - 1.0F);
   }

   private static synchronized PlayerPreviewRenderer.Tex skinTexture() {
      if (skin == null) {
         PlayerPreviewRenderer.Tex read = tryLauncherSkin();
         if (read == null) {
            read = tryMojangSkin();
         }

         if (read == null) {
            read = tryMinecraftSkin();
         }

         skin = read != null ? read : flatSkin();
      }

      return skin;
   }

   private static PlayerPreviewRenderer.Tex tryLauncherSkin() {
      try {
         Path path = Path.of(System.getProperty("user.home"), ".local/share/OctoClient/auth-session.json");
         if (!Files.isRegularFile(path)) {
            return null;
         } else {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            String url = jsonStringAfter(json, "\"skinDataUrl\"");
            String prefix = "data:image/png;base64,";
            if (url != null && url.startsWith(prefix)) {
               byte[] png = Base64.getDecoder().decode(url.substring(prefix.length()));
               return readImage(new ByteArrayInputStream(png));
            } else {
               return null;
            }
         }
      } catch (Throwable var5) {
         return null;
      }
   }

   private static PlayerPreviewRenderer.Tex tryMojangSkin() {
      try {
         Class<?> minecraft = Class.forName("net.minecraft.client.Minecraft");
         Object client = minecraft.getMethod("getInstance").invoke(null);
         if (client == null) {
            return null;
         } else {
            Object user = minecraft.getMethod("getUser").invoke(client);
            if (user == null) {
               return null;
            } else {
               Object id = user.getClass().getMethod("getProfileId").invoke(user);
               if (id == null) {
                  return null;
               } else {
                  String uuid = id.toString().replace("-", "");
                  HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3L)).build();
                  HttpRequest profile = HttpRequest.newBuilder(URI.create("https://sessionserver.mojang.com/session/minecraft/profile/" + uuid))
                     .timeout(Duration.ofSeconds(5L))
                     .GET()
                     .build();
                  String json = http.send(profile, BodyHandlers.ofString()).body();
                  String value = jsonStringAfter(json, "\"value\"");
                  if (value == null) {
                     return null;
                  } else {
                     String decoded = new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
                     int skinEntry = decoded.indexOf("\"SKIN\"");
                     if (skinEntry < 0) {
                        return null;
                     } else {
                        String url = jsonStringAfter(decoded.substring(skinEntry), "\"url\"");
                        if (url == null) {
                           return null;
                        } else {
                           HttpRequest image = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(6L)).GET().build();
                           byte[] png = http.send(image, BodyHandlers.ofByteArray()).body();
                           return readImage(new ByteArrayInputStream(png));
                        }
                     }
                  }
               }
            }
         }
      } catch (Throwable var14) {
         return null;
      }
   }

   private static String jsonStringAfter(String json, String key) {
      int k = json.indexOf(key);
      if (k < 0) {
         return null;
      } else {
         int colon = json.indexOf(58, k + key.length());
         if (colon < 0) {
            return null;
         } else {
            int q1 = json.indexOf(34, colon + 1);
            if (q1 < 0) {
               return null;
            } else {
               int q2 = json.indexOf(34, q1 + 1);
               return q2 < 0 ? null : json.substring(q1 + 1, q2);
            }
         }
      }
   }

   private static PlayerPreviewRenderer.Tex tryMinecraftSkin() {
      String[] names = new String[]{"textures/entity/player/wide/steve.png", "textures/entity/player/steve.png", "textures/entity/steve.png"};

      try {
         Class<?> minecraft = Class.forName("net.minecraft.client.Minecraft");
         Object client = minecraft.getMethod("getInstance").invoke(null);
         if (client == null) {
            return null;
         }

         Object manager = minecraft.getMethod("getResourceManager").invoke(client);
         if (manager == null) {
            return null;
         }

         for (String name : names) {
            Object location = Class.forName("net.minecraft.resources.Identifier")
               .getMethod("fromNamespaceAndPath", String.class, String.class)
               .invoke(null, "minecraft", name);
            Object optional = manager.getClass().getMethod("getResource", location.getClass()).invoke(manager, location);
            Object resource = optional.getClass().getMethod("orElse", Object.class).invoke(optional, null);
            if (resource != null && resource.getClass().getMethod("open").invoke(resource) instanceof InputStream input) {
               PlayerPreviewRenderer.Tex tex = readImage(input);
               if (tex != null) {
                  return tex;
               }
            }
         }
      } catch (Throwable var14) {
      }

      return null;
   }

   private static PlayerPreviewRenderer.Tex flatSkin() {
      int width = 64;
      int height = 64;
      int[] pixels = new int[width * height];
      Arrays.fill(pixels, -6643284);
      fill(pixels, width, 0, 0, 32, 16, -3553860);
      fill(pixels, width, 16, 16, 40, 32, -5195837);
      pixels[11 * width + 9] = -12959924;
      pixels[11 * width + 13] = -12959924;
      fill(pixels, width, 8, 0, 16, 3, -6643284);
      return new PlayerPreviewRenderer.Tex(width, height, pixels);
   }

   private static void fill(int[] pixels, int width, int x0, int y0, int x1, int y1, int color) {
      for (int y = y0; y < y1; y++) {
         for (int x = x0; x < x1; x++) {
            pixels[y * width + x] = color;
         }
      }
   }

   private static PlayerPreviewRenderer.Tex cosmeticTexture(dev.octoclient.module.cosmetics.CosmeticCatalog.Entry entry) {
      String path = "/assets/octoclient/textures/cosmetics/" + entry.texturePath();

      try {
         PlayerPreviewRenderer.Tex flipped;
         try (InputStream stream = PlayerPreviewRenderer.class.getResourceAsStream(path)) {
            if (stream == null) {
               return null;
            }

            PlayerPreviewRenderer.Tex tex = readImage(stream);
            if (tex == null) {
               return null;
            }

            if (entry.flipUVs()) {
               int[] flippedx = new int[tex.pixels().length];

               for (int y = 0; y < tex.height(); y++) {
                  System.arraycopy(tex.pixels(), y * tex.width(), flippedx, (tex.height() - 1 - y) * tex.width(), tex.width());
               }

               return new PlayerPreviewRenderer.Tex(tex.width(), tex.height(), flippedx);
            }

            flipped = tex;
         }

         return flipped;
      } catch (IOException var8) {
         return null;
      }
   }

   private static PlayerPreviewRenderer.Tex readImage(InputStream stream) throws IOException {
      BufferedImage image = ImageIO.read(stream);
      if (image != null && image.getWidth() != 0 && image.getHeight() != 0) {
         int width = image.getWidth();
         int height = image.getHeight();
         return new PlayerPreviewRenderer.Tex(width, height, image.getRGB(0, 0, width, height, null, 0, width));
      } else {
         return null;
      }
   }

   private static float[] bounds(List<float[]> triangles, float yaw) {
      float cos = (float)Math.cos(Math.toRadians(yaw));
      float sin = (float)Math.sin(Math.toRadians(yaw));
      float minX = Float.MAX_VALUE;
      float maxX = -Float.MAX_VALUE;
      float minY = Float.MAX_VALUE;
      float maxY = -Float.MAX_VALUE;

      for (float[] triangle : triangles) {
         for (int vertex = 0; vertex < 3; vertex++) {
            float x = triangle[vertex * 5];
            float y = triangle[vertex * 5 + 1];
            float z = triangle[vertex * 5 + 2];
            float turned = x * cos + z * sin;
            minX = Math.min(minX, turned);
            maxX = Math.max(maxX, turned);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
         }
      }

      return new float[]{minX, maxX, minY, maxY};
   }

   private static void drawTriangle(
      float[] triangle,
      PlayerPreviewRenderer.Tex texture,
      float cos,
      float sin,
      float scale,
      float centerX,
      float centerY,
      int canvas,
      int[] color,
      float[] depth
   ) {
      float[] sx = new float[3];
      float[] sy = new float[3];
      float[] sz = new float[3];
      float[] u = new float[3];
      float[] v = new float[3];

      for (int vertex = 0; vertex < 3; vertex++) {
         float x = triangle[vertex * 5];
         float y = triangle[vertex * 5 + 1];
         float z = triangle[vertex * 5 + 2];
         float turnedX = x * cos + z * sin;
         float turnedZ = -x * sin + z * cos;
         sx[vertex] = centerX + turnedX * scale;
         sy[vertex] = centerY - y * scale;
         sz[vertex] = turnedZ;
         u[vertex] = triangle[vertex * 5 + 3];
         v[vertex] = triangle[vertex * 5 + 4];
      }

      float area = (sx[1] - sx[0]) * (sy[2] - sy[0]) - (sx[2] - sx[0]) * (sy[1] - sy[0]);
      if (!(Math.abs(area) < 1.0E-5F)) {
         float nx = (sy[1] - sy[0]) * (sz[2] - sz[0]) - (sz[1] - sz[0]) * (sy[2] - sy[0]);
         float ny = (sz[1] - sz[0]) * (sx[2] - sx[0]) - (sx[1] - sx[0]) * (sz[2] - sz[0]);
         float nz = (sx[1] - sx[0]) * (sy[2] - sy[0]) - (sy[1] - sy[0]) * (sx[2] - sx[0]);
         float length = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
         float light = 1.0F;
         if (length > 1.0E-5F) {
            float dot = Math.abs((nx * -0.35F + ny * 0.65F + nz * 0.68F) / length);
            light = 0.68F + 0.32F * dot;
         }

         int minX = Math.max(0, (int)Math.floor(Math.min(sx[0], Math.min(sx[1], sx[2]))));
         int maxX = Math.min(canvas - 1, (int)Math.ceil(Math.max(sx[0], Math.max(sx[1], sx[2]))));
         int minY = Math.max(0, (int)Math.floor(Math.min(sy[0], Math.min(sy[1], sy[2]))));
         int maxY = Math.min(canvas - 1, (int)Math.ceil(Math.max(sy[0], Math.max(sy[1], sy[2]))));

         for (int y = minY; y <= maxY; y++) {
            float py = y + 0.5F;
            int row = y * canvas;

            for (int x = minX; x <= maxX; x++) {
               float px = x + 0.5F;
               float w0 = ((sy[1] - sy[2]) * (px - sx[2]) + (sx[2] - sx[1]) * (py - sy[2])) / area;
               if (!(w0 < -1.0E-4F) && !(w0 > 1.0001F)) {
                  float w1 = ((sy[2] - sy[0]) * (px - sx[2]) + (sx[0] - sx[2]) * (py - sy[2])) / area;
                  if (!(w1 < -1.0E-4F) && !(w0 + w1 > 1.0001F)) {
                     float w2 = 1.0F - w0 - w1;
                     int texel = texture.sample(w0 * u[0] + w1 * u[1] + w2 * u[2], w0 * v[0] + w1 * v[1] + w2 * v[2]);
                     int alpha = texel >>> 24;
                     if (alpha >= 8) {
                        float z = w0 * sz[0] + w1 * sz[1] + w2 * sz[2];
                        int index = row + x;
                        if (!(z < depth[index])) {
                           depth[index] = z;
                           color[index] = blend(color[index], shade(texel, light), alpha);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static int shade(int texel, float light) {
      int r = Math.min(255, Math.round((texel >> 16 & 0xFF) * light));
      int g = Math.min(255, Math.round((texel >> 8 & 0xFF) * light));
      int b = Math.min(255, Math.round((texel & 0xFF) * light));
      return texel & 0xFF000000 | r << 16 | g << 8 | b;
   }

   private static int blend(int dst, int src, int alpha) {
      if (dst == 0) {
         return src;
      } else {
         float a = alpha / 255.0F;
         int sa = Math.max(alpha, dst >>> 24);
         int sr = (int)((src >> 16 & 0xFF) * a + (dst >> 16 & 0xFF) * (1.0F - a));
         int sg = (int)((src >> 8 & 0xFF) * a + (dst >> 8 & 0xFF) * (1.0F - a));
         int sb = (int)((src & 0xFF) * a + (dst & 0xFF) * (1.0F - a));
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
         int margin = Math.max(1, Math.round(Math.max(maxX - minX, maxY - minY) * 0.03F));
         int left = Math.max(0, minX - margin);
         int top = Math.max(0, minY - margin);
         int right = Math.min(width - 1, maxX + margin);
         int bottom = Math.min(height - 1, maxY + margin);
         return image.getSubimage(left, top, right - left + 1, bottom - top + 1);
      } else {
         return image;
      }
   }

   private record Tex(int width, int height, int[] pixels) {
      int sample(float u, float v) {
         int x = Math.round(Math.max(0.0F, Math.min(1.0F, u)) * (this.width - 1));
         int y = Math.round(Math.max(0.0F, Math.min(1.0F, v)) * (this.height - 1));
         return this.pixels[y * this.width + x];
      }
   }
}
