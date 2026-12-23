package dev.beli.skylyrics.util;

import java.util.function.BiConsumer;

public final class Steps {
   private Steps() {
   }

   public static boolean run(String name, Runnable step, BiConsumer<String, RuntimeException> onFailure) {
      try {
         step.run();
         return true;
      } catch (RuntimeException var4) {
         onFailure.accept(name, var4);
         return false;
      }
   }
}
