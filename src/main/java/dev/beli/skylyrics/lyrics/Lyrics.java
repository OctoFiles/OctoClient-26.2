package dev.beli.skylyrics.lyrics;

import java.util.List;

public final class Lyrics {
   public static final Lyrics NONE = new Lyrics(List.of(), false, false);
   public static final Lyrics INSTRUMENTAL = new Lyrics(List.of(), false, true);
   private final List<LyricLine> lines;
   private final boolean synced;
   private final boolean instrumental;
   private final boolean fromFile;
   static final long STALE_MS = 1500L;
   static final long LAST_MS = 5000L;
   static final long LONGEST_MS = 12000L;
   static final long SLOWEST_MS_PER_CHAR = 220L;
   static final long SLOWEST_EXTRA_MS = 1000L;

   public Lyrics(List<LyricLine> lines, boolean synced, boolean instrumental) {
      this(lines, synced, instrumental, false);
   }

   private Lyrics(List<LyricLine> lines, boolean synced, boolean instrumental, boolean fromFile) {
      this.lines = List.copyOf(lines);
      this.synced = synced;
      this.instrumental = instrumental;
      this.fromFile = fromFile;
   }

   public boolean fromFile() {
      return this.fromFile;
   }

   public Lyrics asFromFile() {
      return new Lyrics(this.lines, this.synced, this.instrumental, true);
   }

   public List<LyricLine> lines() {
      return this.lines;
   }

   public boolean synced() {
      return this.synced;
   }

   public boolean instrumental() {
      return this.instrumental;
   }

   public boolean isEmpty() {
      return this.lines.isEmpty();
   }

   public boolean sameAs(Lyrics other) {
      return this == other
         || this.synced == other.synced && this.instrumental == other.instrumental && this.fromFile == other.fromFile && this.lines.equals(other.lines);
   }

   public int indexAt(long timeMs) {
      int lo = 0;
      int hi = this.lines.size() - 1;
      int found = -1;

      while (lo <= hi) {
         int mid = lo + hi >>> 1;
         if (this.lines.get(mid).timeMs() <= timeMs) {
            found = mid;
            lo = mid + 1;
         } else {
            hi = mid - 1;
         }
      }

      return found;
   }

   public int sungIndexAt(long timeMs) {
      int i = this.indexAt(timeMs);
      LyricLine line = this.get(i);
      return line != null && !line.isBreak() && timeMs <= this.lineEnd(i) + 1500L ? i : -1;
   }

   public LyricLine nextLineAfter(long timeMs) {
      for (int i = this.indexAt(timeMs) + 1; i < this.lines.size(); i++) {
         if (!this.lines.get(i).isBreak()) {
            return this.lines.get(i);
         }
      }

      return null;
   }

   public LyricLine get(int index) {
      return index >= 0 && index < this.lines.size() ? this.lines.get(index) : null;
   }

   public long lineEnd(int index) {
      long start = this.get(index).timeMs();
      return Math.min(this.endOf(index, start + 5000L), start + 12000L);
   }

   public long sungEnd(int index) {
      LyricLine line = this.get(index);
      long start = line.timeMs();
      long slowest = 1000L + 220L * (long)line.text().codePointCount(0, line.text().length());
      return Math.min(this.lineEnd(index), start + slowest);
   }

   public long endOf(int index, long fallback) {
      LyricLine next = this.get(index + 1);
      return next != null ? next.timeMs() : fallback;
   }
}
