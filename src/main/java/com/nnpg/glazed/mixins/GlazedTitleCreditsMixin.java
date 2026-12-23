package com.nnpg.glazed.mixins;

import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.utils.player.TitleScreenCredits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {TitleScreenCredits.class},
   remap = false
)
public abstract class GlazedTitleCreditsMixin {
   @Inject(
      method = {"add"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void glazed$hideGlazedCredit(MeteorAddon addon, CallbackInfo ci) {
      if (addon != null && addon.name != null && addon.name.startsWith("Glazed")) {
         ci.cancel();
      }
   }
}
