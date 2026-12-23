package dev.sxmurxy.mre.renderers;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.MeshData.DrawState;
import com.mojang.blaze3d.vertex.VertexFormat.Builder;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryUtil;
import xyz.angames.astolfoclient.client.mixin.BufferBuilderGpuAccessor;
import xyz.angames.astolfoclient.client.render.compat.PipelineBuilder;

public final class GuiEffects {
   private static final Map<String, RenderPipeline> PIPELINES = new HashMap<>();

   private GuiEffects() {
   }

   private static RenderPipeline pipeline(String name, boolean textured, int count) {
      return PIPELINES.computeIfAbsent(
         name,
         key -> {
            Builder format = VertexFormat.builder(0).addAttribute("Position", GpuFormat.RGB32_FLOAT).addAttribute("Color", GpuFormat.RGBA8_UNORM);
            if (textured) {
               format.addAttribute("UV0", GpuFormat.RG32_FLOAT);
            }

            format.addAttribute("EffectLocal", GpuFormat.RG32_FLOAT);

            for (int i = 0; i < count; i++) {
               format.addAttribute("Effect" + i, GpuFormat.RGBA32_FLOAT);
            }

            PipelineBuilder builder = PipelineBuilder.builder()
               .withLocation(Identifier.fromNamespaceAndPath("mre", "pipeline/" + name + "_gui"))
               .withVertexShader(Identifier.fromNamespaceAndPath("mre", "core/" + name + "_gui"))
               .withFragmentShader(Identifier.fromNamespaceAndPath("mre", "core/" + name + "_gui"))
               .withVertexFormat(format.build(), PrimitiveTopology.QUADS)
               .withUniform("Projection", UniformType.UNIFORM_BUFFER)
               .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
               .withBlend(BlendFunction.TRANSLUCENT)
               .withCull(false)
               .withDepthWrite(false)
               .withDepthTestFunction(CompareOp.ALWAYS_PASS);
            if (!name.equals("rectangle") && !name.equals("border")) {
               builder.withSampler("Sampler0");
            }

            return builder.build();
         }
      );
   }

   static boolean enqueue(String name, MeshData mesh, float[] uniforms, GpuTextureView texture, GpuSampler sampler) {
      GuiGraphicsExtractor context = GuiContext.current();
      if (context == null) {
         return false;
      } else {
         MeshData var6 = mesh;

         boolean var35;
         label92: {
            boolean var38;
            label93: {
               boolean var39;
               try {
                  DrawState state = mesh.drawState();
                  VertexFormat format = state.format();
                  ByteBuffer data = mesh.vertexBuffer().order(ByteOrder.nativeOrder());
                  int count = state.vertexCount();
                  int stride = format.getVertexSize();
                  float[] positions = new float[count * 3];
                  float[] uv = new float[count * 2];
                  int[] colors = new int[count];
                  int positionOffset = format.getElement("Position").offset();
                  int colorOffset = format.getElement("Color").offset();
                  boolean textured = format.contains("UV0");
                  int textureOffset = textured ? format.getElement("UV0").offset() : 0;
                  float minX = Float.POSITIVE_INFINITY;
                  float minY = minX;
                  float maxX = Float.NEGATIVE_INFINITY;
                  float maxY = maxX;

                  for (int i = 0; i < count; i++) {
                     int offset = i * stride;
                     float x = data.getFloat(offset + positionOffset);
                     float y = data.getFloat(offset + positionOffset + 4);
                     float z = data.getFloat(offset + positionOffset + 8);
                     positions[i * 3] = x;
                     positions[i * 3 + 1] = y;
                     positions[i * 3 + 2] = z;
                     minX = Math.min(minX, x);
                     minY = Math.min(minY, y);
                     maxX = Math.max(maxX, x);
                     maxY = Math.max(maxY, y);
                     int r = data.get(offset + colorOffset) & 255;
                     int g = data.get(offset + colorOffset + 1) & 255;
                     int b = data.get(offset + colorOffset + 2) & 255;
                     int a = data.get(offset + colorOffset + 3) & 255;
                     colors[i] = a << 24 | r << 16 | g << 8 | b;
                     if (textured) {
                        uv[i * 2] = data.getFloat(offset + textureOffset);
                        uv[i * 2 + 1] = data.getFloat(offset + textureOffset + 4);
                     }
                  }

                  if (count == 0) {
                     var35 = true;
                     break label92;
                  }

                  ScreenRectangle bounds = new ScreenRectangle(
                     (int)Math.floor((double)minX),
                     (int)Math.floor((double)minY),
                     (int)Math.ceil((double)maxX) - (int)Math.floor((double)minX),
                     (int)Math.ceil((double)maxY) - (int)Math.floor((double)minY)
                  );
                  ScreenRectangle clip = GuiContext.clip();
                  if (clip != null) {
                     bounds = bounds.intersection(clip);
                     if (bounds == null || bounds.width() == 0 || bounds.height() == 0) {
                        var38 = true;
                        break label93;
                     }
                  }

                  TextureSetup setup = texture == null ? TextureSetup.noTexture() : TextureSetup.singleTexture(texture, sampler);
                  context.guiRenderState
                     .addGuiElement(
                        new GuiEffects.Element(
                           pipeline(name, textured, uniforms.length / 4), setup, clip, bounds, positions, uv, colors, (float[])uniforms.clone()
                        )
                     );
                  var39 = true;
               } catch (Throwable var33) {
                  if (mesh != null) {
                     try {
                        var6.close();
                     } catch (Throwable var32) {
                        var33.addSuppressed(var32);
                     }
                  }

                  throw var33;
               }

               if (mesh != null) {
                  mesh.close();
               }

               return var39;
            }

            if (mesh != null) {
               mesh.close();
            }

            return var38;
         }

         if (mesh != null) {
            mesh.close();
         }

         return var35;
      }
   }

   private static record Element(
      RenderPipeline pipeline,
      TextureSetup textureSetup,
      ScreenRectangle scissorArea,
      ScreenRectangle bounds,
      float[] positions,
      float[] uv,
      int[] colors,
      float[] parameters
   ) implements GuiElementRenderState {
      @Override
      public void buildVertices(VertexConsumer consumer) {
         BufferBuilderGpuAccessor attributes = (BufferBuilderGpuAccessor)consumer;

         for (int vertex = 0; vertex < this.colors.length; vertex++) {
            consumer.addVertex(this.positions[vertex * 3], this.positions[vertex * 3 + 1], this.positions[vertex * 3 + 2]).setColor(this.colors[vertex]);
            if (this.pipeline.getVertexFormatBinding(0).contains("UV0")) {
               consumer.setUv(this.uv[vertex * 2], this.uv[vertex * 2 + 1]);
            }

            long local = attributes.astolfo$vertexPointer() + (long)this.pipeline.getVertexFormatBinding(0).getElement("EffectLocal").offset();
            MemoryUtil.memPutFloat(local, vertex % 4 >= 2 ? 1.0F : 0.0F);
            MemoryUtil.memPutFloat(local + 4L, vertex % 4 != 1 && vertex % 4 != 2 ? 0.0F : 1.0F);

            for (int element = 0; element < this.parameters.length / 4; element++) {
               long address = attributes.astolfo$vertexPointer() + (long)this.pipeline.getVertexFormatBinding(0).getElement("Effect" + element).offset();
               if (address == 0L) {
                  throw new IllegalStateException("GUI effect attribute missing");
               }

               for (int component = 0; component < 4; component++) {
                  MemoryUtil.memPutFloat(address + (long)component * 4L, this.parameters[element * 4 + component]);
               }
            }
         }
      }
   }
}
