package dev.beli.skylyrics.gui;

import dev.beli.skylyrics.config.SkyLyricsConfig;
import org.jspecify.annotations.Nullable;

final class LibraryKeys {
   static final long DOUBLE_CLICK_NS = 400000000L;

   private LibraryKeys() {
   }

   static boolean spacePlays(boolean typing, int selected, int count) {
      return !typing && selected >= 0 && selected < count;
   }

   static int nextButton(int current, int count, int dir) {
      if (count <= 0) {
         return -1;
      } else if (current < 0) {
         return dir > 0 ? 0 : count - 1;
      } else {
         return Math.floorMod(current + dir, count);
      }
   }

   static int afterHover(int selected, int hit) {
      return hit >= 0 ? hit : selected;
   }

   static int afterShelfFrame(int selected, int hit, boolean wheeled) {
      return wheeled ? afterHover(selected, hit) : selected;
   }

   static boolean staleResults(boolean searchView, boolean searchDirty) {
      return searchView && searchDirty;
   }

   static boolean mayLoadMore(boolean searchView, boolean searchDirty) {
      return !staleResults(searchView, searchDirty);
   }

   static int sectionAt(double mx, int left, int[] widths, int gap, long sinceBackNs) {
      if (tooSoonAfterOpen(sinceBackNs)) {
         return -1;
      } else {
         int x = left;

         for (int i = 0; i < widths.length; i++) {
            if (mx >= (double)x && mx < (double)(x + widths[i])) {
               return i;
            }

            x += widths[i] + gap;
         }

         return -1;
      }
   }

   static boolean tooSoonAfterOpen(long sinceOpenNs) {
      return sinceOpenNs >= 0L && sinceOpenNs < 400000000L;
   }

   static int stopMove(int current, int count, int dir) {
      if (count <= 0) {
         return -1;
      } else {
         int to = current + dir;
         return to < 0 ? 0 : (to >= count ? -1 : to);
      }
   }

   static int enterStop(boolean hasSongs, int viewStop, int firstChip) {
      return !hasSongs && firstChip >= 0 ? firstChip : viewStop;
   }

   static boolean atTop(SkyLyricsConfig.LibraryView view, int selected, int cols, int shelfRows) {
      if (selected < 0) {
         return true;
      } else {
         return switch (view) {
            case GRID -> selected < cols;
            case SHELF -> LibraryViews.shelfRow(selected, shelfRows) == 0;
            case CAROUSEL -> true;
         };
      }
   }

   static int afterClose(int openedFrom, int count) {
      return openedFrom >= 0 && count > 0 ? Math.min(openedFrom, count - 1) : -1;
   }

   static int stopAfterClose(int stop) {
      return -1;
   }

   static boolean ontoFooter(boolean towardIt, boolean stuck, boolean failed) {
      return towardIt && stuck && failed;
   }

   static boolean triesAgain(boolean onFooter, boolean emptyAndFailed) {
      return onFooter || emptyAndFailed;
   }

   static boolean towardFooter(SkyLyricsConfig.LibraryView view, boolean right, boolean down) {
      return switch (view) {
         case GRID -> down;
         case SHELF -> right;
         case CAROUSEL -> right || down;
      };
   }

   static int pastCard(SkyLyricsConfig.LibraryView view, int selected, int cols, int shelfRows, int count) {
      return switch (view) {
         case GRID -> LibraryGrid.move(selected, cols, count);
         case SHELF -> LibraryViews.shelfMove(selected, 1, 0, shelfRows, count);
         case CAROUSEL -> LibraryGrid.move(selected, 1, count);
      };
   }

   static boolean backspaceEdits(boolean typing, String query) {
      return typing && !query.isEmpty();
   }

   static boolean typingAfterRecentSearch() {
      return true;
   }

   @Nullable
   static LibraryKeys.Jump jumpOf(int key) {
      return switch (key) {
         case 266 -> LibraryKeys.Jump.PAGE_UP;
         case 267 -> LibraryKeys.Jump.PAGE_DOWN;
         case 268 -> LibraryKeys.Jump.HOME;
         case 269 -> LibraryKeys.Jump.END;
         default -> null;
      };
   }

   static boolean jumpsWhileTyping(LibraryKeys.Jump jump) {
      return jump == LibraryKeys.Jump.PAGE_UP || jump == LibraryKeys.Jump.PAGE_DOWN;
   }

   static int jump(LibraryKeys.Jump jump, int selected, int count, int page) {
      if (count <= 0) {
         return -1;
      } else {
         int from = Math.min(selected, count - 1);

         return switch (jump) {
            case HOME -> 0;
            case END -> count - 1;
            case PAGE_UP -> from < 0 ? 0 : Math.max(0, from - page);
            case PAGE_DOWN -> from < 0 ? 0 : Math.min(count - 1, from + page);
         };
      }
   }

   static enum Jump {
      HOME,
      END,
      PAGE_UP,
      PAGE_DOWN;
   }
}
