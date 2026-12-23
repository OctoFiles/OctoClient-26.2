package dev.octoclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps the OctoClient RShift keybind bound. OneConfig unbinds new Minecraft
 * keybinds that use its own key (Right Shift) on first start; the OctoClient
 * keybind owns that key now and OneConfig's open action is already suppressed.
 */
@Mixin(targets = {"org.polyfrost.oneconfig.internal.ui.keybind.KeybindConflicts"})
public abstract class OneConfigKeybindConflictsMixin {
   @Inject(method = {"unbindMinecraftKeybinds"}, at = {@At("HEAD")}, cancellable = true)
   private static void octoclient$keepRShiftKeybind(CallbackInfo ci) {
      ci.cancel();
   }
}
