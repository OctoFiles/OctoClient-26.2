package xyz.angames.astolfoclient.client.effects;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.awt.Color;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import xyz.angames.astolfoclient.client.AstolfoclientClient;
import xyz.angames.astolfoclient.client.config.ThemeManager;
import xyz.angames.astolfoclient.client.module.modules.render.ParticlesModule;
import xyz.angames.astolfoclient.client.render.compat.BufferRenderer;
import xyz.angames.astolfoclient.client.render.compat.RenderSystem;
import xyz.angames.astolfoclient.client.render.compat.ShaderProgramKeys;
import xyz.angames.astolfoclient.client.render.compat.Tesselator;

@Environment(EnvType.CLIENT)
public class ParticleRenderer {
   private static final Identifier BUBBLES_TEX = Identifier.fromNamespaceAndPath("astolfoclient", "textures/effects/bubbles.png");
   private static final Identifier STARS_TEX = Identifier.fromNamespaceAndPath("astolfoclient", "textures/effects/stars.png");
   private static final Identifier DOLLARS_TEX = Identifier.fromNamespaceAndPath("astolfoclient", "textures/effects/dollars.png");
   private static final Identifier HEART_TEX = Identifier.fromNamespaceAndPath("astolfoclient", "textures/effects/bloom.png");
   private static final Identifier SMOLESTAR_TEX = Identifier.fromNamespaceAndPath("astolfoclient", "textures/effects/mini-star.png");
   private final ParticleManager manager;

   public ParticleRenderer(ParticleManager manager) {
      this.manager = manager;
   }

   public void render(LevelRenderContext context) {
      ParticlesModule module = (ParticlesModule)AstolfoclientClient.moduleManager.getModuleByName("Particles");
      if (module != null && module.isEnabled()) {
         List<Particle> allParticles = this.manager.getParticles();
         if (!allParticles.isEmpty()) {
            long currentTime = System.currentTimeMillis();
            float tickDelta = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
            RenderSystem.enableBlend();
            RenderSystem.disableCull();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.blendFunc(BlendFactor.SRC_ALPHA, BlendFactor.ONE);
            RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
            Tesselator tessellator = Tesselator.getInstance();

            for (ParticlesModule.ParticleType type : ParticlesModule.ParticleType.values()) {
               boolean bound = false;
               BufferBuilder buffer = null;

               for (Particle particle : allParticles) {
                  long age;
                  if (particle.type == type && (age = currentTime - particle.creationTime) <= particle.lifespan) {
                     if (!bound) {
                        RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
                        RenderSystem.setShaderTexture(0, this.getTextureForType(type));
                        buffer = tessellator.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                        bound = true;
                     }

                     float progress;
                     float alpha = (progress = (float)age / (float)particle.lifespan) > 0.6F ? 1.0F - (progress - 0.6F) / 0.4F : 1.0F;
                     Color particleColor = particle.color != null ? particle.color : new Color(ThemeManager.getThemedColor("Particles", particle.creationTime));
                     float r = (float)particleColor.getRed() / 255.0F;
                     float g = (float)particleColor.getGreen() / 255.0F;
                     float b = (float)particleColor.getBlue() / 255.0F;
                     double x = Mth.lerp((double)tickDelta, particle.prevPosition.x, particle.position.x);
                     double y = Mth.lerp((double)tickDelta, particle.prevPosition.y, particle.position.y);
                     double z = Mth.lerp((double)tickDelta, particle.prevPosition.z, particle.position.z);
                     PoseStack matrixStack = context.poseStack();
                     matrixStack.pushPose();
                     matrixStack.translate(
                        x - context.gameRenderer().mainCamera().position().x,
                        y - context.gameRenderer().mainCamera().position().y,
                        z - context.gameRenderer().mainCamera().position().z
                     );
                     matrixStack.mulPose(context.gameRenderer().mainCamera().rotation());
                     float finalScale = particle.scale / 2.5F;
                     matrixStack.scale(finalScale, finalScale, finalScale);
                     matrixStack.mulPose(Axis.ZP.rotationDegrees(particle.rotation + (float)age * 0.1F));
                     Matrix4f matrix = matrixStack.last().pose();
                     buffer.addVertex(matrix, -0.5F, -0.5F, 0.0F).setUv(0.0F, 1.0F).setColor(r, g, b, alpha);
                     buffer.addVertex(matrix, 0.5F, -0.5F, 0.0F).setUv(1.0F, 1.0F).setColor(r, g, b, alpha);
                     buffer.addVertex(matrix, 0.5F, 0.5F, 0.0F).setUv(1.0F, 0.0F).setColor(r, g, b, alpha);
                     buffer.addVertex(matrix, -0.5F, 0.5F, 0.0F).setUv(0.0F, 0.0F).setColor(r, g, b, alpha);
                     matrixStack.popPose();
                  }
               }

               if (bound && buffer != null) {
                  BufferRenderer.drawWithGlobalProgram(buffer.buildOrThrow());
               }
            }

            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
         }
      }
   }

   private Identifier getTextureForType(ParticlesModule.ParticleType type) {
      switch (type) {
         case BUBBLES:
            return BUBBLES_TEX;
         case DOLLARS:
            return DOLLARS_TEX;
         case HEART:
            return HEART_TEX;
         case SMOLESTAR:
            return SMOLESTAR_TEX;
         default:
            return STARS_TEX;
      }
   }
}
