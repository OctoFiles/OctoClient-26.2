package dev.octoclient.mixin;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.font.GlyphBitmap;
import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.SamplerCache;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import java.nio.ByteBuffer;
import java.util.function.Supplier;
import net.minecraft.client.gui.font.FontTexture;
import net.minecraft.client.gui.font.GlyphRenderTypes;
import net.minecraft.client.gui.font.glyphs.BakedSheetGlyph;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({FontTexture.class})
public class FontTextureMixin {
   private static final Logger LOGGER = LoggerFactory.getLogger("octoclient-font");
   @Unique
   private static final int OCTOCLIENT_SHEET_SIZE = 256;
   @Unique
   private static final int OCTOCLIENT_MIP_LEVELS = 9;
   @Unique
   private static final ThreadLocal<String> OCTOCLIENT_SHEET = ThreadLocal.withInitial(() -> null);
   @Unique
   private boolean octoclient$ownSheet;

   @Inject(
      method = {"<init>"},
      at = {@At("HEAD")}
   )
   private static void octoclient$markOwnSheet(Supplier<String> name, GlyphRenderTypes renderTypes, boolean colored, CallbackInfo ci) {
      String sheet = name.get();
      OCTOCLIENT_SHEET.set(sheet != null && sheet.startsWith("octoclient:") ? sheet : null);
   }

   @ModifyArg(
      method = {"<init>"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/systems/GpuDevice;createTexture(Ljava/util/function/Supplier;ILcom/mojang/blaze3d/GpuFormat;IIII)Lcom/mojang/blaze3d/textures/GpuTexture;"
      )},
      index = 6
   )
   private int octoclient$allocateMipChain(int mipLevels) {
      return OCTOCLIENT_SHEET.get() == null ? mipLevels : 9;
   }

   @Redirect(
      method = {"<init>"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/mojang/blaze3d/systems/SamplerCache;getRepeat(Lcom/mojang/blaze3d/textures/FilterMode;)Lcom/mojang/blaze3d/textures/GpuSampler;"
      )}
   )
   private GpuSampler octoclient$trilinearOwnSheet(SamplerCache cache, FilterMode mode) {
      String sheet = OCTOCLIENT_SHEET.get();
      if (sheet == null) {
         return cache.getRepeat(mode);
      } else {
         LOGGER.info("[OctoClient] Glyph sheet '{}' uses LINEAR filtering with {} mip levels", sheet, 9);
         return cache.getSampler(AddressMode.REPEAT, AddressMode.REPEAT, FilterMode.LINEAR, FilterMode.LINEAR, true);
      }
   }

   @Inject(
      method = {"<init>"},
      at = {@At("RETURN")}
   )
   private void octoclient$rememberOwnSheet(CallbackInfo ci) {
      this.octoclient$ownSheet = OCTOCLIENT_SHEET.get() != null;
      if (this.octoclient$ownSheet && RenderSystem.isOnRenderThread()) {
         this.octoclient$generateMipmaps();
      }
   }

   @Inject(
      method = {"add"},
      at = {@At("RETURN")}
   )
   private void octoclient$regenerateMipmaps(GlyphInfo info, GlyphBitmap bitmap, CallbackInfoReturnable<BakedSheetGlyph> cir) {
      if (this.octoclient$ownSheet && RenderSystem.isOnRenderThread()) {
         this.octoclient$generateMipmaps();
      }
   }

   @Unique
   private void octoclient$zeroSheet() {
      GlTexture glTexture = this.octoclient$glTexture();
      if (glTexture != null) {
         boolean colored = glTexture.getFormat() == GpuFormat.RGBA8_UNORM;
         ByteBuffer clear = ByteBuffer.allocateDirect(65536 * (colored ? 4 : 1));
         int previous = GL11.glGetInteger(32873);
         GlStateManager._bindTexture(glTexture.glId());

         try {
            GL11.glTexSubImage2D(3553, 0, 0, 0, 256, 256, colored ? 6408 : 6403, 5121, clear);
         } finally {
            GlStateManager._bindTexture(previous);
         }
      }
   }

   @Unique
   private void octoclient$generateMipmaps() {
      GlTexture glTexture = this.octoclient$glTexture();
      if (glTexture != null) {
         int previous = GL11.glGetInteger(32873);
         GlStateManager._bindTexture(glTexture.glId());

         try {
            GL30.glGenerateMipmap(3553);
         } finally {
            GlStateManager._bindTexture(previous);
         }
      }
   }

   @Unique
   private GlTexture octoclient$glTexture() {
      Object self = this;
      return self instanceof FontTexture fontTexture && fontTexture.getTexture() instanceof GlTexture glTexture ? glTexture : null;
   }
}
