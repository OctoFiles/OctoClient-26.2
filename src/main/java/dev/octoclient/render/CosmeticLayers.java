package dev.octoclient.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.cosmetics.Accessory;
import dev.octoclient.module.cosmetics.AccessoryDesigns;
import dev.octoclient.module.cosmetics.Aura;
import dev.octoclient.module.cosmetics.AuraDesigns;
import dev.octoclient.module.cosmetics.Bandana;
import dev.octoclient.module.cosmetics.BandanaDesigns;
import dev.octoclient.module.cosmetics.Cape;
import dev.octoclient.module.cosmetics.CosmeticCatalog;
import dev.octoclient.module.cosmetics.CosmeticHeight;
import dev.octoclient.module.cosmetics.CosmeticPreviewState;
import dev.octoclient.module.cosmetics.Halo;
import dev.octoclient.module.cosmetics.Hat;
import dev.octoclient.module.cosmetics.HatDesign;
import dev.octoclient.module.cosmetics.HatDesigns;
import dev.octoclient.module.cosmetics.WingDesigns;
import dev.octoclient.module.cosmetics.Wings;
import dev.octoclient.network.CapeSettings;
import dev.octoclient.network.CapeSyncClient;
import dev.octoclient.network.CosmeticLoadout;
import dev.octoclient.network.CosmeticSyncClient;
import dev.octoclient.util.Anim;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaternionf;

public final class CosmeticLayers {
   private static final Identifier WHITE = Identifier.fromNamespaceAndPath("octoclient", "textures/misc/white.png");
   private static final boolean DEBUG_LAYERS = Boolean.getBoolean("octoclient.debugCosmetics");
   private static final Map<String, Boolean> CAPE_SELECTIONS = new HashMap<>();

   private CosmeticLayers() {
   }

   public static void register() {
      if (DEBUG_LAYERS) {
         System.out.println("[OctoClient] Kosmetik-Layer: Registrierung angefordert");
      }

      LivingEntityRenderLayerRegistrationCallback.EVENT.register((LivingEntityRenderLayerRegistrationCallback)(entityType, renderer, helper, context) -> {
         if (DEBUG_LAYERS) {
            System.out.println("[OctoClient] Kosmetik-Layer: callback " + entityType + " -> " + renderer.getClass().getName());
         }

         if (renderer instanceof AvatarRenderer) {
            RenderLayerParent<AvatarRenderState, PlayerModel> avatarRenderer = (RenderLayerParent<AvatarRenderState, PlayerModel>) renderer;
            helper.register(new CosmeticLayers.CapeLayer(avatarRenderer));
            helper.register(new CosmeticLayers.BandanaLayer(avatarRenderer));
            helper.register(new CosmeticLayers.AccessoryLayer(avatarRenderer));
            helper.register(new CosmeticLayers.WingsLayer(avatarRenderer));
            helper.register(new CosmeticLayers.HatLayer(avatarRenderer));
            helper.register(new CosmeticLayers.HaloLayer(avatarRenderer));
            helper.register(new CosmeticLayers.AuraLayer(avatarRenderer));
            helper.register(new CosmeticLayers.CatalogLayer(avatarRenderer));
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register(CosmeticLayers.CapeLayer::tick);
   }

   static boolean isLocalPlayer(AvatarRenderState state) {
      Minecraft minecraft = Minecraft.getInstance();
      return minecraft.player != null && state.id == minecraft.player.getId();
   }

   private static CosmeticLoadout loadoutOf(AvatarRenderState state) {
      if (state instanceof CosmeticPreviewState preview && preview.octoclient$isCosmeticPreview()) {
         CosmeticLoadout loadout = preview.octoclient$getCosmeticPreviewLoadout();
         return loadout == null ? CosmeticLoadout.EMPTY : loadout;
      }

      if (isLocalPlayer(state)) {
         return CosmeticSyncClient.localLoadout();
      } else {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.level == null) {
            return CosmeticLoadout.EMPTY;
         } else {
            return minecraft.level.getEntity(state.id) instanceof Player player ? CosmeticSyncClient.remoteLoadout(player.getUUID()) : CosmeticLoadout.EMPTY;
         }
      }
   }

   private static UUID playerId(AvatarRenderState state) {
      Minecraft minecraft = Minecraft.getInstance();
      Entity entity = minecraft.level == null ? null : minecraft.level.getEntity(state.id);
      if (entity != null) {
         return entity.getUUID();
      } else {
         return isLocalPlayer(state) && minecraft.player != null ? minecraft.player.getUUID() : null;
      }
   }

   static CapeSettings capeSettings(AvatarRenderState state) {
      Minecraft minecraft = Minecraft.getInstance();
      boolean localPlayer = isLocalPlayer(state);
      Entity entity = minecraft.level == null ? null : minecraft.level.getEntity(state.id);
      Cape cape = localPlayer
         ? CosmeticLayers.CapeLayer.selectedLocalCape()
         : (entity instanceof Player player ? CosmeticLayers.CapeLayer.selectedRemoteCape(player) : null);
      UUID id = playerId(state);
      if (cape != null) {
         return CosmeticLayers.CapeLayer.settingsFor(cape, id, localPlayer);
      } else {
         return entity instanceof Player playerx ? settingsForCatalog(playerx, localPlayer) : null;
      }
   }

   private static boolean hasCapeSelection(String selection) {
      if (selection != null && !selection.isEmpty()) {
         Boolean cached = CAPE_SELECTIONS.get(selection);
         if (cached != null) {
            return cached;
         } else {
            boolean result = false;

            for (CosmeticCatalog.Entry entry : CosmeticCatalog.fromSelection(selection)) {
               if ("CAPE".equals(entry.type())) {
                  result = true;
                  break;
               }
            }

            if (CAPE_SELECTIONS.size() >= 256) {
               CAPE_SELECTIONS.clear();
            }

            CAPE_SELECTIONS.put(selection, result);
            return result;
         }
      } else {
         return false;
      }
   }

   public static boolean hasCustomCape(AbstractClientPlayer player) {
      Minecraft minecraft = Minecraft.getInstance();
      boolean localPlayer = minecraft.player == player;
      Cape cape = localPlayer ? CosmeticLayers.CapeLayer.selectedLocalCape() : CosmeticLayers.CapeLayer.selectedRemoteCape(player);
      if (cape != null) {
         return true;
      } else {
         CosmeticLoadout loadout = localPlayer ? CosmeticSyncClient.localLoadout() : CosmeticSyncClient.remoteLoadout(player.getUUID());
         return loadout != null && hasCapeSelection(loadout.catalogSelection());
      }
   }

   private static CapeSettings settingsForCatalog(Player player, boolean localPlayer) {
      CosmeticLoadout loadout = localPlayer ? CosmeticSyncClient.localLoadout() : CosmeticSyncClient.remoteLoadout(player.getUUID());
      String selection = loadout.catalogSelection();
      if (!hasCapeSelection(selection)) {
         return null;
      } else {
         UUID id = player.getUUID();
         return !localPlayer && CapeSyncClient.hasRemoteSettings(id) ? CapeSyncClient.remoteSettings(id) : CapeSettings.DEFAULT;
      }
   }

   public static float[][] capeRows(AvatarRenderState state, CapeSettings settings) {
      float[] rowX = new float[17];
      float[] rowY = new float[17];
      float[] rowZ = new float[17];
      Minecraft minecraft = Minecraft.getInstance();
      UUID id = playerId(state);
      CapePhysics.Simulation simulation = id == null ? null : CosmeticLayers.CapeLayer.simulationFor(id, settings.movement());
      boolean simulated = !settings.movement().equals("Classic") && simulation != null;
      boolean moving = CosmeticLayers.CapeLayer.isMoving(state);
      boolean waves = settings.windMode().equals("Waves") && moving;
      float delta = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      if (simulated) {
         for (int i = 0; i <= 16; i++) {
            rowX[i] = (simulation.lerpZ(i, delta) - simulation.lerpZ(0, delta)) * 0.0625F;
            rowY[i] = -(simulation.lerpY(i, delta) - simulation.lerpY(0, delta)) * 0.0625F;
            rowZ[i] = -(simulation.lerpX(i, delta) - simulation.lerpX(0, delta)) * 0.0625F;
         }

         for (int i = 0; i <= 16; i++) {
            float wave = waves ? CosmeticLayers.CapeLayer.windSwing((float)i / 16.0F) : 0.0F;
            float angle = (float)Math.toRadians((double)(6.0F + wave));
            float cos = (float)Math.cos((double)angle);
            float sin = (float)Math.sin((double)angle);
            float y = rowY[i];
            float z = rowZ[i];
            rowY[i] = y * cos - z * sin;
            rowZ[i] = y * sin + z * cos;
         }
      } else {
         float side = (float)Math.toRadians(moving ? (double)(Anim.clamp01(state.capeLean2) / 2.0F) : 0.0);

         for (int i = 0; i <= 16; i++) {
            float t = (float)i / 16.0F;
            float degrees = 6.0F + (moving ? Anim.clamp01(state.capeLean) / 2.0F + Anim.clamp01(state.capeFlap) : 0.0F);
            if (waves) {
               degrees += CosmeticLayers.CapeLayer.windSwing(t);
            }

            float angle = (float)Math.toRadians((double)degrees);
            rowX[i] = (float)Math.sin((double)side) * (float)i * 0.0625F;
            rowY[i] = (float)Math.cos((double)angle) * (float)i * 0.0625F;
            rowZ[i] = (float)Math.sin((double)angle) * (float)i * 0.0625F;
         }
      }

      for (int i = 1; i <= 16; i++) {
         float t = (float)i / 16.0F;
         float minBack = 0.1875F * t;
         if (rowZ[i] < minBack) {
            rowZ[i] = minBack;
         }
      }

      return new float[][]{rowX, rowY, rowZ};
   }

   static String capeDebug() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player == null) {
         return "capeSim=no-player";
      } else {
         UUID id = minecraft.player.getUUID();
         Cape cape = CosmeticLayers.CapeLayer.selectedLocalCape();
         CosmeticLoadout loadout = CosmeticSyncClient.localLoadout();
         boolean catalogCape = hasCapeSelection(loadout.catalogSelection());
         CapeSettings settings = cape != null ? CosmeticLayers.CapeLayer.settingsFor(cape, id, true) : (catalogCape ? CapeSettings.DEFAULT : null);
         boolean simulated = settings != null && CosmeticLayers.CapeLayer.simulationFor(id, settings.movement()) != null;
         return "capeSim=" + simulated + " movement=" + (settings == null ? "none" : settings.movement()) + " catalog=" + catalogCape;
      }
   }

