package dev.beli.skylyrics.render;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.jspecify.annotations.Nullable;

final class ArcLayout {
   static final float GAP = 4.7F;
   static final float SINGLE_ROW = 110.0F;
   static final float ROW_WIDTH = 160.0F;
   static final float ROW_PITCH = 14.0F;
   static final float RISE = 0.1F;
   static final float MIN_RISE = 6.0F;
   static final float MAX_RISE = 20.0F;
   static final float FOLLOW = 0.4F;
   static final float ROLL_LIMIT = 16.0F;
   private static final float ROLL_MIN = 3.0F;
   private static final float ROLL_MAX = 10.0F;
   static final float STEP = 3.5F;
   static final float MIN_SCALE = 0.75F;
   static final float MAX_SCALE = 1.5F;
   private static final float PUSH = 0.5F;
   private static final float TILT_ROOM = 0.25F;
   private static final float PAUSE_BONUS = 0.85F;
   private static final float HALF_HEIGHT = 4.0F;
   static final float ROW_MARGIN = 1.0F;
   private static final long MAX_DP_STEPS = 5000000L;
   private static final int SALT_GROUP = 1;
   private static final int SALT_SIZE = 2;
   private static final int SALT_KIND = 3;
   private static final int SALT_ROLL = 4;
   private static final int SALT_STEP = 5;
   private static final int SALT_FLIP = 6;
   static final float REACH_TAN = 2.5F;
   static final float TALL = 126.0F;
   private static final int FOCUS_SPAN = 5;
   private static final int FIT_TRIES = 8;

   private ArcLayout() {
   }

   static float reach(float unitTan) {
      return 2.5F / Math.max(1.0E-6F, unitTan);
   }

   static boolean worthDrawing(ArcLayout.Group g, float reach, float focus) {
      return Math.abs(g.y() - focus) - 12.0F <= reach;
   }

   static float focus(List<ArcLayout.Group> groups, float word) {
      return focus(groups, word, Float.POSITIVE_INFINITY);
   }

   static float focus(List<ArcLayout.Group> groups, float word, float view) {
      if (groups.size() < 2) {
         return 0.0F;
      } else {
         float top = Float.MAX_VALUE;
         float bottom = -Float.MAX_VALUE;

         for (ArcLayout.Group g : groups) {
            top = Math.min(top, g.y());
            bottom = Math.max(bottom, g.y());
         }

         if (bottom - top <= 126.0F && !(bottom - top + 12.0F > view)) {
            return 0.0F;
         } else {
            int whole = (int)Math.floor((double)word);
            int lo = 0;
            int hi = groups.size() - 1;

            while (lo < hi) {
               int mid = lo + hi + 1 >>> 1;
               if (groups.get(mid).from() <= whole) {
                  lo = mid;
               } else {
                  hi = mid - 1;
               }
            }

            ArcLayout.Group g = groups.get(lo);
            float t = Math.max(0.0F, Math.min(1.0F, (word - (float)g.from()) / (float)Math.max(1, g.to() - g.from())));
            float here = focusAround(groups, lo);
            return t != 0.0F && lo + 1 < groups.size() ? here + (focusAround(groups, lo + 1) - here) * t : here;
         }
      }
   }

   private static float focusAround(List<ArcLayout.Group> groups, int index) {
      int from = Math.max(0, index - 5);
      int to = Math.min(groups.size() - 1, index + 5);
      float sum = 0.0F;

      for (int i = from; i <= to; i++) {
         sum += groups.get(i).y();
      }

      return sum / (float)(to - from + 1);
   }

   static long seed(int index, String text) {
      return mix((long)text.hashCode() * -7046029254386353131L + (long)index);
   }

   static float unit(long seed, int word, int salt) {
      long h = mix(seed + (long)word * 7146057691288625177L + (long)salt * -8796714831421723037L);
      return (float)(h >>> 40) / 1.6777216E7F;
   }

   private static long mix(long z) {
      z = (z ^ z >>> 33) * -49064778989728563L;
      z = (z ^ z >>> 33) * -4265267296055464877L;
      return z ^ z >>> 33;
   }

