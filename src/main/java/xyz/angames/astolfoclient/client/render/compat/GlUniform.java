package xyz.angames.astolfoclient.client.render.compat;

import java.nio.ByteBuffer;
import org.joml.Matrix4f;

public final class GlUniform {
   private final float[] values;
   private final boolean integer;
   private final int offset;

   GlUniform(int count, boolean integer) {
      this.values = new float[Math.max(4, count)];
      this.integer = integer;
      this.offset = 0;
   }

   private GlUniform(float[] values, int offset, boolean integer) {
      this.values = values;
      this.offset = offset;
      this.integer = integer;
   }

   GlUniform element(int index) {
      if (index >= 0 && index * 4 < this.values.length) {
         return new GlUniform(this.values, index * 4, this.integer);
      } else {
         throw new IndexOutOfBoundsException(index);
      }
   }

   public void set(float... value) {
      System.arraycopy(value, 0, this.values, this.offset, Math.min(value.length, this.values.length - this.offset));
   }

   public void set(Matrix4f matrix) {
      matrix.get(this.values);
   }

   public void set(int value) {
      this.values[this.offset] = (float)value;
   }

   void write(ByteBuffer target) {
      for (float v : this.values) {
         if (this.integer) {
            target.putInt((int)v);
         } else {
            target.putFloat(v);
         }
      }
   }

   int size() {
      return this.values.length * 4;
   }

   void writeAt(ByteBuffer target, int start, int components, int length, int stride) {
      for (int item = 0; item < length; item++) {
         for (int component = 0; component < components; component++) {
            int source = item * Math.max(4, components) + component;
            int destination = start + item * stride + component * 4;
            if (this.integer) {
               target.putInt(destination, (int)this.values[source]);
            } else {
               target.putFloat(destination, this.values[source]);
            }
         }
      }
   }
}
