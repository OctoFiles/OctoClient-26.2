package dev.octoclient.heriumui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.octoclient.module.cosmetics.Accessory;
import dev.octoclient.module.cosmetics.AccessoryDesigns;
import dev.octoclient.module.cosmetics.Aura;
import dev.octoclient.module.cosmetics.AuraDesigns;
import dev.octoclient.module.cosmetics.Bandana;
import dev.octoclient.module.cosmetics.BandanaDesigns;
import dev.octoclient.module.cosmetics.Cape;
import dev.octoclient.module.cosmetics.HatDesign;
import dev.octoclient.module.cosmetics.HatDesigns;
import dev.octoclient.module.cosmetics.WingDesigns;
import dev.octoclient.module.cosmetics.Wings;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Software renderer for the old OctoClient cosmetic designs (wings, hats, bandanas, accessories, capes). */
final class LegacyPreviewRenderer {
   private LegacyPreviewRenderer() {
   }

   static boolean supports(HModule module) {
      if (module == null || module.backing == null) {
         return false;
      }

      Object m = module.backing;
      if (m instanceof Cape) {
         return true;
      }
      if (m instanceof Wings wings) {
         return WingDesigns.byName(wings.designName()) != null;
      }
      if (m instanceof Bandana) {
         return BandanaDesigns.byName(module.name) != null;
      }
      if (m instanceof HatDesign hat) {
         return HatDesigns.byName(hat.designName()) != null;
      }
      if (m instanceof Accessory accessory) {
         return AccessoryDesigns.byName(accessory.designName()) != null;
      }
      return m instanceof Aura aura && AuraDesigns.byName(aura.designName()) != null;
   }

   static byte[] render(HModule module, int size) {
      if (module == null || module.backing == null) {
         return null;
      }

      try {
         Object m = module.backing;
         if (m instanceof Cape cape) {
            return renderCape(cape, size);
         }
         String geo = null;
         String tex = null;
         if (m instanceof Wings wings) {
            WingDesigns.Design d = WingDesigns.byName(wings.designName());
            if (d != null) {
               geo = d.geometryResource();
               tex = resource(d.texture());
            }
         } else if (m instanceof Bandana) {
            BandanaDesigns.Design d = BandanaDesigns.byName(module.name);
            if (d != null) {
               geo = d.geometryResource();
               tex = resource(d.texture());
            }
         } else if (m instanceof HatDesign hat) {
            HatDesigns.Design d = HatDesigns.byName(hat.designName());
            if (d != null) {
               geo = d.geometryResource();
               tex = resource(d.texture());
            }
         } else if (m instanceof Accessory accessory) {
            AccessoryDesigns.Design d = AccessoryDesigns.byName(accessory.designName());
            if (d != null) {
               geo = d.geometryResource();
               tex = resource(d.texture());
            }
         } else if (m instanceof Aura aura) {
            AuraDesigns.Design d = AuraDesigns.byName(aura.designName());
            if (d != null) {
               geo = d.geometryResource();
               tex = resource(d.texture());
            }
         }

         if (tex == null) {
            return null;
         }

         byte[] model = geo == null ? null : renderModel(geo, tex, size);
         return model != null ? model : renderTextureFrame(tex, size);
      } catch (Throwable failure) {
         return null;
      }
   }

   private static String resource(net.minecraft.resources.Identifier id) {
      return "/assets/" + id.getNamespace() + "/" + id.getPath();
   }

   private static InputStream open(String resource) {
      if (resource == null) {
         return null;
      }
      return resource.startsWith("/") ? LegacyPreviewRenderer.class.getResourceAsStream(resource) : LegacyPreviewRenderer.class.getResourceAsStream("/" + resource);
   }

   private static BufferedImage loadImage(String resource) {
      try (InputStream stream = open(resource)) {
         return stream == null ? null : ImageIO.read(stream);
      } catch (IOException | RuntimeException failure) {
         return null;
      }
   }

   // ---- old capes: crop the standard cape UV rect from the texture ----

