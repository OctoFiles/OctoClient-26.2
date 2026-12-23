package dev.octoclient.mixin;

import dev.octoclient.menu.OctoMenuScreen;
import dev.octoclient.module.settings.ClientSettings;
import org.polyfrost.oneconfig.api.ui.v1.platform.OneConfigComposeScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(OneConfigComposeScreen.class)
public abstract class OneConfigBlurStrengthMixin {
   @Inject(method = "blurAlpha()F", at = @At("RETURN"), cancellable = true)
   private void octoclient$scaleRightShiftBlur(CallbackInfoReturnable<Float> cir) {
      if ((Object)this instanceof OctoMenuScreen) {
         cir.setReturnValue(cir.getReturnValue() * ClientSettings.blurStrength());
      }
   }
}
