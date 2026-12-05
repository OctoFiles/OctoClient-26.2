package dev.octoclient.perf;

import dev.octoclient.OctoClient;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.hud.HudModule;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Phase 0 measurement harness.
 *
 * <p>Records the wall-clock distance between consecutive HUD frames after a
 * warm-up phase, writes every frame to a CSV next to its metadata, and computes
 * the usual benchmark numbers (average, 1% low, 0.1% low, stutter count).
 * Nothing here runs unless a run is started with {@code /octoperf start}.</p>
 *
 * <p>The per-frame path is a handful of field reads and one array store: no
 * string building, no boxing, no allocation. Statistics and file IO happen once
 * when the run ends, off the render thread.</p>
 */
public final class FrametimeRecorder {
    public enum Phase {
        IDLE, WARMUP, RECORDING, DONE
    }

    private static final FrametimeRecorder INSTANCE = new FrametimeRecorder();

    /** 65k frames: about 90 s at 700 fps before the buffer has to grow. */
    private static final int INITIAL_CAPACITY = 1 << 16;
    /** Hard cap so a broken run cannot eat memory; 2M frames at 1000 fps is 33 min. */
    private static final int MAX_CAPACITY = 1 << 21;

    private static final DateTimeFormatter STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT);
    private static final DateTimeFormatter ISO =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.ROOT);

    /** Mods whose version changes how a baseline compares; always listed. */
    private static final Set<String> TRACKED_MODS = Set.of(
            "minecraft", "fabricloader", "fabric-api", "sodium", "sodium-extra", "lithium",
            "ferrite-core", "immediatelyfast", "krypton", "dynamic-fps", "entityculling",
            "iris", "indium", "oneconfig", "octoclient");

    private Phase phase = Phase.IDLE;
    private long warmupNanos;
    private long durationNanos;
    private long phaseStartNanos;
    private long recordStartNanos;
    private long lastFrameNanos;

    private long[] samples = new long[INITIAL_CAPACITY];
    private int sampleCount;
    private int droppedSamples;
    private int screenOpenFrames;

    private String label = "run";
    private Map<String, String> environment = Map.of();
    private Runnable onComplete;
    private volatile FrametimeStats lastStats;
    private volatile Path lastCsv;
    private volatile Path lastSummary;
    private volatile String lastError;

    private FrametimeRecorder() {
    }

    public static FrametimeRecorder get() {
        return INSTANCE;
    }

    // ------------------------------------------------------------------ state

    public Phase phase() {
        return phase;
    }

    public boolean isRunning() {
        return phase == Phase.WARMUP || phase == Phase.RECORDING;
    }

    /** Frames captured so far in the current run. */
    public int recordedFrames() {
        return sampleCount;
    }

    public String label() {
        return label;
    }

    public FrametimeStats lastStats() {
        return lastStats;
    }

    public Path lastCsv() {
        return lastCsv;
    }

    public Path lastSummary() {
        return lastSummary;
    }

    public String lastError() {
        return lastError;
    }

    public Map<String, String> environment() {
        return environment;
    }

    /** Seconds left in the current phase, for the status command. */
    public double remainingSeconds(long nowNanos) {
        if (phase == Phase.WARMUP) {
            return Math.max(0, (warmupNanos - (nowNanos - phaseStartNanos)) / 1.0e9);
        }
        if (phase == Phase.RECORDING) {
            return Math.max(0, (durationNanos - (nowNanos - recordStartNanos)) / 1.0e9);
        }
        return 0;
    }

    // ------------------------------------------------------------- recording

    /**
     * Starts a run: {@code warmupSeconds} of discarded frames, then
     * {@code durationSeconds} of recording. Returns an error message, or
     * {@code null} when the run started.
     */
    public String start(Minecraft client, int warmupSeconds, int durationSeconds, String runLabel,
                        Runnable completion) {
        if (isRunning()) {
            return "a run is already active (" + phase + "), stop it first";
        }
        if (durationSeconds <= 0) {
            return "duration must be at least 1 second";
        }
        this.label = sanitize(runLabel);
        this.samples = new long[INITIAL_CAPACITY];
        this.sampleCount = 0;
        this.droppedSamples = 0;
        this.screenOpenFrames = 0;
        this.lastStats = null;
        this.lastCsv = null;
        this.lastSummary = null;
        this.lastError = null;
        this.onComplete = completion;

        // Set the times before capturing the environment: the snapshot records them.
        long now = System.nanoTime();
        this.warmupNanos = Math.max(0, warmupSeconds) * 1_000_000_000L;
        this.durationNanos = durationSeconds * 1_000_000_000L;
        this.environment = captureEnvironment(client);
        this.phaseStartNanos = now;
        this.lastFrameNanos = 0L;
        if (warmupNanos == 0) {
            this.phase = Phase.RECORDING;
            this.recordStartNanos = now;
        } else {
            this.phase = Phase.WARMUP;
            this.recordStartNanos = 0L;
        }
        return null;
    }

    /**
     * Ends the run early and keeps what was recorded. Returns an error message,
     * or {@code null} when the run was finished.
     */
    public String stopNow() {
        if (!isRunning()) {
            return "no run is active";
        }
        if (sampleCount == 0) {
            phase = Phase.IDLE;
            // Nothing was recorded, so the completion hook would never run: release
            // it here so a JFR recording started for this run is stopped as well.
            Runnable completion = onComplete;
            onComplete = null;
            if (completion != null) {
                completion.run();
            }
            return "no frames were recorded, run discarded";
        }
        complete();
        return null;
    }

    /**
     * Called once per rendered HUD frame. The whole hot path: four field reads,
     * one subtraction and one array store.
     */
    public void onFrame(Minecraft client) {
        long now = System.nanoTime();
        long previous = lastFrameNanos;
        lastFrameNanos = now;

        Phase current = phase;
        if (current != Phase.WARMUP && current != Phase.RECORDING) {
            return;
        }
        if (previous == 0L || client.player == null || client.level == null) {
            // First frame after start(), or a frame without a world (title screen):
            // its delta covers time that is not part of the scene being measured.
            return;
        }
        long delta = now - previous;

        if (current == Phase.WARMUP) {
            if (now - phaseStartNanos >= warmupNanos) {
                // The frame that crosses the warm-up boundary is dropped: it is
                // partly warm-up and would skew the first recorded sample.
                phase = Phase.RECORDING;
                recordStartNanos = now;
            }
            return;
        }

        if (now - recordStartNanos >= durationNanos) {
            complete();
            return;
        }
        if (client.gui != null && client.gui.screen() != null) {
            // Menus are not part of the benchmark; count them so a polluted run
            // can be spotted instead of silently reported.
            screenOpenFrames++;
        }
        if (sampleCount == samples.length) {
            if (!grow()) {
                droppedSamples++;
                return;
            }
        }
        samples[sampleCount++] = delta;
    }

    private boolean grow() {
        if (samples.length >= MAX_CAPACITY) {
            return false;
        }
        long[] bigger = new long[Math.min(MAX_CAPACITY, samples.length * 2)];
        System.arraycopy(samples, 0, bigger, 0, sampleCount);
        samples = bigger;
        return true;
    }

    private void complete() {
        phase = Phase.DONE;
        FrametimeStats stats = FrametimeStats.of(samples, sampleCount, droppedSamples);
        lastStats = stats;

        Path directory = perfDirectory();
        String base = label + "-" + STAMP.format(LocalDateTime.now());
        Path csv = directory.resolve(base + ".csv");
        Path summary = directory.resolve(base + ".txt");
        long[] data = samples;
        int count = sampleCount;
        Map<String, String> env = environment;
        int openFrames = screenOpenFrames;
        Runnable completion = onComplete;
        onComplete = null;

        Thread.ofPlatform().daemon().name("OctoPerf writer").start(() -> {
            try {
                writeRun(csv, summary, stats, data, count, env, openFrames);
                appendRunIndex(stats, openFrames);
                lastCsv = csv;
                lastSummary = summary;
                chat(String.format(Locale.ROOT,
                        "[OctoPerf] run finished: %.1f fps average, %.1f fps 1%% low (%d frames)",
                        stats.avgFps, stats.low1Fps, count));
                chat("[OctoPerf] wrote " + csv.toAbsolutePath().getFileName()
                        + " and its summary to " + directory.toAbsolutePath());
                if (openFrames > 0) {
                    chat("[OctoPerf] WARNING: " + openFrames
                            + " frames were recorded with a screen open - this run is not comparable");
                }
            } catch (Throwable t) {
                lastError = t.toString();
                chat("[OctoPerf] could not write the run: " + t);
            } finally {
                if (completion != null) {
                    try {
                        completion.run();
                    } catch (Throwable t) {
                        System.err.println("[OctoPerf] completion hook failed: " + t);
                    }
                }
            }
        });
    }

    // -------------------------------------------------------------- output

    /** Directory every run is written to: {@code <game dir>/perf}. */
    public Path perfDirectory() {
        return FabricLoader.getInstance().getGameDir().resolve("perf");
    }

    private void writeRun(Path csv, Path summary, FrametimeStats stats, long[] data, int count,
                          Map<String, String> env, int openFrames) throws IOException {
        Files.createDirectories(csv.getParent());
        try (BufferedWriter writer = Files.newBufferedWriter(csv, StandardCharsets.UTF_8)) {
            for (Map.Entry<String, String> entry : env.entrySet()) {
                writer.write("# ");
                writer.write(entry.getKey());
                writer.write('=');
                writer.write(clean(entry.getValue()));
                writer.write('\n');
            }
            writer.write("# frames_with_screen_open=" + openFrames + "\n");
            writer.write("# note=statistics are computed after the last recorded frame\n");
            writer.write("frame,frametime_ms,fps,elapsed_ms\n");
            StringBuilder line = new StringBuilder(48);
            long elapsed = 0;
            for (int i = 0; i < count; i++) {
                long nanos = data[i];
                elapsed += nanos;
                line.setLength(0);
                line.append(i).append(',')
                        .append(ms(nanos)).append(',')
                        .append(nanos > 0 ? Math.round(1.0e9 / nanos) : 0).append(',')
                        .append(ms(elapsed));
                writer.write(line.toString());
                writer.write('\n');
            }
        }
        Files.writeString(summary, renderSummary(stats, env, openFrames, csv), StandardCharsets.UTF_8);
    }

    private String renderSummary(FrametimeStats stats, Map<String, String> env, int openFrames,
                                 Path csv) {
        StringBuilder text = new StringBuilder(1024);
        text.append("OctoClient frametime harness v1\n");
        text.append("run: ").append(label).append('\n');
        text.append("csv: ").append(csv.toAbsolutePath()).append("\n\n");
        for (String line : stats.lines()) {
            text.append(line).append('\n');
        }
        text.append("frames with a screen open: ").append(openFrames);
        text.append(openFrames > 0 ? "  (INVALID for comparison)" : "  (valid)").append("\n\n");
        text.append("conditions\n");
        for (Map.Entry<String, String> entry : env.entrySet()) {
            text.append("  ").append(entry.getKey()).append(" = ").append(entry.getValue()).append('\n');
        }
        return text.toString();
    }

    private void appendRunIndex(FrametimeStats stats, int openFrames) throws IOException {
        Path index = perfDirectory().resolve("runs.csv");
        boolean exists = Files.exists(index);
        StringBuilder line = new StringBuilder(160);
        line.append(ISO.format(LocalDateTime.now(ZoneOffset.UTC))).append(',')
                .append(label).append(',')
                .append(stats.frames).append(',')
                .append(stats.droppedSamples).append(',')
                .append(num(stats.meanMs)).append(',')
                .append(num(stats.p99Ms)).append(',')
                .append(num(stats.p999Ms)).append(',')
                .append(num(stats.avgFps)).append(',')
                .append(num(stats.low1Fps)).append(',')
                .append(num(stats.low01Fps)).append(',')
                .append(stats.stutters).append(',')
                .append(openFrames).append('\n');
        Files.writeString(index, exists ? line.toString() : RUN_INDEX_HEADER + line,
                StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private static final String RUN_INDEX_HEADER =
            "timestamp,label,frames,dropped,mean_ms,p99_ms,p999_ms,avg_fps,low1_fps,low01_fps,"
                    + "stutters,frames_with_screen_open\n";

    /**
     * Spread of the last {@code runs} runs from {@code perf/runs.csv}: the
     * "at least 3 runs" check of the harness. Returns chat-ready lines.
     */
    public String[] compareRuns(int runs) {
        Path index = perfDirectory().resolve("runs.csv");
        if (!Files.exists(index)) {
            return new String[]{"no runs recorded yet - " + index.toAbsolutePath() + " does not exist"};
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(index, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return new String[]{"could not read " + index.toAbsolutePath() + ": " + e};
        }
        int first = lines.isEmpty() || lines.get(0).startsWith("timestamp,") ? 1 : 0;
        int available = lines.size() - first;
        if (available <= 0) {
            return new String[]{"no runs recorded yet"};
        }
        int take = Math.min(Math.max(1, runs), available);
        String[] out = new String[take + 3];
        double sumAvg = 0;
        double sumLow1 = 0;
        double minAvg = Double.MAX_VALUE;
        double maxAvg = 0;
        for (int i = 0; i < take; i++) {
            String line = lines.get(first + available - take + i);
            String[] cells = line.split(",", -1);
            if (cells.length < 12) {
                out[i] = "unreadable row: " + line;
                continue;
            }
            double avg = parse(cells[7]);
            double low1 = parse(cells[8]);
            double low01 = parse(cells[9]);
            sumAvg += avg;
            sumLow1 += low1;
            minAvg = Math.min(minAvg, avg);
            maxAvg = Math.max(maxAvg, avg);
            out[i] = String.format(Locale.ROOT,
                    "%s | %s | avg %.1f fps | 1%% low %.1f | 0.1%% low %.1f | stutters %s | open %s",
                    cells[0], cells[1], avg, low1, low01, cells[10].trim(), cells[11].trim());
        }
        double meanAvg = sumAvg / take;
        out[take] = String.format(Locale.ROOT, "mean of %d runs: %.1f fps average, %.1f fps 1%% low",
                take, meanAvg, sumLow1 / take);
        out[take + 1] = String.format(Locale.ROOT, "spread of the average: %.1f .. %.1f fps (%.1f%%)",
                minAvg, maxAvg, meanAvg > 0 ? (maxAvg - minAvg) / meanAvg * 100.0 : 0.0);
        out[take + 2] = take < 3
                ? "note: fewer than 3 runs - not a stable baseline yet"
                : "note: 3+ runs recorded";
        return out;
    }

    // ---------------------------------------------------------- environment

    /** Environment snapshot on demand, for {@code /octoperf env} without a run. */
    public Map<String, String> captureNow(Minecraft client) {
        return captureEnvironment(client);
    }

    /** Everything a baseline needs to be reproducible. Filled once per start. */
    private Map<String, String> captureEnvironment(Minecraft client) {
        LinkedHashMap<String, String> env = new LinkedHashMap<>();
        env.put("harness", "octoclient-frametime-v1");
        env.put("label", label);
        env.put("client_version", OctoClient.VERSION);
        env.put("started_utc", ISO.format(LocalDateTime.now(ZoneOffset.UTC)));
        env.put("warmup_s", Long.toString(warmupNanos / 1_000_000_000L));
        env.put("duration_s", Long.toString(durationNanos / 1_000_000_000L));

        env.put("window_px", client.getWindow().getWidth() + "x" + client.getWindow().getHeight());
        env.put("gui_scale", Integer.toString(client.getWindow().getGuiScale()));
        env.put("render_distance", value(client.options.renderDistance().get()));
        env.put("simulation_distance", value(client.options.simulationDistance().get()));
        env.put("entity_distance", value(client.options.entityDistanceScaling().get()));
        env.put("graphics", value(client.options.graphicsPreset().get()));
        env.put("particles", value(client.options.particles().get()));
        env.put("clouds", value(client.options.cloudStatus().get()));
        env.put("vsync", value(client.options.enableVsync().get()));
        env.put("fps_limit", value(client.options.framerateLimit().get()));
        env.put("ambient_occlusion", value(client.options.ambientOcclusion().get()));

        Player player = client.player;
        if (player != null) {
            env.put("pos", String.format(Locale.ROOT, "%.3f %.3f %.3f",
                    player.getX(), player.getY(), player.getZ()));
            env.put("rotation", String.format(Locale.ROOT, "yaw %.2f pitch %.2f",
                    player.getYRot(), player.getXRot()));
        }
        if (client.level != null) {
            env.put("dimension", client.level.dimension().identifier().toString());
            env.put("entities", Integer.toString(client.level.getEntityCount()));
        }
        env.put("server", client.isMultiplayerServer() ? "multiplayer" : "singleplayer");

        StringBuilder hud = new StringBuilder();
        for (HudModule module : ModuleManager.get().getHudModules()) {
            if (module.isEnabled()) {
                if (hud.length() > 0) {
                    hud.append(';');
                }
                hud.append(module.getName());
            }
        }
        env.put("hud_modules", hud.length() == 0 ? "none" : hud.toString());
        env.put("enabled_modules", Integer.toString(enabledModuleCount()));

        env.put("jvm", System.getProperty("java.version", "?") + " ("
                + System.getProperty("java.vm.name", "?") + ")");
        env.put("gc", gcNames());
        env.put("cpu_cores", Integer.toString(Runtime.getRuntime().availableProcessors()));
        env.put("heap_max_mb", Long.toString(Runtime.getRuntime().maxMemory() / (1024L * 1024L)));
        env.put("os", System.getProperty("os.name", "?") + " "
                + System.getProperty("os.version", "?") + " "
                + System.getProperty("os.arch", "?"));

        StringBuilder mods = new StringBuilder();
        int total = 0;
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            total++;
            String id = mod.getMetadata().getId();
            if (!TRACKED_MODS.contains(id)) {
                continue;
            }
            if (mods.length() > 0) {
                mods.append(';');
            }
            mods.append(id).append('@').append(mod.getMetadata().getVersion().getFriendlyString());
        }
        env.put("mods_tracked", mods.length() == 0 ? "none" : mods.toString());
        env.put("mods_total", Integer.toString(total));
        return env;
    }

    private static int enabledModuleCount() {
        int enabled = 0;
        for (Module module : ModuleManager.get().getModules()) {
            if (module.isEnabled()) {
                enabled++;
            }
        }
        return enabled;
    }

    private static String value(Object option) {
        return option == null ? "?" : String.valueOf(option);
    }

    private static String gcNames() {
        StringBuilder names = new StringBuilder();
        for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
            if (names.length() > 0) {
                names.append(';');
            }
            names.append(bean.getName());
        }
        return names.length() == 0 ? "?" : names.toString();
    }

    // ------------------------------------------------------------- helpers

    private static String sanitize(String input) {
        if (input == null || input.isBlank()) {
            return "run";
        }
        StringBuilder out = new StringBuilder(input.length());
        for (int i = 0; i < input.length() && out.length() < 32; i++) {
            char c = input.charAt(i);
            if (Character.isLetterOrDigit(c) || c == '-' || c == '_') {
                out.append(c);
            } else {
                out.append('-');
            }
        }
        return out.length() == 0 ? "run" : out.toString();
    }

    private static String clean(String value) {
        return value == null ? "" : value.replace('\n', ' ').replace('\r', ' ');
    }

    private static String num(double value) {
        return String.format(Locale.ROOT, "%.3f", value);
    }

    private static String ms(long nanos) {
        return String.format(Locale.ROOT, "%.3f", nanos / 1.0e6);
    }

    private static double parse(String cell) {
        try {
            return Double.parseDouble(cell.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static void chat(String text) {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            Player player = client.player;
            if (player != null) {
                player.sendSystemMessage(Component.literal(text));
            }
        });
    }
}
