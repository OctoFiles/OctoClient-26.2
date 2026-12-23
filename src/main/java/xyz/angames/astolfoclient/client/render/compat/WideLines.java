package xyz.angames.astolfoclient.client.render.compat;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.MeshData.DrawState;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Vector4f;

final class WideLines {
   static boolean draw(MeshData source) {
      DrawState state = source.drawState();
      boolean strip = state.primitiveTopology() == PrimitiveTopology.DEBUG_LINE_STRIP;
      if (!strip && state.primitiveTopology() != PrimitiveTopology.DEBUG_LINES) {
         return false;
      } else {
         MeshData var3 = source;

         try (ByteBufferBuilder allocator = new ByteBufferBuilder(Math.max(256, state.vertexCount() * 56))) {
            BufferBuilder builder = new BufferBuilder(allocator, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_COLOR);
            VertexFormat format = state.format();
            ByteBuffer bytes = source.vertexBuffer().order(ByteOrder.nativeOrder());
            int stride = format.getVertexSize();
            int position = format.getElement("Position").offset();
            int color = format.getElement("Color").offset();
            Matrix4f transform = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrixCopy());
            Matrix4f inverse = new Matrix4f(transform).invert();
            Window window = Minecraft.getInstance().getWindow();
            float width = (float)window.getWidth();
            float height = (float)window.getHeight();

            for (int i = 0; i + 1 < state.vertexCount(); i += strip ? 1 : 2) {
               int first = i * stride;
               int second = (i + 1) * stride;
               Vector4f a = transform.transform(
                  new Vector4f(bytes.getFloat(first + position), bytes.getFloat(first + position + 4), bytes.getFloat(first + position + 8), 1.0F)
               );
               Vector4f b = transform.transform(
                  new Vector4f(bytes.getFloat(second + position), bytes.getFloat(second + position + 4), bytes.getFloat(second + position + 8), 1.0F)
               );
               float da = a.w - a.z;
               float db = b.w - b.z;
               if (!(da <= 0.0F) || !(db <= 0.0F)) {
                  if (da <= 0.0F) {
                     a.lerp(b, da / (da - db));
                  } else if (db <= 0.0F) {
                     b.lerp(a, db / (db - da));
                  }

                  if (!(a.w <= 0.0F) && !(b.w <= 0.0F)) {
                     float dx = (b.x / b.w - a.x / a.w) * width;
                     float dy = (b.y / b.w - a.y / a.w) * height;
                     float length = (float)Math.sqrt((double)(dx * dx + dy * dy));
                     if (!(length < 1.0E-4F)) {
                        float ox = -dy / length * Math.max(0.1F, RenderSystem.lineWidth) / width;
                        float oy = dx / length * Math.max(0.1F, RenderSystem.lineWidth) / height;
                        int ca = rgba(bytes, first + color);
                        int cb = rgba(bytes, second + color);
                        vertex(builder, inverse, a, ox, oy, ca);
                        vertex(builder, inverse, b, ox, oy, cb);
                        vertex(builder, inverse, b, -ox, -oy, cb);
                        vertex(builder, inverse, a, -ox, -oy, ca);
                     }
                  }
               }
            }

            MeshData result = builder.build();
            if (result != null) {
               BufferRenderer.drawWithGlobalProgram(result);
            }
         } catch (Throwable var33) {
            if (source != null) {
               try {
                  var3.close();
               } catch (Throwable var30) {
                  var33.addSuppressed(var30);
               }
            }

            throw var33;
         }

         if (source != null) {
            source.close();
         }

         return true;
      }
   }

   private static int rgba(ByteBuffer bytes, int offset) {
      return (bytes.get(offset + 3) & 0xFF) << 24 | (bytes.get(offset) & 0xFF) << 16 | (bytes.get(offset + 1) & 0xFF) << 8 | bytes.get(offset + 2) & 0xFF;
   }

   private static void vertex(BufferBuilder builder, Matrix4f inverse, Vector4f point, float x, float y, int color) {
      Vector4f p = inverse.transform(new Vector4f(point.x + x * point.w, point.y + y * point.w, point.z, point.w));
      builder.addVertex(p.x / p.w, p.y / p.w, p.z / p.w).setColor(color);
   }
}
