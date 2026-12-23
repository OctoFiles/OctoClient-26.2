package dev.octoclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(
   targets = {"org.polyfrost.oneconfig.internal.ui.components.HeaderKt"}
)
public abstract class OneConfigHeaderSearchMixin {
   @ModifyConstant(
      method = {"*(Ljava/lang/String;Lkotlin/jvm/functions/Function2;Landroidx/compose/ui/Modifier;JLandroidx/compose/runtime/Composer;II)V"},
      constant = {@Constant(
         intValue = 256,
         ordinal = 1
      )},
      require = 1
   )
   private static int octoclient$collapseSearchField(int width) {
      return 0;
   }
}
