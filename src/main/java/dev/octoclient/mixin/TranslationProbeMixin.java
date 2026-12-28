package dev.octoclient.mixin;

import com.google.common.collect.ImmutableList;
import dev.octoclient.util.ProbeStrings;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sign editor and chat components with translatable content resolve their text on the client
 * before the text goes back to the server. Keys of bundled client mods stay unresolved here,
 * exactly like a vanilla client that does not know them.
 */
@Mixin(TranslatableContents.class)
public abstract class TranslationProbeMixin {
   @Shadow
   private Language decomposedWith;
   @Shadow
   private java.util.List<FormattedText> decomposedParts;

   @Inject(
      method = {"decompose"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$blockTranslationProbe(CallbackInfo ci) {
      String key = ((TranslatableContents)(Object)this).getKey();
      if (ProbeStrings.blocked(key)) {
         this.decomposedWith = Language.getInstance();
         this.decomposedParts = ImmutableList.of(FormattedText.of(key));
         ci.cancel();
      }
   }
}
