package dev.octoclient.render;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * World color grading after the level is drawn and before the GUI, like the
 * Polyfrost ColorSaturation mod: brightness, contrast, saturation and hue shift.
 */
public final class ColorSaturationPost {
   private static final Identifier SHADER = Identifier.fromNamespaceAndPath("octoclient", "core/color_saturation_post");
   private static RenderPipeline pipeline;
   private static TextureTarget temp;
   private static GpuFormat tempFormat;
   private static GpuBuffer vertices;
   private static GpuBuffer uniforms;
   private static float uploadedSaturation = Float.NaN;
   private static float uploadedContrast = Float.NaN;
   private static float uploadedBrightness = Float.NaN;
   private static float uploadedHue = Float.NaN;
   private static boolean failed;
   private static boolean announced;

   private ColorSaturationPost() {
   }

   /** Allow another try after a failure (called when the module is switched on again). */
   public static void reset() {
      failed = false;
      announced = false;
   }

   public static void apply(float saturation, float contrast, float brightness, float hue) {
      if (!failed) {
         try {
            Minecraft minecraft = Minecraft.getInstance();
            RenderTarget main = minecraft.gameRenderer.mainRenderTarget();
            if (main == null || main.getColorTexture() == null || main.width <= 0 || main.height <= 0) {
               return;
            }

            int width = main.width;
            int height = main.height;
            GpuFormat format = main.getColorTexture().getFormat();
            if (temp == null || tempFormat != format) {
               if (temp != null) {
                  temp.destroyBuffers();
               }

               temp = new TextureTarget("octoclient color saturation temp", width, height, false, format);
               tempFormat = format;
            } else if (temp.width != width || temp.height != height) {
               temp.resize(width, height);
            }

            GpuBuffer uniformBuffer = uniforms();
            upload(uniformBuffer, saturation, contrast, brightness, hue);
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            encoder.copyTextureToTexture(main.getColorTexture(), temp.getColorTexture(), 0, 0, 0, 0, 0, width, height);

            try (RenderPass pass = encoder.createRenderPass(() -> "OctoClient color saturation", main.getColorTextureView(), Optional.empty())) {
               pass.setPipeline(pipeline());
               pass.setUniform("SaturationConfig", uniformBuffer);
               pass.bindTexture(
                  "DiffuseSampler", temp.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST)
               );
               pass.setVertexBuffer(0, vertices().slice());
               pass.draw(3, 1, 0, 0);
            }

            if (!announced) {
               announced = true;
               System.out.println("[OctoClient] color saturation post active");
            }
         } catch (Throwable failure) {
            failed = true;
            System.err.println("[OctoClient] color saturation post disabled: " + failure);
         }
      }
   }

   private static RenderPipeline pipeline() {
      if (pipeline == null) {
         BindGroupLayout layout = BindGroupLayout.builder()
            .withSampler("DiffuseSampler")
            .withUniform("SaturationConfig", UniformType.UNIFORM_BUFFER)
            .build();
         pipeline = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath("octoclient", "pipeline/color_saturation_post"))
            .withVertexShader(SHADER)
            .withFragmentShader(SHADER)
            .withBindGroupLayout(layout)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withDepthStencilState(Optional.empty())
            .withVertexBinding(0, DefaultVertexFormat.POSITION)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .build();
      }

      return pipeline;
   }

   private static GpuBuffer vertices() {
      if (vertices == null) {
         ByteBuffer data = ByteBuffer.allocateDirect(3 * 3 * Float.BYTES).order(ByteOrder.nativeOrder());
         data.putFloat(-1.0F).putFloat(-1.0F).putFloat(0.0F);
         data.putFloat(3.0F).putFloat(-1.0F).putFloat(0.0F);
         data.putFloat(-1.0F).putFloat(3.0F).putFloat(0.0F);
         data.flip();
         vertices = RenderSystem.getDevice()
            .createBuffer(() -> "OctoClient color saturation triangle", GpuBuffer.USAGE_VERTEX, data);
      }

      return vertices;
   }

   private static GpuBuffer uniforms() {
      if (uniforms == null) {
         int size = new Std140SizeCalculator().putFloat().putFloat().putFloat().putFloat().get();
         uniforms = RenderSystem.getDevice()
            .createBuffer(
               () -> "OctoClient color saturation uniforms", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, (long)size
            );
      }

      return uniforms;
   }

   private static void upload(GpuBuffer buffer, float saturation, float contrast, float brightness, float hue) {
      if (saturation == uploadedSaturation && contrast == uploadedContrast && brightness == uploadedBrightness && hue == uploadedHue) {
         return;
      }

      try (GpuBufferSlice.MappedView view = buffer.map(false, true)) {
         ByteBuffer data = view.data();
         data.putFloat(saturation);
         data.putFloat(contrast);
         data.putFloat(brightness);
         data.putFloat(hue);
      }

      uploadedSaturation = saturation;
      uploadedContrast = contrast;
      uploadedBrightness = brightness;
      uploadedHue = hue;
   }
}
