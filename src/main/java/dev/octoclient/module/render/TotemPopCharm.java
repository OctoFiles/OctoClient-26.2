package dev.octoclient.module.render;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.octoclient.mixin.ModelPartCubesAccessor;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** TotemPopChams style ghost player models shown where a player popped a totem. */
public class TotemPopCharm extends Module {
   private static final int LIGHT = 15728880;
   private static final Set<CapturedPlayer> POSITIONS = Collections.newSetFromMap(new ConcurrentHashMap<>());
   private static TotemPopCharm instance;

   private final BooleanSetting showOwnPops = new BooleanSetting("Show Own Pops", "Also show a ghost when you pop your own totem", false);
   private final BooleanSetting fadeOut = new BooleanSetting("Fade Out", "Fade the ghost out over its lifetime", true);
   private final NumberSetting fadeTime = new NumberSetting("Fade Time", "Lifetime of the ghost in ticks", 50.0, 0.0, 250.0, 1.0);
   private final BooleanSetting disperse = new BooleanSetting("Disperse", "Body parts drift apart as the ghost fades", false);
   private final NumberSetting disperseSpeed = new NumberSetting("Disperse Speed", "Speed at which the body parts drift apart", 1.5, 0.0, 10.0, 0.5);
   private final NumberSetting disperseDistance = new NumberSetting("Disperse Distance", "Maximum distance the body parts drift apart", 1.0, 0.0, 8.0, 0.1);
   private final BooleanSetting filledModelEnabled = new BooleanSetting("Filled Model", "Render a filled translucent player model", true);
   private final ColorSetting filledColor = new ColorSetting("Fill Color", "Color for the filled ghost model", 0x968900FF);
   private final BooleanSetting wireframeEnabled = new BooleanSetting("Wireframe", "Render wireframe outlines around the body parts", true);
   private final ColorSetting wireframeColor = new ColorSetting("Wireframe Color", "Color for the wireframe outline", 0x966400FF);
   private final NumberSetting wireframeThickness = new NumberSetting("Wireframe Thickness", "Line thickness of the wireframe", 2.0, 0.0, 5.0, 0.1);

   public TotemPopCharm() {
      super("Totem Pop Charm", "TotemPopChams style ghost player models when a totem pops", ModuleCategory.RENDER, 'T');
      this.addSetting(this.showOwnPops);
      this.addSetting(this.fadeOut);
      this.addSetting(this.fadeTime);
      this.addSetting(this.disperse);
      this.addSetting(this.disperseSpeed);
      this.addSetting(this.disperseDistance);
      this.addSetting(this.filledModelEnabled);
      this.addSetting(this.filledColor);
      this.addSetting(this.wireframeEnabled);
      this.addSetting(this.wireframeColor);
      this.addSetting(this.wireframeThickness);
      instance = this;
      this.setEnabled(true);
      ClientTickEvents.END_CLIENT_TICK.register(TotemPopCharm::tick);
   }

   /** Called from the ClientPacketListener mixin when an entity event packet arrives. */
   public static void onEntityEvent(ClientboundEntityEventPacket packet) {
      TotemPopCharm module = instance;
      if (module == null || !module.isEnabled() || packet == null) {
         return;
      }
      Minecraft client = Minecraft.getInstance();
      if (client.level == null || packet.getEventId() != EntityEvent.PROTECTED_FROM_DEATH) {
         return;
      }
      if (packet.getEntity(client.level) instanceof Player player && (module.showOwnPops.isEnabled() || player != client.player)) {
         POSITIONS.add(new CapturedPlayer(client.level, player));
      }
   }

   private static void tick(Minecraft client) {
      TotemPopCharm module = instance;
      if (module == null) {
         return;
      }
      if (client.level == null) {
         POSITIONS.clear();
         return;
      }
      if (!module.isEnabled()) {
         return;
      }
      int lifeTime = module.fadeTime.getInt();
      for (CapturedPlayer ghost : POSITIONS) {
         ghost.tickAge(lifeTime);
      }
   }

