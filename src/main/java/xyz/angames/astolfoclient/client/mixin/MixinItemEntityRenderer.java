package xyz.angames.astolfoclient.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.WeakHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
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
import xyz.angames.astolfoclient.client.AstolfoclientClient;
import xyz.angames.astolfoclient.client.module.modules.render.ItemPhysicsModule;

@Environment(EnvType.CLIENT)
@Mixin({ItemEntityRenderer.class})
public abstract class MixinItemEntityRenderer {
   private static final WeakHashMap<ItemEntityRenderState, ItemEntity> ENTITY_LINK = new WeakHashMap<>();

   @Inject(
      method = {"extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V"},
      at = {@At("TAIL")}
   )
   private void onUpdateRenderState(ItemEntity itemEntity, ItemEntityRenderState state, float tickDelta, CallbackInfo ci) {
      ENTITY_LINK.put(state, itemEntity);
   }

   @Inject(
      method = {"submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onRender(
      ItemEntityRenderState state, PoseStack matrixStack, SubmitNodeCollector vertexConsumerProvider, CameraRenderState cameraState, CallbackInfo ci
   ) {
      ItemPhysicsModule physicsModule = (ItemPhysicsModule)AstolfoclientClient.moduleManager.getModuleByName("ItemPhysics");
      if (physicsModule != null && physicsModule.isEnabled()) {
         ItemEntity itemEntity = ENTITY_LINK.get(state);
         if (itemEntity != null) {
            ItemStack itemStack = itemEntity.getItem();
            if (!itemStack.isEmpty()) {
               Item item = itemStack.getItem();
               boolean isBlock = item instanceof BlockItem;
               matrixStack.pushPose();
               float customScale = (float)physicsModule.scale.get();
               matrixStack.scale(customScale, customScale, customScale);
               boolean isOnGround = itemEntity.onGround();
               float speed = (float)physicsModule.spinSpeed.get();
               float age = isOnGround
                  ? (float)itemEntity.getAge()
                  : ((float)itemEntity.getAge() + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true)) * speed * 10.0F;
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

               state.item.submit(matrixStack, vertexConsumerProvider, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
               matrixStack.popPose();
               ci.cancel();
            }
         }
      }
   }
}
