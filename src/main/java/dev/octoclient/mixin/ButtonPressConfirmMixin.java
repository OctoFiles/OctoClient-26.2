package dev.octoclient.mixin;

import dev.octoclient.module.utility.ConfirmDisconnect;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.InputWithModifiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Button.class})
public abstract class ButtonPressConfirmMixin {
   @Inject(
      method = {"onPress"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$confirmDisconnect(InputWithModifiers input, CallbackInfo ci) {
      if (ConfirmDisconnect.blockPress((Button)this)) {
         ci.cancel();
      }
   }
}
