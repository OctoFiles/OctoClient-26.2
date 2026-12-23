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
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import xyz.angames.astolfoclient.client.AstolfoclientClient;
import xyz.angames.astolfoclient.client.config.ThemeManager;
import xyz.angames.astolfoclient.client.module.Module;
import xyz.angames.astolfoclient.client.render.compat.BufferRenderer;
import xyz.angames.astolfoclient.client.render.compat.RenderSystem;
import xyz.angames.astolfoclient.client.render.compat.ShaderProgramKeys;
import xyz.angames.astolfoclient.client.render.compat.Tesselator;
import xyz.angames.astolfoclient.client.util.TargetUtils;

@Environment(EnvType.CLIENT)
public class CircleEspGalaxyRenderer {
   private static final Identifier BLOOM_TEXTURE = Identifier.fromNamespaceAndPath("astolfoclient", "textures/effects/bloom.png");
   private final CircleEspManager manager;

   public CircleEspGalaxyRenderer(CircleEspManager manager) {
      this.manager = manager;
   }

   public void render(LevelRenderContext context, List<CircleEspManager.CircleEspEffect> validEffects) {
      Module module = AstolfoclientClient.moduleManager.getModuleByName("TargetESP");
      if (module != null && module.isEnabled()) {
         if (!validEffects.isEmpty()) {
            RenderSystem.enableBlend();
            RenderSystem.disableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(515);
            RenderSystem.depthMask(false);
            RenderSystem.blendFunc(BlendFactor.SRC_ALPHA, BlendFactor.ONE);
            Tesselator tessellator = Tesselator.getInstance();
            long currentTime = System.currentTimeMillis();
            int rgb = ThemeManager.getThemedColor("TargetESP", 0L);
            Color c = new Color(rgb);
            float r = (float)c.getRed() / 255.0F;
            float g = (float)c.getGreen() / 255.0F;
            float b = (float)c.getBlue() / 255.0F;

            for (CircleEspManager.CircleEspEffect effect : validEffects) {
               Entity target = effect.target;
               long timeSinceHit;
               float alpha;
               if (target.isAlive()
                  && !TargetUtils.isInvisible(target)
                  && !((alpha = 1.0F - Math.max(0.0F, ((float)(timeSinceHit = currentTime - effect.lastHitTime) / 450.0F - 0.5F) * 2.0F)) <= 0.05F)) {
                  float animTime = (float)(currentTime - effect.startTime) / 1000.0F;
                  float tickDelta = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
                  double tX = target.xOld + (target.getX() - target.xOld) * (double)tickDelta;
                  double tY = target.yOld + (target.getY() - target.yOld) * (double)tickDelta;
                  double tZ = target.zOld + (target.getZ() - target.zOld) * (double)tickDelta;
                  float height = target.getBbHeight();
                  float radius = target.getBbWidth() * 0.8F;
                  if (timeSinceHit > 400L) {
                     float endProgress = (float)(timeSinceHit - 400L) / 200.0F;
                     radius *= Math.max(0.0F, 1.0F - endProgress);
                  }

                  float scanSpeed = 3.0F;
                  float phase = (float)Math.sin((double)(animTime * scanSpeed));
                  float scanY = (phase + 1.0F) / 2.0F * height;
                  float velocity = (float)Math.cos((double)(animTime * scanSpeed));
                  float maxTailLength = height * 0.4F;
                  float tailOffset = -velocity * maxTailLength;
                  PoseStack matrices = context.poseStack();
                  matrices.pushPose();
                  matrices.translate(
                     tX - context.gameRenderer().mainCamera().position().x,
                     tY - context.gameRenderer().mainCamera().position().y,
                     tZ - context.gameRenderer().mainCamera().position().z
                  );
                  matrices.mulPose(Axis.YP.rotationDegrees(animTime * 45.0F));
                  RenderSystem.setShaderTexture(0, BLOOM_TEXTURE);
                  RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
                  BufferBuilder bbBloom = tessellator.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                  this.drawHorizontalBloom(matrices, bbBloom, scanY, radius * 2.5F, r, g, b, alpha * 0.5F);
                  BufferRenderer.drawWithGlobalProgram(bbBloom.buildOrThrow());
                  RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
                  BufferBuilder bbTail = tessellator.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_COLOR);
                  this.drawGradientCylinder(matrices, bbTail, radius, scanY, scanY + tailOffset, r, g, b, alpha * 0.45F, 0.0F);
                  BufferRenderer.drawWithGlobalProgram(bbTail.buildOrThrow());
                  RenderSystem.lineWidth(2.5F);
                  BufferBuilder bbRing = tessellator.begin(PrimitiveTopology.DEBUG_LINE_STRIP, DefaultVertexFormat.POSITION_COLOR);
                  this.drawCrispRing(matrices, bbRing, radius, scanY, r, g, b, alpha * 0.9F);
                  BufferRenderer.drawWithGlobalProgram(bbRing.buildOrThrow());
                  RenderSystem.lineWidth(1.0F);
                  matrices.popPose();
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

   private void drawHorizontalBloom(PoseStack stack, BufferBuilder buffer, float y, float size, float r, float g, float b, float a) {
      Matrix4f m = stack.last().pose();
      buffer.addVertex(m, -size, y, -size).setUv(0.0F, 0.0F).setColor(r, g, b, a);
      buffer.addVertex(m, -size, y, size).setUv(0.0F, 1.0F).setColor(r, g, b, a);
      buffer.addVertex(m, size, y, size).setUv(1.0F, 1.0F).setColor(r, g, b, a);
      buffer.addVertex(m, size, y, -size).setUv(1.0F, 0.0F).setColor(r, g, b, a);
   }

   private void drawGradientCylinder(
      PoseStack stack, BufferBuilder buffer, float radius, float yStart, float yEnd, float r, float g, float b, float aStart, float aEnd
   ) {
      Matrix4f m = stack.last().pose();
      int segments = 40;

      for (int i = 0; i < segments; i++) {
         float angle1 = (float)((double)i * Math.PI * 2.0 / (double)segments);
         float angle2 = (float)((double)(i + 1) * Math.PI * 2.0 / (double)segments);
         float x1 = (float)Math.cos((double)angle1) * radius;
         float z1 = (float)Math.sin((double)angle1) * radius;
         float x2 = (float)Math.cos((double)angle2) * radius;
         float z2 = (float)Math.sin((double)angle2) * radius;
         buffer.addVertex(m, x1, yStart, z1).setColor(r, g, b, aStart);
         buffer.addVertex(m, x1, yEnd, z1).setColor(r, g, b, aEnd);
         buffer.addVertex(m, x2, yEnd, z2).setColor(r, g, b, aEnd);
         buffer.addVertex(m, x2, yStart, z2).setColor(r, g, b, aStart);
      }
   }

   private void drawCrispRing(PoseStack stack, BufferBuilder buffer, float radius, float y, float r, float g, float b, float a) {
      Matrix4f m = stack.last().pose();
      int segments = 40;

      for (int i = 0; i <= segments; i++) {
         float angle = (float)((double)i * Math.PI * 2.0 / (double)segments);
         float x = (float)Math.cos((double)angle) * radius;
         float z = (float)Math.sin((double)angle) * radius;
         buffer.addVertex(m, x, y, z).setColor(r, g, b, a);
      }
   }
}