   /** Called from the LevelRenderer mixin to submit the ghost models. */
   public static void renderWorld(PoseStack poseStack, SubmitNodeCollector collector, DeltaTracker deltaTracker) {
      TotemPopCharm module = instance;
      if (module == null || !module.isEnabled() || POSITIONS.isEmpty()) {
         return;
      }
      Minecraft client = Minecraft.getInstance();
      if (client.level == null || client.player == null || deltaTracker == null) {
         return;
      }
      float delta = deltaTracker.getGameTimeDeltaPartialTick(true);
      for (CapturedPlayer ghost : POSITIONS) {
         if (ghost.level() != client.level) {
            continue;
         }
         ChamState state = module.computeState(ghost, delta);
         if (state.renderFillModel) {
            module.renderPlayerModel(poseStack, collector, ghost, state);
         }
         if (state.renderWireframe) {
            module.renderWireframe(poseStack, collector, ghost, state);
         }
      }
   }

   private ChamState computeState(CapturedPlayer player, float delta) {
      ChamState state = new ChamState();
      state.renderFillModel = this.filledModelEnabled.isEnabled();
      state.renderWireframe = this.wireframeEnabled.isEnabled();
      state.disperse = this.disperse.isEnabled();
      state.disperseMaxDistance = this.disperseDistance.getValue();
      double speed = this.disperseSpeed.getValue();
      double lifeTime = this.fadeTime.getValue();
      state.filledColor = this.filledColor.getValue();
      state.wireframeColor = this.wireframeColor.getValue();
      state.wireframeThickness = this.wireframeThickness.getValue();
      state.displacementAmount = displacement(player, delta, state.disperse, state.disperseMaxDistance, speed);
      state.alpha = alpha(player, delta, this.fadeOut.isEnabled(), lifeTime, state.disperse, state.disperseMaxDistance, state.displacementAmount);
      return state;
   }

   private static float displacement(CapturedPlayer player, float delta, boolean disperse, double maxDistance, double speed) {
      float s = Math.max(0.0f, player.tickCount - 1 + delta);
      float ss = (float)Mth.clamp(speed, 1.0, 10.0);
      float sm = (float)(Math.pow(ss / 10.0f, 2.0) * 2.0);
      return disperse ? (float)Math.min(s * sm, maxDistance) : 0.0f;
   }

   private static float alpha(
      CapturedPlayer player, float delta, boolean fadeOut, double lifeTime, boolean disperse, double maxDistance, float displacementAmount
   ) {
      if (!fadeOut) {
         return 1.0f;
      }
      float s = Math.max(0.0f, player.tickCount - 1 + delta);
      float f = (float)(lifeTime * 0.8);
      float life = 1.0f;
      if (s >= f) {
         float remaining = (float)(lifeTime - f);
         life = remaining <= 0.0f ? 0.0f : (float)(1.0 - (s - f) / remaining);
      }
      float d = 1.0f;
      if (disperse) {
         d = maxDistance <= 0.0 ? 0.0f : (float)(1.0 - displacementAmount / maxDistance);
      }
      return Mth.clamp(life * d, 0.0f, 1.0f);
   }

   private void renderPlayerModel(PoseStack matrices, SubmitNodeCollector collector, CapturedPlayer player, ChamState state) {
      this.setupAndPush(matrices, player);
      PlayerModel model = player.model;
      player.hideOuterLayers();
      this.applyFlyingTransforms(player, matrices);
      int color = alphaColor(state.filledColor, state.alpha);
      RenderType fillType = RenderTypes.debugFilledBox();
      if (!state.disperse) {
         collector.submitCustomGeometry(matrices, fillType, (pose, buffer) -> {
            PoseStack stack = new PoseStack();
            stack.last().set(pose);
            model.renderToBuffer(stack, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);
         });
      } else {
         for (BodyPart part : BodyPart.values()) {
            Vec3 pos = partDisplacement(player, part, state);
            matrices.pushPose();
            matrices.translate(pos.x(), pos.y(), pos.z());
            collector.submitCustomGeometry(matrices, fillType, (pose, buffer) -> {
               PoseStack stack = new PoseStack();
               stack.last().set(pose);
               renderModelPart(model, part, stack, buffer, color);
            });
            matrices.popPose();
         }
      }
      matrices.popPose();
   }

