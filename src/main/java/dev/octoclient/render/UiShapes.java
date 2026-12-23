package dev.octoclient.render;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

public final class UiShapes {
   private static final Identifier SHADER = Identifier.fromNamespaceAndPath("octoclient", "core/ui_shape");
   private static final VertexFormat FORMAT = VertexFormat.builder(0)
      .addAttribute("Position", GpuFormat.RGB32_FLOAT)
      .addAttribute("Color", GpuFormat.RGBA8_UNORM)
      .addAttribute("UV0", GpuFormat.RG32_FLOAT)
      .addAttribute("Normal", GpuFormat.RGBA8_SNORM)
      .build();
   private static RenderPipeline pipeline;
   private static boolean failed;
   private static boolean announced;

   private UiShapes() {
   }

   public static boolean isAvailable() {
      return !failed;
   }

   private static RenderPipeline pipeline() {
      if (pipeline == null) {
         pipeline = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
               .withLocation(Identifier.fromNamespaceAndPath("octoclient", "pipeline/ui_shape"))
               .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
               .withVertexShader(SHADER)
               .withFragmentShader(SHADER)
               .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
               .withVertexBinding(0, FORMAT)
               .withPrimitiveTopology(PrimitiveTopology.QUADS)
               .build()
         );
      }

      return pipeline;
   }

   public static boolean draw(GuiGraphicsExtractor gfx, float x, float y, float w, float h, float radius, int argb) {
      if (!failed && gfx != null && !(w < 0.5F) && !(h < 0.5F)) {
         try {
            RenderPipeline pipe = pipeline();
            float radiusFrac = radius / Math.max(1.0F, Math.min(w, h));
            ScreenRectangle scissor = gfx.scissorStack.peek();
            Matrix3x2f pose = new Matrix3x2f(gfx.pose());
            ScreenRectangle rect = boundsOf(x, y, w, h, pose);
            if (scissor != null && scissor.intersection(rect) == null) {
               return true;
            } else {
               gfx.guiRenderState.addGuiElement(new UiShapes.Shape(pipe, pose, x, y, x + w, y + h, argb, radiusFrac, scissor));
               if (!announced) {
                  announced = true;
                  System.out.println("[OctoClient] SDF shapes active");
               }

               return true;
            }
         } catch (Throwable var12) {
            failed = true;
            System.err.println("[OctoClient] SDF shapes disabled: " + var12);
            return false;
         }
      } else {
         return false;
      }
   }

   private static ScreenRectangle boundsOf(float x, float y, float w, float h, Matrix3x2fc pose) {
      ScreenRectangle rect = new ScreenRectangle(
         (int)Math.floor((double)x), (int)Math.floor((double)y), Math.max(1, (int)Math.ceil((double)w)), Math.max(1, (int)Math.ceil((double)h))
      );
      return rect.transformMaxBounds(pose);
   }

   private static record Shape(
      RenderPipeline pipeline, Matrix3x2fc pose, float x0, float y0, float x1, float y1, int argb, float radiusFrac, ScreenRectangle scissorArea
   ) implements GuiElementRenderState {
      @Override
      public void buildVertices(VertexConsumer consumer) {
         this.vertex(consumer, this.x0, this.y0, 0.0F, 0.0F);
         this.vertex(consumer, this.x0, this.y1, 0.0F, 1.0F);
         this.vertex(consumer, this.x1, this.y1, 1.0F, 1.0F);
         this.vertex(consumer, this.x1, this.y0, 1.0F, 0.0F);
      }

      private void vertex(VertexConsumer consumer, float px, float py, float u, float v) {
         consumer.addVertexWith2DPose(this.pose, px, py).setColor(this.argb).setUv(u, v).setNormal(this.radiusFrac, 0.0F, 0.0F);
      }

      @Override
      public TextureSetup textureSetup() {
         return TextureSetup.noTexture();
      }

      @Override
      public ScreenRectangle bounds() {
         ScreenRectangle rect = UiShapes.boundsOf(this.x0, this.y0, this.x1 - this.x0, this.y1 - this.y0, this.pose);
         if (this.scissorArea == null) {
            return rect;
         } else {
            ScreenRectangle clipped = this.scissorArea.intersection(rect);
            return clipped != null ? clipped : rect;
         }
      }
   }
}