   static int[] rows(float[] widths, boolean[] pause) {
      return rows(widths, pause, null);
   }

   static int[] rows(float[] widths, boolean[] pause, @Nullable boolean[] tight) {
      return rows(widths, pause, tight, 160.0F);
   }

   static int[] rows(float[] widths, boolean[] pause, @Nullable boolean[] tight, float rowWidth) {
      int n = widths.length;
      if (n == 0) {
         return new int[0];
      } else {
         float wide = Math.min(160.0F, rowWidth);
         float total = width(widths, tight, 0, n, 4.7F);
         int k = total <= Math.min(110.0F, wide) ? 1 : Math.max(2, (int)Math.ceil((double)(total / wide)));
         k = Math.min(k, n);
         if (k == 1) {
            return new int[]{0};
         } else {
            double[] sum = new double[n + 1];
            int[] gaps = new int[n + 1];

            for (int i = 0; i < n; i++) {
               sum[i + 1] = sum[i] + (double)widths[i];
               gaps[i + 1] = gaps[i] + (tight != null && tight[i] ? 0 : 1);
            }

            if ((long)k * (long)n * (long)n > 5000000L) {
               return fill(sum, gaps, n, wide);
            } else if (k == 2) {
               int bestCut = 1;
               float bestScore = Float.MAX_VALUE;

               for (int c = 1; c < n; c++) {
                  float score = Math.max(span(sum, gaps, 0, c), span(sum, gaps, c, n)) * (pause[c - 1] ? 0.85F : 1.0F);
                  if (score < bestScore) {
                     bestScore = score;
                     bestCut = c;
                  }
               }

               return new int[]{0, bestCut};
            } else {
               float[][] best = new float[k + 1][n + 1];
               int[][] cut = new int[k + 1][n + 1];

               for (float[] row : best) {
                  Arrays.fill(row, Float.MAX_VALUE);
               }

               best[0][0] = 0.0F;

               for (int r = 1; r <= k; r++) {
                  for (int i = r; i <= n; i++) {
                     for (int j = r - 1; j < i; j++) {
                        if (best[r - 1][j] != Float.MAX_VALUE) {
                           float w = span(sum, gaps, j, i);
                           float worst = Math.max(best[r - 1][j], w);
                           if (worst < best[r][i]) {
                              best[r][i] = worst;
                              cut[r][i] = j;
                           }
                        }
                     }
                  }
               }

               int[] starts = new int[k];
               int r = k;

               for (int i = n; r >= 1; r--) {
                  starts[r - 1] = cut[r][i];
                  i = cut[r][i];
               }

               return starts;
            }
         }
      }
   }

   static List<ArcLayout.Group> fit(float[] widths, boolean[] pause, @Nullable boolean[] tight, float space, long seed, int[] rank, float room) {
      int n = widths.length;
      int[] rowStarts = rows(widths, pause, tight);
      List<ArcLayout.Group> groups = place(widths, rowStarts, space, seed, tight, rank);
      if (Float.isNaN(room)) {
         return groups;
      } else {
         float total = width(widths, tight, 0, n, 4.7F);

         for (int t = 0; t < 8 && rowStarts.length < n; t++) {
            float reach = halfWidth(groups, widths, tight, space, room);
            if (reach <= room) {
               break;
            }

            int k = (int)Math.min(
               (long)n, Math.max((long)rowStarts.length + 1L, (long)Math.ceil((double)rowStarts.length * (double)reach / (double)Math.max(0.001F, room)))
            );
            int[] more = rows(widths, pause, tight, total / ((float)k - 0.5F));
            if (more.length <= rowStarts.length) {
               break;
            }

            rowStarts = more;
            groups = place(widths, more, space, seed, tight, rank);
         }

         return shrunk(groups, widths, tight, space, room);
      }
   }

