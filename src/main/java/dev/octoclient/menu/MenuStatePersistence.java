package dev.octoclient.menu;

import androidx.compose.foundation.lazy.grid.LazyGridState;
import dev.octoclient.module.settings.ClientSettings;

public final class MenuStatePersistence {
   private static LazyGridState modsGridState;

   private MenuStatePersistence() {
   }

   public static LazyGridState gridState(LazyGridState original) {
      if (!ClientSettings.rememberMenuState()) {
         modsGridState = null;
         return original;
      }
      if (modsGridState == null) {
         modsGridState = new LazyGridState(0, 0);
      }
      return modsGridState;
   }

   public static void reset() {
      modsGridState = null;
   }
}
