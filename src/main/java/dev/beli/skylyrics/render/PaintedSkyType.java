package dev.beli.skylyrics.render;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.beli.skylyrics.SkyLyricsClient;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

final class PaintedSkyType {
   static final String FRAGMENT = "skylyrics:core/painted_sky_1_21_9";
   static final String PROGRAM = "";
   static final RenderPipeline PIPELINE = pipeline("pipeline/painted_sky", Identifier.parse("skylyrics:core/painted_sky_1_21_9"));
   static final RenderPipeline VANILLA_PIPELINE = pipeline("pipeline/painted_sky_vanilla", Identifier.withDefaultNamespace("core/text_background"));
   private static final RenderType TYPE = type("skylyrics_painted_sky", PIPELINE);
   private static final RenderType VANILLA_FRAGMENT = type("skylyrics_painted_sky_vanilla", VANILLA_PIPELINE);

   private PaintedSkyType() {
   }

   static RenderType get(boolean shaders) {
      return shaders ? RenderTypes.textBackground() : (compiles() ? TYPE : VANILLA_FRAGMENT);
   }

   private static RenderPipeline pipeline(String location, Identifier fragment) {
      return RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
         .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
         .withBindGroupLayout(BindGroupLayouts.FOG)
         .withLocation(SkyLyricsClient.id(location))
         .withVertexShader("core/text_background")
         .withFragmentShader(fragment)
         .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
         .withDepthStencilState(new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false))
         .withBindGroupLayout(BindGroupLayouts.SAMPLER2)
         .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_LIGHTMAP)
         .withPrimitiveTopology(PrimitiveTopology.QUADS)
         .build();
   }

   private static RenderType type(String name, RenderPipeline pipeline) {
      return RenderType.create(name, RenderSetup.builder(pipeline).useLightmap().sortOnUpload().createRenderSetup());
   }

   private static boolean compiles() {
      GpuDevice device = RenderSystem.tryGetDevice();
      return device == null || device.precompilePipeline(PIPELINE).isValid();
   }
}
