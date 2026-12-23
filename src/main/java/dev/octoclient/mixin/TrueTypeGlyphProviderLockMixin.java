package dev.octoclient.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import com.mojang.blaze3d.font.UnbakedGlyph;
import net.minecraft.client.gui.font.providers.FreeTypeUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({TrueTypeGlyphProvider.class})
public class TrueTypeGlyphProviderLockMixin {
   @Unique
   private static boolean octoclient$loggedLock;

   @WrapMethod(
      method = {"getGlyph"}
   )
   private UnbakedGlyph octoclient$lockedGetGlyph(int codepoint, Operation<UnbakedGlyph> original) {
      synchronized (FreeTypeUtil.LIBRARY_LOCK) {
         if (!octoclient$loggedLock) {
            octoclient$loggedLock = true;
            System.out.println("[OctoClient] FreeType glyph loads are serialized");
         }

         return (UnbakedGlyph)original.call(new Object[]{codepoint});
      }
   }

   @WrapMethod(
      method = {"close"}
   )
   private void octoclient$lockedClose(Operation<Void> original) {
      synchronized (FreeTypeUtil.LIBRARY_LOCK) {
         original.call(new Object[0]);
      }
   }
}
