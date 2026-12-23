package xyz.angames.astolfoclient.client.render.compat;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.MeshData.DrawState;
import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

public final class BufferRenderer {
   private BufferRenderer() {
   }

   public static void draw(MeshData mesh) {
      drawWithGlobalProgram(mesh);
   }

   public static void drawWithGlobalProgram(MeshData mesh) {
      if (!WideLines.draw(mesh)) {
         GpuDevice api = com.mojang.blaze3d.systems.RenderSystem.getDevice();
         ShaderProgram program = RenderSystem.program;
         if (program == null) {
            throw new IllegalStateException("No effect selected");
         } else {
            GlUniform depthRange = program.getUniform("uDepthZeroToOne");
            if (depthRange != null) {
               depthRange.set(api.getDeviceInfo().isZZeroToOne() ? 1.0F : 0.0F);
            }

            GlUniform skyDepthRange = program.getUniform("uDepthRange");
            if (skyDepthRange != null) {
               skyDepthRange.set(api.getDeviceInfo().isZZeroToOne() ? 1.0F : 0.0F);
            }

            ByteBuffer data = program.parameters();

            try {
               MeshData var6 = mesh;

               try (
                  GpuBuffer vertices = api.createBuffer(() -> "Astolfo world vertices", 32, mesh.vertexBuffer());
                  GpuBuffer parameters = api.createBuffer(() -> "Astolfo world uniforms", 128, data);
               ) {
                  DrawState state = mesh.drawState();
                  RenderPipeline pipeline = program.pipeline(state.format(), state.primitiveTopology());
                  AutoStorageIndexBuffer indices = com.mojang.blaze3d.systems.RenderSystem.getSequentialBuffer(state.primitiveTopology());
                  GpuBuffer indexBuffer = indices.getBuffer(state.indexCount());
                  RenderTarget target = RenderSystem.target != null ? RenderSystem.target : Minecraft.getInstance().gameRenderer.mainRenderTarget();
                  GpuTextureView color = com.mojang.blaze3d.systems.RenderSystem.outputColorTextureOverride;
                  GpuTextureView depth = com.mojang.blaze3d.systems.RenderSystem.outputDepthTextureOverride;
                  if (color == null || RenderSystem.target != null) {
                     color = target.getColorTextureView();
                  }

                  if (depth == null && RenderSystem.depth) {
                     depth = target.getDepthTextureView();
                  }

                  if (!RenderSystem.depth && !RenderSystem.depthWrite) {
                     depth = null;
                  }

                  GpuBufferSlice transform = com.mojang.blaze3d.systems.RenderSystem.getDynamicUniforms()
                     .writeTransform(RenderSystem.getModelViewMatrixCopy(), new Vector4f(1.0F), new Vector3f(), new Matrix4f());

                  try (RenderPass pass = api.createCommandEncoder()
                        .createRenderPass(() -> "Astolfo world effect", color, Optional.empty(), depth, OptionalDouble.empty())) {
                     pass.setPipeline(pipeline);
                     if (!program.screen) {
                        com.mojang.blaze3d.systems.RenderSystem.bindDefaultUniforms(pass);
                        pass.setUniform("DynamicTransforms", transform);
                     }

                     pass.setUniform("EffectData", parameters);

                     for (int slot = 0; slot < program.samplers().size(); slot++) {
                        RenderSystem.TextureBinding texture = RenderSystem.textures.get(slot);
                        if (texture == null) {
                           throw new IllegalStateException("Missing texture slot " + slot);
                        }

                        pass.bindTexture(program.samplers().get(slot), texture.view(), texture.sampler());
                     }

                     pass.setVertexBuffer(0, vertices.slice());
                     pass.setIndexBuffer(indexBuffer, indices.type());
                     pass.drawIndexed(state.indexCount(), 1, 0, 0, 0);
                  }
               } catch (Throwable var37) {
                  if (mesh != null) {
                     try {
                        var6.close();
                     } catch (Throwable var30) {
                        var37.addSuppressed(var30);
                     }
                  }

                  throw var37;
               }

               if (mesh != null) {
                  mesh.close();
               }
            } finally {
               MemoryUtil.memFree(data);
            }
         }
      }
   }
}
