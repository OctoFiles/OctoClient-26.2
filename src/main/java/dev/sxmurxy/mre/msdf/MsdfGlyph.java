package dev.sxmurxy.mre.msdf;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class MsdfGlyph {
   private final int code;
   private final float minU;
   private final float maxU;
   private final float minV;
   private final float maxV;
   private final float advance;
   private final float topPosition;
   private final float width;
   private final float height;

   public MsdfGlyph(FontData.GlyphData data, float atlasWidth, float atlasHeight) {
      this(data, data.unicode(), atlasWidth, atlasHeight);
   }

   public MsdfGlyph(FontData.GlyphData data, int unicodeCode, float atlasWidth, float atlasHeight) {
      this.code = unicodeCode;
      this.advance = data.advance();
      FontData.BoundsData atlasBounds = data.atlasBounds();
      if (atlasBounds != null) {
         this.minU = atlasBounds.left() / atlasWidth;
         this.maxU = atlasBounds.right() / atlasWidth;
         this.minV = 1.0F - atlasBounds.top() / atlasHeight;
         this.maxV = 1.0F - atlasBounds.bottom() / atlasHeight;
      } else {
         this.maxV = 0.0F;
         this.minV = 0.0F;
         this.maxU = 0.0F;
         this.minU = 0.0F;
      }

      FontData.BoundsData planeBounds = data.planeBounds();
      if (planeBounds != null) {
         this.width = planeBounds.right() - planeBounds.left();
         this.height = planeBounds.top() - planeBounds.bottom();
         this.topPosition = planeBounds.top();
      } else {
         this.topPosition = 0.0F;
         this.height = 0.0F;
         this.width = 0.0F;
      }
   }

   public float apply(Matrix4f matrix, VertexConsumer consumer, float size, float x, float y, float z, int color) {
      float width = this.width * size;
      float height = this.height * size;
      float var10;
      consumer.addVertex(matrix, x, var10 = y - this.topPosition * size, z).setUv(this.minU, this.minV).setColor(color);
      consumer.addVertex(matrix, x, var10 + height, z).setUv(this.minU, this.maxV).setColor(color);
      consumer.addVertex(matrix, x + width, var10 + height, z).setUv(this.maxU, this.maxV).setColor(color);
      consumer.addVertex(matrix, x + width, var10, z).setUv(this.maxU, this.minV).setColor(color);
      return this.advance * size;
   }

   public float getWidth(float size) {
      return this.advance * size;
   }

   public int getCharCode() {
      return this.code;
   }

   public float getTopPosition() {
      return this.topPosition;
   }
}
