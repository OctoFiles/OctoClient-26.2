package dev.beli.skylyrics.util;

import net.minecraft.client.Minecraft;

public final class GlyphMode {
   private GlyphMode() {
   }

   public static int current() {
      Minecraft mc = Minecraft.getInstance();
      return mc != null && mc.options != null ? (mc.options.forceUnicodeFont().get() ? 1 : 0) | (mc.options.japaneseGlyphVariants().get() ? 2 : 0) : 0;
   }
}
