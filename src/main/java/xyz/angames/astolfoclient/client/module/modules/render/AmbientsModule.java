package xyz.angames.astolfoclient.client.module.modules.render;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.sxmurxy.mre.renderers.GpuSceneCopy;
import java.awt.Color;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.AfterSolidFeatures;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.EndMain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import xyz.angames.astolfoclient.client.config.ThemeManager;
import xyz.angames.astolfoclient.client.module.Module;
import xyz.angames.astolfoclient.client.module.setting.BooleanSetting;
import xyz.angames.astolfoclient.client.module.setting.ModeSetting;
import xyz.angames.astolfoclient.client.module.setting.NumberSetting;
import xyz.angames.astolfoclient.client.render.compat.RenderSystem;
import xyz.angames.astolfoclient.client.render.compat.ScreenPass;
import xyz.angames.astolfoclient.client.render.compat.Tesselator;

@Environment(EnvType.CLIENT)
public class AmbientsModule extends Module {
   public final BooleanSetting sphereBlur = new BooleanSetting("Sphere Blur", false);
   public final NumberSetting sphereRadius = new NumberSetting("Sphere Radius", 30.0, 3.0, 150.0, 1.0) {
      {
         Objects.requireNonNull(AmbientsModule.this);
      }

      @Override
      public boolean isVisible() {
         return AmbientsModule.this.sphereBlur.get();
      }
   };
   public final NumberSetting blurSmoothness = new NumberSetting("Blur Smoothness", 12.0, 1.0, 60.0, 1.0) {
      {
         Objects.requireNonNull(AmbientsModule.this);
      }

      @Override
      public boolean isVisible() {
         return AmbientsModule.this.sphereBlur.get();
      }
   };
   public final NumberSetting blurStrength = new NumberSetting("Blur Strength", 12.0, 1.0, 50.0, 0.5) {
      {
         Objects.requireNonNull(AmbientsModule.this);
      }

      @Override
      public boolean isVisible() {
         return AmbientsModule.this.sphereBlur.get();
      }
   };
   public final ModeSetting blurQuality = new ModeSetting("Blur Quality", "High", "Low", "Medium", "High", "Ultra") {
      {
         Objects.requireNonNull(AmbientsModule.this);
      }

      @Override
      public boolean isVisible() {
         return AmbientsModule.this.sphereBlur.get();
      }
   };
   public final BooleanSetting smoothFollow = new BooleanSetting("Smooth Follow", true) {
      {
         Objects.requireNonNull(AmbientsModule.this);
      }

      @Override
      public boolean isVisible() {
         return AmbientsModule.this.sphereBlur.get();
      }
   };
   public final NumberSetting blurFollowSpeed = new NumberSetting("Follow Speed", 8.0, 1.0, 25.0, 0.5) {
      {
         Objects.requireNonNull(AmbientsModule.this);
      }

      @Override
      public boolean isVisible() {
         return AmbientsModule.this.sphereBlur.get() && AmbientsModule.this.smoothFollow.get();
      }
   };
   public final BooleanSetting blurSky = new BooleanSetting("Blur Sky", true) {
      {
         Objects.requireNonNull(AmbientsModule.this);
      }

      @Override
      public boolean isVisible() {
         return AmbientsModule.this.sphereBlur.get();
      }
   };
   public final BooleanSetting blurThemeTint = new BooleanSetting("Theme Tint", false) {
      {
         Objects.requireNonNull(AmbientsModule.this);
      }

      @Override
      public boolean isVisible() {
         return AmbientsModule.this.sphereBlur.get();
      }
   };
   public final NumberSetting blurThemeStrength = new NumberSetting("Tint Strength", 0.15, 0.0, 1.0, 0.05) {
      {
         Objects.requireNonNull(AmbientsModule.this);
      }

      @Override
      public boolean isVisible() {
         return AmbientsModule.this.sphereBlur.get() && AmbientsModule.this.blurThemeTint.get();
      }
   };
   public final BooleanSetting customTime = new BooleanSetting("Custom Time", true);
   public final NumberSetting time = new NumberSetting("Time", 18000.0, 0.0, 24000.0, 100.0);
   public final BooleanSetting customSkybox = new BooleanSetting("Custom Skybox", true);
   public final ModeSetting skyboxMode = new ModeSetting("Mode", "Clouds", "Clouds", "Smoke", "Caustic", "Nebula", "Bright Clouds", "Cloud Space");
   public final NumberSetting skyboxStrength = new NumberSetting("Skybox Strength", 0.6, 0.0, 1.0, 0.05);
   public final BooleanSetting customFog = new BooleanSetting("Custom Fog", true);
   public final NumberSetting fogStart = new NumberSetting("Fog Start", 5.0, 0.0, 100.0, 1.0);
   public final NumberSetting fogEnd = new NumberSetting("Fog End", 50.0, 5.0, 200.0, 1.0);
   public final BooleanSetting fogColorEnabled = new BooleanSetting("Fog Color Enabled", true);
   public final BooleanSetting themeSync = new BooleanSetting("Theme Sync", true);
   public final NumberSetting fogStrength = new NumberSetting("Fog Color Strength", 0.6, 0.0, 1.0, 0.05);
   public final BooleanSetting fogShader = new BooleanSetting("Fog Shader", false);
   public final ModeSetting fogShaderMode = new ModeSetting("Fog Shader Mode", "Mist", "Mist", "Smoke", "Caustic", "Nebula", "Waves", "Abyss");
   public final NumberSetting fogShaderStrength = new NumberSetting("Fog Shader Strength", 0.6, 0.0, 1.0, 0.05);
   public final NumberSetting fogShaderSpeed = new NumberSetting("Fog Shader Speed", 1.0, 0.1, 5.0, 0.1);
   public final NumberSetting fogShaderDensity = new NumberSetting("Fog Shader Density", 1.0, 0.1, 3.0, 0.1);
   public final NumberSetting fogShaderHorizon = new NumberSetting("Fog Shader Horizon", 0.8, 0.0, 2.0, 0.05);
   public final BooleanSetting fogShaderThemeSync = new BooleanSetting("Fog Shader Theme", true);
   public final NumberSetting blockBrightness = new NumberSetting("Block Brightness", 1.0, 0.0, 1.0, 0.01);
   public final NumberSetting saturation = new NumberSetting("Saturation", 1.0, 0.0, 2.0, 0.05);
   private int cloudsProgram = -1;
   private int smokeProgram = -1;
   private int causticProgram = -1;
   private int nebulaProgram = -1;
   private int radiantProgram = -1;
   private int sunsetProgram = -1;
   private int texturedProgram = -1;
   private int fogMistProgram = -1;
   private int fogSmokeProgram = -1;
   private int fogCausticProgram = -1;
   private int fogNebulaProgram = -1;
   private int fogWavesProgram = -1;
   private int fogAbyssProgram = -1;
   private int skyboxVao = -1;
   private int skyboxVbo = -1;
   private int texturedSkyboxVao = -1;
   private int texturedSkyboxVbo = -1;
   private int blackProgram = -1;
   private int sphereBlurProgram = -1;
   private int sphereBlurVao = -1;
   private int sphereBlurVbo = -1;
   private RenderTarget sphereBlurFbo = null;
   private Vec3 smoothSphereCenter = null;
   private long lastSphereUpdateTime = 0L;
   private RenderTarget saturationFbo = null;
   private int saturationProgram = -1;
   private int saturationVao = -1;
   private int saturationVbo = -1;

