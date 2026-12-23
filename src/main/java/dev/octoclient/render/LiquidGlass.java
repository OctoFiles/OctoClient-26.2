package dev.octoclient.render;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

public final class LiquidGlass {
   private static final Identifier SHADER = Identifier.fromNamespaceAndPath("octoclient", "core/liquid_glass");
   private static final Identifier SATURATION_SHADER = Identifier.fromNamespaceAndPath("octoclient", "core/color_saturation");
   private static final Identifier SHADER_CLEAR = Identifier.fromNamespaceAndPath("octoclient", "core/liquid_glass_clear");
   private static final Identifier SHADER_FROSTED = Identifier.fromNamespaceAndPath("octoclient", "core/liquid_glass_frosted");
   private static final int MODE_SHELL = 0;
   private static final int MODE_CLEAR = 1;
   private static final int MODE_FROSTED = 2;
   private static final Identifier SHADER_BLUR = Identifier.fromNamespaceAndPath("octoclient", "core/blur");
   private static final VertexFormat FORMAT = VertexFormat.builder(0)
      .addAttribute("Position", GpuFormat.RGB32_FLOAT)
      .addAttribute("Color", GpuFormat.RGBA8_UNORM)
      .addAttribute("UV0", GpuFormat.RG32_FLOAT)
      .addAttribute("Normal", GpuFormat.RGBA8_SNORM)
      .build();
   private static RenderPipeline pipeline;
   private static RenderPipeline clearPipeline;
   private static RenderPipeline frostedPipeline;
   private static RenderPipeline saturationPipeline;
   private static RenderPipeline blurPipeline;
   private static TextureTarget backdrop;
   private static GpuFormat backdropFormat;
   private static boolean failed;
   private static boolean requested;
   private static boolean ready;
   private static boolean announced;
   private static boolean saturationFailed;
   private static boolean blurFailed;

   private LiquidGlass() {
   }

   public static boolean isAvailable() {
      return !failed && ready;
   }

   private static RenderPipeline pipeline(int mode) {
      if (mode == 2) {
         if (frostedPipeline == null) {
            frostedPipeline = build("pipeline/liquid_glass_frosted", SHADER_FROSTED);
         }

         return frostedPipeline;
      } else if (mode == 1) {
         if (clearPipeline == null) {
            clearPipeline = build("pipeline/liquid_glass_clear", SHADER_CLEAR);
         }

         return clearPipeline;
      } else {
         if (pipeline == null) {
            pipeline = build("pipeline/liquid_glass", SHADER);
         }

         return pipeline;
      }
   }

