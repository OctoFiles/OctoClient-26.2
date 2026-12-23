package dev.octoclient.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.render.ItemPhysics;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ItemEntityRenderer.class})
public abstract class ItemPhysicsMixin {
   private static final WeakHashMap<ItemEntityRenderState, ItemEntity> ENTITY_LINK = new WeakHashMap<>();

   @Inject(
      method = {"extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V"},
      at = {@At("TAIL")}
   )
   private void octoclient$linkEntity(ItemEntity itemEntity, ItemEntityRenderState state, float tickDelta, CallbackInfo ci) {
      ENTITY_LINK.put(state, itemEntity);
   }

   @Inject(
      method = {"submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$renderPhysics(
      ItemEntityRenderState state, PoseStack matrixStack, SubmitNodeCollector collector, CameraRenderState cameraState, CallbackInfo ci
   ) {
      ItemPhysics physics = ModuleManager.get().byName("ItemPhysics", ItemPhysics.class).orElse(null);
      if (physics != null && physics.isEnabled()) {
         ItemEntity itemEntity = ENTITY_LINK.get(state);
         if (itemEntity != null) {
            ItemStack itemStack = itemEntity.getItem();
            if (!itemStack.isEmpty()) {
               Item item = itemStack.getItem();
               boolean isBlock = item instanceof BlockItem;
               float customScale = physics.scale();
               boolean isOnGround = itemEntity.onGround();
               float age = isOnGround
                  ? (float)itemEntity.getAge()
                  : ((float)itemEntity.getAge() + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true)) * physics.spinSpeed() * 10.0F;
               matrixStack.pushPose();
               matrixStack.scale(customScale, customScale, customScale);
               matrixStack.translate(0.0F, 0.1F, 0.0F);
               if (isBlock) {
                  matrixStack.translate(0.0F, -0.05F, 0.0F);
                  if (!isOnGround) {
                     matrixStack.mulPose(Axis.XP.rotationDegrees(age));
                     matrixStack.mulPose(Axis.YP.rotationDegrees(age));
                  } else {
                     matrixStack.mulPose(Axis.YP.rotationDegrees((float)itemEntity.getId() * 45.0F));
                  }
               } else {
                  matrixStack.translate(0.0F, -0.1F, 0.0F);
                  if (!isOnGround) {
                     matrixStack.mulPose(Axis.XP.rotationDegrees(age));
                     matrixStack.mulPose(Axis.YP.rotationDegrees(age));
                     matrixStack.mulPose(Axis.ZP.rotationDegrees(age));
                  } else {
                     matrixStack.mulPose(Axis.XP.rotationDegrees(90.0F));
                     matrixStack.mulPose(Axis.ZP.rotationDegrees((float)itemEntity.getId() * 73.0F));
                  }
               }

               state.item.submit(matrixStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
               matrixStack.popPose();
               ci.cancel();
            }
         }
      }
   }
}
