package dev.octoclient.mixin;

import dev.octoclient.menu.ModuleSettingsAccordion;
import dev.octoclient.menu.OctoMenuScreen;
import net.minecraft.client.input.CharacterEvent;
import org.polyfrost.compose.minecraft.screen.ComposeScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ComposeScreen.class)
public abstract class ModuleSettingsInputMixin {
   @Inject(method = {"charTyped"}, at = {@At("HEAD")}, cancellable = true)
   private void octoclient$accordionTextInput(CharacterEvent event, CallbackInfoReturnable<Boolean> cir) {
      if ((Object)this instanceof OctoMenuScreen && ModuleSettingsAccordion.charTyped(event)) {
         cir.setReturnValue(true);
      }
   }
}
