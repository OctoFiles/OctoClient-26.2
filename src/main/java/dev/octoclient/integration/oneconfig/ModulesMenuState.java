package dev.octoclient.integration.oneconfig

import androidx.compose.runtime.internal.StabilityInferred
import dev.octoclient.module.ModuleCategory

@StabilityInferred(parameters = 1)
object ModulesMenuState private constructor() {
   @JvmStatic
   public ModulesMenuState INSTANCE = new ModulesMenuState();
   @JvmField
   @JvmStatic
   public int $stable;

   public final var category: ModuleCategory = ModuleCategory.HUD
      internal set
   public final var query: String = ""
      internal set
   public final var visible: Boolean
      internal set
   public final var scrollKey: String = ""
      internal set
   public final var scrollIndex: Int
      internal set
   public final var scrollOffset: Int
      internal set


   @JvmStatic
   public fun scrollFor(key: String): Pair<Int, Int> {
      if (!(key == scrollKey)) {
         scrollKey = key;
         scrollIndex = 0;
         scrollOffset = 0;
      }

      return TuplesKt.to(scrollIndex, scrollOffset);
   }

   public fun clear() {
      visible = false;
      scrollKey = "";
      scrollIndex = 0;
      scrollOffset = 0;
   }
}
