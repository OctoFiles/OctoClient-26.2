package xyz.angames.astolfoclient.client.module.modules.render;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import xyz.angames.astolfoclient.client.config.ThemeManager;
import xyz.angames.astolfoclient.client.module.Module;
import xyz.angames.astolfoclient.client.module.setting.BooleanSetting;
import xyz.angames.astolfoclient.client.module.setting.ModeSetting;
import xyz.angames.astolfoclient.client.module.setting.NumberSetting;
import xyz.angames.astolfoclient.client.module.setting.Setting;
import xyz.angames.astolfoclient.client.render.compat.BufferRenderer;
import xyz.angames.astolfoclient.client.render.compat.RenderSystem;
import xyz.angames.astolfoclient.client.render.compat.ShaderProgramKeys;
import xyz.angames.astolfoclient.client.render.compat.Tesselator;

@Environment(EnvType.CLIENT)
public class DashTrailModule extends Module {
   public static DashTrailModule INSTANCE;
   private static final Identifier DASH_BLOOM = Identifier.fromNamespaceAndPath("astolfoclient", "textures/effects/dashtrail/dashbloom.png");
   private static final int MAX_CUBICS = 1000;
   private final Minecraft mc = Minecraft.getInstance();
   public final BooleanSetting firstPerson = new BooleanSetting("First Person", false);
   public final ModeSetting colorMode = new ModeSetting("Color", "Client", "Client", "Rainbow");
   public final BooleanSetting motionsSmoothing = new BooleanSetting("Motion Smoothing", false);
   public final BooleanSetting dashDots = new BooleanSetting("Sparks", true);
   public final BooleanSetting lighting = new BooleanSetting("Lighting", true);
   public final NumberSetting dashLength = new NumberSetting("Length", 0.75, 0.5, 2.0, 0.05);
   private final List<Identifier> dashCubicTextures = new ArrayList<>();
   private final List<List<Identifier>> dashCubicAnimatedTextures = new ArrayList<>();
   private final List<DashTrailModule.DashCubic> dashCubics = new ArrayList<>();
   private final Random random = new Random(1234567891L);
   private Vec3 prevPlayerPos = null;

   public DashTrailModule() {
      super("DashTrail", "Dash trail behind player", Module.Category.RENDER);
      INSTANCE = this;
      this.addSettings(new Setting[]{this.firstPerson, this.colorMode, this.motionsSmoothing, this.dashDots, this.lighting, this.dashLength});
      this.loadTextures();
      LevelRenderEvents.END_MAIN.register(this::onRender3D);
   }

   private void loadTextures() {
      for (int i = 1; i <= 21; i++) {
         this.dashCubicTextures.add(Identifier.fromNamespaceAndPath("astolfoclient", "textures/effects/dashtrail/dashcubics/dashcubic" + i + ".png"));
      }

      int[] groupCounts = new int[]{11, 23, 32, 16, 32};

      for (int g = 0; g < groupCounts.length; g++) {
         ArrayList<Identifier> group = new ArrayList<>();

         for (int f = 1; f <= groupCounts[g]; f++) {
            group.add(
               Identifier.fromNamespaceAndPath("astolfoclient", "textures/effects/dashtrail/dashcubics/group_dashs/group" + (g + 1) + "/dashcubic" + f + ".png")
            );
         }

         this.dashCubicAnimatedTextures.add(group);
      }
   }

   private int getColorDashCubic() {
      String var1 = this.colorMode.get();

      return switch (var1) {
         case "Rainbow" -> Color.getHSBColor((float)(System.currentTimeMillis() % 1000L) / 1000.0F, 0.8F, 1.0F).getRGB();
         case "Client" -> ThemeManager.getThemedColor("DashTrail", 0L);
         default -> ThemeManager.getThemedColor("DashTrail", 0L);
      };
   }

   private static int swapAlpha(int color, float alpha) {
      return color & 16777215 | Mth.clamp((int)alpha, 0, 255) << 24;
   }

   private static int toDark(int color, float factor) {
      int a = color >> 24 & 0xFF;
      return (int)((float)(color >> 16 & 0xFF) / 255.0F * factor * 255.0F) << 16
         | (int)((float)(color >> 8 & 0xFF) / 255.0F * factor * 255.0F) << 8
         | (int)((float)(color & 0xFF) / 255.0F * factor * 255.0F)
         | a << 24;
   }

