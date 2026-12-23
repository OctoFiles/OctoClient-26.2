package dev.octoclient.integration.oneconfig

import androidx.compose.runtime.internal.StabilityInferred
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorKt

@StabilityInferred(parameters = 1)
internal object MenuGlass private constructor() {
   @JvmStatic
   public MenuGlass INSTANCE = new MenuGlass();
   @JvmStatic
   private long Panel = ColorKt.Color(318767103);
   @JvmStatic
   private long Card = ColorKt.Color(251658239);
   @JvmStatic
   private long CardHover = ColorKt.Color(486539263);
   @JvmStatic
   private long Rim = ColorKt.Color(620756991);
   @JvmField
   @JvmStatic
   public int $stable;

   public final val Panel: Color
   public final val Card: Color
   public final val CardHover: Color
   public final val Rim: Color

}
