package dev.beli.skylyrics.gui;

import dev.beli.skylyrics.media.LibraryItem;
import dev.beli.skylyrics.media.Track;
import java.util.Locale;

final class LibraryGrid {
   static final int COVER = 56;
   static final int GAP = 8;
   static final int PAD = 3;
   static final int FOOTER = 16;
   static final int STAGGER_COVERS = 12;

   private LibraryGrid() {
   }

   static int columns(int width) {
      return Math.max(1, (width + 8) / 64);
   }

   static int cellWidth(int width) {
      int cols = columns(width);
      return Math.max(1, (width - (cols - 1) * 8) / cols);
   }

   static int move(int selected, int step, int count) {
      if (count <= 0) {
         return -1;
      } else if (selected < 0) {
         return 0;
      } else if (selected >= count) {
         return count - 1;
      } else {
         int next = selected + step;
         return next >= 0 && next < count ? next : selected;
      }
   }

   static int listSize(int loaded, int next, int total) {
      return next < 0 ? loaded : loaded + Math.max(0, total - next);
   }

   static float reveal(float scrollTarget, int selected, int cols, int cellH, int viewH, int pad) {
      int y = selected / cols * (cellH + 8);
      if (cellH <= viewH && cellH + 2 * pad > viewH) {
         return (float)(y + Math.max(0, cellH + pad - viewH));
      } else if ((float)y < scrollTarget) {
         return (float)y;
      } else {
         return (float)(y + cellH + 2 * pad) > scrollTarget + (float)viewH ? (float)(y + cellH + 2 * pad - viewH) : scrollTarget;
      }
   }

   static int pageRows(int viewH, int cellH, int pad) {
      return Math.max(1, (viewH - 2 * pad + 8) / (cellH + 8));
   }

   static int[] visibleRange(int scroll, int viewH, int cellH, int cols, int count, int pad) {
      int step = cellH + 8;
      int first = Math.max(0, Math.floorDiv(scroll - pad - cellH + step - 1, step));
      int lastRow = Math.floorDiv(viewH + scroll - pad, step);
      int from = Math.min(count, first * cols);
      int to = Math.max(from, Math.min(count, (lastRow + 1) * cols));
      return new int[]{from, to};
   }

   static int contentHeight(int count, int cols, int cellH, int pad, boolean loading, boolean failed) {
      int rows = (count + cols - 1) / cols;
      return Math.max(0, rows * (cellH + 8) - 8) + 2 * pad + (!loading && !failed ? 0 : 16);
   }

   static boolean nearEnd(float scrollTarget, int viewH, int contentH, int cellH, int selected, int count, int cols) {
      return scrollTarget + (float)viewH > (float)(contentH - cellH) || selected >= 0 && selected + cols >= count;
   }

   static float revealAt(float clock, int index, float stagger) {
      return clock + (float)Math.min(index, 12) * stagger;
   }

   static float popIn(float t) {
      if (t <= 0.0F) {
         return 0.0F;
      } else if (t >= 1.0F) {
         return 1.0F;
      } else {
         float c1 = 1.70158F;
         float u = t - 1.0F;
         return 1.0F + (c1 + 1.0F) * u * u * u + c1 * u * u;
      }
   }

   static float hue(String name) {
      return (float)(name.hashCode() & 65535) / 65536.0F;
   }

   static boolean isPlaying(LibraryItem item, Track track) {
      if (!track.isNone() && item.title().strip().equalsIgnoreCase(track.title().strip())) {
         if (track.artist().isBlank()) {
            return true;
         } else {
            String artists = item.artists().toLowerCase(Locale.ROOT);

            for (String name : track.artist().toLowerCase(Locale.ROOT).split(",|&|\\bfeat\\.")) {
               if (!name.isBlank() && artists.contains(name.strip())) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   static float bar(int i, float clock) {
      return 0.3F + 0.7F * (float)Math.abs(Math.sin((double)(clock * (4.3F + (float)i * 1.9F) + (float)i * 1.1F)));
   }
}
