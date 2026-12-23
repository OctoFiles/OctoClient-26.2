package xyz.angames.astolfoclient.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import dev.sxmurxy.mre.renderers.GpuSceneCopy;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import xyz.angames.astolfoclient.client.render.compat.ScreenPass;

public final class WetSurfaceRenderer {
   private static final WetSurfaceRenderer INSTANCE = new WetSurfaceRenderer();

   private WetSurfaceRenderer() {
   }

   public static WetSurfaceRenderer getInstance() {
      return INSTANCE;
   }

   public void apply(Minecraft mc, Camera camera, Matrix4f viewMatrix, Matrix4f projectionMatrix, WetSurfaceRenderer.Parameters parameters) {
      if (mc != null
         && mc.level != null
         && mc.player != null
         && camera != null
         && parameters != null
         && !(parameters.wetness <= 1.0E-4F)
         && !(parameters.reflectionStrength <= 1.0E-4F)) {
         RenderTarget target = mc.gameRenderer.mainRenderTarget();
         if (target.getDepthTextureView() != null) {
            int width = target.width;
            int height = target.height;
            Matrix4f inverseProjection = new Matrix4f(projectionMatrix).invert();
            Matrix4f inverseView = new Matrix4f(viewMatrix).invert();
            Vec3 cameraPos = camera.position();
            inverseView.m30((float)cameraPos.x).m31((float)cameraPos.y).m32((float)cameraPos.z);
            parameters.cameraX = (float)cameraPos.x;
            parameters.cameraY = (float)cameraPos.y;
            parameters.cameraZ = (float)cameraPos.z;
            TextureTarget scene = GpuSceneCopy.capture();
            ScreenPass pass = new ScreenPass("wet_surface_gpu").texture(0, scene.getColorTextureView(), true).texture(1, target.getDepthTextureView(), false);
            pass.uniform("u_Resolution", (float)width, (float)height);
            pass.uniform("u_ViewMatrix", viewMatrix.get(new float[16]));
            pass.uniform("u_ProjectionMatrix", projectionMatrix.get(new float[16]));
            pass.uniform("u_InverseProjectionMatrix", inverseProjection.get(new float[16]));
            pass.uniform("u_InverseViewMatrix", inverseView.get(new float[16]));
            pass.uniform("u_SunDir", parameters.sunDirX, parameters.sunDirY, parameters.sunDirZ);
            pass.uniform("u_CameraPos", parameters.cameraX, parameters.cameraY, parameters.cameraZ);
            pass.uniform("u_Time", (float)(System.currentTimeMillis() % 1000000L) / 1000.0F);
            pass.uniform("u_Wetness", clamp(parameters.wetness, 0.0F, 2.0F));
            pass.uniform("u_PuddleCoverage", clamp(parameters.puddleCoverage, 0.0F, 1.0F));
            pass.uniform("u_ReflectionStrength", clamp(parameters.reflectionStrength, 0.0F, 2.5F));
            pass.uniform("u_MaxDistance", clamp(parameters.maxDistance, 4.0F, 128.0F));
            pass.uniform("u_RippleStrength", clamp(parameters.rippleStrength, 0.0F, 2.0F));
            pass.uniform("u_RainAmount", clamp(parameters.rainAmount, 0.0F, 2.0F));
            pass.uniform("u_AmbientLight", clamp(parameters.ambientLight, 0.1F, 1.5F));
            pass.uniform("u_LightningFlash", clamp(parameters.lightningFlash, 0.0F, 1.5F));
            pass.uniform("u_ReflectionSteps", (float)Math.max(4, Math.min(16, parameters.reflectionSteps)));
            pass.uniform("u_Ripples", parameters.ripples ? 1.0F : 0.0F);
            pass.uniform("u_ThemeColor", parameters.themeR, parameters.themeG, parameters.themeB);
            pass.uniform("u_UseThemeColor", parameters.useThemeColor ? 1.0F : 0.0F);
            pass.draw(target);
         }
      }
   }

   public void reset() {
   }

   public void close() {
   }

   private static float clamp(float value, float min, float max) {
      return Math.max(min, Math.min(max, value));
   }

   public static final class Parameters {
      public float wetness = 1.0F;
      public float puddleCoverage = 0.82F;
      public float reflectionStrength = 1.25F;
      public float maxDistance = 56.0F;
      public float rippleStrength = 0.8F;
      public float rainAmount = 1.0F;
      public int reflectionSteps = 10;
      public boolean ripples = true;
      public float themeR = 1.0F;
      public float themeG = 1.0F;
      public float themeB = 1.0F;
      public boolean useThemeColor = false;
      public float sunDirX = 0.0F;
      public float sunDirY = 1.0F;
      public float sunDirZ = 0.0F;
      public float ambientLight = 1.0F;
      public float lightningFlash = 0.0F;
      public float cameraX = 0.0F;
      public float cameraY = 0.0F;
      public float cameraZ = 0.0F;
   }
}
