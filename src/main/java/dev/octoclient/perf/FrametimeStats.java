package dev.octoclient.perf;

import java.util.Arrays;
import java.util.Locale;

public final class FrametimeStats {
   public static final double STUTTER_THRESHOLD_MS = 50.0;
   private static final double NANOS_PER_MS = 1000000.0;
   public final int frames;
   public final int droppedSamples;
   public final double meanMs;
   public final double medianMs;
   public final double p99Ms;
   public final double p999Ms;
   public final double minMs;
   public final double maxMs;
   public final double stddevMs;
   public final int stutters;
   public final double avgFps;
   public final double low1Fps;
   public final double low01Fps;
   public final double worstFps;

   private FrametimeStats(
      int frames, int droppedSamples, double meanMs, double medianMs, double p99Ms, double p999Ms, double minMs, double maxMs, double stddevMs, int stutters
   ) {
      this.frames = frames;
      this.droppedSamples = droppedSamples;
      this.meanMs = meanMs;
      this.medianMs = medianMs;
      this.p99Ms = p99Ms;
      this.p999Ms = p999Ms;
      this.minMs = minMs;
      this.maxMs = maxMs;
      this.stddevMs = stddevMs;
      this.stutters = stutters;
      this.avgFps = meanMs > 0.0 ? 1000.0 / meanMs : 0.0;
      this.low1Fps = p99Ms > 0.0 ? 1000.0 / p99Ms : 0.0;
      this.low01Fps = p999Ms > 0.0 ? 1000.0 / p999Ms : 0.0;
      this.worstFps = maxMs > 0.0 ? 1000.0 / maxMs : 0.0;
   }

   public static FrametimeStats of(long[] samples, int count, int droppedSamples) {
      if (count <= 0) {
         return new FrametimeStats(0, droppedSamples, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0);
      } else {
         long[] sorted = Arrays.copyOf(samples, count);
         Arrays.sort(sorted);
         long stutterNanos = 50000000L;
         double sum = 0.0;
         int stutters = 0;

         for (long value : sorted) {
            sum += (double)value;
            if (value > stutterNanos) {
               stutters++;
            }
         }

         double meanNanos = sum / (double)count;
         double variance = 0.0;

         for (long valuex : sorted) {
            double delta = (double)valuex - meanNanos;
            variance += delta * delta;
         }

         variance /= (double)count;
         return new FrametimeStats(
            count,
            droppedSamples,
            meanNanos / 1000000.0,
            (double)percentile(sorted, 0.5) / 1000000.0,
            (double)percentile(sorted, 0.99) / 1000000.0,
            (double)percentile(sorted, 0.999) / 1000000.0,
            (double)sorted[0] / 1000000.0,
            (double)sorted[count - 1] / 1000000.0,
            Math.sqrt(variance) / 1000000.0,
            stutters
         );
      }
   }

   private static long percentile(long[] sorted, double fraction) {
      int index = (int)Math.ceil(fraction * (double)sorted.length) - 1;
      if (index < 0) {
         index = 0;
      } else if (index >= sorted.length) {
         index = sorted.length - 1;
      }

      return sorted[index];
   }

   public String[] lines() {
      return new String[]{
         String.format(Locale.ROOT, "frames: %d recorded, %d dropped", this.frames, this.droppedSamples),
         String.format(Locale.ROOT, "average: %.2f fps (%.3f ms/frame)", this.avgFps, this.meanMs),
         String.format(Locale.ROOT, "median frametime: %.3f ms", this.medianMs),
         String.format(Locale.ROOT, "1%% low: %.2f fps (p99 frametime %.3f ms)", this.low1Fps, this.p99Ms),
         String.format(Locale.ROOT, "0.1%% low: %.2f fps (p99.9 frametime %.3f ms)", this.low01Fps, this.p999Ms),
         String.format(Locale.ROOT, "min/max frametime: %.3f / %.3f ms (worst %.2f fps)", this.minMs, this.maxMs, this.worstFps),
         String.format(Locale.ROOT, "stddev: %.3f ms", this.stddevMs),
         String.format(Locale.ROOT, "stutters > %.0f ms: %d", 50.0, this.stutters)
      };
   }
}