   private static float halfWidth(List<ArcLayout.Group> groups, float[] widths, @Nullable boolean[] tight, float space, float room) {
      float half = 0.0F;

      for (ArcLayout.Group g : groups) {
         float[] e = edges(g, width(widths, tight, g.from(), g.to(), space) * g.scale() / 2.0F);
         if (g.to() - g.from() != 1 || !(Math.abs(g.x()) < 0.001F) || !((e[1] - e[0]) / 2.0F > room)) {
            half = Math.max(half, Math.max(-e[0], e[1]));
         }
      }

      return half;
   }

   private static List<ArcLayout.Group> shrunk(List<ArcLayout.Group> groups, float[] widths, @Nullable boolean[] tight, float space, float room) {
      List<ArcLayout.Group> out = groups;

      for (int i = 0; i < groups.size(); i++) {
         ArcLayout.Group g = groups.get(i);
         float[] e = edges(g, width(widths, tight, g.from(), g.to(), space) * g.scale() / 2.0F);
         float across = (e[1] - e[0]) / 2.0F;
         float side = Math.abs(g.x());
         if (!(side + across <= room) && !(side >= room) && !(across <= 0.0F)) {
            if (out == groups) {
               out = new ArrayList<>(groups);
            }

            float k = (room - side) / across;
            out.set(i, new ArcLayout.Group(g.from(), g.to(), g.x(), g.y(), g.angle(), g.scale() * k, g.wordX()));
         }
      }

      return out;
   }

   private static float span(double[] sum, int[] gaps, int from, int to) {
      return (float)(sum[to] - sum[from] + (double)(4.7F * (float)(gaps[to - 1] - gaps[from])));
   }

   private static int[] fill(double[] sum, int[] gaps, int n, float row) {
      int[] starts = new int[Math.min(n, (int)(Math.ceil((double)(span(sum, gaps, 0, n) / row)) * 2.0) + 2)];
      int rows = 0;
      int from = 0;

      while (from < n) {
         if (rows == starts.length) {
            starts = Arrays.copyOf(starts, rows * 2);
         }

         starts[rows++] = from;
         int to = from + 1;

         while (to < n && span(sum, gaps, from, to + 1) <= row) {
            to++;
         }

         from = to;
      }

      return Arrays.copyOf(starts, rows);
   }

   static float width(float[] widths, int from, int to, float gap) {
      float w = 0.0F;

      for (int i = from; i < to; i++) {
         w += widths[i];
      }

      return w + gap * (float)Math.max(0, to - from - 1);
   }

   static float width(float[] widths, @Nullable boolean[] tight, int from, int to, float gap) {
      float w = 0.0F;

      for (int i = from; i < to; i++) {
         w += widths[i];
         if (i + 1 < to && (tight == null || !tight[i])) {
            w += gap;
         }
      }

      return w;
   }

   static float rise(float rowWidth) {
      return Math.clamp(0.1F * rowWidth, 6.0F, 20.0F);
   }

   static int groupSize(long seed, int at) {
      float u = unit(seed, at, 1);
      return u < 0.25F ? 1 : (u < 0.8F ? 2 : 3);
   }

   static float groupScale(long seed, int at) {
      float kind = unit(seed, at, 3);
      float u = unit(seed, at, 2);
      float s;
      if (kind < 0.22F) {
         s = 1.25F + 0.25F * u;
      } else if (kind < 0.4F) {
         s = 0.75F + 0.13F * u;
      } else {
         s = 0.92F + 0.2F * u;
      }

      return Math.clamp(s, 0.75F, 1.5F);
   }

   static List<ArcLayout.Group> place(float[] widths, int[] rowStarts, float space, long seed, boolean rtl) {
      return place(widths, rowStarts, space, seed, rtl, null);
   }

   static List<ArcLayout.Group> place(float[] widths, int[] rowStarts, float space, long seed, boolean rtl, @Nullable boolean[] tight) {
      return place(widths, rowStarts, space, seed, tight, straight(widths.length, rtl));
   }

   static int[] straight(int n, boolean rtl) {
      int[] rank = new int[n];

      for (int i = 0; i < n; i++) {
         rank[i] = rtl ? n - 1 - i : i;
      }

      return rank;
   }

