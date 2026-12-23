package dev.beli.skylyrics;

final class AttackPress {
   private final KeyPresses presses = new KeyPresses();
   private int clicks;

   void clicked(int clicks) {
      this.clicks += clicks;
   }

   boolean pressed(boolean inWorld, boolean down) {
      int c = this.clicks;
      this.clicks = 0;
      return this.presses.fires(inWorld ? c : 0, inWorld && down);
   }
}
