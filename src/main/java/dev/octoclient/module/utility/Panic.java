package dev.octoclient.module.utility;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;

public class Panic extends Module {
   public Panic() {
      super("Panic", "Disables all modules (DELETE key)", 'P');
   }

   public void trigger() {
      for (Module module : ModuleManager.get().getModules()) {
         if (module != this) {
            module.setEnabled(false);
         }
      }
   }
}
