package xyz.angames.astolfoclient.client.render;

import com.google.common.base.Supplier;
import com.google.common.base.Suppliers;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.sxmurxy.mre.builders.Builder;
import dev.sxmurxy.mre.msdf.MsdfFont;
import java.awt.Color;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import xyz.angames.astolfoclient.client.manager.GpsManager;
import xyz.angames.astolfoclient.client.render.compat.BufferRenderer;
import xyz.angames.astolfoclient.client.render.compat.RenderSystem;
import xyz.angames.astolfoclient.client.render.compat.ShaderProgramKeys;
import xyz.angames.astolfoclient.client.render.compat.Tesselator;

@Environment(EnvType.CLIENT)
public class GpsRenderer {
   private static final Supplier<MsdfFont> BIKO_FONT = Suppliers.memoize(() -> MsdfFont.builder().atlas("biko").data("biko").build());
   private static final Identifier GPS_ICON = Identifier.fromNamespaceAndPath("astolfoclient", "textures/icons/gps.png");
   private String cachedDistanceText = "";
   private int lastDistanceInt = -1;

   public void render(LevelRenderContext context) {
      GpsManager manager = GpsManager.getInstance();
      if (manager.isActive()) {
         Minecraft client = Minecraft.getInstance();
         if (client.player != null && client.level != null) {
            Vec3 cameraPos = context.gameRenderer().mainCamera().position();
            double targetX = manager.getTargetX();
            double targetZ = manager.getTargetZ();
            float tickDelta = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
            double playerX = Mth.lerp((double)tickDelta, client.player.xo, client.player.getX());
            double playerY = Mth.lerp((double)tickDelta, client.player.yo, client.player.getY());
            double playerZ = Mth.lerp((double)tickDelta, client.player.zo, client.player.getZ());
            double targetY = playerY + 2.0;
            double distSq = client.player.distanceToSqr(targetX, client.player.getY(), targetZ);
            double realDistance = Math.sqrt(distSq);
            int currentDistanceInt = (int)realDistance;
            if (currentDistanceInt != this.lastDistanceInt) {
               this.cachedDistanceText = String.format("%.0fm", realDistance);
               this.lastDistanceInt = currentDistanceInt;
            }

            double renderDist = 10.0;
            double dx = targetX - playerX;
            double dy = targetY - playerY;
            double dz = targetZ - playerZ;
            double distance3D = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double dirX = dx / distance3D;
            double dirY = dy / distance3D;
            double dirZ = dz / distance3D;
            double renderZ;
            double renderYFinal;
            double renderX;
            if (realDistance < renderDist) {
               renderX = targetX;
               renderYFinal = targetY;
               renderZ = targetZ;
            } else {
               renderX = playerX + dirX * renderDist;
               renderYFinal = playerY + dirY * renderDist;
               renderZ = playerZ + dirZ * renderDist;
            }

            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            PoseStack matrixStack = context.poseStack();
            matrixStack.pushPose();
            matrixStack.translate(renderX - cameraPos.x, renderYFinal - cameraPos.y, renderZ - cameraPos.z);
            matrixStack.mulPose(context.gameRenderer().mainCamera().rotation());
            matrixStack.scale(1.0F, -1.0F, 1.0F);
            float fixedScale = 0.04F;
            matrixStack.scale(fixedScale, fixedScale, fixedScale);
            RenderSystem.setShaderTexture(0, GPS_ICON);
            RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
            Tesselator tessellator = Tesselator.getInstance();
            float size = 40.0F;
            float halfSize = size / 2.0F;
            float shadowOffset = 0.8F;
            matrixStack.pushPose();
            matrixStack.translate(shadowOffset, shadowOffset, 0.05F);
            Matrix4f shadowMatrix = matrixStack.last().pose();
            BufferBuilder shadowBuffer = tessellator.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            shadowBuffer.addVertex(shadowMatrix, -halfSize, -halfSize, 0.0F).setUv(0.0F, 0.0F).setColor(0.0F, 0.0F, 0.0F, 1.0F);
            shadowBuffer.addVertex(shadowMatrix, -halfSize, halfSize, 0.0F).setUv(0.0F, 1.0F).setColor(0.0F, 0.0F, 0.0F, 1.0F);
            shadowBuffer.addVertex(shadowMatrix, halfSize, halfSize, 0.0F).setUv(1.0F, 1.0F).setColor(0.0F, 0.0F, 0.0F, 1.0F);
            shadowBuffer.addVertex(shadowMatrix, halfSize, -halfSize, 0.0F).setUv(1.0F, 0.0F).setColor(0.0F, 0.0F, 0.0F, 1.0F);
            BufferRenderer.draw(shadowBuffer.buildOrThrow());
            matrixStack.popPose();
            matrixStack.pushPose();
            matrixStack.translate(0.0F, 0.0F, -0.1F);
            Matrix4f iconMatrix = matrixStack.last().pose();
            BufferBuilder buffer = tessellator.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            buffer.addVertex(iconMatrix, -halfSize, -halfSize, 0.0F).setUv(0.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F);
            buffer.addVertex(iconMatrix, -halfSize, halfSize, 0.0F).setUv(0.0F, 1.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F);
            buffer.addVertex(iconMatrix, halfSize, halfSize, 0.0F).setUv(1.0F, 1.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F);
            buffer.addVertex(iconMatrix, halfSize, -halfSize, 0.0F).setUv(1.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, 1.0F);
            BufferRenderer.draw(buffer.buildOrThrow());
            matrixStack.popPose();
            float padding = 5.0F;
            matrixStack.translate(0.0F, halfSize + padding, 0.0F);
            float textScale = 0.6F;
            float textWidth = (float)this.cachedDistanceText.length() * 4.5F;
            matrixStack.translate((double)(-(textWidth * textScale)) / 2.0, 0.0, 0.0);
            matrixStack.translate(shadowOffset, shadowOffset, 0.05F);
            this.renderText(matrixStack, this.cachedDistanceText, Color.BLACK, textScale);
            matrixStack.translate(-shadowOffset, -shadowOffset, -0.1F);
            this.renderText(matrixStack, this.cachedDistanceText, Color.WHITE, textScale);
            matrixStack.popPose();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
         }
      }
   }

   private void renderText(PoseStack stack, String text, Color color, float scale) {
      Matrix4f mat = stack.last().pose();
      Builder.text().font((MsdfFont)BIKO_FONT.get()).text(text).color(color).size(20.0F * scale).build().render(mat, 0.0F, 0.0F);
   }
}
