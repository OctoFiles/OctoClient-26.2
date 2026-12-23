package xyz.angames.astolfoclient.client.module.modules.render;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.sxmurxy.mre.renderers.GpuSceneCopy;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelTerrainRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.AfterOpaqueTerrain;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.EndMain;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import xyz.angames.astolfoclient.client.config.ThemeManager;
import xyz.angames.astolfoclient.client.module.Module;
import xyz.angames.astolfoclient.client.module.setting.BooleanSetting;
import xyz.angames.astolfoclient.client.module.setting.ModeSetting;
import xyz.angames.astolfoclient.client.module.setting.NumberSetting;
import xyz.angames.astolfoclient.client.module.setting.Setting;
import xyz.angames.astolfoclient.client.render.compat.BufferRenderer;
import xyz.angames.astolfoclient.client.render.compat.RenderSystem;
import xyz.angames.astolfoclient.client.render.compat.ScreenPass;
import xyz.angames.astolfoclient.client.render.compat.ShaderProgramKeys;
import xyz.angames.astolfoclient.client.render.compat.Tesselator;

@Environment(EnvType.CLIENT)
public class HitGlowModule extends Module {
   public static HitGlowModule INSTANCE;
   public final NumberSetting radius = new NumberSetting("Radius", 22.0, 5.0, 40.0, 1.0);
   public final NumberSetting glowIntensity = new NumberSetting("Glow Intensity", 1.2, 0.2, 3.0, 0.1);
   public final NumberSetting speed = new NumberSetting("Speed", 1.0, 0.2, 3.0, 0.1);
   public final NumberSetting ringWidth = new NumberSetting("Ring Width", 1.6, 0.5, 4.0, 0.1);
   public final BooleanSetting distortion = new BooleanSetting("Distortion Wave", true);
   public final NumberSetting distortionStrength = new NumberSetting("Distortion Strength", 1.0, 0.1, 3.0, 0.1) {
      {
         Objects.requireNonNull(HitGlowModule.this);
      }

      @Override
      public boolean isVisible() {
         return HitGlowModule.this.distortion.get();
      }
   };
   public final BooleanSetting distortEntities = new BooleanSetting("Distort Entities", false) {
      {
         Objects.requireNonNull(HitGlowModule.this);
      }

      @Override
      public boolean isVisible() {
         return HitGlowModule.this.distortion.get();
      }
   };
   public final BooleanSetting chromatic = new BooleanSetting("Chromatic", true) {
      {
         Objects.requireNonNull(HitGlowModule.this);
      }

      @Override
      public boolean isVisible() {
         return HitGlowModule.this.distortion.get();
      }
   };
   public final BooleanSetting blockCorners = new BooleanSetting("Block Corners Glow", true);
   public final NumberSetting cornerGlow = new NumberSetting("Corner Glow", 2.2, 0.2, 5.0, 0.1) {
      {
         Objects.requireNonNull(HitGlowModule.this);
      }

      @Override
      public boolean isVisible() {
         return HitGlowModule.this.blockCorners.get();
      }
   };
   public final NumberSetting cornerSize = new NumberSetting("Corner Size", 0.18, 0.04, 0.45, 0.01) {
      {
         Objects.requireNonNull(HitGlowModule.this);
      }

      @Override
      public boolean isVisible() {
         return HitGlowModule.this.blockCorners.get();
      }
   };
   public final BooleanSetting edgeLines = new BooleanSetting("Edge Lines", false) {
      {
         Objects.requireNonNull(HitGlowModule.this);
      }

      @Override
      public boolean isVisible() {
         return HitGlowModule.this.blockCorners.get();
      }
   };
   public final NumberSetting edgeWidth = new NumberSetting("Edge Width", 0.035, 0.01, 0.1, 0.005) {
      {
         Objects.requireNonNull(HitGlowModule.this);
      }

      @Override
      public boolean isVisible() {
         return HitGlowModule.this.blockCorners.get() && HitGlowModule.this.edgeLines.get();
      }
   };
   public final BooleanSetting particles = new BooleanSetting("Particles", true);
   public final ModeSetting particleMode = new ModeSetting("Particle Mode", "Soul Wisps", "Soul Wisps", "Vanilla Souls", "Both", "Glow Dots") {
      {
         Objects.requireNonNull(HitGlowModule.this);
      }

      @Override
      public boolean isVisible() {
         return HitGlowModule.this.particles.get();
      }
   };
   public final NumberSetting particleDensity = new NumberSetting("Particle Density", 1.0, 0.2, 3.0, 0.1) {
      {
         Objects.requireNonNull(HitGlowModule.this);
      }

      @Override
      public boolean isVisible() {
         return HitGlowModule.this.particles.get();
      }
   };
   private static final Identifier BLOOM_TEXTURE = Identifier.fromNamespaceAndPath("astolfoclient", "textures/effects/bloom.png");
   private final Minecraft mc = Minecraft.getInstance();
   private final List<HitGlowModule.GlowWave> activeWaves = new CopyOnWriteArrayList<>();
   private final List<HitGlowModule.GlowParticle> activeParticles = new CopyOnWriteArrayList<>();
   private RenderTarget glowFbo = null;
   private int glowProgram = -1;
   private int glowVao = -1;
   private int glowVbo = -1;