   private void renderWireframe(PoseStack matrices, SubmitNodeCollector collector, CapturedPlayer player, ChamState state) {
      this.setupAndPush(matrices, player);
      PlayerModel model = player.model;
      player.hideOuterLayers();
      this.applyFlyingTransforms(player, matrices);
      int color = alphaColor(state.wireframeColor, state.alpha);
      double thickness = state.wireframeThickness;
      RenderType wireType = RenderTypes.lines();
      for (BodyPart part : BodyPart.values()) {
         Vec3 disp = partDisplacement(player, part, state);
         matrices.pushPose();
         matrices.translate(disp.x(), disp.y(), disp.z());
         collector.submitCustomGeometry(matrices, wireType, (pose, buffer) -> {
            PoseStack stack = new PoseStack();
            stack.last().set(pose);
            renderWireframePart(model, part, stack, buffer, color, thickness);
         });
         matrices.popPose();
      }
      matrices.popPose();
   }

   private static int alphaColor(int baseColor, float alphaMultiplier) {
      int newAlpha = Mth.clamp((int)(((baseColor >> 24) & 0xFF) * alphaMultiplier), 0, 255);
      return newAlpha << 24 | baseColor & 0xFFFFFF;
   }

   private static void renderModelPart(PlayerModel model, BodyPart part, PoseStack matrices, VertexConsumer buffer, int color) {
      switch (part) {
         case HEAD -> model.head.render(matrices, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);
         case BODY -> model.body.render(matrices, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);
         case LEFT_ARM -> model.leftArm.render(matrices, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);
         case RIGHT_ARM -> model.rightArm.render(matrices, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);
         case LEFT_LEG -> model.leftLeg.render(matrices, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);
         case RIGHT_LEG -> model.rightLeg.render(matrices, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);
      }
   }

   private static void renderWireframePart(
      PlayerModel model, BodyPart part, PoseStack matrices, VertexConsumer buffer, int color, double thickness
   ) {
      switch (part) {
         case HEAD -> extractWireframe(model.head, matrices, buffer, color, thickness);
         case BODY -> extractWireframe(model.body, matrices, buffer, color, thickness);
         case LEFT_ARM -> extractWireframe(model.leftArm, matrices, buffer, color, thickness);
         case RIGHT_ARM -> extractWireframe(model.rightArm, matrices, buffer, color, thickness);
         case LEFT_LEG -> extractWireframe(model.leftLeg, matrices, buffer, color, thickness);
         case RIGHT_LEG -> extractWireframe(model.rightLeg, matrices, buffer, color, thickness);
      }
   }

   private static void extractWireframe(ModelPart part, PoseStack matrices, VertexConsumer buffer, int color, double lineWidth) {
      matrices.pushPose();
      part.translateAndRotate(matrices);
      Matrix4f matrix = matrices.last().pose();
      List<ModelPart.Cube> cubes = ((ModelPartCubesAccessor)(Object)part).octoclient$getCubes();
      for (ModelPart.Cube cuboid : cubes) {
         float minX = cuboid.minX / 16.0f;
         float minY = cuboid.minY / 16.0f;
         float minZ = cuboid.minZ / 16.0f;
         float maxX = cuboid.maxX / 16.0f;
         float maxY = cuboid.maxY / 16.0f;
         float maxZ = cuboid.maxZ / 16.0f;
         boxLines(buffer, matrix, (float)lineWidth, minX, minY, minZ, maxX, maxY, maxZ, color);
      }
      matrices.popPose();
   }

