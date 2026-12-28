package dev.octoclient.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import dev.octoclient.module.cosmetics.AccessoryDesigns;
import dev.octoclient.module.cosmetics.HatDesigns;
import dev.octoclient.module.cosmetics.WingDesigns;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class WingModelRenderer {
   private static final Map<String, WingModelRenderer.Model> MODELS = new HashMap<>();
   private static final Map<Identifier, WingModelRenderer.TextureAnimation> TEXTURE_ANIMATIONS = new HashMap<>();
   private static final Set<String> WARNED_ANIMATION_EXPRESSIONS = new HashSet<>();
   private static final WingModelRenderer.TextureAnimation STILL = new WingModelRenderer.TextureAnimation(1, 1.0F, 50L);

   private WingModelRenderer() {
   }

   static void render(WingDesigns.Design design, ModelPart attachment, PoseStack pose, SubmitNodeCollector collector, int light, float animationTime) {
      render(
         design.texturePath(),
         design.geometryResource(),
         design.animationResource(),
         design.texture(),
         "armorBody",
         24.016F,
         -1.0F,
         1.0F,
         -1.0F,
         true,
         design.scale(),
         design.offsetX(),
         design.offsetY(),
         design.offsetZ(),
         null,
         attachment,
         pose,
         collector,
         light,
         animationTime,
         true
      );
   }

   static void render(
      AccessoryDesigns.Design design,
      String attachmentBone,
      ModelPart attachment,
      PoseStack pose,
      SubmitNodeCollector collector,
      int light,
      float animationTime
   ) {
      render(design, attachmentBone, design.texture(), attachment, pose, collector, light, animationTime);
   }

   static void render(
      AccessoryDesigns.Design design,
      String attachmentBone,
      Identifier texture,
      ModelPart attachment,
      PoseStack pose,
      SubmitNodeCollector collector,
      int light,
      float animationTime
   ) {
      render(
         design.folder() + "#" + attachmentBone,
         design.geometryResource(),
         design.animationResource(),
         texture,
         attachmentBone,
         24.016F,
         -1.0F,
         1.0F,
         "armorRightArm".equals(attachmentBone) ? 1.0F : -1.0F,
         false,
         design.scale(),
         0.0F,
         0.0F,
         0.0F,
         design.reversedSwordBone(),
         attachment,
         pose,
         collector,
         light,
         animationTime,
         false
      );
   }

   static void render(HatDesigns.Design design, ModelPart attachment, PoseStack pose, SubmitNodeCollector collector, int light, float animationTime) {
      render(
         design.modelPath(),
         design.geometryResource(),
         design.animationResource(),
         design.texture(),
         "armorHead",
         24.016F,
         -1.0F,
         1.0F,
         -1.0F,
         false,
         design.scale(),
         design.offsetX(),
         design.offsetY(),
         design.offsetZ(),
         null,
         attachment,
         pose,
         collector,
         light,
         animationTime,
         false
      );
   }

   static void render(
      String key,
      String geometryResource,
      String animationResource,
      Identifier texture,
      String bodyBone,
      float yOrigin,
      float yDirection,
      float zDirection,
      boolean emissive,
      ModelPart attachment,
      PoseStack pose,
      SubmitNodeCollector collector,
      int light,
      float animationTime
   ) {
      render(
         key,
         geometryResource,
         animationResource,
         texture,
         bodyBone,
         yOrigin,
         yDirection,
         zDirection,
         -1.0F,
         emissive,
         1.0F,
         0.0F,
         0.0F,
         0.0F,
         null,
         attachment,
         pose,
         collector,
         light,
         animationTime,
         false
      );
   }

   private static void render(
      String key,
      String geometryResource,
      String animationResource,
      Identifier texture,
      String bodyBone,
      float yOrigin,
      float yDirection,
      float zDirection,
      float xDirection,
      boolean emissive,
      float scale,
      float offsetX,
      float offsetY,
      float offsetZ,
      String reversedSwordBone,
      ModelPart attachment,
      PoseStack pose,
      SubmitNodeCollector collector,
      int light,
      float animationTime,
      boolean pinToBody
   ) {
      WingModelRenderer.Model model = MODELS.computeIfAbsent(key, ignored -> load(key, geometryResource, animationResource, bodyBone));
      Map<String, WingModelRenderer.Bone> byName = new HashMap<>();
      model.bones().forEach(bone -> byName.put(bone.name(), bone));
      Map<String, Matrix4f> transforms = new HashMap<>();
      List<WingModelRenderer.Quad> quads = new ArrayList<>();

      for (WingModelRenderer.Bone bone : model.bones()) {
         if (isWingBone(bone, byName, bodyBone)) {
            Matrix4f transform = transformFor(bone, byName, transforms, model.animations(), animationTime, reversedSwordBone);

            for (WingModelRenderer.Plane plane : bone.planes()) {
               Matrix4f planeTransform = new Matrix4f(transform)
                  .translate(plane.pivotX(), plane.pivotY(), plane.pivotZ())
                  .rotateZYX(plane.rotationZ(), plane.rotationY(), plane.rotationX())
                  .translate(-plane.pivotX(), -plane.pivotY(), -plane.pivotZ());
               quads.add(
                  createQuad(
                     plane,
                     planeTransform,
                     yOrigin,
                     yDirection,
                     zDirection,
                     xDirection,
                     attachment == null ? 0.0F : attachment.x,
                     attachment == null ? 0.0F : attachment.y,
                     attachment == null ? 0.0F : attachment.z
                  )
               );
            }
         }
      }

      if (pinToBody && !quads.isEmpty()) {
         float inner = 0.0F;
         boolean found = false;

         for (WingModelRenderer.Quad quad : quads) {
            for (Vector3f corner : quad.positions()) {
               if (!found || Math.abs(corner.x) < Math.abs(inner)) {
                  inner = corner.x;
                  found = true;
               }
            }
         }

         float target = 3.75F / 16.0F;
         float absInner = Math.abs(inner);
         if (found && absInner > target) {
            float shift = Math.signum(inner) * (absInner - target);

            for (WingModelRenderer.Quad quad : quads) {
               for (Vector3f corner : quad.positions()) {
                  corner.x -= shift;
               }
            }
         }
      }

      RenderType renderType = RenderTypes.entityCutout(texture);
      WingModelRenderer.TextureAnimation animation = TEXTURE_ANIMATIONS.computeIfAbsent(texture, WingModelRenderer::readTextureAnimation);
      int frame = animation.frame();
      float vOffset = (float)frame * animation.vSlice();
      float vScale = animation.vSlice();
      pose.pushPose();
      applyCosmeticScale(pose, byName.get(bodyBone), scale);
      if (offsetX != 0.0F || offsetY != 0.0F || offsetZ != 0.0F) {
         pose.translate(-offsetX * scale / 16.0F, -offsetY * scale / 16.0F + 0.0875F, offsetZ * scale / 16.0F);
      }

      collector.submitCustomGeometry(pose, renderType, (p, vertices) -> {
         for (WingModelRenderer.Quad quad : quads) {
            emit(vertices, p, light, quad, vOffset, vScale);
         }
      });
      pose.popPose();
   }

   private static void applyCosmeticScale(PoseStack pose, WingModelRenderer.Bone body, float scale) {
      if (scale != 1.0F) {
         if (body == null) {
            pose.scale(scale, scale, scale);
         } else {
            float pivotX = -body.pivotX() / 16.0F;
            float pivotY = (24.016F - body.pivotY()) / 16.0F;
            float pivotZ = body.pivotZ() / 16.0F;
            pose.translate(pivotX, pivotY, pivotZ);
            pose.scale(scale, scale, scale);
            pose.translate(-pivotX, -pivotY, -pivotZ);
         }
      }
   }

   private static WingModelRenderer.Model load(String name, String geometryResource, String animationResource, String bodyBone) {
      try {
         WingModelRenderer.Model var12;
         try (InputStream stream = WingModelRenderer.class.getResourceAsStream(geometryResource)) {
            if (stream == null) {
               throw new IOException("Missing cosmetic model " + geometryResource);
            }

            JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject geometry = root.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            JsonObject description = geometry.getAsJsonObject("description");
            float textureWidth = description.get("texture_width").getAsFloat();
            float textureHeight = description.get("texture_height").getAsFloat();
            List<WingModelRenderer.Bone> bones = readBones(geometry.getAsJsonArray("bones"), textureWidth, textureHeight);
            Map<String, WingModelRenderer.Bone> byName = new HashMap<>();
            bones.forEach(bone -> byName.put(bone.name(), bone));
            if (bones.stream().noneMatch(bone -> !bone.planes().isEmpty() && isWingBone(bone, byName, bodyBone))) {
               throw new IOException("Cosmetic model has no renderable geometry: " + geometryResource);
            }

            var12 = new WingModelRenderer.Model(bones, readAnimations(animationResource));
         }

         return var12;
      } catch (RuntimeException | IOException var15) {
         throw new IllegalStateException("Failed to load cosmetic model " + name, var15);
      }
   }

   private static List<WingModelRenderer.Bone> readBones(JsonArray array, float textureWidth, float textureHeight) {
      List<WingModelRenderer.Bone> bones = new ArrayList<>(array.size());

      for (JsonElement element : array) {
         JsonObject json = element.getAsJsonObject();
         String name = json.get("name").getAsString();
         String parent = json.has("parent") ? json.get("parent").getAsString() : null;
         float[] pivot = vector(json, "pivot", new float[]{0.0F, 0.0F, 0.0F});
         float[] rotation = vector(json, "rotation", new float[]{0.0F, 0.0F, 0.0F});
         List<WingModelRenderer.Plane> planes = new ArrayList<>();
         if (json.has("cubes")) {
            for (JsonElement cubeElement : json.getAsJsonArray("cubes")) {
               JsonObject cube = cubeElement.getAsJsonObject();
               float[] rawSize = vector(cube, "size", new float[]{0.0F, 0.0F, 0.0F});
               float[] rawOrigin = vector(cube, "origin", new float[]{0.0F, 0.0F, 0.0F});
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

               float[] cubePivot = vector(
                  cube, "pivot", new float[]{rawOrigin[0] + rawSize[0] / 2.0F, rawOrigin[1] + rawSize[1] / 2.0F, rawOrigin[2] + rawSize[2] / 2.0F}
               );
               float[] cubeRotation = vector(cube, "rotation", new float[]{0.0F, 0.0F, 0.0F});
               JsonElement uvElement = cube.get("uv");
               if (uvElement != null && uvElement.isJsonObject()) {
                  JsonObject uvFaces = uvElement.getAsJsonObject();
                  String[] faceNames = zeroAxis == 0 ? new String[]{"north", "south", "east", "west", "up", "down"} : paneFace(uvFaces, zeroAxis);

                  for (String faceName : faceNames) {
                     JsonObject face = uvFaces.getAsJsonObject(faceName);
                     if (face != null && face.has("uv") && face.has("uv_size")) {
                        float[] uv = vector(face, "uv", new float[]{0.0F, 0.0F});
                        float[] uvSize = vector(face, "uv_size", new float[]{0.0F, 0.0F});
                        planes.add(
                           new WingModelRenderer.Plane(
                              origin,
                              size,
                              cubePivot,
                              cubeRotation,
                              uv[0] / textureWidth,
                              uv[1] / textureHeight,
                              uvSize[0] / textureWidth,
                              uvSize[1] / textureHeight,
                              faceName
                           )
                        );
                     }
                  }
               } else if (uvElement != null && uvElement.isJsonArray() && zeroAxis == 0) {
                  JsonArray uvArray = uvElement.getAsJsonArray();
                  if (uvArray.size() >= 2) {
                     float u = uvArray.get(0).getAsFloat();
                     float v = uvArray.get(1).getAsFloat();
                     float w = rawSize[0];
                     float h = rawSize[1];
                     float d = rawSize[2];
                     addBoxPlane(planes, "north", origin, size, cubePivot, cubeRotation, u + d, v + d, w, h, textureWidth, textureHeight);
                     addBoxPlane(planes, "south", origin, size, cubePivot, cubeRotation, u + 2.0F * d + w, v + d, w, h, textureWidth, textureHeight);
                     addBoxPlane(planes, "west", origin, size, cubePivot, cubeRotation, u, v + d, d, h, textureWidth, textureHeight);
                     addBoxPlane(planes, "east", origin, size, cubePivot, cubeRotation, u + d + w, v + d, d, h, textureWidth, textureHeight);
                     addBoxPlane(planes, "up", origin, size, cubePivot, cubeRotation, u + d, v, w, d, textureWidth, textureHeight);
                     addBoxPlane(planes, "down", origin, size, cubePivot, cubeRotation, u + d + w, v, w, d, textureWidth, textureHeight);
                  }
               }
            }
         }

         bones.add(new WingModelRenderer.Bone(name, parent, pivot, rotation, List.copyOf(planes)));
      }

      return bones;
   }

   private static void addBoxPlane(
      List<WingModelRenderer.Plane> planes,
      String face,
      float[] origin,
      float[] size,
      float[] pivot,
      float[] rotation,
      float u,
      float v,
      float uSize,
      float vSize,
      float textureWidth,
      float textureHeight
   ) {
      planes.add(
         new WingModelRenderer.Plane(
            origin, size, pivot, rotation, u / textureWidth, v / textureHeight, uSize / textureWidth, vSize / textureHeight, face
         )
      );
   }

   private static int zeroAxis(float[] size) {
      for (int i = 0; i < size.length; i++) {
         if (Math.abs(size[i]) < 1.0E-4F) {
            return i + 1;
         }
      }

      return 0;
   }

   private static String[] paneFace(JsonObject uvFaces, int zeroAxis) {
      String first;
      String second;
      switch (zeroAxis) {
         case 1:
            first = "east";
            second = "west";
            break;
         case 2:
            first = "up";
            second = "down";
            break;
         default:
            first = "north";
            second = "south";
      }

      boolean hasFirst = uvFaces.has(first);
      boolean hasSecond = uvFaces.has(second);
      return hasFirst && hasSecond ? new String[]{first, second} : new String[]{hasFirst ? first : second};
   }

   private static boolean isWingBone(WingModelRenderer.Bone bone, Map<String, WingModelRenderer.Bone> byName, String bodyBone) {
      if ("armorBody".equalsIgnoreCase(bodyBone)) {
         String name = bone.name().toLowerCase(Locale.ROOT);
         if (name.contains("head") || name.contains("helmet") || name.contains("hat")) {
            return false;
         }
      }

      WingModelRenderer.Bone current = bone;

      while (current != null) {
         if (current.name().equalsIgnoreCase(bodyBone)) {
            return true;
         }

         current = current.parent() == null ? null : byName.get(current.parent());
      }

      return false;
   }

   private static Matrix4f transformFor(
      WingModelRenderer.Bone bone,
      Map<String, WingModelRenderer.Bone> byName,
      Map<String, Matrix4f> cache,
      Map<String, WingModelRenderer.BoneAnimation> animations,
      float animationTime,
      String reversedSwordBone
   ) {
      Matrix4f cached = cache.get(bone.name());
      if (cached != null) {
         return cached;
      } else {
         Matrix4f parent = bone.parent() != null && byName.containsKey(bone.parent())
            ? new Matrix4f(transformFor(byName.get(bone.parent()), byName, cache, animations, animationTime, reversedSwordBone))
            : new Matrix4f();
         WingModelRenderer.BoneAnimation animation = animations.get(bone.name().toLowerCase(Locale.ROOT));
         float[] animatedRotation = animation != null && animation.rotation() != null ? animation.rotation().at(animationTime) : new float[3];
         float[] animatedPosition = animation != null && animation.position() != null ? animation.position().at(animationTime) : new float[3];
         float[] animatedScale = animation != null && animation.scale() != null ? animation.scale().at(animationTime) : new float[]{1.0F, 1.0F, 1.0F};
         float rotationX = bone.rotationX() + (float)Math.toRadians((double)animatedRotation[0]);
         if (bone.name().equalsIgnoreCase(reversedSwordBone)) {
            rotationX = -rotationX;
         }

         Matrix4f transform = parent.translate(animatedPosition[0], animatedPosition[1], animatedPosition[2])
            .translate(bone.pivotX(), bone.pivotY(), bone.pivotZ())
            .rotateZYX(
               bone.rotationZ() + (float)Math.toRadians((double)animatedRotation[2]),
               bone.rotationY() + (float)Math.toRadians((double)animatedRotation[1]),
               rotationX
            )
            .scale(animatedScale[0], animatedScale[1], animatedScale[2])
            .translate(-bone.pivotX(), -bone.pivotY(), -bone.pivotZ());
         cache.put(bone.name(), transform);
         return transform;
      }
   }

   private static Map<String, WingModelRenderer.BoneAnimation> readAnimations(String animationResource) throws IOException {
      Map loop;
      try (InputStream stream = WingModelRenderer.class.getResourceAsStream(animationResource)) {
         if (stream == null) {
            return Map.of();
         }

         JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
         JsonObject animations = root.getAsJsonObject("animations");
         JsonObject idle = animations.has("nrc.idle")
            ? animations.getAsJsonObject("nrc.idle")
            : animations.entrySet()
               .stream()
               .map(entryx -> ((JsonElement)entryx.getValue()).getAsJsonObject())
               .filter(animation -> animation.has("bones"))
               .findFirst()
               .orElse(null);
         if (idle != null && idle.has("bones")) {
            boolean loopx = !idle.has("loop") || idle.get("loop").getAsBoolean();
            float animationLength = idle.has("animation_length") ? idle.get("animation_length").getAsFloat() : 0.0F;
            if (animationLength <= 0.0F && loopx) {
               animationLength = inferAnimationLength(idle);
            }

            Map<String, WingModelRenderer.BoneAnimation> result = new HashMap<>();

            for (Entry<String, JsonElement> entry : idle.getAsJsonObject("bones").entrySet()) {
               JsonObject tracks = entry.getValue().getAsJsonObject();
               result.put(
                  entry.getKey().toLowerCase(Locale.ROOT),
                  new WingModelRenderer.BoneAnimation(
                     tracks.has("rotation") ? vectorTrack(tracks.get("rotation"), animationLength, 0.0F) : null,
                     tracks.has("position") ? vectorTrack(tracks.get("position"), animationLength, 0.0F) : null,
                     tracks.has("scale") ? vectorTrack(tracks.get("scale"), animationLength, 1.0F) : null
                  )
               );
            }

            return Map.copyOf(result);
         }

         loop = Map.of();
      }

      return loop;
   }

   private static float inferAnimationLength(JsonObject animation) {
      float max = 0.0F;
      JsonObject bones = animation.getAsJsonObject("bones");

      for (Entry<String, JsonElement> bone : bones.entrySet()) {
         JsonObject tracks = bone.getValue().getAsJsonObject();

         for (String name : new String[]{"rotation", "position", "scale"}) {
            if (tracks.has(name) && tracks.get(name).isJsonObject()) {
               JsonObject track = tracks.getAsJsonObject(name);
               if (!track.has("vector")) {
                  for (String time : track.keySet()) {
                     try {
                        max = Math.max(max, Float.parseFloat(time));
                     } catch (NumberFormatException var14) {
                     }
                  }
               }
            }
         }
      }

      return max;
   }

   private static WingModelRenderer.VectorTrack vectorTrack(JsonElement element, float animationLength, float defaultValue) {
      JsonElement vector = element;
      if (element.isJsonObject() && element.getAsJsonObject().has("vector")) {
         vector = element.getAsJsonObject().get("vector");
      }

      if (vector.isJsonPrimitive() && vector.getAsJsonPrimitive().isNumber()) {
         float scalar = vector.getAsFloat();
         WingModelRenderer.ComponentTrack constant = new WingModelRenderer.ComponentTrack(scalar, null, List.of());
         return new WingModelRenderer.VectorTrack(
            new WingModelRenderer.ComponentTrack[]{constant, constant, constant}, animationLength
         );
      } else if (vector.isJsonArray()) {
         JsonArray components = vector.getAsJsonArray();
         WingModelRenderer.ComponentTrack[] tracks = new WingModelRenderer.ComponentTrack[3];

         for (int i = 0; i < tracks.length; i++) {
            tracks[i] = componentTrack(i < components.size() ? components.get(i) : null, defaultValue);
         }

         return new WingModelRenderer.VectorTrack(tracks, animationLength);
      } else if (!vector.isJsonObject()) {
         return new WingModelRenderer.VectorTrack(
            new WingModelRenderer.ComponentTrack[]{
               new WingModelRenderer.ComponentTrack(defaultValue, null, List.of()),
               new WingModelRenderer.ComponentTrack(defaultValue, null, List.of()),
               new WingModelRenderer.ComponentTrack(defaultValue, null, List.of())
            },
            animationLength
         );
      } else {
         JsonObject keyframes = vector.getAsJsonObject();
         WingModelRenderer.ComponentTrack[] tracks = new WingModelRenderer.ComponentTrack[3];

         for (int component = 0; component < 3; component++) {
            List<WingModelRenderer.Keyframe> frames = new ArrayList<>();

            for (Entry<String, JsonElement> frame : keyframes.entrySet()) {
               JsonElement value = frame.getValue();
               String lerpMode = "linear";
               if (value.isJsonObject()) {
                  JsonObject frameObject = value.getAsJsonObject();
                  if (frameObject.has("lerp_mode")) {
                     lerpMode = frameObject.get("lerp_mode").getAsString();
                  }

                  if (frameObject.has("post") || frameObject.has("pre")) {
                     value = frameObject.has("post") ? frameObject.get("post") : frameObject.get("pre");
                  } else if (frameObject.has("vector")) {
                     value = frameObject.get("vector");
                  } else {
                     value = null;
                  }
               }

               if (value != null && value.isJsonArray() && value.getAsJsonArray().size() > component) {
                  frames.add(
                     new WingModelRenderer.Keyframe(
                        Float.parseFloat(frame.getKey()), componentTrack(value.getAsJsonArray().get(component), defaultValue), lerpMode
                     )
                  );
               }
            }

            frames.sort(Comparator.comparingDouble(WingModelRenderer.Keyframe::time));
            tracks[component] = new WingModelRenderer.ComponentTrack(defaultValue, null, List.copyOf(frames));
         }

         return new WingModelRenderer.VectorTrack(tracks, animationLength);
      }
   }

   private static WingModelRenderer.ComponentTrack componentTrack(JsonElement value, float defaultValue) {
      if (value == null || value.isJsonNull()) {
         return new WingModelRenderer.ComponentTrack(defaultValue, null, List.of());
      } else if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
         return new WingModelRenderer.ComponentTrack(value.getAsFloat(), null, List.of());
      } else {
         return value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()
            ? new WingModelRenderer.ComponentTrack(0.0F, value.getAsString(), List.of())
            : new WingModelRenderer.ComponentTrack(defaultValue, null, List.of());
      }
   }

   private static float evaluate(String expression, float time) {
      try {
         return new WingModelRenderer.ExpressionParser(expression, time).parse();
      } catch (IllegalArgumentException var3) {
         throw new IllegalStateException("Unsupported wing animation expression: " + expression, var3);
      }
   }

   private static WingModelRenderer.Quad createQuad(
      WingModelRenderer.Plane plane,
      Matrix4f transform,
      float yOrigin,
      float yDirection,
      float zDirection,
      float xDirection,
      float anchorX,
      float anchorY,
      float anchorZ
   ) {
      float x = plane.origin()[0];
      float y = plane.origin()[1];
      float z = plane.origin()[2];
      float sx = plane.size()[0];
      float sy = plane.size()[1];
      float sz = plane.size()[2];
      float nudge = zeroAxis(plane.size()) == 0 ? 0.0F : 0.15F;
      float ox = 0.0F;
      float oy = 0.0F;
      float oz = 0.0F;
      String faceKey = plane.face();
      switch (faceKey) {
         case "east":
            ox = nudge;
            break;
         case "west":
            ox = -nudge;
            break;
         case "up":
            oy = nudge;
            break;
         case "down":
            oy = -nudge;
            break;
         case "south":
            oz = nudge;
            break;
         default:
            oz = -nudge;
      }

      float minX = x + ox;
      float maxX = x + sx + ox;
      float minY = y + oy;
      float maxY = y + sy + oy;
      float minZ = z + oz;
      float maxZ = z + sz + oz;

      Vector3f[] positions = switch (faceKey) {
         case "east" -> new Vector3f[]{
         point(transform, maxX, maxY, minZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, maxX, minY, minZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, maxX, minY, maxZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, maxX, maxY, maxZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ)
      };
         case "west" -> new Vector3f[]{
         point(transform, minX, maxY, maxZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, minX, minY, maxZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, minX, minY, minZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, minX, maxY, minZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ)
      };
         case "up" -> new Vector3f[]{
         point(transform, minX, maxY, minZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, minX, maxY, maxZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, maxX, maxY, maxZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, maxX, maxY, minZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ)
      };
         case "down" -> new Vector3f[]{
         point(transform, minX, minY, maxZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, minX, minY, minZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, maxX, minY, minZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, maxX, minY, maxZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ)
      };
         case "south" -> new Vector3f[]{
         point(transform, maxX, maxY, maxZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, maxX, minY, maxZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, minX, minY, maxZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, minX, maxY, maxZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ)
      };
         default -> new Vector3f[]{
         point(transform, minX, maxY, minZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, minX, minY, minZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, maxX, minY, minZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ),
         point(transform, maxX, maxY, minZ, yOrigin, yDirection, zDirection, xDirection, anchorX, anchorY, anchorZ)
      };
      };
      float u0 = plane.u();
      float v0 = plane.v();
      float u1 = u0 + plane.uSize();
      float v1 = v0 + plane.vSize();
      float[] us = !plane.face().equals("east") && !plane.face().equals("west") ? new float[]{u0, u0, u1, u1} : new float[]{u1, u1, u0, u0};
      float[] vs = plane.face().equals("up") ? new float[]{v1, v0, v0, v1} : new float[]{v0, v1, v1, v0};
      Vector3f a = positions[0];
      Vector3f b = positions[1];
      Vector3f c = positions[2];
      Vector3f normal = new Vector3f(b).sub(a).cross(new Vector3f(c).sub(a)).normalize();
      Vector3f expectedNormal = faceNormal(plane.face());
      transform.transformDirection(expectedNormal);
      expectedNormal.set(expectedNormal.x * xDirection, expectedNormal.y * yDirection, expectedNormal.z * zDirection).normalize();
      if (normal.dot(expectedNormal) < 0.0F) {
         swap(positions, 1, 3);
         swap(us, 1, 3);
         swap(vs, 1, 3);
         normal.negate();
      }

      return new WingModelRenderer.Quad(positions, us, vs, normal);
   }

   private static void swap(Vector3f[] values, int first, int second) {
      Vector3f value = values[first];
      values[first] = values[second];
      values[second] = value;
   }

   private static void swap(float[] values, int first, int second) {
      float value = values[first];
      values[first] = values[second];
      values[second] = value;
   }

   private static Vector3f point(
      Matrix4f transform,
      float x,
      float y,
      float z,
      float yOrigin,
      float yDirection,
      float zDirection,
      float xDirection,
      float anchorX,
      float anchorY,
      float anchorZ
   ) {
      Vector3f point = transform.transformPosition(x, y, z, new Vector3f());
      return new Vector3f(
         (point.x * xDirection - anchorX) / 16.0F, ((point.y - yOrigin) * yDirection - anchorY) / 16.0F, (point.z * zDirection - anchorZ) / 16.0F
      );
   }

   private static void emit(VertexConsumer vertices, Pose pose, int light, WingModelRenderer.Quad quad, float vOffset, float vScale) {
      for (int i = 0; i < 4; i++) {
         vertex(vertices, pose, light, quad, i, quad.normal(), vOffset, vScale);
      }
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

   private static void vertex(
      VertexConsumer vertices, Pose pose, int light, WingModelRenderer.Quad quad, int index, Vector3f normal, float vOffset, float vScale
   ) {
      Vector3f point = quad.positions()[index];
      vertices.addVertex(pose, point.x, point.y, point.z)
         .setColor(255, 255, 255, 255)
         .setUv(quad.us()[index], vOffset + quad.vs()[index] * vScale)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(light)
         .setNormal(pose, normal.x, normal.y, normal.z);
   }

   private static WingModelRenderer.TextureAnimation readTextureAnimation(Identifier texture) {
      String resource = "/assets/" + texture.getNamespace() + "/" + texture.getPath();

      int width;
      int height;
      try {
         label155: {
            WingModelRenderer.TextureAnimation frameMillis;
            try (InputStream png = WingModelRenderer.class.getResourceAsStream(resource)) {
               if (png == null) {
                  return STILL;
               }

               byte[] header = png.readNBytes(24);
               if (header.length >= 24 && (header[0] & 255) == 137 && header[1] == 80) {
                  width = bigEndianInt(header, 16);
                  height = bigEndianInt(header, 20);
                  break label155;
               }

               frameMillis = STILL;
            }

            return frameMillis;
         }
      } catch (IOException var16) {
         return STILL;
      }

      int frameWidth = 0;
      int frameHeight = 0;
      long frameMillis = 50L;

      try (InputStream meta = WingModelRenderer.class.getResourceAsStream(resource + ".mcmeta")) {
         if (meta != null) {
            JsonObject root = JsonParser.parseReader(new InputStreamReader(meta, StandardCharsets.UTF_8)).getAsJsonObject();
            if (root.has("animation")) {
               JsonObject animation = root.getAsJsonObject("animation");
               if (animation.has("frametime")) {
                  frameMillis = Math.max(1L, animation.get("frametime").getAsLong()) * 50L;
               }

               if (animation.has("width")) {
                  frameWidth = animation.get("width").getAsInt();
               }

               if (animation.has("height")) {
                  frameHeight = animation.get("height").getAsInt();
               }
            }
         }
      } catch (RuntimeException | IOException var14) {
         return STILL;
      }

      if (frameHeight <= 0) {
         frameHeight = frameWidth > 0 ? frameWidth : width;
      }

      if (frameHeight > 0 && width > 0 && height > 0) {
         int frames = height / frameHeight;
         return frames > 1 && height % frameHeight == 0
            ? new WingModelRenderer.TextureAnimation(frames, (float)frameHeight / (float)height, frameMillis)
            : STILL;
      } else {
         return STILL;
      }
   }

   private static int bigEndianInt(byte[] bytes, int offset) {
      return (bytes[offset] & 0xFF) << 24 | (bytes[offset + 1] & 0xFF) << 16 | (bytes[offset + 2] & 0xFF) << 8 | bytes[offset + 3] & 0xFF;
   }

   private static float[] vector(JsonObject json, String name, float[] fallback) {
      if (json.has(name) && json.get(name).isJsonArray()) {
         JsonArray array = json.getAsJsonArray(name);
         float[] values = new float[array.size()];

         for (int i = 0; i < array.size(); i++) {
            values[i] = array.get(i).getAsFloat();
         }

         return values;
      } else {
         return fallback;
      }
   }

   private static record Bone(String name, String parent, float[] pivot, float[] rotation, List<WingModelRenderer.Plane> planes) {
      private float pivotX() {
         return this.pivot[0];
      }

      private float pivotY() {
         return this.pivot[1];
      }

      private float pivotZ() {
         return this.pivot[2];
      }

      private float rotationX() {
         return (float)Math.toRadians((double)this.rotation[0]);
      }

      private float rotationY() {
         return (float)Math.toRadians((double)this.rotation[1]);
      }

      private float rotationZ() {
         return (float)Math.toRadians((double)this.rotation[2]);
      }
   }

   private static record BoneAnimation(WingModelRenderer.VectorTrack rotation, WingModelRenderer.VectorTrack position, WingModelRenderer.VectorTrack scale) {
   }

   private static record ComponentTrack(float value, String expression, List<WingModelRenderer.Keyframe> keyframes) {
      private float at(float time) {
         if (this.expression != null) {
            return WingModelRenderer.evaluate(this.expression, time);
         } else if (this.keyframes.isEmpty()) {
            return this.value;
         } else if (time <= this.keyframes.getFirst().time()) {
            return this.keyframes.getFirst().value().at(time);
         } else {
            for (int i = 1; i < this.keyframes.size(); i++) {
               WingModelRenderer.Keyframe next = this.keyframes.get(i);
               if (time <= next.time()) {
                  WingModelRenderer.Keyframe previous = this.keyframes.get(i - 1);
                  float amount = (time - previous.time()) / (next.time() - previous.time());
                  float from = previous.value().at(time);
                  float to = next.value().at(time);
                  if (previous.lerpMode().equalsIgnoreCase("catmullrom")) {
                     float before = this.keyframes.get(Math.max(0, i - 2)).value().at(time);
                     float after = this.keyframes.get(Math.min(this.keyframes.size() - 1, i + 1)).value().at(time);
                     float amount2 = amount * amount;
                     float amount3 = amount2 * amount;
                     return 0.5F
                        * (
                           2.0F * from
                              + (-before + to) * amount
                              + (2.0F * before - 5.0F * from + 4.0F * to - after) * amount2
                              + (-before + 3.0F * from - 3.0F * to + after) * amount3
                        );
                  }

                  return from + (to - from) * amount;
               }
            }

            return this.keyframes.getLast().value().at(time);
         }
      }
   }

   private static final class ExpressionParser {
      private final String expression;
      private final float animationTime;
      private int position;

      private ExpressionParser(String expression, float animationTime) {
         this.expression = expression;
         this.animationTime = animationTime;
      }

      private float parse() {
         float value = this.expression();
         this.skipWhitespace();
         if (this.position != this.expression.length()) {
            throw new IllegalArgumentException("Unexpected token at " + this.position);
         } else {
            return value;
         }
      }

      private float expression() {
         float value = this.term();

         while (true) {
            this.skipWhitespace();
            if (this.take('+')) {
               value += this.term();
            } else {
               if (!this.take('-')) {
                  return value;
               }

               value -= this.term();
            }
         }
      }

      private float term() {
         float value = this.factor();

         while (true) {
            this.skipWhitespace();
            if (this.take('*')) {
               value *= this.factor();
            } else if (this.take('/')) {
               value /= this.factor();
            } else {
               if (!this.take('%')) {
                  return value;
               }

               value %= this.factor();
            }
         }
      }

      private float factor() {
         this.skipWhitespace();
         if (this.take('-')) {
            return -this.factor();
         } else if (this.take('+')) {
            return this.factor();
         } else if (this.take('(')) {
            float value = this.expression();
            this.expect(')');
            return value;
         } else if (this.position >= this.expression.length()
            || !Character.isDigit(this.expression.charAt(this.position)) && this.expression.charAt(this.position) != '.') {
            String identifier = this.identifier().toLowerCase(Locale.ROOT);
            if (identifier.equals("query.anim_time") || identifier.equals("query.time")) {
               return this.animationTime;
            } else if (identifier.equals("nan")) {
               if (WingModelRenderer.WARNED_ANIMATION_EXPRESSIONS.add(this.expression)) {
                  System.err.println("[OctoClient] NaN in cosmetic animation expression; treating it as zero: " + this.expression);
               }

               return 0.0F;
            } else if (!identifier.equals("math.sin") && !identifier.equals("math.cos") && !identifier.equals("math.abs")) {
               throw new IllegalArgumentException("Unknown identifier " + identifier);
            } else {
               this.expect('(');
               float argument = this.expression();
               this.expect(')');
               if (identifier.equals("math.abs")) {
                  return Math.abs(argument);
               } else {
                  double radians = Math.toRadians((double)argument);
                  return identifier.equals("math.sin") ? (float)Math.sin(radians) : (float)Math.cos(radians);
               }
            }
         } else {
            return this.number();
         }
      }

      private float number() {
         int start = this.position;

         while (
            this.position < this.expression.length()
               && (Character.isDigit(this.expression.charAt(this.position)) || this.expression.charAt(this.position) == '.')
         ) {
            this.position++;
         }

         return Float.parseFloat(this.expression.substring(start, this.position));
      }

      private String identifier() {
         int start = this.position;

         while (
            this.position < this.expression.length()
               && (
                  Character.isLetterOrDigit(this.expression.charAt(this.position))
                     || this.expression.charAt(this.position) == '.'
                     || this.expression.charAt(this.position) == '_'
               )
         ) {
            this.position++;
         }

         if (start == this.position) {
            throw new IllegalArgumentException("Expected value at " + this.position);
         } else {
            return this.expression.substring(start, this.position);
         }
      }

      private boolean take(char token) {
         if (this.position < this.expression.length() && this.expression.charAt(this.position) == token) {
            this.position++;
            return true;
         } else {
            return false;
         }
      }

      private void expect(char token) {
         this.skipWhitespace();
         if (!this.take(token)) {
            throw new IllegalArgumentException("Expected '" + token + "' at " + this.position);
         }
      }

      private void skipWhitespace() {
         while (this.position < this.expression.length() && Character.isWhitespace(this.expression.charAt(this.position))) {
            this.position++;
         }
      }
   }

   private static record Keyframe(float time, WingModelRenderer.ComponentTrack value, String lerpMode) {
   }

   private static record Model(List<WingModelRenderer.Bone> bones, Map<String, WingModelRenderer.BoneAnimation> animations) {
   }

   private static record Plane(float[] origin, float[] size, float[] pivot, float[] rotation, float u, float v, float uSize, float vSize, String face) {
      private float pivotX() {
         return this.pivot[0];
      }

      private float pivotY() {
         return this.pivot[1];
      }

      private float pivotZ() {
         return this.pivot[2];
      }

      private float rotationX() {
         return (float)Math.toRadians((double)this.rotation[0]);
      }

      private float rotationY() {
         return (float)Math.toRadians((double)this.rotation[1]);
      }

      private float rotationZ() {
         return (float)Math.toRadians((double)this.rotation[2]);
      }
   }

   private static record Quad(Vector3f[] positions, float[] us, float[] vs, Vector3f normal) {
   }

   private static record TextureAnimation(int frames, float vSlice, long frameMillis) {
      private int frame() {
         if (this.frames <= 1) {
            return 0;
         } else {
            long step = Math.max(1L, this.frameMillis);
            return (int)(System.currentTimeMillis() / step % (long)this.frames);
         }
      }
   }

   private static record VectorTrack(WingModelRenderer.ComponentTrack[] components, float animationLength) {
      private float[] at(float time) {
         float sampleTime = this.animationLength > 0.0F ? time % this.animationLength : time;
         return new float[]{this.components[0].at(sampleTime), this.components[1].at(sampleTime), this.components[2].at(sampleTime)};
      }
   }
}
