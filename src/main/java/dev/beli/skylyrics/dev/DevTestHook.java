package dev.beli.skylyrics.dev;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.InputConstants.Key;
import dev.beli.skylyrics.SkyLyricsClient;
import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.beli.skylyrics.gui.SkyLyricsScreen;
import dev.beli.skylyrics.lyrics.LrcParser;
import dev.beli.skylyrics.lyrics.LyricLine;
import dev.beli.skylyrics.lyrics.Lyrics;
import dev.beli.skylyrics.media.DemoSource;
import dev.beli.skylyrics.media.MediaTracker;
import dev.beli.skylyrics.media.Track;
import dev.beli.skylyrics.render.BarProbe;
import dev.beli.skylyrics.render.ScreenLayer;
import dev.beli.skylyrics.render.SkyEffects;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MusicToastDisplayState;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.gui.components.debug.DebugScreenProfile;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.sounds.SoundSource;

public final class DevTestHook {
   private final Path file = FabricLoader.getInstance().getGameDir().resolve("skylyrics-test.txt");
   private int countdown;
   private boolean wasLoading;
   private int fpsLeft;
   private final List<Integer> fpsSeen = new ArrayList<>();
   private FrameStats.Plan framesPlan;
   private long framesEnd;
   private FrameStats framesStats;
   private long lastFrameStart;
   private static volatile DevTestHook active;
   private BurstPlan.Burst burst;
   private boolean burstWaiting;
   private long burstWaitStart;
   private float lastSince = Float.NaN;
   private long burstStart;
   private int burstTaken;
   private NativeImage[] burstImages;
   private AtomicInteger burstArrived;
   private boolean holdingUse;
   private final DevKeys.HoldSchedule<KeyMapping> holds = new DevKeys.HoldSchedule<>();
   private static Double musicToastMasterBefore;
   private static Double musicToastMusicBefore;
   private static MusicToastDisplayState musicToastOptionBefore;

   public DevTestHook() {
      active = this;
   }

   public static void frame(Minecraft client) {
      DevTestHook hook = active;
      if (hook != null) {
         if (hook.holdingUse && client.level == null) {
            hook.holdingUse = false;
            client.options.keyUse.setDown(false);
         }

         hook.keepHolds(client);
         hook.timeFrame();

         try {
            hook.onFrame(client);
         } catch (RuntimeException var3) {
            SkyLyricsClient.LOG.warn("Test hook burst failed", var3);
            hook.abortBurst();
         }
      }
   }

   private void timeFrame() {
      long now = System.nanoTime();
      long before = this.lastFrameStart;
      this.lastFrameStart = now;
      if (this.framesPlan != null && before != 0L) {
         if (now >= this.framesEnd) {
            SkyLyricsClient.LOG.info(this.framesStats.line(this.framesPlan.label()));
            this.framesPlan = null;
            this.framesStats = null;
         } else {
            this.framesStats.add(now - before);
         }
      }
   }

   private void frames(String arg) {
      FrameStats.Plan plan = FrameStats.parse(arg);
      if (this.framesPlan != null) {
         SkyLyricsClient.LOG.warn("Test hook: frames {} ignored, {} is still being measured", plan.label(), this.framesPlan.label());
      } else {
         this.framesStats = new FrameStats();
         this.framesEnd = System.nanoTime() + (long)plan.seconds() * 1000000000L;
         this.framesPlan = plan;
         SkyLyricsClient.LOG.info("Test hook: measuring frames {} for {} s", plan.label(), plan.seconds());
      }
   }

   private static void memory(String arg) {
      String label = arg.strip();
      System.gc();
      System.gc();
      Runtime rt = Runtime.getRuntime();
      int mod = 0;
      Set<Thread> all = Thread.getAllStackTraces().keySet();

      for (Thread t : all) {
         if (t.getName().startsWith("SkyLyrics")) {
            mod++;
         }
      }

      SkyLyricsClient.LOG.info("Test hook: {}", FrameStats.memoryLine(label, rt.totalMemory() - rt.freeMemory(), rt.maxMemory(), mod, all.size()));
   }

   private void keepHolds(Minecraft client) {
      for (KeyMapping mapping : this.holds.expire(System.nanoTime() / 1000000L)) {
         mapping.setDown(false);
         SkyLyricsClient.LOG.info("Test hook: released {}", mapping.getName());
      }

      for (KeyMapping mapping : this.holds.held()) {
         mapping.setDown(true);
      }
   }

   private void hold(Minecraft client, String arg) {
      Boolean legacy = DevKeys.legacyUse(arg);
      if (legacy != null) {
         this.holdingUse = legacy;
         client.options.keyUse.setDown(this.holdingUse);
      } else {
         DevKeys.Hold hold = DevKeys.parseHold(arg);
         KeyMapping found = null;

         for (KeyMapping mapping : client.options.keyMappings) {
            if (mapping.getName().equals(hold.mapping())) {
               found = mapping;
               break;
            }
         }

         if (found == null) {
            SkyLyricsClient.LOG.warn("Test hook: no key mapping {}", hold.mapping());
         } else {
            if (!this.holds.held().contains(found)) {
               Key key = InputConstants.getKey(found.saveString());
               if (key.getValue() != InputConstants.UNKNOWN.getValue()) {
                  KeyMapping.click(key);
               }
            }

            this.holds.hold(found, System.nanoTime() / 1000000L, (long)hold.ms());
            found.setDown(true);
            SkyLyricsClient.LOG.info("Test hook: holding {} for {} ms", hold.mapping(), hold.ms());
         }
      }
   }

