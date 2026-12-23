package dev.beli.skylyrics.render;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class SkyMesh {
   final int rows;
   final int cols;
   final float[] x;
   final float[] y;
   final float[] z;
   final int[] rgb;
   private int[] first;
   private int[] corners;
   private float[] columnYaw;
   private float[] rowHeight;
   private boolean[] columnShown;
   private float[] wedgeX;
   private float[] wedgeY;
   private float[] wedgeZ;
   private float[] wedgeRadius;
   private float capX;
   private float capY;
   private float capZ;
   private float capRadius = -1.0F;
   private final KeptQuads kept;
   private float keptCos = Float.NaN;
   private float keptSin = Float.NaN;
   private float keptR = Float.NaN;

   SkyMesh(int rows, int cols) {
      this(rows, cols, rows * cols, (rows - 1) * (cols - 1));
   }

   private SkyMesh(int rows, int cols, int points, int quads) {
      this.rows = rows;
      this.cols = cols;
      this.x = new float[points];
      this.y = new float[points];
      this.z = new float[points];
      this.rgb = new int[points];
      this.kept = new KeptQuads(quads);
   }

   int quads() {
      return this.corners == null ? (this.rows - 1) * (this.cols - 1) : this.corners.length / 4;
   }

   int firstQuad(int cell) {
      return this.first == null ? cell : this.first[cell];
   }

   int corner(int q, int m) {
      if (this.corners != null) {
         return this.corners[q * 4 + m];
      } else {
         int k = q / (this.cols - 1) * this.cols + q % (this.cols - 1);
         return m == 0 ? k : (m == 1 ? k + 1 : (m == 2 ? k + this.cols + 1 : k + this.cols));
      }
   }

   SkyMesh cut(SkyCut.Cover... covers) {
      int cells = (this.rows - 1) * (this.cols - 1);
      List<float[]> extraPlace = new ArrayList<>();
      List<Integer> extraColour = new ArrayList<>();
      int[] starts = new int[cells + 1];
      int[] quadCorners = new int[cells * 4];
      int quads = 0;

      for (int cell = 0; cell < cells; cell++) {
         starts[cell] = quads;
         int a = this.corner(cell, 0);
         int b = this.corner(cell, 1);
         int c = this.corner(cell, 2);
         int d = this.corner(cell, 3);
         int[][] tris = new int[][]{{a, b, c}, {c, d, a}};
         List<SkyCut.Piece>[] left = new List[2];
         boolean cutAny = false;

         for (int t = 0; t < 2; t++) {
            left[t] = SkyCut.uncovered(SkyCut.Piece.triangle(this.point(tris[t][0]), this.point(tris[t][1]), this.point(tris[t][2])), covers);
            cutAny |= left[t] != null;
         }

         if (!cutAny) {
            quadCorners = room(quadCorners, quads + 1);
            System.arraycopy(new int[]{a, b, c, d}, 0, quadCorners, quads * 4, 4);
            quads++;
         } else {
            for (int t = 0; t < 2; t++) {
               int[] tri = tris[t];
               if (left[t] == null) {
                  quadCorners = room(quadCorners, quads + 1);
                  System.arraycopy(new int[]{tri[0], tri[1], tri[2], tri[2]}, 0, quadCorners, quads * 4, 4);
                  quads++;
               } else {
                  for (SkyCut.Piece p : left[t]) {
                     int[] kept = new int[p.n];
                     int n = 0;

                     for (int v = 0; v < p.n; v++) {
                        if (n == 0 || apart(p, kept[n - 1], v)) {
                           kept[n++] = v;
                        }
                     }

                     while (n > 1 && !apart(p, kept[n - 1], kept[0])) {
                        n--;
                     }

                     if (n >= 3) {
                        int[] at = new int[n];

                        for (int k = 0; k < n; k++) {
                           int vx = kept[k];
                           at[k] = this.rows * this.cols + extraPlace.size();
                           extraPlace.add(new float[]{(float)p.x[vx], (float)p.y[vx], (float)p.z[vx]});
                           extraColour.add(blend(this.rgb[tri[0]], this.rgb[tri[1]], this.rgb[tri[2]], p.wa[vx], p.wb[vx], p.wc[vx]));
                        }

                        for (int vx = 1; vx + 1 < n; vx += 2) {
                           quadCorners = room(quadCorners, quads + 1);
                           System.arraycopy(new int[]{at[0], at[vx], at[vx + 1], at[Math.min(vx + 2, n - 1)]}, 0, quadCorners, quads * 4, 4);
                           quads++;
                        }
                     }
                  }
               }
            }
         }
      }

      starts[cells] = quads;
      SkyMesh out = new SkyMesh(this.rows, this.cols, this.rows * this.cols + extraPlace.size(), quads);
      System.arraycopy(this.x, 0, out.x, 0, this.rows * this.cols);
      System.arraycopy(this.y, 0, out.y, 0, this.rows * this.cols);
      System.arraycopy(this.z, 0, out.z, 0, this.rows * this.cols);
      System.arraycopy(this.rgb, 0, out.rgb, 0, this.rows * this.cols);

      for (int e = 0; e < extraPlace.size(); e++) {
         float[] p = extraPlace.get(e);
         out.x[this.rows * this.cols + e] = p[0];
         out.y[this.rows * this.cols + e] = p[1];
         out.z[this.rows * this.cols + e] = p[2];
         out.rgb[this.rows * this.cols + e] = extraColour.get(e);
      }

      out.first = starts;
      out.corners = Arrays.copyOf(quadCorners, quads * 4);
      out.columnYaw = this.columnYaw;
      out.rowHeight = this.rowHeight;
      out.columnShown = this.columnShown == null ? null : new boolean[this.columnShown.length];
      out.wedgeX = this.wedgeX;
      out.wedgeY = this.wedgeY;
      out.wedgeZ = this.wedgeZ;
      out.wedgeRadius = this.wedgeRadius;
      out.capX = this.capX;
      out.capY = this.capY;
      out.capZ = this.capZ;
      out.capRadius = this.capRadius;
      return out;
   }

   SkyCut.Cover outline() {
      int n = this.cols - 1;
      int last = (this.rows - 1) * this.cols;
      return SkyCut.round(
         Arrays.copyOfRange(this.x, last, last + n),
         Arrays.copyOfRange(this.y, last, last + n),
         Arrays.copyOfRange(this.z, last, last + n),
         this.capX,
         this.capY,
         this.capZ
      );
   }

   SkyCut.Cover belowTop() {
      return this.belowRow(this.rows - 1);
   }

   SkyCut.Cover belowRow(int i) {
      int n = this.cols - 1;
      int at = i * this.cols;
      return SkyCut.below(Arrays.copyOfRange(this.x, at, at + n), Arrays.copyOfRange(this.y, at, at + n), Arrays.copyOfRange(this.z, at, at + n));
   }

   private static boolean apart(SkyCut.Piece p, int i, int j) {
      double dx = p.x[i] - p.x[j];
      double dy = p.y[i] - p.y[j];
      double dz = p.z[i] - p.z[j];
      return dx * dx + dy * dy + dz * dz > 1.0E-12;
   }

   private float[] point(int k) {
      return new float[]{this.x[k], this.y[k], this.z[k]};
   }

   private static int[] room(int[] a, int quads) {
      return quads * 4 <= a.length ? a : Arrays.copyOf(a, Math.max(quads * 4, a.length * 2));
   }

   private static int blend(int a, int b, int c, double wa, double wb, double wc) {
      int r = (int)Math.round((double)(a >> 16 & 0xFF) * wa + (double)(b >> 16 & 0xFF) * wb + (double)(c >> 16 & 0xFF) * wc);
      int g = (int)Math.round((double)(a >> 8 & 0xFF) * wa + (double)(b >> 8 & 0xFF) * wb + (double)(c >> 8 & 0xFF) * wc);
      int bl = (int)Math.round((double)(a & 0xFF) * wa + (double)(b & 0xFF) * wb + (double)(c & 0xFF) * wc);
      return Math.clamp((long)r, 0, 255) << 16 | Math.clamp((long)g, 0, 255) << 8 | Math.clamp((long)bl, 0, 255);
   }

   int layouts() {
      return this.kept.layouts;
   }

   void set(int i, int j, float px, float py, float pz, int color) {
      int k = i * this.cols + j;
      this.x[k] = px;
      this.y[k] = py;
      this.z[k] = pz;
      this.rgb[k] = color;
   }

   void draw(SkyCanvas c, float cos, float sin, float r, float level) {
      this.draw(c, cos, sin, r, level, SkyView.ALL);
   }

   void draw(SkyCanvas c, float cos, float sin, float r, float level, SkyView view) {
      if (this.capShown(cos, sin, view)) {
         boolean[] column = this.columnsInView(cos, sin, view);
         if (!KeptQuads.same(cos, this.keptCos)
            || !KeptQuads.same(sin, this.keptSin)
            || !KeptQuads.same(r, this.keptR)
            || !KeptQuads.same(c.horizonFade(), this.kept.fade())
            || c.fadesEvenly() != this.kept.fadesEvenly()) {
            this.turn(cos, sin, r, c.horizonFade(), c.fadesEvenly());
         }

         int alpha = SkyColors.argb(0, level);

         for (int i = 0; i + 1 < this.rows; i++) {
            if (this.rowShown(i, view)) {
               for (int j = 0; j + 1 < this.cols; j++) {
                  if (column == null || column[j]) {
                     int cell = i * (this.cols - 1) + j;
                     if (this.first == null) {
                        this.kept.draw(c, cell, alpha, this.rgb);
                     } else {
                        for (int q = this.first[cell]; q < this.first[cell + 1]; q++) {
                           this.kept.draw(c, q, alpha, this.rgb);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void turn(float cos, float sin, float r, float horizonFade, boolean evenly) {
      this.kept.begin(horizonFade, evenly);
      if (this.corners != null) {
         for (int k : this.corners) {
            this.turnCorner(k, cos, sin, r);
         }
      }

      for (int i = 0; this.corners == null && i + 1 < this.rows; i++) {
         for (int j = 0; j + 1 < this.cols; j++) {
            int k = i * this.cols + j;
            this.turnCorner(k, cos, sin, r);
            this.turnCorner(k + 1, cos, sin, r);
            this.turnCorner(k + this.cols + 1, cos, sin, r);
            this.turnCorner(k + this.cols, cos, sin, r);
         }
      }

      this.keptCos = cos;
      this.keptSin = sin;
      this.keptR = r;
   }

   private void turnCorner(int k, float cos, float sin, float r) {
      this.kept.corner((this.x[k] * cos - this.z[k] * sin) * r, this.y[k] * r, (this.z[k] * cos + this.x[k] * sin) * r, k);
   }

   boolean capShown(float cos, float sin, SkyView view) {
      return this.capRadius < 0.0F || view.capVisibleTurned(this.capX, this.capY, this.capZ, cos, sin, this.capRadius);
   }

   boolean rowShown(int i, SkyView view) {
      return this.rowHeight == null
         || view.heightVisible(Math.min(this.rowHeight[i], this.rowHeight[i + 1]), Math.max(this.rowHeight[i], this.rowHeight[i + 1]));
   }

   boolean[] columnsInView(float cos, float sin, SkyView view) {
      if (this.columnYaw != null) {
         float turn = (float)Math.toDegrees(Math.atan2((double)sin, (double)cos));

         for (int j = 0; j + 1 < this.cols; j++) {
            this.columnShown[j] = view.yawVisible(this.columnYaw[j] + turn, this.columnYaw[j + 1] + turn);
         }

         return this.columnShown;
      } else if (this.wedgeRadius == null) {
         return null;
      } else {
         for (int j = 0; j + 1 < this.cols; j++) {
            this.columnShown[j] = view.capVisibleTurned(this.wedgeX[j], this.wedgeY[j], this.wedgeZ[j], cos, sin, this.wedgeRadius[j]);
         }

         return this.columnShown;
      }
   }

   boolean anyVisible(float cos, float sin, SkyView view) {
      if (!this.capShown(cos, sin, view)) {
         return false;
      } else {
         boolean[] column = this.columnsInView(cos, sin, view);
         boolean anyColumn = column == null;

         for (int j = 0; column != null && j + 1 < this.cols; j++) {
            anyColumn |= column[j];
         }

         if (!anyColumn) {
            return false;
         } else {
            for (int i = 0; i + 1 < this.rows; i++) {
               if (this.rowShown(i, view)) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   SkyMesh asDome(float[] elevations, int columns) {
      this.rowHeight = (float[])elevations.clone();
      this.columnYaw = new float[columns + 1];
      this.columnShown = new boolean[columns];

      for (int j = 0; j <= columns; j++) {
         this.columnYaw[j] = 360.0F * (float)j / (float)columns;
      }

      return this;
   }

   static SkyMesh dome(float[] elevations, int columns, SkyMesh.Paint paint) {
      SkyMesh mesh = new SkyMesh(elevations.length, columns + 1).asDome(elevations, columns);

      for (int i = 0; i < elevations.length; i++) {
         double e = Math.toRadians((double)elevations[i]);

         for (int j = 0; j <= columns; j++) {
            double yaw = (Math.PI * 2) * (double)j / (double)columns;
            float px = (float)(-Math.cos(e) * Math.sin(yaw));
            float py = (float)Math.sin(e);
            float pz = (float)(Math.cos(e) * Math.cos(yaw));
            mesh.set(i, j, px, py, pz, paint.at(px, py, pz));
         }
      }

      return mesh;
   }

   static SkyMesh polar(SkyCanvas.SkyFrame f, float[] rings, int segments, SkyMesh.Paint paint) {
      SkyMesh mesh = new SkyMesh(rings.length, segments + 1);

      for (int i = 0; i < rings.length; i++) {
         for (int j = 0; j <= segments; j++) {
            double a = (Math.PI * 2) * (double)j / (double)segments;
            float ta = rings[i] * (float)Math.cos(a);
            float tb = rings[i] * (float)Math.sin(a);
            float px = f.dx + ta * f.ux + tb * f.vx;
            float py = f.dy + ta * f.uy + tb * f.vy;
            float pz = f.dz + ta * f.uz + tb * f.vz;
            float l = (float)Math.sqrt((double)(px * px + py * py + pz * pz));
            mesh.set(i, j, px / l, py / l, pz / l, paint.at(px / l, py / l, pz / l));
         }
      }

      mesh.capAround(f);
      mesh.wedges();
      return mesh;
   }

   private void wedges() {
      int n = this.cols - 1;
      this.wedgeX = new float[n];
      this.wedgeY = new float[n];
      this.wedgeZ = new float[n];
      this.wedgeRadius = new float[n];
      this.columnShown = new boolean[n];

      for (int j = 0; j < n; j++) {
         float sx = 0.0F;
         float sy = 0.0F;
         float sz = 0.0F;

         for (int i = 0; i < this.rows; i++) {
            for (int k = i * this.cols + j; k <= i * this.cols + j + 1; k++) {
               sx += this.x[k];
               sy += this.y[k];
               sz += this.z[k];
            }
         }

         float l = (float)Math.sqrt((double)(sx * sx + sy * sy + sz * sz));
         float least = 1.0F;
         if (l > 0.001F) {
            sx /= l;
            sy /= l;
            sz /= l;

            for (int i = 0; i < this.rows; i++) {
               for (int k = i * this.cols + j; k <= i * this.cols + j + 1; k++) {
                  least = Math.min(least, sx * this.x[k] + sy * this.y[k] + sz * this.z[k]);
               }
            }
         }

         this.wedgeX[j] = sx;
         this.wedgeY[j] = sy;
         this.wedgeZ[j] = sz;
         float radius = l > 0.001F ? (float)Math.acos((double)Math.max(-1.0F, least)) + 0.005F : (float) Math.PI;
         this.wedgeRadius[j] = radius < 1.5F ? radius : (float) Math.PI;
      }
   }

   private void capAround(SkyCanvas.SkyFrame f) {
      this.capX = f.dx;
      this.capY = f.dy;
      this.capZ = f.dz;
      float least = 1.0F;

      for (int k = 0; k < this.x.length; k++) {
         least = Math.min(least, this.capX * this.x[k] + this.capY * this.y[k] + this.capZ * this.z[k]);
      }

      this.capRadius = (float)Math.acos((double)Math.max(-1.0F, least)) + 0.005F;
   }

   interface Paint {
      int at(float var1, float var2, float var3);
   }
}
