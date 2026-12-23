package dev.octoclient.mixin;

import dev.octoclient.network.PingFeature;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({MouseHandler.class})
public abstract class PingMouseMixin {
   @Inject(
      method = {"onButton"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$ping(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
      if (info.button() == 2 && action == 1) {
         if (PingFeature.onMiddleClick()) {
            ci.cancel();
         }
      }
   }
}
