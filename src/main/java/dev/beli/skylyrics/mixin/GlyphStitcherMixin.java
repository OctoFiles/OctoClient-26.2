package dev.beli.skylyrics.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.font.GlyphBitmap;
import com.mojang.blaze3d.font.GlyphInfo;
import dev.beli.skylyrics.render.SmoothPages;
import net.minecraft.client.gui.font.GlyphStitcher;
import net.minecraft.client.gui.font.glyphs.BakedSheetGlyph;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin({GlyphStitcher.class})
abstract class GlyphStitcherMixin {
   @Shadow
   @Final
   private Identifier texturePrefix;

   @WrapMethod(
      method = {"stitch"}
   )
   private BakedSheetGlyph skylyrics$pagesByKind(GlyphInfo info, GlyphBitmap bitmap, Operation<BakedSheetGlyph> original) {
      boolean before = SmoothPages.begin(this.texturePrefix.getNamespace(), bitmap);

      BakedSheetGlyph var5;
      try {
         var5 = (BakedSheetGlyph)original.call(new Object[]{info, bitmap});
      } finally {
         SmoothPages.end(before);
      }

      return var5;
   }
}
