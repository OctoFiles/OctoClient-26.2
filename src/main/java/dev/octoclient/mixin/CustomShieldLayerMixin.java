package dev.octoclient.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.octoclient.render.ShieldCosmetics;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   targets = {"net.minecraft.client.renderer.item.ItemStackRenderState$LayerRenderState"}
)
public class CustomShieldLayerMixin {
   @Shadow
   private SpecialModelRenderer specialRenderer;

   @Inject(
      method = {"submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState;applyTransform(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;)V",
         shift = Shift.AFTER
      )},
      cancellable = true
   )
   private void octoclient$submitCustomShield(PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int tint, CallbackInfo ci) {
      boolean customShield = ShieldCosmetics.submitFirstPersonShield(pose, collector, light);
      if (!customShield) {
         customShield = ShieldCosmetics.submitThirdPersonShield(this.specialRenderer, pose, collector, light);
      }

      if (customShield) {
         pose.popPose();
         ci.cancel();
      }
   }
}