   private static void auraRing(
      PoseStack pose, SubmitNodeCollector collector, int argb, int light, float radius, float yTop, float yBottom, int strips, float spin, float strength
   ) {
      int r = argb >> 16 & 0xFF;
      int g = argb >> 8 & 0xFF;
      int b = argb & 0xFF;
      float a = (float)(argb >>> 24 & 0xFF) / 255.0F * strength;
      int base = Math.round(a * 135.0F);
      int top = Math.round(a * 12.0F);
      pose.pushPose();

      for (int i = 0; i < strips; i++) {
         double a0 = (double)spin + (double)i * ((Math.PI * 2) / (double)strips);
         double a1 = (double)spin + (double)(i + 1) * ((Math.PI * 2) / (double)strips);
         float x0 = (float)Math.cos(a0) * radius;
         float z0 = (float)Math.sin(a0) * radius;
         float x1 = (float)Math.cos(a1) * radius;
         float z1 = (float)Math.sin(a1) * radius;
         collector.submitCustomGeometry(
            pose, RenderTypes.entityTranslucentEmissive(WHITE), (p, vc) -> strip(vc, p, r, g, b, base, top, light, x0, yTop, z0, x1, yBottom, z1)
         );
      }

      pose.popPose();
   }

   private static void strip(
      VertexConsumer vc,
      Pose pose,
      int r,
      int g,
      int b,
      int bottomAlpha,
      int topAlpha,
      int light,
      float x0,
      float yTop,
      float z0,
      float x1,
      float yBottom,
      float z1
   ) {
      float nx = x0 + x1;
      float nz = z0 + z1;
      float len = Math.max(1.0E-5F, (float)Math.sqrt((double)(nx * nx + nz * nz)));
      nx /= len;
      nz /= len;
      vertex(vc, pose, r, g, b, topAlpha, light, x0, yTop, z0, nx, 0.0F, nz);
      vertex(vc, pose, r, g, b, topAlpha, light, x1, yTop, z1, nx, 0.0F, nz);
      vertex(vc, pose, r, g, b, bottomAlpha, light, x1, yBottom, z1, nx, 0.0F, nz);
      vertex(vc, pose, r, g, b, bottomAlpha, light, x0, yBottom, z0, nx, 0.0F, nz);
      vertex(vc, pose, r, g, b, bottomAlpha, light, x0, yBottom, z0, -nx, 0.0F, -nz);
      vertex(vc, pose, r, g, b, bottomAlpha, light, x1, yBottom, z1, -nx, 0.0F, -nz);
      vertex(vc, pose, r, g, b, topAlpha, light, x1, yTop, z1, -nx, 0.0F, -nz);
      vertex(vc, pose, r, g, b, topAlpha, light, x0, yTop, z0, -nx, 0.0F, -nz);
   }

