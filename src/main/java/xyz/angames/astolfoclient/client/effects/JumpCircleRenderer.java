package xyz.angames.astolfoclient.client.effects;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.sxmurxy.mre.renderers.GpuSceneCopy;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import xyz.angames.astolfoclient.client.AstolfoclientClient;
import xyz.angames.astolfoclient.client.config.ThemeManager;
import xyz.angames.astolfoclient.client.module.Module;
import xyz.angames.astolfoclient.client.module.modules.JumpCircleModule;
import xyz.angames.astolfoclient.client.render.compat.BufferRenderer;
import xyz.angames.astolfoclient.client.render.compat.RenderSystem;
import xyz.angames.astolfoclient.client.render.compat.ScreenPass;
import xyz.angames.astolfoclient.client.render.compat.ShaderProgramKeys;
import xyz.angames.astolfoclient.client.render.compat.Tesselator;

@Environment(EnvType.CLIENT)
public class JumpCircleRenderer {
   private static final Identifier TEXTURE_CLIENT = Identifier.fromNamespaceAndPath("astolfoclient", "textures/effects/circle.png");
   private static final Identifier TEXTURE_LARGE = Identifier.fromNamespaceAndPath("astolfoclient", "textures/effects/jump_circle/circle_large.png");
   private static final Identifier TEXTURE_SLIM = Identifier.fromNamespaceAndPath("astolfoclient", "textures/effects/jump_circle/circle_slim.png");
   private final JumpCircleManager manager;
   private RenderTarget distortionFbo = null;
   private int distortionProgram = -1;
   private int distortionVao = -1;
   private int distortionVbo = -1;

   public JumpCircleRenderer(JumpCircleManager manager) {
      this.manager = manager;
   }

   private Identifier getCircleTexture(JumpCircleModule module) {
      String var2 = module.style.get();

      return switch (var2) {
         case "circle_large.png", "Large", "circle_large" -> TEXTURE_LARGE;
         case "circle_slim.png", "Slim", "circle_slim" -> TEXTURE_SLIM;
         default -> TEXTURE_CLIENT;
      };
   }

   public void render(LevelRenderContext context) {
      Module jumpCircleModule = AstolfoclientClient.moduleManager.getModuleByName("JumpCircle");
      if (jumpCircleModule != null && jumpCircleModule.isEnabled()) {
         if (jumpCircleModule instanceof JumpCircleModule jcm) {
            List<JumpCircle> circles = this.manager.getCircles();
            if (!circles.isEmpty()) {
               if (jcm.distortion.get()) {
                  this.renderDistortionShader(context, jcm, circles);
               }

               if (jcm.texture.get()) {
                  this.renderJumpCircleMeshes(context, jcm, circles);
               }
            }
         }
      }
   }

   private void renderDistortionShader(LevelRenderContext context, JumpCircleModule jcm, List<JumpCircle> circles) {
      RenderTarget mainFbo = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      if (mainFbo != null && mainFbo.getDepthTextureView() != null) {
         int width = mainFbo.width;
         int height = mainFbo.height;
         TextureTarget copy = GpuSceneCopy.capture();
         ScreenPass pass = new ScreenPass("jump_distortion");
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
         pass.uniform("uDistortionStrength", (float)jcm.distortionStrength.get());
         pass.uniform("uChromatic", jcm.chromatic.get() ? 1.0F : 0.0F);
         double camX = context.gameRenderer().mainCamera().position().x;
         double camY = context.gameRenderer().mainCamera().position().y;
         double camZ = context.gameRenderer().mainCamera().position().z;
         float baseRadius = (float)jcm.radius.get();
         int maxCircles = 16;
         int count = 0;

         for (JumpCircle circle : circles) {
            if (count >= maxCircles) {
               break;
            }

            long age = System.currentTimeMillis() - circle.creationTime;
            if (age <= 1300L) {
               float progress = (float)age / 1300.0F;
               float sizeEase = 1.0F - (float)Math.pow((double)(1.0F - progress), 3.0);
               float radius = sizeEase * baseRadius * 0.5F;
               float alpha = 1.0F - progress;
               if (!(alpha <= 0.0F)) {
                  float relX = (float)(circle.x - camX);
                  float relY = (float)(circle.y - camY);
                  float relZ = (float)(circle.z - camZ);
                  pass.uniform("uCirclePos[" + count + "]", relX, relY, relZ);
                  pass.uniform("uCircleRadius[" + count + "]", radius);
                  pass.uniform("uCircleProgress[" + count + "]", progress);
                  pass.uniform("uCircleAlpha[" + count + "]", alpha);
                  count++;
               }
            }
         }

         pass.uniform("uCircleCount", (float)count);
         pass.draw(mainFbo);
      }
   }