   private static void bind(Minecraft client, String arg) {
      DevKeys.Bind bind = DevKeys.parseBind(arg);

      for (KeyMapping mapping : client.options.keyMappings) {
         if (mapping.getName().equals(bind.mapping())) {
            mapping.setKey(InputConstants.getKey(bind.key()));
            KeyMapping.resetMapping();
            SkyLyricsClient.LOG.info("Test hook: {} is on {}", bind.mapping(), bind.key());
            return;
         }
      }

      SkyLyricsClient.LOG.warn("Test hook: no key mapping {}", bind.mapping());
   }

   private static void unbind(Minecraft client, String arg) {
      String name = DevKeys.mappingName(arg);

      for (KeyMapping mapping : client.options.keyMappings) {
         if (mapping.getName().equals(name)) {
            mapping.setKey(InputConstants.UNKNOWN);
            KeyMapping.resetMapping();
            SkyLyricsClient.LOG.info("Test hook: unbound {}", name);
            return;
         }
      }

      SkyLyricsClient.LOG.warn("Test hook: no key mapping {}", name);
   }

   private void startBurst(String arg, boolean atLineChange) {
      BurstPlan.Burst parsed = BurstPlan.parse(arg);
      if (this.burst != null) {
         SkyLyricsClient.LOG.warn("Test hook: a burst is already running, {} ignored", parsed.name());
      } else {
         this.burst = parsed;
         this.burstTaken = 0;
         this.burstImages = new NativeImage[parsed.count()];
         this.burstArrived = new AtomicInteger();
         this.burstWaiting = atLineChange;
         this.burstWaitStart = System.nanoTime();
         this.lastSince = Float.NaN;
         if (atLineChange) {
            SkyLyricsClient.LOG.info("Test hook: burst {} waits for the next lyric line", parsed.name());
         }
      }
   }

   private void abortBurst() {
      if (this.burstImages != null) {
         for (NativeImage image : this.burstImages) {
            if (image != null) {
               image.close();
            }
         }
      }

      this.burst = null;
      this.burstImages = null;
      this.burstWaiting = false;
   }

   private void onFrame(Minecraft client) {
      if (this.burst != null && this.burstTaken < this.burst.count()) {
         long now = System.nanoTime();
         if (this.burstWaiting) {
            float since = SkyLyricsClient.get().renderer().secondsSinceFlashStart();
            boolean changed = BurstPlan.lineChanged(this.lastSince, since);
            this.lastSince = since;
            if (!changed) {
               if (BurstPlan.gaveUp(now - this.burstWaitStart)) {
                  SkyLyricsClient.LOG.warn("Test hook: burst {} gave up, the lyrics did not move to a new line in 10 s", this.burst.name());
                  this.burst = null;
                  this.burstImages = null;
                  this.burstWaiting = false;
               }

               return;
            }

            this.burstWaiting = false;
         }

         if (this.burstTaken == 0) {
            this.burstStart = now;
            SkyLyricsClient.LOG
               .info("Test hook: burst {} starts, {} frames every {} ms", new Object[]{this.burst.name(), this.burst.count(), this.burst.everyMs()});
         }

         if (BurstPlan.due(this.burstTaken, now - this.burstStart, this.burst.everyMs())) {
            this.grabFrame(client, this.burstTaken++);
         }
      }
   }

   private void grabFrame(Minecraft client, int index) {
      NativeImage[] images = this.burstImages;
      AtomicInteger arrived = this.burstArrived;
      BurstPlan.Burst mine = this.burst;
      Consumer<NativeImage> keep = image -> {
         images[index] = image;
         if (arrived.incrementAndGet() == mine.count()) {
            writeBurst(client.gameDirectory.toPath().resolve("screenshots"), mine, images);
         }
      };
      Screenshot.takeScreenshot(client.gameRenderer.mainRenderTarget(), keep);
      if (index == mine.count() - 1) {
         this.burst = null;
      }
   }

   private static void writeBurst(Path dir, BurstPlan.Burst done, NativeImage[] images) {
      Thread writer = new Thread(() -> {
         int written = 0;

         try {
            Files.createDirectories(dir);

            for (int i = 0; i < images.length; i++) {
               try {
                  images[i].writeToFile(dir.resolve(BurstPlan.fileName(done.name(), i) + ".png"));
                  written++;
               } catch (IOException var12) {
                  SkyLyricsClient.LOG.warn("Test hook: could not write burst frame {}", i, var12);
               } finally {
                  images[i].close();
               }
            }
         } catch (IOException var14) {
            SkyLyricsClient.LOG.warn("Test hook: could not create {}", dir, var14);

            for (NativeImage image : images) {
               image.close();
            }
         }

         SkyLyricsClient.LOG.info("Test hook: burst {} wrote {} of {} files to {}", new Object[]{done.name(), written, images.length, dir});
      }, "skylyrics-burst-writer");
      writer.setDaemon(true);
      writer.start();
   }

