package dev.beli.skylyrics.gui;

final class PickInView {
   private boolean keys;
   private int width = -1;
   private int height = -1;

   void keyPicked() {
      this.keys = true;
   }

   void scrolledAway() {
      this.keys = false;
   }

   boolean follow(int width, int height) {
      boolean resized = this.width >= 0 && (width != this.width || height != this.height);
      this.width = width;
      this.height = height;
      return resized && this.keys;
   }
}