   static List<ArcLayout.Group> place(float[] widths, int[] rowStarts, float space, long seed, @Nullable boolean[] tight, int[] rank) {
      int n = widths.length;
      List<ArcLayout.Group> out = new ArrayList<>();
      int rows = rowStarts.length;
      float flip = unit(seed, 0, 6) < 0.5F ? 1.0F : -1.0F;
      int groupNo = 0;
      float rowY = 0.0F;
      float above = 0.0F;
      List<Float> reach = new ArrayList<>();
      int[] rowFrom = new int[rows];
      float[] deepest = new float[rows];

      for (int r = 0; r < rows; r++) {
         int rowStart = out.size();
         int from = rowStarts[r];
         int to = r + 1 < rows ? rowStarts[r + 1] : n;
         List<int[]> spans = new ArrayList<>();
         int i = from;

         while (i < to) {
            int end = Math.min(to, i + groupSize(seed, i));
            int step = 0;

            for (int k = i + 1; k < end; k++) {
               int d = rank[k] - rank[k - 1];
               if (Math.abs(d) != 1 || step != 0 && d != step) {
                  end = k;
                  break;
               }

               step = d;
            }

            spans.add(new int[]{i, end});
            i = end;
         }

         float[] scale = new float[spans.size()];
         float[] advance = new float[spans.size()];
         float[] over = new float[spans.size()];
         float rowWidth = 4.7F * (float)(spans.size() - 1);
         float biggest = 0.0F;

         for (int g = 0; g < spans.size(); g++) {
            int[] s = spans.get(g);
            scale[g] = groupScale(seed, s[0]);
            biggest = Math.max(biggest, scale[g]);
            float inner = width(widths, tight, s[0], s[1], space);
            advance[g] = inner * (1.0F + (scale[g] - 1.0F) * 0.5F);
            over[g] = Math.max(0.0F, inner * scale[g] - advance[g]) / 2.0F;
            rowWidth += advance[g];
         }

         if (r > 0) {
            rowY += 14.0F * Math.max(1.0F, (above + biggest) / 2.0F);
         }

         above = biggest;
         Integer[] seen = new Integer[spans.size()];

         for (int g = 0; g < seen.length; g++) {
            seen[g] = g;
         }

         Arrays.sort(seen, (a, b) -> Integer.compare(leftmost(rank, spans.get(a)), leftmost(rank, spans.get(b))));
         float[] gapAfter = new float[seen.length];

         for (int k = 0; k + 1 < seen.length; k++) {
            gapAfter[k] = 4.7F + (over[seen[k]] + over[seen[k + 1]]) * 1.25F;
            rowWidth += gapAfter[k] - 4.7F;
         }

         float[] centre = new float[spans.size()];
         float x = -rowWidth / 2.0F;

         for (int k = 0; k < seen.length; k++) {
            int g = seen[k];
            centre[g] = x + advance[g] / 2.0F;
            x += advance[g] + (k + 1 < seen.length ? gapAfter[k] : 4.7F);
         }

         float half = Math.max(1.0F, rowWidth / 2.0F);
         float curve = rise(rowWidth) / (half * half);

         for (int g = 0; g < spans.size(); groupNo++) {
            int[] s = spans.get(g);
            float cx = centre[g];
            float y = rowY - curve * cx * cx + (unit(seed, s[0], 5) * 2.0F - 1.0F) * 3.5F;
            float tangent = (float)Math.toDegrees(Math.atan((double)(-2.0F * curve * cx)));
            float own = (groupNo % 2 == 0 ? flip : -flip) * (3.0F + 7.0F * unit(seed, s[0], 4));
            float angle = Math.clamp(0.4F * tangent + own, -16.0F, 16.0F);
            float inner = width(widths, tight, s[0], s[1], space);
            float[] wordX = new float[s[1] - s[0]];
            boolean back = s[1] - s[0] > 1 && rank[s[0]] > rank[s[0] + 1];
            float wx = -inner / 2.0F;

            for (int k = 0; k < s[1] - s[0]; k++) {
               int ix = back ? s[1] - 1 - k : s[0] + k;
               wordX[ix - s[0]] = wx + widths[ix] / 2.0F;
               int pair = back ? ix - 1 : ix;
               wx += widths[ix] + (tight != null && pair >= s[0] && pair < s[1] - 1 && tight[pair] ? 0.0F : space);
            }

            out.add(new ArcLayout.Group(s[0], s[1], cx, y, angle, scale[g], wordX));
            reach.add(inner * scale[g] / 2.0F);
            g++;
         }

         rowFrom[r] = rowStart;
         float rowTop = Float.MAX_VALUE;
         float rowBottom = -Float.MAX_VALUE;

         for (int ix = rowStart; ix < out.size(); ix++) {
            float y = out.get(ix).y();
            float v = upDown(out.get(ix), reach.get(ix));
            rowTop = Math.min(rowTop, y - v);
            rowBottom = Math.max(rowBottom, y + v);
         }

         if (r > 0) {
            int first = r - 1;

            while (first > 0 && deepest[first - 1] + 1.0F > rowTop) {
               first--;
            }

            float down = clearance(out, reach, rowFrom[first], rowStart);
            if (down > 0.0F) {
               for (int ix = rowStart; ix < out.size(); ix++) {
                  ArcLayout.Group g = out.get(ix);
                  out.set(ix, new ArcLayout.Group(g.from(), g.to(), g.x(), g.y() + down, g.angle(), g.scale(), g.wordX()));
               }

               rowY += down;
               rowBottom += down;
            }
         }

         deepest[r] = r > 0 ? Math.max(deepest[r - 1], rowBottom) : rowBottom;
      }

      float top = Float.MAX_VALUE;
      float bottom = -Float.MAX_VALUE;

      for (ArcLayout.Group g : out) {
         top = Math.min(top, g.y() - 4.0F * g.scale());
         bottom = Math.max(bottom, g.y() + 4.0F * g.scale());
      }

      float shift = (top + bottom) / 2.0F;
      out.replaceAll(gx -> new ArcLayout.Group(gx.from(), gx.to(), gx.x(), gx.y() - shift, gx.angle(), gx.scale(), gx.wordX()));
      return out;
   }