   public static boolean enabled() {
      return TestHookSwitch.enabled();
   }

   public void tick(Minecraft client) {
      this.keepHolds(client);
      boolean loadingNow = loading(client);
      if (this.wasLoading && !loadingNow) {
         SkyLyricsClient.LOG.info("Test hook: resources reloaded");
      }

      this.wasLoading = loadingNow;
      if (this.fpsLeft > 0 && --this.fpsLeft % 20 == 0) {
         this.fpsSeen.add(client.getFps());
         if (this.fpsLeft == 0) {
            List<Integer> seen = this.fpsSeen.subList(1, this.fpsSeen.size());
            SkyLyricsClient.LOG
               .info(
                  "Test hook: fps average {} lowest {} over {}s",
                  new Object[]{
                     seen.stream().mapToInt(Integer::intValue).average().orElse(0.0), seen.stream().mapToInt(Integer::intValue).min().orElse(0), seen.size()
                  }
               );
         }
      }

      if (--this.countdown <= 0) {
         this.countdown = 10;
         if (Files.exists(this.file)) {
            List<String> lines;
            try {
               lines = Files.readAllLines(this.file);
               Files.delete(this.file);
            } catch (IOException var7) {
               SkyLyricsClient.LOG.warn("Test hook could not read {}", this.file, var7);
               return;
            }

            for (String line : lines) {
               String trimmed = line.strip();
               if (!trimmed.isEmpty()) {
                  this.run(client, trimmed);
               }
            }
         }
      }
   }

   private static void lines(Minecraft client, String arg) {
      swapLyrics(LrcParser.parseSynced(TimedLrc.of(arg, 4000, DemoSource.TRACK.lengthMs())));
   }

   private static void romaji(String arg) {
      Lyrics shown = SkyLyricsClient.get().lyrics().lyrics();
      String[] parts = arg.isBlank() ? new String[0] : arg.strip().split("\\s*\\|\\s*");
      List<LyricLine> lines = new ArrayList<>();
      int next = 0;

      for (LyricLine line : shown.lines()) {
         String romaji = parts.length != 0 && !line.isBreak() ? parts[next++ % parts.length] : "";
         lines.add(new LyricLine(line.timeMs(), line.text(), romaji));
      }

      swapLyrics(new Lyrics(lines, shown.synced(), shown.instrumental()));
   }

   private static void fastLines(String arg) {
      String[] stepAndLines = arg.split("\\s+", 2);
      swapLyrics(
         LrcParser.parseSynced(TimedLrc.of(stepAndLines.length > 1 ? stepAndLines[1] : "", Integer.parseInt(stepAndLines[0]), DemoSource.TRACK.lengthMs()))
      );
   }

   private static void plain(String arg) {
      swapLyrics(LrcParser.parsePlain(String.join("\n", arg.split("\\s*\\|\\s*")), DemoSource.TRACK.lengthMs()));
   }

   private static void swapLyrics(Lyrics lyrics) {
      SkyLyricsClient.get().lyrics().swapLyricsForTest(lyrics);
   }

   private static double scrollX(String arg) {
      String[] xy = arg.strip().split("\\s+");
      return xy.length > 1 ? Double.parseDouble(xy[0]) : 0.0;
   }

   private static double scrollY(String arg) {
      String[] xy = arg.strip().split("\\s+");
      return Double.parseDouble(xy[xy.length > 1 ? 1 : 0]);
   }

   private static void seek(String arg) {
      MediaTracker tracker = SkyLyricsClient.get().tracker();
      if (!"demo".equals(tracker.track().player())) {
         SkyLyricsClient.LOG.warn("Test hook: seek needs the demo song");
      } else {
         long target = SeekArg.targetMs(arg.strip(), tracker.positionMs(), DemoSource.TRACK.lengthMs());
         tracker.seek(target);
         SkyLyricsClient.LOG.info("Test hook: seeking to {} s", String.format(Locale.ROOT, "%.2f", (double)target / 1000.0));
      }
   }

   private static void music(String arg) {
      String tracker = arg.strip();

      boolean play = switch (tracker) {
         case "play" -> true;
         case "pause" -> false;
         default -> throw new IllegalArgumentException("music needs play or pause: '" + arg + "'");
      };
      MediaTracker tracker = SkyLyricsClient.get().tracker();
      if (tracker.playing() == play) {
         SkyLyricsClient.LOG.info("Test hook: the music is already {}", play ? "playing" : "paused");
      } else {
         tracker.playPause();
         SkyLyricsClient.LOG.info("Test hook: music {} sent", play ? "play" : "pause");
      }
   }

   private static void where() {
      SkyLyricsClient mod = SkyLyricsClient.get();
      Track track = mod.tracker().track();
      long position = mod.tracker().positionMs();
      Lyrics lyrics = mod.lyrics().lyrics();
      int index = lyrics.indexAt(position + SkyLyricsConfig.get().offsetFor(track) + 150L);
      LyricLine line = lyrics.get(index);
      SkyLyricsClient.LOG
         .info(
            "Test hook: at {} s, line {} '{}'",
            new Object[]{String.format(Locale.ROOT, "%.2f", (double)position / 1000.0), index, line == null ? "" : line.text()}
         );
   }

