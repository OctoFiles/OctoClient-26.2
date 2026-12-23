package dev.beli.skylyrics.gui;

final class HeldKey {
   private static final int NONE = Integer.MIN_VALUE;
   private int held = Integer.MIN_VALUE;
   private long shownAt;

   boolean isRepeat(int key) {
      if (key == this.held) {
         return true;
      } else {
         this.held = Integer.MIN_VALUE;
         return false;
      }
   }

   void hold(int key) {
      this.held = key;
   }

   void released(int key) {
      if (key == this.held) {
         this.held = Integer.MIN_VALUE;
      }
   }

   void shownAt(long shownAt) {
      if (shownAt != this.shownAt) {
         this.shownAt = shownAt;
         this.held = Integer.MIN_VALUE;
      }
   }
}
