package dev.octoclient.mixin;

import dev.octoclient.util.ProbeStrings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stops server probes that read client mod language keys (for example a fake sign with
 * "key.meteor-client.open-gui"). Vanilla has no such key and sends the key back unchanged,
 * so this filter does the same for bundled client mod keys.
 */
@Mixin(targets = {"net.minecraft.locale.Language$1"})
public abstract class LanguageProbeMixin {
   @Inject(
      method = {"getOrDefault(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$hideModStrings(String key, String fallback, CallbackInfoReturnable<String> cir) {
      if (ProbeStrings.blocked(key)) {
         cir.setReturnValue(key);
      }
   }

   @Inject(
      method = {"has(Ljava/lang/String;)Z"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$hideModKeys(String key, CallbackInfoReturnable<Boolean> cir) {
      if (ProbeStrings.blocked(key)) {
         cir.setReturnValue(false);
      }
   }
}
