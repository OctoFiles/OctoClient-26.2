package dev.octoclient.mixin;

import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.utility.FreeLook;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Camera.class})
public abstract class FreeLookCameraMixin {
   @Shadow
   protected abstract void setRotation(float var1, float var2);

   @Inject(
      method = {"alignWithEntity"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"
      )}
   )
   private void octoclient$applyFreeLookRotation(float partialTick, CallbackInfo ci) {
      FreeLook freeLook = ModuleManager.get().byName("Free Look", FreeLook.class).orElse(null);
      if (freeLook != null && freeLook.isFreeLooking()) {
         this.setRotation(freeLook.cameraYaw(), freeLook.cameraPitch());
      }
   }

   @Inject(
      method = {"getMaxZoom"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$seeThroughWalls(float distance, CallbackInfoReturnable<Float> cir) {
      FreeLook freeLook = ModuleManager.get().byName("Free Look", FreeLook.class).orElse(null);
      if (freeLook != null && freeLook.ignoresWalls()) {
         cir.setReturnValue(distance);
      }
   }

   @ModifyArg(
      method = {"alignWithEntity"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"
      )},
      index = 0
   )
   private float octoclient$applyFreeLookDistance(float vanillaDistance) {
      FreeLook freeLook = ModuleManager.get().byName("Free Look", FreeLook.class).orElse(null);
      return freeLook != null && freeLook.shouldApplyDistance() ? freeLook.cameraDistance() : vanillaDistance;
   }
}
