package dev.beli.skylyrics.render;

final class SeekWatch {
   private long time = Long.MIN_VALUE;
   private long timeNanos;
   private long used;

   void reset() {
      this.time = Long.MIN_VALUE;
   }

   boolean step(long positionMs, long seekRequestedNanos, long nowNanos) {
      boolean asked = seekRequestedNanos != this.used && LyricsRenderer.seekRecent(seekRequestedNanos, nowNanos);
      boolean rewind = LyricsRenderer.jumpedBack(this.time, positionMs, asked);
      if (rewind) {
         this.used = seekRequestedNanos;
      } else if (asked && this.time != Long.MIN_VALUE) {
         long elapsedMs = (nowNanos - this.timeNanos) / 1000000L;
         if (positionMs - this.time - elapsedMs > 400L) {
            this.used = seekRequestedNanos;
         }
      }

      this.time = positionMs;
      this.timeNanos = nowNanos;
      return rewind;
   }
}
