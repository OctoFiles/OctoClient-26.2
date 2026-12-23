package xyz.angames.astolfoclient.client.render.compat;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Optional;
import net.minecraft.resources.Identifier;

public final class PipelineBuilder {
   private final Builder builder = RenderPipeline.builder();
   private final com.mojang.blaze3d.pipeline.BindGroupLayout.Builder layout = BindGroupLayout.builder();
   private CompareOp depth = CompareOp.GREATER_THAN_OR_EQUAL;
   private boolean writeDepth = true;
   private boolean hasBindings;
   private BlendFunction blend;

   public static PipelineBuilder builder() {
      return new PipelineBuilder();
   }

   public PipelineBuilder withLocation(Identifier id) {
      this.builder.withLocation(id);
      return this;
   }

   public PipelineBuilder withVertexShader(Identifier id) {
      this.builder.withVertexShader(id);
      return this;
   }

   public PipelineBuilder withFragmentShader(Identifier id) {
      this.builder.withFragmentShader(id);
      return this;
   }

   public PipelineBuilder withVertexFormat(VertexFormat format, PrimitiveTopology topology) {
      this.builder.withVertexBinding(0, format).withPrimitiveTopology(topology);
      return this;
   }

   public PipelineBuilder withUniform(String name, UniformType type) {
      this.layout.withUniform(name, type);
      this.hasBindings = true;
      return this;
   }

   public PipelineBuilder withSampler(String name) {
      this.layout.withSampler(name);
      this.hasBindings = true;
      return this;
   }

   public PipelineBuilder withBlend(BlendFunction value) {
      this.blend = value;
      return this;
   }

   public PipelineBuilder withoutBlend() {
      this.blend = null;
      return this;
   }

   public PipelineBuilder withCull(boolean value) {
      this.builder.withCull(value);
      return this;
   }

   public PipelineBuilder withDepthWrite(boolean value) {
      this.writeDepth = value;
      return this;
   }

   public PipelineBuilder withDepthTestFunction(CompareOp value) {
      this.depth = value;
      return this;
   }

   public RenderPipeline build() {
      if (this.hasBindings) {
         this.builder.withBindGroupLayout(this.layout.build());
      }

      this.builder.withColorTargetState(this.blend == null ? ColorTargetState.DEFAULT : new ColorTargetState(this.blend));
      this.builder
         .withDepthStencilState(
            this.depth == CompareOp.ALWAYS_PASS && !this.writeDepth ? Optional.empty() : Optional.of(new DepthStencilState(this.depth, this.writeDepth))
         );
      return this.builder.build();
   }
}