   private static void option(Minecraft client, String arg) {
      VideoOption.Setting setting = VideoOption.parse(arg);
      Options options = client.options;
      switch (setting.kind()) {
         case RENDER_DISTANCE:
            options.renderDistance().set(setting.chunks());
            SkyLyricsClient.LOG
               .info("Test hook: option renderDistance is now {} (drawn {})", options.renderDistance().get(), options.getEffectiveRenderDistance());
            break;
         case CLOUDS:
            options.cloudStatus().set(CloudStatus.valueOf(setting.clouds()));
            SkyLyricsClient.LOG.info("Test hook: option clouds is now {}", options.cloudStatus().get());
            break;
         case CLOUD_RANGE:
            options.cloudRange().set(setting.chunks());
            SkyLyricsClient.LOG.info("Test hook: option cloudRange is now {}", options.cloudRange().get());
      }
   }

   private static void pack(Minecraft client, String arg) {
      PackArg.Pack pack = PackArg.parse(arg);
      PackRepository repository = client.getResourcePackRepository();
      if (!repository.isAvailable(pack.id())) {
         SkyLyricsClient.LOG.warn("Test hook: pack {} ignored (no such pack; there are {})", pack.id(), repository.getAvailableIds());
      } else {
         boolean changed = pack.on() ? repository.addPack(pack.id()) : repository.removePack(pack.id());
         if (changed) {
            client.options.updateResourcePacks(repository);
         }

         SkyLyricsClient.LOG
            .info("Test hook: pack {} is now {}{}", new Object[]{pack.id(), pack.on() ? "on" : "off", changed ? ", reloading" : " (it was already)"});
      }
   }

   private static boolean loading(Minecraft client) {
      return client.gui.overlay() != null;
   }

