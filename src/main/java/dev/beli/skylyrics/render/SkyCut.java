package dev.beli.skylyrics.render;

import java.util.ArrayList;
import java.util.List;

final class SkyCut {
   private static final double ON = 1.0E-6;

   private SkyCut() {
   }

   static SkyCut.Cover round(float[] rx, float[] ry, float[] rz, float cx, float cy, float cz) {
      int n = rx.length;
      double[][] planes = new double[n][];

      for (int k = 0; k < n; k++) {
         int l = (k + 1) % n;
         double nx = (double)ry[k] * (double)rz[l] - (double)rz[k] * (double)ry[l];
         double ny = (double)rz[k] * (double)rx[l] - (double)rx[k] * (double)rz[l];
         double nz = (double)rx[k] * (double)ry[l] - (double)ry[k] * (double)rx[l];
         double s = nx * (double)cx + ny * (double)cy + nz * (double)cz < 0.0 ? -1.0 : 1.0;
         planes[k] = new double[]{nx * s, ny * s, nz * s};
      }

      return p -> {
         for (double[] pl : planes) {
            if (wholly(p, pl, false)) {
               return null;
            }
         }

         List<SkyCut.Piece> out = new ArrayList<>();
         SkyCut.Piece rest = p;

         for (double[] plx : planes) {
            SkyCut.Piece behind = rest.keep(plx[0], plx[1], plx[2], false);
            if (behind != null) {
               out.add(behind);
            }

            rest = rest.keep(plx[0], plx[1], plx[2], true);
            if (rest == null) {
               break;
            }
         }

         return out;
      };
   }

   static SkyCut.Cover below(float[] tx, float[] ty, float[] tz) {
      int n = tx.length;
      double[][] side = new double[n][];
      double[][] top = new double[n][];
      double highest = -1.0;

      for (int j = 0; j < n; j++) {
         double yaw = (Math.PI * 2) * (double)j / (double)n;
         side[j] = new double[]{Math.cos(yaw), 0.0, Math.sin(yaw)};
         int l = (j + 1) % n;
         double nx = (double)ty[j] * (double)tz[l] - (double)tz[j] * (double)ty[l];
         double ny = (double)tz[j] * (double)tx[l] - (double)tx[j] * (double)tz[l];
         double nz = (double)tx[j] * (double)ty[l] - (double)ty[j] * (double)tx[l];
         double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
         double s = ny < 0.0 ? -1.0 : 1.0;
         top[j] = new double[]{nx * s / len, ny * s / len, nz * s / len};
         highest = Math.max(highest, Math.sqrt(Math.max(0.0, 1.0 - top[j][1] * top[j][1])));
      }

      double high = highest;
      return p -> {
         boolean over = true;

         for (int i = 0; i < p.n; i++) {
            over &= p.y[i] / Math.sqrt(p.x[i] * p.x[i] + p.y[i] * p.y[i] + p.z[i] * p.z[i]) > high;
         }

         if (over) {
            return null;
         } else {
            List<SkyCut.Piece> pieces = List.of(p);
            boolean cut = false;

            for (int j = 0; j < n; j++) {
               double[] from = side[j];
               double[] to = side[(j + 1) % n];
               double[] edge = top[j];
               List<SkyCut.Piece> next = new ArrayList<>();

               for (SkyCut.Piece piece : pieces) {
                  if (!wholly(piece, edge, true) && !wholly(piece, from, true) && !wholly(piece, to, false)) {
                     cut = true;
                     SkyCut.Piece above = piece.keep(edge[0], edge[1], edge[2], true);
                     if (above != null) {
                        next.add(above);
                     }

                     SkyCut.Piece under = piece.keep(edge[0], edge[1], edge[2], false);
                     SkyCut.Piece before = under == null ? null : under.keep(from[0], from[1], from[2], true);
                     if (before != null) {
                        next.add(before);
                     }

                     under = under == null ? null : under.keep(from[0], from[1], from[2], false);
                     SkyCut.Piece after = under == null ? null : under.keep(to[0], to[1], to[2], false);
                     if (after != null) {
                        next.add(after);
                     }
                  } else {
                     next.add(piece);
                  }
               }

               pieces = next;
            }

            return cut ? pieces : null;
         }
      };
   }

   static SkyCut.Cover horizon() {
      double[] up = new double[]{0.0, 1.0, 0.0};
      return p -> {
         if (!wholly(p, up, true) && !wholly(p, up, false)) {
            List<SkyCut.Piece> out = new ArrayList<>(2);
            SkyCut.Piece above = p.keep(0.0, 1.0, 0.0, true);
            SkyCut.Piece below = p.keep(0.0, 1.0, 0.0, false);
            if (above != null) {
               out.add(above);
            }

            if (below != null) {
               out.add(below);
            }

            return out;
         } else {
            return null;
         }
      };
   }

   static SkyCut.Cover belowHorizon(SkyCut.Cover cover) {
      double[] up = new double[]{0.0, 1.0, 0.0};
      return p -> {
         SkyCut.Piece below = wholly(p, up, true) ? null : p.keep(0.0, 1.0, 0.0, false);
         List<SkyCut.Piece> left = below == null ? null : cover.outside(below);
         if (left == null) {
            return null;
         } else {
            List<SkyCut.Piece> out = new ArrayList<>(left);
            SkyCut.Piece above = p.keep(0.0, 1.0, 0.0, true);
            if (above != null && above != p) {
               out.add(above);
            }

            return out;
         }
      };
   }