   public AmbientsModule() {
      super("Ambients", Module.Category.RENDER);
      this.addSetting(this.customTime);
      this.addSetting(this.time);
      this.addSetting(this.customSkybox);
      this.addSetting(this.skyboxMode);
      this.addSetting(this.skyboxStrength);
      this.addSetting(this.customFog);
      this.addSetting(this.fogStart);
      this.addSetting(this.fogEnd);
      this.addSetting(this.fogColorEnabled);
      this.addSetting(this.themeSync);
      this.addSetting(this.fogStrength);
      this.addSetting(this.fogShader);
      this.addSetting(this.fogShaderMode);
      this.addSetting(this.fogShaderStrength);
      this.addSetting(this.fogShaderSpeed);
      this.addSetting(this.fogShaderDensity);
      this.addSetting(this.fogShaderHorizon);
      this.addSetting(this.fogShaderThemeSync);
      this.addSetting(this.blockBrightness);
      this.addSetting(this.saturation);
      this.addSetting(this.sphereBlur);
      this.addSetting(this.sphereRadius);
      this.addSetting(this.blurSmoothness);
      this.addSetting(this.blurStrength);
      this.addSetting(this.blurQuality);
      this.addSetting(this.smoothFollow);
      this.addSetting(this.blurFollowSpeed);
      this.addSetting(this.blurSky);
      this.addSetting(this.blurThemeTint);
      this.addSetting(this.blurThemeStrength);
      LevelRenderEvents.AFTER_SOLID_FEATURES.register((AfterSolidFeatures)context -> {
         if (this.isEnabled() && this.customSkybox.get()) {
            this.renderShaderSkybox(context);
         }
      });
      LevelRenderEvents.AFTER_SOLID_FEATURES.register((AfterSolidFeatures)context -> {
         if (this.isEnabled() && this.fogShader.get()) {
            this.renderShaderFog(context);
         }
      });
      LevelRenderEvents.AFTER_SOLID_FEATURES.register((AfterSolidFeatures)context -> {
         if (this.isEnabled() && this.blockBrightness.get() < 1.0) {
            this.renderBlackShader(context);
         }
      });
      LevelRenderEvents.END_MAIN.register((EndMain)context -> {
         if (this.isEnabled() && this.sphereBlur.get()) {
            this.renderSphereBlur(context);
         }
      });
      LevelRenderEvents.END_MAIN.register((EndMain)context -> {
         if (this.isEnabled() && Math.abs(this.saturation.get() - 1.0) > 0.001) {
            this.renderSaturation(context);
         }
      });
   }

