package dev.beli.skylyrics.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import dev.beli.skylyrics.render.SmoothPages;
import net.minecraft.client.gui.font.FontTexture;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({FontTexture.class})
abstract class FontTextureMixin extends AbstractTexture {
   @Unique
   private boolean skylyrics$smooth;

   @Inject(
      method = {"<init>"},
      at = {@At("TAIL")}
   )
   private void skylyrics$smoothGlyphs(CallbackInfo ci) {
      if (SmoothPages.newPageSmooth()) {
         this.skylyrics$smooth = true;
         this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
      }
   }

   @Inject(
      method = {"add"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void skylyrics$ownKindOnly(CallbackInfoReturnable<?> cir) {
      if (!SmoothPages.takes(this.skylyrics$smooth)) {
         cir.setReturnValue(null);
      }
   }
}
