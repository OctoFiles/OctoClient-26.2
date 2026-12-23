package dev.beli.skylyrics.render;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.beli.skylyrics.SkyLyricsClient;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

final class AddedLightType {
   static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
      .withLocation(SkyLyricsClient.id("pipeline/added_light"))
      .withVertexShader("core/rendertype_lightning")
      .withFragmentShader("core/rendertype_lightning")
      .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
      .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
      .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
      .withDepthStencilState(new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false))
      .build();
   private static final RenderType TYPE = RenderType.create("skylyrics_added_light", RenderSetup.builder(PIPELINE).createRenderSetup());

   private AddedLightType() {
   }

   static RenderType get(boolean shaders) {
      return shaders ? RenderTypes.dragonRays() : TYPE;
   }
}
