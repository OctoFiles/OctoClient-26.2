package dev.octoclient.perf;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.hud.HudModule;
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
import java.util.Map.Entry;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public final class FrametimeRecorder {
   private static final FrametimeRecorder INSTANCE = new FrametimeRecorder();
   private static final int INITIAL_CAPACITY = 65536;
   private static final int MAX_CAPACITY = 2097152;
   private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT);
   private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.ROOT);
   private static final Set<String> TRACKED_MODS = Set.of(
      "minecraft",
      "fabricloader",
      "fabric-api",
      "sodium",
      "sodium-extra",
      "lithium",
      "ferrite-core",
      "immediatelyfast",
      "krypton",
      "dynamic-fps",
      "entityculling",
      "iris",
      "indium",
      "oneconfig",
      "octoclient"
   );
   private FrametimeRecorder.Phase phase = FrametimeRecorder.Phase.IDLE;
   private long warmupNanos;
   private long durationNanos;
   private long phaseStartNanos;
   private long recordStartNanos;
   private long lastFrameNanos;
   private long[] samples = new long[65536];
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
   private static final String RUN_INDEX_HEADER = "timestamp,label,frames,dropped,mean_ms,p99_ms,p999_ms,avg_fps,low1_fps,low01_fps,stutters,frames_with_screen_open\n";

   private FrametimeRecorder() {
   }

   public static FrametimeRecorder get() {
      return INSTANCE;
   }

   public FrametimeRecorder.Phase phase() {
      return this.phase;
   }

   public boolean isRunning() {
      return this.phase == FrametimeRecorder.Phase.WARMUP || this.phase == FrametimeRecorder.Phase.RECORDING;
   }

   public int recordedFrames() {
      return this.sampleCount;
   }

   public String label() {
      return this.label;
   }

   public FrametimeStats lastStats() {
      return this.lastStats;
   }

   public Path lastCsv() {
      return this.lastCsv;
   }

   public Path lastSummary() {
      return this.lastSummary;
   }

   public String lastError() {
      return this.lastError;
   }

   public Map<String, String> environment() {
      return this.environment;
   }

   public double remainingSeconds(long nowNanos) {
      if (this.phase == FrametimeRecorder.Phase.WARMUP) {
         return Math.max(0.0, (double)(this.warmupNanos - (nowNanos - this.phaseStartNanos)) / 1.0E9);
      } else {
         return this.phase == FrametimeRecorder.Phase.RECORDING
            ? Math.max(0.0, (double)(this.durationNanos - (nowNanos - this.recordStartNanos)) / 1.0E9)
            : 0.0;
      }
   }

   public String start(Minecraft client, int warmupSeconds, int durationSeconds, String runLabel, Runnable completion) {
      if (this.isRunning()) {
         return "a run is already active (" + this.phase + "), stop it first";
      } else if (durationSeconds <= 0) {
         return "duration must be at least 1 second";
      } else {
         this.label = sanitize(runLabel);
         this.samples = new long[65536];
         this.sampleCount = 0;
         this.droppedSamples = 0;
         this.screenOpenFrames = 0;
         this.lastStats = null;
         this.lastCsv = null;
         this.lastSummary = null;
         this.lastError = null;
         this.onComplete = completion;
         long now = System.nanoTime();
         this.warmupNanos = (long)Math.max(0, warmupSeconds) * 1000000000L;
         this.durationNanos = (long)durationSeconds * 1000000000L;
         this.environment = this.captureEnvironment(client);
         this.phaseStartNanos = now;
         this.lastFrameNanos = 0L;
         if (this.warmupNanos == 0L) {
            this.phase = FrametimeRecorder.Phase.RECORDING;
            this.recordStartNanos = now;
         } else {
            this.phase = FrametimeRecorder.Phase.WARMUP;
            this.recordStartNanos = 0L;
         }

         return null;
      }
   }

   public String stopNow() {
      if (!this.isRunning()) {
         return "no run is active";
      } else if (this.sampleCount == 0) {
         this.phase = FrametimeRecorder.Phase.IDLE;
         Runnable completion = this.onComplete;
         this.onComplete = null;
         if (completion != null) {
            completion.run();
         }

         return "no frames were recorded, run discarded";
      } else {
         this.complete();
         return null;
      }
   }

   public void onFrame(Minecraft client) {
      long now = System.nanoTime();
      long previous = this.lastFrameNanos;
      this.lastFrameNanos = now;
      FrametimeRecorder.Phase current = this.phase;
      if (current == FrametimeRecorder.Phase.WARMUP || current == FrametimeRecorder.Phase.RECORDING) {
         if (previous != 0L && client.player != null && client.level != null) {
            long delta = now - previous;
            if (current == FrametimeRecorder.Phase.WARMUP) {
               if (now - this.phaseStartNanos >= this.warmupNanos) {
                  this.phase = FrametimeRecorder.Phase.RECORDING;
                  this.recordStartNanos = now;
               }
            } else if (now - this.recordStartNanos >= this.durationNanos) {
               this.complete();
            } else {
               if (client.gui != null && client.gui.screen() != null) {
                  this.screenOpenFrames++;
               }

               if (this.sampleCount == this.samples.length && !this.grow()) {
                  this.droppedSamples++;
               } else {
                  this.samples[this.sampleCount++] = delta;
               }
            }
         }
      }
   }

   private boolean grow() {
      if (this.samples.length >= 2097152) {
         return false;
      } else {
         long[] bigger = new long[Math.min(2097152, this.samples.length * 2)];
         System.arraycopy(this.samples, 0, bigger, 0, this.sampleCount);
         this.samples = bigger;
         return true;
      }
   }

   private void complete() {
      this.phase = FrametimeRecorder.Phase.DONE;
      FrametimeStats stats = FrametimeStats.of(this.samples, this.sampleCount, this.droppedSamples);
      this.lastStats = stats;
      Path directory = this.perfDirectory();
      String base = this.label + "-" + STAMP.format(LocalDateTime.now());
      Path csv = directory.resolve(base + ".csv");
      Path summary = directory.resolve(base + ".txt");
      long[] data = this.samples;
      int count = this.sampleCount;
      Map<String, String> env = this.environment;
      int openFrames = this.screenOpenFrames;
      Runnable completion = this.onComplete;
      this.onComplete = null;
      Thread.ofPlatform().daemon().name("OctoPerf writer").start(() -> {
         try {
            this.writeRun(csv, summary, stats, data, count, env, openFrames);
            this.appendRunIndex(stats, openFrames);
            this.lastCsv = csv;
            this.lastSummary = summary;
            chat(String.format(Locale.ROOT, "[OctoPerf] run finished: %.1f fps average, %.1f fps 1%% low (%d frames)", stats.avgFps, stats.low1Fps, count));
            chat("[OctoPerf] wrote " + csv.toAbsolutePath().getFileName() + " and its summary to " + directory.toAbsolutePath());
            if (openFrames > 0) {
               chat("[OctoPerf] WARNING: " + openFrames + " frames were recorded with a screen open - this run is not comparable");
            }
         } catch (Throwable var19) {
            this.lastError = var19.toString();
            chat("[OctoPerf] could not write the run: " + var19);
         } finally {
            if (completion != null) {
               try {
                  completion.run();
               } catch (Throwable var18) {
                  System.err.println("[OctoPerf] completion hook failed: " + var18);
               }
            }
         }
      });
   }

   public Path perfDirectory() {
      return FabricLoader.getInstance().getGameDir().resolve("perf");
   }

   private void writeRun(Path csv, Path summary, FrametimeStats stats, long[] data, int count, Map<String, String> env, int openFrames) throws IOException {
      Files.createDirectories(csv.getParent());

      try (BufferedWriter writer = Files.newBufferedWriter(csv, StandardCharsets.UTF_8)) {
         for (Entry<String, String> entry : env.entrySet()) {
            writer.write("# ");
            writer.write(entry.getKey());
            writer.write(61);
            writer.write(clean(entry.getValue()));
            writer.write(10);
         }

         writer.write("# frames_with_screen_open=" + openFrames + "\n");
         writer.write("# note=statistics are computed after the last recorded frame\n");
         writer.write("frame,frametime_ms,fps,elapsed_ms\n");
         StringBuilder line = new StringBuilder(48);
         long elapsed = 0L;

         for (int i = 0; i < count; i++) {
            long nanos = data[i];
            elapsed += nanos;
            line.setLength(0);
            line.append(i)
               .append(',')
               .append(ms(nanos))
               .append(',')
               .append(nanos > 0L ? Math.round(1.0E9 / (double)nanos) : 0L)
               .append(',')
               .append(ms(elapsed));
            writer.write(line.toString());
            writer.write(10);
         }
      }

      Files.writeString(summary, this.renderSummary(stats, env, openFrames, csv), StandardCharsets.UTF_8);
   }

   private String renderSummary(FrametimeStats stats, Map<String, String> env, int openFrames, Path csv) {
      StringBuilder text = new StringBuilder(1024);
      text.append("OctoClient frametime harness v1\n");
      text.append("run: ").append(this.label).append('\n');
      text.append("csv: ").append(csv.toAbsolutePath()).append("\n\n");

      for (String line : stats.lines()) {
         text.append(line).append('\n');
      }

      text.append("frames with a screen open: ").append(openFrames);
      text.append(openFrames > 0 ? "  (INVALID for comparison)" : "  (valid)").append("\n\n");
      text.append("conditions\n");

      for (Entry<String, String> entry : env.entrySet()) {
         text.append("  ").append(entry.getKey()).append(" = ").append(entry.getValue()).append('\n');
      }

      return text.toString();
   }

   private void appendRunIndex(FrametimeStats stats, int openFrames) throws IOException {
      Path index = this.perfDirectory().resolve("runs.csv");
      boolean exists = Files.exists(index);
      StringBuilder line = new StringBuilder(160);
      line.append(ISO.format(LocalDateTime.now(ZoneOffset.UTC)))
         .append(',')
         .append(this.label)
         .append(',')
         .append(stats.frames)
         .append(',')
         .append(stats.droppedSamples)
         .append(',')
         .append(num(stats.meanMs))
         .append(',')
         .append(num(stats.p99Ms))
         .append(',')
         .append(num(stats.p999Ms))
         .append(',')
         .append(num(stats.avgFps))
         .append(',')
         .append(num(stats.low1Fps))
         .append(',')
         .append(num(stats.low01Fps))
         .append(',')
         .append(stats.stutters)
         .append(',')
         .append(openFrames)
         .append('\n');
      Files.writeString(
         index,
         exists
            ? line.toString()
            : "timestamp,label,frames,dropped,mean_ms,p99_ms,p999_ms,avg_fps,low1_fps,low01_fps,stutters,frames_with_screen_open\n" + line,
         StandardCharsets.UTF_8,
         StandardOpenOption.CREATE,
         StandardOpenOption.APPEND
      );
   }

   public String[] compareRuns(int runs) {
      Path index = this.perfDirectory().resolve("runs.csv");
      if (!Files.exists(index)) {
         return new String[]{"no runs recorded yet - " + index.toAbsolutePath() + " does not exist"};
      } else {
         List<String> lines;
         try {
            lines = Files.readAllLines(index, StandardCharsets.UTF_8);
         } catch (IOException var25) {
            return new String[]{"could not read " + index.toAbsolutePath() + ": " + var25};
         }

         int first = !lines.isEmpty() && !lines.get(0).startsWith("timestamp,") ? 0 : 1;
         int available = lines.size() - first;
         if (available <= 0) {
            return new String[]{"no runs recorded yet"};
         } else {
            int take = Math.min(Math.max(1, runs), available);
            String[] out = new String[take + 3];
            double sumAvg = 0.0;
            double sumLow1 = 0.0;
            double minAvg = Double.MAX_VALUE;
            double maxAvg = 0.0;

            for (int i = 0; i < take; i++) {
               String line = lines.get(first + available - take + i);
               String[] cells = line.split(",", -1);
               if (cells.length < 12) {
                  out[i] = "unreadable row: " + line;
               } else {
                  double avg = parse(cells[7]);
                  double low1 = parse(cells[8]);
                  double low01 = parse(cells[9]);
                  sumAvg += avg;
                  sumLow1 += low1;
                  minAvg = Math.min(minAvg, avg);
                  maxAvg = Math.max(maxAvg, avg);
                  out[i] = String.format(
                     Locale.ROOT,
                     "%s | %s | avg %.1f fps | 1%% low %.1f | 0.1%% low %.1f | stutters %s | open %s",
                     cells[0],
                     cells[1],
                     avg,
                     low1,
                     low01,
                     cells[10].trim(),
                     cells[11].trim()
                  );
               }
            }

            double meanAvg = sumAvg / (double)take;
            out[take] = String.format(Locale.ROOT, "mean of %d runs: %.1f fps average, %.1f fps 1%% low", take, meanAvg, sumLow1 / (double)take);
            out[take + 1] = String.format(
               Locale.ROOT, "spread of the average: %.1f .. %.1f fps (%.1f%%)", minAvg, maxAvg, meanAvg > 0.0 ? (maxAvg - minAvg) / meanAvg * 100.0 : 0.0
            );
            out[take + 2] = take < 3 ? "note: fewer than 3 runs - not a stable baseline yet" : "note: 3+ runs recorded";
            return out;
         }
      }
   }

   public Map<String, String> captureNow(Minecraft client) {
      return this.captureEnvironment(client);
   }

   private Map<String, String> captureEnvironment(Minecraft client) {
      LinkedHashMap<String, String> env = new LinkedHashMap<>();
      env.put("harness", "octoclient-frametime-v1");
      env.put("label", this.label);
      env.put("client_version", "1.0.0");
      env.put("started_utc", ISO.format(LocalDateTime.now(ZoneOffset.UTC)));
      env.put("warmup_s", Long.toString(this.warmupNanos / 1000000000L));
      env.put("duration_s", Long.toString(this.durationNanos / 1000000000L));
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
         env.put("pos", String.format(Locale.ROOT, "%.3f %.3f %.3f", player.getX(), player.getY(), player.getZ()));
         env.put("rotation", String.format(Locale.ROOT, "yaw %.2f pitch %.2f", player.getYRot(), player.getXRot()));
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
      env.put("jvm", System.getProperty("java.version", "?") + " (" + System.getProperty("java.vm.name", "?") + ")");
      env.put("gc", gcNames());
      env.put("cpu_cores", Integer.toString(Runtime.getRuntime().availableProcessors()));
      env.put("heap_max_mb", Long.toString(Runtime.getRuntime().maxMemory() / 1048576L));
      env.put("os", System.getProperty("os.name", "?") + " " + System.getProperty("os.version", "?") + " " + System.getProperty("os.arch", "?"));
      StringBuilder mods = new StringBuilder();
      int total = 0;

      for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
         total++;
         String id = mod.getMetadata().getId();
         if (TRACKED_MODS.contains(id)) {
            if (mods.length() > 0) {
               mods.append(';');
            }

            mods.append(id).append('@').append(mod.getMetadata().getVersion().getFriendlyString());
         }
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

   private static String sanitize(String input) {
      if (input != null && !input.isBlank()) {
         StringBuilder out = new StringBuilder(input.length());

         for (int i = 0; i < input.length() && out.length() < 32; i++) {
            char c = input.charAt(i);
            if (!Character.isLetterOrDigit(c) && c != '-' && c != '_') {
               out.append('-');
            } else {
               out.append(c);
            }
         }

         return out.length() == 0 ? "run" : out.toString();
      } else {
         return "run";
      }
   }

   private static String clean(String value) {
      return value == null ? "" : value.replace('\n', ' ').replace('\r', ' ');
   }

   private static String num(double value) {
      return String.format(Locale.ROOT, "%.3f", value);
   }

   private static String ms(long nanos) {
      return String.format(Locale.ROOT, "%.3f", (double)nanos / 1000000.0);
   }

   private static double parse(String cell) {
      try {
         return Double.parseDouble(cell.trim());
      } catch (NumberFormatException var2) {
         return 0.0;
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

   public static enum Phase {
      IDLE,
      WARMUP,
      RECORDING,
      DONE;
   }
}
