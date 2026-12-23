package dev.beli.skylyrics.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.textures.GpuTexture;
import dev.beli.skylyrics.render.RgbaGlyph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(
   targets = {"com.mojang.blaze3d.font.TrueTypeGlyphProvider$Glyph$1"}
)
abstract class TrueTypeGlyphMixin implements RgbaGlyph {
   @Unique
   private static final String WRITE = "Lcom/mojang/blaze3d/systems/CommandEncoder;writeToTexture(Lcom/mojang/blaze3d/textures/GpuTexture;Lcom/mojang/blaze3d/platform/NativeImage;IIII)V";
   @Unique
   private boolean skylyrics$picture;
   @Unique
   private NativeImage skylyrics$uploading;

   @Override
   public void skylyrics$asPicture() {
      this.skylyrics$picture = true;
   }

   @ModifyReturnValue(
      method = {"isColored"},
      at = {@At("RETURN")}
   )
   private boolean skylyrics$colored(boolean colored) {
      return this.skylyrics$picture || colored;
   }

   @ModifyArg(
      method = {"upload"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/systems/CommandEncoder;writeToTexture(Lcom/mojang/blaze3d/textures/GpuTexture;Lcom/mojang/blaze3d/platform/NativeImage;IIII)V"
      )},
      index = 1
   )
   private NativeImage skylyrics$toPicture(NativeImage mask) {
      if (!this.skylyrics$picture) {
         return mask;
      } else {
         int width = mask.getWidth();
         int height = mask.getHeight();
         NativeImage picture = new NativeImage(Format.RGBA, width, height, false);
         this.skylyrics$uploading = picture;

         for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
               picture.setPixel(x, y, (mask.getLuminanceOrAlpha(x, y) & 255) * 16843009);
            }
         }

         return picture;
      }
   }

   @WrapMethod(
      method = {"upload"}
   )
   private void skylyrics$freePicture(int x, int y, GpuTexture texture, Operation<Void> original) {
      try {
         original.call(new Object[]{x, y, texture});
      } finally {
         if (this.skylyrics$uploading != null) {
            this.skylyrics$uploading.close();
            this.skylyrics$uploading = null;
         }
      }
   }
}
