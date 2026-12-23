package dev.beli.skylyrics.gui;

final class ScrollSteps {
   static final boolean RIGHT_IS_POSITIVE = false;
   private double sum;

   static double along(double scrollX, double scrollY, boolean rightIsPositive) {
      if (Math.abs(scrollX) <= Math.abs(scrollY)) {
         return scrollY;
      } else {
         return rightIsPositive ? -scrollX : scrollX;
      }
   }

   int step(double amount) {
      if (this.sum != 0.0 && Math.signum(amount) != Math.signum(this.sum)) {
         this.sum = 0.0;
      }

      this.sum += amount;
      int whole = (int)this.sum;
      if (whole == 0) {
         return 0;
      } else {
         this.sum -= (double)whole;
         return whole > 0 ? -1 : 1;
      }
   }
}
