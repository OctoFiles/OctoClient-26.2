package xyz.angames.astolfoclient.client.effects;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.awt.Color;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;
import xyz.angames.astolfoclient.client.AstolfoclientClient;
import xyz.angames.astolfoclient.client.config.ThemeManager;
import xyz.angames.astolfoclient.client.module.Module;
import xyz.angames.astolfoclient.client.render.compat.BufferRenderer;
import xyz.angames.astolfoclient.client.render.compat.EffectSubmit;
import xyz.angames.astolfoclient.client.render.compat.RenderSystem;
import xyz.angames.astolfoclient.client.render.compat.ShaderProgram;
import xyz.angames.astolfoclient.client.render.compat.ShaderProgramKeys;
import xyz.angames.astolfoclient.client.render.compat.Tesselator;

@Environment(EnvType.CLIENT)
public class ChinaHatFeatureRenderer extends RenderLayer<AvatarRenderState, PlayerModel> {
   public static Player currentlyRenderingPlayer;
   private static final float RADIUS = 0.65F;
   private static final float HEIGHT = 0.28F;
   private static final int SEGMENTS = 40;
   private static final Identifier BLOOM_TEXTURE = Identifier.fromNamespaceAndPath("astolfoclient", "textures/effects/dashtrail/dashbloom.png");
   private float spinAngle = 0.0F;
   private long lastRenderTime = 0L;

   public ChinaHatFeatureRenderer(RenderLayerParent<AvatarRenderState, PlayerModel> context) {
      super(context);
   }

   public void submit(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, float limbAngle, float limbDistance) {
      Minecraft mc = Minecraft.getInstance();
      Module module = AstolfoclientClient.moduleManager.getModuleByName("ChinaHat");
      if (module != null && module.isEnabled() && mc.player != null) {
         if (state.id == mc.player.getId()) {
            if (!state.isInvisible) {
               long now = System.currentTimeMillis();
               if (this.lastRenderTime != 0L) {
                  this.spinAngle = this.spinAngle + (float)(now - this.lastRenderTime) / 1000.0F * 80.0F;
                  if (this.spinAngle > 360.0F) {
                     this.spinAngle -= 360.0F;
                  }
               }

               this.lastRenderTime = now;
               matrices.pushPose();
               this.getParentModel().head.translateAndRotate(matrices);
               matrices.translate(0.0F, -0.4F, 0.0F);
               matrices.scale(1.0F, -1.0F, 1.0F);
               matrices.mulPose(Axis.YP.rotationDegrees(this.spinAngle));
               Matrix4f pose = new Matrix4f(matrices.last().pose());
               EffectSubmit.submit(queue, () -> this.drawHat(pose, now));
               matrices.popPose();
            }
         }
      }
   }

