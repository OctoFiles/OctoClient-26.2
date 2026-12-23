package dev.beli.skylyrics.mixin;

import dev.beli.skylyrics.render.SmoothPages;
import net.minecraft.client.gui.font.FontTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({FontTexture.class})
abstract class FontPageMixin {
   @Unique
   private static final int SKYLYRICS_PAGE = 1024;
   @Unique
   private int skylyrics$page;

   @Inject(
      method = {"<init>"},
      at = {@At("CTOR_HEAD")}
   )
   private void skylyrics$pickSize(CallbackInfo ci) {
      if (SmoothPages.newPageSmooth()) {
         this.skylyrics$page = 1024;
      }
   }

   @ModifyConstant(
      method = {"<init>"},
      constant = {@Constant(
         intValue = 256
      )}
   )
   private int skylyrics$pageSize(int size) {
      return this.skylyrics$page > 0 ? this.skylyrics$page : size;
   }

   @ModifyConstant(
      method = {"add"},
      constant = {@Constant(
         floatValue = 256.0F
      )}
   )
   private float skylyrics$pageScale(float size) {
      return this.skylyrics$page > 0 ? (float)this.skylyrics$page : size;
   }
}
