package dev.octoclient.mixin;

import dev.octoclient.ui.OctoSettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds a button for the plain Java settings screen to the pause menu. */
@Mixin({PauseScreen.class})
public abstract class PauseSettingsButtonMixin {
   @Inject(
      method = {"init"},
      at = {@At("TAIL")}
   )
   private void octoclient$addSettingsButton(CallbackInfo ci) {
      // Settings now live only in the RightShift menu; no separate settings button on the pause screen.
   }
}
