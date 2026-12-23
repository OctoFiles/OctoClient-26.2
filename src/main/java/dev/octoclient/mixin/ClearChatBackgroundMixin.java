package dev.octoclient.mixin;

import dev.octoclient.module.render.ClearBackground;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin({ChatComponent.class})
abstract class ClearChatBackgroundMixin {
   @ModifyArg(
      method = {"lambda$extractRenderState$1"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;fill(IIIII)V"
      )},
      index = 4
   )
   private static int octoclient$clearChatBackdrop(int color) {
      return ClearBackground.clearsChat() ? 0 : color;
   }
}
