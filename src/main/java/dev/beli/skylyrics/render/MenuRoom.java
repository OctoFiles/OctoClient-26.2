package dev.beli.skylyrics.render;

public final class MenuRoom {
   static final int HALF_COLUMN = 130;
   static final int SIDE = 8;

   private MenuRoom() {
   }

   public static MenuRoom.Room of(int screenWidth, int bottom, int[][] buttons) {
      int center = screenWidth / 2;
      int top = 0;

      for (int[] b : buttons) {
         if (b[2] < bottom && middle(b, center)) {
            top = Math.max(top, b[2]);
         }
      }

      boolean beside = false;

      for (int[] bx : buttons) {
         if (bx[2] < bottom && bx[2] > top && !middle(bx, center)) {
            beside = true;
         }
      }

      float width = (float)Math.max(0, screenWidth - 16);
      return new MenuRoom.Room(top, beside ? Math.min(width, 260.0F) : width);
   }

   private static boolean middle(int[] b, int center) {
      return b[0] < center + 130 && b[0] + b[1] > center - 130;
   }

   public static record Room(int top, float maxWidth) {
   }
}
