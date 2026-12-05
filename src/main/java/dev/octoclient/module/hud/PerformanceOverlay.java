package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.perf.FrametimeStats;
import dev.octoclient.ui.Theme;
import dev.octoclient.util.FpsCounter;
import net.minecraft.client.Minecraft;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.Locale;

/**
 * Optional performance overlay (off by default): frame rate, frametime averages
 * and lows, HUD/tick time and GC activity.
 *
 * <p>Sampled at 4 Hz. The per-frame cost while enabled is one timestamp, one
 * array store and one boolean read; while disabled it is a single static field
 * read in the frame hook, so the overlay never costs anything when it is off.</p>
 *
 * <p>Deliberately absent: GPU frametime and VRAM. Both would need synchronous GL
 * queries or a verified async timer path, and this client does not have one yet;
 * use NVIDIA FrameView/PresentMon for those numbers.</p>
 */
public class PerformanceOverlay extends HudModule {
    /** Frames kept for the percentiles: ~5 s at 200 fps. */
    private static final int WINDOW = 1024;
    private static final long SAMPLE_NANOS = 250_000_000L;

    private static volatile PerformanceOverlay instance;
    private static volatile boolean active;
    private static volatile double hudMillis;
    private static volatile double tickMillis;

    /** Hardware facts are read once, never per frame. */
    private static final String HARDWARE = hardwareLine();

    private final BooleanSetting showHardware = new BooleanSetting("Hardware",
            "Show CPU threads, heap and Java version once per line", false);
    private final BooleanSetting showGc = new BooleanSetting("GC",
            "Show garbage collector pauses", true);

    private final long[] frames = new long[WINDOW];
    private final long[] scratch = new long[WINDOW];
    private int head;
    private int count;
    private long lastFrameNanos;
    private long lastSampleNanos;
    private FrametimeStats stats;
    private long gcCollections;
    private long gcMillis;

    public PerformanceOverlay() {
        super("Performance", "Frametimes, 1%/0.1% lows and GC activity", '%');
        addSetting(showHardware);
        addSetting(showGc);
        this.x = 4;
        this.y = 200;
        instance = this;
    }

    /** True while the overlay is enabled; the frame hooks check this before timing. */
    public static boolean active() {
        return active;
    }

    /** Called once per rendered frame by the frame hook. */
    public static void sampleFrame() {
        if (!active) {
            return;
        }
        PerformanceOverlay overlay = instance;
        if (overlay == null) {
            return;
        }
        long now = System.nanoTime();
        long previous = overlay.lastFrameNanos;
        overlay.lastFrameNanos = now;
        if (previous == 0L) {
            return;
        }
        overlay.frames[overlay.head] = now - previous;
        overlay.head = (overlay.head + 1) % WINDOW;
        if (overlay.count < WINDOW) {
            overlay.count++;
        }
    }

    public static void recordHudMillis(double millis) {
        hudMillis = millis;
    }

    public static void recordTickMillis(double millis) {
        tickMillis = millis;
    }

    @Override
    protected void onEnable() {
        active = true;
        lastFrameNanos = 0L;
        lastSampleNanos = 0L;
        count = 0;
        head = 0;
    }

    @Override
    protected void onDisable() {
        active = false;
    }

    @Override
    public void render(HudDrawContext ctx, float tickDelta) {
        long now = System.nanoTime();
        if (now - lastSampleNanos >= SAMPLE_NANOS) {
            lastSampleNanos = now;
            refresh(now);
        }
        if (stats == null) {
            return;
        }
        String[] lines = text();
        int lineH = ctx.textHeight() + 1;
        int pad = 8;
        int widest = 0;
        for (String line : lines) {
            widest = Math.max(widest, ctx.textWidth(line));
        }
        int w = widest + pad * 2;
        int h = lines.length * lineH - 1 + pad * 2;
        this.width = w;
        this.height = h;
        drawPanel(ctx, (int) x, (int) y, w, h, cornerRadiusPx(), 0x8E97C4, 0.94f, 0f, 70);
        float lineY = y + pad;
        for (int i = 0; i < lines.length; i++) {
            ctx.drawText(lines[i], x + pad, lineY,
                    i == 0 ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY, false);
            lineY += lineH;
        }
    }

    private void refresh(long now) {
        if (count <= 0) {
            return;
        }
        // Copy the ring in frame order once per sample (4x per second), never per frame.
        for (int i = 0; i < count; i++) {
            scratch[i] = frames[(head - count + i + WINDOW * 2) % WINDOW];
        }
        stats = FrametimeStats.of(scratch, count, 0);
        if (showGc.isEnabled()) {
            gcCollections = 0;
            gcMillis = 0;
            List<GarbageCollectorMXBean> beans = ManagementFactory.getGarbageCollectorMXBeans();
            for (GarbageCollectorMXBean bean : beans) {
                long gcCount = bean.getCollectionCount();
                long gcTime = bean.getCollectionTime();
                if (gcCount > 0) {
                    gcCollections += gcCount;
                }
                if (gcTime > 0) {
                    gcMillis += gcTime;
                }
            }
        }
        lastSampleNanos = now;
    }

    /** Five short lines; keeping them wide instead of tall keeps the panel small. */
    private String[] text() {
        Minecraft client = Minecraft.getInstance();
        int entities = client.level == null ? 0 : client.level.getEntityCount();
        Runtime runtime = Runtime.getRuntime();
        long usedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L);
        long maxMb = runtime.maxMemory() / (1024L * 1024L);
        if (showGc.isEnabled()) {
            return new String[]{
                    String.format(Locale.ROOT, "FPS %d   avg %.1f ms", FpsCounter.get().getFps(), stats.meanMs),
                    String.format(Locale.ROOT, "1%% low %.0f fps   0.1%% low %.0f fps", stats.low1Fps, stats.low01Fps),
                    String.format(Locale.ROOT, "HUD %.2f ms   tick %.2f ms", hudMillis, tickMillis),
                    String.format(Locale.ROOT, "GC %d pauses, %d ms   entities %d", gcCollections, gcMillis, entities),
                    showHardware.isEnabled() ? HARDWARE : String.format(Locale.ROOT,
                            "heap %d/%d MB", usedMb, maxMb)
            };
        }
        return new String[]{
                String.format(Locale.ROOT, "FPS %d   avg %.1f ms", FpsCounter.get().getFps(), stats.meanMs),
                String.format(Locale.ROOT, "1%% low %.0f fps   0.1%% low %.0f fps", stats.low1Fps, stats.low01Fps),
                String.format(Locale.ROOT, "HUD %.2f ms   tick %.2f ms", hudMillis, tickMillis),
                showHardware.isEnabled() ? HARDWARE : String.format(Locale.ROOT,
                        "heap %d/%d MB", usedMb, maxMb)
        };
    }

    private static String hardwareLine() {
        return "CPU " + Runtime.getRuntime().availableProcessors() + " threads   Java "
                + System.getProperty("java.version", "?");
    }
}
