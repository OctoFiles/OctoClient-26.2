package dev.beli.skylyrics.gui;

import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

final class Focus {
   private Focus() {
   }

   static int next(boolean[] available, int current, int dir) {
      int n = available.length;
      if (n == 0) {
         return -1;
      } else {
         int from = current >= 0 ? current : (dir > 0 ? -1 : n);

         for (int step = 1; step <= n; step++) {
            int i = Math.floorMod(from + dir * step, n);
            if (available[i]) {
               return i;
            }
         }

         return -1;
      }
   }

   static int step(boolean[] available, int current, int dir, int lead) {
      return next(available, current < 0 && dir > 0 ? lead - 1 : current, dir);
   }

   static int fromSearchBox(int current, boolean results) {
      return results ? -1 : current;
   }

   static int backOnTab(boolean[] rows, int remembered) {
      if (remembered < 0) {
         return -1;
      } else {
         return rows[remembered] ? remembered : next(rows, remembered, 1);
      }
   }

   static int afterHidden(boolean[] rows, boolean[] available, int at) {
      int row = backOnTab(rows, at);
      return row >= 0 ? row : next(available, at, 1);
   }

   @Nullable
   static Focus.Place place(boolean[] rows, int at) {
      if (at >= 0 && at < rows.length && rows[at]) {
         int n = 0;
         int of = 0;

         for (int i = 0; i < rows.length; i++) {
            if (rows[i]) {
               of++;
               if (i <= at) {
                  n++;
               }
            }
         }

         return of > 1 ? new Focus.Place(n, of) : null;
      } else {
         return null;
      }
   }

   static boolean ringShows(boolean keysUsed, boolean typing) {
      return keysUsed && !typing;
   }

   static float scrollIntoView(float scroll, int top, int bottom, int viewH, int margin, float max) {
      float lo = (float)(top - margin);
      float hi = (float)(bottom + margin);
      float s = scroll;
      if (hi - lo >= (float)viewH || lo < scroll) {
         s = lo;
         if (bottom - top <= viewH) {
            s = Math.max(lo, (float)(bottom - viewH));
         }
      } else if (hi > scroll + (float)viewH) {
         s = hi - (float)viewH;
      }

      return Mth.clamp(s, 0.0F, Math.max(0.0F, max));
   }

   static float page(float scroll, int dir, int viewH, float max) {
      return Mth.clamp(scroll + (float)(dir * Math.max(1, viewH - 24)), 0.0F, Math.max(0.0F, max));
   }

   static float maxScroll(int contentH, int viewH) {
      return (float)Math.max(0, contentH - viewH + 4);
   }

   static float settleScroll(float target, boolean toEnd, int contentH, int viewH) {
      float max = maxScroll(contentH, viewH);
      return toEnd ? max : Mth.clamp(target, 0.0F, max);
   }

   static Focus.KeyTarget keyTarget(boolean hasFocus, boolean mouseMoved) {
      return hasFocus ? Focus.KeyTarget.FOCUSED : (mouseMoved ? Focus.KeyTarget.MOUSE_ROW : Focus.KeyTarget.FIRST_ROW);
   }

   static boolean mouseMoved(double fromX, double fromY, double x, double y) {
      return Math.abs(x - fromX) >= 2.0 || Math.abs(y - fromY) >= 2.0;
   }

   static enum KeyTarget {
      FOCUSED,
      MOUSE_ROW,
      FIRST_ROW;
   }

   static record Place(int n, int of) {
   }
}
