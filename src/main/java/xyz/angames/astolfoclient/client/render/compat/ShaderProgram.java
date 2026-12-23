package xyz.angames.astolfoclient.client.render.compat;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.lwjgl.system.MemoryUtil;

public final class ShaderProgram {
   private final ShaderProgramKey key;
   boolean screen;
   private final Map<String, GlUniform> uniforms = new LinkedHashMap<>();
   private final List<String> samplers = new ArrayList<>();
   private final Map<ShaderProgram.Variant, RenderPipeline> variants = new HashMap<>();
   private final List<ShaderProgram.Layout> layouts = new ArrayList<>();
   private int blockSize;

   ShaderProgram(ShaderProgramKey key) {
      this.key = key;
      String asset = "assets/" + key.configId().getNamespace() + "/shaders/" + key.configId().getPath() + ".json";

      try {
         try (InputStream stream = ShaderProgram.class.getClassLoader().getResourceAsStream(asset)) {
            if (stream == null) {
               throw new IllegalArgumentException("Missing shader description: " + asset);
            }

            JsonObject config = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            this.screen = config.has("screen") && config.get("screen").getAsBoolean();
            this.blockSize = config.has("blockSize") ? config.get("blockSize").getAsInt() : 0;

            for (JsonElement element : config.getAsJsonArray("uniforms")) {
               JsonObject spec = element.getAsJsonObject();
               String name = spec.get("name").getAsString();
               if (!name.equals("ModelViewMat") && !name.equals("ProjMat")) {
                  GlUniform value = new GlUniform(spec.get("count").getAsInt(), spec.get("type").getAsString().equals("int"));
                  JsonArray defaults = spec.getAsJsonArray("values");
                  float[] data = new float[defaults.size()];

                  for (int i = 0; i < data.length; i++) {
                     data[i] = defaults.get(i).getAsFloat();
                  }

                  value.set(data);
                  this.uniforms.put(name, value);
                  if (spec.has("offset")) {
                     this.layouts
                        .add(
                           new ShaderProgram.Layout(
                              name,
                              spec.get("offset").getAsInt(),
                              spec.get("components").getAsInt(),
                              spec.get("length").getAsInt(),
                              spec.get("stride").getAsInt()
                           )
                        );
                  }
               }
            }

            for (JsonElement elementx : config.getAsJsonArray("samplers")) {
               this.samplers.add(elementx.getAsJsonObject().get("name").getAsString());
            }
         }
      } catch (IOException var15) {
         throw new IllegalStateException("Loading " + asset, var15);
      }
   }

   public GlUniform getUniform(String name) {
      int start = name.indexOf(91);
      if (start >= 0 && name.endsWith("]")) {
         GlUniform array = this.uniforms.get(name.substring(0, start));
         return array == null ? null : array.element(Integer.parseInt(name.substring(start + 1, name.length() - 1)));
      } else {
         return this.uniforms.get(name);
      }
   }

   public Map<String, GlUniform> getUniformsByName() {
      return Collections.unmodifiableMap(this.uniforms);
   }

   List<String> samplers() {
      return this.samplers;
   }

   ByteBuffer parameters() {
      GlUniform color = this.getUniform("ColorModulator");
      if (color != null && !this.screen) {
         color.set(RenderSystem.color);
      }

      if (this.layouts.isEmpty()) {
         ByteBuffer data = MemoryUtil.memAlloc(this.uniforms.values().stream().mapToInt(GlUniform::size).sum());
         this.uniforms.values().forEach(v -> v.write(data));
         return data.flip();
      } else {
         ByteBuffer data = MemoryUtil.memCalloc(this.blockSize);

         for (ShaderProgram.Layout layout : this.layouts) {
            this.uniforms.get(layout.name).writeAt(data, layout.offset, layout.components, layout.length, layout.stride);
         }

         return data;
      }
   }

   RenderPipeline pipeline(VertexFormat format, PrimitiveTopology mode) {
      ShaderProgram.Variant variant = new ShaderProgram.Variant(
         format,
         mode,
         RenderSystem.depth,
         RenderSystem.depthWrite,
         RenderSystem.cull,
         RenderSystem.blend,
         RenderSystem.depthFunction,
         RenderSystem.blendFunction
      );
      return this.variants
         .computeIfAbsent(
            variant,
            v -> {
               PipelineBuilder builder = PipelineBuilder.builder()
                  .withLocation(
                     Identifier.fromNamespaceAndPath(
                        "astolfoclient", "pipeline/" + this.key.configId().getPath().replace('/', '_') + "_" + this.variants.size()
                     )
                  )
                  .withVertexShader(this.key.configId())
                  .withFragmentShader(this.key.configId())
                  .withVertexFormat(format, mode)
                  .withDepthTestFunction(v.depth ? v.depthFunction : CompareOp.ALWAYS_PASS)
                  .withDepthWrite(v.depthWrite)
                  .withCull(v.cull);
               if (v.blend) {
                  builder.withBlend(v.blendFunction);
               } else {
                  builder.withoutBlend();
               }

               if (!this.screen) {
                  builder.withUniform("Projection", UniformType.UNIFORM_BUFFER).withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER);
               }

               if (!this.uniforms.isEmpty()) {
                  builder.withUniform("EffectData", UniformType.UNIFORM_BUFFER);
               }

               this.samplers.forEach(builder::withSampler);
               return builder.build();
            }
         );
   }

   private static record Layout(String name, int offset, int components, int length, int stride) {
   }

   private static record Variant(
      VertexFormat format,
      PrimitiveTopology mode,
      boolean depth,
      boolean depthWrite,
      boolean cull,
      boolean blend,
      CompareOp depthFunction,
      BlendFunction blendFunction
   ) {
   }
}
