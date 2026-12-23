package xyz.angames.astolfoclient.client.render.compat;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.resources.Identifier;

public final class ScreenPass {
   private static final Map<String, ShaderProgram> PROGRAMS = new HashMap<>();
   private final ShaderProgram program;
   private final Map<Integer, RenderSystem.TextureBinding> inputs = new HashMap<>();
   private BlendFunction blendFunction = BlendFunction.TRANSLUCENT;

   public ScreenPass(String name) {
      this.program = PROGRAMS.computeIfAbsent(
         name,
         n -> new ShaderProgram(
               new ShaderProgramKey(Identifier.fromNamespaceAndPath("astolfoclient", "core/" + n), DefaultVertexFormat.POSITION_TEX, ShaderDefines.EMPTY)
            )
      );
   }

   public ScreenPass uniform(String name, float... values) {
      GlUniform uniform = this.program.getUniform(name);
      if (uniform != null) {
         uniform.set(values);
      }

      return this;
   }

   public ScreenPass blend(BlendFunction value) {
      this.blendFunction = value;
      return this;
   }

   public ScreenPass texture(int slot, GpuTextureView texture, boolean linear) {
      GpuSampler sampler = com.mojang.blaze3d.systems.RenderSystem.getSamplerCache().getClampToEdge(linear ? FilterMode.LINEAR : FilterMode.NEAREST);
      this.inputs.put(slot, new RenderSystem.TextureBinding(texture, sampler));
      return this;
   }

   public void draw(RenderTarget target) {
      this.draw(target, false);
   }

   public void draw(RenderTarget target, boolean blending) {
      BufferBuilder mesh = Tesselator.getInstance().begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX);
      mesh.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F, 0.0F);
      mesh.addVertex(1.0F, -1.0F, 0.0F).setUv(1.0F, 0.0F);
      mesh.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, 1.0F);
      mesh.addVertex(-1.0F, 1.0F, 0.0F).setUv(0.0F, 1.0F);
      this.drawMesh(mesh.buildOrThrow(), target, false, CompareOp.ALWAYS_PASS, blending);
   }

   public void drawMesh(MeshData mesh, RenderTarget target, boolean depthTest, CompareOp depthFunction, boolean blending) {
      ShaderProgram savedProgram = RenderSystem.program;
      RenderTarget savedTarget = RenderSystem.target;
      HashMap<Integer, RenderSystem.TextureBinding> savedTextures = new HashMap<>(RenderSystem.textures);
      boolean blend = RenderSystem.blend;
      boolean depth = RenderSystem.depth;
      boolean write = RenderSystem.depthWrite;
      boolean cull = RenderSystem.cull;
      CompareOp savedDepthFunction = RenderSystem.depthFunction;
      BlendFunction savedBlendFunction = RenderSystem.blendFunction;

      try {
         program = this.program;
         RenderSystem.target = target;
         RenderSystem.textures.clear();
         RenderSystem.textures.putAll(this.inputs);
         RenderSystem.blend = blending;
         RenderSystem.depth = depthTest;
         RenderSystem.depthWrite = false;
         RenderSystem.cull = false;
         RenderSystem.depthFunction = depthFunction;
         RenderSystem.blendFunction = this.blendFunction;
         BufferRenderer.drawWithGlobalProgram(mesh);
      } finally {
         program = savedProgram;
         RenderSystem.target = savedTarget;
         RenderSystem.textures.clear();
         RenderSystem.textures.putAll(savedTextures);
         RenderSystem.blend = blend;
         RenderSystem.depth = depth;
         RenderSystem.depthWrite = write;
         RenderSystem.cull = cull;
         RenderSystem.depthFunction = savedDepthFunction;
         RenderSystem.blendFunction = savedBlendFunction;
      }
   }
}
