package dev.octoclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(
   targets = {"org.polyfrost.oneconfig.internal.ui.components.HeaderKt"}
)
public abstract class OneConfigHeaderArrowsMixin {
   private static final String BLANK = " ";

   @ModifyConstant(
      method = {"Header"},
      constant = {@Constant(
         stringValue = "left-arrow"
      )},
      require = 1
   )
   private static String octoclient$hideLeftArrow(String icon) {
      return " ";
   }

   @ModifyConstant(
      method = {"Header"},
      constant = {@Constant(
         stringValue = "right-arrow"
      )},
      require = 1
   )
   private static String octoclient$hideRightArrow(String icon) {
      return " ";
   }

   @ModifyConstant(
      method = {"Header"},
      constant = {@Constant(
         intValue = 32,
         ordinal = 0
      )},
      require = 1
   )
   private static int octoclient$collapseLeftArrow(int size) {
      return 0;
   }

   @ModifyConstant(
      method = {"Header"},
      constant = {@Constant(
         intValue = 32,
         ordinal = 1
      )},
      require = 1
   )
   private static int octoclient$collapseRightArrow(int size) {
      return 0;
   }
}
