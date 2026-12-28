package dev.octoclient.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import dev.octoclient.config.ExternalCosmetics;
import dev.octoclient.module.cosmetics.CosmeticCatalog;
import dev.octoclient.module.cosmetics.CosmeticHeight;
import dev.octoclient.module.cosmetics.CatalogCosmetic;
import dev.octoclient.module.cosmetics.PetRotation;
import dev.octoclient.module.hud.ShieldStatusHud;
import dev.octoclient.network.CapeSettings;
import dev.octoclient.network.CapeSyncClient;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class CatalogCosmeticRenderer {
   private static final String RESOURCE_ROOT = "/assets/octoclient/textures/cosmetics/";
   private static final Identifier WHITE_TEXTURE = Identifier.fromNamespaceAndPath("octoclient", "textures/misc/white.png");
   private static final Pattern JOINTS_BLOCK = Pattern.compile("(?s)\\bjoints\\s*\\{(.*?)\\}");
   private static final Pattern MESH_BLOCK = Pattern.compile("(?s)\\bmesh\\s*\\{(.*?)\\n\\s*\\}");
   private static final Pattern JOINT_LINE = Pattern.compile(
      "\"([^\"]+)\"\\s+(-?\\d+)\\s+\\(\\s*([-+\\d.eE]+)\\s+([-+\\d.eE]+)\\s+([-+\\d.eE]+)\\s*\\)\\s+\\(\\s*([-+\\d.eE]+)\\s+([-+\\d.eE]+)\\s+([-+\\d.eE]+)\\s*\\)"
   );
   private static final Pattern VERT_LINE = Pattern.compile("vert\\s+(\\d+)\\s+\\(\\s*([-+\\d.eE]+)\\s+([-+\\d.eE]+)\\s*\\)\\s+(\\d+)\\s+(\\d+)");
   private static final Pattern TRI_LINE = Pattern.compile("tri\\s+\\d+\\s+(\\d+)\\s+(\\d+)\\s+(\\d+)");
   private static final Pattern WEIGHT_LINE = Pattern.compile(
      "weight\\s+(\\d+)\\s+(\\d+)\\s+([-+\\d.eE]+)\\s+\\(\\s*([-+\\d.eE]+)\\s+([-+\\d.eE]+)\\s+([-+\\d.eE]+)\\s*\\)"
   );
   private static final Pattern HIERARCHY_BLOCK = Pattern.compile("(?s)\\bhierarchy\\s*\\{(.*?)\\}");
   private static final Pattern HIERARCHY_LINE = Pattern.compile("\"([^\"]+)\"\\s+(-?\\d+)\\s+(\\d+)\\s+(\\d+)");
   private static final Pattern BASEFRAME_BLOCK = Pattern.compile("(?s)\\bbaseframe\\s*\\{(.*?)\\}");
   private static final Pattern BASEFRAME_LINE = Pattern.compile(
      "\\(\\s*([-+\\d.eE]+)\\s+([-+\\d.eE]+)\\s+([-+\\d.eE]+)\\s*\\)\\s*\\(\\s*([-+\\d.eE]+)\\s+([-+\\d.eE]+)\\s+([-+\\d.eE]+)\\s*\\)"
   );
   private static final Pattern FRAME_BLOCK = Pattern.compile("(?s)\\bframe\\s+\\d+\\s*\\{(.*?)\\}");
   private static final Pattern FRAME_RATE = Pattern.compile("\\bframeRate\\s+(\\d+)");
   private static final Pattern NUM_FRAMES = Pattern.compile("\\bnumFrames\\s+(\\d+)");
   private static final float BANDANA_TOP_Y = -0.484375F;
   private static final float BANDANA_BAND_RADIUS = 5.3F;
   private static final float BANDANA_BAND_MIN_Y = 0.0F;
   private static final float BANDANA_HELMET_SCALE = 1.25F;
   private static final float HEAD_CENTER_Y = -0.25F;
   private static final float WING_OFFSET_Y = 0.11875F;
   private static final float WING_FALLBACK_DROP = 0.09375F;
   private static final float WICHTIGER_WING_DROP = 0.25F;
   private static final float DEMON_HELMET_LIFT = 0.25F;
   private static final float DEMON_HORNS_LIFT = 0.125F;
   private static final float EYE_LINE_Y = -0.25F;
   private static final float EYE_FACE_Z = -0.3125F;
   private static final Map<Identifier, Float> SKIN_EYE_LINES = new java.util.concurrent.ConcurrentHashMap<>();
   private static int debugEyeRow = -1;
   private static float debugEyeScore = 0.0F;
   private static String debugEyeGrid = "";
   private static final float WING_OFFSET_Z = 0.18125F;
   private static final float WING_SPREAD = -1.0F;
   private static final float CAPE_IDLE_BLEND = 0.55F;
   private static final float CAPE_IDLE_SPEED = 9.0F;
   private static final float CAPE_MOVING_SPEED = 24.0F;
   private static final float WING_IDLE_SPEED = 6.5F;
   private static final float WING_MOVING_SPEED = 14.0F;
   private static final float WING_FLUTTER_RATE = 100.0F;
   private static final float WING_INNER_PHASE = -50.0F;
   private static final float WING_OUTER_PHASE = -100.0F;
   private static final float WING_HARMONIC_PHASE = -0.25F;
   private static final float WING_INNER_SWING = 12.0F;
   private static final float WING_INNER_HARMONIC = 5.0F;
   private static final float WING_OUTER_SWING = 8.0F;
   private static final float WING_OUTER_HARMONIC = 0.2F;
   private static final float WING_INNER_SPLIT = 0.4F;
   private static final float WING_BASE_SWEEP = 40.0F;
   private static final int CAPE_ROWS = 16;
   private static final float CAPE_OUTER_U0 = 0.0F;
   private static final float CAPE_OUTER_U1 = 0.5F;
   private static final float CAPE_INNER_U0 = 0.5F;
   private static final float CAPE_INNER_U1 = 1.0F;
   private static final float CAPE_V0 = 0.0F;
   private static final float CAPE_V1 = 0.73913044F;
   private static final float FIRST_PERSON_SHIELD_WIDTH = 14.0F;
   private static final float FIRST_PERSON_SHIELD_HEIGHT = 22.0F;
   private static final boolean DEBUG_SHIELDS = Boolean.getBoolean("octoclient.debugShields");
   private static final byte[] PNG_SIGNATURE = new byte[]{-119, 80, 78, 71, 13, 10, 26, 10};
   private static final CatalogCosmeticRenderer.CapeUv ANIMATED_GIF_UV = new CatalogCosmeticRenderer.CapeUv(0.06F, 0.49F, 0.06F, 0.49F, 0.08F, 0.96F);
   private static final Map<String, CatalogCosmeticRenderer.Mesh> MESHES = new java.util.concurrent.ConcurrentHashMap<>();
   private static final Map<String, CatalogCosmeticRenderer.CapeUv> CAPE_UVS = new java.util.concurrent.ConcurrentHashMap<>();
   private static final Map<String, Identifier> CLEAN_CAPE_IDS = new java.util.concurrent.ConcurrentHashMap<>();
   private static final Set<String> WARNED = java.util.concurrent.ConcurrentHashMap.newKeySet();
   private static final Map<String, Float> BODY_TOP_TARGET = Map.of(
      "BACK", -0.12F, "TAIL", 0.08875F, "SWORD", -0.12F, "ARM_BAND", -0.19F, "NECK", -0.63F, "BELT", 0.12F, "PET", -0.38F
   );
   private static final float ANCHOR_SLACK = 0.35F;
   private static final float PET_FOOTPRINT_PX = 9.0F;
   private static final float PET_SIDE_PX = -13.0F;
   private static final float PET_LIFT_PX = 1.0F;
   private static final float PET_DEPTH_PX = -2.0F;
   private static final Map<String, List<CatalogCosmeticRenderer.Triangle>> PET_TRIANGLES =
      new LinkedHashMap<>(16, 0.75F, true) {
         @Override
         protected boolean removeEldestEntry(Map.Entry<String, List<CatalogCosmeticRenderer.Triangle>> eldest) {
            return this.size() > 256;
         }
      };

   private CatalogCosmeticRenderer() {
   }

   static void render(CosmeticCatalog.Entry entry, PlayerModel playerModel, PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state) {
      float height = CosmeticLayers.isLocalPlayer(state) ? CosmeticHeight.catalog(entry.id()) / 16.0F : 0.0F;
      if (height == 0.0F) {
         renderEntry(entry, playerModel, pose, collector, light, state);
      } else {
         pose.pushPose();
         pose.translate(0.0F, height, 0.0F);

         try {
            renderEntry(entry, playerModel, pose, collector, light, state);
         } finally {
            pose.popPose();
         }
      }
   }

   static String describe(CosmeticCatalog.Entry entry) {
      try {
         CatalogCosmeticRenderer.Mesh mesh = meshFor(entry);
         return mesh == null ? "fallback-plane, tex " + entry.texture() : (mesh.animated() ? "md5 " : "obj ") + mesh.frameZero().size() + " triangles";
      } catch (RuntimeException var2) {
         return "mesh failed: " + var2;
      }
   }

   private static void renderEntry(
      CosmeticCatalog.Entry entry, PlayerModel playerModel, PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state
   ) {
      Identifier texture = "CAPE".equals(entry.type()) ? capeTexture(entry) : entry.texture();
      CatalogCosmeticRenderer.Mesh mesh = meshFor(entry);
      String var8 = entry.type();
      switch (var8) {
         case "CAPE":
            if (mesh != null && mesh.animated()) {
               renderMd5Cape(entry, mesh, playerModel, pose, collector, light, texture, state);
            } else {
               renderWaveyCape(entry, playerModel, pose, collector, light, texture, state);
            }
            break;
         case "WINGS":
            if (DevCapture.hideWings()) {
               return;
            }

            if (mesh != null) {
               renderWings(entry, mesh, playerModel, pose, collector, light, texture, state);
            } else {
               renderFallback(entry, playerModel, pose, collector, light, texture, state);
            }
            break;
         case "BOOTS":
            if (mesh == null) {
               renderFallback(entry, playerModel, pose, collector, light, texture, state);
               return;
            }

            renderMesh(entry, mesh, playerModel.rightLeg, pose, collector, light, texture, state);
            renderMesh(entry, mesh, playerModel.leftLeg, pose, collector, light, texture, state);
            break;
         case "SHIELD":
            if (mesh == null) {
               return;
            }

            boolean left = true;
            if ((Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.getEntity(state.id)) instanceof Player player) {
               boolean off = player.getOffhandItem().is(Items.SHIELD);
               boolean main = player.getMainHandItem().is(Items.SHIELD);
               if (main && !off) {
                  left = false;
               }
            }

            ModelPart arm = left ? playerModel.leftArm : playerModel.rightArm;
            renderShieldOnArm(entry, mesh, arm, pose, collector, light, texture, left, state.ageInTicks);
            break;
         case "PET":
         case "PLAYER_PET":
            if (mesh == null) {
               renderFallback(entry, playerModel, pose, collector, light, texture, state);
            } else {
               renderPet(entry, mesh, playerModel, pose, collector, light, texture, state);
            }
            break;
         default:
            if (mesh == null) {
               renderFallback(entry, playerModel, pose, collector, light, texture, state);
            } else {
               renderMesh(entry, mesh, attachment(entry.type(), playerModel), pose, collector, light, texture, state);
            }
      }
   }

   public static boolean isRoundShield(CosmeticCatalog.Entry entry) {
      return entry != null && entry.modelPaths().stream().anyMatch(p -> p != null && (p.contains("roundshield") || p.contains("shield_heart")));
   }

   private static List<CatalogCosmeticRenderer.Triangle> shieldFrame(CatalogCosmeticRenderer.Mesh mesh) {
      if (!mesh.animated() || mesh.animation() == null || mesh.animation().frameCount() <= 0) {
         return mesh.frameZero();
      }
      float ticks = (float)(System.currentTimeMillis() % 3600000L) / 50.0F;
      int frame = Math.floorMod((int)(ticks * mesh.animation().frameRate() / 20.0F), mesh.animation().frameCount());
      return mesh.frame(frame);
   }

   static boolean renderItemShield(CosmeticCatalog.Entry entry, PoseStack pose, SubmitNodeCollector collector, int light, boolean firstPerson) {
      CatalogCosmeticRenderer.Mesh mesh = meshFor(entry);
      if (mesh == null) {
         return false;
      } else {
         List<CatalogCosmeticRenderer.Triangle> shieldTriangles = shieldFrame(mesh);
         CatalogCosmeticRenderer.Bounds bounds = mesh.bounds();
         float width = Math.max(1.0F, bounds.maxX() - bounds.minX());
         float height = Math.max(1.0F, bounds.maxY() - bounds.minY());
         boolean roundShield = isRoundShield(entry);
         float fit = firstPerson && roundShield ? FIRST_PERSON_SHIELD_HEIGHT / height : Math.min(FIRST_PERSON_SHIELD_WIDTH / width, FIRST_PERSON_SHIELD_HEIGHT / height);
         float scale = entry.scale() * fit * (firstPerson ? 0.62F : 1.0F);
         float centerX = (bounds.minX() + bounds.maxX()) * 0.5F;
         float centerY = (bounds.minY() + bounds.maxY()) * 0.5F;
         float centerZ = (bounds.minZ() + bounds.maxZ()) * 0.5F;
         int color = ShieldStatusHud.tintShieldBase(-1);
         pose.pushPose();
         pose.scale(scale, scale, scale);
         pose.translate(-centerX, -centerY, -centerZ);
         float liftY = firstPerson ? 0.0F : -14.0F;
         pose.translate(entry.translationX(), entry.translationY() + liftY, entry.translationZ());
         if (!firstPerson) {
            pose.mulPose(new Quaternionf().rotateZ((float)Math.toRadians(90.0)));
         }

         if (roundShield) {
            pose.mulPose(new Quaternionf().rotateY((float)Math.toRadians(180.0)));
         } else if (!firstPerson) {
            pose.mulPose(new Quaternionf().rotateY((float)Math.toRadians(180.0)));
         }

         if (DEBUG_SHIELDS) {
            System.out
               .printf(
                  "[OctoClient] item shield entry=%s bounds=%.2f..%.2f x %.2f..%.2f x %.2f..%.2f fit=%.4f scale=%.5f round=%s first=%s%n",
                  entry.key(),
                  bounds.minX(),
                  bounds.maxX(),
                  bounds.minY(),
                  bounds.maxY(),
                  bounds.minZ(),
                  bounds.maxZ(),
                  fit,
                  scale,
                  roundShield,
                  firstPerson
               );
         }

         if (firstPerson) {
            Matrix4f cameraShift = new Matrix4f().translation(0.70F, 1.02F, -0.07F).mul(pose.last().pose());
            pose.last().pose().set(cameraShift);
         }
         Identifier texture = entry.texture();
         boolean[] logged = new boolean[]{false};
         collector.submitCustomGeometry(
            pose,
            RenderTypes.entityCutout(texture),
            (matrix, vertices) -> {
               if (DEBUG_SHIELDS && !logged[0]) {
                  logged[0] = true;
                  float minX = Float.POSITIVE_INFINITY;
                  float minY = Float.POSITIVE_INFINITY;
                  float minZ = Float.POSITIVE_INFINITY;
                  float maxX = Float.NEGATIVE_INFINITY;
                  float maxY = Float.NEGATIVE_INFINITY;
                  float maxZ = Float.NEGATIVE_INFINITY;

                  for (CatalogCosmeticRenderer.Triangle triangle : shieldTriangles) {
                     for (CatalogCosmeticRenderer.Vertex vertex : List.of(triangle.first(), triangle.second(), triangle.third())) {
                        Vector3f point = matrix.pose().transformPosition(new Vector3f(vertex.x(), vertex.y(), vertex.z()), new Vector3f());
                        minX = Math.min(minX, point.x);
                        minY = Math.min(minY, point.y);
                        minZ = Math.min(minZ, point.z);
                        maxX = Math.max(maxX, point.x);
                        maxY = Math.max(maxY, point.y);
                        maxZ = Math.max(maxZ, point.z);
                     }
                  }

                  System.out
                     .printf(
                        "[OctoClient] item shield geometry triangles=%d cameraBounds=%.3f..%.3f x %.3f..%.3f x %.3f..%.3f%n",
                        shieldTriangles.size(),
                        minX,
                        maxX,
                        minY,
                        maxY,
                        minZ,
                        maxZ
                     );
               }

               for (CatalogCosmeticRenderer.Triangle triangle : shieldTriangles) {
                  emitTriangle(vertices, matrix, light, triangle, entry.flipUVs() ^ firstPerson, color, roundShield && firstPerson);
               }
            }
         );
         pose.popPose();
         return true;
      }
   }

   private static boolean isMoving(AvatarRenderState state) {
      Minecraft minecraft = Minecraft.getInstance();
      Entity entity = minecraft.level == null ? null : minecraft.level.getEntity(state.id);
      return entity != null && CapeSyncClient.isEntityMoving(entity);
   }

   private static void renderShieldOnArm(
      CosmeticCatalog.Entry entry,
      CatalogCosmeticRenderer.Mesh mesh,
      ModelPart arm,
      PoseStack pose,
      SubmitNodeCollector collector,
      int light,
      Identifier texture,
      boolean leftArm,
      float ageInTicks
   ) {
      List<CatalogCosmeticRenderer.Triangle> shieldTriangles = mesh.animated()
         ? mesh.frame(Math.floorMod((int)(ageInTicks * mesh.animation().frameRate() / 20.0F), mesh.animation().frameCount()))
         : mesh.frameZero();
      CatalogCosmeticRenderer.Bounds bounds = mesh.bounds();
      float width = Math.max(1.0F, bounds.maxX() - bounds.minX());
      float height = Math.max(1.0F, bounds.maxY() - bounds.minY());
      float fit = Math.min(14.0F / width, 22.0F / height);
      float scale = entry.scale() * fit;
      float centerX = (bounds.minX() + bounds.maxX()) * 0.5F;
      float centerY = (bounds.minY() + bounds.maxY()) * 0.5F;
      float centerZ = (bounds.minZ() + bounds.maxZ()) * 0.5F;
      int color = ShieldStatusHud.tintShieldBase(-1);
      pose.pushPose();
      arm.translateAndRotate(pose);
      float side = leftArm ? 1.0F : -1.0F;
      pose.translate(side * 0.25F, 0.4375F, 0.0F);
      boolean roundShield = entry.modelPaths().stream().anyMatch(p -> p != null && (p.contains("roundshield") || p.contains("shield_heart")));
      pose.mulPose(new Quaternionf().rotateY((float)Math.toRadians(leftArm ? 90.0 : -90.0)));
      pose.mulPose(new Quaternionf().rotateZ((float)Math.toRadians(roundShield ? 270.0 : 90.0)));
      pose.scale(scale, scale, scale);
      pose.translate(-centerX, -centerY, -centerZ);
      pose.translate(entry.translationX(), entry.translationY(), entry.translationZ());
      collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, vertices) -> {
         for (CatalogCosmeticRenderer.Triangle triangle : shieldTriangles) {
            emitTriangle(vertices, matrix, light, triangle, entry.flipUVs(), color, true, true);
         }
      });
      pose.popPose();
   }

   private static void renderPet(
      CosmeticCatalog.Entry entry,
      CatalogCosmeticRenderer.Mesh mesh,
      PlayerModel model,
      PoseStack pose,
      SubmitNodeCollector collector,
      int light,
      Identifier texture,
      AvatarRenderState state
   ) {
      int animationFrame = mesh.animated()
         ? Math.floorMod((int)(state.ageInTicks * mesh.animation().frameRate() / 20.0F), mesh.animation().frameCount())
         : 0;
      boolean localPlayer = CosmeticLayers.isLocalPlayer(state);
      float cosmeticSize = localPlayer ? CatalogCosmetic.size(entry.id()) : 1.0F;
      String orientation = localPlayer ? PetRotation.catalog(entry.id()) : PetRotation.defaultFor(petFolder(entry));
      List<CatalogCosmeticRenderer.Triangle> triangles = PET_TRIANGLES.computeIfAbsent(
         entry.texturePath() + "|" + String.join(",", entry.modelPaths()) + "|" + orientation + "|" + animationFrame + "|" + cosmeticSize,
         ignored -> petTriangles(entry, mesh, animationFrame, orientation, cosmeticSize)
      );
      if (!triangles.isEmpty()) {
         pose.pushPose();
         model.body.translateAndRotate(pose);
         pose.translate(
            entry.translationX() + PET_SIDE_PX / 16.0F,
            entry.translationY() + PET_LIFT_PX / 16.0F,
            entry.translationZ() + PET_DEPTH_PX / 16.0F
         );
         collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, vertices) -> {
            for (CatalogCosmeticRenderer.Triangle triangle : triangles) {
               emitTriangle(vertices, matrix, light, triangle, entry.flipUVs());
            }
         });
         pose.popPose();
      }
   }

   private static List<CatalogCosmeticRenderer.Triangle> petTriangles(
      CosmeticCatalog.Entry entry, CatalogCosmeticRenderer.Mesh mesh, int animationFrame, String orientation, float size
   ) {
      List<CatalogCosmeticRenderer.Triangle> source = petRestTriangles(mesh, animationFrame);
      if (source.isEmpty()) {
         return List.of();
      } else {
         List<Vector3f> mapped = new ArrayList<>(source.size() * 3);
         float minX = Float.MAX_VALUE;
         float minY = Float.MAX_VALUE;
         float minZ = Float.MAX_VALUE;
         float maxX = -Float.MAX_VALUE;
         float maxY = -Float.MAX_VALUE;
         float maxZ = -Float.MAX_VALUE;

         for (CatalogCosmeticRenderer.Triangle triangle : source) {
            for (CatalogCosmeticRenderer.Vertex vertex : List.of(triangle.first(), triangle.second(), triangle.third())) {
               Vector3f point = PetRotation.apply(orientation, vertex.x(), vertex.y(), vertex.z());
               float x = point.x();
               float y = point.y();
               float z = point.z();
               mapped.add(point);
               minX = Math.min(minX, x);
               maxX = Math.max(maxX, x);
               minY = Math.min(minY, y);
               maxY = Math.max(maxY, y);
               minZ = Math.min(minZ, z);
               maxZ = Math.max(maxZ, z);
            }
         }

         float footprint = Math.max(1.0E-4F, Math.max(maxX - minX, maxZ - minZ));
         float scale = PET_FOOTPRINT_PX * size / footprint / 16.0F;
         float centerX = (minX + maxX) * 0.5F;
         float centerY = (minY + maxY) * 0.5F;
         float centerZ = (minZ + maxZ) * 0.5F;
         List<CatalogCosmeticRenderer.Triangle> triangles = new ArrayList<>(source.size());

         for (int i = 0; i < source.size(); i++) {
            CatalogCosmeticRenderer.Triangle triangle = source.get(i);
            triangles.add(
               new CatalogCosmeticRenderer.Triangle(
                  petVertex(mapped.get(i * 3), triangle.first(), centerX, centerY, centerZ, scale),
                  petVertex(mapped.get(i * 3 + 1), triangle.second(), centerX, centerY, centerZ, scale),
                  petVertex(mapped.get(i * 3 + 2), triangle.third(), centerX, centerY, centerZ, scale)
               )
            );
         }

         return List.copyOf(triangles);
      }
   }

   private static String petFolder(CosmeticCatalog.Entry entry) {
      List<String> paths = entry.modelPaths();
      if (paths != null && !paths.isEmpty()) {
         String path = paths.get(0);
         int end = path.lastIndexOf(47);
         if (end < 0) {
            return "";
         } else {
            int start = path.lastIndexOf(47, end - 1);
            return path.substring(start + 1, end);
         }
      } else {
         return "";
      }
   }

   private static CatalogCosmeticRenderer.Vertex petVertex(
      Vector3f point, CatalogCosmeticRenderer.Vertex source, float centerX, float centerY, float centerZ, float scale
   ) {
      return new CatalogCosmeticRenderer.Vertex(
         new Vector3f((point.x - centerX) * scale, (point.y - centerY) * scale, (point.z - centerZ) * scale), source.u(), source.v()
      );
   }

   private static List<CatalogCosmeticRenderer.Triangle> petRestTriangles(CatalogCosmeticRenderer.Mesh mesh, int animationFrame) {
      if (!mesh.md5()) {
         return mesh.frameZero();
      } else {
         List<CatalogCosmeticRenderer.Triangle> result = new ArrayList<>();

         for (CatalogCosmeticRenderer.Md5Model model : mesh.md5Models) {
            List<CatalogCosmeticRenderer.Joint> joints =
               mesh.animation() == null ? model.bindJoints() : poseJoints(mesh.animation(), animationFrame);
            List<CatalogCosmeticRenderer.Triangle> absolute = poseTriangles(model, joints, false);
            List<CatalogCosmeticRenderer.Triangle> skinned = isFlat(absolute) ? poseTriangles(model, joints, true) : absolute;
            result.addAll(rootFacesDown(joints) ? flipAboutX(skinned) : skinned);
         }

         return List.copyOf(result);
      }
   }

   private static boolean rootFacesDown(List<CatalogCosmeticRenderer.Joint> joints) {
      return joints.isEmpty() ? false : joints.get(0).rotation().x() < 0.0F;
   }

   private static List<CatalogCosmeticRenderer.Triangle> flipAboutX(List<CatalogCosmeticRenderer.Triangle> triangles) {
      List<CatalogCosmeticRenderer.Triangle> flipped = new ArrayList<>(triangles.size());

      for (CatalogCosmeticRenderer.Triangle triangle : triangles) {
         flipped.add(new CatalogCosmeticRenderer.Triangle(flipVertex(triangle.first()), flipVertex(triangle.second()), flipVertex(triangle.third())));
      }

      return flipped;
   }

   private static CatalogCosmeticRenderer.Vertex flipVertex(CatalogCosmeticRenderer.Vertex vertex) {
      return new CatalogCosmeticRenderer.Vertex(new Vector3f(vertex.x(), -vertex.y(), -vertex.z()), vertex.u(), vertex.v());
   }

   private static boolean isFlat(List<CatalogCosmeticRenderer.Triangle> triangles) {
      if (triangles.isEmpty()) {
         return false;
      } else {
         float minX = Float.MAX_VALUE;
         float minY = Float.MAX_VALUE;
         float minZ = Float.MAX_VALUE;
         float maxX = -Float.MAX_VALUE;
         float maxY = -Float.MAX_VALUE;
         float maxZ = -Float.MAX_VALUE;

         for (CatalogCosmeticRenderer.Triangle triangle : triangles) {
            for (CatalogCosmeticRenderer.Vertex vertex : List.of(triangle.first(), triangle.second(), triangle.third())) {
               minX = Math.min(minX, vertex.x());
               maxX = Math.max(maxX, vertex.x());
               minY = Math.min(minY, vertex.y());
               maxY = Math.max(maxY, vertex.y());
               minZ = Math.min(minZ, vertex.z());
               maxZ = Math.max(maxZ, vertex.z());
            }
         }

         float height = Math.max(maxY - minY, 1.0E-4F);
         return Math.min(maxX - minX, maxZ - minZ) < Math.max(0.05F, height * 0.05F);
      }
   }

   private static void renderBackMounted(
      CosmeticCatalog.Entry entry,
      CatalogCosmeticRenderer.Mesh mesh,
      ModelPart part,
      PoseStack pose,
      SubmitNodeCollector collector,
      int light,
      Identifier texture,
      AvatarRenderState state
   ) {
      float cosmeticSize = CosmeticLayers.isLocalPlayer(state) ? CatalogCosmetic.size(entry.id()) : 1.0F;
      CatalogCosmeticRenderer.Bounds bounds = mesh.bounds();
      float rawWidth = Math.max(1.0E-4F, bounds.maxX() - bounds.minX());
      float rawHeight = Math.max(1.0E-4F, bounds.maxY() - bounds.minY());
      float rawDepth = Math.max(1.0E-4F, bounds.maxZ() - bounds.minZ());
      float centerX = (bounds.minX() + bounds.maxX()) * 0.5F;
      float centerY = (bounds.minY() + bounds.maxY()) * 0.5F;
      float centerZ = (bounds.minZ() + bounds.maxZ()) * 0.5F;
      String type = entry.type();
      pose.pushPose();
      part.translateAndRotate(pose);
      if (type.equals("TAIL")) {
         float scale = Math.abs(entry.scale());
         if (!(scale > 1.0E-5F)) {
            scale = 0.0625F;
         }

         boolean lionTail = entry.name().toLowerCase(Locale.ROOT).contains("lion");
         float maximumHeight = (lionTail ? 0.62F : 0.86F) * cosmeticSize;
         if (rawHeight * scale > maximumHeight) {
            scale = maximumHeight / rawHeight;
         }

         float tailY = 0.83625F;
         if (lionTail) {
            pose.translate(-centerX * scale, tailY + Math.min(0.0F, bounds.minY()) * scale, 0.13F + bounds.maxZ() * scale);
            pose.scale(scale, scale, -scale);
         } else {
            boolean hangingModel = bounds.maxY() < rawHeight * 0.15F && bounds.minY() < -rawHeight * 0.5F;
            float translateY = hangingModel ? tailY + bounds.minY() * scale : tailY;
            pose.translate(-centerX * scale, translateY, 0.13F + bounds.maxZ() * scale);
            pose.scale(scale, -scale, -scale);
         }
      } else if (type.equals("BACK")) {
         float bagFrontZ = mesh.bagFrontZ();
         float zAnchor = 0.135F;
         float scale;
         float targetCenterY;
         if (isWornBackpack(entry)) {
            // Backpacks wear the model at 1 unit = 1 pixel (1/16 block) so the straps wrap the arms.
            scale = Math.min(
               0.052F * cosmeticSize,
               Math.min(0.82F * cosmeticSize / rawWidth, Math.min(1.11F * cosmeticSize / rawHeight, 0.85F * cosmeticSize / rawDepth))
            );
            // In the model space the body pivot is the neck (about y 1.407) and +y points up.
            // Put the bag body (largest part) top below the neck so it sits on the upper back.
            float bagTopY = mesh.bagTopY();
            targetCenterY = 0.214F + (bagTopY - centerY) * scale;
            float lowestCenterY = -0.472F + (bounds.maxY() - centerY) * scale;
            float highestCenterY = 1.447F - (centerY - bounds.minY()) * scale;
            targetCenterY = Math.min(highestCenterY, Math.max(lowestCenterY, targetCenterY));
            // Anchor the bag body front (largest part), not the whole mesh, so the straps sit around the body.
            // Move the anchor forward so the bag front sinks into the back and the strap holders touch the neck.
            bagFrontZ = mesh.wornFrontZ();
            zAnchor = 0.072F;
         } else {
            scale = Math.min(
               0.62F * cosmeticSize / rawHeight, Math.min(0.52F * cosmeticSize / rawWidth, 0.30F * cosmeticSize / rawDepth)
            );
            targetCenterY = 0.45F;
         }
         pose.translate(-centerX * scale, targetCenterY + centerY * scale, zAnchor + bagFrontZ * scale);
         pose.scale(scale, -scale, -scale);
      } else {
         float scale = Math.min(0.95F / rawHeight, Math.min(0.38F / rawDepth, 0.16F / rawWidth));
         float halfThickness = rawWidth * scale * 0.5F;
         pose.translate(0.0F, 0.40F, 0.14F + halfThickness);
         boolean hammer = entry.name() != null && entry.name().toLowerCase(Locale.ROOT).contains("hammer");
         pose.mulPose(new Quaternionf().rotateZ((float)Math.toRadians(hammer ? 35.0 : 215.0)));
         pose.mulPose(new Quaternionf().rotateY((float)Math.toRadians(90.0)));
         pose.scale(scale, -scale, -scale);
         pose.translate(-centerX, -centerY, -centerZ);
      }

      int animationFrame = mesh.animated()
         ? Math.floorMod((int)(state.ageInTicks * mesh.animation().frameRate() / 20.0F), mesh.animation().frameCount())
         : 0;
      List<CatalogCosmeticRenderer.Triangle> frameTriangles = mesh.frame(animationFrame);
      collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, vertices) -> {
         for (CatalogCosmeticRenderer.Triangle triangle : frameTriangles) {
            emitTriangle(vertices, matrix, light, triangle, entry.flipUVs());
         }
      });
      pose.popPose();
   }

   private static boolean isWornBackpack(CosmeticCatalog.Entry entry) {
      List<String> paths = entry.modelPaths();
      if (paths == null) {
         return false;
      }

      for (String path : paths) {
         if (path != null) {
            String lower = path.toLowerCase(Locale.ROOT);
            if (lower.contains("backpack") || lower.contains("jetpack_v2")) {
               return true;
            }
         }
      }

      return false;
   }

   private static float backStrapTopY(CatalogCosmeticRenderer.Mesh mesh) {
      List<CatalogCosmeticRenderer.Triangle> triangles = mesh.frame(0);
      CatalogCosmeticRenderer.Bounds bounds = mesh.bounds();
      if (triangles == null || triangles.isEmpty()) {
         return bounds.minY();
      }

      float depth = Math.max(1.0E-4F, bounds.maxZ() - bounds.minZ());
      float frontLimit = bounds.maxZ() - 0.12F * depth;
      float top = Float.MAX_VALUE;
      boolean found = false;

      for (CatalogCosmeticRenderer.Triangle triangle : triangles) {
         if (triangleCenterZ(triangle) > frontLimit) {
            top = Math.min(top, Math.min(triangle.first().y(), Math.min(triangle.second().y(), triangle.third().y())));
            found = true;
         }
      }

      return found ? top : bounds.minY();
   }

   private static float backWornTopY(CatalogCosmeticRenderer.Mesh mesh) {
      List<CatalogCosmeticRenderer.Triangle> triangles = mesh.frame(0);
      if (triangles == null || triangles.isEmpty()) {
         return mesh.bounds().maxY();
      }

      int count = triangles.size();
      int[] parent = new int[count];
      float[] areas = new float[count];
      float[] topY = new float[count];
      Map<String, Integer> firstByVertex = new HashMap<>();

      for (int i = 0; i < count; i++) {
         parent[i] = i;
         CatalogCosmeticRenderer.Triangle triangle = triangles.get(i);
         areas[i] = triangleArea(triangle);
         topY[i] = Math.max(triangle.first().y(), Math.max(triangle.second().y(), triangle.third().y()));
         linkVertex(parent, firstByVertex, i, triangle.first());
         linkVertex(parent, firstByVertex, i, triangle.second());
         linkVertex(parent, firstByVertex, i, triangle.third());
      }

      Map<Integer, float[]> components = new HashMap<>();

      for (int i = 0; i < count; i++) {
         float[] component = components.computeIfAbsent(findRoot(parent, i), ignored -> new float[2]);
         component[0] += areas[i];
         component[1] = Math.max(component[1], topY[i]);
      }

      float bestArea = -1.0F;
      float bestY = mesh.bounds().maxY();

      for (float[] component : components.values()) {
         if (component[0] > bestArea) {
            bestArea = component[0];
            bestY = component[1];
         }
      }

      return bestY;
   }

   private static float backWornFrontZ(CatalogCosmeticRenderer.Mesh mesh) {
      List<CatalogCosmeticRenderer.Triangle> triangles = mesh.frame(0);
      if (triangles == null || triangles.isEmpty()) {
         return mesh.bounds().maxZ();
      }

      int count = triangles.size();
      int[] parent = new int[count];
      float[] areas = new float[count];
      float[] frontZ = new float[count];
      Map<String, Integer> firstByVertex = new HashMap<>();

      for (int i = 0; i < count; i++) {
         parent[i] = i;
         CatalogCosmeticRenderer.Triangle triangle = triangles.get(i);
         areas[i] = triangleArea(triangle);
         frontZ[i] = Math.max(triangle.first().z(), Math.max(triangle.second().z(), triangle.third().z()));
         linkVertex(parent, firstByVertex, i, triangle.first());
         linkVertex(parent, firstByVertex, i, triangle.second());
         linkVertex(parent, firstByVertex, i, triangle.third());
      }

      Map<Integer, float[]> components = new HashMap<>();

      for (int i = 0; i < count; i++) {
         float[] component = components.computeIfAbsent(findRoot(parent, i), ignored -> new float[2]);
         component[0] += areas[i];
         component[1] = Math.max(component[1], frontZ[i]);
      }

      float bestArea = -1.0F;
      float bestZ = mesh.bounds().maxZ();

      for (float[] component : components.values()) {
         if (component[0] > bestArea) {
            bestArea = component[0];
            bestZ = component[1];
         }
      }

      return bestZ;
   }

   private static void linkVertex(int[] parent, Map<String, Integer> firstByVertex, int triangle, CatalogCosmeticRenderer.Vertex vertex) {
      String key = vertex.x() + "," + vertex.y() + "," + vertex.z();
      Integer other = firstByVertex.putIfAbsent(key, triangle);
      if (other != null) {
         union(parent, triangle, other);
      }
   }

   private static int findRoot(int[] parent, int index) {
      int root = index;
      while (parent[root] != root) {
         root = parent[root];
      }

      while (parent[index] != root) {
         int next = parent[index];
         parent[index] = root;
         index = next;
      }

      return root;
   }

   private static void union(int[] parent, int a, int b) {
      int rootA = findRoot(parent, a);
      int rootB = findRoot(parent, b);
      if (rootA != rootB) {
         parent[rootB] = rootA;
      }
   }

   private static float backBagFrontZ(CatalogCosmeticRenderer.Mesh mesh) {
      List<CatalogCosmeticRenderer.Triangle> triangles = mesh.frame(0);
      if (triangles == null || triangles.isEmpty()) {
         return mesh.bounds().maxZ();
      }

      float total = 0.0F;
      float lo = Float.MAX_VALUE;
      float hi = -Float.MAX_VALUE;

      for (CatalogCosmeticRenderer.Triangle triangle : triangles) {
         float area = triangleArea(triangle);
         if (area > 0.0F) {
            total += area;
            float z = triangleCenterZ(triangle);
            lo = Math.min(lo, z);
            hi = Math.max(hi, z);
         }
      }

      if (!(total > 0.0F)) {
         return mesh.bounds().maxZ();
      }

      for (int i = 0; i < 24; i++) {
         float mid = (lo + hi) * 0.5F;
         float area = 0.0F;

         for (CatalogCosmeticRenderer.Triangle triangle : triangles) {
            if (triangleCenterZ(triangle) >= mid) {
               area += triangleArea(triangle);
            }
         }

         if (area >= total * 0.30F) {
            lo = mid;
         } else {
            hi = mid;
         }
      }

      return lo;
   }

   private static float triangleCenterZ(CatalogCosmeticRenderer.Triangle triangle) {
      return (triangle.first().z() + triangle.second().z() + triangle.third().z()) / 3.0F;
   }

   private static float triangleArea(CatalogCosmeticRenderer.Triangle triangle) {
      CatalogCosmeticRenderer.Vertex a = triangle.first();
      CatalogCosmeticRenderer.Vertex b = triangle.second();
      CatalogCosmeticRenderer.Vertex c = triangle.third();
      float ux = b.x() - a.x();
      float uy = b.y() - a.y();
      float uz = b.z() - a.z();
      float vx = c.x() - a.x();
      float vy = c.y() - a.y();
      float vz = c.z() - a.z();
      float nx = uy * vz - uz * vy;
      float ny = uz * vx - ux * vz;
      float nz = ux * vy - uy * vx;
      return (float)Math.sqrt((double)(nx * nx + ny * ny + nz * nz)) * 0.5F;
   }

   private static void renderFloatingHalo(
      CosmeticCatalog.Entry entry,
      CatalogCosmeticRenderer.Mesh mesh,
      ModelPart part,
      PoseStack pose,
      SubmitNodeCollector collector,
      int light,
      Identifier texture,
      AvatarRenderState state
   ) {
      float cosmeticSize = CosmeticLayers.isLocalPlayer(state) ? CatalogCosmetic.size(entry.id()) : 1.0F;
      CatalogCosmeticRenderer.Bounds bounds = mesh.bounds();
      float rawWidth = Math.max(1.0E-4F, bounds.maxX() - bounds.minX());
      float rawHeight = Math.max(1.0E-4F, bounds.maxY() - bounds.minY());
      float rawDepth = Math.max(1.0E-4F, bounds.maxZ() - bounds.minZ());
      float centerX = (bounds.minX() + bounds.maxX()) * 0.5F;
      float centerZ = (bounds.minZ() + bounds.maxZ()) * 0.5F;
      float scale = Math.abs(entry.scale());
      if (!(scale > 1.0E-5F)) {
         scale = 0.0625F;
      }
      scale *= cosmeticSize;
      float horizontal = Math.max(rawWidth, rawDepth) * scale;
      if (horizontal > 0.95F * cosmeticSize) {
         scale *= 0.95F * cosmeticSize / horizontal;
      }
      float vertical = rawHeight * scale;
      if (vertical > 0.50F * cosmeticSize) {
         scale *= 0.50F * cosmeticSize / vertical;
      }
      pose.pushPose();
      part.translateAndRotate(pose);
      pose.translate(-centerX * scale, -0.62F * cosmeticSize + bounds.minY() * scale, centerZ * scale);
      pose.scale(scale, -scale, -scale);
      int animationFrame = mesh.animated()
         ? Math.floorMod((int)(state.ageInTicks * mesh.animation().frameRate() / 20.0F), mesh.animation().frameCount())
         : 0;
      List<CatalogCosmeticRenderer.Triangle> frameTriangles = mesh.frame(animationFrame);
      collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, vertices) -> {
         for (CatalogCosmeticRenderer.Triangle triangle : frameTriangles) {
            emitTriangle(vertices, matrix, light, triangle, entry.flipUVs());
         }
      });
      pose.popPose();
   }

   private static void renderMesh(
      CosmeticCatalog.Entry entry,
      CatalogCosmeticRenderer.Mesh mesh,
      ModelPart part,
      PoseStack pose,
      SubmitNodeCollector collector,
      int light,
      Identifier texture,
      AvatarRenderState state
   ) {
      if (entry.type().equals("TAIL") || entry.type().equals("BACK") || entry.type().equals("SWORD")) {
         renderBackMounted(entry, mesh, part, pose, collector, light, texture, state);
         return;
      }

      if (entry.type().equals("HAT") && entry.name() != null && entry.name().toLowerCase(Locale.ROOT).contains("halo")) {
         renderFloatingHalo(entry, mesh, part, pose, collector, light, texture, state);
         return;
      }

      boolean bandana = entry.type().equals("BANDANA");
      float cosmeticSize = CosmeticLayers.isLocalPlayer(state) ? CatalogCosmetic.size(entry.id()) : 1.0F;
      float scale = entry.type().equals("HAT") ? entry.scale() * 0.85F * cosmeticSize : entry.scale() * cosmeticSize;
      float offsetY = 0.0F;
      if (bandana) {
         CatalogCosmeticRenderer.Bounds bounds = mesh.bounds();
         offsetY = -0.484375F + bounds.maxY() * scale - entry.translationY();
      }

      pose.pushPose();
      part.translateAndRotate(pose);
      if (bandana && headCovered(state)) {
         pose.translate(0.0F, HEAD_CENTER_Y, 0.0F);
         pose.scale(BANDANA_HELMET_SCALE, BANDANA_HELMET_SCALE, BANDANA_HELMET_SCALE);
         pose.translate(0.0F, -HEAD_CENTER_Y, 0.0F);
      }

      float liftY = entry.type().equals("HAT") ? -0.06875F : 0.0F;
      if (entry.type().equals("HAT")) {
         for (String path : entry.modelPaths()) {
            if (path != null) {
               if (path.endsWith("/demon_helmet.obj")) {
                  liftY -= 0.25F;
               } else if (path.endsWith("/sasukey_demon_horns.obj")) {
                  liftY -= 0.125F;
               }
            }
         }

      }

      float zLift = 0.0F;
      if (entry.type().equals("EYES") || isGlasses(entry.name())) {
         CatalogCosmeticRenderer.Bounds bounds = mesh.bounds();
         float modelCenterY = (bounds.minY() + bounds.maxY()) * 0.5F * scale;
         liftY = skinEyeLine(state) + modelCenterY - entry.translationY();
         zLift = EYE_FACE_Z - (entry.translationZ() - bounds.maxZ() * scale);
      }

      float anchorY = 0.0F;
      Float topTarget = BODY_TOP_TARGET.get(entry.type());
      if (topTarget != null && mesh != null) {
         float topEdge = -mesh.bounds().maxY() * scale;
         if (topEdge < topTarget - ANCHOR_SLACK) {
            anchorY = topTarget - topEdge;
         }
      }

      float backZ = entry.type().equals("BACK") || entry.type().equals("SWORD") ? 0.12F : 0.0F;
      pose.translate(entry.translationX(), entry.translationY() + offsetY + liftY + anchorY, entry.translationZ() + backZ + zLift);
      pose.scale(scale, -scale, -scale);
      float swayTop = mesh.bounds().maxY();
      float swayTime = state.ageInTicks / 20.0F;
      int animationFrame = mesh.animated()
         ? Math.floorMod((int)(state.ageInTicks * mesh.animation().frameRate() / 20.0F), mesh.animation().frameCount())
         : 0;
      List<CatalogCosmeticRenderer.Triangle> frameTriangles = mesh.frame(animationFrame);
      float pushCenterY = attachedCenterY(entry.type());
      float pushAmount = 0.03125F / Math.max(1.0E-4F, Math.abs(scale));
      collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, vertices) -> {
         for (CatalogCosmeticRenderer.Triangle triangle : frameTriangles) {
            if (bandana) {
               triangle = swayBandana(triangle, swayTop, swayTime);
            }

            triangle = pushOutsideSkin(triangle, pushCenterY, pushAmount);
            emitTriangle(vertices, matrix, light, triangle, entry.flipUVs());
         }
      });
      pose.popPose();
   }

   private static boolean headCovered(AvatarRenderState state) {
      return state != null && state.headEquipment != null && !state.headEquipment.isEmpty();
   }

   /** Model-space Y center (in skin pixels) of the body part a catalog cosmetic sits on. */
   private static float attachedCenterY(String type) {
      return switch (type) {
         case "HAT", "BANDANA", "EARS", "NOSE", "MOUTH", "EYES", "MASK", "INSIDER_NAMETAG_ICON", "BLC_NAMETAG_ICON", "INSIDER_NAMETAG_BORDER" -> -4.0F;
         case "BOW", "ARM_BAND" -> 4.0F;
         default -> 6.0F;
      };
   }

   /** Moves every vertex outward from the part center so the cosmetic renders above the skin's 3D outer layer. */
   private static CatalogCosmeticRenderer.Triangle pushOutsideSkin(CatalogCosmeticRenderer.Triangle triangle, float centerY, float amount) {
      return new CatalogCosmeticRenderer.Triangle(
         pushOutsideSkinVertex(triangle.first(), centerY, amount),
         pushOutsideSkinVertex(triangle.second(), centerY, amount),
         pushOutsideSkinVertex(triangle.third(), centerY, amount)
      );
   }

   private static CatalogCosmeticRenderer.Vertex pushOutsideSkinVertex(CatalogCosmeticRenderer.Vertex vertex, float centerY, float amount) {
      Vector3f position = vertex.position();
      float dx = position.x();
      float dy = position.y() - centerY;
      float dz = position.z();
      float length = (float)Math.sqrt((double)(dx * dx + dy * dy + dz * dz));
      if (length < 1.0E-5F) {
         return vertex;
      }

      float factor = amount / length;
      return new CatalogCosmeticRenderer.Vertex(
         new Vector3f(position.x() + dx * factor, position.y() + dy * factor, position.z() + dz * factor), vertex.u(), vertex.v()
      );
   }

   private static CatalogCosmeticRenderer.Triangle swayBandana(CatalogCosmeticRenderer.Triangle triangle, float topY, float time) {
      return new CatalogCosmeticRenderer.Triangle(
         swayBandanaVertex(triangle.first(), topY, time), swayBandanaVertex(triangle.second(), topY, time), swayBandanaVertex(triangle.third(), topY, time)
      );
   }

   private static CatalogCosmeticRenderer.Vertex swayBandanaVertex(CatalogCosmeticRenderer.Vertex vertex, float topY, float time) {
      Vector3f position = vertex.position();
      float fall = Math.max(0.0F, topY - position.y);
      if (fall <= 0.0F) {
         return vertex;
      } else {
         float x = position.x + (float)Math.sin((double)(time * 1.25F + position.y * 0.55F)) * 0.04F * fall;
         float z = position.z + (float)Math.cos((double)(time * 0.9F + position.y * 0.35F)) * 0.025F * fall;
         return new CatalogCosmeticRenderer.Vertex(new Vector3f(x, position.y, z), vertex.u(), vertex.v());
      }
   }

   private static float skinEyeLine(AvatarRenderState state) {
      if (state == null || state.skin == null || state.skin.body() == null) {
         return EYE_LINE_Y;
      }

      Identifier id = state.skin.body().texturePath();
      if (id == null) {
         return EYE_LINE_Y;
      }

      Float cached = SKIN_EYE_LINES.get(id);
      if (cached != null) {
         return cached;
      }

      String textureName = "none";
      int imageWidth = -1;
      int imageHeight = -1;

      try {
         AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(id);
         if (texture != null) {
            textureName = texture.getClass().getSimpleName();
         }

         if (texture instanceof DynamicTexture dynamic) {
            NativeImage pixels = dynamic.getPixels();
            if (pixels != null) {
               imageWidth = pixels.getWidth();
               imageHeight = pixels.getHeight();
               debugEyeRow = -1;
               debugEyeScore = 0.0F;
               debugEyeGrid = "";
               Float detected = detectEyeLine(pixels);
               float value = detected == null ? EYE_LINE_Y : detected;
               System.out
                  .println(
                     "[OctoClient] Brillen-Augenlinie: skin="
                        + id
                        + " tex="
                        + textureName
                        + " img="
                        + imageWidth
                        + "x"
                        + imageHeight
                        + " row="
                        + debugEyeRow
                        + " score="
                        + debugEyeScore
                        + " grid="
                        + debugEyeGrid
                        + " y="
                        + value
                  );
               SKIN_EYE_LINES.put(id, value);
               return value;
            }
         }

         System.out.println("[OctoClient] Brillen-Augenlinie: skin=" + id + " tex=" + textureName + " keine Pixel, alte Hoehe");
      } catch (RuntimeException var9) {
         System.out.println("[OctoClient] Brillen-Augenlinie: skin=" + id + " tex=" + textureName + " Fehler " + var9);
      }

      return EYE_LINE_Y;
   }

   private static Float detectEyeLine(NativeImage pixels) {
      int width = pixels.getWidth();
      int height = pixels.getHeight();
      if (width < 64 || width != height || width % 64 != 0) {
         return null;
      }

      int cell = width / 64;
      float[][] lum = new float[8][8];

      for (int row = 0; row < 8; row++) {
         for (int col = 0; col < 8; col++) {
            int color = pixels.getPixel((8 + col) * cell + cell / 2, (8 + row) * cell + cell / 2);
            lum[row][col] = 0.299F * ARGB.red(color) + 0.587F * ARGB.green(color) + 0.114F * ARGB.blue(color);
         }
      }

      StringBuilder grid = new StringBuilder();

      for (int row = 0; row < 8; row++) {
         for (int col = 0; col < 8; col++) {
            grid.append((int)lum[row][col]).append(col == 7 ? "|" : ",");
         }
      }

      debugEyeGrid = grid.toString();

      float bestScore = 0.0F;
      int bestRow = -1;

      for (int row = 2; row <= 6; row++) {
         float darkest = Float.MAX_VALUE;
         float rowMean = 0.0F;
         float aboveMean = 0.0F;
         float belowMean = 0.0F;

         for (int col = 0; col < 8; col++) {
            darkest = Math.min(darkest, lum[row][col]);
            rowMean += lum[row][col];
            aboveMean += lum[row - 1][col];
            belowMean += lum[row + 1][col];
         }

         if (darkest > 95.0F) {
            continue;
         }

         rowMean *= 0.125F;
         aboveMean *= 0.125F;
         belowMean *= 0.125F;
         float score = (aboveMean + belowMean) * 0.5F - darkest + row * 3.0F;
         if (score > bestScore) {
            bestScore = score;
            bestRow = row;
         }
      }

      debugEyeRow = bestRow;
      debugEyeScore = bestScore;
      return bestRow >= 0 && bestScore >= 35.0F ? (float)(bestRow - 7.5) * 0.0625F : null;
   }

   private static boolean isGlasses(String name) {
      if (name == null) {
         return false;
      } else {
         String lower = name.toLowerCase(Locale.ROOT);
         return lower.contains("glasses")
            || lower.contains("sunglasses")
            || lower.contains("shades")
            || lower.contains("goggles")
            || lower.contains("goggle")
            || lower.contains("eyewear");
      }
   }

   private static ModelPart attachment(String type, PlayerModel model) {
      return switch (type) {
         case "HAT", "BANDANA", "EARS", "NOSE", "MOUTH", "EYES", "MASK", "INSIDER_NAMETAG_ICON", "BLC_NAMETAG_ICON", "INSIDER_NAMETAG_BORDER" -> model.head;
         case "BOW", "SHIELD", "ARM_BAND" -> model.rightArm;
         default -> model.body;
      };
   }

   private static void renderWings(
      CosmeticCatalog.Entry entry,
      CatalogCosmeticRenderer.Mesh mesh,
      PlayerModel model,
      PoseStack pose,
      SubmitNodeCollector collector,
      int light,
      Identifier texture,
      AvatarRenderState state
   ) {
      boolean moving = isMoving(state);
      float speed = moving ? 14.0F : 6.5F;
      boolean md5 = mesh.md5();
      List<CatalogCosmeticRenderer.Triangle> frameFirst;
      List<CatalogCosmeticRenderer.Triangle> frameSecond;
      float frameBlend;
      if (md5 && mesh.animated()) {
         float position = animationPosition(mesh, state.ageInTicks / 20.0F * speed);
         int base = (int)Math.floor((double)position);
         frameFirst = mesh.frame(base);
         frameSecond = mesh.frame(base + 1);
         frameBlend = position - (float)base;
      } else {
         frameFirst = mesh.frameZero();
         frameSecond = frameFirst;
         frameBlend = 0.0F;
      }

      CatalogCosmeticRenderer.WingSwing swing = CatalogCosmeticRenderer.WingSwing.at(mesh, state.ageInTicks / 20.0F);
      pose.pushPose();
      model.body.translateAndRotate(pose);
      boolean wichtigerWings = entry.modelPaths().stream().anyMatch(path -> path != null && path.endsWith("/wichtiger.obj"));
      float wingScale = entry.scale() * 1.25F;
      // Sit the wing root on the back of the player (body back is at z = +0.125) so the wings do not float behind it.
      float rootZ = swing != null ? swing.rootZ() : 0.0F;
      float backSnap = Math.max(-0.5F, Math.min(0.5F, 0.14F - (0.18125F + rootZ * wingScale / 16.0F)));
      pose.translate(
         entry.translationX(),
         entry.translationY() + 0.11875F + 0.06875F + (wichtigerWings ? 0.25F : 0.0F),
         entry.translationZ() + 0.18125F + backSnap
      );
      pose.scale(wingScale, wingScale, wingScale);
      collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, vertices) -> {
         float[] scratch = new float[9];
         int count = frameFirst.size();
         float delta = 0.0F;
         if (swing != null) {
            float side = Math.signum(swing.tipX() - swing.rootX());
            float probe = side < 0.0F ? -Float.MAX_VALUE : Float.MAX_VALUE;

            for (int i = 0; i < count; i++) {
               CatalogCosmeticRenderer.Triangle triangle = frameFirst.get(i);
               CatalogCosmeticRenderer.Triangle next = frameSecond.size() == count ? frameSecond.get(i) : triangle;
               wingPoint(scratch, 0, triangle.first(), next.first(), frameBlend, md5, swing, false, 0.0F);
               probe = side < 0.0F ? Math.max(probe, scratch[0]) : Math.min(probe, scratch[0]);
               wingPoint(scratch, 0, triangle.second(), next.second(), frameBlend, md5, swing, false, 0.0F);
               probe = side < 0.0F ? Math.max(probe, scratch[0]) : Math.min(probe, scratch[0]);
               wingPoint(scratch, 0, triangle.third(), next.third(), frameBlend, md5, swing, false, 0.0F);
               probe = side < 0.0F ? Math.max(probe, scratch[0]) : Math.min(probe, scratch[0]);
            }

            delta = -side * 0.3F - probe;
         }

         for (int i = 0; i < count; i++) {
            CatalogCosmeticRenderer.Triangle triangle = frameFirst.get(i);
            CatalogCosmeticRenderer.Triangle next = frameSecond.size() == count ? frameSecond.get(i) : triangle;
            emitWingTriangle(vertices, matrix, light, triangle, next, frameBlend, entry.flipUVs(), false, md5, swing, delta, scratch);
            emitWingTriangle(vertices, matrix, light, triangle, next, frameBlend, entry.flipUVs(), true, md5, swing, delta, scratch);
         }
      });
      pose.popPose();
   }

   private static void emitWingTriangle(
      VertexConsumer consumer,
      Pose pose,
      int light,
      CatalogCosmeticRenderer.Triangle triangle,
      CatalogCosmeticRenderer.Triangle next,
      float blend,
      boolean flipUVs,
      boolean mirror,
      boolean md5,
      CatalogCosmeticRenderer.WingSwing swing,
      float delta,
      float[] scratch
   ) {
      wingPoint(scratch, 0, triangle.first(), next.first(), blend, md5, swing, mirror, delta);
      wingPoint(scratch, 3, triangle.second(), next.second(), blend, md5, swing, mirror, delta);
      wingPoint(scratch, 6, triangle.third(), next.third(), blend, md5, swing, mirror, delta);
      if (mirror) {
         swapPoints(scratch, 3, 6);
      }

      float ax = scratch[0];
      float ay = scratch[1];
      float az = scratch[2];
      float bx = scratch[3];
      float by = scratch[4];
      float bz = scratch[5];
      float cx = scratch[6];
      float cy = scratch[7];
      float cz = scratch[8];
      float abx = bx - ax;
      float aby = by - ay;
      float abz = bz - az;
      float acx = cx - ax;
      float acy = cy - ay;
      float acz = cz - az;
      float nx = aby * acz - abz * acy;
      float ny = abz * acx - abx * acz;
      float nz = abx * acy - aby * acx;
      float lengthSquared = nx * nx + ny * ny + nz * nz;
      if (lengthSquared < 1.0E-8F) {
         nx = 0.0F;
         ny = 1.0F;
         nz = 0.0F;
      } else {
         float length = (float)Math.sqrt((double)lengthSquared);
         nx /= length;
         ny /= length;
         nz /= length;
      }

      CatalogCosmeticRenderer.Vertex secondUv = mirror ? triangle.third() : triangle.second();
      CatalogCosmeticRenderer.Vertex thirdUv = mirror ? triangle.second() : triangle.third();
      vertex(consumer, pose, light, ax, ay, az, triangle.first().u(), triangle.first().v(), nx, ny, nz, flipUVs);
      vertex(consumer, pose, light, bx, by, bz, secondUv.u(), secondUv.v(), nx, ny, nz, flipUVs);
      vertex(consumer, pose, light, cx, cy, cz, thirdUv.u(), thirdUv.v(), nx, ny, nz, flipUVs);
      vertex(consumer, pose, light, cx, cy, cz, thirdUv.u(), thirdUv.v(), nx, ny, nz, flipUVs);
      vertex(consumer, pose, light, ax, ay, az, triangle.first().u(), triangle.first().v(), -nx, -ny, -nz, flipUVs);
      vertex(consumer, pose, light, cx, cy, cz, thirdUv.u(), thirdUv.v(), -nx, -ny, -nz, flipUVs);
      vertex(consumer, pose, light, bx, by, bz, secondUv.u(), secondUv.v(), -nx, -ny, -nz, flipUVs);
      vertex(consumer, pose, light, bx, by, bz, secondUv.u(), secondUv.v(), -nx, -ny, -nz, flipUVs);
   }

   private static void wingPoint(
      float[] out,
      int offset,
      CatalogCosmeticRenderer.Vertex vertex,
      CatalogCosmeticRenderer.Vertex next,
      float blend,
      boolean md5,
      CatalogCosmeticRenderer.WingSwing swing,
      boolean mirror,
      float delta
   ) {
      float x = vertex.x() + (next.x() - vertex.x()) * blend;
      float y = vertex.y() + (next.y() - vertex.y()) * blend;
      float z = vertex.z() + (next.z() - vertex.z()) * blend;
      float px = x;
      float py = md5 ? -z : -y;
      float pz = md5 ? y : z;
      if (swing != null) {
         float span = swing.tipX() - swing.rootX();
         float frac = Math.max(0.0F, Math.min(1.0F, (x - swing.rootX()) / span));
         float flutter;
         if (frac <= 0.4F) {
            float t = frac / 0.4F;
            flutter = swing.inner() * t * t * (3.0F - 2.0F * t);
         } else {
            float t = (frac - 0.4F) / 0.6F;
            flutter = swing.inner() + swing.outer() * t * t * (3.0F - 2.0F * t);
         }

         float yaw = swing.base() + flutter;
         float cos = (float)Math.cos((double)yaw);
         float sin = (float)Math.sin((double)yaw);
         float dx = x - swing.rootX();
         px = swing.rootX() + dx * cos + pz * sin;
         pz = -dx * sin + pz * cos;
      }

      // Slide the whole wing so its inner edge meets the centre plane (no gap between the two wings).
      px += delta;
      if (mirror) {
         px = -px;
      }

      out[offset] = px;
      out[offset + 1] = py;
      out[offset + 2] = pz;
   }

   private static void swapPoints(float[] points, int first, int second) {
      for (int i = 0; i < 3; i++) {
         float value = points[first + i];
         points[first + i] = points[second + i];
         points[second + i] = value;
      }
   }

   private static void renderMd5Cape(
      CosmeticCatalog.Entry entry,
      CatalogCosmeticRenderer.Mesh mesh,
      PlayerModel model,
      PoseStack pose,
      SubmitNodeCollector collector,
      int light,
      Identifier texture,
      AvatarRenderState state
   ) {
      boolean moving = isMoving(state);
      float speed = moving ? 24.0F : 9.0F;
      float blend = moving ? 1.0F : 0.55F;
      List<CatalogCosmeticRenderer.Triangle> rest = mesh.frameZero();
      float position = animationPosition(mesh, state.ageInTicks / 20.0F * speed);
      int base = (int)Math.floor((double)position);
      List<CatalogCosmeticRenderer.Triangle> animated = mesh.frame(base);
      List<CatalogCosmeticRenderer.Triangle> next = mesh.frame(base + 1);
      float frameBlend = position - (float)base;
      CatalogCosmeticRenderer.CapePivot pivot = mesh.capePivot();
      pose.pushPose();
      model.body.translateAndRotate(pose);
      pose.scale(entry.scale(), entry.scale(), entry.scale());
      collector.submitCustomGeometry(
         pose,
         RenderTypes.entityCutout(texture),
         (matrix, vertices) -> {
            int count = Math.min(rest.size(), animated.size());

            for (int i = 0; i < count; i++) {
               CatalogCosmeticRenderer.Triangle a = rest.get(i);
               CatalogCosmeticRenderer.Triangle b = animated.get(i);
               CatalogCosmeticRenderer.Triangle c = next.size() == count ? next.get(i) : b;
               emitCapeTriangle(
                  vertices,
                  matrix,
                  light,
                  blend(a.first(), blend(b.first(), c.first(), frameBlend), blend),
                  blend(a.second(), blend(b.second(), c.second(), frameBlend), blend),
                  blend(a.third(), blend(b.third(), c.third(), frameBlend), blend),
                  pivot
               );
            }
         }
      );
      pose.popPose();
   }

   private static void emitCapeTriangle(
      VertexConsumer consumer,
      Pose pose,
      int light,
      CatalogCosmeticRenderer.Vertex first,
      CatalogCosmeticRenderer.Vertex second,
      CatalogCosmeticRenderer.Vertex third,
      CatalogCosmeticRenderer.CapePivot pivot
   ) {
      CatalogCosmeticRenderer.Vertex a = capeVertex(first, pivot);
      CatalogCosmeticRenderer.Vertex b = capeVertex(second, pivot);
      CatalogCosmeticRenderer.Vertex c = capeVertex(third, pivot);
      Vector3f normal = normal(a, b, c);
      vertex(consumer, pose, light, a, normal, false);
      vertex(consumer, pose, light, b, normal, false);
      vertex(consumer, pose, light, c, normal, false);
      vertex(consumer, pose, light, c, normal, false);
   }

   private static CatalogCosmeticRenderer.Vertex capeVertex(CatalogCosmeticRenderer.Vertex vertex, CatalogCosmeticRenderer.CapePivot pivot) {
      return new CatalogCosmeticRenderer.Vertex(
         new Vector3f(vertex.x(), pivot.pivotZ() - vertex.z(), vertex.y() - pivot.pivotY() + 3.0F), vertex.u(), vertex.v()
      );
   }

   private static CatalogCosmeticRenderer.Vertex blend(CatalogCosmeticRenderer.Vertex rest, CatalogCosmeticRenderer.Vertex animated, float amount) {
      return amount >= 1.0F
         ? animated
         : new CatalogCosmeticRenderer.Vertex(
            new Vector3f(
               rest.x() + (animated.x() - rest.x()) * amount, rest.y() + (animated.y() - rest.y()) * amount, rest.z() + (animated.z() - rest.z()) * amount
            ),
            animated.u(),
            animated.v()
         );
   }

   private static void renderWaveyCape(
      CosmeticCatalog.Entry entry, PlayerModel model, PoseStack pose, SubmitNodeCollector collector, int light, Identifier texture, AvatarRenderState state
   ) {
      CapeSettings settings = CosmeticLayers.capeSettings(state);
      float[][] rows = CosmeticLayers.capeRows(state, settings == null ? CapeSettings.DEFAULT : settings);
      float[] rowX = rows[0];
      float[] rowY = rows[1];
      float[] rowZ = rows[2];
      float[] normalY = new float[17];
      float[] normalZ = new float[17];

      for (int i = 0; i <= 16; i++) {
         int before = Math.max(0, i - 1);
         int after = Math.min(16, i + 1);
         float ny = -(rowZ[after] - rowZ[before]);
         float nz = rowY[after] - rowY[before];
         float length = Math.max(1.0E-4F, (float)Math.sqrt((double)(ny * ny + nz * nz)));
         normalY[i] = ny / length;
         normalZ[i] = nz / length;
      }

      boolean legacyGif = AnimatedCapeTextures.catalogGif(entry.texturePath()) != null;
      CatalogCapeAnimations.Clip clip = legacyGif ? null : CatalogCapeAnimations.clip(entry.texturePath());
      CatalogCosmeticRenderer.CapeUv uv = legacyGif ? ANIMATED_GIF_UV : capeUv(entry);
      float frameV0 = uv.v0();
      float frameV1 = uv.v1();
      if (clip != null) {
         int frame = CatalogCapeAnimations.frame(clip);
         frameV0 = CatalogCapeAnimations.sheetV(clip, frame, frameV0);
         frameV1 = CatalogCapeAnimations.sheetV(clip, frame, frameV1);
      }

      float rowV0 = frameV0;
      float rowVSpan = frameV1 - frameV0;
      pose.pushPose();
      model.body.translateAndRotate(pose);
      pose.translate(0.0F, 0.0F, 0.2125F);
      collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, consumer) -> {
         float left = -0.3125F;
         float right = 0.3125F;
         float thickness = 0.0625F;

         for (int i = 0; i < 16; i++) {
            float t0 = (float)i / 16.0F;
            float t1 = (float)(i + 1) / 16.0F;
            float vTop = rowV0 + rowVSpan * t0;
            float vBottom = rowV0 + rowVSpan * t1;
            float lx0 = -0.3125F + rowX[i];
            float rx0 = 0.3125F + rowX[i];
            float lx1 = -0.3125F + rowX[i + 1];
            float rx1 = 0.3125F + rowX[i + 1];
            float ny0 = normalY[i];
            float nz0 = normalZ[i];
            float ny1 = normalY[i + 1];
            float nz1 = normalZ[i + 1];
            float oy0 = rowY[i];
            float oy1 = rowY[i + 1];
            float oz0 = rowZ[i];
            float oz1 = rowZ[i + 1];
            float iy0 = oy0 - ny0 * 0.0625F;
            float iy1 = oy1 - ny1 * 0.0625F;
            float iz0 = oz0 - nz0 * 0.0625F;
            float iz1 = oz1 - nz1 * 0.0625F;
            capeVertex(consumer, matrix, light, lx0, oy0, oz0, uv.u1(), vTop, ny0, nz0);
            capeVertex(consumer, matrix, light, rx0, oy0, oz0, uv.u0(), vTop, ny0, nz0);
            capeVertex(consumer, matrix, light, rx1, oy1, oz1, uv.u0(), vBottom, ny1, nz1);
            capeVertex(consumer, matrix, light, lx1, oy1, oz1, uv.u1(), vBottom, ny1, nz1);
            capeVertex(consumer, matrix, light, rx0, iy0, iz0, uv.u0(), vTop, -ny0, -nz0);
            capeVertex(consumer, matrix, light, lx0, iy0, iz0, uv.u1(), vTop, -ny0, -nz0);
            capeVertex(consumer, matrix, light, lx1, iy1, iz1, uv.u1(), vBottom, -ny1, -nz1);
            capeVertex(consumer, matrix, light, rx1, iy1, iz1, uv.u0(), vBottom, -ny1, -nz1);
            // Side faces sample a few pixels inside the artwork edge, so leftover card frames or bright rims do not show as white cape edges.
            float sideU1 = uv.u1() - 0.018F;
            float sideU0 = uv.u0() + 0.018F;
            capeVertex(consumer, matrix, light, lx0, iy0, iz0, sideU1, vTop, -1.0F, 0.0F, 0.0F);
            capeVertex(consumer, matrix, light, lx0, oy0, oz0, sideU1, vTop, -1.0F, 0.0F, 0.0F);
            capeVertex(consumer, matrix, light, lx1, oy1, oz1, sideU1, vBottom, -1.0F, 0.0F, 0.0F);
            capeVertex(consumer, matrix, light, lx1, iy1, iz1, sideU1, vBottom, -1.0F, 0.0F, 0.0F);
            capeVertex(consumer, matrix, light, rx0, iy0, iz0, sideU0, vTop, 1.0F, 0.0F, 0.0F);
            capeVertex(consumer, matrix, light, rx1, iy1, iz1, sideU0, vBottom, 1.0F, 0.0F, 0.0F);
            capeVertex(consumer, matrix, light, rx1, oy1, oz1, sideU0, vBottom, 1.0F, 0.0F, 0.0F);
            capeVertex(consumer, matrix, light, rx0, oy0, oz0, sideU0, vTop, 1.0F, 0.0F, 0.0F);
            if (i == 15) {
               capeVertex(consumer, matrix, light, lx1, iy1, iz1, uv.u1(), vBottom, 0.0F, 1.0F, 0.0F);
               capeVertex(consumer, matrix, light, lx1, oy1, oz1, uv.u1(), vBottom, 0.0F, 1.0F, 0.0F);
               capeVertex(consumer, matrix, light, rx1, oy1, oz1, uv.u0(), vBottom, 0.0F, 1.0F, 0.0F);
               capeVertex(consumer, matrix, light, rx1, iy1, iz1, uv.u0(), vBottom, 0.0F, 1.0F, 0.0F);
            }

            if (i == 0) {
               capeVertex(consumer, matrix, light, lx0, iy0, iz0, uv.u1(), vTop, 0.0F, -1.0F, 0.0F);
               capeVertex(consumer, matrix, light, rx0, iy0, iz0, uv.u0(), vTop, 0.0F, -1.0F, 0.0F);
               capeVertex(consumer, matrix, light, rx0, oy0, oz0, uv.u0(), vTop, 0.0F, -1.0F, 0.0F);
               capeVertex(consumer, matrix, light, lx0, oy0, oz0, uv.u1(), vTop, 0.0F, -1.0F, 0.0F);
            }
         }
      });
      pose.popPose();
   }

   private static float clamp01(float value) {
      return Math.max(0.0F, Math.min(1.0F, value));
   }

   private static void capeVertex(VertexConsumer consumer, Pose pose, int light, float x, float y, float z, float u, float v, float ny, float nz) {
      capeVertex(consumer, pose, light, x, y, z, u, v, 0.0F, ny, nz);
   }

   private static void capeVertex(VertexConsumer consumer, Pose pose, int light, float x, float y, float z, float u, float v, float nx, float ny, float nz) {
      consumer.addVertex(pose, x, y, z)
         .setColor(255, 255, 255, 255)
         .setUv(u, v)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(light)
         .setNormal(pose, nx, ny, nz);
   }

   private static CatalogCosmeticRenderer.CapeUv capeUv(CosmeticCatalog.Entry entry) {
      return CAPE_UVS.computeIfAbsent(entry.texturePath(), ignored -> readCapeUv(entry));
   }

   static float[] capeUvRect(CosmeticCatalog.Entry entry) {
      CatalogCosmeticRenderer.CapeUv uv = capeUv(entry);
      return new float[]{uv.u0(), uv.v0(), uv.u1(), uv.v1()};
   }

   private static CatalogCosmeticRenderer.CapeUv readCapeUv(CosmeticCatalog.Entry entry) {
      String resource = "/assets/octoclient/textures/cosmetics/" + entry.texturePath();

      try {
         CatalogCosmeticRenderer.CapeUv cellH;
         try (InputStream stream = ExternalCosmetics.openIfPresent(resource)) {
            if (stream == null) {
               throw new IOException("Missing cape texture " + resource);
            }

            NativeImage image = NativeImage.read(stream);

            try {
               int width = image.getWidth();
               int height = image.getHeight();
               if (width <= 0 || height <= 0) {
                  throw new IOException("Invalid cape texture dimensions " + resource);
               }

               float aspect = (float)width / (float)height;
               if (aspect >= 0.9F && aspect <= 1.02F) {
                  int cellW = Math.max(2, width / 2);
                  int cellHx = Math.max(2, Math.round((float)height * 0.73913044F));
                  int[] outer = trimStoreFrame(image, 0, 0, cellW, cellHx);
                  int[] inner = artworkRect(image, cellW, 0, cellW, cellHx);
                  return new CatalogCosmeticRenderer.CapeUv(
                     inset(outer[0], width),
                     inset(outer[2], width),
                     inset(inner[0], width),
                     inset(inner[2], width),
                     inset(outer[1], height),
                     inset(outer[3], height)
                  );
               }

               int[] full = trimStoreFrame(image, 0, 0, width, height);
               cellH = new CatalogCosmeticRenderer.CapeUv(
                  inset(full[0], width), inset(full[2], width), inset(full[0], width), inset(full[2], width), inset(full[1], height), inset(full[3], height)
               );
            } finally {
               image.close();
            }
         }

         return cellH;
      } catch (RuntimeException | IOException var20) {
         warn(entry, var20);
         return new CatalogCosmeticRenderer.CapeUv(0.0F, 0.5F, 0.5F, 1.0F, 0.0F, 0.73913044F);
      }
   }

   private static float inset(int pixel, int size) {
      return (float)pixel / (float)size;
   }

   /** Crops the thin store-card frame ring (a uniform line band inside a matte margin) off each side of a cape cell. */
   private static int[] trimStoreFrame(NativeImage image, int x0, int y0, int w, int h) {
      int maxX = Math.max(2, (int)(w * 0.30F));
      int maxY = Math.max(2, (int)(h * 0.30F));
      int leftInset = detectFrameSide(image, x0, y0, w, h, 0, maxX);
      int rightInset = detectFrameSide(image, x0, y0, w, h, 1, maxX);
      int topInset = detectFrameSide(image, x0, y0, w, h, 2, maxY);
      int bottomInset = detectFrameSide(image, x0, y0, w, h, 3, maxY);
      // Glow cards (BastiGHG ZickZack v4, AustrianGaming v4, ...) have a thin bright rim at the very edge and the real
      // rounded frame ring a few pixels inside; peel the rim first, then look for that inner ring.
      if (leftInset >= 1 && leftInset <= 2 && rightInset >= 1 && rightInset <= 2 && topInset >= 1 && topInset <= 2 && bottomInset >= 1 && bottomInset <= 2) {
         int inner = detectInnerFrame(image, x0, y0, w, h, 0);
         if (inner > leftInset) leftInset = inner;
         inner = detectInnerFrame(image, x0, y0, w, h, 1);
         if (inner > rightInset) rightInset = inner;
         inner = detectInnerFrame(image, x0, y0, w, h, 2);
         if (inner > topInset) topInset = inner;
         inner = detectInnerFrame(image, x0, y0, w, h, 3);
         if (inner > bottomInset) bottomInset = inner;
      }
      // A 1-2 px hit only peels the glow line of the card edge; step one more pixel in so the bright rim is gone.
      if (leftInset == 1 || leftInset == 2) leftInset++;
      if (rightInset == 1 || rightInset == 2) rightInset++;
      if (topInset == 1 || topInset == 2) topInset++;
      if (bottomInset == 1 || bottomInset == 2) bottomInset++;
      int left = x0 + leftInset;
      int right = x0 + w - rightInset;
      int top = y0 + topInset;
      int bottom = y0 + h - bottomInset;
      if ((float)(right - left) < (float)w * 0.35F) {
         left = x0;
         right = x0 + w;
      }

      if ((float)(bottom - top) < (float)h * 0.35F) {
         top = y0;
         bottom = y0 + h;
      }

      return new int[]{left, top, right, bottom};
   }

   private static int detectFrameSide(NativeImage image, int x0, int y0, int w, int h, int side, int maxLines) {
      int length = side <= 1 ? h : w;
      int count = side <= 1 ? w : h;
      int limit = Math.min(count, maxLines + 4);
      double[] mean = new double[limit];
      double[] std = new double[limit];

      for (int i = 0; i < limit; i++) {
         double sum = 0.0;
         double sumSq = 0.0;
         int visible = 0;

         for (int t = 0; t < length; t++) {
            int x;
            int y;
            if (side == 0) {
               x = x0 + i;
               y = y0 + t;
            } else if (side == 1) {
               x = x0 + w - 1 - i;
               y = y0 + t;
            } else if (side == 2) {
               x = x0 + t;
               y = y0 + i;
            } else {
               x = x0 + t;
               y = y0 + h - 1 - i;
            }

            int color = image.getPixel(x, y);
            if ((color >>> 24 & 0xFF) <= 16) {
               continue;
            }

            double lum = ((color >> 16 & 0xFF) + (color >> 8 & 0xFF) + (color & 0xFF)) / 3.0;
            sum += lum;
            sumSq += lum * lum;
            visible++;
         }

         if ((double)visible < 0.5 * (double)length) {
            mean[i] = Double.NaN;
            std[i] = Double.NaN;
         } else {
            mean[i] = sum / (double)visible;
            double variance = sumSq / (double)visible - mean[i] * mean[i];
            std[i] = Math.sqrt(Math.max(0.0, variance));
         }
      }

      for (int a = 0; a < maxLines && a < limit; a++) {
         if (!frameLineCandidate(mean, std, a)) {
            continue;
         }

         if (a > 0 && !Double.isNaN(mean[a - 1]) && !(mean[a - 1] < mean[a] - 6.0 || std[a - 1] >= 55.0)) {
            continue;
         }

         int b = a;

         while (b + 1 < maxLines && b + 1 < limit && b + 1 - a < 8 && frameLineCandidate(mean, std, b + 1)) {
            if (mean[b + 1] < frameBandMean(mean, a, b) - 5.0) {
               break;
            }

            b++;
         }

         if (b - a + 1 >= 8) {
            continue;
         }

         double bandMean = frameBandMean(mean, a, b);
         int next = b + 1;
         boolean valid;
         if (next >= limit || Double.isNaN(mean[next])) {
            valid = true;
         } else {
            boolean differs = mean[next] < bandMean - 5.0 || std[next] >= 55.0 || mean[next] > bandMean + 25.0;
            boolean distinct = Math.abs(mean[next] - bandMean) >= 5.0 || std[next] >= 55.0;
            valid = differs && distinct;
         }

         if (valid) {
            return b + 1;
         }
      }

      return 0;
   }

   /** Finds the inner rounded-frame ring of a glow card (inset 7..13 px) and returns the inset that steps past it, or 0. */
   private static int detectInnerFrame(NativeImage image, int x0, int y0, int w, int h, int side) {
      int length = side <= 1 ? h : w;
      int count = side <= 1 ? w : h;
      int limit = Math.min(count, 16);
      double[] mean = new double[limit];
      double[] std = new double[limit];

      for (int i = 0; i < limit; i++) {
         double sum = 0.0;
         double sumSq = 0.0;
         int visible = 0;

         for (int t = 0; t < length; t++) {
            int x;
            int y;
            if (side == 0) {
               x = x0 + i;
               y = y0 + t;
            } else if (side == 1) {
               x = x0 + w - 1 - i;
               y = y0 + t;
            } else if (side == 2) {
               x = x0 + t;
               y = y0 + i;
            } else {
               x = x0 + t;
               y = y0 + h - 1 - i;
            }

            int color = image.getPixel(x, y);
            if ((color >>> 24 & 0xFF) <= 16) {
               continue;
            }

            double lum = ((color >> 16 & 0xFF) + (color >> 8 & 0xFF) + (color & 0xFF)) / 3.0;
            sum += lum;
            sumSq += lum * lum;
            visible++;
         }

         if ((double)visible < 0.5 * (double)length) {
            mean[i] = Double.NaN;
            std[i] = Double.NaN;
         } else {
            mean[i] = sum / (double)visible;
            double variance = sumSq / (double)visible - mean[i] * mean[i];
            std[i] = Math.sqrt(Math.max(0.0, variance));
         }
      }

      int best = -1;
      double bestMean = 0.0;

      for (int k = 7; k <= 13 && k < limit; k++) {
         // Only a clean, straight ring counts; a bright line broken up by artwork (e.g. a badge hanging on it) stays.
         if (Double.isNaN(mean[k]) || std[k] >= 45.0 || mean[k] < 60.0) {
            continue;
         }

         if (k > 0 && !Double.isNaN(mean[k - 1]) && mean[k] < mean[k - 1] + 5.0) {
            continue;
         }

         if (k + 1 < limit && !Double.isNaN(mean[k + 1]) && mean[k] < mean[k + 1] - 15.0) {
            continue;
         }

         if (mean[k] > bestMean) {
            bestMean = mean[k];
            best = k;
         }
      }

      return best < 0 ? 0 : best + 2;
   }

   /**
    * Glow cards (BastiGHG ZickZack v4, ...) keep a thin frame line near the top edge when the artwork
    * (chain, badge) touches it. Erase only that line where no artwork crosses it and return a cleaned texture.
    */
   static Identifier capeTexture(CosmeticCatalog.Entry entry) {
      String path = entry.texturePath();
      Identifier base = entry.texture();
      if (path == null || ExternalCosmetics.has(RESOURCE_ROOT + path) || AnimatedCapeTextures.catalogTextureId(path) != null || CatalogCapeAnimations.clip(path) != null) {
         return base;
      }

      Identifier cached = CLEAN_CAPE_IDS.get(path);
      if (cached != null) {
         return cached;
      }

      try (InputStream stream = ExternalCosmetics.openIfPresent(RESOURCE_ROOT + path)) {
         if (stream == null) {
            return base;
         }

         NativeImage image = NativeImage.read(stream);
         boolean glowChanged = eraseGlowCapeTop(image);
         boolean cornerChanged = eraseDarkCardCorners(image);
         if (!glowChanged && !cornerChanged) {
            image.close();
            return base;
         }

         Minecraft client = Minecraft.getInstance();
         if (client == null) {
            image.close();
            return base;
         }

         Identifier id = Identifier.fromNamespaceAndPath("octoclient", "dynamic/capes/clean/" + path.replaceAll("[^A-Za-z0-9/_.-]", "_"));
         DynamicTexture texture = new DynamicTexture(() -> "OctoClient clean cape " + path, image);
         client.getTextureManager().register(id, texture);
         CLEAN_CAPE_IDS.put(path, id);
         return id;
      } catch (IOException | RuntimeException failure) {
         return base;
      }
   }

   private static boolean eraseGlowCapeTop(NativeImage image) {
      int width = image.getWidth();
      int height = image.getHeight();
      if (width < 120 || height <= 0) {
         return false;
      }

      float aspect = (float)width / (float)height;
      if (aspect < 0.9F || aspect > 1.02F) {
         return false;
      }

      int cellW = width / 2;
      int cellH = Math.round((float)height * 0.73913044F);
      int maxX = Math.max(2, (int)(cellW * 0.30F));
      int maxY = Math.max(2, (int)(cellH * 0.30F));
      int l = detectFrameSide(image, 0, 0, cellW, cellH, 0, maxX);
      int r = detectFrameSide(image, 0, 0, cellW, cellH, 1, maxX);
      int t = detectFrameSide(image, 0, 0, cellW, cellH, 2, maxY);
      int b = detectFrameSide(image, 0, 0, cellW, cellH, 3, maxY);
      if (l < 1 || l > 2 || r < 1 || r > 2 || t < 1 || t > 2 || b < 1 || b > 2) {
         return false;
      }

      int innerTop = detectInnerFrame(image, 0, 0, cellW, cellH, 2);
      if (innerTop > 0) {
         return false;
      }

      int innerLeft = detectInnerFrame(image, 0, 0, cellW, cellH, 0);
      int left = innerLeft > 0 ? innerLeft : l + 1;
      int right = cellW - (r + 1);
      int ringRow = -1;
      double ringMean = 0.0;

      for (int k = 7; k <= 12; k++) {
         double sum = 0.0;
         int n = 0;

         for (int x = left; x < right; x++) {
            sum += luminance(image.getPixel(x, k));
            n++;
         }

         if (n > 0 && sum / (double)n > ringMean) {
            ringMean = sum / (double)n;
            ringRow = k;
         }
      }

      if (ringRow < 0 || ringMean < 55.0) {
         return false;
      }

      int from = Math.max(2, ringRow - 4);
      int to = ringRow + 2;
      int source = Math.max(1, ringRow - 7);
      int changed = 0;

      for (int x = left; x < right; x++) {
         boolean art = false;

         for (int y = 0; y < from - 1 && !art; y++) {
            if (luminance(image.getPixel(x, y)) > 90.0) {
               art = true;
            }
         }

         for (int y = to + 1; y <= to + 9 && !art; y++) {
            if (luminance(image.getPixel(x, y)) > 90.0) {
               art = true;
            }
         }

         if (art) {
            continue;
         }

         int fill = image.getPixel(x, source);

         for (int y = from; y <= to; y++) {
            image.setPixel(x, y, fill);
            changed++;
         }
      }

      return changed > 0;
   }

   /**
    * Store-card capes have rounded corners: after the straight frame lines are cropped away, the dark matte of the
    * card corner stays inside the cape rectangle. Cut such small dark corner blobs to transparent so the cape gets
    * clean rounded corners. Dark areas that reach far into the picture are artwork and stay untouched.
    */
   private static boolean eraseDarkCardCorners(NativeImage image) {
      int width = image.getWidth();
      int height = image.getHeight();
      if (width < 16 || height < 16) {
         return false;
      }

      float aspect = (float)width / (float)height;
      int cellW = aspect >= 0.9F && aspect <= 1.02F ? width / 2 : width;
      int cellH = aspect >= 0.9F && aspect <= 1.02F ? Math.round((float)height * 0.73913044F) : height;
      int[] rect = trimStoreFrame(image, 0, 0, cellW, cellH);
      int left = rect[0];
      int top = rect[1];
      int right = rect[2];
      int bottom = rect[3];
      if (right - left < 8 || bottom - top < 8) {
         return false;
      }

      boolean changed = false;
      changed |= eraseCornerBlob(image, left, top, 1, 1, left, top, right, bottom);
      changed |= eraseCornerBlob(image, right - 1, top, -1, 1, left, top, right, bottom);
      changed |= eraseCornerBlob(image, left, bottom - 1, 1, -1, left, top, right, bottom);
      changed |= eraseCornerBlob(image, right - 1, bottom - 1, -1, -1, left, top, right, bottom);
      return changed;
   }

   private static boolean eraseCornerBlob(NativeImage image, int startX, int startY, int dx, int dy, int left, int top, int right, int bottom) {
      int w = right - left;
      int h = bottom - top;
      boolean[] seen = new boolean[w * h];
      java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
      java.util.ArrayList<int[]> blob = new java.util.ArrayList<>();
      if (!isDarkCardPixel(image, startX, startY)) {
         return false;
      }

      seen[(startY - top) * w + (startX - left)] = true;
      queue.add(new int[]{startX, startY});
      int limit = 900;
      int reach = 26;

      while (!queue.isEmpty()) {
         int[] point = queue.poll();
         int x = point[0];
         int y = point[1];
         if (blob.size() >= limit || (x - startX) * dx > reach || (y - startY) * dy > reach) {
            return false;
         }

         blob.add(point);
         int[][] steps = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

         for (int[] step : steps) {
            int nx = x + step[0];
            int ny = y + step[1];
            if (nx < left || nx >= right || ny < top || ny >= bottom) {
               continue;
            }

            int index = (ny - top) * w + (nx - left);
            if (!seen[index] && isDarkCardPixel(image, nx, ny)) {
               seen[index] = true;
               queue.add(new int[]{nx, ny});
            }
         }
      }

      if (blob.size() < 6) {
         return false;
      }

      for (int[] point : blob) {
         image.setPixel(point[0], point[1], image.getPixel(point[0], point[1]) & 0x00FFFFFF);
      }

      return true;
   }

   private static boolean isDarkCardPixel(NativeImage image, int x, int y) {
      int color = image.getPixel(x, y);
      if ((color >>> 24 & 0xFF) <= 16) {
         return false;
      }

      return luminance(color) < 42.0;
   }

   private static double luminance(int color) {
      return ((color >> 16 & 0xFF) + (color >> 8 & 0xFF) + (color & 0xFF)) / 3.0;
   }

   private static boolean frameLineCandidate(double[] mean, double[] std, int index) {
      return !Double.isNaN(mean[index]) && std[index] < 55.0 && mean[index] >= 25.0;
   }

   private static double frameBandMean(double[] mean, int from, int to) {
      double sum = 0.0;

      for (int i = from; i <= to; i++) {
         sum += mean[i];
      }

      return sum / (double)(to - from + 1);
   }

   private static int[] artworkRect(NativeImage image, int x0, int y0, int w, int h) {
      int left = x0;
      int right = x0 + w;
      int top = y0;
      int bottom = y0 + h;
      if (w >= 8 && h >= 8) {
         int frame = image.getPixel(x0, y0);
         int minWidth = Math.max(4, w / 2);
         int minHeight = Math.max(4, h / 2);
         boolean peeled = true;

         while (peeled) {
            peeled = false;
            if (right - left > minWidth && lineIsFrame(image, left, top, bottom, frame, true)) {
               left++;
               peeled = true;
            }

            if (right - left > minWidth && lineIsFrame(image, right - 1, top, bottom, frame, true)) {
               right--;
               peeled = true;
            }

            if (bottom - top > minHeight && lineIsFrame(image, top, left, right, frame, false)) {
               top++;
               peeled = true;
            }

            if (bottom - top > minHeight && lineIsFrame(image, bottom - 1, left, right, frame, false)) {
               bottom--;
               peeled = true;
            }
         }

         return new int[]{left, top, right, bottom};
      } else {
         return new int[]{x0, y0, right, bottom};
      }
   }

   private static int[] trimStoreMatte(NativeImage image, int[] rect) {
      int left = rect[0];
      int top = rect[1];
      int right = rect[2];
      int bottom = rect[3];
      int width = right - left;
      int height = bottom - top;
      if (width >= 16 && height >= 16) {
         int maxX = Math.max(3, Math.round((float)width * 0.2F));
         int maxY = Math.max(3, Math.round((float)height * 0.2F));
         int topLine = firstThinWhiteRow(image, left, right, top, top + maxY - 1, false);
         int leftLine = firstThinWhiteRow(image, top, bottom, left, left + maxX - 1, true);
         int rightLine = firstThinWhiteRow(image, top, bottom, right - 1, right - maxX, true);
         if (topLine >= 0 && leftLine >= 0 && rightLine >= 0) {
            int bottomLine = firstThinWhiteRow(image, left, right, bottom - 1, bottom - maxY, false);
            int newLeft = leftLine + 1;
            int newTop = topLine + 1;
            int newRight = rightLine;
            int newBottom = bottomLine >= 0 ? bottomLine : bottom - 1;
            if (!((float)(rightLine - newLeft) < (float)width * 0.55F) && !((float)(newBottom - newTop) < (float)height * 0.55F)) {
               int total = (rightLine - newLeft) * (newBottom - newTop);
               int white = 0;

               for (int y = newTop; y < newBottom; y++) {
                  for (int x = newLeft; x < newRight; x++) {
                     if (nearWhite(image.getPixel(x, y))) {
                        white++;
                     }
                  }
               }

               return total != 0 && !((float)white > (float)total * 0.45F) ? new int[]{newLeft, newTop, newRight, newBottom} : rect;
            } else {
               return rect;
            }
         } else {
            return rect;
         }
      } else {
         return rect;
      }
   }

   private static int firstThinWhiteRow(NativeImage image, int from, int to, int start, int end, boolean column) {
      int step = end >= start ? 1 : -1;

      int line;
      for (line = start; !lineIsWhite(image, from, to, line, column); line += step) {
         if (line == end) {
            return -1;
         }
      }

      int runEnd = line;

      while (runEnd != end && lineIsWhite(image, from, to, runEnd + step, column)) {
         runEnd += step;
      }

      return Math.abs(runEnd - line) + 1 <= 3 ? runEnd : -1;
   }

   private static boolean lineIsWhite(NativeImage image, int from, int to, int fixed, boolean column) {
      int total = to - from;
      if (total <= 0) {
         return false;
      } else {
         double required = column ? 0.55 : 0.8;
         int samples = 0;
         int matching = 0;
         int step = Math.max(1, total / 96);

         for (int i = from; i < to; i += step) {
            int color = column ? image.getPixel(fixed, i) : image.getPixel(i, fixed);
            samples++;
            if (nearWhite(color)) {
               matching++;
            }
         }

         return samples > 0 && (double)matching >= required * (double)samples;
      }
   }

   private static boolean nearWhite(int color) {
      return (color >> 16 & 0xFF) >= 200 && (color >> 8 & 0xFF) >= 200 && (color & 0xFF) >= 200;
   }

   private static boolean lineIsFrame(NativeImage image, int fixed, int from, int to, int frame, boolean column) {
      int samples = Math.min(48, to - from);
      if (samples <= 0) {
         return false;
      } else {
         int step = Math.max(1, (to - from) / samples);
         int matching = 0;
         int total = 0;

         for (int i = from; i < to; i += step) {
            int color = column ? image.getPixel(fixed, i) : image.getPixel(i, fixed);
            total++;
            if (color == 0 || sameColor(color, frame)) {
               matching++;
            }
         }

         return total > 0 && matching * 10 >= total * 9;
      }
   }

   private static boolean sameColor(int a, int b) {
      if (a == b) {
         return true;
      } else {
         for (int shift = 0; shift < 32; shift += 8) {
            if (Math.abs((a >> shift & 0xFF) - (b >> shift & 0xFF)) > 6) {
               return false;
            }
         }

         return true;
      }
   }

   private static boolean hasPngSignature(byte[] header) {
      for (int i = 0; i < PNG_SIGNATURE.length; i++) {
         if (header[i] != PNG_SIGNATURE[i]) {
            return false;
         }
      }

      return true;
   }

   private static void renderFallback(
      CosmeticCatalog.Entry entry, PlayerModel model, PoseStack pose, SubmitNodeCollector collector, int light, Identifier texture, AvatarRenderState state
   ) {
      String type = entry.type();
      if (type.equals("AURA")) {
         renderCatalogAura(entry, pose, collector, light, state);
      } else if (type.equals("WINGS")) {
         float seconds = state.ageInTicks / 20.0F;
         float yaw = (float)Math.toRadians(40.0) + wingInnerYaw(seconds) + wingOuterYaw(seconds);
         pose.pushPose();
         model.body.translateAndRotate(pose);
         pose.translate(0.0F, 0.09375F, 0.0F);
         swingPlane(pose, collector, light, texture, -0.8F, -0.5F, -0.08F, 0.12F, 0.12F, yaw, -0.08F);
         swingPlane(pose, collector, light, texture, 0.08F, -0.5F, 0.8F, 0.12F, 0.12F, -yaw, 0.08F);
         pose.popPose();
      } else {
         pose.pushPose();
         if (!type.equals("INSIDER_NAMETAG_ICON")
            && !type.equals("BLC_NAMETAG_ICON")
            && !type.equals("INSIDER_NAMETAG_BORDER")
            && !type.equals("SPRAY")
            && !type.equals("PROJECTILE")
            && !type.equals("AURA")
            && !type.equals("PLAYER_PET")) {
            attachment(type, model).translateAndRotate(pose);
         } else {
            model.head.translateAndRotate(pose);
            pose.translate(0.0F, -0.78F, -0.05F);
         }

         drawPlane(pose, collector, light, texture, -0.2F, -0.2F, 0.2F, 0.2F, -0.28F);
         pose.popPose();
      }
   }

   private static void renderCatalogAura(
      CosmeticCatalog.Entry entry, PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state
   ) {
      float time = state.ageInTicks / 20.0F;
      boolean money = entry.name() != null && entry.name().toLowerCase(Locale.ROOT).contains("money");
      pose.pushPose();
      if (money) {
         int drops = 14;
         collector.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(WHITE_TEXTURE), (p, vc) -> {
            for (int i = 0; i < drops; i++) {
               float angle = (float)i * ((float)Math.PI * 2.0F / (float)drops) + time * 0.25F;
               float radius = 0.40F + (float)(i % 3) * 0.11F;
               float y = ((float)i / (float)drops * 1.8F + time * 1.15F) % 1.8F - 0.35F;
               float half = 0.055F + (float)(i % 2) * 0.02F;
               float cx = (float)Math.cos((double)angle) * radius;
               float cz = (float)Math.sin((double)angle) * radius;
               float tx = -(float)Math.sin((double)angle);
               float tz = (float)Math.cos((double)angle);
               int r = i % 2 == 0 ? 255 : 90;
               int g = i % 2 == 0 ? 205 : 225;
               int b = i % 2 == 0 ? 55 : 125;
               auraVertex(vc, p, light, cx - tx * half, y - half, cz - tz * half, r, g, b, 235, 0.0F, 0.0F, 0.0F);
               auraVertex(vc, p, light, cx + tx * half, y - half, cz + tz * half, r, g, b, 235, 0.0F, 0.0F, 0.0F);
               auraVertex(vc, p, light, cx + tx * half, y + half, cz + tz * half, r, g, b, 235, 0.0F, 0.0F, 0.0F);
               auraVertex(vc, p, light, cx - tx * half, y + half, cz - tz * half, r, g, b, 235, 0.0F, 0.0F, 0.0F);
               auraVertex(vc, p, light, cx - tx * half, y + half, cz - tz * half, r, g, b, 235, 0.0F, 0.0F, 0.0F);
               auraVertex(vc, p, light, cx + tx * half, y + half, cz + tz * half, r, g, b, 235, 0.0F, 0.0F, 0.0F);
               auraVertex(vc, p, light, cx + tx * half, y - half, cz + tz * half, r, g, b, 235, 0.0F, 0.0F, 0.0F);
               auraVertex(vc, p, light, cx - tx * half, y - half, cz - tz * half, r, g, b, 235, 0.0F, 0.0F, 0.0F);
            }
         });
      } else {
         int strips = 24;
         float spin = time * 1.6F;
         float radius = 0.54F;
         float yTop = -0.34F;
         float yBottom = 1.32F;
         collector.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(WHITE_TEXTURE), (p, vc) -> {
            for (int i = 0; i < strips; i++) {
               double a0 = (double)spin + (double)i * ((Math.PI * 2) / (double)strips);
               double a1 = (double)spin + (double)(i + 1) * ((Math.PI * 2) / (double)strips);
               float wobble = 1.0F + 0.06F * (float)Math.sin((double)i * 1.7 + time * 2.1);
               float r0 = radius * wobble;
               float x0 = (float)Math.cos(a0) * r0;
               float z0 = (float)Math.sin(a0) * r0;
               float x1 = (float)Math.cos(a1) * r0;
               float z1 = (float)Math.sin(a1) * r0;
               float nx = x0 + x1;
               float nz = z0 + z1;
               float len = Math.max(1.0E-5F, (float)Math.sqrt((double)(nx * nx + nz * nz)));
               nx /= len;
               nz /= len;
               int r = 255;
               int g = 105 + (i % 3) * 35;
               int b = 35;
               auraVertex(vc, p, light, x0, yTop, z0, r, g, b, 14, nx, 0.0F, nz);
               auraVertex(vc, p, light, x1, yTop, z1, r, g, b, 14, nx, 0.0F, nz);
               auraVertex(vc, p, light, x1, yBottom, z1, r, g, b, 150, nx, 0.0F, nz);
               auraVertex(vc, p, light, x0, yBottom, z0, r, g, b, 150, nx, 0.0F, nz);
               auraVertex(vc, p, light, x0, yBottom, z0, r, g, b, 150, -nx, 0.0F, -nz);
               auraVertex(vc, p, light, x1, yBottom, z1, r, g, b, 150, -nx, 0.0F, -nz);
               auraVertex(vc, p, light, x1, yTop, z1, r, g, b, 14, -nx, 0.0F, -nz);
               auraVertex(vc, p, light, x0, yTop, z0, r, g, b, 14, -nx, 0.0F, -nz);
            }
         });
      }
      pose.popPose();
   }

   private static void auraVertex(
      VertexConsumer vc, Pose pose, int light, float x, float y, float z, int r, int g, int b, int a, float nx, float ny, float nz
   ) {
      vc.addVertex(pose, x, y, z)
         .setColor(r, g, b, a)
         .setUv(0.5F, 0.5F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(light)
         .setNormal(pose, nx, ny, nz);
   }

   private static void swingPlane(
      PoseStack pose, SubmitNodeCollector collector, int light, Identifier texture, float x0, float y0, float x1, float y1, float z, float angle, float rootX
   ) {
      pose.pushPose();
      pose.translate(rootX, (y0 + y1) / 2.0F, z);
      pose.mulPose(new Quaternionf().rotateY(angle));
      pose.translate(-rootX, -(y0 + y1) / 2.0F, -z);
      drawPlane(pose, collector, light, texture, x0, y0, x1, y1, z);
      pose.popPose();
   }

   private static void drawPlane(PoseStack pose, SubmitNodeCollector collector, int light, Identifier texture, float x0, float y0, float x1, float y1, float z) {
      CatalogCosmeticRenderer.Vertex topLeft = new CatalogCosmeticRenderer.Vertex(new Vector3f(x0, y0, z), 0.0F, 1.0F);
      CatalogCosmeticRenderer.Vertex topRight = new CatalogCosmeticRenderer.Vertex(new Vector3f(x1, y0, z), 1.0F, 1.0F);
      CatalogCosmeticRenderer.Vertex bottomRight = new CatalogCosmeticRenderer.Vertex(new Vector3f(x1, y1, z), 1.0F, 0.0F);
      CatalogCosmeticRenderer.Vertex bottomLeft = new CatalogCosmeticRenderer.Vertex(new Vector3f(x0, y1, z), 0.0F, 0.0F);
      collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture), (matrix, consumer) -> {
         Vector3f normal = new Vector3f(0.0F, 0.0F, 1.0F);
         vertex(consumer, matrix, light, topLeft, normal, false);
         vertex(consumer, matrix, light, topRight, normal, false);
         vertex(consumer, matrix, light, bottomRight, normal, false);
         vertex(consumer, matrix, light, bottomLeft, normal, false);
         Vector3f backNormal = new Vector3f(0.0F, 0.0F, -1.0F);
         vertex(consumer, matrix, light, bottomLeft, backNormal, false);
         vertex(consumer, matrix, light, bottomRight, backNormal, false);
         vertex(consumer, matrix, light, topRight, backNormal, false);
         vertex(consumer, matrix, light, topLeft, backNormal, false);
      });
   }

   private static CatalogCosmeticRenderer.Mesh meshFor(CosmeticCatalog.Entry entry) {
      if (entry.modelPaths().isEmpty()) {
         return null;
      } else {
         String key = entry.modelPaths()
            + "|"
            + entry.animationPaths()
            + "|"
            + entry.scale()
            + "|"
            + entry.flipUVs()
            + (entry.type().equals("BANDANA") ? "|bandana" : "");
         CatalogCosmeticRenderer.Mesh cached = MESHES.get(key);
         if (cached != null) {
            return cached;
         } else {
            List<CatalogCosmeticRenderer.Triangle> objTriangles = new ArrayList<>();
            List<CatalogCosmeticRenderer.Md5Model> md5Models = new ArrayList<>();
            CatalogCosmeticRenderer.Md5Animation animation = null;

            try {
               for (String resource : entry.modelPaths()) {
                  try (InputStream stream = ExternalCosmetics.open("/assets/octoclient/textures/cosmetics/" + resource)) {
                     if (stream == null) {
                        throw new IOException("Missing model resource /assets/octoclient/textures/cosmetics/" + resource);
                     }

                     String lower = resource.toLowerCase(Locale.ROOT);
                     if (lower.endsWith(".md5mesh")) {
                        md5Models.add(parseMd5Model(stream));
                     } else {
                        if (!lower.endsWith(".obj")) {
                           throw new IllegalArgumentException("Unsupported model format: " + resource);
                        }

                        objTriangles.addAll(parseObj(stream));
                     }
                  }
               }

               if (!entry.animationPaths().isEmpty()) {
                  String resource = entry.animationPaths().getFirst();

                  try (InputStream stream = ExternalCosmetics.open("/assets/octoclient/textures/cosmetics/" + resource)) {
                     if (stream == null) {
                        throw new IOException("Missing animation resource /assets/octoclient/textures/cosmetics/" + resource);
                     }

                     animation = parseMd5Animation(stream);
                  }
               }
            } catch (IllegalArgumentException | IOException var15) {
               warn(entry, var15);
               return null;
            }

            CatalogCosmeticRenderer.Mesh loaded;
            if (!md5Models.isEmpty()) {
               List<CatalogCosmeticRenderer.Triangle> frameZero = poseMd5Models(md5Models, animation, 0);
               loaded = new CatalogCosmeticRenderer.Mesh(
                  md5Models, animation, List.copyOf(frameZero), CatalogCosmeticRenderer.Bounds.of(frameZero), CatalogCosmeticRenderer.CapePivot.of(frameZero)
               );
            } else {
               if (objTriangles.isEmpty()) {
                  warn(entry, new IllegalArgumentException("Model contains no triangles"));
                  return null;
               }

               if (entry.type().equals("BANDANA")) {
                  objTriangles = inflateBandanaBand(objTriangles);
               }

               loaded = new CatalogCosmeticRenderer.Mesh(List.of(), null, List.copyOf(objTriangles), CatalogCosmeticRenderer.Bounds.of(objTriangles), null);
            }

            MESHES.put(key, loaded);
            return loaded;
         }
      }
   }

   static float[] previewTriangles(CosmeticCatalog.Entry entry) {
      CatalogCosmeticRenderer.Mesh mesh = meshFor(entry);
      if (mesh == null) {
         return null;
      } else {
         boolean md5 = mesh.md5();
         boolean pet = entry.type().equals("PET") || entry.type().equals("PLAYER_PET");
         List<CatalogCosmeticRenderer.Triangle> triangles = pet ? petRestTriangles(mesh, 0) : (md5 ? mesh.frame(0) : mesh.frameZero());
         float[] flat = new float[triangles.size() * 15];
         int index = 0;

         for (CatalogCosmeticRenderer.Triangle triangle : triangles) {
            for (CatalogCosmeticRenderer.Vertex vertex : List.of(triangle.first(), triangle.second(), triangle.third())) {
               Vector3f petPoint = pet ? PetRotation.apply(PetRotation.catalog(entry.id()), vertex.x(), vertex.y(), vertex.z()) : null;
               flat[index++] = petPoint != null ? petPoint.x() : vertex.x();
               flat[index++] = petPoint != null ? -petPoint.y() : (md5 ? vertex.z() : vertex.y());
               flat[index++] = petPoint != null ? petPoint.z() : (md5 ? vertex.y() : vertex.z());
               flat[index++] = vertex.u();
               flat[index++] = vertex.v();
            }
         }

         return flat;
      }
   }

   private static List<CatalogCosmeticRenderer.Triangle> inflateBandanaBand(List<CatalogCosmeticRenderer.Triangle> triangles) {
      float radius = 0.0F;

      for (CatalogCosmeticRenderer.Triangle triangle : triangles) {
         for (CatalogCosmeticRenderer.Vertex vertex : List.of(triangle.first(), triangle.second(), triangle.third())) {
            if (vertex.y() > BANDANA_BAND_MIN_Y) {
               radius = Math.max(radius, Math.max(Math.abs(vertex.x()), Math.abs(vertex.z())));
            }
         }
      }

      if (!(radius <= 0.0F) && !(radius >= BANDANA_BAND_RADIUS)) {
         float factor = BANDANA_BAND_RADIUS / radius;
         List<CatalogCosmeticRenderer.Triangle> result = new ArrayList<>(triangles.size());

         for (CatalogCosmeticRenderer.Triangle triangle : triangles) {
            result.add(
               new CatalogCosmeticRenderer.Triangle(
                  scaleHorizontal(triangle.first(), factor), scaleHorizontal(triangle.second(), factor), scaleHorizontal(triangle.third(), factor)
               )
            );
         }

         return result;
      } else {
         return triangles;
      }
   }

   private static CatalogCosmeticRenderer.Vertex scaleHorizontal(CatalogCosmeticRenderer.Vertex vertex, float factor) {
      return new CatalogCosmeticRenderer.Vertex(new Vector3f(vertex.x() * factor, vertex.y(), vertex.z() * factor), vertex.u(), vertex.v());
   }

   private static List<CatalogCosmeticRenderer.Triangle> poseMd5Models(
      List<CatalogCosmeticRenderer.Md5Model> models, CatalogCosmeticRenderer.Md5Animation animation, int frame
   ) {
      List<CatalogCosmeticRenderer.Triangle> result = new ArrayList<>();

      for (CatalogCosmeticRenderer.Md5Model model : models) {
         List<CatalogCosmeticRenderer.Joint> joints = animation == null ? model.bindJoints() : poseJoints(animation, frame);
         result.addAll(poseTriangles(model, joints));
      }

      return result;
   }

   private static int animationFrame(CatalogCosmeticRenderer.Mesh mesh, float frameTime) {
      return (int)Math.floor((double)animationPosition(mesh, frameTime));
   }

   private static float animationPosition(CatalogCosmeticRenderer.Mesh mesh, float frameTime) {
      int frameCount = mesh.animation().frames().size();
      float position = frameTime % (float)frameCount;
      if (position < 0.0F) {
         position += (float)frameCount;
      }

      return position;
   }

   private static List<CatalogCosmeticRenderer.Triangle> parseObj(InputStream stream) throws IOException {
      List<Vector3f> positions = new ArrayList<>();
      List<CatalogCosmeticRenderer.Uv> uvs = new ArrayList<>();
      List<CatalogCosmeticRenderer.Triangle> triangles = new ArrayList<>();

      String line;
      try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
         while ((line = reader.readLine()) != null) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
               String[] parts = trimmed.split("\\s+");
               String var8 = parts[0];
               switch (var8) {
                  case "v":
                     if (parts.length >= 4) {
                        positions.add(new Vector3f(parseFloat(parts[1]), parseFloat(parts[2]), parseFloat(parts[3])));
                     }
                     break;
                  case "vt":
                     if (parts.length >= 3) {
                        uvs.add(new CatalogCosmeticRenderer.Uv(parseFloat(parts[1]), parseFloat(parts[2])));
                     }
                     break;
                  case "f":
                     if (parts.length >= 4) {
                        CatalogCosmeticRenderer.Vertex first = objVertex(parts[1], positions, uvs);
                        CatalogCosmeticRenderer.Vertex previous = objVertex(parts[2], positions, uvs);

                        for (int i = 3; i < parts.length; i++) {
                           CatalogCosmeticRenderer.Vertex current = objVertex(parts[i], positions, uvs);
                           triangles.add(new CatalogCosmeticRenderer.Triangle(first, previous, current));
                           previous = current;
                        }
                     }
               }
            }
         }
      }

      return triangles;
   }

   private static CatalogCosmeticRenderer.Vertex objVertex(String reference, List<Vector3f> positions, List<CatalogCosmeticRenderer.Uv> uvs) {
      String[] parts = reference.split("/", -1);
      Vector3f position = positions.get(resolveIndex(parts[0], positions.size()));
      CatalogCosmeticRenderer.Uv uv = parts.length > 1 && !parts[1].isEmpty()
         ? uvs.get(resolveIndex(parts[1], uvs.size()))
         : new CatalogCosmeticRenderer.Uv(0.5F, 0.5F);
      return new CatalogCosmeticRenderer.Vertex(new Vector3f(position), uv.u(), uv.v());
   }

   private static int resolveIndex(String raw, int size) {
      int index = Integer.parseInt(raw);
      int resolved = index > 0 ? index - 1 : size + index;
      if (resolved >= 0 && resolved < size) {
         return resolved;
      } else {
         throw new IllegalArgumentException("OBJ index is outside its vertex array");
      }
   }

   private static CatalogCosmeticRenderer.Md5Model parseMd5Model(InputStream stream) throws IOException {
      String text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
      List<CatalogCosmeticRenderer.Joint> bindJoints = parseMd5Joints(text);
      List<CatalogCosmeticRenderer.Md5MeshPart> parts = new ArrayList<>();
      Matcher meshMatcher = MESH_BLOCK.matcher(text);

      while (meshMatcher.find()) {
         String block = meshMatcher.group(1);
         int vertexCount = count(block, "numverts");
         int weightCount = count(block, "numweights");
         CatalogCosmeticRenderer.VertexDefinition[] definitions = new CatalogCosmeticRenderer.VertexDefinition[vertexCount];
         CatalogCosmeticRenderer.Weight[] weights = new CatalogCosmeticRenderer.Weight[weightCount];
         List<int[]> indices = new ArrayList<>();

         for (String line : block.split("\\R")) {
            Matcher vert = VERT_LINE.matcher(line.trim());
            Matcher tri = TRI_LINE.matcher(line.trim());
            Matcher weight = WEIGHT_LINE.matcher(line.trim());
            if (vert.matches()) {
               definitions[Integer.parseInt(vert.group(1))] = new CatalogCosmeticRenderer.VertexDefinition(
                  parseFloat(vert.group(2)), parseFloat(vert.group(3)), Integer.parseInt(vert.group(4)), Integer.parseInt(vert.group(5))
               );
            } else if (tri.matches()) {
               indices.add(new int[]{Integer.parseInt(tri.group(1)), Integer.parseInt(tri.group(2)), Integer.parseInt(tri.group(3))});
            } else if (weight.matches()) {
               weights[Integer.parseInt(weight.group(1))] = new CatalogCosmeticRenderer.Weight(
                  Integer.parseInt(weight.group(2)),
                  parseFloat(weight.group(3)),
                  new Vector3f(parseFloat(weight.group(4)), parseFloat(weight.group(5)), parseFloat(weight.group(6)))
               );
            }
         }

         List<CatalogCosmeticRenderer.Md5Vertex> vertices = new ArrayList<>(vertexCount);

         for (int i = 0; i < vertexCount; i++) {
            CatalogCosmeticRenderer.VertexDefinition definition = definitions[i];
            if (definition == null) {
               throw new IllegalArgumentException("MD5 mesh has a missing vertex");
            }

            List<CatalogCosmeticRenderer.Weight> vertexWeights = new ArrayList<>(definition.weightCount());

            for (int w = 0; w < definition.weightCount(); w++) {
               CatalogCosmeticRenderer.Weight weight = weights[definition.firstWeight() + w];
               if (weight == null || weight.joint() < 0 || weight.joint() >= bindJoints.size()) {
                  throw new IllegalArgumentException("MD5 mesh has an invalid vertex weight");
               }

               vertexWeights.add(weight);
            }

            vertices.add(new CatalogCosmeticRenderer.Md5Vertex(definition.u(), definition.v(), List.copyOf(vertexWeights)));
         }

         parts.add(new CatalogCosmeticRenderer.Md5MeshPart(List.copyOf(vertices), List.copyOf(indices)));
      }

      if (parts.isEmpty()) {
         throw new IllegalArgumentException("MD5 mesh has no meshes");
      } else {
         return new CatalogCosmeticRenderer.Md5Model(List.copyOf(bindJoints), List.copyOf(parts));
      }
   }

   private static List<CatalogCosmeticRenderer.Joint> parseMd5Joints(String text) {
      Matcher jointsMatcher = JOINTS_BLOCK.matcher(text);
      if (!jointsMatcher.find()) {
         throw new IllegalArgumentException("MD5 mesh has no joints block");
      } else {
         List<CatalogCosmeticRenderer.Joint> joints = new ArrayList<>();
         Matcher jointMatcher = JOINT_LINE.matcher(jointsMatcher.group(1));

         while (jointMatcher.find()) {
            int parent = Integer.parseInt(jointMatcher.group(2));
            Vector3f position = new Vector3f(parseFloat(jointMatcher.group(3)), parseFloat(jointMatcher.group(4)), parseFloat(jointMatcher.group(5)));
            float x = parseFloat(jointMatcher.group(6));
            float y = parseFloat(jointMatcher.group(7));
            float z = parseFloat(jointMatcher.group(8));
            float w = -((float)Math.sqrt((double)Math.max(0.0F, 1.0F - x * x - y * y - z * z)));
            Quaternionf rotation = new Quaternionf(x, y, z, w).normalize();
            if (parent >= 0) {
               if (parent >= joints.size()) {
                  throw new IllegalArgumentException("MD5 joint parent is out of order");
               }

               CatalogCosmeticRenderer.Joint parentJoint = joints.get(parent);
               position.rotate(parentJoint.rotation()).add(parentJoint.position());
               rotation = new Quaternionf(parentJoint.rotation()).mul(rotation).normalize();
            }

            joints.add(new CatalogCosmeticRenderer.Joint(position, rotation));
         }

         if (joints.isEmpty()) {
            throw new IllegalArgumentException("MD5 mesh has no joints");
         } else {
            return joints;
         }
      }
   }

   private static CatalogCosmeticRenderer.Md5Animation parseMd5Animation(InputStream stream) throws IOException {
      String text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
      Matcher hierarchyMatcher = HIERARCHY_BLOCK.matcher(text);
      if (!hierarchyMatcher.find()) {
         throw new IllegalArgumentException("MD5 animation has no hierarchy block");
      } else {
         List<CatalogCosmeticRenderer.AnimJoint> hierarchy = new ArrayList<>();
         Matcher lineMatcher = HIERARCHY_LINE.matcher(hierarchyMatcher.group(1));

         while (lineMatcher.find()) {
            hierarchy.add(
               new CatalogCosmeticRenderer.AnimJoint(
                  Integer.parseInt(lineMatcher.group(2)), Integer.parseInt(lineMatcher.group(3)), Integer.parseInt(lineMatcher.group(4))
               )
            );
         }

         Matcher baseMatcher = BASEFRAME_BLOCK.matcher(text);
         if (!baseMatcher.find()) {
            throw new IllegalArgumentException("MD5 animation has no baseframe block");
         } else {
            List<CatalogCosmeticRenderer.BaseJoint> baseFrame = new ArrayList<>();
            Matcher baseLine = BASEFRAME_LINE.matcher(baseMatcher.group(1));

            while (baseLine.find()) {
               baseFrame.add(
                  new CatalogCosmeticRenderer.BaseJoint(
                     new Vector3f(parseFloat(baseLine.group(1)), parseFloat(baseLine.group(2)), parseFloat(baseLine.group(3))),
                     parseFloat(baseLine.group(4)),
                     parseFloat(baseLine.group(5)),
                     parseFloat(baseLine.group(6))
                  )
               );
            }

            if (!hierarchy.isEmpty() && baseFrame.size() == hierarchy.size()) {
               List<float[]> frames = new ArrayList<>();
               Matcher frameMatcher = FRAME_BLOCK.matcher(text);

               while (frameMatcher.find()) {
                  String[] values = frameMatcher.group(1).trim().split("\\s+");
                  float[] frame = new float[values.length];

                  for (int i = 0; i < values.length; i++) {
                     frame[i] = parseFloat(values[i]);
                  }

                  frames.add(frame);
               }

               if (frames.isEmpty()) {
                  throw new IllegalArgumentException("MD5 animation has no frames");
               } else {
                  int frameCount = frames.size();
                  Matcher numFrames = NUM_FRAMES.matcher(text);
                  if (numFrames.find()) {
                     int declared = Integer.parseInt(numFrames.group(1));
                     if (declared > 0 && declared <= frames.size()) {
                        frames = frames.subList(0, declared);
                        frameCount = declared;
                     }
                  }

                  int frameRate = 24;
                  Matcher rateMatcher = FRAME_RATE.matcher(text);
                  if (rateMatcher.find()) {
                     frameRate = Math.max(1, Integer.parseInt(rateMatcher.group(1)));
                  }

                  return new CatalogCosmeticRenderer.Md5Animation(List.copyOf(hierarchy), List.copyOf(baseFrame), List.copyOf(frames), frameCount, frameRate);
               }
            } else {
               throw new IllegalArgumentException("MD5 animation hierarchy does not match its baseframe");
            }
         }
      }
   }

   private static List<CatalogCosmeticRenderer.Joint> poseJoints(CatalogCosmeticRenderer.Md5Animation animation, int frameIndex) {
      int frameCount = animation.frameCount();
      int index = (frameIndex % frameCount + frameCount) % frameCount;
      float[] values = animation.frames().get(index);
      List<CatalogCosmeticRenderer.Joint> joints = new ArrayList<>(animation.hierarchy().size());

      for (int i = 0; i < animation.hierarchy().size(); i++) {
         CatalogCosmeticRenderer.AnimJoint hierarchy = animation.hierarchy().get(i);
         CatalogCosmeticRenderer.BaseJoint base = animation.baseFrame().get(i);
         float px = base.position().x;
         float py = base.position().y;
         float pz = base.position().z;
         float qx = base.qx();
         float qy = base.qy();
         float qz = base.qz();
         int component = hierarchy.start();
         if ((hierarchy.flags() & 1) != 0) {
            px = component(values, component++);
         }

         if ((hierarchy.flags() & 2) != 0) {
            py = component(values, component++);
         }

         if ((hierarchy.flags() & 4) != 0) {
            pz = component(values, component++);
         }

         if ((hierarchy.flags() & 8) != 0) {
            qx = component(values, component++);
         }

         if ((hierarchy.flags() & 16) != 0) {
            qy = component(values, component++);
         }

         if ((hierarchy.flags() & 32) != 0) {
            qz = component(values, component++);
         }

         float qw = -((float)Math.sqrt((double)Math.max(0.0F, 1.0F - qx * qx - qy * qy - qz * qz)));
         Quaternionf rotation = new Quaternionf(qx, qy, qz, qw).normalize();
         Vector3f position = new Vector3f(px, py, pz);
         if (hierarchy.parent() >= 0) {
            if (hierarchy.parent() >= joints.size()) {
               throw new IllegalArgumentException("MD5 animation hierarchy is out of order");
            }

            CatalogCosmeticRenderer.Joint parent = joints.get(hierarchy.parent());
            position.rotate(parent.rotation()).add(parent.position());
            rotation = new Quaternionf(parent.rotation()).mul(rotation).normalize();
         }

         joints.add(new CatalogCosmeticRenderer.Joint(position, rotation));
      }

      return joints;
   }

   private static float component(float[] values, int index) {
      if (index >= 0 && index < values.length) {
         return values[index];
      } else {
         throw new IllegalArgumentException("MD5 animation frame is too short");
      }
   }

   private static List<CatalogCosmeticRenderer.Triangle> poseTriangles(CatalogCosmeticRenderer.Md5Model model, List<CatalogCosmeticRenderer.Joint> joints) {
      return poseTriangles(model, joints, true);
   }

   private static List<CatalogCosmeticRenderer.Triangle> poseTriangles(
      CatalogCosmeticRenderer.Md5Model model, List<CatalogCosmeticRenderer.Joint> joints, boolean jointTranslation
   ) {
      List<CatalogCosmeticRenderer.Triangle> result = new ArrayList<>();

      for (CatalogCosmeticRenderer.Md5MeshPart part : model.parts()) {
         CatalogCosmeticRenderer.Vertex[] vertices = new CatalogCosmeticRenderer.Vertex[part.vertices().size()];

         for (int i = 0; i < vertices.length; i++) {
            CatalogCosmeticRenderer.Md5Vertex vertex = part.vertices().get(i);
            Vector3f position = new Vector3f();

            for (CatalogCosmeticRenderer.Weight weight : vertex.weights()) {
               if (weight.joint() < 0 || weight.joint() >= joints.size()) {
                  throw new IllegalArgumentException("MD5 vertex references an invalid joint");
               }

               CatalogCosmeticRenderer.Joint joint = joints.get(weight.joint());
               Vector3f offset = new Vector3f(weight.position()).rotate(joint.rotation());
               if (jointTranslation) {
                  offset.add(joint.position());
               }

               position.add(offset.mul(weight.bias()));
            }

            vertices[i] = new CatalogCosmeticRenderer.Vertex(position, vertex.u(), vertex.v());
         }

         for (int[] triangle : part.triangles()) {
            if (triangle[0] >= vertices.length || triangle[1] >= vertices.length || triangle[2] >= vertices.length) {
               throw new IllegalArgumentException("MD5 mesh has an invalid triangle index");
            }

            result.add(new CatalogCosmeticRenderer.Triangle(vertices[triangle[0]], vertices[triangle[1]], vertices[triangle[2]]));
         }
      }

      return result;
   }

   private static int count(String block, String name) {
      Matcher matcher = Pattern.compile("\\b" + name + "\\s+(\\d+)").matcher(block);
      if (!matcher.find()) {
         throw new IllegalArgumentException("MD5 mesh is missing " + name);
      } else {
         return Integer.parseInt(matcher.group(1));
      }
   }

   private static float parseFloat(String value) {
      float parsed = Float.parseFloat(value);
      if (!Float.isFinite(parsed)) {
         throw new IllegalArgumentException("Model contains a non-finite number");
      } else {
         return parsed;
      }
   }

   private static Vector3f normal(CatalogCosmeticRenderer.Vertex first, CatalogCosmeticRenderer.Vertex second, CatalogCosmeticRenderer.Vertex third) {
      Vector3f a = new Vector3f(second.x() - first.x(), second.y() - first.y(), second.z() - first.z());
      Vector3f b = new Vector3f(third.x() - first.x(), third.y() - first.y(), third.z() - first.z());
      Vector3f normal = a.cross(b);
      return normal.lengthSquared() < 1.0E-8F ? new Vector3f(0.0F, 1.0F, 0.0F) : normal.normalize();
   }

   private static void emitTriangle(VertexConsumer consumer, Pose pose, int light, CatalogCosmeticRenderer.Triangle triangle, boolean flipUVs) {
      emitTriangle(consumer, pose, light, triangle, flipUVs, -1);
   }

   private static void emitTriangle(VertexConsumer consumer, Pose pose, int light, CatalogCosmeticRenderer.Triangle triangle, boolean flipUVs, int color) {
      emitTriangle(consumer, pose, light, triangle, flipUVs, color, false);
   }

   private static void emitTriangle(
      VertexConsumer consumer, Pose pose, int light, CatalogCosmeticRenderer.Triangle triangle, boolean flipUVs, int color, boolean mirrorBackU
   ) {
      emitTriangle(consumer, pose, light, triangle, flipUVs, color, false, mirrorBackU);
   }

   private static void emitTriangle(
      VertexConsumer consumer,
      Pose pose,
      int light,
      CatalogCosmeticRenderer.Triangle triangle,
      boolean flipUVs,
      int color,
      boolean mirrorFrontU,
      boolean mirrorBackU
   ) {
      CatalogCosmeticRenderer.Vertex first = triangle.first();
      CatalogCosmeticRenderer.Vertex second = triangle.second();
      CatalogCosmeticRenderer.Vertex third = triangle.third();
      float abx = second.x() - first.x();
      float aby = second.y() - first.y();
      float abz = second.z() - first.z();
      float acx = third.x() - first.x();
      float acy = third.y() - first.y();
      float acz = third.z() - first.z();
      float nx = aby * acz - abz * acy;
      float ny = abz * acx - abx * acz;
      float nz = abx * acy - aby * acx;
      float lengthSquared = nx * nx + ny * ny + nz * nz;
      if (lengthSquared < 1.0E-8F) {
         nx = 0.0F;
         ny = 1.0F;
         nz = 0.0F;
      } else {
         float length = (float)Math.sqrt((double)lengthSquared);
         nx /= length;
         ny /= length;
         nz /= length;
      }

      emitVertex(consumer, pose, light, first, nx, ny, nz, flipUVs, mirrorFrontU, color);
      emitVertex(consumer, pose, light, second, nx, ny, nz, flipUVs, mirrorFrontU, color);
      emitVertex(consumer, pose, light, third, nx, ny, nz, flipUVs, mirrorFrontU, color);
      emitVertex(consumer, pose, light, third, nx, ny, nz, flipUVs, mirrorFrontU, color);
      emitVertex(consumer, pose, light, first, -nx, -ny, -nz, flipUVs, mirrorBackU, color);
      emitVertex(consumer, pose, light, third, -nx, -ny, -nz, flipUVs, mirrorBackU, color);
      emitVertex(consumer, pose, light, second, -nx, -ny, -nz, flipUVs, mirrorBackU, color);
      emitVertex(consumer, pose, light, second, -nx, -ny, -nz, flipUVs, mirrorBackU, color);
   }

   private static void emitVertex(
      VertexConsumer consumer,
      Pose pose,
      int light,
      CatalogCosmeticRenderer.Vertex vertex,
      float nx,
      float ny,
      float nz,
      boolean flipUVs,
      boolean mirrorU,
      int color
   ) {
      float u = mirrorU ? 1.0F - vertex.u() : vertex.u();
      float v = flipUVs ? 1.0F - vertex.v() : vertex.v();
      consumer.addVertex(pose, vertex.x(), vertex.y(), vertex.z())
         .setColor(color >>> 16 & 0xFF, color >>> 8 & 0xFF, color & 0xFF, color >>> 24 & 0xFF)
         .setUv(u, v)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(light)
         .setNormal(pose, nx, ny, nz);
   }

   private static void vertex(VertexConsumer consumer, Pose pose, int light, CatalogCosmeticRenderer.Vertex vertex, Vector3f normal, boolean flipUVs) {
      vertex(consumer, pose, light, vertex, normal, flipUVs, -1);
   }

   private static void vertex(VertexConsumer consumer, Pose pose, int light, CatalogCosmeticRenderer.Vertex vertex, Vector3f normal, boolean flipUVs, int color) {
      vertex(consumer, pose, light, vertex, normal, flipUVs, false, color);
   }

   private static void vertex(
      VertexConsumer consumer, Pose pose, int light, CatalogCosmeticRenderer.Vertex vertex, Vector3f normal, boolean flipUVs, boolean mirrorU, int color
   ) {
      float u = mirrorU ? 1.0F - vertex.u() : vertex.u();
      vertex(consumer, pose, light, vertex.x(), vertex.y(), vertex.z(), u, vertex.v(), normal.x, normal.y, normal.z, flipUVs, color);
   }

   private static void vertex(
      VertexConsumer consumer, Pose pose, int light, float x, float y, float z, float u, float v, float nx, float ny, float nz, boolean flipUVs
   ) {
      vertex(consumer, pose, light, x, y, z, u, v, nx, ny, nz, flipUVs, -1);
   }

   private static void vertex(
      VertexConsumer consumer, Pose pose, int light, float x, float y, float z, float u, float v, float nx, float ny, float nz, boolean flipUVs, int color
   ) {
      float flippedV = flipUVs ? 1.0F - v : v;
      consumer.addVertex(pose, x, y, z)
         .setColor(color >>> 16 & 0xFF, color >>> 8 & 0xFF, color & 0xFF, color >>> 24 & 0xFF)
         .setUv(u, flippedV)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(light)
         .setNormal(pose, nx, ny, nz);
   }

   private static void warn(CosmeticCatalog.Entry entry, Exception exception) {
      if (WARNED.add(entry.key())) {
         System.err.println("[OctoClient] Could not load cosmetic model " + entry.key() + ": " + exception.getMessage());
      }
   }

   private static float wingInnerYaw(float seconds) {
      double t = (double)(seconds * 100.0F);
      double angle = 12.0 * Math.sin(Math.toRadians(t + -50.0)) + 5.0 * Math.sin(Math.toRadians(t + -50.0 + -0.25));
      return (float)Math.toRadians(angle);
   }

   private static float wingOuterYaw(float seconds) {
      double t = (double)(seconds * 100.0F);
      double angle = 8.0 * Math.sin(Math.toRadians(t + -100.0)) + 0.2F * Math.sin(Math.toRadians(t + -100.0 + -0.25));
      return (float)Math.toRadians(angle);
   }

   private static record AnimJoint(int parent, int flags, int start) {
   }

   private static record BaseJoint(Vector3f position, float qx, float qy, float qz) {
   }

   private static record Bounds(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
      private static CatalogCosmeticRenderer.Bounds of(List<CatalogCosmeticRenderer.Triangle> triangles) {
         float minX = Float.MAX_VALUE;
         float minY = Float.MAX_VALUE;
         float minZ = Float.MAX_VALUE;
         float maxX = -Float.MAX_VALUE;
         float maxY = -Float.MAX_VALUE;
         float maxZ = -Float.MAX_VALUE;

         for (CatalogCosmeticRenderer.Triangle triangle : triangles) {
            for (CatalogCosmeticRenderer.Vertex vertex : List.of(triangle.first(), triangle.second(), triangle.third())) {
               minX = Math.min(minX, vertex.x());
               minY = Math.min(minY, vertex.y());
               minZ = Math.min(minZ, vertex.z());
               maxX = Math.max(maxX, vertex.x());
               maxY = Math.max(maxY, vertex.y());
               maxZ = Math.max(maxZ, vertex.z());
            }
         }

         return minX > maxX
            ? new CatalogCosmeticRenderer.Bounds(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
            : new CatalogCosmeticRenderer.Bounds(minX, minY, minZ, maxX, maxY, maxZ);
      }
   }

   private static record CapePivot(float pivotY, float pivotZ) {
      private static CatalogCosmeticRenderer.CapePivot of(List<CatalogCosmeticRenderer.Triangle> triangles) {
         float maxZ = -Float.MAX_VALUE;

         for (CatalogCosmeticRenderer.Triangle triangle : triangles) {
            maxZ = Math.max(maxZ, Math.max(triangle.first().z(), Math.max(triangle.second().z(), triangle.third().z())));
         }

         float sumY = 0.0F;
         int count = 0;

         for (CatalogCosmeticRenderer.Triangle triangle : triangles) {
            for (CatalogCosmeticRenderer.Vertex vertex : List.of(triangle.first(), triangle.second(), triangle.third())) {
               if (vertex.z() >= maxZ - 0.5F) {
                  sumY += vertex.y();
                  count++;
               }
            }
         }

         return new CatalogCosmeticRenderer.CapePivot(count == 0 ? 0.0F : sumY / (float)count, maxZ);
      }
   }

   private static record CapeUv(float u0, float u1, float innerU0, float innerU1, float v0, float v1) {
   }

   private static record Joint(Vector3f position, Quaternionf rotation) {
   }

   private static record Md5Animation(
      List<CatalogCosmeticRenderer.AnimJoint> hierarchy, List<CatalogCosmeticRenderer.BaseJoint> baseFrame, List<float[]> frames, int frameCount, int frameRate
   ) {
   }

   private static record Md5MeshPart(List<CatalogCosmeticRenderer.Md5Vertex> vertices, List<int[]> triangles) {
   }

   private static record Md5Model(List<CatalogCosmeticRenderer.Joint> bindJoints, List<CatalogCosmeticRenderer.Md5MeshPart> parts) {
   }

   private static record Md5Vertex(float u, float v, List<CatalogCosmeticRenderer.Weight> weights) {
   }

   private static final class Mesh {
      private final List<CatalogCosmeticRenderer.Md5Model> md5Models;
      private final CatalogCosmeticRenderer.Md5Animation animation;
      private final List<CatalogCosmeticRenderer.Triangle> frameZero;
      private final CatalogCosmeticRenderer.Bounds bounds;
      private final CatalogCosmeticRenderer.CapePivot capePivot;
      private final Map<Integer, List<CatalogCosmeticRenderer.Triangle>> frameCache = new HashMap<>();
      private float bagFrontZ = Float.NaN;
      private float wornFrontZ = Float.NaN;
      private float strapTopY = Float.NaN;
      private float bagTopY = Float.NaN;

      private Mesh(
         List<CatalogCosmeticRenderer.Md5Model> md5Models,
         CatalogCosmeticRenderer.Md5Animation animation,
         List<CatalogCosmeticRenderer.Triangle> frameZero,
         CatalogCosmeticRenderer.Bounds bounds,
         CatalogCosmeticRenderer.CapePivot capePivot
      ) {
         this.md5Models = md5Models;
         this.animation = animation;
         this.frameZero = frameZero;
         this.bounds = bounds;
         this.capePivot = capePivot;
      }

      private boolean md5() {
         return !this.md5Models.isEmpty();
      }

      private boolean animated() {
         return !this.md5Models.isEmpty() && this.animation != null;
      }

      private List<CatalogCosmeticRenderer.Triangle> frameZero() {
         return this.frameZero;
      }

      private CatalogCosmeticRenderer.Bounds bounds() {
         return this.bounds;
      }

      private CatalogCosmeticRenderer.CapePivot capePivot() {
         return this.capePivot;
      }

      private float bagFrontZ() {
         if (Float.isNaN(this.bagFrontZ)) {
            this.bagFrontZ = CatalogCosmeticRenderer.backBagFrontZ(this);
         }

         return this.bagFrontZ;
      }

      private float wornFrontZ() {
         if (Float.isNaN(this.wornFrontZ)) {
            this.wornFrontZ = CatalogCosmeticRenderer.backWornFrontZ(this);
         }

         return this.wornFrontZ;
      }

      private float strapTopY() {
         if (Float.isNaN(this.strapTopY)) {
            this.strapTopY = CatalogCosmeticRenderer.backStrapTopY(this);
         }

         return this.strapTopY;
      }

      private float bagTopY() {
         if (Float.isNaN(this.bagTopY)) {
            this.bagTopY = CatalogCosmeticRenderer.backWornTopY(this);
         }

         return this.bagTopY;
      }

      private CatalogCosmeticRenderer.Md5Animation animation() {
         return this.animation;
      }

      private List<CatalogCosmeticRenderer.Triangle> frame(int frameIndex) {
         if (!this.md5Models.isEmpty() && this.animation != null) {
            int index = (frameIndex % this.animation.frameCount() + this.animation.frameCount()) % this.animation.frameCount();
            return this.frameCache.computeIfAbsent(index, ignored -> {
               List<CatalogCosmeticRenderer.Triangle> posed = new ArrayList<>();

               for (CatalogCosmeticRenderer.Md5Model model : this.md5Models) {
                  posed.addAll(CatalogCosmeticRenderer.poseTriangles(model, CatalogCosmeticRenderer.poseJoints(this.animation, index)));
               }

               return List.copyOf(posed);
            });
         } else {
            return this.frameZero;
         }
      }
   }

   private static record Triangle(CatalogCosmeticRenderer.Vertex first, CatalogCosmeticRenderer.Vertex second, CatalogCosmeticRenderer.Vertex third) {
   }

   private static record Uv(float u, float v) {
   }

   private static record Vertex(Vector3f position, float u, float v) {
      private float x() {
         return this.position.x;
      }

      private float y() {
         return this.position.y;
      }

      private float z() {
         return this.position.z;
      }
   }

   private static record VertexDefinition(float u, float v, int firstWeight, int weightCount) {
   }

   private static record Weight(int joint, float bias, Vector3f position) {
   }

   private static record WingSwing(float base, float inner, float outer, float rootX, float tipX, float rootZ) {
      private static CatalogCosmeticRenderer.WingSwing at(CatalogCosmeticRenderer.Mesh mesh, float seconds) {
         CatalogCosmeticRenderer.Bounds bounds = mesh.bounds();
         boolean minNearer = Math.abs(bounds.minX()) <= Math.abs(bounds.maxX());
         float rootX = minNearer ? bounds.minX() : bounds.maxX();
         float tipX = minNearer ? bounds.maxX() : bounds.minX();
         if (Math.abs(tipX - rootX) < 0.001F) {
            return null;
         } else {
            float base = (float)((double)(-Math.signum(tipX - rootX)) * Math.toRadians(40.0));
            float band = Math.max(Math.abs(tipX - rootX) * 0.12F, 0.4F);
            boolean md5 = mesh.md5();
            float sumZ = 0.0F;
            int countZ = 0;

            for (CatalogCosmeticRenderer.Triangle triangle : mesh.frameZero()) {
               for (CatalogCosmeticRenderer.Vertex vertex : new CatalogCosmeticRenderer.Vertex[]{triangle.first(), triangle.second(), triangle.third()}) {
                  Vector3f position = vertex.position();
                  if (Math.abs(position.x() - rootX) <= band) {
                     sumZ += md5 ? position.y() : position.z();
                     countZ++;
                  }
               }
            }

            float rootZ = countZ > 0 ? sumZ / countZ : 0.0F;
            return new CatalogCosmeticRenderer.WingSwing(
               base, CatalogCosmeticRenderer.wingInnerYaw(seconds), CatalogCosmeticRenderer.wingOuterYaw(seconds), rootX, tipX, rootZ
            );
         }
      }
   }
}
