package dev.octoclient.mixin;

import java.util.List;
import java.util.Locale;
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
   private static final List<String> BLOCKED_PARTS = List.of(
      "meteor-client",
      "meteorclient",
      "meteor-rejects",
      "anticope",
      "glazed",
      "purxiy",
      "joru",
      "baritone",
      "wurst.",
      "key.wurst",
      "liquidbounce",
      "thunderhack"
   );
   private static final List<String> ALLOWED_KEYS = List.of(
      "menu.octoclient.cosmetics",
      "octoclient.page.credits",
      "category.octoclient",
      "category.octoclient.free_look"
   );

   private static boolean octoclient$blocked(String key) {
      if (key == null || key.isEmpty()) {
         return false;
      }

      if (ALLOWED_KEYS.contains(key)) {
         return false;
      }

      String lower = key.toLowerCase(Locale.ROOT);
      if (lower.contains("octoclient")) {
         return true;
      }

      for (String part : BLOCKED_PARTS) {
         if (lower.contains(part)) {
            return true;
         }
      }

      return false;
   }

   @Inject(
      method = {"getOrDefault(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$hideModStrings(String key, String fallback, CallbackInfoReturnable<String> cir) {
      if (octoclient$blocked(key)) {
         cir.setReturnValue(key);
      }
   }

   @Inject(
      method = {"has(Ljava/lang/String;)Z"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$hideModKeys(String key, CallbackInfoReturnable<Boolean> cir) {
      if (octoclient$blocked(key)) {
         cir.setReturnValue(false);
      }
   }
}