   private static void box(VertexConsumer vc, Pose pose, int argb, int light, float x0, float y0, float z0, float x1, float y1, float z1) {
      quad(vc, pose, argb, light, x0, y1, z0, x1, y1, z0, x1, y0, z0, x0, y0, z0, 0.0F, 0.0F, -1.0F);
      quad(vc, pose, argb, light, x1, y1, z1, x0, y1, z1, x0, y0, z1, x1, y0, z1, 0.0F, 0.0F, 1.0F);
      quad(vc, pose, argb, light, x0, y1, z1, x0, y1, z0, x0, y0, z0, x0, y0, z1, -1.0F, 0.0F, 0.0F);
      quad(vc, pose, argb, light, x1, y1, z0, x1, y1, z1, x1, y0, z1, x1, y0, z0, 1.0F, 0.0F, 0.0F);
      quad(vc, pose, argb, light, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0.0F, -1.0F, 0.0F);
      quad(vc, pose, argb, light, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0.0F, 1.0F, 0.0F);
   }

   private static void sheetVertex(
      VertexConsumer vc, Pose pose, int light, float x, float y, float z, float u, float v, float ny, float nz, int r, int g, int b, int a
   ) {
      sheetVertex(vc, pose, light, x, y, z, u, v, 0.0F, ny, nz, r, g, b, a);
   }

   private static void sheetVertex(
      VertexConsumer vc, Pose pose, int light, float x, float y, float z, float u, float v, float nx, float ny, float nz, int r, int g, int b, int a
   ) {
      vc.addVertex(pose, x, y, z).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
   }

   private static int shade(int argb, float factor) {
      int a = argb >>> 24 & 0xFF;
      int r = clamp255(Math.round((float)(argb >> 16 & 0xFF) * factor));
      int g = clamp255(Math.round((float)(argb >> 8 & 0xFF) * factor));
      int b = clamp255(Math.round((float)(argb & 0xFF) * factor));
      return a << 24 | r << 16 | g << 8 | b;
   }

   private static int clamp255(int v) {
      return Math.max(0, Math.min(255, v));
   }

   private static void quad(
      VertexConsumer vc,
      Pose pose,
      int argb,
      int light,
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
      float nx,
      float ny,
      float nz
   ) {
      int r = argb >> 16 & 0xFF;
      int g = argb >> 8 & 0xFF;
      int b = argb & 0xFF;
      int a = argb >>> 24 & 0xFF;
      vertex(vc, pose, r, g, b, a, light, ax, ay, az, nx, ny, nz);
      vertex(vc, pose, r, g, b, a, light, bx, by, bz, nx, ny, nz);
      vertex(vc, pose, r, g, b, a, light, cx, cy, cz, nx, ny, nz);
      vertex(vc, pose, r, g, b, a, light, dx, dy, dz, nx, ny, nz);
      vertex(vc, pose, r, g, b, a, light, dx, dy, dz, -nx, -ny, -nz);
      vertex(vc, pose, r, g, b, a, light, cx, cy, cz, -nx, -ny, -nz);
      vertex(vc, pose, r, g, b, a, light, bx, by, bz, -nx, -ny, -nz);
      vertex(vc, pose, r, g, b, a, light, ax, ay, az, -nx, -ny, -nz);
   }

   private static void vertex(VertexConsumer vc, Pose pose, int r, int g, int b, int a, int light, float x, float y, float z, float nx, float ny, float nz) {
      vc.addVertex(pose, x, y, z).setColor(r, g, b, a).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
   }

