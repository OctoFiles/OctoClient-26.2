package dev.octoclient.mixin;

import dev.octoclient.module.utility.ResourcepackOrganizer;
import net.minecraft.client.gui.screens.packs.PackSelectionModel.EntryBase;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntryBase.class})
abstract class ResourcepackPreviewMixin {
   @Inject(
      method = {"getIconTexture"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$hidePackIcon(CallbackInfoReturnable<Identifier> cir) {
      if (!ResourcepackOrganizer.packPreviewsEnabled()) {
         cir.setReturnValue(Identifier.fromNamespaceAndPath("minecraft", "textures/misc/unknown_pack.png"));
      }
   }

   @Inject(
      method = {"getDescription"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$hidePackDescription(CallbackInfoReturnable<Component> cir) {
      if (!ResourcepackOrganizer.packPreviewsEnabled()) {
         cir.setReturnValue(Component.empty());
      }
   }
}
