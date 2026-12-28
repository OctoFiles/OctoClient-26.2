package dev.octoclient.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.octoclient.module.render.TotemTweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Totem Tweaks: size of the totem in your hand and the equip animation skip. */
@Mixin({ItemInHandRenderer.class})
public abstract class TotemTweaksHeldMixin {
   @Unique
   private boolean octoclient$renderingArm;

   @ModifyVariable(
      method = {"submitArmWithItem"},
      at = {@At("HEAD")},
      argsOnly = true,
      ordinal = 3
   )
   private float octoclient$skipEquipAnimation(float lowered, @Local(argsOnly = true) InteractionHand hand) {
      TotemTweaks module = TotemTweaks.get();
      if (module == null || !module.isEnabled() || !module.disableEquipAnimation()) {
         return lowered;
      }

      LocalPlayer player = Minecraft.getInstance().player;
      boolean holdsTotem = player != null && player.getItemInHand(hand).is(Items.TOTEM_OF_UNDYING);
      return holdsTotem ? 0.0F : lowered;
   }

   @Inject(
      method = {"submitArmWithItem"},
      at = {@At("HEAD")}
   )
   private void octoclient$enterArm(CallbackInfo ci) {
      this.octoclient$renderingArm = true;
   }

   @Inject(
      method = {"submitArmWithItem"},
      at = {@At("RETURN")}
   )
   private void octoclient$leaveArm(CallbackInfo ci) {
      this.octoclient$renderingArm = false;
   }

   @Inject(
      method = {"renderItem"},
      at = {@At("HEAD")}
   )
   private void octoclient$scaleTotem(CallbackInfo ci, @Local(argsOnly = true) ItemStack item, @Local(argsOnly = true) PoseStack poseStack) {
      if (!this.octoclient$renderingArm || item == null || !item.is(Items.TOTEM_OF_UNDYING)) {
         return;
      }

      TotemTweaks module = TotemTweaks.get();
      if (module != null && module.isEnabled()) {
         float size = module.heldTotemSize();
         poseStack.scale(size, size, size);
      }
   }
}