   private String loadShaderSource(String path) {
      try {
         String var12;
         try (InputStream is = Minecraft.getInstance().getResourceManager().open(Identifier.fromNamespaceAndPath("astolfoclient", path))) {
            String string;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
               string = reader.lines().collect(Collectors.joining("\n"));
            }

            var12 = string;
         }

         return var12;
      } catch (Exception var11) {
         var11.printStackTrace();
         return "";
      }
   }

   private void renderShaderSkybox(LevelRenderContext context) {
      if (Minecraft.getInstance().player != null) {
         String pass = this.skyboxMode.get();

         String name = switch (pass) {
            case "Smoke" -> "ambient_smoke";
            case "Clouds" -> "ambient_clouds";
            case "Caustic" -> "ambient_caustic";
            case "Nebula" -> "ambient_nebula";
            case "Radiant" -> "ambient_radiant";
            case "Sunset" -> "ambient_sunset";
            default -> "ambient_textured";
         };
         ScreenPass pass = this.skyPass(name, context);
         float t = (float)(System.currentTimeMillis() % 100000L) / 1000.0F;
         Color color = new Color(ThemeManager.getThemedColor("Ambients", 0L));
         float r = (float)color.getRed() / 255.0F;
         float g = (float)color.getGreen() / 255.0F;
         float b = (float)color.getBlue() / 255.0F;
         float a = this.skyboxStrength.getFloat();
         pass.uniform("time", t)
            .uniform("Time", t)
            .uniform("themeColor", r, g, b)
            .uniform("Accent", r, g, b)
            .uniform("alpha", a)
            .uniform("ColorModulator", 1.0F, 1.0F, 1.0F, a)
            .uniform("themeSync", this.themeSync.get() ? 1.0F : 0.0F);
         boolean textured = name.equals("ambient_textured");
         if (textured) {
            String texture = this.skyboxMode.get();

            int index = switch (texture) {
               case "Lake" -> 2;
               case "Cloud Space" -> 3;
               case "Clear Evening" -> 4;
               case "Underwater" -> 5;
               default -> 1;
            };
            AbstractTexture texture = Minecraft.getInstance()
               .getTextureManager()
               .getTexture(Identifier.fromNamespaceAndPath("astolfoclient", "sky/" + index + ".png"));
            pass.texture(0, texture.getTextureView(), true);
         }

         this.drawSky(pass, textured, false);
      }
   }

   private void renderBlackShader(LevelRenderContext context) {
      ScreenPass pass = this.skyPass("ambient_black", context).uniform("alpha", 1.0F - this.blockBrightness.getFloat());
      this.drawSky(pass, false, true);
   }

   private void renderShaderFog(LevelRenderContext context) {
      if (Minecraft.getInstance().player != null) {
         String color = this.fogShaderMode.get();

         String name = switch (color) {
            case "Smoke" -> "ambient_fogsmoke";
            case "Caustic" -> "ambient_fogcaustic";
            case "Nebula" -> "ambient_fognebula";
            case "Waves" -> "ambient_fogwaves";
            case "Abyss" -> "ambient_fogabyss";
            default -> "ambient_fogmist";
         };
         Color color = new Color(ThemeManager.getThemedColor("Ambients", 0L));
         float r = this.fogShaderThemeSync.get() ? (float)color.getRed() / 255.0F : 1.0F;
         float g = this.fogShaderThemeSync.get() ? (float)color.getGreen() / 255.0F : 1.0F;
         float b = this.fogShaderThemeSync.get() ? (float)color.getBlue() / 255.0F : 1.0F;
         ScreenPass pass = this.skyPass(name, context)
            .uniform("time", (float)(System.currentTimeMillis() % 100000L) / 1000.0F)
            .uniform("themeColor", r, g, b)
            .uniform("alpha", this.fogShaderStrength.getFloat())
            .uniform("speed", this.fogShaderSpeed.getFloat())
            .uniform("density", this.fogShaderDensity.getFloat())
            .uniform("horizon", this.fogShaderHorizon.getFloat());
         this.drawSky(pass, false, false);
      }
   }

   private Vec3 getSmoothSphereCenter(float tickDelta) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return Vec3.ZERO;
      } else {
         double targetX = Mth.lerp((double)tickDelta, mc.player.xOld, mc.player.getX());
         double targetY = Mth.lerp((double)tickDelta, mc.player.yOld, mc.player.getY()) + (double)mc.player.getBbHeight() * 0.5;
         double targetZ = Mth.lerp((double)tickDelta, mc.player.zOld, mc.player.getZ());
         Vec3 targetPos = new Vec3(targetX, targetY, targetZ);
         if (this.smoothSphereCenter != null && this.smoothFollow.get()) {
            if (this.smoothSphereCenter.distanceToSqr(targetPos) > 40000.0) {
               this.smoothSphereCenter = targetPos;
               return targetPos;
            } else {
               long now = System.currentTimeMillis();
               float dt = this.lastSphereUpdateTime == 0L ? 0.016F : (float)(now - this.lastSphereUpdateTime) / 1000.0F;
               dt = Mth.clamp(dt, 0.001F, 0.1F);
               this.lastSphereUpdateTime = now;
               float speed = (float)this.blurFollowSpeed.get();
               float t = 1.0F - (float)Math.exp((double)(-speed * dt));
               this.smoothSphereCenter = new Vec3(
                  Mth.lerp((double)t, this.smoothSphereCenter.x, targetPos.x),
                  Mth.lerp((double)t, this.smoothSphereCenter.y, targetPos.y),
                  Mth.lerp((double)t, this.smoothSphereCenter.z, targetPos.z)
               );
               return this.smoothSphereCenter;
            }
         } else {
            this.smoothSphereCenter = targetPos;
            return targetPos;
         }
      }
   }

   private void renderSphereBlur(LevelRenderContext context) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         RenderTarget mainFbo = mc.gameRenderer.mainRenderTarget();
         if (mainFbo.getDepthTextureView() != null) {
            int width = mainFbo.width;
            int height = mainFbo.height;
            Matrix4f viewRotMat = new Matrix4f().rotation(new Quaternionf(context.gameRenderer().mainCamera().rotation()).conjugate());
            Matrix4f projMat = new Matrix4f(RenderSystem.getProjectionMatrix());
            Matrix4f invViewProjMat = new Matrix4f(projMat).mul(viewRotMat).invert();
            float[] invViewProjArr = new float[16];
            invViewProjMat.get(invViewProjArr);
            float tickDelta = Minecraft.getInstance().getDeltaTracker() != null
               ? Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true)
               : 1.0F;
            Vec3 sphereCenter = this.getSmoothSphereCenter(tickDelta);
            Vec3 camPos = context.gameRenderer().mainCamera().position();
            Vec3 sphereCenterRelCam = sphereCenter.subtract(camPos);
            int sampleCount = 32;
            String quality = this.blurQuality.get();
            if (quality.equals("Low")) {
               sampleCount = 12;
            } else if (quality.equals("Medium")) {
               sampleCount = 20;
            } else if (quality.equals("High")) {
               sampleCount = 32;
            } else if (quality.equals("Ultra")) {
               sampleCount = 48;
            }

            Color themeColor = new Color(ThemeManager.getThemedColor("Ambients", 0L));
            float r = (float)themeColor.getRed() / 255.0F;
            float g = (float)themeColor.getGreen() / 255.0F;
            float b = (float)themeColor.getBlue() / 255.0F;
            float tintStrength = this.blurThemeTint.get() ? (float)this.blurThemeStrength.get() : 0.0F;
            TextureTarget copy = GpuSceneCopy.capture();
            ScreenPass pass = new ScreenPass("ambient_sphereblur")
               .texture(0, copy.getColorTextureView(), true)
               .texture(1, mainFbo.getDepthTextureView(), false);
            pass.uniform("uInvViewProjMat", invViewProjArr)
               .uniform("uSphereCenterRelCam", (float)sphereCenterRelCam.x, (float)sphereCenterRelCam.y, (float)sphereCenterRelCam.z)
               .uniform("uSphereRadius", this.sphereRadius.getFloat())
               .uniform("uSmoothness", this.blurSmoothness.getFloat())
               .uniform("uBlurStrength", this.blurStrength.getFloat())
               .uniform("uResolution", (float)width, (float)height)
               .uniform("uSampleCount", (float)sampleCount)
               .uniform("uBlurSky", this.blurSky.get() ? 1.0F : 0.0F)
               .uniform("uThemeColor", r, g, b)
               .uniform("uThemeTint", tintStrength)
               .draw(mainFbo);
         }
      }
   }

   private void renderSaturation(LevelRenderContext context) {
      if (!(Math.abs(this.saturation.get() - 1.0) < 0.001)) {
         TextureTarget copy = GpuSceneCopy.capture();
         new ScreenPass("ambient_saturation")
            .texture(0, copy.getColorTextureView(), true)
            .uniform("uSaturation", this.saturation.getFloat())
            .draw(Minecraft.getInstance().gameRenderer.mainRenderTarget());
      }
   }

   @Override
   public void onEnable() {
   }

   @Override
   public void onDisable() {
      this.smoothSphereCenter = null;
   }

   @Override
   public void onTick() {
   }

   private ScreenPass skyPass(String name, LevelRenderContext context) {
      float[] view = new float[16];
      float[] projection = new float[16];
      new Matrix4f().rotation(new Quaternionf(context.gameRenderer().mainCamera().rotation()).conjugate()).get(view);
      RenderSystem.getProjectionMatrix().get(projection);
      return new ScreenPass(name).uniform("uModelViewMat", view).uniform("uProjMat", projection);
   }

   private float[] texturedVertices() {
      float size = 100.0F;
      float[] vertices = new float[180];
      int index = 0;
      int[] faces = new int[]{1, 0, 2, 4, 3, 5};
      float[][] coords = new float[][]{
         {-size, -size, size, -size, -size, -size, size, -size, -size, size, -size, size},
         {-size, size, -size, -size, size, size, size, size, size, size, size, -size},
         {size, size, -size, size, -size, -size, -size, -size, -size, -size, size, -size},
         {-size, size, -size, -size, -size, -size, -size, -size, size, -size, size, size},
         {-size, size, size, -size, -size, size, size, -size, size, size, size, size},
         {size, size, size, size, -size, size, size, -size, -size, size, size, -size}
      };

      for (int face : faces) {
         float[] c = coords[face];
         int col = face % 3;
         int row = face / 3;
         float u1 = (float)col / 3.0F;
         float u2 = (float)(col + 1) / 3.0F;
         float v1 = (float)row / 2.0F;
         float v2 = (float)(row + 1) / 2.0F;
         float x1 = c[0];
         float y1 = c[1];
         float z1 = c[2];
         float x2 = c[3];
         float y2 = c[4];
         float z2 = c[5];
         float x3 = c[6];
         float y3 = c[7];
         float z3 = c[8];
         float x4 = c[9];
         float y4 = c[10];
         float z4 = c[11];
         vertices[index++] = x1;
         vertices[index++] = y1;
         vertices[index++] = z1;
         vertices[index++] = u1;
         vertices[index++] = v1;
         vertices[index++] = x2;
         vertices[index++] = y2;
         vertices[index++] = z2;
         vertices[index++] = u1;
         vertices[index++] = v2;
         vertices[index++] = x3;
         vertices[index++] = y3;
         vertices[index++] = z3;
         vertices[index++] = u2;
         vertices[index++] = v2;
         vertices[index++] = x1;
         vertices[index++] = y1;
         vertices[index++] = z1;
         vertices[index++] = u1;
         vertices[index++] = v1;
         vertices[index++] = x3;
         vertices[index++] = y3;
         vertices[index++] = z3;
         vertices[index++] = u2;
         vertices[index++] = v2;
         vertices[index++] = x4;
         vertices[index++] = y4;
         vertices[index++] = z4;
         vertices[index++] = u2;
         vertices[index++] = v1;
      }

      return vertices;
   }

   private void drawSky(ScreenPass pass, boolean textured, boolean greater) {
      float[] vertices = textured
         ? this.texturedVertices()
         : new float[]{
            -1.0F,
            -1.0F,
            -1.0F,
            1.0F,
            -1.0F,
            -1.0F,
            1.0F,
            1.0F,
            -1.0F,
            -1.0F,
            -1.0F,
            -1.0F,
            1.0F,
            1.0F,
            -1.0F,
            -1.0F,
            1.0F,
            -1.0F,
            -1.0F,
            -1.0F,
            1.0F,
            1.0F,
            -1.0F,
            1.0F,
            1.0F,
            1.0F,
            1.0F,
            -1.0F,
            -1.0F,
            1.0F,
            1.0F,
            1.0F,
            1.0F,
            -1.0F,
            1.0F,
            1.0F,
            -1.0F,
            -1.0F,
            -1.0F,
            -1.0F,
            -1.0F,
            1.0F,
            -1.0F,
            1.0F,
            1.0F,
            -1.0F,
            -1.0F,
            -1.0F,
            -1.0F,
            1.0F,
            1.0F,
            -1.0F,
            1.0F,
            -1.0F,
            1.0F,
            -1.0F,
            -1.0F,
            1.0F,
            -1.0F,
            1.0F,
            1.0F,
            1.0F,
            1.0F,
            1.0F,
            -1.0F,
            -1.0F,
            1.0F,
            1.0F,
            1.0F,
            1.0F,
            1.0F,
            -1.0F,
            -1.0F,
            1.0F,
            -1.0F,
            1.0F,
            1.0F,
            -1.0F,
            1.0F,
            1.0F,
            1.0F,
            -1.0F,
            1.0F,
            -1.0F,
            1.0F,
            1.0F,
            1.0F,
            -1.0F,
            1.0F,
            1.0F,
            -1.0F,
            -1.0F,
            -1.0F,
            1.0F,
            -1.0F,
            -1.0F,
            1.0F,
            -1.0F,
            1.0F,
            -1.0F,
            -1.0F,
            -1.0F,
            1.0F,
            -1.0F,
            1.0F,
            -1.0F,
            -1.0F,
            1.0F
         };
      int stride = textured ? 5 : 3;
      BufferBuilder builder = Tesselator.getInstance()
         .begin(PrimitiveTopology.TRIANGLES, textured ? DefaultVertexFormat.POSITION_TEX : DefaultVertexFormat.POSITION);

      for (int i = 0; i < vertices.length; i += stride) {
         VertexConsumer vertex = builder.addVertex(vertices[i], vertices[i + 1], vertices[i + 2]);
         if (textured) {
            vertex.setUv(vertices[i + 3], vertices[i + 4]);
         }
      }

      pass.drawMesh(
         builder.buildOrThrow(),
         Minecraft.getInstance().gameRenderer.mainRenderTarget(),
         true,
         greater ? CompareOp.LESS_THAN : CompareOp.GREATER_THAN_OR_EQUAL,
         true
      );
   }
}
