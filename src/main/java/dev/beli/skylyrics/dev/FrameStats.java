package dev.beli.skylyrics.dev;

import java.util.Arrays;
import java.util.Locale;

final class FrameStats {
   static final int MAX_SECONDS = 600;
   private long[] nanos = new long[1024];
   private int count;

   static FrameStats.Plan parse(String arg) {
      String[] words = arg.strip().split("\\s+");
      if (words.length != 2) {
         throw new IllegalArgumentException("expected: <label> <seconds>");
      } else if (!words[0].matches("[A-Za-z0-9_.-]+")) {
         throw new IllegalArgumentException("bad label " + words[0]);
      } else {
         int seconds;
         try {
            seconds = Integer.parseInt(words[1]);
         } catch (NumberFormatException var4) {
            throw new IllegalArgumentException("seconds must be a whole number", var4);
         }

         if (seconds >= 1 && seconds <= 600) {
            return new FrameStats.Plan(words[0], seconds);
         } else {
            throw new IllegalArgumentException("seconds must be 1 to 600");
         }
      }
   }

   void add(long frameNanos) {
      if (this.count == this.nanos.length) {
         this.nanos = Arrays.copyOf(this.nanos, this.count * 2);
      }

      this.nanos[this.count++] = frameNanos;
   }

   int count() {
      return this.count;
   }

   double averageMs() {
      if (this.count == 0) {
         return 0.0;
      } else {
         long sum = 0L;

         for (int i = 0; i < this.count; i++) {
            sum += this.nanos[i];
         }

         return (double)sum / (double)this.count / 1000000.0;
      }
   }

   double percentile95Ms() {
      if (this.count == 0) {
         return 0.0;
      } else {
         long[] sorted = Arrays.copyOf(this.nanos, this.count);
         Arrays.sort(sorted);
         int rank = (int)Math.ceil(0.95 * (double)this.count);
         return (double)sorted[rank - 1] / 1000000.0;
      }
   }

   double maxMs() {
      long max = 0L;

      for (int i = 0; i < this.count; i++) {
         max = Math.max(max, this.nanos[i]);
      }

      return (double)max / 1000000.0;
   }

   String line(String label) {
      return String.format(
         Locale.ROOT, "FRAMES label=%s frames=%d avg_ms=%.2f p95_ms=%.2f max_ms=%.2f", label, this.count, this.averageMs(), this.percentile95Ms(), this.maxMs()
      );
   }

   static String memoryLine(String label, long usedBytes, long maxBytes, int modThreads, int threads) {
      if (!label.matches("[A-Za-z0-9_.-]+")) {
         throw new IllegalArgumentException("bad label " + label);
      } else {
         return String.format(
            Locale.ROOT,
            "MEMORY label=%s used_mb=%d max_mb=%d mod_threads=%d threads=%d",
            label,
            usedBytes / 1048576L,
            maxBytes / 1048576L,
            modThreads,
            threads
         );
      }
   }

   static record Plan(String label, int seconds) {
   }
}