   private static byte[] renderCape(Cape cape, int size) {
      BufferedImage src = loadImage("/assets/octoclient/textures/cosmetic/capes/" + cape.fileName());
      if (src == null) {
         return null;
      }

      int w = src.getWidth();
      int h = src.getHeight();
      int x0 = Math.max(0, Math.min(w - 1, (int)Math.floor((double)(cape.textureU0() * (float)w))));
      int x1 = Math.max(x0 + 1, Math.min(w, (int)Math.ceil((double)(cape.textureU1() * (float)w))));
      int y0 = Math.max(0, Math.min(h - 1, (int)Math.floor((double)(cape.textureV0() * (float)h))));
      int y1 = Math.max(y0 + 1, Math.min(h, (int)Math.ceil((double)(cape.textureV1() * (float)h))));
      BufferedImage crop = new BufferedImage(x1 - x0, y1 - y0, 2);
      Graphics2D g = crop.createGraphics();
      g.drawImage(src, 0, 0, x1 - x0, y1 - y0, x0, y0, x1, y1, null);
      g.dispose();
      return scaleToPng(crop, size);
   }

   // ---- Fallback: first frame of a texture strip ----

   private static byte[] renderTextureFrame(String tex, int size) {
      BufferedImage src = loadImage(tex);
      if (src == null) {
         return null;
      }

      int w = src.getWidth();
      int h = src.getHeight();
      int frameH = h;
      if (h > w && h % w == 0) {
         frameH = w;
      } else if (h > w * 2 && w > 0) {
         frameH = w;
      }

      BufferedImage frame = new BufferedImage(w, frameH, 2);
      Graphics2D g = frame.createGraphics();
      g.drawImage(src, 0, 0, w, frameH, 0, 0, w, frameH, null);
      g.dispose();
      BufferedImage trimmed = trim(frame, false);
      return trimmed == null ? null : scaleToPng(trimmed, size);
   }

   private static byte[] scaleToPng(BufferedImage image, int size) {
      int max = Math.max(image.getWidth(), image.getHeight());
      float scale = (float)(size * 2) / (float)Math.max(1, max);
      int outW = Math.max(1, Math.round(image.getWidth() * scale));
      int outH = Math.max(1, Math.round(image.getHeight() * scale));
      BufferedImage big = new BufferedImage(outW, outH, 2);
      Graphics2D g = big.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      g.drawImage(image, 0, 0, outW, outH, null);
      g.dispose();
      return encode(downsample(big));
   }