   private void drawHat(Matrix4f matrix, long now) {
      Tesselator tessellator = Tesselator.getInstance();
      RenderSystem.enableBlend();
      RenderSystem.disableCull();
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(true);
      RenderSystem.blendFuncSeparate(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA, BlendFactor.ONE, BlendFactor.ZERO);
      ShaderProgram shader = RenderSystem.setShader(AstolfoclientClient.CHINA_HAT_SHADER);
      if (shader != null) {
         float timeSecs = (float)(System.currentTimeMillis() % 1000000L) / 1000.0F;
         if (shader.getUniform("uTime") != null) {
            shader.getUniform("uTime").set(timeSecs);
         }

         if (shader.getUniform("uResolution") != null) {
            shader.getUniform("uResolution").set(1.0F, 1.0F);
         }

         int themeRgb = ThemeManager.getThemedColor("ChinaHat", (long)((int)(now / 10L)));
         float tr = (float)(themeRgb >> 16 & 0xFF) / 255.0F;
         float tg = (float)(themeRgb >> 8 & 0xFF) / 255.0F;
         float tb = (float)(themeRgb & 0xFF) / 255.0F;
         if (shader.getUniform("uThemeColor") != null) {
            shader.getUniform("uThemeColor").set(tr, tg, tb);
         }
      }

      Color cInner = new Color(ThemeManager.getThemedColor("ChinaHat", (long)((int)(now / 10L))));
      Color cOuter = new Color(ThemeManager.getThemedColor("ChinaHat", (long)((int)(now / 10L) + 60)));
      int optimizedLayers = 16;
      BufferBuilder bufBody = tessellator.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

      for (int layer = 1; layer < optimizedLayers; layer++) {
         float t0 = (float)(layer - 1) / (float)(optimizedLayers - 1);
         float t1 = (float)layer / (float)(optimizedLayers - 1);
         float r0 = 0.65F * t0;
         float h0 = 0.28F * (1.0F - t0);
         float r1 = 0.65F * t1;
         float h1 = 0.28F * (1.0F - t1);
         Color c0 = this.lerpColor(cInner, cOuter, this.smoothstep(t0));
         Color c1 = this.lerpColor(cInner, cOuter, this.smoothstep(t1));
         float a0 = 1.0F;
         float a1 = 1.0F;

         for (int i2 = 0; i2 < 40; i2++) {
            double ang0 = (Math.PI * 2) * (double)i2 / 40.0;
            double ang1 = (Math.PI * 2) * (double)(i2 + 1) / 40.0;
            float st = (float)i2 / 40.0F;
            Color sc0 = this.lerpColor(c0, cOuter, st * 0.25F);
            Color sc1 = this.lerpColor(c1, cOuter, st * 0.25F);
            float u0_0 = (float)Math.cos(ang0) * t0 * 0.5F + 0.5F;
            float v0_0 = (float)Math.sin(ang0) * t0 * 0.5F + 0.5F;
            float u1_0 = (float)Math.cos(ang1) * t0 * 0.5F + 0.5F;
            float v1_0 = (float)Math.sin(ang1) * t0 * 0.5F + 0.5F;
            float u1_1 = (float)Math.cos(ang1) * t1 * 0.5F + 0.5F;
            float v1_1 = (float)Math.sin(ang1) * t1 * 0.5F + 0.5F;
            float u0_1 = (float)Math.cos(ang0) * t1 * 0.5F + 0.5F;
            float v0_1 = (float)Math.sin(ang0) * t1 * 0.5F + 0.5F;
            bufBody.addVertex(matrix, (float)Math.cos(ang0) * r0, h0, (float)Math.sin(ang0) * r0)
               .setUv(u0_0, v0_0)
               .setColor((float)sc0.getRed() / 255.0F, (float)sc0.getGreen() / 255.0F, (float)sc0.getBlue() / 255.0F, a0);
            bufBody.addVertex(matrix, (float)Math.cos(ang1) * r0, h0, (float)Math.sin(ang1) * r0)
               .setUv(u1_0, v1_0)
               .setColor((float)sc0.getRed() / 255.0F, (float)sc0.getGreen() / 255.0F, (float)sc0.getBlue() / 255.0F, a0);
            bufBody.addVertex(matrix, (float)Math.cos(ang1) * r1, h1, (float)Math.sin(ang1) * r1)
               .setUv(u1_1, v1_1)
               .setColor((float)sc1.getRed() / 255.0F, (float)sc1.getGreen() / 255.0F, (float)sc1.getBlue() / 255.0F, a1);
            bufBody.addVertex(matrix, (float)Math.cos(ang0) * r1, h1, (float)Math.sin(ang0) * r1)
               .setUv(u0_1, v0_1)
               .setColor((float)sc1.getRed() / 255.0F, (float)sc1.getGreen() / 255.0F, (float)sc1.getBlue() / 255.0F, a1);
         }
      }

      BufferRenderer.drawWithGlobalProgram(bufBody.buildOrThrow());
      float r = (float)cOuter.getRed() / 255.0F;
      float g = (float)cOuter.getGreen() / 255.0F;
      float b = (float)cOuter.getBlue() / 255.0F;
      float rimW = 0.035F;
      float innerR = 0.65F - rimW;
      float innerH = 0.28F * (rimW / 0.65F);
      float innerT = (0.65F - rimW) / 0.65F;
      BufferBuilder bufRim = tessellator.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

      for (int i = 0; i < 40; i++) {
         double a0 = (Math.PI * 2) * (double)i / 40.0;
         double a1 = (Math.PI * 2) * (double)(i + 1) / 40.0;
         float u0_in = (float)Math.cos(a0) * innerT * 0.5F + 0.5F;
         float v0_in = (float)Math.sin(a0) * innerT * 0.5F + 0.5F;
         float u1_in = (float)Math.cos(a1) * innerT * 0.5F + 0.5F;
         float v1_in = (float)Math.sin(a1) * innerT * 0.5F + 0.5F;
         float u1_out = (float)Math.cos(a1) * 0.5F + 0.5F;
         float v1_out = (float)Math.sin(a1) * 0.5F + 0.5F;
         float u0_out = (float)Math.cos(a0) * 0.5F + 0.5F;
         float v0_out = (float)Math.sin(a0) * 0.5F + 0.5F;
         bufRim.addVertex(matrix, (float)Math.cos(a0) * innerR, innerH, (float)Math.sin(a0) * innerR).setUv(u0_in, v0_in).setColor(r, g, b, 1.0F);
         bufRim.addVertex(matrix, (float)Math.cos(a1) * innerR, innerH, (float)Math.sin(a1) * innerR).setUv(u1_in, v1_in).setColor(r, g, b, 1.0F);
         bufRim.addVertex(matrix, (float)Math.cos(a1) * 0.65F, 0.0F, (float)Math.sin(a1) * 0.65F).setUv(u1_out, v1_out).setColor(r, g, b, 1.0F);
         bufRim.addVertex(matrix, (float)Math.cos(a0) * 0.65F, 0.0F, (float)Math.sin(a0) * 0.65F).setUv(u0_out, v0_out).setColor(r, g, b, 1.0F);
      }

      BufferRenderer.drawWithGlobalProgram(bufRim.buildOrThrow());
      RenderSystem.enableBlend();
      RenderSystem.blendFunc(BlendFactor.SRC_ALPHA, BlendFactor.ONE);
      RenderSystem.disableCull();
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(false);
      float gr = (float)cOuter.getRed() / 255.0F;
      float gg = (float)cOuter.getGreen() / 255.0F;
      float gb = (float)cOuter.getBlue() / 255.0F;
      RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
      BufferBuilder glowRimBuf = tessellator.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_COLOR);
      float glowInnerR = 0.598F;
      float glowOuterR = 0.68899995F;
      float innerAlpha = 0.7F;
      float outerAlpha = 0.0F;

