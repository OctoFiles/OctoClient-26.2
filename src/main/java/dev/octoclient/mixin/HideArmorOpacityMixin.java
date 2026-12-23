package dev.octoclient.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.octoclient.module.render.HideArmor;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({HumanoidArmorLayer.class})
public class HideArmorOpacityMixin {
   @Inject(
      method = {"renderArmorPiece"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$skipHiddenArmor(
      PoseStack pose, SubmitNodeCollector collector, ItemStack stack, EquipmentSlot slot, int light, HumanoidRenderState state, CallbackInfo ci
   ) {
      float alpha = HideArmor.alphaFor(state, slot);
      if (alpha <= 0.01F) {
         ci.cancel();
      } else {
         HideArmor.beginPiece(alpha);
      }
   }

   @Inject(
      method = {"renderArmorPiece"},
      at = {@At("RETURN")}
   )
   private void octoclient$endArmorPiece(
      PoseStack pose, SubmitNodeCollector collector, ItemStack stack, EquipmentSlot slot, int light, HumanoidRenderState state, CallbackInfo ci
   ) {
      HideArmor.endPiece();
   }
}
