package dev.octoclient.mixin;

import dev.octoclient.module.render.ClearBackground;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin({PlayerTabOverlay.class})
abstract class ClearTabListBackgroundMixin {
   @ModifyArg(
      method = {"extractRenderState"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"
      )},
      index = 4
   )
   private int octoclient$clearTabBackdrop(int color) {
      return ClearBackground.clearsTabList() ? 0 : color;
   }
}
