package dev.beli.skylyrics;

final class KeyPresses {
   private final boolean steps;
   private boolean wasDown;

   KeyPresses() {
      this(false);
   }

   private KeyPresses(boolean steps) {
      this.steps = steps;
   }

   static KeyPresses of(String name) {
      return new KeyPresses(name.equals("lyrics_late") || name.equals("lyrics_early"));
   }

   boolean fires(int clicks, boolean down) {
      boolean fire = clicks > 0 && !this.wasDown;
      this.wasDown = down;
      return fire;
   }

   int acts(int clicks, boolean down) {
      if (this.steps) {
         this.wasDown = down;
         return clicks;
      } else {
         return this.fires(clicks, down) ? 1 : 0;
      }
   }
}
