package dev.octoclient.perf;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public final class PerfCommands {
   private static final String DEFAULT_LABEL = "run";

   private PerfCommands() {
   }

   public static void register() {
      ClientCommandRegistrationCallback.EVENT
         .register(
            (ClientCommandRegistrationCallback)(dispatcher, registries) -> dispatcher.register(
                  (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommands.literal(
                                                "octoperf"
                                             )
                                             .then(startNode("start", false)))
                                          .then(startNode("profile", true)))
                                       .then(ClientCommands.literal("stop").executes(ctx -> stop((FabricClientCommandSource)ctx.getSource()))))
                                    .then(ClientCommands.literal("status").executes(ctx -> status((FabricClientCommandSource)ctx.getSource()))))
                                 .then(ClientCommands.literal("report").executes(ctx -> report((FabricClientCommandSource)ctx.getSource()))))
                              .then(ClientCommands.literal("env").executes(ctx -> env((FabricClientCommandSource)ctx.getSource()))))
                           .then(
                              ((LiteralArgumentBuilder)ClientCommands.literal("compare")
                                    .executes(ctx -> compare((FabricClientCommandSource)ctx.getSource(), 3)))
                                 .then(
                                    ClientCommands.argument("runs", IntegerArgumentType.integer(1, 50))
                                       .executes(ctx -> compare((FabricClientCommandSource)ctx.getSource(), IntegerArgumentType.getInteger(ctx, "runs")))
                                 )
                           ))
                        .then(
                           ((LiteralArgumentBuilder)ClientCommands.literal("jfr")
                                 .then(
                                    ((LiteralArgumentBuilder)ClientCommands.literal("start")
                                          .executes(ctx -> jfrStart((FabricClientCommandSource)ctx.getSource(), "jfr")))
                                       .then(
                                          ClientCommands.argument("label", StringArgumentType.word())
                                             .executes(ctx -> jfrStart((FabricClientCommandSource)ctx.getSource(), StringArgumentType.getString(ctx, "label")))
                                       )
                                 ))
                              .then(ClientCommands.literal("stop").executes(ctx -> jfrStop((FabricClientCommandSource)ctx.getSource())))
                        ))
                     .then(ClientCommands.literal("help").executes(ctx -> help((FabricClientCommandSource)ctx.getSource())))
               )
         );
   }

   private static LiteralArgumentBuilder<FabricClientCommandSource> startNode(String name, boolean jfr) {
      return (LiteralArgumentBuilder<FabricClientCommandSource>)((LiteralArgumentBuilder)ClientCommands.literal(name)
            .executes(ctx -> begin((FabricClientCommandSource)ctx.getSource(), 30, 90, "run", jfr)))
         .then(
            ((RequiredArgumentBuilder)ClientCommands.argument("warmupSeconds", IntegerArgumentType.integer(0, 600))
                  .executes(ctx -> begin((FabricClientCommandSource)ctx.getSource(), IntegerArgumentType.getInteger(ctx, "warmupSeconds"), 90, "run", jfr)))
               .then(
                  ((RequiredArgumentBuilder)ClientCommands.argument("durationSeconds", IntegerArgumentType.integer(1, 900))
                        .executes(
                           ctx -> begin(
                                 (FabricClientCommandSource)ctx.getSource(),
                                 IntegerArgumentType.getInteger(ctx, "warmupSeconds"),
                                 IntegerArgumentType.getInteger(ctx, "durationSeconds"),
                                 "run",
                                 jfr
                              )
                        ))
                     .then(
                        ClientCommands.argument("label", StringArgumentType.word())
                           .executes(
                              ctx -> begin(
                                    (FabricClientCommandSource)ctx.getSource(),
                                    IntegerArgumentType.getInteger(ctx, "warmupSeconds"),
                                    IntegerArgumentType.getInteger(ctx, "durationSeconds"),
                                    StringArgumentType.getString(ctx, "label"),
                                    jfr
                                 )
                           )
                     )
               )
         );
   }

   public static String startRun(Minecraft client, int warmup, int duration, String label, boolean jfr) {
      if (client.player != null && client.level != null) {
         FrametimeRecorder recorder = FrametimeRecorder.get();
         if (recorder.isRunning()) {
            return "a run is already active - /octoperf stop";
         } else {
            if (jfr) {
               String error = JfrRecorder.start(recorder.perfDirectory(), label);
               if (error != null) {
                  return error;
               }
            }

            Runnable completion = jfr ? () -> {
               Path path = JfrRecorder.stop();
               if (path != null) {
                  notifyPlayer("[OctoPerf] JFR recording written: " + path.toAbsolutePath());
               }
            } : null;
            String error = recorder.start(client, warmup, duration, label, completion);
            if (error != null && jfr) {
               JfrRecorder.stop();
            }

            return error;
         }
      } else {
         return "load a world first";
      }
   }

   public static boolean isRegistered() {
      return ClientCommands.getActiveDispatcher() != null && ClientCommands.getActiveDispatcher().getRoot().getChild("octoperf") != null;
   }

   private static int begin(FabricClientCommandSource source, int warmup, int duration, String label, boolean jfr) {
      String error = startRun(source.getClient(), warmup, duration, label, jfr);
      if (error != null) {
         source.sendError(Component.literal("[OctoPerf] " + error));
         return 0;
      } else {
         source.sendFeedback(
            Component.literal(
               String.format(Locale.ROOT, "[OctoPerf] %s started: %d s warm-up, %d s recording%s", label, warmup, duration, jfr ? ", JFR on" : "")
            )
         );
         source.sendFeedback(Component.literal("[OctoPerf] do not open menus, chat or the debug screen while it records"));
         return 1;
      }
   }

   private static int stop(FabricClientCommandSource source) {
      String error = FrametimeRecorder.get().stopNow();
      if (error != null) {
         source.sendError(Component.literal("[OctoPerf] " + error));
         return 0;
      } else {
         source.sendFeedback(Component.literal("[OctoPerf] stopped; writing the run"));
         return 1;
      }
   }

   private static int status(FabricClientCommandSource source) {
      FrametimeRecorder recorder = FrametimeRecorder.get();
      if (!recorder.isRunning()) {
         FrametimeStats stats = recorder.lastStats();
         source.sendFeedback(
            Component.literal(
               stats == null
                  ? "[OctoPerf] idle - no run yet (/octoperf start 30 90 baseline)"
                  : "[OctoPerf] idle - last run "
                     + recorder.label()
                     + ": "
                     + String.format(Locale.ROOT, "%.1f fps average, %.1f fps 1%% low", stats.avgFps, stats.low1Fps)
            )
         );
         source.sendFeedback(Component.literal("[OctoPerf] JFR: " + (JfrRecorder.isRunning() ? "recording" : "off")));
         return 1;
      } else {
         double remaining = recorder.remainingSeconds(System.nanoTime());
         source.sendFeedback(
            Component.literal(
               String.format(
                  Locale.ROOT,
                  "[OctoPerf] %s: %s, %.0f s left, %d frames recorded, JFR %s",
                  recorder.label(),
                  recorder.phase(),
                  remaining,
                  recorder.recordedFrames(),
                  JfrRecorder.isRunning() ? "on" : "off"
               )
            )
         );
         return 1;
      }
   }

   private static int report(FabricClientCommandSource source) {
      FrametimeRecorder recorder = FrametimeRecorder.get();
      FrametimeStats stats = recorder.lastStats();
      if (stats == null) {
         source.sendError(Component.literal("[OctoPerf] no finished run yet"));
         return 0;
      } else {
         source.sendFeedback(Component.literal("[OctoPerf] run " + recorder.label()));

         for (String line : stats.lines()) {
            source.sendFeedback(Component.literal("  " + line));
         }

         Path csv = recorder.lastCsv();
         Path summary = recorder.lastSummary();
         if (csv != null) {
            source.sendFeedback(Component.literal("  csv: " + csv.toAbsolutePath()));
         }

         if (summary != null) {
            source.sendFeedback(Component.literal("  summary: " + summary.toAbsolutePath()));
         }

         if (recorder.lastError() != null) {
            source.sendError(Component.literal("[OctoPerf] write error: " + recorder.lastError()));
         }

         return 1;
      }
   }

   private static int env(FabricClientCommandSource source) {
      Map<String, String> env = FrametimeRecorder.get().environment();
      if (env.isEmpty()) {
         env = FrametimeRecorder.get().captureNow(source.getClient());
      }

      source.sendFeedback(Component.literal("[OctoPerf] conditions"));

      for (Entry<String, String> entry : env.entrySet()) {
         source.sendFeedback(Component.literal("  " + entry.getKey() + " = " + entry.getValue()));
      }

      return 1;
   }

   private static int compare(FabricClientCommandSource source, int runs) {
      for (String line : FrametimeRecorder.get().compareRuns(runs)) {
         source.sendFeedback(Component.literal(line));
      }

      return 1;
   }

   private static int jfrStart(FabricClientCommandSource source, String label) {
      String error = JfrRecorder.start(FrametimeRecorder.get().perfDirectory(), label);
      if (error != null) {
         source.sendError(Component.literal("[OctoPerf] " + error));
         return 0;
      } else {
         source.sendFeedback(Component.literal("[OctoPerf] JFR recording started: " + label));
         return 1;
      }
   }

   private static int jfrStop(FabricClientCommandSource source) {
      Path path = JfrRecorder.stop();
      if (path == null) {
         source.sendError(Component.literal("[OctoPerf] no JFR recording is running"));
      } else {
         source.sendFeedback(Component.literal("[OctoPerf] JFR written: " + path.toAbsolutePath()));
      }

      return path == null ? 0 : 1;
   }

   private static int help(FabricClientCommandSource source) {
      source.sendFeedback(Component.literal("/octoperf start [warmupS] [durationS] [label] - frametimes only"));
      source.sendFeedback(Component.literal("/octoperf profile [warmupS] [durationS] [label] - frametimes + JFR"));
      source.sendFeedback(Component.literal("/octoperf stop | status | report | env | compare [runs]"));
      source.sendFeedback(Component.literal("/octoperf jfr start [label] | stop"));
      return 1;
   }

   private static void notifyPlayer(String text) {
      Minecraft client = Minecraft.getInstance();
      client.execute(() -> {
         Player player = client.player;
         if (player != null) {
            player.sendSystemMessage(Component.literal(text));
         }
      });
   }
}
