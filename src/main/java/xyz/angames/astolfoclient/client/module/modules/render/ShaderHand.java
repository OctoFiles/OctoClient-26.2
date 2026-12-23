package xyz.angames.astolfoclient.client.module.modules.render;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import dev.sxmurxy.mre.renderers.GpuSceneCopy;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector4f;
import xyz.angames.astolfoclient.client.AstolfoclientClient;
import xyz.angames.astolfoclient.client.config.ThemeManager;
import xyz.angames.astolfoclient.client.module.Module;
import xyz.angames.astolfoclient.client.module.setting.BooleanSetting;
import xyz.angames.astolfoclient.client.module.setting.ModeSetting;
import xyz.angames.astolfoclient.client.module.setting.NumberSetting;
import xyz.angames.astolfoclient.client.module.setting.Setting;
import xyz.angames.astolfoclient.client.render.compat.ScreenPass;

@Environment(EnvType.CLIENT)
public class ShaderHand extends Module {
   public static boolean rendering = false;
   public final ModeSetting mode = new ModeSetting("Mode", "Normal", "Normal", "Fill1", "Fill2", "Fill3");
   public final BooleanSetting glass = new BooleanSetting("Glass", true);
   public final NumberSetting glassAlpha = new NumberSetting("Glass Alpha", 0.5, 0.0, 1.0, 0.05);
   public final BooleanSetting blur = new BooleanSetting("Blur Background", true);
   public final NumberSetting blurStrength = new NumberSetting("Blur Strength", 3.0, 0.0, 100.0, 0.5);
   public final BooleanSetting glow = new BooleanSetting("Glow", true);
   public final NumberSetting glowRadius = new NumberSetting("Glow Radius", 3.0, 1.0, 5.0, 1.0);
   public final BooleanSetting outerGlow = new BooleanSetting("Outer Glow", true);
   public final NumberSetting outerExposure = new NumberSetting("Outer Exposure", 2.0, 0.5, 5.0, 0.1);
   public final BooleanSetting innerGlow = new BooleanSetting("Inner Glow", false);
   public final NumberSetting innerExposure = new NumberSetting("Inner Exposure", 2.0, 0.5, 5.0, 0.1);
   public final BooleanSetting handColor = new BooleanSetting("Hand Color", false);
   public final BooleanSetting motion = new BooleanSetting("Motion", false);
   public final NumberSetting motionStrength = new NumberSetting("Motion Strength", 0.8, 0.0, 0.99, 0.05);
   private RenderTarget handsBuffer;
   private RenderTarget motionBuffer;
   private RenderTarget tempMotionBuffer;
   private final List<RenderTarget> bloomBuffers = new ArrayList<>();
   private final Minecraft mc = Minecraft.getInstance();
   private long lastDrawTime;
   private GpuTextureView previousColor;
   private GpuTextureView previousDepth;
   private boolean capturing;
   private static final BlendFunction MASKED_GLOW = new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE);

   public ShaderHand() {
      super("ShaderHand", Module.Category.RENDER);
      this.addSettings(
         new Setting[]{
            this.mode,
            this.glass,
            this.glassAlpha,
            this.blur,
            this.blurStrength,
            this.glow,
            this.glowRadius,
            this.outerGlow,
            this.outerExposure,
            this.innerGlow,
            this.innerExposure,
            this.handColor,
            this.motion,
            this.motionStrength
         }
      );
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> this.clearBuffers());
   }

   public static ShaderHand getInstance() {
      return AstolfoclientClient.moduleManager == null ? null : (ShaderHand)AstolfoclientClient.moduleManager.getModuleByName("ShaderHand");
   }

   @Override
   public void onEnable() {
      this.clearBuffers();
   }

   @Override
   public void onDisable() {
      this.clearBuffers();
   }

   private static void clear(RenderTarget buffer) {
      if (buffer != null) {
         CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
         if (buffer.getDepthTexture() != null) {
            encoder.clearColorAndDepthTextures(buffer.getColorTexture(), new Vector4f(0.0F, 0.0F, 0.0F, 0.0F), buffer.getDepthTexture(), 0.0);
         } else {
            encoder.clearColorTexture(buffer.getColorTexture(), new Vector4f(0.0F, 0.0F, 0.0F, 0.0F));
         }
      }
   }

   private RenderTarget size(RenderTarget buffer, int width, int height, boolean depth) {
      if (buffer == null) {
         buffer = new TextureTarget("Astolfo hands", width, height, depth, GpuFormat.RGBA8_UNORM);
      } else if (buffer.width != width || buffer.height != height) {
         buffer.resize(width, height);
         clear(buffer);
      }

      return buffer;
   }

   private void clearBuffers() {
      rendering = false;
      this.restoreTarget();
      if (this.handsBuffer != null) {
         this.handsBuffer.destroyBuffers();
      }

      if (this.motionBuffer != null) {
         this.motionBuffer.destroyBuffers();
      }

      if (this.tempMotionBuffer != null) {
         this.tempMotionBuffer.destroyBuffers();
      }

      this.bloomBuffers.stream().filter(Objects::nonNull).forEach(RenderTarget::destroyBuffers);
      this.bloomBuffers.clear();
      this.handsBuffer = this.motionBuffer = this.tempMotionBuffer = null;
      this.lastDrawTime = 0L;
   }

   public RenderTarget getHandsBuffer() {
      this.handsBuffer = this.size(this.handsBuffer, this.mc.getWindow().getWidth(), this.mc.getWindow().getHeight(), true);
      return this.handsBuffer;
   }

   public void beginRender() {
      RenderTarget target = this.getHandsBuffer();
      clear(target);
      this.previousColor = RenderSystem.outputColorTextureOverride;
      this.previousDepth = RenderSystem.outputDepthTextureOverride;
      this.capturing = true;
      rendering = true;
      RenderSystem.outputColorTextureOverride = target.getColorTextureView();
      RenderSystem.outputDepthTextureOverride = target.getDepthTextureView();
   }

   public void restoreTarget() {
      if (this.capturing) {
         RenderSystem.outputColorTextureOverride = this.previousColor;
         RenderSystem.outputDepthTextureOverride = this.previousDepth;
         this.previousColor = this.previousDepth = null;
         this.capturing = false;
      }
   }

   private ScreenPass pass(String name) {
      return new ScreenPass("hand_" + name);
   }

   public void draw() {
      rendering = false;
      this.restoreTarget();
      if (this.handsBuffer != null) {
         RenderTarget main = this.mc.gameRenderer.mainRenderTarget();
         RenderTarget input = this.handsBuffer;
         int width = main.width;
         int height = main.height;
         if (this.motion.get() && this.motionStrength.getFloat() > 0.0F) {
            long now = System.currentTimeMillis();
            double dt = Math.max(0.001, Math.min(0.1, this.lastDrawTime == 0L ? 0.016 : (double)(now - this.lastDrawTime) / 1000.0));
            boolean reset = this.lastDrawTime == 0L || now - this.lastDrawTime > 100L;
            this.lastDrawTime = now;
            this.motionBuffer = this.size(this.motionBuffer, width, height, false);
            this.tempMotionBuffer = this.size(this.tempMotionBuffer, width, height, false);
            if (reset) {
               clear(this.motionBuffer);
               clear(this.tempMotionBuffer);
            }

            float strength = (float)Math.pow((double)this.motionStrength.getFloat(), dt * 60.0);
            this.pass("motion")
               .texture(0, this.handsBuffer.getColorTextureView(), true)
               .texture(1, this.motionBuffer.getColorTextureView(), true)
               .uniform("motionStrength", strength)
               .draw(this.tempMotionBuffer);
            RenderTarget swap = this.motionBuffer;
            this.motionBuffer = this.tempMotionBuffer;
            this.tempMotionBuffer = swap;
            input = this.motionBuffer;
         } else {
            if (this.motionBuffer != null) {
               this.motionBuffer.destroyBuffers();
            }

            if (this.tempMotionBuffer != null) {
               this.tempMotionBuffer.destroyBuffers();
            }

            this.motionBuffer = this.tempMotionBuffer = null;
            this.lastDrawTime = 0L;
         }

         TextureTarget background = GpuSceneCopy.capture();
         int color = ThemeManager.getThemedColor("ShaderHand", 0L);
         float r = (float)(color >> 16 & 0xFF) / 255.0F;
         float g = (float)(color >> 8 & 0xFF) / 255.0F;
         float b = (float)(color & 0xFF) / 255.0F;
         BlendFunction blend = !this.glass.get() && !this.blur.get()
            ? new BlendFunction(BlendFactor.ONE, BlendFactor.ONE_MINUS_SRC_ALPHA)
            : BlendFunction.TRANSLUCENT;
         int fill = this.mode.is("Fill1") ? 1 : (this.mode.is("Fill2") ? 2 : (this.mode.is("Fill3") ? 3 : 0));
         this.pass("base")
            .texture(0, input.getColorTextureView(), true)
            .texture(1, background.getColorTextureView(), true)
            .uniform("alpha", this.glass.get() ? this.glassAlpha.getFloat() : 1.0F)
            .uniform("doBlur", this.blur.get() ? 1.0F : 0.0F)
            .uniform("blurStrength", this.blurStrength.getFloat())
            .uniform("resolution", (float)width, (float)height)
            .uniform("time", (float)((double)System.nanoTime() / 1.0E9 % 100000.0))
            .uniform("themeColor", r, g, b)
            .uniform("useHandColor", this.handColor.get() ? 1.0F : 0.0F)
            .uniform("mode", (float)fill)
            .blend(blend)
            .draw(main, true);
         if (this.glow.get()) {
            this.renderKawaseBloom(input);
         }
      }
   }

   private void renderKawaseBloom(RenderTarget input) {
      int iterations = Math.max(1, Math.min(5, this.glowRadius.getInt()));
      int width = this.mc.getWindow().getWidth();
      int height = this.mc.getWindow().getHeight();

      while (this.bloomBuffers.size() < iterations) {
         this.bloomBuffers.add(null);
      }

      RenderTarget source = input;

      for (int i = 0; i < iterations; i++) {
         RenderTarget target = this.size(this.bloomBuffers.get(i), Math.max(1, width >> i + 1), Math.max(1, height >> i + 1), false);
         this.bloomBuffers.set(i, target);
         this.pass("kawase_down")
            .texture(0, source.getColorTextureView(), true)
            .uniform("uHalfPixel", 0.5F / (float)target.width, 0.5F / (float)target.height)
            .uniform("uOffset", (float)(1 + i), (float)(1 + i))
            .draw(target);
         source = target;
      }

      for (int i = iterations - 2; i >= 0; i--) {
         RenderTarget target = this.bloomBuffers.get(i);
         this.pass("kawase_up")
            .texture(0, source.getColorTextureView(), true)
            .uniform("uHalfPixel", 0.5F / (float)target.width, 0.5F / (float)target.height)
            .uniform("uOffset", (float)(2 + i), (float)(2 + i))
            .uniform("color", 1.0F, 1.0F, 1.0F)
            .draw(target);
         source = target;
      }

      int color = ThemeManager.getThemedColor("ShaderHand", 0L);
      float r = (float)(color >> 16 & 0xFF) / 255.0F;
      float g = (float)(color >> 8 & 0xFF) / 255.0F;
      float b = (float)(color & 0xFF) / 255.0F;

      for (boolean inner : new boolean[]{false, true}) {
         if (inner ? this.innerGlow.get() : this.outerGlow.get()) {
            this.pass(inner ? "inner_glow" : "outer_glow")
               .texture(0, source.getColorTextureView(), true)
               .texture(1, input.getColorTextureView(), true)
               .uniform("glowColor1", r, g, b)
               .uniform("glowColor2", r, g, b)
               .uniform("alpha", inner ? this.innerExposure.getFloat() : this.outerExposure.getFloat())
               .uniform("useHandColor", this.handColor.get() ? 1.0F : 0.0F)
               .blend(MASKED_GLOW)
               .draw(this.mc.gameRenderer.mainRenderTarget(), true);
         }
      }
   }

   public boolean shouldRender() {
      if (!this.isEnabled()) {
         return false;
      } else if (this.mc.player == null) {
         return false;
      } else {
         ItemStack mainHand = this.mc.player.getMainHandItem();
         ItemStack offHand = this.mc.player.getOffhandItem();
         return !this.isMap(mainHand) && !this.isMap(offHand);
      }
   }

   private boolean isMap(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else {
         String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
         return "map".equals(path) || "filled_map".equals(path);
      }
   }
}
