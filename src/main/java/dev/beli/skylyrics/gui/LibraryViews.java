package dev.beli.skylyrics.gui;

final class LibraryViews {
   static final int BANNER_ONE = 16;
   static final int BANNER_TWO = 26;
   static final int BANNER_MIN_ROOM = 30;
   static final int TAIL_GAP = 8;
   static final int CAROUSEL_PAGE = 5;

   private LibraryViews() {
   }

   static float ease(float value, float target, float dt, float speed) {
      return Ui.approach(value, target, dt, speed);
   }

   static float spread(float o, int size) {
      float a = Math.abs(o);
      float d = a <= 1.0F ? a * 0.62F : 0.62F + (a - 1.0F) * 0.3F;
      return Math.signum(o) * d * (float)size;
   }

   static float scale(float o) {
      return Math.max(0.4F, Math.min(1.0F, 1.0F - 0.26F * Math.min(Math.abs(o), 2.4F)));
   }

   static float alpha(float o) {
      float a = Math.abs(o);
      if (a >= 3.0F) {
         return 0.0F;
      } else {
         return a <= 1.0F ? 1.0F - 0.45F * a : 0.55F * (1.0F - (a - 1.0F) / 2.0F);
      }
   }

   static float squash(float o) {
      return 1.0F - 0.2F * Math.min(Math.abs(o), 1.0F);
   }

   static int bannerStripH(int textW, int room) {
      return textW > room && room >= 30 ? 26 : 16;
   }

   static int shelfRows(int viewH, int rowH) {
      return Math.max(1, viewH / Math.max(1, rowH));
   }

   static int shelfCol(int index, int rows) {
      return index / rows;
   }

   static int shelfRow(int index, int rows) {
      return index % rows;
   }

   static int shelfIndex(int col, int row, int rows, int count) {
      if (col >= 0 && row >= 0 && row < rows) {
         int index = col * rows + row;
         return index < count ? index : -1;
      } else {
         return -1;
      }
   }

   static int shelfHit(double mx, double my, int viewX, int top, int left, int stride, int rowH, int cover, int rows, int count) {
      int c = (int)Math.floor((mx - (double)viewX + (double)left) / (double)stride);
      int r = (int)Math.floor((my - (double)top) / (double)rowH);
      int hit = shelfIndex(c, r, rows, count);
      return hit >= 0 && Ui.inside(mx, my, viewX + c * stride - left, top + r * rowH, cover, cover) ? hit : -1;
   }

   static int shelfWidth(int count, int rows, int stride, int gap) {
      if (count <= 0) {
         return 0;
      } else {
         int columns = (count + rows - 1) / rows;
         return columns * stride - gap;
      }
   }

   static String tailText(boolean loading, String error, String loadingText) {
      return loading ? loadingText : error;
   }

   static int tailX(int viewX, int left, int width) {
      return viewX - left + width + 8;
   }

   static int shelfMaxScroll(int count, int rows, int stride, int gap, int tailW, int viewW) {
      return Math.max(0, shelfWidth(count, rows, stride, gap) + (tailW > 0 ? 8 + tailW : 0) - viewW);
   }

   static int shelfPageColumns(int viewW, int stride) {
      return Math.max(1, (viewW + 8) / Math.max(1, stride));
   }

   static int carouselTailX(float mid, float o, int size) {
      return Math.round(mid + spread(o, size) + (float)size * scale(o) * squash(o) / 2.0F) + 8;
   }

   static int carouselTailRoom(int viewW, int size) {
      return Math.max(1, viewW / 2 - (size + 1) / 2 - 8);
   }

   static int carouselTailLines(int size) {
      return Math.max(3, size / 10);
   }

   static int carouselTailY(int top, int size, int lines) {
      return top + size / 2 - 4 - 5 * (lines - 1);
   }

   static boolean linesHit(double mx, double my, int x, int lineY, int w, int lines) {
      return w > 0 && Ui.inside(mx, my, x - 4, lineY - 4, w + 8, 17 + 10 * (lines - 1));
   }

   static boolean tailHit(double mx, double my, int viewX, int left, int width, int tailW, int lineY) {
      return tailHit(mx, my, viewX, left, width, tailW, lineY, 1);
   }

   static boolean tailHit(double mx, double my, int viewX, int left, int width, int tailW, int lineY, int lines) {
      return linesHit(mx, my, tailX(viewX, left, width), lineY, tailW, lines);
   }

   static int shelfMove(int selected, int dCol, int dRow, int rows, int count) {
      if (count <= 0) {
         return -1;
      } else if (selected < 0) {
         return 0;
      } else if (selected >= count) {
         return count - 1;
      } else {
         int col = selected / rows;
         int row = selected % rows;
         int newRow = row + dRow;
         if (newRow >= 0 && newRow < rows && col * rows + newRow < count) {
            int newCol = col + dCol;
            if (newCol < 0) {
               return selected;
            } else {
               int index = newCol * rows + newRow;
               if (index < count) {
                  return index;
               } else {
                  return dCol > 0 && newCol * rows < count ? count - 1 : selected;
               }
            }
         } else {
            return selected;
         }
      }
   }

   static float reveal(float target, float pos, float size, float viewSize) {
      if (pos < target) {
         return pos;
      } else {
         return pos + size > target + viewSize ? pos + size - viewSize : target;
      }
   }
}
