package dev.beli.skylyrics;

final class ClosedByKey {
   private boolean held;

   void closed() {
      this.held = true;
   }

   boolean opens(int clicks, boolean keyDown) {
      if (this.held) {
         this.held = keyDown;
         return false;
      } else {
         return clicks > 0;
      }
   }

   static boolean asksKeyboard(boolean keyboardKey, int value) {
      return keyboardKey && value >= 0;
   }
}
