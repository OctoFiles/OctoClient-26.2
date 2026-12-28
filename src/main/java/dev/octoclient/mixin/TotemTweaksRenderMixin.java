package dev.octoclient.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.octoclient.module.render.TotemTweaks;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Totem Tweaks: pop animation speed, rotation off, pop size and static size. */
@Mixin({ScreenEffectRenderer.class})
public abstract class TotemTweaksRenderMixin {
   @Unique
   private static final String RENDER = "renderItemActivationAnimation";
   @Unique
   private static final float CLOSEST_DEPTH = -1.0F;

   @ModifyConstant(
      method = {"renderItemActivationAnimation"},
      constant = {@Constant(intValue = 40)}
   )
   private int octoclient$durationTicks(int vanillaTicks) {
      TotemTweaks module = TotemTweaks.get();
      return module != null && module.isEnabled() ? module.animationSpeedTicks() : vanillaTicks;
   }

   @ModifyConstant(
      method = {"renderItemActivationAnimation"},
      constant = {@Constant(floatValue = 40.0F)}
   )
   private float octoclient$durationProgress(float vanillaTicks) {
      TotemTweaks module = TotemTweaks.get();
      return module != null && module.isEnabled() ? module.animationSpeedTicks() : vanillaTicks;
   }

   @ModifyConstant(
      method = {"renderItemActivationAnimation"},
      constant = {@Constant(floatValue = 900.0F), @Constant(floatValue = 6.0F)}
   )
   private float octoclient$rotation(float degrees) {
      TotemTweaks module = TotemTweaks.get();
      return module != null && module.isEnabled() && module.disableRotations() ? 0.0F : degrees;
   }

   @WrapOperation(
      method = {"renderItemActivationAnimation"},
      at = {@At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V")}
   )
   private void octoclient$popSize(PoseStack poseStack, float x, float y, float z, Operation<Void> original) {
      TotemTweaks module = TotemTweaks.get();
      float size = module != null && module.isEnabled() ? module.popSize() : 1.0F;
      original.call(poseStack, x * size, y * size, z * size);
   }

   @ModifyArg(
      method = {"renderItemActivationAnimation"},
      at = {@At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V")},
      index = 2
   )
   private float octoclient$staticSize(float depth) {
      TotemTweaks module = TotemTweaks.get();
      return module != null && module.isEnabled() && module.staticSize() ? CLOSEST_DEPTH : depth;
   }
}