   private static RenderPipeline build(String location, Identifier shader) {
      return RenderPipelines.register(
         RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("octoclient", location))
            .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withVertexShader(SHADER)
            .withFragmentShader(shader)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, FORMAT)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build()
      );
   }

   public static boolean draw(
      GuiGraphicsExtractor gfx, int x, int y, int width, int height, float radius, float opacity, float hover, int tintRgb, int borderAlpha
   ) {
      return draw(gfx, x, y, width, height, radius, opacity, hover, tintRgb, borderAlpha, false);
   }

   public static void drawSaturation(GuiGraphicsExtractor gfx, float saturation) {
      drawSaturation(gfx, 0.0F, saturation, 1.0F, 1.0F);
   }

   public static void drawSaturation(GuiGraphicsExtractor gfx, float hue, float saturation, float brightness, float contrast) {
      if (!saturationFailed && !failed && gfx != null) {
         requested = true;
         if (ready) {
            try {
               if (saturationPipeline == null) {
                  saturationPipeline = build("pipeline/color_saturation", SATURATION_SHADER);
               }

               TextureSetup setup = TextureSetup.singleTexture(backdrop.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
               int width = gfx.guiWidth();
               int height = gfx.guiHeight();
               ScreenRectangle scissor = gfx.scissorStack.peek();
               Matrix3x2f pose = new Matrix3x2f(gfx.pose());
               int contrastByte = Math.round(Math.max(0.0F, Math.min(2.0F, contrast)) * 127.5F);
               gfx.guiRenderState
                  .addGuiElement(
                     new LiquidGlass.Panel(
                        saturationPipeline,
                        setup,
                        pose,
                        0,
                        0,
                        width,
                        height,
                        16777215,
                        contrastByte,
                        Math.max(0.0F, Math.min(1.0F, hue)),
                        saturation,
                        brightness,
                        scissor
                     )
                  );
               requested = true;
            } catch (RuntimeException var11) {
               saturationFailed = true;
               System.err.println("[OctoClient] color saturation disabled: " + var11);
            }
         }
      }
   }

   public static boolean drawBlur(GuiGraphicsExtractor gfx, float radiusPx, float dim) {
      if (!blurFailed && !failed && gfx != null) {
         requested = true;
         if (!ready) {
            return false;
         } else {
            try {
               if (blurPipeline == null) {
                  blurPipeline = build("pipeline/blur", SHADER_BLUR);
               }

               TextureSetup setup = TextureSetup.singleTexture(backdrop.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
               int width = gfx.guiWidth();
               int height = gfx.guiHeight();
               ScreenRectangle scissor = gfx.scissorStack.peek();
               Matrix3x2f pose = new Matrix3x2f(gfx.pose());
               gfx.guiRenderState
                  .addGuiElement(
                     new LiquidGlass.Panel(
                        blurPipeline, setup, pose, 0, 0, width, height, 16777215, 0, radiusPx, Math.max(0.0F, Math.min(1.0F, dim)), 0.0F, scissor
                     )
                  );
               requested = true;
               return true;
            } catch (Throwable var8) {
               blurFailed = true;
               System.err.println("[OctoClient] screen blur disabled: " + var8);
               return false;
            }
         }
      } else {
         return false;
      }
   }

   public static boolean draw(
      GuiGraphicsExtractor gfx, int x, int y, int width, int height, float radius, float opacity, float hover, int tintRgb, int borderAlpha, boolean clear
   ) {
      return draw(gfx, x, y, width, height, radius, opacity, hover, tintRgb, borderAlpha, clear ? 1 : 0);
   }

   public static boolean drawFrosted(
      GuiGraphicsExtractor gfx, int x, int y, int width, int height, float radius, float opacity, float hover, int tintRgb, int borderAlpha
   ) {
      return draw(gfx, x, y, width, height, radius, opacity, hover, tintRgb, borderAlpha, 2);
   }

   private static boolean draw(
      GuiGraphicsExtractor gfx, int x, int y, int width, int height, float radius, float opacity, float hover, int tintRgb, int borderAlpha, int mode
   ) {
      if (!failed && gfx != null && width >= 2 && height >= 2) {
         requested = true;
         if (!ready) {
            return false;
         } else {
            try {
               RenderPipeline pipe = pipeline(mode);
               TextureSetup setup = TextureSetup.singleTexture(backdrop.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
               int x1 = x + width;
               int y1 = y + height;
               float radiusFrac = radius / (float)Math.max(1, Math.min(width, height));
               ScreenRectangle scissor = gfx.scissorStack.peek();
               Matrix3x2f pose = new Matrix3x2f(gfx.pose());
               ScreenRectangle rect = new ScreenRectangle(x, y, width, height).transformMaxBounds(pose);
               if (scissor != null && scissor.intersection(rect) == null) {
                  return true;
               } else {
                  gfx.guiRenderState
                     .addGuiElement(new LiquidGlass.Panel(pipe, setup, pose, x, y, x1, y1, tintRgb, borderAlpha, radiusFrac, opacity, hover, scissor));
                  requested = true;
                  return true;
               }
            } catch (Throwable var19) {
               failed = true;
               System.err.println("[OctoClient] liquid glass disabled: " + var19);
               return false;
            }
         }
      } else {
         return false;
      }
   }

   public static void captureBackdrop() {
      if (!failed && requested) {
         requested = false;

         try {
            Minecraft minecraft = Minecraft.getInstance();
            RenderTarget main = minecraft.gameRenderer.mainRenderTarget();
            if (main == null || main.getColorTexture() == null) {
               ready = false;
               return;
            }

            int width = main.width;
            int height = main.height;
            if (width <= 0 || height <= 0) {
               ready = false;
               return;
            }

            GpuFormat format = main.getColorTexture().getFormat();
            if (backdrop != null && backdropFormat == format) {
               if (backdrop.width != width || backdrop.height != height) {
                  backdrop.resize(width, height);
               }
            } else {
               if (backdrop != null) {
                  backdrop.destroyBuffers();
               }

               backdrop = new TextureTarget("octoclient liquid glass backdrop", width, height, false, format);
               backdropFormat = format;
            }

            RenderSystem.getDevice()
               .createCommandEncoder()
               .copyTextureToTexture(main.getColorTexture(), backdrop.getColorTexture(), 0, 0, 0, 0, 0, width, height);
            ready = true;
            if (!announced) {
               announced = true;
               System.out.println("[OctoClient] liquid glass active (" + width + "x" + height + ")");
            }
         } catch (Throwable var6) {
            failed = true;
            ready = false;
            System.err.println("[OctoClient] liquid glass backdrop failed: " + var6);
            if (backdrop != null) {
               try {
                  backdrop.destroyBuffers();
               } catch (Throwable var5) {
               }

               backdrop = null;
            }
         }
      }
   }

   private static record Panel(
      RenderPipeline pipeline,
      TextureSetup textureSetup,
      Matrix3x2fc pose,
      int x0,
      int y0,
      int x1,
      int y1,
      int tint,
      int borderAlpha,
      float radiusFrac,
      float opacity,
      float hover,
      ScreenRectangle scissorArea
   ) implements GuiElementRenderState {
      @Override
      public void buildVertices(VertexConsumer consumer) {
         this.vertex(consumer, (float)this.x0, (float)this.y0, 0.0F, 0.0F);
         this.vertex(consumer, (float)this.x0, (float)this.y1, 0.0F, 1.0F);
         this.vertex(consumer, (float)this.x1, (float)this.y1, 1.0F, 1.0F);
         this.vertex(consumer, (float)this.x1, (float)this.y0, 1.0F, 0.0F);
      }

      private void vertex(VertexConsumer consumer, float px, float py, float u, float v) {
         consumer.addVertexWith2DPose(this.pose, px, py)
            .setColor(this.borderAlpha << 24 | this.tint & 16777215)
            .setUv(u, v)
            .setNormal(this.radiusFrac, this.opacity, this.hover);
      }

      @Override
      public ScreenRectangle bounds() {
         ScreenRectangle rect = new ScreenRectangle(this.x0, this.y0, this.x1 - this.x0, this.y1 - this.y0).transformMaxBounds(this.pose);
         if (this.scissorArea == null) {
            return rect;
         } else {
            ScreenRectangle clipped = this.scissorArea.intersection(rect);
            return clipped != null ? clipped : rect;
         }
      }
   }
}
