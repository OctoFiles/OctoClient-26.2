package dev.octoclient.menu

import androidx.compose.runtime.internal.StabilityInferred

@StabilityInferred(parameters = 1)
object ModsMenuState private constructor() {
   @JvmStatic
   public ModsMenuState INSTANCE = new ModsMenuState();
   @JvmField
   @JvmStatic
   public int $stable;

   public final var category: String = "All"
      internal set
   public final var query: String = ""
      internal set

}
