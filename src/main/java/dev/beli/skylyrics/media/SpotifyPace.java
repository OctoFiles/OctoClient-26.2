package dev.beli.skylyrics.media;

import org.jspecify.annotations.Nullable;

public final class SpotifyPace {
   static final long RETRY_DEFAULT_S = 10L;
   static final long RETRY_MAX_S = 300L;
   static final long BACKOFF_FIRST_NS = 4000000000L;
   static final long BACKOFF_MAX_NS = 30000000000L;
   static final long FORBIDDEN_NS = 60000000000L;
   static final long PLAYING_NS = 1000000000L;
   static final long IDLE_NS = 4000000000L;
   static final long QUIET_NS = 15000000000L;

   private SpotifyPace() {
   }

   public static boolean looking(boolean lyricsOn, boolean songScreenOpen) {
      return lyricsOn || songScreenOpen;
   }

   static long intervalNs(boolean playing, boolean looking) {
      return !looking ? 15000000000L : (playing ? 1000000000L : 4000000000L);
   }

   static long backoffNs(int failures) {
      long ns = 4000000000L;

      for (int i = 1; i < failures && ns < 30000000000L; i++) {
         ns *= 2L;
      }

      return Math.min(ns, 30000000000L);
   }

   static long failureDelayNs(int status, int failures) {
      return status != 403 && status != 401 ? backoffNs(failures) : 60000000000L;
   }

   static long retryAfterNs(@Nullable String header) {
      long seconds = 10L;
      if (header != null) {
         try {
            seconds = Long.parseLong(header.strip());
         } catch (NumberFormatException var4) {
            seconds = 10L;
         }
      }

      return Math.max(1L, Math.min(seconds, 300L)) * 1000000000L;
   }
}