   private static BufferedImage downsample(BufferedImage big) {
      int w = Math.max(1, big.getWidth() / 2);
      int h = Math.max(1, big.getHeight() / 2);
      BufferedImage out = new BufferedImage(w, h, 2);
      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            int a = 0;
            int r = 0;
            int g = 0;
            int b = 0;
            int n = 0;
            for (int sy = 0; sy < 2; sy++) {
               for (int sx = 0; sx < 2; sx++) {
                  int c = big.getRGB(Math.min(big.getWidth() - 1, x * 2 + sx), Math.min(big.getHeight() - 1, y * 2 + sy));
                  int alpha = c >>> 24;
                  if (alpha > 0) {
                     a += alpha;
                     r += (c >> 16 & 0xFF) * alpha;
                     g += (c >> 8 & 0xFF) * alpha;
                     b += (c & 0xFF) * alpha;
                     n++;
                  }
               }
            }
            out.setRGB(x, y, n == 0 || a == 0 ? 0 : (a / n) << 24 | (r / a) << 16 | (g / a) << 8 | (b / a));
         }
      }
      return out;
   }

   private static BufferedImage trim(BufferedImage src, boolean opaqueBlackIsEmpty) {
      int w = src.getWidth();
      int h = src.getHeight();
      int minX = w;
      int minY = h;
      int maxX = -1;
      int maxY = -1;
      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            int c = src.getRGB(x, y);
            if (isEmpty(c, opaqueBlackIsEmpty)) {
               continue;
            }
            if (x < minX) minX = x;
            if (y < minY) minY = y;
            if (x > maxX) maxX = x;
            if (y > maxY) maxY = y;
         }
      }
      if (maxX < minX) {
         return null;
      }
      BufferedImage out = new BufferedImage(maxX - minX + 1, maxY - minY + 1, 2);
      out.setRGB(0, 0, out.getWidth(), out.getHeight(), src.getRGB(minX, minY, out.getWidth(), out.getHeight(), null, 0, out.getWidth()), 0, out.getWidth());
      return out;
   }

   private static boolean isEmpty(int c, boolean blackToo) {
      int a = c >>> 24;
      if (a <= 10) {
         return true;
      }
      return blackToo && ((c >> 16 & 0xFF) + (c >> 8 & 0xFF) + (c & 0xFF)) <= 30;
   }

   // ---- Bedrock geometry software renderer ----

   private static byte[] renderModel(String geoResource, String texResource, int size) {
      BufferedImage tex = loadImage(texResource);
      if (tex == null) {
         return null;
      }

      JsonObject root;
      try (InputStream stream = open(geoResource)) {
         if (stream == null) {
            throw new IOException("missing");
         }
         root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
      } catch (IOException | RuntimeException failure) {
         return null;
      }

      JsonObject geometry;
      try {
         geometry = root.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
      } catch (RuntimeException failure) {
         return null;
      }

      JsonObject desc = geometry.getAsJsonObject("description");
      float texWidth = desc != null && desc.has("texture_width") ? desc.get("texture_width").getAsFloat() : 64.0F;
      float texHeight = desc != null && desc.has("texture_height") ? desc.get("texture_height").getAsFloat() : 64.0F;
      if (texWidth <= 0.0F) texWidth = 64.0F;
      if (texHeight <= 0.0F) texHeight = 64.0F;

      List<Bone> bones = new ArrayList<>();
      Map<String, Bone> byName = new HashMap<>();
      for (JsonElement elem : geometry.getAsJsonArray("bones")) {
         JsonObject bj = elem.getAsJsonObject();
         String name = bj.get("name").getAsString();
         String parent = bj.has("parent") ? bj.get("parent").getAsString() : null;
         float[] pivot = vec(bj, "pivot", 3, 0.0F);
         float[] rotation = vec(bj, "rotation", 3, 0.0F);
         List<Plane> planes = new ArrayList<>();
         if (bj.has("cubes")) {
            for (JsonElement ce : bj.getAsJsonArray("cubes")) {
               readCube(ce.getAsJsonObject(), planes, texWidth, texHeight);
            }
         }
         Bone bone = new Bone(name, parent, pivot, rotation, planes);
         bones.add(bone);
         byName.put(name, bone);
      }

      Map<String, Matrix4f> transforms = new HashMap<>();
      List<Quad> quads = new ArrayList<>();
      for (Bone bone : bones) {
         if (bone.planes.isEmpty()) {
            continue;
         }
         Matrix4f transform = transformFor(bone, byName, transforms);
         for (Plane plane : bone.planes) {
            Matrix4f pm = new Matrix4f(transform)
               .translate(plane.pivotX(), plane.pivotY(), plane.pivotZ())
               .rotateZYX(plane.rotZ(), plane.rotY(), plane.rotX())
               .translate(-plane.pivotX(), -plane.pivotY(), -plane.pivotZ());
            Quad q = createQuad(plane, pm);
            if (q != null) {
               quads.add(q);
            }
         }
      }

      if (quads.isEmpty()) {
         return null;
      }

      return rasterize(quads, tex, size);
   }

   private static void readCube(JsonObject cube, List<Plane> planes, float texWidth, float texHeight) {
      float[] rawSize = vec(cube, "size", 3, 0.0F);
      float[] rawOrigin = vec(cube, "origin", 3, 0.0F);
      float[] size = rawSize;
      float[] origin = rawOrigin;
      int zeroAxis = zeroAxis(rawSize);
      float inflate = cube.has("inflate") ? cube.get("inflate").getAsFloat() : 0.0F;
      if (inflate != 0.0F) {
         origin = new float[]{rawOrigin[0] - inflate, rawOrigin[1] - inflate, rawOrigin[2] - inflate};
         size = new float[]{
            rawSize[0] + (zeroAxis == 1 ? 0.0F : 2.0F * inflate),
            rawSize[1] + (zeroAxis == 2 ? 0.0F : 2.0F * inflate),
            rawSize[2] + (zeroAxis == 3 ? 0.0F : 2.0F * inflate)
         };
      }

      float[] pivot = vec(cube, "pivot", 3, Float.NaN);
      if (Float.isNaN(pivot[0])) {
         pivot = new float[]{rawOrigin[0] + rawSize[0] / 2.0F, rawOrigin[1] + rawSize[1] / 2.0F, rawOrigin[2] + rawSize[2] / 2.0F};
      }
      float[] rot = vec(cube, "rotation", 3, 0.0F);
      JsonElement uv = cube.get("uv");
      if (uv == null) {
         return;
      }
      if (uv.isJsonObject()) {
         JsonObject faces = uv.getAsJsonObject();
         String[] names = zeroAxis == 0
            ? new String[]{"north", "south", "east", "west", "up", "down"}
            : new String[]{zeroAxis == 1 ? "east" : zeroAxis == 2 ? "up" : "north", zeroAxis == 1 ? "west" : zeroAxis == 2 ? "down" : "south"};
         for (String faceName : names) {
            JsonObject f = faces.getAsJsonObject(faceName);
            if (f != null && f.has("uv") && f.has("uv_size")) {
               float[] fuv = vec(f, "uv", 2, 0.0F);
               float[] fsz = vec(f, "uv_size", 2, 0.0F);
               planes.add(new Plane(origin, size, pivot, rot, fuv[0] / texWidth, fuv[1] / texHeight, fsz[0] / texWidth, fsz[1] / texHeight, faceName));
            }
         }
      } else if (uv.isJsonArray()) {
         float[] uva = vec(cube, "uv", 2, 0.0F);
         float u = uva[0];
         float v = uva[1];
         float w = rawSize[0];
         float h = rawSize[1];
         float d = rawSize[2];
         addBox(planes, "north", origin, size, pivot, rot, u + d, v + d, w, h, texWidth, texHeight);
         addBox(planes, "south", origin, size, pivot, rot, u + 2.0F * d + w, v + d, w, h, texWidth, texHeight);
         addBox(planes, "west", origin, size, pivot, rot, u, v + d, d, h, texWidth, texHeight);
         addBox(planes, "east", origin, size, pivot, rot, u + d + w, v + d, d, h, texWidth, texHeight);
         addBox(planes, "up", origin, size, pivot, rot, u + d, v, w, d, texWidth, texHeight);
         addBox(planes, "down", origin, size, pivot, rot, u + d + w, v, w, d, texWidth, texHeight);
      }
   }

   private static void addBox(List<Plane> planes, String face, float[] origin, float[] size, float[] pivot, float[] rot, float u, float v, float uw, float vh, float tw, float th) {
      planes.add(new Plane(origin, size, pivot, rot, u / tw, v / th, uw / tw, vh / th, face));
   }

   private static int zeroAxis(float[] size) {
      for (int i = 0; i < 3; i++) {
         if (Math.abs(size[i]) < 1.0E-4F) {
            return i + 1;
         }
      }
      return 0;
   }

   private static float[] vec(JsonObject o, String key, int n, float fallback) {
      float[] out = new float[n];
      java.util.Arrays.fill(out, fallback);
      if (!o.has(key)) {
         return out;
      }
      JsonArray a = o.getAsJsonArray(key);
      for (int i = 0; i < n && i < a.size(); i++) {
         out[i] = a.get(i).getAsFloat();
      }
      return out;
   }

   private static Matrix4f transformFor(Bone bone, Map<String, Bone> byName, Map<String, Matrix4f> cache) {
      Matrix4f cached = cache.get(bone.name);
      if (cached != null) {
         return cached;
      }
      Matrix4f parent = bone.parent != null && byName.containsKey(bone.parent)
         ? new Matrix4f(transformFor(byName.get(bone.parent), byName, cache))
         : new Matrix4f();
      float rx = (float)Math.toRadians(bone.rot[0]);
      float ry = (float)Math.toRadians(bone.rot[1]);
      float rz = (float)Math.toRadians(bone.rot[2]);
      Matrix4f t = parent.translate(bone.pivot[0], bone.pivot[1], bone.pivot[2])
         .rotateZYX(rz, ry, rx)
         .translate(-bone.pivot[0], -bone.pivot[1], -bone.pivot[2]);
      cache.put(bone.name, t);
      return t;
   }

   private static Vector3f faceNormal(String face) {
      return switch (face) {
         case "east" -> new Vector3f(1.0F, 0.0F, 0.0F);
         case "west" -> new Vector3f(-1.0F, 0.0F, 0.0F);
         case "up" -> new Vector3f(0.0F, 1.0F, 0.0F);
         case "down" -> new Vector3f(0.0F, -1.0F, 0.0F);
         case "south" -> new Vector3f(0.0F, 0.0F, 1.0F);
         default -> new Vector3f(0.0F, 0.0F, -1.0F);
      };
   }

   private static Quad createQuad(Plane plane, Matrix4f transform) {
      float x = plane.origin[0];
      float y = plane.origin[1];
      float z = plane.origin[2];
      float sx = plane.size[0];
      float sy = plane.size[1];
      float sz = plane.size[2];
      float nudge = Math.abs(sx) < 1.0E-4F || Math.abs(sy) < 1.0E-4F || Math.abs(sz) < 1.0E-4F ? 0.0F : 0.15F;
      float ox = 0.0F, oy = 0.0F, oz = 0.0F;
      switch (plane.face) {
         case "east" -> ox = nudge;
         case "west" -> ox = -nudge;
         case "up" -> oy = nudge;
         case "down" -> oy = -nudge;
         case "south" -> oz = nudge;
         default -> oz = -nudge;
      }
      float minX = x + ox;
      float maxX = x + sx + ox;
      float minY = y + oy;
      float maxY = y + sy + oy;
      float minZ = z + oz;
      float maxZ = z + sz + oz;
      Vector3f[] p = switch (plane.face) {
         case "east" -> new Vector3f[]{
            pt(transform, maxX, maxY, minZ), pt(transform, maxX, minY, minZ),
            pt(transform, maxX, minY, maxZ), pt(transform, maxX, maxY, maxZ)
         };
         case "west" -> new Vector3f[]{
            pt(transform, minX, maxY, maxZ), pt(transform, minX, minY, maxZ),
            pt(transform, minX, minY, minZ), pt(transform, minX, maxY, minZ)
         };
         case "up" -> new Vector3f[]{
            pt(transform, minX, maxY, minZ), pt(transform, minX, maxY, maxZ),
            pt(transform, maxX, maxY, maxZ), pt(transform, maxX, maxY, minZ)
         };
         case "down" -> new Vector3f[]{
            pt(transform, minX, minY, maxZ), pt(transform, minX, minY, minZ),
            pt(transform, maxX, minY, minZ), pt(transform, maxX, minY, maxZ)
         };
         case "south" -> new Vector3f[]{
            pt(transform, maxX, maxY, maxZ), pt(transform, maxX, minY, maxZ),
            pt(transform, minX, minY, maxZ), pt(transform, minX, maxY, maxZ)
         };
         default -> new Vector3f[]{
            pt(transform, minX, maxY, minZ), pt(transform, minX, minY, minZ),
            pt(transform, maxX, minY, minZ), pt(transform, maxX, maxY, minZ)
         };
      };
      float u0 = plane.u;
      float v0 = plane.v;
      float u1 = u0 + plane.uSize;
      float v1 = v0 + plane.vSize;
      float[] us = !plane.face.equals("east") && !plane.face.equals("west") ? new float[]{u0, u0, u1, u1} : new float[]{u1, u1, u0, u0};
      float[] vs = plane.face.equals("up") ? new float[]{v1, v0, v0, v1} : new float[]{v0, v1, v1, v0};
      Vector3f a = p[0];
      Vector3f b = p[1];
      Vector3f c = p[2];
      Vector3f normal = new Vector3f(b).sub(a).cross(new Vector3f(c).sub(a));
      if (normal.lengthSquared() < 1.0E-8F) {
         return null;
      }
      normal.normalize();
      Vector3f expected = faceNormal(plane.face);
      transform.transformDirection(expected).normalize();
      if (normal.dot(expected) < 0.0F) {
         Vector3f tmp = p[1]; p[1] = p[3]; p[3] = tmp;
         float t = us[1]; us[1] = us[3]; us[3] = t;
         t = vs[1]; vs[1] = vs[3]; vs[3] = t;
         normal.negate();
      }
      return new Quad(p, us, vs, normal);
   }

   private static Vector3f pt(Matrix4f transform, float x, float y, float z) {
      return transform.transformPosition(x, y, z, new Vector3f());
   }

   private static byte[] rasterize(List<Quad> quads, BufferedImage tex, int size) {
      int tw = tex.getWidth();
      int th = tex.getHeight();
      int[] pixels = tex.getRGB(0, 0, tw, th, null, 0, tw);
      int frames = th > tw && th % tw == 0 ? th / tw : 1;
      float sliceH = (float)th / (float)frames;

      // Turn the model a bit so flat parts (hat brims, planes) get some depth in the preview.
      float yaw = (float)Math.toRadians(-24.0);
      float pitch = (float)Math.toRadians(14.0);
      float cyaw = (float)Math.cos(yaw), syaw = (float)Math.sin(yaw);
      float cpit = (float)Math.cos(pitch), spit = (float)Math.sin(pitch);
      float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
      for (Quad q : quads) {
         for (int i = 0; i < 4; i++) {
            Vector3f v = q.positions[i];
            float rx = v.x * cyaw + v.z * syaw;
            float rz = -v.x * syaw + v.z * cyaw;
            float ry = v.y * cpit - rz * spit;
            float rz2 = v.y * spit + rz * cpit;
            q.positions[i] = new Vector3f(rx, ry, rz2);
            minX = Math.min(minX, rx);
            maxX = Math.max(maxX, rx);
            minY = Math.min(minY, ry);
            maxY = Math.max(maxY, ry);
         }
         Vector3f n = q.normal;
         float nx = n.x * cyaw + n.z * syaw;
         float nz = -n.x * syaw + n.z * cyaw;
         float ny = n.y * cpit - nz * spit;
         float nz2 = n.y * spit + nz * cpit;
         q.normal.set(nx, ny, nz2);
      }
      float spanX = Math.max(1.0E-3F, maxX - minX);
      float spanY = Math.max(1.0E-3F, maxY - minY);
      float span = Math.max(spanX, spanY);
      int res = size * 2;
      float scale = (float)res * 0.9F / span;
      float cx = (float)res / 2.0F - (minX + maxX) / 2.0F * scale;
      float cy = (float)res / 2.0F + (minY + maxY) / 2.0F * scale;

      int[] color = new int[res * res];
      Vector3f light = new Vector3f(0.25F, 0.55F, -0.8F).normalize();
      List<Quad> ordered = new ArrayList<>(quads);
      ordered.sort((a, b) -> Float.compare(meanZ(b), meanZ(a)));

      for (Quad q : ordered) {
         float shade = 0.7F + 0.3F * Math.abs(q.normal.dot(light));
         int tint = Math.max(0, Math.min(255, Math.round(255.0F * shade)));
         float[] px = new float[4], py = new float[4], pz = new float[4];
         for (int i = 0; i < 4; i++) {
            px[i] = cx + q.positions[i].x * scale;
            py[i] = cy - q.positions[i].y * scale;
            pz[i] = q.positions[i].z;
         }
         drawTriangle(px, py, pz, q.us, q.vs, 0, 1, 2, res, color, pixels, tw, th, sliceH, tint);
         drawTriangle(px, py, pz, q.us, q.vs, 0, 2, 3, res, color, pixels, tw, th, sliceH, tint);
      }

      BufferedImage big = new BufferedImage(res, res, 2);
      big.setRGB(0, 0, res, res, color, 0, res);
      BufferedImage half = downsample(big);
      BufferedImage trimmed = trim(half, false);
      return encode(trimmed == null ? half : trimmed);
   }

   private static float meanZ(Quad q) {
      float z = 0.0F;
      for (Vector3f v : q.positions) z += v.z;
      return z / 4.0F;
   }

   private static void drawTriangle(
      float[] px, float[] py, float[] pz, float[] us, float[] vs, int i0, int i1, int i2,
      int res, int[] color, int[] tex, int tw, int th, float sliceH, int tint
   ) {
      float x0 = px[i0], y0 = py[i0], z0 = pz[i0];
      float x1 = px[i1], y1 = py[i1], z1 = pz[i1];
      float x2 = px[i2], y2 = py[i2], z2 = pz[i2];
      float area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0);
      if (Math.abs(area) < 1.0E-5F) {
         return;
      }
      int minX = Math.max(0, (int)Math.floor(Math.min(x0, Math.min(x1, x2))));
      int maxX = Math.min(res - 1, (int)Math.ceil(Math.max(x0, Math.max(x1, x2))));
      int minY = Math.max(0, (int)Math.floor(Math.min(y0, Math.min(y1, y2))));
      int maxY = Math.min(res - 1, (int)Math.ceil(Math.max(y0, Math.max(y1, y2))));
      float u0 = us[i0], v0 = vs[i0], u1 = us[i1], v1 = vs[i1], u2 = us[i2], v2 = vs[i2];
      for (int y = minY; y <= maxY; y++) {
         float fy = y + 0.5F;
         int row = y * res;
         for (int x = minX; x <= maxX; x++) {
            float fx = x + 0.5F;
            float w0 = ((y1 - y2) * (fx - x2) + (x2 - x1) * (fy - y2)) / area;
            if (w0 < -1.0E-4F || w0 > 1.0001F) {
               continue;
            }
            float w1 = ((y2 - y0) * (fx - x2) + (x0 - x2) * (fy - y2)) / area;
            if (w1 < -1.0E-4F || w0 + w1 > 1.0001F) {
               continue;
            }
            float w2 = 1.0F - w0 - w1;
            int idx = row + x;
            float u = w0 * u0 + w1 * u1 + w2 * u2;
            float v = w0 * v0 + w1 * v1 + w2 * v2;
            if (v < 0.0F) {
               v -= (float)Math.floor((double)v);
            }
            if (v > 1.0F) {
               v -= (float)Math.floor((double)v);
            }
            int tx = Math.max(0, Math.min(tw - 1, Math.round(u * (float)(tw - 1))));
            int ty = Math.max(0, Math.min((int)sliceH - 1, Math.round(v * (sliceH - 1.0F))));
            int tc = tex[ty * tw + tx];
            int alpha = tc >>> 24;
            if (alpha < 8) {
               continue;
            }
            int r = (tc >> 16 & 0xFF) * tint / 255;
            int g = (tc >> 8 & 0xFF) * tint / 255;
            int b = (tc & 0xFF) * tint / 255;
            int dst = color[idx];
            if (dst == 0 || alpha >= 250) {
               color[idx] = alpha << 24 | r << 16 | g << 8 | b;
            } else {
               int da = dst >>> 24;
               int dr = dst >> 16 & 0xFF;
               int dg = dst >> 8 & 0xFF;
               int db = dst & 0xFF;
               int outA = Math.min(255, alpha + da * (255 - alpha) / 255);
               int outR = (r * alpha + dr * da * (255 - alpha) / 255) / Math.max(1, outA);
               int outG = (g * alpha + dg * da * (255 - alpha) / 255) / Math.max(1, outA);
               int outB = (b * alpha + db * da * (255 - alpha) / 255) / Math.max(1, outA);
               color[idx] = outA << 24 | outR << 16 | outG << 8 | outB;
            }
         }
      }
   }

   private static byte[] encode(BufferedImage image) {
      try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
         ImageIO.write(image, "png", bytes);
         return bytes.toByteArray();
      } catch (IOException failure) {
         return null;
      }
   }

   private static record Plane(float[] origin, float[] size, float[] pivot, float[] rot, float u, float v, float uSize, float vSize, String face) {
      float pivotX() { return this.pivot[0]; }
      float pivotY() { return this.pivot[1]; }
      float pivotZ() { return this.pivot[2]; }
      float rotX() { return (float)Math.toRadians(this.rot[0]); }
      float rotY() { return (float)Math.toRadians(this.rot[1]); }
      float rotZ() { return (float)Math.toRadians(this.rot[2]); }
   }

   private static record Bone(String name, String parent, float[] pivot, float[] rot, List<Plane> planes) {
   }

   private static record Quad(Vector3f[] positions, float[] us, float[] vs, Vector3f normal) {
   }
}
