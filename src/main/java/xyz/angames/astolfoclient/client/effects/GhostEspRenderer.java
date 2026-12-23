package xyz.angames.astolfoclient.client.effects;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import xyz.angames.astolfoclient.client.AstolfoclientClient;
import xyz.angames.astolfoclient.client.config.ThemeManager;
import xyz.angames.astolfoclient.client.module.Module;
import xyz.angames.astolfoclient.client.module.modules.TargetEspModule;
import xyz.angames.astolfoclient.client.render.compat.BufferRenderer;
import xyz.angames.astolfoclient.client.render.compat.RenderSystem;
import xyz.angames.astolfoclient.client.render.compat.ShaderProgramKeys;
import xyz.angames.astolfoclient.client.render.compat.Tesselator;
import xyz.angames.astolfoclient.client.util.TargetUtils;

@Environment(EnvType.CLIENT)
public class GhostEspRenderer {
   private final GhostEspManager manager;

   public GhostEspRenderer(GhostEspManager manager) {
      this.manager = manager;
   }

   public void render(LevelRenderContext context) {
      Module targetEspModule = AstolfoclientClient.moduleManager.getModuleByName("TargetESP");
      if (targetEspModule != null && targetEspModule.isEnabled()) {
         if (targetEspModule instanceof TargetEspModule tem && !tem.mode.is("Ghost")) {
            return;
         }

         Map<Entity, GhostEspEffect> allEffects;
         if (!(allEffects = this.manager.getEffects()).isEmpty()) {
            ArrayList<GhostEspEffect> validEffects = new ArrayList<>();
            long currentTime = System.currentTimeMillis();

            for (GhostEspEffect effect : allEffects.values()) {
               long age;
               if (effect.target != null
                  && effect.target.isAlive()
                  && !TargetUtils.isInvisible(effect.target)
                  && (age = currentTime - effect.lastHitTime) <= 450L) {
                  validEffects.add(effect);
               }
            }

            if (!validEffects.isEmpty()) {
               RenderSystem.enableBlend();
               RenderSystem.disableCull();
               RenderSystem.enableDepthTest();
               RenderSystem.depthFunc(515);
               RenderSystem.depthMask(false);
               RenderSystem.blendFunc(BlendFactor.SRC_ALPHA, BlendFactor.ONE);
               RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
               Tesselator tessellator = Tesselator.getInstance();
               double safeTime = (double)(currentTime % 1000000L);
               float speed = 0.006F;
               int trailLength = 22;
               float baseDistanceMultiplier = 1.05F;
               double spacingDegrees = 120.0;
               float trailSegmentSpacing = 10.0F;

               for (GhostEspEffect effectx : validEffects) {
                  Entity target = effectx.target;
                  long age;
                  float baseAlpha;
                  if (target != null
                     && target.isAlive()
                     && !TargetUtils.isInvisible(target)
                     && !((baseAlpha = 1.0F - Math.max(0.0F, ((float)(age = currentTime - effectx.lastHitTime) / 450.0F - 0.5F) * 2.0F)) <= 0.05F)) {
                     int rgb = ThemeManager.getThemedColor("TargetESP", 0L);
                     float themeR = (float)(rgb >> 16 & 0xFF) / 255.0F;
                     float themeG = (float)(rgb >> 8 & 0xFF) / 255.0F;
                     float themeB = (float)(rgb & 0xFF) / 255.0F;
                     long ageSinceAttack = currentTime - effectx.lastAttackTime;
                     float hitColorFactor = Math.max(0.0F, 1.0F - (float)ageSinceAttack / 350.0F);
                     float r = hitColorFactor * 1.0F + (1.0F - hitColorFactor) * themeR;
                     float g = hitColorFactor * 0.0F + (1.0F - hitColorFactor) * themeG;
                     float b = hitColorFactor * 0.0F + (1.0F - hitColorFactor) * themeB;
                     float cr = 1.0F;
                     float cg = 1.0F - hitColorFactor;
                     float cb = 1.0F - hitColorFactor;
                     float baseRadius = target.getBbWidth() * baseDistanceMultiplier;
                     if (age > 400L) {
                        float endProgress = (float)(age - 400L) / 200.0F;
                        baseRadius *= Math.max(0.0F, 1.0F - endProgress);
                     }

                     float tickDelta = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
                     double tX = target.xOld + (target.getX() - target.xOld) * (double)tickDelta;
                     double tY = target.yOld + (target.getY() - target.yOld) * (double)tickDelta;
                     double tZ = target.zOld + (target.getZ() - target.zOld) * (double)tickDelta;
                     double camX = context.gameRenderer().mainCamera().position().x;
                     double camY = context.gameRenderer().mainCamera().position().y;
                     double camZ = context.gameRenderer().mainCamera().position().z;

                     for (int j = 0; j < 3; j++) {
                        float breathing = (float)Math.sin(safeTime * 0.002 + (double)j * 1.5);
                        float currentRadius = baseRadius + breathing * 0.2F;

                        for (int t = 0; t < trailLength; t++) {
                           float decay = 1.0F / (float)trailLength;
                           float scale = (1.0F - (float)t * decay) * 0.2F;
                           float alpha = baseAlpha * (1.0F - (float)t * decay);
                           if (!(scale <= 0.01F) && !(alpha <= 0.02F)) {
                              float timeOffset = (float)t * trailSegmentSpacing;
                              float histSafeTime = (float)(safeTime - (double)timeOffset);
                              float angle = histSafeTime * speed + (float)((double)j * Math.toRadians(spacingDegrees));
                              float localX = (float)Math.cos((double)angle) * currentRadius;
                              float localY = 0.0F;
                              float localZ = (float)Math.sin((double)angle) * currentRadius;
                              float histAnimTime = histSafeTime / 1000.0F;
                              float scanSpeed = 2.0F;
                              float phase = (float)Math.sin((double)(histAnimTime * scanSpeed));
                              float scanY = (phase + 1.0F) / 2.0F * target.getBbHeight();
                              PoseStack matrices = context.poseStack();
                              matrices.pushPose();
                              matrices.translate(tX + (double)localX - camX, tY + (double)scanY + (double)localY - camY, tZ + (double)localZ - camZ);
                              matrices.mulPose(context.gameRenderer().mainCamera().rotation());
                              matrices.scale(scale, scale, scale);
                              BufferBuilder buffer = tessellator.begin(PrimitiveTopology.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
                              this.drawGlowingDot(matrices.last().pose(), buffer, r, g, b, cr, cg, cb, alpha);
                              BufferRenderer.drawWithGlobalProgram(buffer.buildOrThrow());
                              matrices.popPose();
                           }
                        }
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
      }
   }

   private void drawGlowingDot(Matrix4f matrix, BufferBuilder buffer, float r, float g, float b, float cr, float cg, float cb, float alpha) {
      buffer.addVertex(matrix, 0.0F, 0.0F, 0.0F).setColor(cr, cg, cb, alpha);

      for (int i = 0; i <= 360; i += 20) {
         double rad = Math.toRadians((double)i);
         float px = (float)Math.cos(rad);
         float py = (float)Math.sin(rad);
         buffer.addVertex(matrix, px, py, 0.0F).setColor(r, g, b, 0.0F);
      }
   }
}
