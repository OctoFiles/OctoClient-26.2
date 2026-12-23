package dev.beli.skylyrics.mixin;

import dev.beli.skylyrics.render.MusicToastState;
import dev.beli.skylyrics.util.Guard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   targets = {"net.minecraft.client.gui.components.toasts.NowPlayingToast"}
)
abstract class NowPlayingToastMixin {
   @Inject(
      method = {"extractRenderState"},
      at = {@At("HEAD")},
      require = 0
   )
   private void skylyrics$drawn(CallbackInfo ci) {
      Guard.run("music toast drawn", MusicToastState::drawn);
   }
}
