package dev.beli.skylyrics;

import dev.beli.skylyrics.util.Guard;
import java.util.concurrent.atomic.AtomicBoolean;

final class WorldLeave {
   private final AtomicBoolean left = new AtomicBoolean();
   private final Runnable leave;

   WorldLeave(Runnable leave) {
      this.leave = leave;
   }

   void left() {
      this.left.set(true);
   }

   void apply() {
      if (this.left.getAndSet(false)) {
         this.leave.run();
      }
   }

   void joined(Runnable join) {
      Guard.run("leaving a world", this::apply);
      join.run();
   }
}
