package dev.octoclient.util;

/**
 * Frame-rate counter measured from HUD render calls.
 *
 * <p>The averaging window is configurable (Client Settings → FPS Averaging). It
 * is pushed in once per tick, so the per-frame path stays a handful of
 * arithmetic operations and no lookups.
 */
public final class FpsCounter {
    private static final FpsCounter INSTANCE = new FpsCounter();
    private static final long NANOS_PER_MS = 1_000_000L;

    private long windowStart = System.nanoTime();
    private long windowNanos = 500L * NANOS_PER_MS;
    private int frames;
    private int fps;

    private FpsCounter() {
    }

    public static FpsCounter get() {
        return INSTANCE;
    }

    /** Averaging window in milliseconds: 250 follows the frame rate closely, 1000 is calm. */
    public void setWindowMillis(int millis) {
        windowNanos = Math.max(50, millis) * NANOS_PER_MS;
    }

    public void onFrame() {
        frames++;
        long now = System.nanoTime();
        long elapsed = now - windowStart;
        if (elapsed >= windowNanos) {
            fps = (int) Math.round(frames * 1.0e9 / elapsed);
            frames = 0;
            windowStart = now;
        }
    }

    public int getFps() {
        return fps;
    }
}
