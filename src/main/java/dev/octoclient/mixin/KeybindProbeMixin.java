package dev.octoclient.mixin;

import dev.octoclient.util.ProbeStrings;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.KeybindContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keybind components ({@code {"keybind": "..."}}) for bundled client mods resolve to the raw
 * key name, so keybind probes of server sign checks look unknown, like on a vanilla client.
 */
@Mixin(KeybindContents.class)
public abstract class KeybindProbeMixin {
   @Inject(
      method = {"getNestedComponent"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$blockKeybindProbe(CallbackInfoReturnable<Component> cir) {
      String name = ((KeybindContents)(Object)this).getName();
      if (ProbeStrings.blocked(name)) {
         cir.setReturnValue(Component.literal(name));
      }
   }
}
