package dev.beli.skylyrics.render;

import dev.beli.skylyrics.config.SkyLyricsConfig;
import org.jetbrains.annotations.Nullable;

public final class ViewLock {
   @Nullable
   private static float[] held;
   private static boolean joining;

   private ViewLock() {
   }

   public static boolean applies(SkyLyricsConfig cfg) {
      return cfg.viewLock && pinnable(cfg);
   }

   private static boolean pinnable(SkyLyricsConfig cfg) {
      return cfg.layout == SkyLyricsConfig.Layout.WORLD || cfg.placement == SkyLyricsConfig.Placement.SKY;
   }

   @Nullable
   static float[] step(@Nullable float[] held, boolean locked, float camYaw, float camPitch) {
      if (!locked) {
         return null;
      } else if (held != null) {
         return held;
      } else {
         return Float.isFinite(camYaw) && Float.isFinite(camPitch) ? new float[]{camYaw, camPitch} : null;
      }
   }

   static float[] target(@Nullable float[] held, SkyLyricsConfig.Direction direction, float camYaw, float height) {
      return held != null ? new float[]{held[0], held[1]} : new float[]{direction == SkyLyricsConfig.Direction.FOLLOW ? camYaw : direction.yaw, -height};
   }

   @Nullable
   public static float[] update(SkyLyricsConfig cfg, float camYaw, float camPitch) {
      held = step(held, applies(cfg), camYaw, camPitch);
      return held;
   }

   public static void release() {
      held = null;
   }

   static boolean joining() {
      return joining;
   }

   public static void joined() {
      release();
      joining = true;
   }

   public static void tick(boolean screenOpen) {
      if (joining && !screenOpen) {
         joining = false;
         release();
      }
   }

   public static String press(SkyLyricsConfig cfg) {
      if (!pinnable(cfg)) {
         return "skylyrics.lock.sky_only";
      } else {
         cfg.viewLock = !cfg.viewLock;
         release();
         if (cfg.viewLock) {
            return "skylyrics.lock.on";
         } else {
            return cfg.direction == SkyLyricsConfig.Direction.FOLLOW ? "skylyrics.lock.off" : "skylyrics.lock.unlocked";
         }
      }
   }
}