   private static int getOverallColorFrom(int c1, int c2, float f) {
      f = Mth.clamp(f, 0.0F, 1.0F);
      int r = (int)((float)(c1 >> 16 & 0xFF) + (float)((c2 >> 16 & 0xFF) - (c1 >> 16 & 0xFF)) * f);
      int g = (int)((float)(c1 >> 8 & 0xFF) + (float)((c2 >> 8 & 0xFF) - (c1 >> 8 & 0xFF)) * f);
      int b = (int)((float)(c1 & 0xFF) + (float)((c2 & 0xFF) - (c1 & 0xFF)) * f);
      int a = (int)((float)(c1 >> 24 & 0xFF) + (float)((c2 >> 24 & 0xFF) - (c1 >> 24 & 0xFF)) * f);
      return a << 24 | r << 16 | g << 8 | b;
   }

   private static float easeInOutQuadWave(float t) {
      return t < 0.5F ? 2.0F * t * t : 1.0F - (-2.0F * t + 2.0F) * (-2.0F * t + 2.0F) / 2.0F;
   }

   private static void addVertex(BufferBuilder bb, Matrix4f matrix, float x, float y, float z, float u, float v, int color) {
      bb.addVertex(matrix, x, y, z).setUv(u, v).setColor(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, color >> 24 & 0xFF);
   }

   private static void bufferEnd(BufferBuilder bb) {
      BufferRenderer.drawWithGlobalProgram(bb.buildOrThrow());
   }

   @Override
   public void onTick() {
      if (this.isEnabled() && this.mc.level != null && this.mc.player != null) {
         for (int i = this.dashCubics.size() - 1; i >= 0; i--) {
            DashTrailModule.DashCubic c = this.dashCubics.get(i);
            if (c.getTimePC() >= 1.0F && c.alphaTarget != 0.0F) {
               c.alphaTarget = 0.0F;
            }

            if (c.getTimePC() >= 1.0F && c.alphaTarget == 0.0F && c.alphaValue < 0.02F) {
               this.dashCubics.remove(i);
            }
         }

         int size = this.dashCubics.size();

         for (int i = 0; i < size; i++) {
            DashTrailModule.DashCubic current = this.dashCubics.get(i);
            DashTrailModule.DashCubic next = this.motionsSmoothing.get() && i + 1 < size ? this.dashCubics.get(i + 1) : null;
            current.motionCubicProcess(next);
         }

         LocalPlayer player = this.mc.player;
         Vec3 currentPos = player.position();
         if (this.prevPlayerPos != null) {
            double dx = currentPos.x - this.prevPlayerPos.x;
            double dy = currentPos.y - this.prevPlayerPos.y;
            double dz = currentPos.z - this.prevPlayerPos.z;
            double entitySpeed = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double entitySpeedXZ = Math.sqrt(dx * dx + dz * dz);
            if (entitySpeedXZ >= 0.05) {
               int countMax = entitySpeed > 1.5 ? 4 : 2;
               boolean[] dashPops = this.getDashPops();

               for (int count = 0; count < countMax; count++) {
                  this.dashCubics
                     .add(
                        new DashTrailModule.DashCubic(
                           new DashTrailModule.DashBase(
                              this,
                              player,
                              0.04F,
                              new DashTrailModule.DashTexture(this, true),
                              (float)count / (float)countMax,
                              this.getRandomTimeAnimationPerTime()
                           ),
                           dashPops[0] || dashPops[1]
                        )
                     );
                  if (this.dashCubics.size() > 1000) {
                     this.dashCubics.remove(0);
                  }
               }
            }
         }

         this.prevPlayerPos = currentPos;
      }
   }

   private boolean[] getDashPops() {
      return new boolean[]{false, this.dashDots.get()};
   }

   private int getRandomTimeAnimationPerTime() {
      return (int)((float)(550 + this.random.nextInt(300)) * this.dashLength.getFloat());
   }

   private boolean hasChancedAnimatedTextureSet() {
      return this.random.nextInt(100) > 40;
   }

