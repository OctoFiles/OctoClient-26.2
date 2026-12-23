package dev.beli.skylyrics.media;

public record Snapshot(Track track, long positionMs, boolean playing, long readAtNanos, double rate) {
   public static final Snapshot NOTHING = new Snapshot(Track.NONE, 0L, false, 0L);

   public Snapshot(Track track, long positionMs, boolean playing, long readAtNanos) {
      this(track, positionMs, playing, readAtNanos, 1.0);
   }

   public Snapshot(Track track, long positionMs, boolean playing, long readAtNanos, double rate) {
      rate = usableRate(rate);
      this.track = track;
      this.positionMs = positionMs;
      this.playing = playing;
      this.readAtNanos = readAtNanos;
      this.rate = rate;
   }

   static double usableRate(double rate) {
      return rate > 0.0 && !Double.isInfinite(rate) ? rate : 1.0;
   }
}
