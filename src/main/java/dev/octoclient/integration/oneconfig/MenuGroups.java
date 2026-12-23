package dev.octoclient.integration.oneconfig

import androidx.compose.runtime.internal.StabilityInferred
import org.polyfrost.oneconfig.api.ui.v1.page.PageGroup
import org.polyfrost.oneconfig.api.ui.v1.page.PageText

@StabilityInferred(parameters = 1)
object MenuGroups private constructor() {
   @JvmStatic
   public MenuGroups INSTANCE = new MenuGroups();
   @JvmField
   @JvmStatic
   public int $stable;

   public final val start: PageGroup = PageGroup.Companion.create("octoclient:start", PageText.Companion.literal(""), 0)
   public final val modules: PageGroup =
      PageGroup.Companion.create("octoclient:modules", PageText.Companion.translatable("octoclient.group.modules", "Modules"), 10)
      public final val client: PageGroup =
      PageGroup.Companion.create("octoclient:client", PageText.Companion.translatable("octoclient.group.client", "Client"), 20)

}
