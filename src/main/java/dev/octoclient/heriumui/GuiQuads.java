package dev.octoclient.heriumui;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

final class GuiQuads {
   private float[] xy = new float[128];
   private float[] uv = new float[128];
   private int[] colors = new int[64];
   private int count;
   private float minX;
   private float minY;
   private float maxX;
   private float maxY;

   GuiQuads reset() {
      this.count = 0;
      this.minX = this.minY = Float.MAX_VALUE;
      this.maxX = this.maxY = -Float.MAX_VALUE;
      return this;
   }

   void quad(float[] corners, float[] coords, int[] tints) {
      if (this.count * 8 + 8 > this.xy.length) {
         this.xy = Arrays.copyOf(this.xy, this.xy.length * 2);
         this.uv = Arrays.copyOf(this.uv, this.uv.length * 2);
         this.colors = Arrays.copyOf(this.colors, this.colors.length * 2);
      }

      float area = 0.0F;

      for (int k = 0; k < 4; k++) {
         int n = (k + 1) % 4;
         area += corners[k * 2] * corners[n * 2 + 1] - corners[n * 2] * corners[k * 2 + 1];
      }

      int[] order = area > 0.0F ? new int[]{0, 3, 2, 1} : new int[]{0, 1, 2, 3};

      for (int k = 0; k < 4; k++) {
         int from = order[k];
         int o = this.count * 8 + k * 2;
         this.xy[o] = corners[from * 2];
         this.xy[o + 1] = corners[from * 2 + 1];
         this.uv[o] = coords[from * 2];
         this.uv[o + 1] = coords[from * 2 + 1];
         this.colors[this.count * 4 + k] = tints[from];
         this.minX = Math.min(this.minX, this.xy[o]);
         this.minY = Math.min(this.minY, this.xy[o + 1]);
         this.maxX = Math.max(this.maxX, this.xy[o]);
         this.maxY = Math.max(this.maxY, this.xy[o + 1]);
      }

      this.count++;
   }

   void submit(GuiGraphics context, RenderPipeline pipeline, Identifier texture) {
      if (this.count != 0) {
         AbstractTexture abstractTexture = Minecraft.getInstance().getTextureManager().getTexture(texture);
         Matrix3x2f pose = new Matrix3x2f(context.pose());
         ScreenRectangle scissor = context.scissorStack.peek();
         int left = (int)Math.floor(this.minX);
         int top = (int)Math.floor(this.minY);
         ScreenRectangle area = new ScreenRectangle(left, top, Math.max(1, (int)Math.ceil(this.maxX) - left), Math.max(1, (int)Math.ceil(this.maxY) - top))
            .transformMaxBounds(pose);
         ScreenRectangle bounds = scissor != null ? scissor.intersection(area) : area;
         context.guiRenderState
            .addGuiElement(
               new GuiQuads.Element(
                  pipeline,
                  TextureSetup.singleTexture(abstractTexture.getTextureView(), abstractTexture.getSampler()),
                  pose,
                  Arrays.copyOf(this.xy, this.count * 8),
                  Arrays.copyOf(this.uv, this.count * 8),
                  Arrays.copyOf(this.colors, this.count * 4),
                  this.count,
                  scissor,
                  bounds
               )
            );
         this.count = 0;
      }
   }

   private record Element(
      RenderPipeline pipeline,
      TextureSetup textureSetup,
      Matrix3x2f pose,
      float[] xy,
      float[] uv,
      int[] colors,
      int quads,
      ScreenRectangle scissorArea,
      ScreenRectangle bounds
   ) implements GuiElementRenderState {
      public void buildVertices(VertexConsumer consumer) {
         for (int i = 0; i < this.quads; i++) {
            for (int k = 0; k < 4; k++) {
               int o = i * 8 + k * 2;
               consumer.addVertexWith2DPose(this.pose, this.xy[o], this.xy[o + 1]).setUv(this.uv[o], this.uv[o + 1]).setColor(this.colors[i * 4 + k]);
            }
         }
      }

      public ScreenRectangle comp_4274() {
         return this.bounds;
      }
   }
}