   public void onRender3D(LevelRenderContext event) {
      if (this.isEnabled() && !this.dashCubics.isEmpty()) {
         if (this.firstPerson.get() || !this.mc.options.getCameraType().isFirstPerson()) {
            float tickDelta = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
            float lightingPC = this.lighting.get() ? 1.0F : 0.0F;
            Camera camera = event.gameRenderer().mainCamera();
            Vec3 cam = camera.position();
            double camX = cam.x;
            double camY = cam.y;
            double camZ = cam.z;
            PoseStack matrices = event.poseStack();
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(BlendFactor.SRC_ALPHA, BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ZERO);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);

            for (DashTrailModule.DashCubic cubic : this.dashCubics) {
               double dz;
               double dy;
               double dx;
               if (!(cubic.alphaValue <= 0.05F)
                  && !(
                     (dx = cubic.getRenderPosX(tickDelta) - camX) * dx
                           + (dy = cubic.getRenderPosY(tickDelta) - camY) * dy
                           + (dz = cubic.getRenderPosZ(tickDelta) - camZ) * dz
                        > 2500.0
                  )) {
                  cubic.drawDash(matrices, tickDelta, false, 1.0F, lightingPC, camX, camY, camZ, camera);
               }
            }

            for (DashTrailModule.DashCubic cubicx : this.dashCubics) {
               double dz;
               double dy;
               double dx;
               if (!(cubicx.alphaValue <= 0.05F)
                  && !(
                     (dx = cubicx.getRenderPosX(tickDelta) - camX) * dx
                           + (dy = cubicx.getRenderPosY(tickDelta) - camY) * dy
                           + (dz = cubicx.getRenderPosZ(tickDelta) - camZ) * dz
                        > 2500.0
                  )) {
                  cubicx.drawDash(matrices, tickDelta, true, 1.0F, lightingPC, camX, camY, camZ, camera);
               }
            }

            if (this.dashDots.get()) {
               RenderSystem.setShaderTexture(0, DASH_BLOOM);
               BufferBuilder bb = Tesselator.getInstance().begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
               boolean drew = false;

               for (DashTrailModule.DashCubic cubicxx : this.dashCubics) {
                  if (!(cubicxx.alphaValue <= 0.05F) && !cubicxx.sparks.isEmpty()) {
                     float aPC = cubicxx.alphaValue;

                     for (DashTrailModule.DashSpark spark : cubicxx.sparks) {
                        float sparkAPC = easeInOutQuadWave(Mth.clamp((float)spark.alphaPC() * aPC, 0.0F, 1.0F));
                        if (!(sparkAPC <= 0.01F)) {
                           int c = getOverallColorFrom(cubicxx.color, swapAlpha(-1, (float)(cubicxx.color >> 24 & 0xFF)), 1.0F - sparkAPC);
                           c = swapAlpha(c, (float)(c >> 24 & 0xFF) * sparkAPC / 3.0F);
                           double rx = spark.getRenderPosX(tickDelta) + cubicxx.getRenderPosX(tickDelta) - camX;
                           double ry = spark.getRenderPosY(tickDelta) + cubicxx.getRenderPosY(tickDelta) - camY;
                           double rz = spark.getRenderPosZ(tickDelta) + cubicxx.getRenderPosZ(tickDelta) - camZ;
                           matrices.pushPose();
                           matrices.translate(rx, ry, rz);
                           matrices.mulPose(camera.rotation());
                           float sz = 0.06F * sparkAPC;
                           Matrix4f matrix = matrices.last().pose();
                           addVertex(bb, matrix, -sz, -sz, 0.0F, 0.0F, 1.0F, c);
                           addVertex(bb, matrix, sz, -sz, 0.0F, 1.0F, 1.0F, c);
                           addVertex(bb, matrix, sz, sz, 0.0F, 1.0F, 0.0F, c);
                           addVertex(bb, matrix, -sz, sz, 0.0F, 0.0F, 0.0F, c);
                           drew = true;
                           matrices.popPose();
                        }
                     }
                  }
               }

               if (drew) {
                  bufferEnd(bb);
               }
            }

            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
         }
      }
   }

   @Override
   public void onDisable() {
      this.dashCubics.clear();
      this.prevPlayerPos = null;
      super.onDisable();
   }

   @Environment(EnvType.CLIENT)
   private class DashBase {
      private final LivingEntity entity;
      private double motionX;
      private double motionY;
      private double motionZ;
      private double posX;
      private double posY;
      private double posZ;
      private double prevPosX;
      private double prevPosY;
      private double prevPosZ;
      private final int rMTime;
      private final DashTrailModule.DashTexture dashTexture;

      private DashBase(
         DashTrailModule dashTrailModule, LivingEntity entity, float speedDash, DashTrailModule.DashTexture dashTexture, float offsetTickPC, int rmTime
      ) {
         Objects.requireNonNull(DashTrailModule.this);
         super();
         this.rMTime = rmTime;
         this.entity = entity;
         this.motionX = entity.getX() - entity.xo;
         this.motionY = entity.getY() - entity.yo;
         this.motionZ = entity.getZ() - entity.zo;
         this.posX = entity.xo - this.motionX * (double)offsetTickPC + -0.0875 + 0.175 * Math.random();
         this.posY = entity.yo
            - this.motionY * (double)offsetTickPC
            + (double)(entity.getBbHeight() / 3.0F)
            + (double)(entity.getBbHeight() / 4.0F) * Math.random() * 0.7;
         this.posZ = entity.zo - this.motionZ * (double)offsetTickPC + -0.0875 + 0.175 * Math.random();
         this.prevPosX = this.posX;
         this.prevPosY = this.posY;
         this.prevPosZ = this.posZ;
         this.motionX *= (double)speedDash;
         this.motionY *= (double)speedDash;
         this.motionZ *= (double)speedDash;
         this.dashTexture = dashTexture;
      }
   }

   @Environment(EnvType.CLIENT)
   private class DashCubic {
      private float alphaValue;
      private float alphaTarget;
      private final long startTime;
      private final DashTrailModule.DashBase base;
      private final int color;
      private final List<DashTrailModule.DashSpark> sparks;
      private final boolean addDops;

      private DashCubic(DashTrailModule.DashBase base, boolean addDops) {
         Objects.requireNonNull(DashTrailModule.this);
         super();
         this.alphaValue = 1.0F;
         this.alphaTarget = 1.0F;
         this.startTime = System.currentTimeMillis();
         this.color = DashTrailModule.this.getColorDashCubic();
         this.sparks = new ArrayList<>();
         this.base = base;
         this.addDops = addDops;
      }

      private float getTimePC() {
         return Mth.clamp((float)(System.currentTimeMillis() - this.startTime) / (float)this.base.rMTime, 0.0F, 1.0F);
      }

      private double getRenderPosX(float tickDelta) {
         return this.base.prevPosX + (this.base.posX - this.base.prevPosX) * (double)tickDelta;
      }

      private double getRenderPosY(float tickDelta) {
         return this.base.prevPosY + (this.base.posY - this.base.prevPosY) * (double)tickDelta;
      }

      private double getRenderPosZ(float tickDelta) {
         return this.base.prevPosZ + (this.base.posZ - this.base.prevPosZ) * (double)tickDelta;
      }

      private void motionCubicProcess(DashTrailModule.DashCubic nextCubic) {
         float speed = 0.035F;
         this.alphaValue = this.alphaValue + (this.alphaTarget - this.alphaValue) * speed * 10.0F;
         if (Math.abs(this.alphaValue - this.alphaTarget) < 0.01F) {
            this.alphaValue = this.alphaTarget;
         }

         this.base.prevPosX = this.base.posX;
         this.base.prevPosY = this.base.posY;
         this.base.prevPosZ = this.base.posZ;
         this.base.motionX = (nextCubic != null ? nextCubic.base.motionX : this.base.motionX) / 1.05;
         this.base.posX = this.base.posX + 5.0 * this.base.motionX;
         this.base.motionY = (nextCubic != null ? nextCubic.base.motionY : this.base.motionY) / 1.05;
         this.base.posY = this.base.posY + 5.0 * this.base.motionY / (double)(this.base.motionY < 0.0 ? 1.0F : 3.5F);
         this.base.motionZ = (nextCubic != null ? nextCubic.base.motionZ : this.base.motionZ) / 1.05;
         this.base.posZ = this.base.posZ + 5.0 * this.base.motionZ;
         if (this.addDops) {
            if (this.getTimePC() < 0.3F && DashTrailModule.this.random.nextInt(12) > 5) {
               this.sparks.add(DashTrailModule.this.new DashSpark(DashTrailModule.this));
            }

            this.sparks.forEach(DashTrailModule.DashSpark::motionSparkProcess);
         }

         this.sparks.removeIf(DashTrailModule.DashSpark::toRemove);
      }

      private void drawDash(
         PoseStack stack, float tickDelta, boolean isBloom, float alphaPC, float lightingPC, double camX, double camY, double camZ, Camera camera
      ) {
         Identifier texId = isBloom ? DashTrailModule.DASH_BLOOM : this.base.dashTexture.getResource();
         if (texId != null) {
            float aPC = this.alphaValue * alphaPC;
            if (!(aPC < 0.01F)) {
               double rx = this.getRenderPosX(tickDelta) - camX;
               double ry = this.getRenderPosY(tickDelta) - camY;
               double rz = this.getRenderPosZ(tickDelta) - camZ;
               if (isBloom) {
                  float scale = 0.033F * aPC;
                  float extXY = 64.0F * scale;
                  float timePcOf = Math.max(0.0F, 1.0F - this.getTimePC());
                  stack.pushPose();
                  stack.translate(rx, ry, rz);
                  stack.mulPose(camera.rotation());
                  int color1 = DashTrailModule.getOverallColorFrom(this.color, -1, 0.15F);
                  int bloomColor = DashTrailModule.swapAlpha(color1, 55.0F * aPC);
                  RenderSystem.setShaderTexture(0, DashTrailModule.DASH_BLOOM);
                  BufferBuilder bb = Tesselator.getInstance().begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                  Matrix4f matrix = stack.last().pose();
                  float s = extXY / 1.75F * 0.1F;
                  DashTrailModule.addVertex(bb, matrix, -s, -s, 0.0F, 0.0F, 1.0F, bloomColor);
                  DashTrailModule.addVertex(bb, matrix, s, -s, 0.0F, 1.0F, 1.0F, bloomColor);
                  DashTrailModule.addVertex(bb, matrix, s, s, 0.0F, 1.0F, 0.0F, bloomColor);
                  DashTrailModule.addVertex(bb, matrix, -s, s, 0.0F, 0.0F, 0.0F, bloomColor);
                  DashTrailModule.bufferEnd(bb);
                  if (lightingPC != 0.0F) {
                     float aMul = aPC * lightingPC;
                     float var34;
                     float s2 = (var34 = extXY * (1.0F + 6.0F * timePcOf * aMul)) / 2.0F * 0.1F;
                     int glowColor = DashTrailModule.swapAlpha(DashTrailModule.toDark(color1, aMul / 4.0F), 90.0F * aMul);
                     bb = Tesselator.getInstance().begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                     DashTrailModule.addVertex(bb, matrix, -s2, -s2, 0.0F, 0.0F, 1.0F, glowColor);
                     DashTrailModule.addVertex(bb, matrix, s2, -s2, 0.0F, 1.0F, 1.0F, glowColor);
                     DashTrailModule.addVertex(bb, matrix, s2, s2, 0.0F, 1.0F, 0.0F, glowColor);
                     DashTrailModule.addVertex(bb, matrix, -s2, s2, 0.0F, 0.0F, 0.0F, glowColor);
                     DashTrailModule.bufferEnd(bb);
                  }

                  stack.popPose();
               } else {
                  float scale = 0.033F * aPC;
                  float extX = 64.0F * scale * 0.1F;
                  float extY = 64.0F * scale * 0.1F;
                  float halfX = extX / 2.0F;
                  float halfY = extY / 2.0F;
                  stack.pushPose();
                  stack.translate(rx, ry, rz);
                  stack.mulPose(camera.rotation());
                  int mainColor = DashTrailModule.toDark(DashTrailModule.getOverallColorFrom(this.color, -1, 0.4F), aPC);
                  RenderSystem.setShaderTexture(0, texId);
                  BufferBuilder bb = Tesselator.getInstance().begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                  Matrix4f matrix = stack.last().pose();
                  DashTrailModule.addVertex(bb, matrix, -halfX, -halfY, 0.0F, 0.0F, 1.0F, mainColor);
                  DashTrailModule.addVertex(bb, matrix, halfX, -halfY, 0.0F, 1.0F, 1.0F, mainColor);
                  DashTrailModule.addVertex(bb, matrix, halfX, halfY, 0.0F, 1.0F, 0.0F, mainColor);
                  DashTrailModule.addVertex(bb, matrix, -halfX, halfY, 0.0F, 0.0F, 0.0F, mainColor);
                  DashTrailModule.bufferEnd(bb);
                  stack.popPose();
               }
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private class DashSpark {
      double posX;
      double posY;
      double posZ;
      double prevPosX;
      double prevPosY;
      double prevPosZ;
      double speed;
      double radianYaw;
      double radianPitch;
      long startTime;

      DashSpark(DashTrailModule dashTrailModule) {
         Objects.requireNonNull(DashTrailModule.this);
         super();
         this.speed = Math.random() / 50.0;
         this.radianYaw = Math.random() * 360.0;
         this.radianPitch = -90.0 + Math.random() * 180.0;
         this.startTime = System.currentTimeMillis();
      }

      double timePC() {
         return (double)Mth.clamp((float)(System.currentTimeMillis() - this.startTime) / 1000.0F, 0.0F, 1.0F);
      }

      double alphaPC() {
         return 1.0 - this.timePC();
      }

      boolean toRemove() {
         return this.timePC() >= 1.0;
      }

      void motionSparkProcess() {
         double radYaw = Math.toRadians(this.radianYaw);
         this.prevPosX = this.posX;
         this.prevPosY = this.posY;
         this.prevPosZ = this.posZ;
         this.posX = this.posX + Math.sin(radYaw) * this.speed;
         this.posY = this.posY + Math.cos(Math.toRadians(this.radianPitch - 90.0)) * this.speed;
         this.posZ = this.posZ + Math.cos(radYaw) * this.speed;
      }

      double getRenderPosX(float tickDelta) {
         return this.prevPosX + (this.posX - this.prevPosX) * (double)tickDelta;
      }

      double getRenderPosY(float tickDelta) {
         return this.prevPosY + (this.posY - this.prevPosY) * (double)tickDelta;
      }

      double getRenderPosZ(float tickDelta) {
         return this.prevPosZ + (this.posZ - this.prevPosZ) * (double)tickDelta;
      }
   }

   @Environment(EnvType.CLIENT)
   private class DashTexture {
      private final List<Identifier> textures;
      private final boolean animated;
      private final long timeAfterSpawn;
      private final long animationPerTime;

      private DashTexture(DashTrailModule dashTrailModule, boolean animated) {
         Objects.requireNonNull(DashTrailModule.this);
         super();
         boolean isAnimated;
         this.animated = isAnimated = animated && dashTrailModule.hasChancedAnimatedTextureSet();
         if (isAnimated) {
            this.timeAfterSpawn = System.currentTimeMillis();
            this.textures = new ArrayList<>(
               dashTrailModule.dashCubicAnimatedTextures.get(dashTrailModule.random.nextInt(dashTrailModule.dashCubicAnimatedTextures.size()))
            );
            this.animationPerTime = (long)dashTrailModule.getRandomTimeAnimationPerTime();
         } else {
            this.textures = new ArrayList<>();
            this.textures.add(dashTrailModule.dashCubicTextures.get(dashTrailModule.random.nextInt(dashTrailModule.dashCubicTextures.size())));
            this.timeAfterSpawn = 0L;
            this.animationPerTime = 0L;
         }
      }

      private Identifier getResource() {
         if (this.animated && !this.textures.isEmpty()) {
            float timePC = (float)((System.currentTimeMillis() - this.timeAfterSpawn) % this.animationPerTime) / (float)this.animationPerTime;
            int fragNumber = Mth.clamp((int)(timePC * (float)this.textures.size()), 0, this.textures.size() - 1);
            return this.textures.get(fragNumber);
         } else {
            return this.textures.isEmpty() ? null : this.textures.get(0);
         }
      }
   }
}
