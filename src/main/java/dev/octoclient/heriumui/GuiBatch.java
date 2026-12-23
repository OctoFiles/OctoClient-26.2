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

final class GuiBatch {
   private int[] xy = new int[64];
   private float[] uv = new float[64];
   private int[] colors = new int[16];
   private boolean tinted;
   private int count;
   private int minX;
   private int minY;
   private int maxX;
   private int maxY;

   GuiBatch reset() {
      this.count = 0;
      this.tinted = false;
      this.minX = this.minY = Integer.MAX_VALUE;
      this.maxX = this.maxY = Integer.MIN_VALUE;
      return this;
   }

   void fill(int x1, int y1, int x2, int y2) {
      this.quad(Math.min(x1, x2), Math.min(y1, y2), Math.max(x1, x2), Math.max(y1, y2), 0.0F, 0.0F, 0.0F, 0.0F);
   }

   void quad(int x1, int y1, int x2, int y2, float u1, float v1, float u2, float v2) {
      this.quad(x1, y1, x2, y2, u1, v1, u2, v2, 0);
   }

   void quad(int x1, int y1, int x2, int y2, float u1, float v1, float u2, float v2, int color) {
      if (x2 > x1 && y2 > y1) {
         if (this.count * 4 + 4 > this.xy.length) {
            this.xy = Arrays.copyOf(this.xy, this.xy.length * 2);
            this.uv = Arrays.copyOf(this.uv, this.uv.length * 2);
         }

         if (this.count + 1 > this.colors.length) {
            this.colors = Arrays.copyOf(this.colors, this.colors.length * 2);
         }

         int o = this.count * 4;
         this.xy[o] = x1;
         this.xy[o + 1] = y1;
         this.xy[o + 2] = x2;
         this.xy[o + 3] = y2;
         this.uv[o] = u1;
         this.uv[o + 1] = v1;
         this.uv[o + 2] = u2;
         this.uv[o + 3] = v2;
         this.colors[this.count] = color;
         if (color != 0) {
            this.tinted = true;
         }

         this.count++;
         this.minX = Math.min(this.minX, x1);
         this.minY = Math.min(this.minY, y1);
         this.maxX = Math.max(this.maxX, x2);
         this.maxY = Math.max(this.maxY, y2);
      }
   }

   void submitColored(GuiGraphics context, RenderPipeline pipeline, int color) {
      this.submit(context, pipeline, TextureSetup.noTexture(), false, color);
   }

   void submitTextured(GuiGraphics context, RenderPipeline pipeline, Identifier texture, int color) {
      if (this.count != 0) {
         AbstractTexture abstractTexture = Minecraft.getInstance().getTextureManager().getTexture(texture);
         this.submit(context, pipeline, TextureSetup.singleTexture(abstractTexture.getTextureView(), abstractTexture.getSampler()), true, color);
      }
   }

   private void submit(GuiGraphics context, RenderPipeline pipeline, TextureSetup textureSetup, boolean textured, int color) {
      if (this.count != 0) {
         Matrix3x2f pose = new Matrix3x2f(context.pose());
         ScreenRectangle scissor = context.scissorStack.peek();
         ScreenRectangle area = new ScreenRectangle(this.minX, this.minY, this.maxX - this.minX, this.maxY - this.minY).transformMaxBounds(pose);
         ScreenRectangle bounds = scissor != null ? scissor.intersection(area) : area;
         int[] tints = null;
         if (this.tinted) {
            tints = Arrays.copyOf(this.colors, this.count);

            for (int i = 0; i < this.count; i++) {
               if (tints[i] == 0) {
                  tints[i] = color;
               }
            }
         }

         context.guiRenderState
            .addGuiElement(
               new GuiBatch.Element(
                  pipeline,
                  textureSetup,
                  pose,
                  Arrays.copyOf(this.xy, this.count * 4),
                  textured ? Arrays.copyOf(this.uv, this.count * 4) : null,
                  tints,
                  this.count,
                  color,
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
      int[] xy,
      float[] uv,
      int[] colors,
      int quads,
      int color,
      ScreenRectangle scissorArea,
      ScreenRectangle bounds
   ) implements GuiElementRenderState {
      public void buildVertices(VertexConsumer consumer) {
         for (int i = 0; i < this.quads; i++) {
            int o = i * 4;
            float x1 = this.xy[o];
            float y1 = this.xy[o + 1];
            float x2 = this.xy[o + 2];
            float y2 = this.xy[o + 3];
            int tint = this.colors == null ? this.color : this.colors[i];
            if (this.uv == null) {
               consumer.addVertexWith2DPose(this.pose, x1, y1).setColor(tint);
               consumer.addVertexWith2DPose(this.pose, x1, y2).setColor(tint);
               consumer.addVertexWith2DPose(this.pose, x2, y2).setColor(tint);
               consumer.addVertexWith2DPose(this.pose, x2, y1).setColor(tint);
            } else {
               float u1 = this.uv[o];
               float v1 = this.uv[o + 1];
               float u2 = this.uv[o + 2];
               float v2 = this.uv[o + 3];
               consumer.addVertexWith2DPose(this.pose, x1, y1).setUv(u1, v1).setColor(tint);
               consumer.addVertexWith2DPose(this.pose, x1, y2).setUv(u1, v2).setColor(tint);
               consumer.addVertexWith2DPose(this.pose, x2, y2).setUv(u2, v2).setColor(tint);
               consumer.addVertexWith2DPose(this.pose, x2, y1).setUv(u2, v1).setColor(tint);
            }
         }
      }

      public ScreenRectangle comp_4274() {
         return this.bounds;
      }
   }
}