   private static void set(String arg) {
      // $VF: Couldn't be decompiled
      // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
      // java.lang.NullPointerException: Cannot invoke "org.jetbrains.java.decompiler.struct.gen.VarType.isGeneric()" because "newRet" is null
      //   at org.jetbrains.java.decompiler.modules.decompiler.exps.InvocationExprent.getInferredExprType(InvocationExprent.java:634)
      //   at org.jetbrains.java.decompiler.modules.decompiler.exps.InvocationExprent.getInferredExprType(InvocationExprent.java:503)
      //   at org.jetbrains.java.decompiler.modules.decompiler.exps.InvocationExprent.getInferredExprType(InvocationExprent.java:339)
      //   at org.jetbrains.java.decompiler.modules.decompiler.exps.InvocationExprent.getInferredExprType(InvocationExprent.java:339)
      //   at org.jetbrains.java.decompiler.modules.decompiler.exps.InvocationExprent.getInferredExprType(InvocationExprent.java:339)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.getCastedExprent(ExprProcessor.java:966)
      //   at org.jetbrains.java.decompiler.modules.decompiler.exps.AssignmentExprent.toJava(AssignmentExprent.java:154)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.listToJava(ExprProcessor.java:895)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.BasicBlockStatement.toJava(BasicBlockStatement.java:90)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:241)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:254)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:254)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.IfStatement.toJava(IfStatement.java:254)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.SequenceStatement.toJava(SequenceStatement.java:107)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.CatchStatement.toJava(CatchStatement.java:166)
      //   at org.jetbrains.java.decompiler.modules.decompiler.ExprProcessor.jmpWrapper(ExprProcessor.java:833)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.SequenceStatement.toJava(SequenceStatement.java:107)
      //   at org.jetbrains.java.decompiler.modules.decompiler.stats.RootStatement.toJava(RootStatement.java:36)
      //   at org.jetbrains.java.decompiler.main.ClassWriter.writeMethod(ClassWriter.java:1283)
      //
      // Bytecode:
      // 00: aload 0
      // 01: ldc_w "\\s+"
      // 04: bipush 2
      // 05: invokevirtual java/lang/String.split (Ljava/lang/String;I)[Ljava/lang/String;
      // 08: astore 1
      // 09: aload 1
      // 0a: arraylength
      // 0b: bipush 1
      // 0c: if_icmple 15
      // 0f: aload 1
      // 10: bipush 1
      // 11: aaload
      // 12: goto 18
      // 15: ldc_w ""
      // 18: astore 2
      // 19: ldc_w dev/beli/skylyrics/config/SkyLyricsConfig
      // 1c: aload 1
      // 1d: bipush 0
      // 1e: aaload
      // 1f: invokevirtual java/lang/Class.getField (Ljava/lang/String;)Ljava/lang/reflect/Field;
      // 22: astore 3
      // 23: aload 3
      // 24: invokevirtual java/lang/reflect/Field.getType ()Ljava/lang/Class;
      // 27: astore 4
      // 29: aload 4
      // 2b: getstatic java/lang/Boolean.TYPE Ljava/lang/Class;
      // 2e: if_acmpne 3d
      // 31: aload 2
      // 32: invokestatic java/lang/Boolean.parseBoolean (Ljava/lang/String;)Z
      // 35: invokestatic java/lang/Boolean.valueOf (Z)Ljava/lang/Boolean;
      // 38: astore 5
      // 3a: goto 93
      // 3d: aload 4
      // 3f: getstatic java/lang/Integer.TYPE Ljava/lang/Class;
      // 42: if_acmpne 51
      // 45: aload 2
      // 46: invokestatic java/lang/Integer.parseInt (Ljava/lang/String;)I
      // 49: invokestatic java/lang/Integer.valueOf (I)Ljava/lang/Integer;
      // 4c: astore 5
      // 4e: goto 93
      // 51: aload 4
      // 53: getstatic java/lang/Float.TYPE Ljava/lang/Class;
      // 56: if_acmpne 65
      // 59: aload 2
      // 5a: invokestatic java/lang/Float.parseFloat (Ljava/lang/String;)F
      // 5d: invokestatic java/lang/Float.valueOf (F)Ljava/lang/Float;
      // 60: astore 5
      // 62: goto 93
      // 65: aload 4
      // 67: invokevirtual java/lang/Class.isEnum ()Z
      // 6a: ifeq 8d
      // 6d: aload 4
      // 6f: invokevirtual java/lang/Class.getEnumConstants ()[Ljava/lang/Object;
      // 72: invokestatic java/util/Arrays.stream ([Ljava/lang/Object;)Ljava/util/stream/Stream;
      // 75: aload 2
      // 76: invokedynamic test (Ljava/lang/String;)Ljava/util/function/Predicate; bsm=java/lang/invoke/LambdaMetafactory.metafactory (Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite; args=[ (Ljava/lang/Object;)Z, dev/beli/skylyrics/dev/DevTestHook.lambda$set$0 (Ljava/lang/String;Ljava/lang/Object;)Z, (Ljava/lang/Object;)Z ]
      // 7b: invokeinterface java/util/stream/Stream.filter (Ljava/util/function/Predicate;)Ljava/util/stream/Stream; 2
      // 80: invokeinterface java/util/stream/Stream.findFirst ()Ljava/util/Optional; 1
      // 85: invokevirtual java/util/Optional.orElseThrow ()Ljava/lang/Object;
      // 88: astore 5
      // 8a: goto 93
      // 8d: aload 2
      // 8e: invokestatic dev/beli/skylyrics/dev/SetValue.string (Ljava/lang/String;)Ljava/lang/String;
      // 91: astore 5
      // 93: aload 3
      // 94: invokestatic dev/beli/skylyrics/config/SkyLyricsConfig.get ()Ldev/beli/skylyrics/config/SkyLyricsConfig;
      // 97: aload 5
      // 99: invokevirtual java/lang/reflect/Field.set (Ljava/lang/Object;Ljava/lang/Object;)V
      // 9c: goto b1
      // 9f: astore 3
      // a0: new java/lang/IllegalArgumentException
      // a3: dup
      // a4: aload 1
      // a5: bipush 0
      // a6: aaload
      // a7: invokedynamic makeConcatWithConstants (Ljava/lang/String;)Ljava/lang/String; bsm=java/lang/invoke/StringConcatFactory.makeConcatWithConstants (Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/invoke/CallSite; args=[ "no config field \u0001" ]
      // ac: aload 3
      // ad: invokespecial java/lang/IllegalArgumentException.<init> (Ljava/lang/String;Ljava/lang/Throwable;)V
      // b0: athrow
      // b1: return
   }

   private static int keyCode(String name) {
      char first = name.charAt(0);
      if (name.length() == 1 && first >= 'a' && first <= 'z') {
         return 65 + (first - 97);
      } else if (name.length() == 1) {
         int digit = first - '0';
         return 48 + digit;
      } else if (first == 'f' && Character.isDigit(name.charAt(1))) {
         int n = Integer.parseInt(name.substring(1));
         return n <= 12 ? 290 + n - 1 : 302 + n - 13;
      } else {
         return switch (name) {
            case "space" -> 32;
            case "escape" -> 256;
            case "enter" -> 257;
            case "tab" -> 258;
            case "backspace" -> 259;
            case "insert" -> 260;
            case "delete" -> 261;
            case "right" -> 262;
            case "left" -> 263;
            case "down" -> 264;
            case "up" -> 265;
            case "page_up" -> 266;
            case "page_down" -> 267;
            case "home" -> 268;
            case "end" -> 269;
            default -> throw new IllegalArgumentException("unknown key " + name);
         };
      }
   }

   private static Screen currentScreen(Minecraft client) {
      return client.gui.screen();
   }

   private static CharacterEvent charEvent(int codepoint, int modifiers) {
      return new CharacterEvent(codepoint);
   }

   private static void showScreen(Minecraft client, Screen screen) {
      client.gui.setScreen(screen);
   }