   private void renderJumpCircleMeshes(LevelRenderContext context, JumpCircleModule jcm, List<JumpCircle> circles) {
      double camX = context.gameRenderer().mainCamera().position().x;
      double camY = context.gameRenderer().mainCamera().position().y;
      double camZ = context.gameRenderer().mainCamera().position().z;
      int themeColorInt = ThemeManager.getThemedColor("JumpCircle", 0L);
      float r = (float)(themeColorInt >> 16 & 0xFF) / 255.0F;
      float g = (float)(themeColorInt >> 8 & 0xFF) / 255.0F;
      float b = (float)(themeColorInt & 0xFF) / 255.0F;
      float baseRadius = (float)jcm.radius.get();
      Tesselator tessellator = Tesselator.getInstance();
      RenderSystem.enableBlend();
      RenderSystem.blendFunc(BlendFactor.SRC_ALPHA, BlendFactor.ONE);
      RenderSystem.disableCull();
      RenderSystem.enableDepthTest();
      RenderSystem.depthFunc(515);
      RenderSystem.depthMask(false);
      RenderSystem.setShaderTexture(0, this.getCircleTexture(jcm));
      RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);

      for (JumpCircle circle : circles) {
         long age = System.currentTimeMillis() - circle.creationTime;
         if (age <= 1300L) {
            float progress = (float)age / 1300.0F;
            float sizeEase = 1.0F - (float)Math.pow((double)(1.0F - progress), 3.0);
            float size = sizeEase * baseRadius;
            float spinEase = progress * progress * progress;
            float rotationAngle = spinEase * 360.0F;
            float alpha = 1.0F - progress;
            if (!(alpha <= 0.0F)) {
               PoseStack matrixStack = context.poseStack();
               matrixStack.pushPose();
               matrixStack.translate(circle.x - camX, circle.y - camY + 0.02, circle.z - camZ);
               matrixStack.mulPose(Axis.YP.rotationDegrees(rotationAngle));
               matrixStack.mulPose(Axis.XP.rotationDegrees(90.0F));
               matrixStack.scale(size, size, size);
               Matrix4f matrix = matrixStack.last().pose();
               BufferBuilder buffer = tessellator.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
               buffer.addVertex(matrix, -0.5F, -0.5F, 0.0F).setUv(0.0F, 0.0F).setColor(r, g, b, alpha);
               buffer.addVertex(matrix, -0.5F, 0.5F, 0.0F).setUv(0.0F, 1.0F).setColor(r, g, b, alpha);
               buffer.addVertex(matrix, 0.5F, 0.5F, 0.0F).setUv(1.0F, 1.0F).setColor(r, g, b, alpha);
               buffer.addVertex(matrix, 0.5F, -0.5F, 0.0F).setUv(1.0F, 0.0F).setColor(r, g, b, alpha);
               BufferRenderer.drawWithGlobalProgram(buffer.buildOrThrow());
               matrixStack.popPose();
            }
         }
      }

      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(true);
      RenderSystem.enableCull();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
   }
}
