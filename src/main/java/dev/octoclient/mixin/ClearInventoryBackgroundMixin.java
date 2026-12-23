package dev.octoclient.mixin;

import dev.octoclient.module.render.ClearBackground;
import dev.octoclient.module.settings.ClientSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Screen.class})
abstract class ClearInventoryBackgroundMixin {
   @Inject(
      method = {"extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$clearInventoryBackdrop(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (this instanceof InventoryScreen && ClearBackground.clearsInventory()
         || this instanceof JoinMultiplayerScreen && ClientSettings.clearMultiplayerBackground()) {
         ci.cancel();
      }
   }
}
