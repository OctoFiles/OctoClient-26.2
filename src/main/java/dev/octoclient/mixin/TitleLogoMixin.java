package dev.octoclient.mixin;

import dev.octoclient.ui.CustomMenuImage;
import net.minecraft.client.gui.components.LogoRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hides the stock logo only while the custom main menu picture is on. */
@Mixin({LogoRenderer.class})
abstract class TitleLogoMixin {
   @Inject(
      method = {"extractRenderState"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$hideLogo(CallbackInfo ci) {
      if (CustomMenuImage.customMainMenu()) {
         ci.cancel();
      }
   }
}
