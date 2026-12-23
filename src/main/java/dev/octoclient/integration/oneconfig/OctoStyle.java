package dev.octoclient.integration.oneconfig

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.RoundedCornerShapeKt
import androidx.compose.runtime.internal.StabilityInferred
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorKt
import androidx.compose.ui.unit.Dp
import kotlin.jvm.internal.SourceDebugExtension

@StabilityInferred(parameters = 1)
@SourceDebugExtension(["SMAP\nOctoWidgets.kt\nKotlin\n*S Kotlin\n*F\n+ 1 OctoWidgets.kt\ndev/octoclient/integration/oneconfig/OctoStyle\n+ 2 Dp.kt\nandroidx/compose/ui/unit/DpKt\n*L\n1#1,160:1\n142#2:161\n142#2:162\n142#2:163\n*S KotlinDebug\n*F\n+ 1 OctoWidgets.kt\ndev/octoclient/integration/oneconfig/OctoStyle\n*L\n71#1:161\n72#1:162\n73#1:163\n*E\n"])
internal object OctoStyle private constructor() {
   @JvmStatic
   public OctoStyle INSTANCE = new OctoStyle();
   @JvmStatic
   private long Card = Color.copy-wmQWz5c$default(ColorKt.Color(4280164389L), 0.72F, 0.0F, 0.0F, 0.0F, 14, null);
   @JvmStatic
   private long CardHover = Color.copy-wmQWz5c$default(ColorKt.Color(4280691249L), 0.8F, 0.0F, 0.0F, 0.0F, 14, null);
   @JvmStatic
   private long Rim = Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.08F, 0.0F, 0.0F, 0.0F, 14, null);
   @JvmStatic
   private long TextPrimary = ColorKt.Color(4293718003L);
   @JvmStatic
   private long TextSecondary = ColorKt.Color(4292205281L);
   @JvmStatic
   private long TextMuted = Color.copy-wmQWz5c$default(ColorKt.Color(4292205281L), 0.55F, 0.0F, 0.0F, 0.0F, 14, null);
   @JvmStatic
   private long Label = Color.copy-wmQWz5c$default(ColorKt.Color(4293718003L), 0.45F, 0.0F, 0.0F, 0.0F, 14, null);
   @JvmStatic
   private long TabActiveBg = ColorKt.Color(4292074726L);
   @JvmStatic
   private long TabActiveText = ColorKt.Color(4279572508L);
   @JvmStatic
   private long TabHoverBg = Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.08F, 0.0F, 0.0F, 0.0F, 14, null);
   @JvmStatic
   private long SearchRim = Color.copy-wmQWz5c$default(Color.Companion.getWhite-0d7_KjU(), 0.2F, 0.0F, 0.0F, 0.0F, 14, null);
   @JvmStatic
   private long TrackOn = ColorKt.Color(4292074726L);
   @JvmStatic
   private long TrackOff = Color.copy-wmQWz5c$default(ColorKt.Color(4286087318L), 0.5F, 0.0F, 0.0F, 0.0F, 14, null);
   @JvmStatic
   private long Knob = Color.Companion.getWhite-0d7_KjU();
   @JvmField
   @JvmStatic
   public int $stable;

   public final val Card: Color
   public final val CardHover: Color
   public final val Rim: Color
   public final val TextPrimary: Color
   public final val TextSecondary: Color
   public final val TextMuted: Color
   public final val Label: Color
   public final val TabActiveBg: Color
   public final val TabActiveText: Color
   public final val TabHoverBg: Color
   public final val SearchRim: Color
   public final val TrackOn: Color
   public final val TrackOff: Color
   public final val Knob: Color
   public final val CardShape: RoundedCornerShape = RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)14))
   public final val TabShape: RoundedCornerShape = RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)8))
   public final val SearchShape: RoundedCornerShape = RoundedCornerShapeKt.RoundedCornerShape-0680j_4(Dp.constructor-impl((float)11))

}
