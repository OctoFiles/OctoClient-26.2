package dev.octoclient.mixin;

import dev.octoclient.ui.MainScreenBackgrounds;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the custom menu picture on the "loading world" screen shown while joining a server. */
@Mixin({LevelLoadingScreen.class})
public abstract class LevelLoadingBackgroundMixin {
   @Inject(
      method = {"extractBackground"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$customLevelLoadingBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
      Screen self = (Screen)(Object)this;
      if (MainScreenBackgrounds.draw(gfx, self)) {
         ci.cancel();
      }
   }
}
