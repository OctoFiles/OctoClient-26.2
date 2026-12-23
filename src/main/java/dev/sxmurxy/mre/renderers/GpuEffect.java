package dev.sxmurxy.mre.renderers;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.MeshData.DrawState;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;
import xyz.angames.astolfoclient.client.render.compat.PipelineBuilder;

public final class GpuEffect {
   private final RenderPipeline pipeline;
   private final String[] names;
   private final boolean linearSampling;
   private final String name;

   public GpuEffect(String name, VertexFormat format) {
      this.name = name;
      this.linearSampling = name.equals("msdf_font");

      this.names = switch (name) {
         case "rectangle", "texture" -> new String[]{"Size", "Radius", "Smoothness"};
         case "border" -> new String[]{"Size", "Radius", "Thickness", "Smoothness"};
         case "blur" -> new String[]{"Size", "Radius", "Smoothness", "BlurRadius"};
         case "msdf_font" -> new String[]{"Range", "Thickness", "Smoothness", "Outline", "OutlineThickness", "OutlineColor"};
         case "liquidglass" -> new String[]{
         "Size",
         "Radius",
         "Smoothness",
         "CornerSmoothness",
         "GlobalAlpha",
         "FresnelPower",
         "FresnelColor",
         "FresnelAlpha",
         "BaseAlpha",
         "FresnelInvert",
         "FresnelMix",
         "DistortStrength"
      };
         default -> throw new IllegalArgumentException("Unknown effect: " + name);
      };
      PipelineBuilder builder = PipelineBuilder.builder()
         .withLocation(Identifier.fromNamespaceAndPath("mre", "pipeline/" + name))
         .withVertexShader(Identifier.fromNamespaceAndPath("mre", "core/" + name))
         .withFragmentShader(Identifier.fromNamespaceAndPath("mre", "core/" + name))
         .withVertexFormat(format, PrimitiveTopology.QUADS)
         .withUniform("Projection", UniformType.UNIFORM_BUFFER)
         .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
         .withUniform("EffectData", UniformType.UNIFORM_BUFFER)
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthTestFunction(CompareOp.ALWAYS_PASS)
         .withDepthWrite(false)
         .withCull(false);
      if (!name.equals("rectangle") && !name.equals("border")) {
         builder.withSampler("Sampler0");
      }

      this.pipeline = builder.build();
   }

   public GpuEffect.Uniforms uniforms() {
      return new GpuEffect.Uniforms();
   }

   public void draw(MeshData mesh, GpuEffect.Uniforms uniforms, AbstractTexture texture) {
      this.draw(
         mesh,
         uniforms,
         texture == null ? null : texture.getTextureView(),
         texture == null ? null : (this.linearSampling ? RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR) : texture.getSampler())
      );
   }

   public void draw(MeshData mesh, GpuEffect.Uniforms uniforms, GpuTextureView texture, GpuSampler sampler) {
      RenderSystem.assertOnRenderThread();
      if (!GuiEffects.enqueue(this.name, mesh, uniforms.values, texture, sampler)) {
         ByteBuffer data = MemoryUtil.memAlloc(uniforms.values.length * 4);

         try {
            MeshData var6 = mesh;

            try {
               data.asFloatBuffer().put(uniforms.values);
               GpuDevice device = RenderSystem.getDevice();

               try (
                  GpuBuffer parameters = device.createBuffer(() -> "Astolfo effect parameters", 128, data);
                  GpuBuffer vertices = device.createBuffer(() -> "Astolfo effect vertices", 32, mesh.vertexBuffer());
               ) {
                  DrawState state = mesh.drawState();
                  AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
                  GpuBuffer indexBuffer = indices.getBuffer(state.indexCount());
                  GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
                     .writeTransform(RenderSystem.getModelViewMatrixCopy(), new Vector4f(1.0F), new Vector3f(), new Matrix4f());
                  RenderTarget target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
                  GpuTextureView color = RenderSystem.outputColorTextureOverride != null
                     ? RenderSystem.outputColorTextureOverride
                     : target.getColorTextureView();

                  try (RenderPass pass = device.createCommandEncoder().createRenderPass(() -> "Astolfo GUI effect", color, Optional.empty())) {
                     pass.setPipeline(this.pipeline);
                     RenderSystem.bindDefaultUniforms(pass);
                     pass.setUniform("DynamicTransforms", transforms);
                     pass.setUniform("EffectData", parameters);
                     if (!BindGroupLayout.flattenSamplers(this.pipeline.getBindGroupLayouts()).isEmpty()) {
                        if (texture == null || sampler == null) {
                           throw new IllegalStateException("Textured effect needs a texture and sampler");
                        }

                        pass.bindTexture("Sampler0", texture, sampler);
                     }

                     pass.setVertexBuffer(0, vertices.slice());
                     pass.setIndexBuffer(indexBuffer, indices.type());
                     pass.drawIndexed(state.indexCount(), 1, 0, 0, 0);
                  }
               }
            } catch (Throwable var36) {
               if (mesh != null) {
                  try {
                     var6.close();
                  } catch (Throwable var29) {
                     var36.addSuppressed(var29);
                  }
               }

               throw var36;
            }

            if (mesh != null) {
               mesh.close();
            }
         } finally {
            MemoryUtil.memFree(data);
         }
      }
   }

   public final class Uniforms {
      private final float[] values;

      public Uniforms() {
         Objects.requireNonNull(GpuEffect.this);
         super();
         this.values = new float[GpuEffect.this.names.length * 4];
      }

      public GpuEffect.Uniforms.Uniform getUniform(String name) {
         int index = Arrays.asList(GpuEffect.this.names).indexOf(name);
         if (index < 0) {
            throw new IllegalArgumentException("Unknown uniform: " + name);
         } else {
            return new GpuEffect.Uniforms.Uniform(index * 4);
         }
      }

      public final class Uniform {
         private final int offset;

         private Uniform(int offset) {
            Objects.requireNonNull(Uniforms.this);
            super();
            this.offset = offset;
         }

         public void set(float... components) {
            if (components.length > 4) {
               throw new IllegalArgumentException("At most four components");
            } else {
               System.arraycopy(components, 0, Uniforms.this.values, this.offset, components.length);
            }
         }
      }
   }
}