   private static void leaveWorld(Minecraft client) {
      client.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE);
   }

   private static void joinWorld(Minecraft client, String folder) {
      if (folder.isEmpty()) {
         SkyLyricsClient.LOG.warn("Test hook: join needs a world folder name");
      } else if (client.level == null && client.getSingleplayerServer() == null) {
         if (!client.getLevelSource().levelExists(folder)) {
            SkyLyricsClient.LOG.warn("Test hook: join {} ignored (no such world folder)", folder);
         } else {
            client.createWorldOpenFlows().openWorld(folder, () -> {
               SkyLyricsClient.LOG.warn("Test hook: join {} was cancelled or failed", folder);
               showScreen(client, new TitleScreen());
            });
         }
      } else {
         SkyLyricsClient.LOG.info("Test hook: join {} ignored (already in a world)", folder);
      }
   }

   private static void musicToast(Minecraft client, boolean off) {
      ToastManager toasts = client.gui.toastManager();
      OptionInstance<Double> master = client.options.getSoundSourceOptionInstance(SoundSource.MASTER);
      OptionInstance<Double> music = client.options.getSoundSourceOptionInstance(SoundSource.MUSIC);
      OptionInstance<MusicToastDisplayState> toastOption = client.options.musicToast();
      if (off) {
         client.getMusicManager().stopPlaying();
         toasts.setMusicToastDisplayState(MusicToastDisplayState.NEVER);
         if (musicToastOptionBefore != null) {
            toastOption.set(musicToastOptionBefore);
            musicToastOptionBefore = null;
         }

         if (musicToastMusicBefore != null) {
            music.set(musicToastMusicBefore);
            musicToastMusicBefore = null;
         }

         if (musicToastMasterBefore != null) {
            master.set(musicToastMasterBefore);
            musicToastMasterBefore = null;
         }
      } else {
         if (musicToastMasterBefore == null) {
            musicToastMasterBefore = master.get();
            musicToastMusicBefore = music.get();
            musicToastOptionBefore = toastOption.get();
         }

         master.set(1.0);
         music.set(1.0);
         toastOption.set(MusicToastDisplayState.PAUSE_AND_TOAST);
         toasts.setMusicToastDisplayState(MusicToastDisplayState.PAUSE_AND_TOAST);
         client.getMusicManager().startPlaying(client.getSituationalMusic());
         toasts.showNowPlayingToast();
         SkyLyricsClient.LOG.info("Test hook: musictoast song {}", client.getMusicManager().getCurrentMusicTranslationKey());
      }
   }

   private static void debugScreen(Minecraft client, boolean on) {
      client.debugEntries.setOverlayVisible(on);
   }

   private static void pinDebugLine(Minecraft client, String name, boolean always) {
      Identifier id = Identifier.withDefaultNamespace(name);
      if (DebugScreenEntries.getEntry(id) == null) {
         SkyLyricsClient.LOG.warn("Test hook: debug pin {} ignored (F3 has no such line)", name);
      } else {
         DebugScreenEntryStatus usual = DebugScreenEntries.PROFILES.get(DebugScreenProfile.DEFAULT).getOrDefault(id, DebugScreenEntryStatus.NEVER);
         client.debugEntries.setStatus(id, always ? DebugScreenEntryStatus.ALWAYS_ON : usual);
      }
   }

   private void run(Minecraft client, String line) {
      String[] parts = line.split("\\s+", 2);
      String arg = parts.length > 1 ? parts[1] : "";
      SkyLyricsClient.LOG.info("Test hook: {}", line);

      try {
         String e = parts[0];
         switch (e) {
            case "look":
               String[] angles = arg.split("\\s+");
               if (client.player != null) {
                  client.player.setYRot(Float.parseFloat(angles[0]));
                  client.player.setXRot(Float.parseFloat(angles[1]));
               }
               break;
            case "gui": {
               SkyLyricsScreen screen = new SkyLyricsScreen(null);
               client.gui.setScreen(screen);
               if (!arg.isEmpty()) {
                  screen.selectTab(Integer.parseInt(arg));
               }
               break;
            }
            case "preview": {
               if (client.gui.screen() instanceof SkyLyricsScreen screen) {
                  screen.setPreview(true);
               }
               break;
            }
            case "close":
               client.gui.setScreen(null);
               break;
            case "screen":
               try {
                  client.gui.setScreen((Screen)Class.forName(arg).getConstructor(Screen.class).newInstance(client.gui.screen()));
                  break;
               } catch (ReflectiveOperationException var12) {
                  throw new IllegalStateException(var12);
               }
            case "title":
               client.gui.setScreen(new TitleScreen());
               break;
            case "search": {
               if (client.gui.screen() instanceof SkyLyricsScreen screen) {
                  screen.search(arg);
               }
               break;
            }
            case "scroll":
               if (client.gui.screen() != null) {
                  client.gui
                     .screen()
                     .mouseScrolled(
                        (double)client.getWindow().getGuiScaledWidth() / 2.0, (double)client.getWindow().getGuiScaledHeight() / 2.0, scrollX(arg), scrollY(arg)
                     );
               }
               break;
            case "click":
               String[] xyx = arg.split("\\s+");
               if (client.gui.screen() != null) {
                  MouseButtonEvent ex = new MouseButtonEvent(Double.parseDouble(xyx[0]), Double.parseDouble(xyx[1]), new MouseButtonInfo(0, 0));
                  client.gui.screen().mouseClicked(ex, false);
                  client.gui.screen().mouseReleased(ex);
               }
               break;
            case "key": {
               DevKeys.Key keyx = DevKeys.parse(arg);
               Screen screen = currentScreen(client);
               if (screen == null) {
                  SkyLyricsClient.LOG.info("Test hook: no screen is open, key not sent");
               } else {
                  int typed = DevKeys.charFor(keyx);
                  int code = keyCode(keyx.name());
                  int mods = DevKeys.glfwModifiers(keyx);
                  screen.keyPressed(new KeyEvent(code, 0, mods));
                  if (typed != 0) {
                     screen.charTyped(charEvent(typed, mods));
                  }

                  screen.keyReleased(new KeyEvent(code, 0, mods));
                  SkyLyricsClient.LOG.info("Test hook: sent key {} to {}", arg, screen.getClass().getSimpleName());
               }
               break;
            }
            case "keydown":
            case "keyup": {
               boolean down = parts[0].equals("keydown");
               DevKeys.Key key = DevKeys.parse(arg);
               Screen screen = currentScreen(client);
               if (screen == null) {
                  SkyLyricsClient.LOG.info("Test hook: no screen is open, key not sent");
               } else {
                  int code = keyCode(key.name());
                  KeyEvent event = new KeyEvent(code, 0, DevKeys.glfwModifiers(key));
                  if (down) {
                     screen.keyPressed(event);
                  } else {
                     screen.keyReleased(event);
                  }

                  SkyLyricsClient.LOG.info("Test hook: sent key {} {} to {}", new Object[]{parts[0], arg, screen.getClass().getSimpleName()});
               }
               break;
            }
            case "type": {
               Screen screen = currentScreen(client);
               if (screen == null) {
                  SkyLyricsClient.LOG.info("Test hook: no screen is open, text not sent");
               } else {
                  arg.codePoints().forEach(c -> screen.charTyped(charEvent(c, 0)));
                  SkyLyricsClient.LOG.info("Test hook: typed {} characters into {}", arg.codePointCount(0, arg.length()), screen.getClass().getSimpleName());
               }
               break;
            }
            case "pause":
               if (client.level == null || client.player == null) {
                  SkyLyricsClient.LOG.info("Test hook: pause ignored (not in a world)");
               } else if (currentScreen(client) != null) {
                  SkyLyricsClient.LOG.info("Test hook: pause ignored (a screen is already open)");
               } else {
                  showScreen(client, new PauseScreen(!arg.equals("nomenu")));
               }
               break;
            case "quit":
               if (client.level == null) {
                  SkyLyricsClient.LOG.info("Test hook: quit ignored (not in a world)");
               } else {
                  leaveWorld(client);
               }
               break;
            case "join":
               joinWorld(client, arg);
               break;
            case "inventory":
               if (client.level != null && client.player != null) {
                  showScreen(client, new InventoryScreen(client.player));
               } else {
                  SkyLyricsClient.LOG.info("Test hook: inventory ignored (not in a world)");
               }
               break;
            case "chat":
               if (client.level == null || client.player == null) {
                  SkyLyricsClient.LOG.info("Test hook: chat ignored (not in a world)");
               } else if (currentScreen(client) != null) {
                  SkyLyricsClient.LOG.info("Test hook: chat ignored (a screen is already open)");
               } else {
                  showScreen(client, new ChatScreen("", false));
               }
               break;
            case "burst":
               this.startBurst(arg, false);
               break;
            case "burstat":
               this.startBurst(arg, true);
               break;
            case "seek":
               seek(arg);
               break;
            case "song":
               String[] song = SongArg.parse(arg);
               DemoSource.renameForTest(song[0], song[1]);
               SkyLyricsClient.LOG.info("Test hook: the demo song is now '{}' by '{}'", song[0], song[1]);
               break;
            case "songlength":
               long ms = Math.round(Double.parseDouble(arg.strip()) * 1000.0);
               DemoSource.lengthForTest(ms);
               SkyLyricsClient.LOG.info("Test hook: the demo song's length is now {} s", String.format(Locale.ROOT, "%.1f", (double)Math.max(0L, ms) / 1000.0));
               break;
            case "songcover":
               String file = arg.strip();
               DemoSource.coverForTest(file.isEmpty() ? "" : client.gameDirectory.toPath().resolve(file).toUri().toString());
               SkyLyricsClient.LOG.info("Test hook: the demo song's cover is now '{}'", file);
               break;
            case "where":
               where();
               break;
            case "shaders":
               SkyLyricsClient.LOG.info("Test hook: shaders {}", ScreenLayer.shadersOn() ? "on" : "off");
               break;
            case "music":
               music(arg);
               break;
            case "meteor":
               String[] a = arg.isBlank() ? new String[0] : arg.split("\\s+");
               float yaw = a.length > 0 ? Float.parseFloat(a[0]) : (client.player != null ? client.player.getYRot() : 0.0F);
               float elev = a.length > 1 ? Float.parseFloat(a[1]) : SkyEffects.meteorElevFor(client.player != null ? client.player.getXRot() : 0.0F);
               SkyLyricsClient.LOG.info("Test hook: {}", SkyLyricsClient.get().sky().startMeteor(yaw, elev));
               break;
            case "barprobe":
               BarProbe.request();
               SkyLyricsClient.LOG.info("Test hook: barprobe waits for the next top bar lyric frame");
               break;
            case "hover": {
               String[] xy = arg.split("\\s+");
               Screen screen = currentScreen(client);
               if (screen == null) {
                  SkyLyricsClient.LOG.info("Test hook: no screen is open, mouse not moved");
               } else {
                  screen.mouseMoved(Double.parseDouble(xy[0]), Double.parseDouble(xy[1]));
                  SkyLyricsClient.LOG.info("Test hook: mouse moved over {}", screen.getClass().getSimpleName());
               }
               break;
            }
            case "press": {
               Screen screen = client.gui.screen();
               AbstractButton button = screen == null ? null : screen.children().stream().filter(c -> {
                  if (c instanceof AbstractButton b && b.getMessage().getString().contains(arg)) {
                     return true;
                  }

                  return false;
               }).map(c -> (AbstractButton)c).findFirst().orElseThrow(() -> new IllegalArgumentException("no button " + arg));
               button.onPress(new MouseButtonEvent((double)(button.getX() + 1), (double)(button.getY() + 1), new MouseButtonInfo(0, 0)));
               break;
            }
            case "hud":
               if (client.gui.hud.isHidden() != arg.equals("off")) {
                  client.gui.hud.toggle();
               }
               break;
            case "view":
               client.options.setCameraType(CameraType.values()[Integer.parseInt(arg)]);
               break;
            case "lang":
               client.getLanguageManager().setSelected(arg);
               client.options.languageCode = arg;
               client.reloadResourcePacks();
               break;
            case "reload":
               client.reloadResourcePacks();
               break;
            case "unicode":
               client.options.forceUnicodeFont().set(PackArg.onOff(arg));
               SkyLyricsClient.LOG.info("Test hook: Force Unicode Font is now {}", client.options.forceUnicodeFont().get() ? "on" : "off");
               break;
            case "pack":
               pack(client, arg);
               break;
            case "guiscale":
               client.options.guiScale().set(Integer.parseInt(arg));
               client.resizeGui();
               break;
            case "resize":
               Matcher size = Pattern.compile("(\\d{3,5})x(\\d{3,5})( stale)?").matcher(arg.strip());
               if (size.matches()) {
                  client.getWindow().setWindowed(Integer.parseInt(size.group(1)), Integer.parseInt(size.group(2)));
                  if (size.group(3) == null) {
                     client.framebufferSizeChanged();
                  }
               } else {
                  SkyLyricsClient.LOG.warn("Test hook: resize {} ignored (a size looks like 1280x720)", arg);
               }
               break;
            case "cmd":
               MinecraftServer server = client.getSingleplayerServer();
               if (server != null) {
                  server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), arg));
               }
               break;
            case "debug":
               String[] words = arg.split("\\s+", 2);
               String button = words[0];
               switch (button) {
                  case "fps":
                     client.getDebugOverlay().toggleFpsCharts();
                     return;
                  case "net":
                     client.getDebugOverlay().toggleNetworkCharts();
                     return;
                  case "pie":
                     client.getDebugOverlay().toggleProfilerChart();
                     return;
                  case "pin":
                  case "unpin":
                     pinDebugLine(client, words.length > 1 ? words[1] : "", words[0].equals("pin"));
                     return;
                  default:
                     debugScreen(client, arg.equals("on"));
                     return;
               }
            case "musictoast":
               musicToast(client, arg.equals("off"));
               break;
            case "use":
               KeyMapping.click(InputConstants.getKey(client.options.keyUse.saveString()));
               break;
            case "hold":
               this.hold(client, arg);
               break;
            case "unbind":
               unbind(client, arg);
               break;
            case "bind":
               bind(client, arg);
               break;
            case "attack":
               client.options.keyAttack.setDown(arg.equals("on"));
               break;
            case "set":
               set(arg);
               break;
            case "option":
               option(client, arg);
               break;
            case "lines":
               lines(client, arg);
               break;
            case "romaji":
               romaji(arg);
               break;
            case "fastlines":
               fastLines(arg);
               break;
            case "plain":
               plain(arg);
               break;
            case "uncap":
               client.options.enableVsync().set(false);
               client.options.framerateLimit().set(260);
               client.options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED);
               break;
            case "frames":
               this.frames(arg);
               break;
            case "memory":
               memory(arg);
               break;
            case "fps":
               this.fpsSeen.clear();
               this.fpsLeft = ((arg.isEmpty() ? 5 : Integer.parseInt(arg)) + 1) * 20;
               break;
            case "shot":
               Screenshot.grab(
                  client.gameDirectory,
                  arg + ".png",
                  client.gameRenderer.mainRenderTarget(),
                  1,
                  message -> SkyLyricsClient.LOG.info("Test hook: {}", message.getString())
               );
               break;
            default:
               SkyLyricsClient.LOG.warn("Test hook: unknown command {}", parts[0]);
         }
      } catch (RuntimeException var13) {
         SkyLyricsClient.LOG.warn("Test hook command failed: {}", line, var13);
      }
   }
}