   private static boolean wholly(SkyCut.Piece p, double[] pl, boolean front) {
      double on = 1.0E-6 * Math.sqrt(pl[0] * pl[0] + pl[1] * pl[1] + pl[2] * pl[2]);

      for (int i = 0; i < p.n; i++) {
         double s = pl[0] * p.x[i] + pl[1] * p.y[i] + pl[2] * p.z[i];
         if (front ? s <= on : s >= -on) {
            return false;
         }
      }

      return true;
   }

   static List<SkyCut.Piece> uncovered(SkyCut.Piece p, SkyCut.Cover... covers) {
      List<SkyCut.Piece> pieces = null;

      for (SkyCut.Cover cover : covers) {
         List<SkyCut.Piece> next = new ArrayList<>();
         boolean cut = false;

         for (SkyCut.Piece piece : pieces == null ? List.of(p) : pieces) {
            List<SkyCut.Piece> left = cover.outside(piece);
            if (left == null) {
               next.add(piece);
            } else {
               cut = true;
               next.addAll(left);
            }
         }

         if (cut || pieces != null) {
            pieces = next;
         }
      }

      return pieces;
   }

   interface Cover {
      List<SkyCut.Piece> outside(SkyCut.Piece var1);
   }

   static final class Piece {
      final int n;
      final double[] x;
      final double[] y;
      final double[] z;
      final double[] wa;
      final double[] wb;
      final double[] wc;

      Piece(int n) {
         this.n = n;
         this.x = new double[n];
         this.y = new double[n];
         this.z = new double[n];
         this.wa = new double[n];
         this.wb = new double[n];
         this.wc = new double[n];
      }

      static SkyCut.Piece triangle(float[] a, float[] b, float[] c) {
         SkyCut.Piece p = new SkyCut.Piece(3);
         float[][] at = new float[][]{a, b, c};

         for (int i = 0; i < 3; i++) {
            p.x[i] = (double)at[i][0];
            p.y[i] = (double)at[i][1];
            p.z[i] = (double)at[i][2];
         }

         p.wa[0] = 1.0;
         p.wb[1] = 1.0;
         p.wc[2] = 1.0;
         return p;
      }

      double area() {
         double sx = 0.0;
         double sy = 0.0;
         double sz = 0.0;

         for (int i = 1; i + 1 < this.n; i++) {
            double ax = this.x[i] - this.x[0];
            double ay = this.y[i] - this.y[0];
            double az = this.z[i] - this.z[0];
            double bx = this.x[i + 1] - this.x[0];
            double by = this.y[i + 1] - this.y[0];
            double bz = this.z[i + 1] - this.z[0];
            sx += ay * bz - az * by;
            sy += az * bx - ax * bz;
            sz += ax * by - ay * bx;
         }

         return Math.sqrt(sx * sx + sy * sy + sz * sz);
      }

      SkyCut.Piece keep(double nx, double ny, double nz, boolean front) {
         double[] d = new double[this.n];
         double on = 1.0E-6 * Math.sqrt(nx * nx + ny * ny + nz * nz);
         int kept = 0;
         int strictly = 0;

         for (int i = 0; i < this.n; i++) {
            double s = nx * this.x[i] + ny * this.y[i] + nz * this.z[i];
            d[i] = Math.abs(s) < on ? 0.0 : s;
            if (front ? d[i] >= 0.0 : d[i] <= 0.0) {
               kept++;
               strictly += d[i] != 0.0 ? 1 : 0;
            }
         }

         if (kept == this.n) {
            return this;
         } else if (strictly == 0) {
            return null;
         } else {
            SkyCut.Piece out = new SkyCut.Piece(2 * this.n);
            int m = 0;

            for (int ix = 0; ix < this.n; ix++) {
               int j = (ix + 1) % this.n;
               if (front ? d[ix] >= 0.0 : d[ix] <= 0.0) {
                  m = out.copy(m, this, ix, ix, 0.0);
               }

               if (d[ix] * d[j] < 0.0) {
                  m = out.copy(m, this, ix, j, d[ix] / (d[ix] - d[j]));
               }
            }

            SkyCut.Piece trimmed = new SkyCut.Piece(m);

            for (int ix = 0; ix < m; ix++) {
               trimmed.copy(ix, out, ix, ix, 0.0);
            }

            return m >= 3 && !(trimmed.area() < 1.0E-12) ? trimmed : null;
         }
      }

      private int copy(int at, SkyCut.Piece from, int i, int j, double t) {
         this.x[at] = from.x[i] + (from.x[j] - from.x[i]) * t;
         this.y[at] = from.y[i] + (from.y[j] - from.y[i]) * t;
         this.z[at] = from.z[i] + (from.z[j] - from.z[i]) * t;
         this.wa[at] = from.wa[i] + (from.wa[j] - from.wa[i]) * t;
         this.wb[at] = from.wb[i] + (from.wb[j] - from.wb[i]) * t;
         this.wc[at] = from.wc[i] + (from.wc[j] - from.wc[i]) * t;
         return at + 1;
      }
   }
}
