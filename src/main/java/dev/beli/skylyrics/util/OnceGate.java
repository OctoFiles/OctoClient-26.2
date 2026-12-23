package dev.beli.skylyrics.util;

public final class OnceGate {
   private boolean open = true;

   public synchronized boolean shouldLog() {
      boolean first = this.open;
      this.open = false;
      return first;
   }

   public synchronized void reset() {
      this.open = true;
   }
}
