package dev.beli.skylyrics.media;

import dev.beli.skylyrics.Tr;

public final class DemoSource implements MediaSource {
   public static final String PLAYER = "demo";
   public static final Track TRACK = new Track("Neon Skyline", "SkyLyrics Demo", "Built-in demo", 78000L, "", "demo");
   public static final String LYRICS = "[00:02.00]Lights come on above the trees\n[00:06.00]Every block is glowing softly\n[00:10.00]Hold the beat and follow me\n[00:14.00]Up where the clouds are slowly drifting\n[00:18.50]\n[00:20.00]Neon skyline, can you hear it\n[00:24.00]Every word is written in the stars\n[00:28.00]Neon skyline, keep it spinning\n[00:32.00]Sing it back to me from where you are\n[00:36.50]\n[00:39.00]Torches flicker down below\n[00:43.00]Rivers carry all the echoes\n[00:47.00]Build it up and let it go\n[00:51.00]Paint the night in purple shadows\n[00:55.50]\n[00:57.00]Neon skyline, can you hear it\n[01:01.00]Every word is written in the stars\n[01:05.00]Neon skyline, keep it spinning\n[01:09.00]Sing it back to me from where you are\n[01:14.00]\n";
   private static volatile Track playing = TRACK;
   private long startNanos = System.nanoTime();
   private long pausedAtMs = -1L;

   public static void renameForTest(String title, String artist) {
      playing = title.isBlank() && artist.isBlank() ? TRACK : new Track(title, artist, TRACK.album(), playing.lengthMs(), TRACK.artUrl(), "demo");
   }

   public static void lengthForTest(long lengthMs) {
      Track p = playing;
      playing = new Track(p.title(), p.artist(), p.album(), Math.max(0L, lengthMs), p.artUrl(), "demo");
   }

   public static void coverForTest(String artUrl) {
      Track p = playing;
      playing = new Track(p.title(), p.artist(), p.album(), p.lengthMs(), artUrl, "demo");
   }

   private long positionMs() {
      long pos = this.pausedAtMs >= 0L ? this.pausedAtMs : (System.nanoTime() - this.startNanos) / 1000000L;
      return pos % TRACK.lengthMs();
   }

   public synchronized void restart() {
      this.startNanos = System.nanoTime();
      this.pausedAtMs = -1L;
   }

   @Override
   public synchronized Snapshot poll() {
      return new Snapshot(playing, this.positionMs(), this.pausedAtMs < 0L, System.nanoTime());
   }

   @Override
   public synchronized void playPause() {
      if (this.pausedAtMs >= 0L) {
         this.startNanos = System.nanoTime() - this.pausedAtMs * 1000000L;
         this.pausedAtMs = -1L;
      } else {
         this.pausedAtMs = this.positionMs();
      }
   }

   @Override
   public synchronized void next() {
      this.seek(0L);
   }

   @Override
   public synchronized void previous() {
      this.seek(0L);
   }

   @Override
   public synchronized void seek(long positionMs) {
      if (this.pausedAtMs >= 0L) {
         this.pausedAtMs = positionMs;
      } else {
         this.startNanos = System.nanoTime() - positionMs * 1000000L;
      }
   }

   @Override
   public String displayName() {
      return Tr.t("Demo");
   }
}
