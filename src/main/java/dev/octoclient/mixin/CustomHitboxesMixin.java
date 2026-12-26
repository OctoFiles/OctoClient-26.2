package dev.octoclient.mixin;

import dev.octoclient.module.render.CustomHitboxes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.util.debug.DebugValueAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EntityHitboxDebugRenderer.class})
public class CustomHitboxesMixin {
   @Inject(
      method = {"emitGizmos"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$customHitboxes(
      double camX,
      double camY,
      double camZ,
      DebugValueAccess debugValueAccess,
      Frustum frustum,
      float tickDelta,
      CallbackInfo ci
   ) {
      if (CustomHitboxes.submitWorldHitboxes(Minecraft.getInstance(), camX, camY, camZ, frustum, tickDelta)) {
         ci.cancel();
      }
   }
}
