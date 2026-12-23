package dev.octoclient.mixin;

import dev.octoclient.menu.MenuPage;
import dev.octoclient.menu.ModsMenuState;
import dev.octoclient.menu.ModuleSettingsAccordion;
import dev.octoclient.menu.MenuStatePersistence;
import dev.octoclient.menu.OctoMenuScreen;
import dev.octoclient.menu.OctoMenuState;
import dev.octoclient.module.settings.ClientSettings;
import dev.octoclient.util.ClientSounds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(OctoMenuScreen.class)
public abstract class OctoMenuBackgroundMixin {
   @Inject(method = "getBlurBackground", at = @At("HEAD"), cancellable = true)
   private void octoclient$applyBlurStrength(CallbackInfoReturnable<Boolean> cir) {
      cir.setReturnValue(ClientSettings.blurStrength() > 0.0F);
   }

   @Inject(method = "getDimBackground", at = @At("HEAD"), cancellable = true)
   private void octoclient$disableFullScreenDim(CallbackInfoReturnable<Boolean> cir) {
      cir.setReturnValue(false);
   }

   @Inject(method = "onClosed", at = @At("HEAD"))
   private void octoclient$resetMenuStateWhenDisabled(CallbackInfo ci) {
      ModuleSettingsAccordion.onMenuClosed();
      if (!ClientSettings.rememberMenuState()) {
         MenuStatePersistence.reset();
         OctoMenuState.closeModuleSettings();
         OctoMenuState.INSTANCE.setPage(MenuPage.Mods.INSTANCE);
         ModsMenuState.INSTANCE.setCategory("All");
         ModsMenuState.INSTANCE.setQuery("");
      }
   }

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
   private void octoclient$accordionClick(
      net.minecraft.client.input.MouseButtonEvent event,
      boolean doubleClick,
      CallbackInfoReturnable<Boolean> cir
   ) {
      if (ModuleSettingsAccordion.mouseClicked(event.x(), event.y(), event.button())) {
         if (event.button() == 0) {
            ClientSounds.click();
         }

         cir.setReturnValue(true);
      }
   }

   @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
   private void octoclient$accordionKey(net.minecraft.client.input.KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
      if (ModuleSettingsAccordion.keyPressed(event)) {
         cir.setReturnValue(true);
      }
   }
}
