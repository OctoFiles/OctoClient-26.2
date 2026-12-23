package dev.octoclient.mixin;

import dev.octoclient.module.utility.ResourcepackOrganizer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Screen.class})
abstract class ResourcepackTransparentBackgroundMixin {
   @Inject(
      method = {"extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$transparentPackScreen(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (this instanceof PackSelectionScreen && ResourcepackOrganizer.transparentBackgroundEnabled()) {
         ci.cancel();
      }
   }
}
