package xyz.angames.astolfoclient.client.effects;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.joml.Matrix4f;
import xyz.angames.astolfoclient.client.AstolfoclientClient;
import xyz.angames.astolfoclient.client.module.modules.render.DamageIndicatorModule;
import xyz.angames.astolfoclient.client.render.compat.RenderSystem;

@Environment(EnvType.CLIENT)
public class DamageIndicatorRenderer {
   private final DamageIndicatorManager manager;

   public DamageIndicatorRenderer(DamageIndicatorManager manager) {
      this.manager = manager;
   }

   public void render(LevelRenderContext context) {
      DamageIndicatorModule module = (DamageIndicatorModule)AstolfoclientClient.moduleManager.getModuleByName("DamageIndicators");
      if (module != null && module.isEnabled()) {
         if (!this.manager.getParticles().isEmpty()) {
            Minecraft client = Minecraft.getInstance();
            Font textRenderer = client.font;
            Camera camera = context.gameRenderer().mainCamera();
            PoseStack matrices = context.poseStack();
            double camX = camera.position().x;
            double camY = camera.position().y;
            double camZ = camera.position().z;
            float baseScale = (float)module.scale.get() * 0.02F;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);

            for (DamageIndicatorManager.DamageParticle p : this.manager.getParticles()) {
               float alpha = 1.0F;
               int fadeTime = 12;
               if (p.maxAge - p.age <= fadeTime) {
                  float fadeProgress = (float)(p.maxAge - p.age) / (float)fadeTime;
                  alpha = fadeProgress * fadeProgress * (3.0F - 2.0F * fadeProgress);
               }

               float popScale = 1.0F;
               float popDuration = 6.0F;
               if ((float)p.age < popDuration) {
                  float c1 = 1.70158F;
                  float t;
                  float c3;
                  if ((
                        popScale = 1.0F
                           + (c3 = 1.70158F + 1.0F) * (float)Math.pow((double)((t = (float)p.age / popDuration) - 1.0F), 3.0)
                           + c1 * (float)Math.pow((double)(t - 1.0F), 2.0)
                     )
                     < 0.0F) {
                     popScale = 0.0F;
                  }
               }

               int color = p.isCrit ? -65536 : -22016;
               int alphaHex = (int)(alpha * 255.0F) << 24;
               color = color & 16777215 | alphaHex;
               matrices.pushPose();
               matrices.translate(p.x - camX, p.y - camY, p.z - camZ);
               matrices.mulPose(Axis.YP.rotationDegrees(-camera.yRot()));
               matrices.mulPose(Axis.XP.rotationDegrees(camera.xRot()));
               float currentScale = baseScale * (p.isCrit ? 1.3F : 1.0F) * popScale;
               matrices.scale(-currentScale, -currentScale, currentScale);
               Matrix4f positionMatrix = matrices.last().pose();
               MutableComponent text = Component.literal(p.text);
               float xOffset = (float)(-textRenderer.width(text)) / 2.0F;
               context.submitNodeCollector()
                  .submitText(matrices, xOffset, 0.0F, text.getVisualOrderText(), true, DisplayMode.SEE_THROUGH, 15728880, color, 0, 0);
               matrices.popPose();
            }

            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
         }
      }
   }
}