   private static float clearance(List<ArcLayout.Group> groups, List<Float> reach, int upperFrom, int lowerFrom) {
      float down = 0.0F;

      for (int a = upperFrom; a < lowerFrom; a++) {
         ArcLayout.Group u = groups.get(a);
         float[] ue = edges(u, reach.get(a));

         for (int b = lowerFrom; b < groups.size(); b++) {
            ArcLayout.Group l = groups.get(b);
            float[] le = edges(l, reach.get(b));
            float lo = Math.max(ue[0], le[0]);
            float hi = Math.min(ue[1], le[1]);
            if (!(lo >= hi)) {
               for (float x : new float[]{lo, hi}) {
                  float bottom = u.y() + (x - u.x()) * ue[2] + ue[3];
                  float top = l.y() + (x - l.x()) * le[2] - le[3];
                  down = Math.max(down, bottom + 1.0F - top);
               }
            }
         }
      }

      return down;
   }

   private static float upDown(ArcLayout.Group g, float halfWidth) {
      double a = Math.toRadians((double)g.angle());
      float half = 4.0F * g.scale();
      float across = halfWidth * (float)Math.cos(a) + half * (float)Math.abs(Math.sin(a));
      return across * (float)Math.abs(Math.tan(a)) + half / (float)Math.cos(a);
   }

   private static float[] edges(ArcLayout.Group g, float halfWidth) {
      double a = Math.toRadians((double)g.angle());
      float half = 4.0F * g.scale();
      float across = halfWidth * (float)Math.cos(a) + half * (float)Math.abs(Math.sin(a));
      return new float[]{g.x() - across, g.x() + across, (float)Math.tan(a), half / (float)Math.cos(a)};
   }

   private static int leftmost(int[] rank, int[] span) {
      return Math.min(rank[span[0]], rank[span[1] - 1]);
   }

   static record Group(int from, int to, float x, float y, float angle, float scale, float[] wordX) {
   }
}