   public HitGlowModule() {
      super("HitGlow", Module.Category.RENDER);
      INSTANCE = this;
      this.addSettings(
         new Setting[]{
            this.radius,
            this.glowIntensity,
            this.speed,
            this.ringWidth,
            this.distortion,
            this.distortionStrength,
            this.distortEntities,
            this.chromatic,
            this.blockCorners,
            this.cornerGlow,
            this.cornerSize,
            this.edgeLines,
            this.edgeWidth,
            this.particles,
            this.particleMode,
            this.particleDensity
         }
      );
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, world, hand, entity, hitResult) -> {
         if (this.isEnabled() && player == this.mc.player && entity != null) {
            addWave(entity.position());
         }

         return InteractionResult.PASS;
      });
      LevelRenderEvents.AFTER_OPAQUE_TERRAIN.register((AfterOpaqueTerrain)context -> {
         if (this.isEnabled() && !this.distortEntities.get()) {
            this.renderWorldPass(context);
         }
      });
      LevelRenderEvents.END_MAIN.register((EndMain)context -> {
         if (this.isEnabled()) {
            if (this.distortEntities.get()) {
               this.renderWorldPass(context);
            }

            this.renderParticlesPass(context);
         }
      });
   }

   public static void addWave(Vec3 pos) {
      if (INSTANCE != null && INSTANCE.isEnabled() && pos != null) {
         INSTANCE.activeWaves.add(new HitGlowModule.GlowWave(pos));
         INSTANCE.spawnWaveParticles(pos);
      }
   }

   @Override
   public void onEnable() {
      this.activeWaves.clear();
      this.activeParticles.clear();
   }

   @Override
   public void onDisable() {
      this.activeWaves.clear();
      this.activeParticles.clear();
   }

   private void spawnWaveParticles(Vec3 center) {
      if (this.particles.get()) {
         int rgb = ThemeManager.getThemedColor("HitGlow", 0L);
         float r = (float)(rgb >> 16 & 0xFF) / 255.0F;
         float g = (float)(rgb >> 8 & 0xFF) / 255.0F;
         float b = (float)(rgb & 0xFF) / 255.0F;
         int count = (int)(14.0 * this.particleDensity.get());
         boolean isGlowDot = this.particleMode.is("Glow Dots");

         for (int i = 0; i < count; i++) {
            double angle = Math.random() * Math.PI * 2.0;
            double dist = Math.random() * 1.8;
            double px = center.x + Math.cos(angle) * dist;
            double py = center.y + 0.1 + Math.random() * 0.8;
            double pz = center.z + Math.sin(angle) * dist;
            double driftX = Math.cos(angle) * (0.2 + Math.random() * 0.3);
            double driftZ = Math.sin(angle) * (0.2 + Math.random() * 0.3);
            float scale = isGlowDot ? 0.09F + (float)Math.random() * 0.06F : 0.16F + (float)Math.random() * 0.12F;
            long maxAge = isGlowDot ? 600L + (long)(Math.random() * 500.0) : 1100L + (long)(Math.random() * 800.0);
            if (!this.particleMode.is("Vanilla Souls")) {
               this.activeParticles.add(new HitGlowModule.GlowParticle(px, py, pz, driftX, driftZ, r, g, b, scale, maxAge));
            }

            if ((this.particleMode.is("Vanilla Souls") || this.particleMode.is("Both")) && this.mc.level != null && Math.random() < 0.4) {
               this.mc
                  .level
                  .addParticle(
                     Math.random() < 0.5 ? ParticleTypes.SOUL : ParticleTypes.SCULK_SOUL, px, py, pz, driftX * 0.5, 0.05 + Math.random() * 0.04, driftZ * 0.5
                  );
            }
         }
      }
   }

   private void renderWorldPass(LevelTerrainRenderContext context) {
      if (this.isEnabled() && this.mc.level != null && this.mc.player != null) {
         long now = System.currentTimeMillis();
         double currentSpeed = this.speed.get();
         this.activeWaves.removeIf(wave -> (double)(now - wave.startTime) * currentSpeed > 1400.0);
         if (!this.activeWaves.isEmpty()) {
            this.renderGlowShader(context, now, currentSpeed);
         }
      }
   }

   private void renderParticlesPass(LevelRenderContext context) {
      if (this.isEnabled() && this.mc.level != null && this.mc.player != null) {
         long now = System.currentTimeMillis();
         this.activeParticles.removeIf(p -> now - p.spawnTime > p.maxAge);
         if (this.particles.get() && !this.activeParticles.isEmpty() && !this.particleMode.is("Vanilla Souls")) {
            this.renderParticles(context, now);
         }
      }
   }

   private void renderGlowShader(LevelTerrainRenderContext context, long now, double currentSpeed) {
      RenderTarget mainFbo = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      if (mainFbo != null && mainFbo.getDepthTextureView() != null) {
         int width = mainFbo.width;
         int height = mainFbo.height;
         TextureTarget copy = GpuSceneCopy.capture();
         ScreenPass pass = new ScreenPass("hit_glow");
         pass.texture(0, copy.getColorTextureView(), true).texture(1, mainFbo.getDepthTextureView(), false);
         Matrix4f viewRotMat = new Matrix4f().rotation(new Quaternionf(context.gameRenderer().mainCamera().rotation()).conjugate());
         Matrix4f projMat = new Matrix4f(RenderSystem.getProjectionMatrix());
         Matrix4f viewProjMat = new Matrix4f(projMat).mul(viewRotMat);
         Matrix4f invViewProjMat = new Matrix4f(viewProjMat).invert();
         float[] invViewProjArr = new float[16];
         invViewProjMat.get(invViewProjArr);
         float[] viewProjArr = new float[16];
         viewProjMat.get(viewProjArr);
         pass.uniform("uInvViewProjMat", invViewProjArr);
         pass.uniform("uViewProjMat", viewProjArr);
         pass.uniform("uResolution", (float)width, (float)height);
         pass.uniform("uGlowIntensity", (float)this.glowIntensity.get());
         pass.uniform("uRingWidth", (float)this.ringWidth.get());
         pass.uniform("uDistortion", this.distortion.get() ? 1.0F : 0.0F);
         pass.uniform("uDistortionStrength", (float)this.distortionStrength.get());
         pass.uniform("uChromatic", this.chromatic.get() ? 1.0F : 0.0F);
         Vec3 camPos = context.gameRenderer().mainCamera().position();
         pass.uniform("uCameraPos", (float)camPos.x, (float)camPos.y, (float)camPos.z);
         pass.uniform("uBlockCorners", this.blockCorners.get() ? 1.0F : 0.0F);
         pass.uniform("uCornerGlow", (float)this.cornerGlow.get());
         pass.uniform("uCornerSize", (float)this.cornerSize.get());
         pass.uniform("uEdgeLines", this.edgeLines.get() ? 1.0F : 0.0F);
         pass.uniform("uEdgeWidth", (float)this.edgeWidth.get());
         int colorInt = ThemeManager.getThemedColor("HitGlow", 0L);
         float tr = (float)(colorInt >> 16 & 0xFF) / 255.0F;
         float tg = (float)(colorInt >> 8 & 0xFF) / 255.0F;
         float tb = (float)(colorInt & 0xFF) / 255.0F;
         pass.uniform("uThemeColor", tr, tg, tb);
         double maxRad = this.radius.get();
         int maxWaves = 16;
         int count = 0;

         for (HitGlowModule.GlowWave wave : this.activeWaves) {
            if (count >= maxWaves) {
               break;
            }

            double progress = (double)(now - wave.startTime) * currentSpeed / 1400.0;
            if (!(progress >= 1.0)) {
               float easeRadius = (float)(maxRad * Math.sin(progress * Math.PI / 2.0));
               float alpha = (float)(1.0 - Math.pow(progress, 2.0));
               pass.uniform("uWavePos[" + count + "]", (float)(wave.pos.x - camPos.x), (float)(wave.pos.y - camPos.y), (float)(wave.pos.z - camPos.z));
               pass.uniform("uWaveRadius[" + count + "]", easeRadius);
               pass.uniform("uWaveAlpha[" + count + "]", alpha);
               pass.uniform("uWaveProgress[" + count + "]", (float)progress);
               count++;
            }
         }

         pass.uniform("uWaveCount", (float)count);
         pass.draw(mainFbo);
      }
   }

   private void renderParticles(LevelRenderContext context, long time) {
      RenderSystem.enableBlend();
      RenderSystem.blendFunc(BlendFactor.SRC_ALPHA, BlendFactor.ONE);
      RenderSystem.disableCull();
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.setShaderTexture(0, BLOOM_TEXTURE);
      RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
      Tesselator tessellator = Tesselator.getInstance();
      BufferBuilder particleBuffer = tessellator.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      PoseStack matrices = context.poseStack();
      Vec3 camPos = context.gameRenderer().mainCamera().position();
      Quaternionf camRot = context.gameRenderer().mainCamera().rotation();
      boolean isGlowDot = this.particleMode.is("Glow Dots");

      for (HitGlowModule.GlowParticle p : this.activeParticles) {
         float lifePC = (float)(time - p.spawnTime) / (float)p.maxAge;
         float pAlpha;
         if (!(lifePC < 0.0F)
            && !(lifePC >= 1.0F)
            && !((pAlpha = (float)Math.sin((double)lifePC * Math.PI) * (float)this.glowIntensity.get() * 0.85F) <= 0.01F)) {
            double px = p.getX(time) - camPos.x;
            double py = p.getY(time) - camPos.y;
            double pz = p.getZ(time) - camPos.z;
            float scale = p.baseScale * (0.6F + 0.6F * (float)Math.sin((double)lifePC * Math.PI));
            matrices.pushPose();
            matrices.translate(px, py, pz);
            matrices.mulPose(camRot);
            Matrix4f matrix = matrices.last().pose();
            if (!isGlowDot) {
               float auraScale = scale * 1.5F;
               float auraAlpha = pAlpha * 0.4F;
               particleBuffer.addVertex(matrix, -auraScale, -auraScale, 0.0F).setUv(0.0F, 1.0F).setColor(p.r, p.g, p.b, auraAlpha);
               particleBuffer.addVertex(matrix, auraScale, -auraScale, 0.0F).setUv(1.0F, 1.0F).setColor(p.r, p.g, p.b, auraAlpha);
               particleBuffer.addVertex(matrix, auraScale, auraScale, 0.0F).setUv(1.0F, 0.0F).setColor(p.r, p.g, p.b, auraAlpha);
               particleBuffer.addVertex(matrix, -auraScale, auraScale, 0.0F).setUv(0.0F, 0.0F).setColor(p.r, p.g, p.b, auraAlpha);
               float coreR = Math.min(1.0F, p.r * 0.65F + 0.35F);
               float coreG = Math.min(1.0F, p.g * 0.65F + 0.35F);
               float coreB = Math.min(1.0F, p.b * 0.65F + 0.35F);
               particleBuffer.addVertex(matrix, -scale, -scale, 0.0F).setUv(0.0F, 1.0F).setColor(coreR, coreG, coreB, pAlpha);
               particleBuffer.addVertex(matrix, scale, -scale, 0.0F).setUv(1.0F, 1.0F).setColor(coreR, coreG, coreB, pAlpha);
               particleBuffer.addVertex(matrix, scale, scale, 0.0F).setUv(1.0F, 0.0F).setColor(coreR, coreG, coreB, pAlpha);
               particleBuffer.addVertex(matrix, -scale, scale, 0.0F).setUv(0.0F, 0.0F).setColor(coreR, coreG, coreB, pAlpha);
            } else {
               particleBuffer.addVertex(matrix, -scale, -scale, 0.0F).setUv(0.0F, 1.0F).setColor(p.r, p.g, p.b, pAlpha);
               particleBuffer.addVertex(matrix, scale, -scale, 0.0F).setUv(1.0F, 1.0F).setColor(p.r, p.g, p.b, pAlpha);
               particleBuffer.addVertex(matrix, scale, scale, 0.0F).setUv(1.0F, 0.0F).setColor(p.r, p.g, p.b, pAlpha);
               particleBuffer.addVertex(matrix, -scale, scale, 0.0F).setUv(0.0F, 0.0F).setColor(p.r, p.g, p.b, pAlpha);
            }

            matrices.popPose();
         }
      }

      MeshData built = particleBuffer.build();
      if (built != null) {
         BufferRenderer.drawWithGlobalProgram(built);
      }

      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(true);
      RenderSystem.enableCull();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
   }

   @Environment(EnvType.CLIENT)
   private static class GlowParticle {
      double startX;
      double startY;
      double startZ;
      double riseSpeed;
      double swaySpeedX;
      double swayAmpX;
      double swayPhaseX;
      double swaySpeedZ;
      double swayAmpZ;
      double swayPhaseZ;
      double driftX;
      double driftZ;
      float r;
      float g;
      float b;
      float baseScale;
      long spawnTime;
      long maxAge;

      public GlowParticle(double x, double y, double z, double driftX, double driftZ, float r, float g, float b, float scale, long maxAge) {
         this.startX = x;
         this.startY = y;
         this.startZ = z;
         this.driftX = driftX;
         this.driftZ = driftZ;
         this.riseSpeed = 0.7 + Math.random() * 0.8;
         this.swaySpeedX = 2.5 + Math.random() * 2.0;
         this.swayAmpX = 0.06 + Math.random() * 0.1;
         this.swayPhaseX = Math.random() * Math.PI * 2.0;
         this.swaySpeedZ = 2.5 + Math.random() * 2.0;
         this.swayAmpZ = 0.06 + Math.random() * 0.1;
         this.swayPhaseZ = Math.random() * Math.PI * 2.0;
         this.r = r;
         this.g = g;
         this.b = b;
         this.baseScale = scale;
         this.spawnTime = System.currentTimeMillis();
         this.maxAge = maxAge;
      }

      public double getX(long currentTime) {
         double dt = (double)(currentTime - this.spawnTime) / 1000.0;
         return this.startX + this.driftX * dt + Math.sin(dt * this.swaySpeedX + this.swayPhaseX) * this.swayAmpX;
      }

      public double getY(long currentTime) {
         double dt = (double)(currentTime - this.spawnTime) / 1000.0;
         return this.startY + this.riseSpeed * dt;
      }

      public double getZ(long currentTime) {
         double dt = (double)(currentTime - this.spawnTime) / 1000.0;
         return this.startZ + this.driftZ * dt + Math.cos(dt * this.swaySpeedZ + this.swayPhaseZ) * this.swayAmpZ;
      }
   }

   @Environment(EnvType.CLIENT)
   public static class GlowWave {
      public final Vec3 pos;
      public final long startTime;

      public GlowWave(Vec3 pos) {
         this.pos = pos;
         this.startTime = System.currentTimeMillis();
      }
   }
}
