package dev.octoclient.mixin;

import dev.octoclient.module.settings.ClientSettings;
import dev.octoclient.render.LiquidGlass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LiquidGlass.class)
public abstract class LiquidGlassSettingsMixin {
   @Shadow
   private static boolean requested;

   @Unique
   private static long octoclient$captureFrame;

   @Inject(method = {"captureBackdrop"}, at = {@At("HEAD")}, cancellable = true)
   private static void octoclient$refreshBackdrop(CallbackInfo ci) {
      if (requested) {
         int interval = Math.max(1, ClientSettings.glassRefreshInterval());
         if (octoclient$captureFrame++ % interval != 0L) {
            ci.cancel();
         }
      }
   }

   @ModifyArg(
      method = {"drawFrosted(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIFFFII)Z"},
      at = @At(
         value = "INVOKE",
         target = "Ldev/octoclient/render/LiquidGlass;draw(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIFFFIII)Z"
      ),
      index = 5,
      require = 1
   )
   private static float octoclient$blurQuality(float radius) {
      return radius * ClientSettings.blurQualityScale();
   }
}