      for (int var39 = 0; var39 < 40; var39++) {
         double a0 = (Math.PI * 2) * (double)var39 / 40.0;
         double a1 = (Math.PI * 2) * (double)(var39 + 1) / 40.0;
         float x0_in = (float)Math.cos(a0) * glowInnerR;
         float z0_in = (float)Math.sin(a0) * glowInnerR;
         float x1_in = (float)Math.cos(a1) * glowInnerR;
         float z1_in = (float)Math.sin(a1) * glowInnerR;
         float x0_out = (float)Math.cos(a0) * glowOuterR;
         float z0_out = (float)Math.sin(a0) * glowOuterR;
         float x1_out = (float)Math.cos(a1) * glowOuterR;
         float z1_out = (float)Math.sin(a1) * glowOuterR;
         glowRimBuf.addVertex(matrix, x0_in, 0.005F, z0_in).setColor(gr, gg, gb, innerAlpha);
         glowRimBuf.addVertex(matrix, x1_in, 0.005F, z1_in).setColor(gr, gg, gb, innerAlpha);
         glowRimBuf.addVertex(matrix, x1_out, 0.001F, z1_out).setColor(gr, gg, gb, outerAlpha);
         glowRimBuf.addVertex(matrix, x0_out, 0.001F, z0_out).setColor(gr, gg, gb, outerAlpha);
      }

      BufferRenderer.drawWithGlobalProgram(glowRimBuf.buildOrThrow());
      RenderSystem.setShaderTexture(0, BLOOM_TEXTURE);
      RenderSystem.setShader(ShaderProgramKeys.POSITION_TEX_COLOR);
      BufferBuilder bloomBaseBuf = tessellator.begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      float bSize = 0.663F;
      bloomBaseBuf.addVertex(matrix, -bSize, 0.005F, bSize).setUv(0.0F, 1.0F).setColor(gr, gg, gb, 0.4F);
      bloomBaseBuf.addVertex(matrix, bSize, 0.005F, bSize).setUv(1.0F, 1.0F).setColor(gr, gg, gb, 0.4F);
      bloomBaseBuf.addVertex(matrix, bSize, 0.005F, -bSize).setUv(1.0F, 0.0F).setColor(gr, gg, gb, 0.4F);
      bloomBaseBuf.addVertex(matrix, -bSize, 0.005F, -bSize).setUv(0.0F, 0.0F).setColor(gr, gg, gb, 0.4F);
      BufferRenderer.drawWithGlobalProgram(bloomBaseBuf.buildOrThrow());
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(true);
      RenderSystem.enableCull();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
   }

   private Color lerpColor(Color a, Color b, float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      return new Color(
         (int)((float)a.getRed() + (float)(b.getRed() - a.getRed()) * t),
         (int)((float)a.getGreen() + (float)(b.getGreen() - a.getGreen()) * t),
         (int)((float)a.getBlue() + (float)(b.getBlue() - a.getBlue()) * t)
      );
   }

   private float smoothstep(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }
}