   private static void boxLines(
      VertexConsumer buffer,
      Matrix4f matrix,
      float lineWidth,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      int color
   ) {
      Vector3f[] vertices = new Vector3f[]{
         new Vector3f(x1, y1, z1),
         new Vector3f(x2, y1, z1),
         new Vector3f(x2, y2, z1),
         new Vector3f(x1, y2, z1),
         new Vector3f(x1, y1, z2),
         new Vector3f(x2, y1, z2),
         new Vector3f(x2, y2, z2),
         new Vector3f(x1, y2, z2)
      };
      int[][] edges = new int[][]{{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
      int a = color >> 24 & 0xFF;
      int r = color >> 16 & 0xFF;
      int g = color >> 8 & 0xFF;
      int b = color & 0xFF;
      for (int[] edge : edges) {
         Vector3f from = vertices[edge[0]];
         Vector3f to = vertices[edge[1]];
         Vector3f normal = new Vector3f(to).sub(from).normalize();
         buffer.addVertex(matrix, from.x, from.y, from.z)
            .setColor(r, g, b, a)
            .setLineWidth(lineWidth)
            .setNormal(normal.x, normal.y, normal.z);
         buffer.addVertex(matrix, to.x, to.y, to.z)
            .setColor(r, g, b, a)
            .setLineWidth(lineWidth)
            .setNormal(normal.x, normal.y, normal.z);
      }
   }

   private static Vec3 partDisplacement(CapturedPlayer player, BodyPart part, ChamState state) {
      if (!state.disperse) {
         return Vec3.ZERO;
      }
      UUID uuid = player.getUUID();
      long seed = uuid.getMostSignificantBits() ^ uuid.getLeastSignificantBits() ^ part.ordinal();
      RandomSource rand = RandomSource.create(seed);
      Vec3 base = switch (part) {
         case HEAD -> new Vec3(0.0, -1.0, 0.0);
         case BODY -> Vec3.ZERO;
         case LEFT_ARM -> new Vec3(1.0, 0.0, 0.0);
         case RIGHT_ARM -> new Vec3(-1.0, 0.0, 0.0);
         case LEFT_LEG -> new Vec3(0.3, 1.0, 0.0);
         case RIGHT_LEG -> new Vec3(-0.3, 1.0, 0.0);
      };
      Vec3 noise = new Vec3((rand.nextDouble() - 0.5) * 0.5, (rand.nextDouble() - 0.5) * 0.5, (rand.nextDouble() - 0.5) * 0.5);
      return base.add(noise).normalize().scale(state.disperseMaxDistance);
   }

   private void setupAndPush(PoseStack stack, CapturedPlayer player) {
      stack.pushPose();
      Vec3 camera = Minecraft.getInstance().getEntityRenderDispatcher().camera.position();
      stack.translate(player.getX() - camera.x, player.getY() - camera.y, player.getZ() - camera.z);
      stack.mulPose(Axis.YP.rotationDegrees(180.0f - player.yBodyRot));
      stack.scale(-1.0f, -1.0f, 1.0f);
      stack.scale(1.6f / 2.0f, 1.8f / 2.0f, 1.6f / 2.0f);
      stack.translate(0.0f, -1.5f, 0.0f);
   }

   private void applyFlyingTransforms(CapturedPlayer player, PoseStack stack) {
      if (!player.autoSpinAttack) {
         stack.mulPose(Axis.XP.rotationDegrees(player.glidingProcess * (90.0f - player.statePitch)));
      }
      if (player.applyFlyingYRot) {
         stack.mulPose(Axis.YP.rotation(player.flyingRotation));
      }
   }

   private enum BodyPart {
      HEAD,
      BODY,
      LEFT_ARM,
      RIGHT_ARM,
      LEFT_LEG,
      RIGHT_LEG
   }

   private static final class ChamState {
      boolean renderFillModel;
      boolean renderWireframe;
      boolean disperse;
      double disperseMaxDistance;
      double wireframeThickness;
      int filledColor;
      int wireframeColor;
      float displacementAmount;
      float alpha;
   }

   static final class CapturedPlayer extends RemotePlayer {
      private static final AtomicInteger NEXT_ID = new AtomicInteger();
      public float statePitch;
      public float glidingProcess;
      public float flyingRotation;
      public float animPos;
      public PlayerModel model;
      public AvatarRenderState state;
      public boolean autoSpinAttack;
      public boolean applyFlyingYRot;

      CapturedPlayer(ClientLevel world, Player original) {
         super(world, new GameProfile(UUID.randomUUID(), "Captured Player"));
         this.setId(NEXT_ID.decrementAndGet());
         this.copyPosition(original);
         this.xo = original.xo;
         this.yo = original.yo;
         this.zo = original.zo;
         this.yRotO = original.yRotO;
         this.xRotO = original.xRotO;
         this.walkAnimation.setSpeed(original.walkAnimation.speed());
         this.animPos = original.walkAnimation.position();
         Minecraft client = Minecraft.getInstance();
         this.state = (AvatarRenderState)client.getEntityRenderDispatcher().getRenderer(this).createRenderState(this, 0.0f);
         this.state.attackTime = original.attackAnim;
         this.state.isDiscrete = original.isShiftKeyDown();
         this.state.fallFlyingTimeInTicks = original.getFallFlyingTicks();
         this.flyingRotation = this.state.flyingYRot;
         this.statePitch = this.state.xRot;
         this.glidingProcess = this.state.fallFlyingScale();
         this.autoSpinAttack = this.state.isAutoSpinAttack;
         this.applyFlyingYRot = this.state.shouldApplyFlyingYRot;
         PlayerModel originalModel = (PlayerModel)((LivingEntityRenderer<?, ?, ?>)client.getEntityRenderDispatcher().getRenderer(original)).getModel();
         this.model = new PlayerModel(client.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
         copyModelPartTransform(this.model.head, originalModel.head);
         copyModelPartTransform(this.model.hat, originalModel.hat);
         copyModelPartTransform(this.model.body, originalModel.body);
         copyModelPartTransform(this.model.leftArm, originalModel.leftArm);
         copyModelPartTransform(this.model.rightArm, originalModel.rightArm);
         copyModelPartTransform(this.model.leftLeg, originalModel.leftLeg);
         copyModelPartTransform(this.model.rightLeg, originalModel.rightLeg);
         this.yBodyRot = original.yBodyRot;
         this.yBodyRotO = original.yBodyRotO;
         this.yHeadRot = original.yHeadRot;
         this.yHeadRotO = original.yHeadRotO;
         this.attackAnim = original.attackAnim;
         this.swingTime = original.swingTime;
         this.setShiftKeyDown(original.isShiftKeyDown());
         this.setPose(original.getPose());
      }

      public void hideOuterLayers() {
         this.state.showLeftPants = false;
         this.state.showRightPants = false;
         this.state.showLeftSleeve = false;
         this.state.showRightSleeve = false;
         this.state.showJacket = false;
         this.state.showHat = false;
         this.model.leftPants.visible = false;
         this.model.rightPants.visible = false;
         this.model.leftSleeve.visible = false;
         this.model.rightSleeve.visible = false;
         this.model.jacket.visible = false;
         this.model.hat.visible = false;
      }

      private static void copyModelPartTransform(ModelPart target, ModelPart source) {
         target.xRot = source.xRot;
         target.yRot = source.yRot;
         target.zRot = source.zRot;
         target.x = source.x;
         target.y = source.y;
         target.z = source.z;
         target.xScale = source.xScale;
         target.yScale = source.yScale;
         target.zScale = source.zScale;
      }

      public void tickAge(int lifeTime) {
         this.tickCount++;
         if (this.tickCount >= lifeTime) {
            this.remove(Entity.RemovalReason.DISCARDED);
            POSITIONS.remove(this);
         }
      }

      @Override
      public boolean isSpectator() {
         return false;
      }

      @Override
      public boolean isCreative() {
         return false;
      }

      @Override
      public boolean isPushable() {
         return false;
      }

      @Override
      public boolean canBeCollidedWith(Entity entity) {
         return false;
      }

      @Override
      public boolean canCollideWith(Entity other) {
         return false;
      }
   }
}
