package dev.octoclient.mixin;

import dev.octoclient.ui.CustomMenuImage;
import net.minecraft.client.gui.components.SplashRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({SplashRenderer.class})
abstract class TitleSplashMixin {
   @Inject(
      method = {"extractRenderState"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$hideSplash(CallbackInfo ci) {
      if (CustomMenuImage.customMainMenu()) {
         ci.cancel();
      }
   }
}
