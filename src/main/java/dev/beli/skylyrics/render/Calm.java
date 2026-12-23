package dev.beli.skylyrics.render;

import net.minecraft.client.Minecraft;

final class Calm {
   static final long FLASH_GAP_NS = 333333333L;

   private Calm() {
   }

   static boolean hideFlashes() {
      Minecraft mc = Minecraft.getInstance();
      return mc != null && mc.options != null && mc.options.hideLightningFlash().get();
   }

   static float motion() {
      Minecraft mc = Minecraft.getInstance();
      return mc != null && mc.options != null ? motion(mc.options.screenEffectScale().get()) : 1.0F;
   }

   static float motion(double option) {
      return Double.isNaN(option) ? 1.0F : (float)Math.max(0.0, Math.min(1.0, option));
   }

   static float flashSince(boolean hide, float since) {
      return hide ? Float.NaN : since;
   }

   static float flash(boolean hide, float strength) {
      return hide ? 0.0F : strength;
   }

   static float around(float value, float rest, float scale) {
      return rest + (value - rest) * scale;
   }

   static boolean flashDue(long lastStart, long now) {
      return now - lastStart >= 333333333L;
   }
}