   private static final class AccessoryLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
      private AccessoryLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
         super(parent);
      }

      public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float limbSwing, float limbSwingAmount) {
         AccessoryDesigns.Design design = AccessoryDesigns.byName(CosmeticLayers.loadoutOf(state).accessory());
         if (design != null) {
            Identifier texture = design.texture();
            if (AccessoryDesigns.usesMinecraftSkin(design.name())) {
               Identifier playerSkin = MiniMeSkinManager.textureFor(CosmeticLayers.loadoutOf(state).minimeSkinUser());
               if (playerSkin != null) {
                  texture = playerSkin;
               }
            }

            for (String attachmentBone : design.attachmentBones()) {
               ModelPart attachment = switch (attachmentBone) {
                  case "armorHead" -> this.getParentModel().head;
                  case "armorRightArm" -> this.getParentModel().rightArm;
                  case "armorLeftArm" -> this.getParentModel().leftArm;
                  default -> this.getParentModel().body;
               };
               pose.pushPose();
               attachment.translateAndRotate(pose);
               if (CosmeticLayers.isLocalPlayer(state)) {
                  pose.translate(0.0F, CosmeticHeight.active(Accessory.class) / 16.0F, 0.0F);
               }

               WingModelRenderer.render(design, attachmentBone, texture, attachment, pose, collector, light, state.ageInTicks / 20.0F);
               pose.popPose();
            }
         }
      }
   }

   private static final class AuraLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
      private static float spin;
      private static long lastNanos;

      private AuraLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
         super(parent);
      }

      public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float limbSwing, float limbSwingAmount) {
         CosmeticLoadout loadout = CosmeticLayers.loadoutOf(state);
         if (loadout.aura()) {
            if ("Halo".equals(loadout.auraShape())
               && ModuleManager.get().byName("Halo", Halo.class).map(Module::isEnabled).orElse(false)) {
               return;
            }

            boolean localPlayer = CosmeticLayers.isLocalPlayer(state);
            Aura aura = localPlayer
               ? ModuleManager.get()
                  .getModules()
                  .stream()
                  .filter(Aura.class::isInstance)
                  .map(Aura.class::cast)
                  .filter(Module::isEnabled)
                  .findFirst()
                  .orElse(null)
               : null;
            float r = aura == null ? 1.0F : aura.width.getFloat();
            float h = aura == null ? 1.0F : aura.height.getFloat();
            int color = loadout.auraColor();
            String shape = loadout.auraShape();
            float auraSpeed = aura == null ? 1.0F : aura.speed.getFloat();
            AuraDesigns.Design design = AuraDesigns.byName(shape);
            if (design != null) {
               if (design.particleEffect()) {
                  renderEnchantAura(pose, collector, design, light, state.ageInTicks / 20.0F * auraSpeed, r, h);
               } else {
                  pose.pushPose();
                  this.getParentModel().body.translateAndRotate(pose);
                  if (aura != null) {
                     pose.translate(0.0F, aura.heightOffset.getFloat() / 16.0F, 0.0F);
                  }

                  pose.scale(r * design.scale(), h * design.scale(), r * design.scale());
                  String var10001 = design.geometryResource();
                  String var10002 = design.animationResource();
                  Identifier var10003 = design.texture();
                  float var10013 = state.ageInTicks / 20.0F;
                  WingModelRenderer.render(
                     shape,
                     var10001,
                     var10002,
                     var10003,
                     "armorBody",
                     24.016F,
                     -1.0F,
                     1.0F,
                     true,
                     this.getParentModel().body,
                     pose,
                     collector,
                     light,
                     var10013 * auraSpeed
                  );
                  pose.popPose();
               }
            } else {
               long now = System.nanoTime();
               float dt = lastNanos == 0L ? 0.016F : Math.min(0.1F, (float)(now - lastNanos) / 1.0E9F);
               lastNanos = now;
               spin += dt * auraSpeed * 0.9F;
               float auraOffset = aura == null ? 0.0F : aura.heightOffset.getFloat() / 16.0F;
               float footY = 1.5F - auraOffset;
               float radius = 0.55F * r;
               int strips = 28;
               if (shape.equals("Halo")) {
                  CosmeticLayers.auraRing(pose, collector, color, light, radius * 1.25F, footY - 0.03F, footY, strips, spin, 0.85F);
               } else if (shape.equals("Column")) {
                  CosmeticLayers.auraRing(pose, collector, color, light, radius * 0.85F, footY - 1.45F * h, footY, strips, spin, 0.45F);
               } else {
                  CosmeticLayers.auraRing(pose, collector, color, light, radius, footY - 0.42F * h, footY, strips, spin, 1.0F);
               }
            }
         }
      }

      private static void renderEnchantAura(
         PoseStack pose, SubmitNodeCollector collector, AuraDesigns.Design design, int light, float time, float width, float height
      ) {
         int count = 18;
         List<CosmeticLayers.AuraLayer.AuraSprite> sprites = new ArrayList<>(count);
         int frameOffset = (int)(time * 8.0F);

         for (int i = 0; i < count; i++) {
            float angle = time * (0.55F + (float)(i % 3) * 0.12F) + (float)i * ((float)Math.PI * 2.0F / (float)count);
            float radius = 0.36F + (float)(i % 3) * 0.11F;
            float y = -0.42F + (float)(i % 5) * 0.27F + (float)Math.sin((double)(time * 1.6F + (float)i)) * 0.05F;
            sprites.add(
               new CosmeticLayers.AuraLayer.AuraSprite(
                  (float)Math.cos((double)angle) * radius * width,
                  y * height,
                  (float)Math.sin((double)angle) * radius * width,
                  0.13F + (float)(i % 2) * 0.035F,
                  Math.floorMod(i * 5 + frameOffset, 26)
               )
            );
         }

         pose.pushPose();
         collector.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(design.texture()), (p, vertices) -> {
            for (CosmeticLayers.AuraLayer.AuraSprite sprite : sprites) {
               emitAuraSprite(vertices, p, sprite, light);
            }
         });
         pose.popPose();
      }

      private static void emitAuraSprite(VertexConsumer vertices, Pose pose, CosmeticLayers.AuraLayer.AuraSprite sprite, int light) {
         float half = sprite.size() * 0.5F;
         float radius = Math.max(1.0E-5F, (float)Math.sqrt((double)(sprite.x() * sprite.x() + sprite.z() * sprite.z())));
         float tangentX = -sprite.z() / radius;
         float tangentZ = sprite.x() / radius;
         float x0 = sprite.x() - tangentX * half;
         float z0 = sprite.z() - tangentZ * half;
         float x1 = sprite.x() + tangentX * half;
         float z1 = sprite.z() + tangentZ * half;
         float u0 = (float)sprite.frame() / 26.0F;
         float u1 = (float)(sprite.frame() + 1) / 26.0F;
         int alpha = 255;
         float normalX = sprite.x() / radius;
         float normalZ = sprite.z() / radius;
         auraSpriteVertex(vertices, pose, light, x0, sprite.y() + half, z0, u0, 0.0F, normalX, normalZ, alpha);
         auraSpriteVertex(vertices, pose, light, x1, sprite.y() + half, z1, u1, 0.0F, normalX, normalZ, alpha);
         auraSpriteVertex(vertices, pose, light, x1, sprite.y() - half, z1, u1, 1.0F, normalX, normalZ, alpha);
         auraSpriteVertex(vertices, pose, light, x0, sprite.y() - half, z0, u0, 1.0F, normalX, normalZ, alpha);
         auraSpriteVertex(vertices, pose, light, x0, sprite.y() - half, z0, u0, 1.0F, -normalX, -normalZ, alpha);
         auraSpriteVertex(vertices, pose, light, x1, sprite.y() - half, z1, u1, 1.0F, -normalX, -normalZ, alpha);
         auraSpriteVertex(vertices, pose, light, x1, sprite.y() + half, z1, u1, 0.0F, -normalX, -normalZ, alpha);
         auraSpriteVertex(vertices, pose, light, x0, sprite.y() + half, z0, u0, 0.0F, -normalX, -normalZ, alpha);
      }

      private static void auraSpriteVertex(
         VertexConsumer vertices, Pose pose, int light, float x, float y, float z, float u, float v, float normalX, float normalZ, int alpha
      ) {
         vertices.addVertex(pose, x, y, z)
            .setColor(190, 130, 255, 240)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(pose, normalX, 0.0F, normalZ);
      }

      private static record AuraSprite(float x, float y, float z, float size, int frame) {
      }
   }

   private static final class BandanaLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
      private BandanaLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
         super(parent);
      }

      public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float limbSwing, float limbSwingAmount) {
         CosmeticLoadout loadout = CosmeticLayers.loadoutOf(state);
         String designName = loadout.bandana();
         if (!designName.isEmpty()) {
            BandanaDesigns.Design design = BandanaDesigns.byName(designName);
            if (design != null) {
               pose.pushPose();
               this.getParentModel().head.translateAndRotate(pose);
               pose.translate(0.0F, -0.1125F, -0.04375F);
               if (CosmeticLayers.isLocalPlayer(state)) {
                  pose.translate(0.0F, CosmeticHeight.active(Bandana.class) / 16.0F, 0.0F);
               }

               WingModelRenderer.render(
                  design.texturePath(),
                  design.geometryResource(),
                  design.animationResource(),
                  design.texture(),
                  "armorHead",
                  24.016F,
                  -1.0F,
                  1.0F,
                  false,
                  this.getParentModel().head,
                  pose,
                  collector,
                  light,
                  state.ageInTicks / 20.0F
               );
               pose.popPose();
            }
         }
      }
   }

   private static final class CapeLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
      private static final int PART_COUNT = 16;
      private static final float SEGMENT = 0.0625F;
      private static final float HALF_WIDTH = 0.3125F;
      private static final Map<UUID, CapePhysics.Simulation> simulations = new HashMap<>();
      private static final Map<UUID, String> simulationModes = new HashMap<>();

      private CapeLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
         super(parent);
      }

      public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float limbSwing, float limbSwingAmount) {
         Minecraft minecraft = Minecraft.getInstance();
         boolean localPlayer = CosmeticLayers.isLocalPlayer(state);
         Entity entity = minecraft.level == null ? null : minecraft.level.getEntity(state.id);
         if (entity != null) {
            entity.getUUID();
         } else if (localPlayer && minecraft.player != null) {
            minecraft.player.getUUID();
         } else {
            Object var10000 = null;
         }

         Cape cape;
         Cape var29 = cape = localPlayer ? selectedLocalCape() : (entity instanceof Player player ? selectedRemoteCape(player) : null);
         if (cape != null) {
            CapeSettings settings = CosmeticLayers.capeSettings(state);
            if (settings != null) {
               boolean smooth = settings.style().equals("Smooth");
               float[][] rows = CosmeticLayers.capeRows(state, settings);
               float[] rowX = rows[0];
               float[] rowY = rows[1];
               float[] rowZ = rows[2];
               pose.pushPose();
               this.getParentModel().body.translateAndRotate(pose);
               if (localPlayer) {
                  pose.translate(0.0F, CosmeticHeight.active(Cape.class) / 16.0F, 0.0F);
               }

               pose.translate(0.0F, 0.0F, 0.125F);
               float[] normalY = new float[17];
               float[] normalZ = new float[17];

               for (int i = 0; i <= 16; i++) {
                  float dy;
                  float dz;
                  if (i == 0) {
                     dy = rowY[1] - rowY[0];
                     dz = rowZ[1] - rowZ[0];
                  } else if (i == 16) {
                     dy = rowY[16] - rowY[15];
                     dz = rowZ[16] - rowZ[15];
                  } else {
                     dy = smooth ? rowY[i + 1] - rowY[i - 1] : rowY[i + 1] - rowY[i];
                     dz = smooth ? rowZ[i + 1] - rowZ[i - 1] : rowZ[i + 1] - rowZ[i];
                  }

                  float ny = -dz;
                  float length = Math.max(1.0E-4F, (float)Math.sqrt((double)(ny * ny + dy * dy)));
                  normalY[i] = ny / length;
                  normalZ[i] = dy / length;
               }

               float thickness = 0.0625F;
               RenderType capeType = RenderTypes.entityTranslucent(cape.texture());
               collector.submitCustomGeometry(
                  pose,
                  capeType,
                  (p, vc) -> {
                     for (int i = 0; i < 16; i++) {
                        float vTop = cape.textureV0() + (cape.textureV1() - cape.textureV0()) * (float)i / 16.0F;
                        float vBottom = cape.textureV0() + (cape.textureV1() - cape.textureV0()) * (float)(i + 1) / 16.0F;
                        float u0 = cape.textureU0();
                        float u1 = cape.textureU1();
                        float topY = rowY[i];
                        float topZ = rowZ[i];
                        float bottomY = rowY[i + 1];
                        float bottomZ = rowZ[i + 1];
                        float topX = rowX[i];
                        float bottomX = rowX[i + 1];
                        float topNY = normalY[i];
                        float topNZ = normalZ[i];
                        float bottomNY = smooth ? normalY[i + 1] : normalY[i];
                        float bottomNZ = smooth ? normalZ[i + 1] : normalZ[i];
                        float innerTopY = topY - topNY * 0.0625F;
                        float innerTopZ = topZ - topNZ * 0.0625F;
                        float innerBottomY = bottomY - bottomNY * 0.0625F;
                        float innerBottomZ = bottomZ - bottomNZ * 0.0625F;
                        CosmeticLayers.sheetVertex(vc, p, light, -0.3125F + topX, innerTopY, innerTopZ, u0, vTop, -topNY, -topNZ, 255, 255, 255, 255);
                        CosmeticLayers.sheetVertex(vc, p, light, 0.3125F + topX, innerTopY, innerTopZ, u1, vTop, -topNY, -topNZ, 255, 255, 255, 255);
                        CosmeticLayers.sheetVertex(
                           vc, p, light, 0.3125F + bottomX, innerBottomY, innerBottomZ, u1, vBottom, -bottomNY, -bottomNZ, 255, 255, 255, 255
                        );
                        CosmeticLayers.sheetVertex(
                           vc, p, light, -0.3125F + bottomX, innerBottomY, innerBottomZ, u0, vBottom, -bottomNY, -bottomNZ, 255, 255, 255, 255
                        );
                        CosmeticLayers.sheetVertex(vc, p, light, -0.3125F + topX, innerTopY, innerTopZ, u0, vTop, -1.0F, 0.0F, 0.0F, 255, 255, 255, 255);
                        CosmeticLayers.sheetVertex(
                           vc, p, light, -0.3125F + bottomX, innerBottomY, innerBottomZ, u0, vBottom, -1.0F, 0.0F, 0.0F, 255, 255, 255, 255
                        );
                        CosmeticLayers.sheetVertex(vc, p, light, -0.3125F + bottomX, bottomY, bottomZ, u0, vBottom, -1.0F, 0.0F, 0.0F, 255, 255, 255, 255);
                        CosmeticLayers.sheetVertex(vc, p, light, -0.3125F + topX, topY, topZ, u0, vTop, -1.0F, 0.0F, 0.0F, 255, 255, 255, 255);
                        CosmeticLayers.sheetVertex(vc, p, light, 0.3125F + topX, topY, topZ, u1, vTop, 1.0F, 0.0F, 0.0F, 255, 255, 255, 255);
                        CosmeticLayers.sheetVertex(vc, p, light, 0.3125F + bottomX, bottomY, bottomZ, u1, vBottom, 1.0F, 0.0F, 0.0F, 255, 255, 255, 255);
                        CosmeticLayers.sheetVertex(
                           vc, p, light, 0.3125F + bottomX, innerBottomY, innerBottomZ, u1, vBottom, 1.0F, 0.0F, 0.0F, 255, 255, 255, 255
                        );
                        CosmeticLayers.sheetVertex(vc, p, light, 0.3125F + topX, innerTopY, innerTopZ, u1, vTop, 1.0F, 0.0F, 0.0F, 255, 255, 255, 255);
                        CosmeticLayers.sheetVertex(vc, p, light, 0.3125F + topX, topY, topZ, u1, vTop, topNY, topNZ, 255, 255, 255, 255);
                        CosmeticLayers.sheetVertex(vc, p, light, -0.3125F + topX, topY, topZ, u0, vTop, topNY, topNZ, 255, 255, 255, 255);
                        CosmeticLayers.sheetVertex(vc, p, light, -0.3125F + bottomX, bottomY, bottomZ, u0, vBottom, bottomNY, bottomNZ, 255, 255, 255, 255);
                        CosmeticLayers.sheetVertex(vc, p, light, 0.3125F + bottomX, bottomY, bottomZ, u1, vBottom, bottomNY, bottomNZ, 255, 255, 255, 255);
                     }

                     float topNY = normalY[0];
                     float topNZ = normalZ[0];
                     float bottomNY = normalY[16];
                     float bottomNZ = normalZ[16];
                     float u0 = cape.textureU0();
                     float u1 = cape.textureU1();
                     float vTop = cape.textureV0();
                     float vBottom = cape.textureV1();
                     float innerTopY = rowY[0] - topNY * 0.0625F;
                     float innerTopZ = rowZ[0] - topNZ * 0.0625F;
                     float innerBottomY = rowY[16] - bottomNY * 0.0625F;
                     float innerBottomZ = rowZ[16] - bottomNZ * 0.0625F;
                     float topLength = Math.max(1.0E-4F, (float)Math.hypot((double)normalY[0], (double)normalZ[0]));
                     float topTY = -normalZ[0] / topLength;
                     float topTZ = normalY[0] / topLength;
                     float bottomLength = Math.max(1.0E-4F, (float)Math.hypot((double)normalY[16], (double)normalZ[16]));
                     float bottomTY = -normalZ[16] / bottomLength;
                     float bottomTZ = normalY[16] / bottomLength;
                     CosmeticLayers.sheetVertex(vc, p, light, -0.3125F + rowX[0], innerTopY, innerTopZ, u0, vTop, 0.0F, topTY, topTZ, 255, 255, 255, 255);
                     CosmeticLayers.sheetVertex(vc, p, light, 0.3125F + rowX[0], innerTopY, innerTopZ, u1, vTop, 0.0F, topTY, topTZ, 255, 255, 255, 255);
                     CosmeticLayers.sheetVertex(vc, p, light, 0.3125F + rowX[0], rowY[0], rowZ[0], u1, vTop, 0.0F, topTY, topTZ, 255, 255, 255, 255);
                     CosmeticLayers.sheetVertex(vc, p, light, -0.3125F + rowX[0], rowY[0], rowZ[0], u0, vTop, 0.0F, topTY, topTZ, 255, 255, 255, 255);
                     CosmeticLayers.sheetVertex(
                        vc, p, light, 0.3125F + rowX[16], rowY[16], rowZ[16], u1, vBottom, 0.0F, -bottomTY, -bottomTZ, 255, 255, 255, 255
                     );
                     CosmeticLayers.sheetVertex(
                        vc, p, light, -0.3125F + rowX[16], rowY[16], rowZ[16], u0, vBottom, 0.0F, -bottomTY, -bottomTZ, 255, 255, 255, 255
                     );
                     CosmeticLayers.sheetVertex(
                        vc, p, light, -0.3125F + rowX[16], innerBottomY, innerBottomZ, u0, vBottom, 0.0F, -bottomTY, -bottomTZ, 255, 255, 255, 255
                     );
                     CosmeticLayers.sheetVertex(
                        vc, p, light, 0.3125F + rowX[16], innerBottomY, innerBottomZ, u1, vBottom, 0.0F, -bottomTY, -bottomTZ, 255, 255, 255, 255
                     );
                  }
               );
               pose.popPose();
            }
         }
      }

      private static void tick(Minecraft client) {
         if (client.player != null && client.level != null) {
            Set<UUID> active = new HashSet<>();

            for (Player player : client.level.players()) {
               if (player instanceof AbstractClientPlayer) {
                  AbstractClientPlayer clientPlayer = (AbstractClientPlayer)player;
                  boolean localPlayer = player == client.player;
                  Cape cape = localPlayer ? selectedLocalCape() : selectedRemoteCape(player);
                  CapeSettings settings = cape == null
                     ? CosmeticLayers.settingsForCatalog(player, localPlayer)
                     : settingsFor(cape, player.getUUID(), localPlayer);
                  if (settings != null) {
                     String wanted = settings.movement();
                     if (!wanted.equals("Classic")) {
                        UUID id = player.getUUID();
                        active.add(id);
                        CapePhysics.Simulation simulation = simulations.get(id);
                        if (simulation == null || !wanted.equals(simulationModes.get(id))) {
                           simulation = CapePhysics.create(wanted, 17);
                           simulations.put(id, simulation);
                           simulationModes.put(id, wanted);
                           applyMovement(simulation, 1.0F, 1.0F, 0.0F);

                           for (int i = 0; i < 5; i++) {
                              simulation.simulate();
                           }
                        }

                        simulatePlayer(client, clientPlayer, simulation, settings);
                     }
                  }
               }
            }

            simulations.keySet().retainAll(active);
            simulationModes.keySet().retainAll(active);
         } else {
            simulations.clear();
            simulationModes.clear();
         }
      }

      private static void simulatePlayer(Minecraft client, AbstractClientPlayer player, CapePhysics.Simulation simulation, CapeSettings settings) {
         float x = (float)player.getX();
         float y = (float)player.getY();
         float z = (float)player.getZ();
         float xo = (float)player.xo;
         float yo = (float)player.yo;
         float zo = (float)player.zo;
         float delta = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
         double cloakX = player.avatarState().getInterpolatedCloakX(delta);
         double cloakZ = player.avatarState().getInterpolatedCloakZ(delta);
         float bodyYaw = player.yBodyRotO + (player.yBodyRot - player.yBodyRotO) * delta;
         boolean sneaking = player.isCrouching();
         float heightMultiplier = settings.heightMultiplier();
         float gravity = settings.gravity();
         if (player.isInWater()) {
            heightMultiplier *= 2.0F;
            gravity /= 10.0F;
         }

         simulation.gravity = gravity;
         double d = cloakX - (double)x;
         double m = cloakZ - (double)z;
         double yawRad = Math.toRadians((double)bodyYaw);
         float o = (float)Math.sin(yawRad);
         float p = (float)(-Math.cos(yawRad));
         float fallHack = Math.max(0.0F, Math.min(1.0F, (yo - y) * 10.0F));
         float crouch = sneaking && !simulation.sneaking ? 1.0F : 0.0F;
         float changeX = (float)(d * (double)o + m * (double)p) + fallHack + crouch * 3.0F;
         float changeY = (y - yo) * heightMultiplier + crouch;
         double strafeYawRad = Math.toRadians((double)(-player.getYRot()));
         float strafe = (float)(Math.cos(strafeYawRad) * (double)(x - xo) - Math.sin(strafeYawRad) * (double)(z - zo));
         float changeZ = -strafe * 2.0F;
         if (settings.computeGravityVector()) {
            float pitch = (float)Math.toRadians((double)player.getXRot());
            simulation.setGravityDirection(-((float)Math.sin((double)pitch)), -((float)Math.cos((double)pitch)), 0.0F);
         } else {
            float gx = 0.0F;
            float gy = -1.0F;
            if (player.isVisuallySwimming()) {
               double rad = Math.toRadians((double)(player.getXRot() + 90.0F));
               float cos = (float)Math.cos(rad);
               float sin = (float)Math.sin(rad);
               float ngx = cos * gx - sin * gy;
               float ngy = sin * gx + cos * gy;
               gx = ngx;
               gy = ngy;
               float ncx = cos * changeX - sin * changeY;
               float ncy = sin * changeX + cos * changeY;
               changeX = ncx;
               changeY = ncy;
            }

            simulation.setGravityDirection(gx, gy, 0.0F);
         }

         simulation.sneaking = sneaking;
         applyMovement(simulation, changeX, changeY, changeZ);
         simulation.simulate();
      }

      private static CapeSettings settingsFor(Cape cape, UUID playerId, boolean localPlayer) {
         return !localPlayer && playerId != null && CapeSyncClient.hasRemoteSettings(playerId)
            ? CapeSyncClient.remoteSettings(playerId)
            : CapeSettings.from(cape);
      }

      private static CapePhysics.Simulation simulationFor(UUID playerId, String movement) {
         CapePhysics.Simulation simulation = simulations.get(playerId);
         return simulation != null && movement.equals(simulationModes.get(playerId)) ? simulation : null;
      }

      private static void applyMovement(CapePhysics.Simulation simulation, float dx, float dy, float dz) {
         if (simulation instanceof CapePhysics.StickSimulation stick) {
            stick.applyMovement(dx, dy, dz);
         } else if (simulation instanceof CapePhysics.StickSimulation3d threeD) {
            threeD.applyMovement(dx, dy, dz);
         } else if (simulation instanceof CapePhysics.StickSimulationDungeons dungeons) {
            dungeons.applyMovement(dx, dy, dz);
         }
      }

      private static float windSwing(float relativePart) {
         long highlighted = System.currentTimeMillis() / 3L % 360L;
         return (float)(Math.sin(Math.toRadians((double)(relativePart * 360.0F - (float)highlighted))) * 6.0);
      }

      private static Cape selectedLocalCape() {
         return ModuleManager.get()
            .getByCategory(ModuleCategory.COSMETICS)
            .stream()
            .filter(Cape.class::isInstance)
            .map(Cape.class::cast)
            .filter(Module::isEnabled)
            .findFirst()
            .orElse(null);
      }

      private static boolean isMoving(AvatarRenderState state) {
         return state.walkAnimationSpeed > 0.02F;
      }

      private static Cape selectedRemoteCape(Player player) {
         String fileName = CapeSyncClient.remoteCape(player.getUUID());
         return fileName == null
            ? null
            : ModuleManager.get()
               .getByCategory(ModuleCategory.COSMETICS)
               .stream()
               .filter(Cape.class::isInstance)
               .map(Cape.class::cast)
               .filter(cape -> cape.fileName().equals(fileName))
               .findFirst()
               .orElse(null);
      }
   }

   private static final class CatalogLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
      private static final boolean DEBUG = Boolean.getBoolean("octoclient.debugCosmetics");
      private static volatile long lastReport;
      private static final Set<String> drawn = new HashSet<>();
      private static final Map<String, Long> lastFailure = new HashMap<>();

      private CatalogLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
         super(parent);
      }

      public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float limbSwing, float limbSwingAmount) {
         CosmeticLoadout loadout = CosmeticLayers.loadoutOf(state);
         List<CosmeticCatalog.Entry> entries = CosmeticCatalog.fromSelection(loadout.catalogSelection());
         long now = System.currentTimeMillis();
         if (DEBUG && now - lastReport > 5000L) {
            lastReport = now;
            Minecraft minecraft = Minecraft.getInstance();
            System.out
               .println(
                  "[OctoClient] Katalog-Render: local="
                     + CosmeticLayers.isLocalPlayer(state)
                     + " stateId="
                     + state.id
                     + " playerId="
                     + (minecraft.player == null ? -1 : minecraft.player.getId())
                     + " teile="
                     + entries.size()
                     + " auswahl='"
                     + loadout.catalogSelection()
                     + "'"
               );
         }

         for (CosmeticCatalog.Entry entry : entries) {
            try {
               CatalogCosmeticRenderer.render(entry, this.getParentModel(), pose, collector, light, state);
               if (CosmeticLayers.isLocalPlayer(state) && drawn.add(entry.type())) {
                  System.out.println("[OctoClient] Kosmetik-Teil: " + entry.type() + " " + entry.name() + " -> " + CatalogCosmeticRenderer.describe(entry));
               }
            } catch (RuntimeException var15) {
               Long last = lastFailure.get(entry.type());
               if (last == null || now - last > 5000L) {
                  lastFailure.put(entry.type(), now);
                  System.out.println("[OctoClient] Kosmetik-Fehler beim Zeichnen (" + entry.type() + " " + entry.name() + "): " + var15);
               }
            }
         }
      }
   }

   private static final class HaloLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
      private static float spin;
      private static long lastNanos;

      private HaloLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
         super(parent);
      }

      public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float limbSwing, float limbSwingAmount) {
         Halo halo = ModuleManager.get().byName("Halo", Halo.class).orElse(null);
         CosmeticLoadout loadout = CosmeticLayers.loadoutOf(state);
         if (halo != null && loadout.halo()) {
            boolean localPlayer = CosmeticLayers.isLocalPlayer(state);
            float size = localPlayer ? halo.size.getFloat() : 1.0F;
            int color = loadout.haloColor();
            int orbs = localPlayer ? halo.orbs.getInt() : 4;
            float haloSpeed = localPlayer ? halo.speed.getFloat() : 1.0F;
            long now = System.nanoTime();
            float dt = lastNanos == 0L ? 0.016F : Math.min(0.1F, (float)(now - lastNanos) / 1.0E9F);
            lastNanos = now;
            spin += dt * haloSpeed * 1.1F;
            pose.pushPose();
            this.getParentModel().head.translateAndRotate(pose);
            float ringY = -0.72F + (localPlayer ? halo.heightOffset.getFloat() / 16.0F : 0.0F);
            float radius = 5.0F * size / 16.0F;
            int beads = 20;
            float bead = 0.85F * size / 16.0F;

            for (int i = 0; i < beads; i++) {
               double angle = (double)spin * 0.35 + (double)i * ((Math.PI * 2) / (double)beads);
               float bx = (float)Math.cos(angle) * radius;
               float bz = (float)Math.sin(angle) * radius;
               float h = bead * 0.55F;
               pose.pushPose();
               pose.translate(bx, ringY, bz);
               pose.mulPose(Axis.YP.rotation((float)(-angle)));
               collector.submitCustomGeometry(
                  pose,
                  RenderTypes.entityTranslucentEmissive(CosmeticLayers.WHITE),
                  (p, vc) -> CosmeticLayers.box(vc, p, color, light, -bead, -h, -h * 0.5F, bead, h, h * 0.5F)
               );
               pose.popPose();
            }

            for (int i = 0; i < orbs; i++) {
               double angle = (double)spin + (double)i * ((Math.PI * 2) / (double)Math.max(1, orbs));
               float ox = (float)Math.cos(angle) * radius * 1.08F;
               float oz = (float)Math.sin(angle) * radius * 1.08F;
               float bobY = halo.bob.isEnabled() ? 0.05625F * (float)Math.sin((double)spin * 2.2 + (double)i * 1.4) : 0.0F;
               float oy = ringY + bobY;
               float s = 0.040625F * (0.85F + 0.15F * size);
               collector.submitCustomGeometry(
                  pose,
                  RenderTypes.entityTranslucentEmissive(CosmeticLayers.WHITE),
                  (p, vc) -> CosmeticLayers.box(vc, p, color, light, ox - s, oy - s, oz - s, ox + s, oy + s, oz + s)
               );
            }

            pose.popPose();
         }
      }
   }

   private static final class HatLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
      private HatLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
         super(parent);
      }

      public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float limbSwing, float limbSwingAmount) {
         Hat hat = ModuleManager.get().byName("Hat", Hat.class).orElse(null);
         CosmeticLoadout loadout = CosmeticLayers.loadoutOf(state);
         if (hat != null && loadout.hat()) {
            HatDesigns.Design design = HatDesigns.byName(loadout.hatDesign());
            if (design != null) {
               pose.pushPose();
               this.getParentModel().head.translateAndRotate(pose);
               pose.translate(0.0F, -0.05625F, 0.0F);
               if (CosmeticLayers.isLocalPlayer(state)) {
                  float designHeight = ModuleManager.get()
                     .byName(loadout.hatDesign())
                     .filter(HatDesign.class::isInstance)
                     .map(module -> ((HatDesign)module).heightOffset.getFloat())
                     .orElseGet(() -> CosmeticHeight.active(Hat.class));
                  pose.translate(0.0F, designHeight / 16.0F, 0.0F);
               }

               if (design.name().equalsIgnoreCase("Amethyst Halo") || design.name().equalsIgnoreCase("Christmas Halo")) {
                  pose.translate(0.0F, -0.35F, 0.0F);
               } else if (design.name().equalsIgnoreCase("Black Onyx Halo")
                  || design.name().equalsIgnoreCase("Purple Obsidian Halo")
                  || design.name().equalsIgnoreCase("White Crystal Halo")) {
                  pose.translate(0.0F, -0.26F, 0.0F);
               }

               WingModelRenderer.render(design, this.getParentModel().head, pose, collector, light, state.ageInTicks / 20.0F);
               pose.popPose();
            } else {
               boolean localPlayer = CosmeticLayers.isLocalPlayer(state);
               float s = localPlayer ? hat.size.getFloat() : 1.0F;
               int color = loadout.hatColor();
               pose.pushPose();
               this.getParentModel().head.translateAndRotate(pose);
               if (CosmeticLayers.isLocalPlayer(state)) {
                  pose.translate(0.0F, hat.heightOffset.getFloat() / 16.0F, 0.0F);
               }

               collector.submitCustomGeometry(
                  pose,
                  RenderTypes.entitySolid(CosmeticLayers.WHITE),
                  (p, vc) -> CosmeticLayers.box(vc, p, color, light, -4.3F * s / 16.0F, -0.65F, -4.3F * s / 16.0F, 4.3F * s / 16.0F, -0.4875F, 4.3F * s / 16.0F)
               );
               pose.popPose();
            }
         }
      }
   }

   private static final class WingsLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
      private static float phase;
      private static long lastNanos;

      private static Wings selectedWings() {
         return ModuleManager.get()
            .getByCategory(ModuleCategory.COSMETICS)
            .stream()
            .filter(Wings.class::isInstance)
            .map(Wings.class::cast)
            .filter(Module::isEnabled)
            .findFirst()
            .orElse(null);
      }

      private WingsLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
         super(parent);
      }

      public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float limbSwing, float limbSwingAmount) {
         boolean localPlayer = CosmeticLayers.isLocalPlayer(state);
         CosmeticLoadout loadout = CosmeticLayers.loadoutOf(state);
         String designName = loadout.wings();
         if (!designName.isEmpty()) {
            WingDesigns.Design design = WingDesigns.byName(designName);
            if (design != null) {
               float designSpeed = 1.0F;
               if (localPlayer) {
                  Wings localWings = selectedWings();
                  if (localWings != null) {
                     designSpeed = localWings.speed.getFloat();
                  }
               }

               pose.pushPose();
               this.getParentModel().body.translateAndRotate(pose);
               pose.translate(0.0F, 0.0F, 0.034375F);
               if (localPlayer) {
                  Wings local = selectedWings();
                  if (local != null) {
                     pose.translate(0.0F, local.heightOffset.getFloat() / 16.0F, 0.0F);
                  }
               }

               float idle = state.ageInTicks;
               pose.mulPose(new Quaternionf().rotateZ((float)Math.sin((double)(idle * 0.08F)) * 0.03F));
               pose.mulPose(new Quaternionf().rotateX(0.02F + (float)Math.cos((double)(idle * 0.055F)) * 0.015F));
               float var10005 = state.ageInTicks / 20.0F;
               WingModelRenderer.render(design, this.getParentModel().body, pose, collector, light, var10005 * designSpeed);
               pose.popPose();
            } else {
               Wings wings = localPlayer ? selectedWings() : null;
               if (wings != null) {
                  float span = wings.span.getFloat();
                  float len = wings.length.getFloat();
                  float amp = wings.flap.getFloat();
                  float speed = wings.speed.getFloat();
                  int color = wings.color.getValue();
                  boolean bee = wings.isBeeStyle();
                  float sizeMul = bee ? 0.68F : 1.0F;
                  int blades = bee ? 3 : 5;
                  long now = System.nanoTime();
                  float dt = lastNanos == 0L ? 0.016F : Math.min(0.1F, (float)(now - lastNanos) / 1.0E9F);
                  lastNanos = now;
                  phase += dt * (1.6F + 4.6F * speed);
                  float beat = (float)Math.sin((double)phase) * amp;
                  pose.pushPose();
                  this.getParentModel().body.translateAndRotate(pose);
                  pose.translate(0.0F, wings.heightOffset.getFloat() / 16.0F, 0.0F);
                  pose.translate(0.0F, 0.0875F, 0.2875F);

                  for (int side = -1; side <= 1; side += 2) {
                     pose.pushPose();
                     pose.mulPose(Axis.YP.rotation((float)(-side) * 0.42F));
                     pose.mulPose(Axis.ZP.rotation((float)side * (-0.05F + 0.16F * beat)));

                     for (int i = 0; i < blades; i++) {
                        pose.pushPose();
                        pose.mulPose(Axis.ZP.rotation((float)side * 0.12F * (float)i));
                        float bladeLen = (5.0F + 2.6F * (float)i) * len * span * sizeMul / 16.0F;
                        float halfH = (2.2F - 0.18F * (float)i) / 16.0F;
                        float halfZ = (0.9F - 0.12F * (float)i) / 16.0F;
                        float root = -0.03125F;
                        float xa = Math.min((float)side * -0.03125F, (float)side * bladeLen);
                        float xb = Math.max((float)side * -0.03125F, (float)side * bladeLen);
                        int bladeColor = bee && i == blades - 1 ? CosmeticLayers.shade(color, 0.25F) : color;
                        collector.submitCustomGeometry(
                           pose,
                           RenderTypes.entityTranslucentEmissive(CosmeticLayers.WHITE),
                           (p, vc) -> CosmeticLayers.box(vc, p, bladeColor, light, xa, -halfH, -halfZ, xb, halfH, halfZ)
                        );
                        pose.popPose();
                     }

                     pose.popPose();
                  }

                  pose.popPose();
               }
            }
         }
      }
   }
}
