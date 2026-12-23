package dev.beli.skylyrics.render;

import dev.beli.skylyrics.config.SkyLyricsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

final class FollowAnchor {
   static final float LAZY_START = 38.0F;
   static final float LAZY_STOP = 4.0F;
   static final float LAZY_SPEED = 2.2F;
   static final float EDGE = 4.0F;

   private FollowAnchor() {
   }

   static boolean lazy(boolean lazyFollow, SkyLyricsConfig.Layout layout, boolean instrumental) {
      return lazyFollow && (layout != SkyLyricsConfig.Layout.WORLD || instrumental);
   }

   static boolean floating(SkyLyricsConfig.Placement placement, SkyLyricsConfig.Layout layout, boolean instrumental) {
      return placement == SkyLyricsConfig.Placement.FLOATING && (layout != SkyLyricsConfig.Layout.WORLD || instrumental);
   }

   static boolean following(boolean was, boolean lazy, float yawGap) {
      return following(was, lazy, yawGap, lazy ? lazyStart(viewTanHalfWide()) : 38.0F);
   }

   static boolean following(boolean was, boolean lazy, float yawGap, float start) {
      if (!lazy) {
         return true;
      } else {
         float gap = Math.abs(Mth.wrapDegrees(yawGap));
         if (gap > start) {
            return true;
         } else {
            return gap < 4.0F ? false : was;
         }
      }
   }

   static float lazyStart(double tanHalfWide) {
      double half = Math.toDegrees(Math.atan(tanHalfWide));
      return !(half > 0.0) ? 38.0F : (float)Math.max(6.0, Math.min(38.0, half - 4.0));
   }

   static double viewTanHalfWide() {
      Minecraft mc = Minecraft.getInstance();
      return mc != null && mc.options != null && mc.getWindow() != null
         ? LyricsRenderer.tanHalfWide((double)mc.options.fov().get().intValue(), mc.getWindow().getWidth(), mc.getWindow().getHeight())
         : LyricsRenderer.tanHalfWide(70.0, 16, 9);
   }

   static float floatingPitch(float camPitch, float height) {
      return camPitch - Math.min(height, 30.0F) * 0.5F;
   }

   static float speed(boolean lazy) {
      return lazy ? 2.2F : Float.POSITIVE_INFINITY;
   }

   static boolean needsInit(float anchorYaw, float anchorPitch) {
      return !Float.isFinite(anchorYaw) || !Float.isFinite(anchorPitch);
   }
}
