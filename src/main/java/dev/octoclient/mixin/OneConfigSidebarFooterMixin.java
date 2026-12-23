package dev.octoclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   targets = {"org.polyfrost.oneconfig.internal.ui.components.SidebarKt"}
)
public abstract class OneConfigSidebarFooterMixin {
   @Inject(
      method = {"Account"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void octoclient$hideAccountRow(CallbackInfo ci) {
      ci.cancel();
   }
}
