package dev.octoclient.perf;

import java.util.Arrays;
import java.util.Locale;

/**
 * Immutable statistics of one frametime recording.
 *
 * <p>Every frame time is the wall-clock distance between two consecutive HUD
 * frames. "1% low" and "0.1% low" are the frame rates of the 99th and 99.9th
 * frametime percentile (nearest-rank), which is the same definition the usual
 * benchmark tools report.</p>
 */
public final class FrametimeStats {
    /** A frame longer than this is counted as one stutter (below 20 fps). */
    public static final double STUTTER_THRESHOLD_MS = 50.0;

    private static final double NANOS_PER_MS = 1_000_000.0;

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

    private FrametimeStats(int frames, int droppedSamples, double meanMs, double medianMs,
                           double p99Ms, double p999Ms, double minMs, double maxMs,
                           double stddevMs, int stutters) {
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
        this.avgFps = meanMs > 0 ? 1000.0 / meanMs : 0.0;
        this.low1Fps = p99Ms > 0 ? 1000.0 / p99Ms : 0.0;
        this.low01Fps = p999Ms > 0 ? 1000.0 / p999Ms : 0.0;
        this.worstFps = maxMs > 0 ? 1000.0 / maxMs : 0.0;
    }

    /** Builds the statistics from the first {@code count} entries of {@code samples}. */
    public static FrametimeStats of(long[] samples, int count, int droppedSamples) {
        if (count <= 0) {
            return new FrametimeStats(0, droppedSamples, 0, 0, 0, 0, 0, 0, 0, 0);
        }
        // Copy once: the recorder keeps filling its buffer for the next run.
        long[] sorted = Arrays.copyOf(samples, count);
        Arrays.sort(sorted);

        long stutterNanos = (long) (STUTTER_THRESHOLD_MS * NANOS_PER_MS);
        double sum = 0;
        int stutters = 0;
        for (long value : sorted) {
            sum += value;
            if (value > stutterNanos) {
                stutters++;
            }
        }
        double meanNanos = sum / count;

        double variance = 0;
        for (long value : sorted) {
            double delta = value - meanNanos;
            variance += delta * delta;
        }
        variance /= count;

        return new FrametimeStats(count, droppedSamples,
                meanNanos / NANOS_PER_MS,
                percentile(sorted, 0.50) / NANOS_PER_MS,
                percentile(sorted, 0.99) / NANOS_PER_MS,
                percentile(sorted, 0.999) / NANOS_PER_MS,
                sorted[0] / NANOS_PER_MS,
                sorted[count - 1] / NANOS_PER_MS,
                Math.sqrt(variance) / NANOS_PER_MS,
                stutters);
    }

    /** Nearest-rank percentile of an ascending array; never allocates. */
    private static long percentile(long[] sorted, double fraction) {
        int index = (int) Math.ceil(fraction * sorted.length) - 1;
        if (index < 0) {
            index = 0;
        } else if (index >= sorted.length) {
            index = sorted.length - 1;
        }
        return sorted[index];
    }

    /** One line per statistic, for chat and the run summary file. */
    public String[] lines() {
        return new String[]{
                String.format(Locale.ROOT, "frames: %d recorded, %d dropped", frames, droppedSamples),
                String.format(Locale.ROOT, "average: %.2f fps (%.3f ms/frame)", avgFps, meanMs),
                String.format(Locale.ROOT, "median frametime: %.3f ms", medianMs),
                String.format(Locale.ROOT, "1%% low: %.2f fps (p99 frametime %.3f ms)", low1Fps, p99Ms),
                String.format(Locale.ROOT, "0.1%% low: %.2f fps (p99.9 frametime %.3f ms)", low01Fps, p999Ms),
                String.format(Locale.ROOT, "min/max frametime: %.3f / %.3f ms (worst %.2f fps)",
                        minMs, maxMs, worstFps),
                String.format(Locale.ROOT, "stddev: %.3f ms", stddevMs),
                String.format(Locale.ROOT, "stutters > %.0f ms: %d", STUTTER_THRESHOLD_MS, stutters)
        };
    }
}
