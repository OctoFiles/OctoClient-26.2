package dev.octoclient.mixin;

import dev.octoclient.module.render.TotemTweaks;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Totem Tweaks: pop animation length and locked rotation position. */
@Mixin({ScreenEffectRenderer.class})
public abstract class TotemTweaksPopMixin {
   @Shadow
   private int itemActivationTicks;
   @Shadow
   private float itemActivationOffX;
   @Shadow
   private float itemActivationOffY;

   @Inject(
      method = {"displayItemActivation"},
      at = {@At("TAIL")}
   )
   private void octoclient$applyTotemTweaks(CallbackInfo ci) {
      TotemTweaks module = TotemTweaks.get();
      if (module == null || !module.isEnabled()) {
         return;
      }

      this.itemActivationTicks = module.popAnimation() ? module.animationSpeedTicks() : 0;
      if (module.lockRotationPosition()) {
         this.itemActivationOffX = 0.0F;
         this.itemActivationOffY = 0.0F;
      }
   }
}
