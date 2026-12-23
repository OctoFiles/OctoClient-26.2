package dev.beli.skylyrics.media;

import dev.beli.skylyrics.Tr;
import dev.beli.skylyrics.util.LogText;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MacMediaSource implements MediaSource {
   private static final Logger LOG = LoggerFactory.getLogger("SkyLyrics");
   private static final String OSASCRIPT = "/usr/bin/osascript";
   private static final long WAIT_MS = 3000L;
   private static final long GIVE_UP_NS = 60000000000L;
   private static final long RETRY_NS = 15000000000L;
   private static final int MAX_FAILS = 3;
   private static final long GIVE_UP_RETRY_NS = 120000000000L;
   private static final long RUNNING_TTL_NS = 3000000000L;
   static final long RUNNING_QUIET_TTL_NS = 15000000000L;
   private static final long MIN_POLL_NS = 900000000L;
   static final long QUIET_POLL_NS = 15000000000L;
   private static final int NOT_ALLOWED = -1743;
   private static final int NEEDS_CONSENT = -1744;
   private static final int TIMED_OUT = -1712;
   static final int ANSWER_LIMIT_S = 2;
   private static final long FROZEN_NS = 5000000000L;
   static final long HOLD_NS = 10000000000L;
   private static final List<Integer> HARMLESS = List.of(-600, -609, -1712, -1728);
   private static final List<String> MAIN = List.of(
      "on run argv",
      "\tset out to \"\"",
      "\trepeat with i from 1 to (count of argv) by 2",
      "\t\tset appName to item i of argv",
      "\t\tset isOpen to false",
      "\t\ttry",
      "\t\t\tset isOpen to running of application appName",
      "\t\tend try",
      "\t\tif isOpen then",
      "\t\t\tset rec to appName",
      "\t\t\ttry",
      "\t\t\t\tset fields to run script (item (i + 1) of argv)",
      "\t\t\t\trepeat with v in fields",
      "\t\t\t\t\tset rec to rec & tab & my clean(contents of v)",
      "\t\t\t\tend repeat",
      "\t\t\ton error msg number num",
      "\t\t\t\tset rec to appName & tab & \"error\" & tab & num & tab & my clean(msg)",
      "\t\t\tend try",
      "\t\t\tset out to out & rec & linefeed",
      "\t\tend if",
      "\tend repeat",
      "\treturn out",
      "end run",
      "on clean(v)",
      "\tif v is missing value then return \"\"",
      "\tset v to v as text",
      "\tset saved to AppleScript's text item delimiters",
      "\trepeat with c in {tab, return, linefeed}",
      "\t\tset AppleScript's text item delimiters to contents of c",
      "\t\tset parts to text items of v",
      "\t\tset AppleScript's text item delimiters to \" \"",
      "\t\tset v to parts as text",
      "\tend repeat",
      "\tset AppleScript's text item delimiters to saved",
      "\treturn v",
      "end clean"
   );
   private static final String SPOTIFY_READ = "if not (running of application \"Spotify\") then return {\"quit\"}\ntell application \"Spotify\"\n\tset p to player state\n\tif p is playing then\n\t\tset s to \"playing\"\n\telse if p is paused then\n\t\tset s to \"paused\"\n\telse\n\t\treturn {\"stopped\"}\n\tend if\n\tset t to current track\n\tset d to \"\"\n\tset pos to \"\"\n\tset n to \"\"\n\tset ar to \"\"\n\tset al to \"\"\n\tset art to \"\"\n\tset u to \"\"\n"
      + field("d", "duration of t")
      + field("pos", "player position")
      + field("n", "name of t")
      + field("ar", "artist of t")
      + field("al", "album of t")
      + field("art", "artwork url of t")
      + field("u", "spotify url of t")
      + "\treturn {s, d, pos, n, ar, al, art, u}\nend tell";
   private static final String MUSIC_READ = "if not (running of application \"Music\") then return {\"quit\"}\ntell application \"Music\"\n\tset p to player state\n\tif p is paused then\n\t\tset s to \"paused\"\n\telse if p is stopped then\n\t\treturn {\"stopped\"}\n\telse\n\t\tset s to \"playing\"\n\tend if\n\tset t to current track\n\tset d to 0\n\tset pos to 0\n\tset n to \"\"\n\tset ar to \"\"\n\tset al to \"\"\n\tset streamLine to \"\"\n"
      + field("d", "duration of t")
      + field("pos", "player position")
      + field("n", "name of t")
      + field("ar", "artist of t")
      + field("al", "album of t")
      + field("streamLine", "current stream title")
      + "\treturn {s, d, pos, n, ar, al, \"\", \"\", streamLine}\nend tell";
   static final MacMediaSource.App SPOTIFY = new MacMediaSource.App("Spotify", "spotify", "Spotify", 1L, SPOTIFY_READ);
   static final MacMediaSource.App MUSIC = new MacMediaSource.App("Music", "apple music", "Apple Music", 1000L, MUSIC_READ);
   private static final List<MacMediaSource.App> APPS = List.of(SPOTIFY, MUSIC);
   private final Supplier<String> preferredPlayer;
   private final MacMediaSource.Runner runner;
   private final long minPollNs;
   private final Predicate<MacMediaSource.App> running;
   private final BooleanSupplier looking;
   private final LongSupplier clock;
   private boolean wasLooking = true;
   @Nullable
   private volatile MacMediaSource.Run pending;
   private long pendingSince;
   private long ranFromNs;
   private long ranToNs;
   private long lastReadAt;
   private volatile int fails;
   private volatile long retryAt;
   private final Map<MacMediaSource.App, Long> deniedUntil = new ConcurrentHashMap<>();
   private final Set<MacMediaSource.App> answered = ConcurrentHashMap.newKeySet();
   private final Map<MacMediaSource.App, Long> frozenUntil = new ConcurrentHashMap<>();
   private final Map<MacMediaSource.App, MacMediaSource.Seen> seen = new ConcurrentHashMap<>();
   private String retryError = "";
   private String loggedError = "";
   private MacMediaSource.Answer last = MacMediaSource.Answer.EMPTY;
   private long lastAt;
   private volatile boolean haveLast;
   @Nullable
   private MacMediaSource.App current;
   private volatile String currentDisplayName = "";
   static final long MAX_LAG_NS = 500000000L;

   static String field(String variable, String question) {
      return "\ttry\n\t\tset "
         + variable
         + " to "
         + question
         + "\n\ton error errMsg number errNum\n\t\tif errNum is -1712 then error errMsg number errNum\n\tend try\n";
   }

   static String limited(String part) {
      return "with timeout of 2 seconds\n" + part + "\nend timeout";
   }

   public MacMediaSource(Supplier<String> preferredPlayer, BooleanSupplier looking) {
      this(
         preferredPlayer,
         MacMediaSource::startProcess,
         900000000L,
         scanned(MacMediaSource::runningApps, System::nanoTime, () -> ttlNs(looking.getAsBoolean())),
         looking,
         System::nanoTime
      );
   }

   static long ttlNs(boolean looking) {
      return looking ? 3000000000L : 15000000000L;
   }

   static long gapNs(boolean looking, long minPollNs) {
      return looking ? minPollNs : Math.max(minPollNs, 15000000000L);
   }

   MacMediaSource(Supplier<String> preferredPlayer, MacMediaSource.Runner runner, long minPollNs) {
      this(preferredPlayer, runner, minPollNs, app -> true);
   }

   MacMediaSource(Supplier<String> preferredPlayer, MacMediaSource.Runner runner, long minPollNs, Predicate<MacMediaSource.App> running) {
      this(preferredPlayer, runner, minPollNs, running, () -> true, System::nanoTime);
   }

   MacMediaSource(
      Supplier<String> preferredPlayer,
      MacMediaSource.Runner runner,
      long minPollNs,
      Predicate<MacMediaSource.App> running,
      BooleanSupplier looking,
      LongSupplier clock
   ) {
      this.looking = looking;
      this.clock = clock;
      this.preferredPlayer = preferredPlayer;
      this.runner = runner;
      this.minPollNs = minPollNs;
      this.running = running;
   }

   static Predicate<MacMediaSource.App> cached(Predicate<MacMediaSource.App> inner, LongSupplier nanos, long ttlNs) {
      Map<MacMediaSource.App, Boolean> answers = new HashMap<>();
      Map<MacMediaSource.App, Long> at = new HashMap<>();
      return app -> {
         synchronized (answers) {
            long now = nanos.getAsLong();
            Long when = at.get(app);
            if (when == null || now - when >= ttlNs) {
               answers.put(app, inner.test(app));
               at.put(app, now);
            }

            return answers.get(app);
         }
      };
   }

   static Predicate<MacMediaSource.App> scanned(Supplier<Set<String>> scan, LongSupplier nanos, LongSupplier ttlNs) {
      Object lock = new Object();
      AtomicReference<Set<String>> found = new AtomicReference<>();
      long[] at = new long[]{0L};
      return app -> {
         synchronized (lock) {
            long now = nanos.getAsLong();
            if (found.get() == null || now - at[0] >= ttlNs.getAsLong()) {
               found.set(scan.get());
               at[0] = now;
            }

            return found.get().contains(app.name());
         }
      };
   }

   static Set<String> runningApps() {
      Set<String> out = new HashSet<>();
      ProcessHandle.allProcesses().forEach(p -> {
         String c = p.info().command().orElse("");

         for (MacMediaSource.App app : APPS) {
            if (c.endsWith("/" + app.name() + ".app/Contents/MacOS/" + app.name())) {
               out.add(app.name());
            }
         }
      });
      return out;
   }

   static long readStamp(long startNs, long endNs) {
      long mid = startNs + (endNs - startNs) / 2L;
      return Math.max(mid, endNs - 500000000L);
   }

   static boolean isDenied(int code) {
      return code == -1743 || code == -1744;
   }

   @Override
   public synchronized Snapshot poll() throws Exception {
      boolean lookingNow = this.looking.getAsBoolean();
      boolean returned = lookingNow && !this.wasLooking;
      this.wasLooking = lookingNow;
      if (!this.haveLast || returned || this.clock.getAsLong() - this.lastAt >= gapNs(lookingNow, this.minPollNs)) {
         List<MacMediaSource.App> asked = new ArrayList<>();
         List<MacMediaSource.Failure> denied = new ArrayList<>();
         long now = System.nanoTime();
         long tick = this.clock.getAsLong();

         for (MacMediaSource.App app : APPS) {
            Long until = this.deniedUntil.get(app);
            if (until != null && now < until) {
               denied.add(new MacMediaSource.Failure(app, -1743, ""));
            } else if (!this.leftOut(app, tick)) {
               if (this.running.test(app)) {
                  asked.add(app);
               } else {
                  this.answered.remove(app);
               }
            }
         }

         List<String> args = new ArrayList<>();

         for (MacMediaSource.App appx : asked) {
            args.add(appx.name());
            args.add(asked.size() > 1 && this.answered.contains(appx) ? limited(appx.readScript()) : appx.readScript());
         }

         boolean late = this.pending != null;
         if (args.isEmpty() && !late) {
            this.last = denied.isEmpty() ? MacMediaSource.Answer.EMPTY : new MacMediaSource.Answer(List.of(), denied, List.of(), Set.of());
            this.lastAt = this.clock.getAsLong();
            this.lastReadAt = System.nanoTime();
            this.haveLast = true;
            this.remember(this.lastAt);
         } else {
            String out = this.osascript(args, true);
            MacMediaSource.Answer answer = parse(out);
            List<MacMediaSource.Failure> failures = new ArrayList<>(answer.failures());
            boolean timedOut = false;

            for (MacMediaSource.Failure f : answer.failures()) {
               if (isDenied(f.code())) {
                  this.deniedUntil.put(f.app(), System.nanoTime() + 15000000000L);
                  this.answered.remove(f.app());
               } else if (f.code() == -1712) {
                  this.frozenUntil.put(f.app(), this.clock.getAsLong() + 5000000000L);
                  timedOut = true;
               }
            }

            this.answered.addAll(answer.answered());
            failures.addAll(denied);
            if (timedOut) {
               this.haveLast = false;
            } else {
               this.last = new MacMediaSource.Answer(answer.players(), failures, answer.ads(), answer.answered());
               this.lastAt = this.clock.getAsLong();
               this.lastReadAt = readStamp(this.ranFromNs, this.ranToNs);
               this.haveLast = !late;
               this.remember(this.lastAt);
            }
         }
      }

      List<MacMediaSource.Reading> candidates = new ArrayList<>(this.last.players());
      List<MacMediaSource.Reading> ads = new ArrayList<>(this.last.ads());
      long tick = this.clock.getAsLong();

      for (MacMediaSource.App appx : APPS) {
         MacMediaSource.Seen held = this.seen.get(appx);
         if (held != null && tick < held.keepUntil() && !this.last.answered().contains(appx)) {
            (held.reading().track().isNone() ? ads : candidates).add(held.reading());
         }
      }

      candidates.addAll(ads);
      MacMediaSource.Reading chosen = PlayerPicker.choose(
         candidates,
         r -> r.app().name(),
         r -> r.track().player(),
         MacMediaSource.Reading::playing,
         this.preferredPlayer.get(),
         this.current == null ? null : this.current.name()
      );
      if (chosen == null) {
         this.current = null;

         for (MacMediaSource.Failure fx : this.last.failures()) {
            if (isDenied(fx.code())) {
               throw new IOException(
                  Tr.t("Allow your launcher (Minecraft, Prism Launcher…) to control %s in System Settings → Privacy & Security → Automation", fx.app().name())
               );
            }
         }

         for (MacMediaSource.Failure fxx : this.last.failures()) {
            if (!HARMLESS.contains(fxx.code())) {
               throw new IOException(fxx.app().name() + ": " + fxx.message() + " (" + fxx.code() + ")");
            }
         }

         return Snapshot.NOTHING;
      } else {
         this.current = chosen.app();
         this.currentDisplayName = chosen.app().displayName();
         if (chosen.track().isNone()) {
            return Snapshot.NOTHING;
         } else {
            MacMediaSource.Seen held = this.seen.get(chosen.app());
            return new Snapshot(
               chosen.track(), chosen.positionMs(), chosen.playing(), held != null && held.reading() == chosen ? held.readAtNanos() : this.lastReadAt
            );
         }
      }
   }

   private boolean leftOut(MacMediaSource.App app, long tick) {
      Long until = this.frozenUntil.get(app);
      return until != null && tick < until;
   }

   private void remember(long tick) {
      for (MacMediaSource.App app : APPS) {
         MacMediaSource.Reading reading = readingOf(this.last, app);
         if (reading != null) {
            this.seen.put(app, new MacMediaSource.Seen(reading, this.lastReadAt, tick + 10000000000L));
         } else if (this.last.answered().contains(app) || !this.leftOut(app, tick)) {
            this.seen.remove(app);
         }
      }
   }

   @Nullable
   private static MacMediaSource.Reading readingOf(MacMediaSource.Answer answer, MacMediaSource.App app) {
      for (MacMediaSource.Reading r : answer.players()) {
         if (r.app() == app) {
            return r;
         }
      }

      for (MacMediaSource.Reading rx : answer.ads()) {
         if (rx.app() == app) {
            return rx;
         }
      }

      return null;
   }

   static MacMediaSource.Answer parse(String output) {
      List<MacMediaSource.Reading> players = new ArrayList<>();
      List<MacMediaSource.Failure> failures = new ArrayList<>();
      List<MacMediaSource.Reading> ads = new ArrayList<>();
      Set<MacMediaSource.App> answered = new HashSet<>();

      for (String line : output.split("\n")) {
         String[] f = line.split("\t", -1);
         if (f.length >= 2) {
            MacMediaSource.App app = app(field(f, 0));
            if (app != null) {
               String state = field(f, 1);
               if (state.equals("error")) {
                  failures.add(new MacMediaSource.Failure(app, (int)number(field(f, 2)), field(f, 3)));
               } else {
                  boolean playing = state.equals("playing");
                  if (playing || state.equals("paused") || state.equals("stopped")) {
                     answered.add(app);
                  }

                  if (playing || state.equals("paused")) {
                     String uri = field(f, 8);
                     if (uri.startsWith("spotify:ad:")) {
                        ads.add(new MacMediaSource.Reading(app, new Track("", "", "", 0L, "", app.key(), uri), 0L, playing));
                     } else {
                        String title = field(f, 4);
                        String artist = field(f, 5);
                        String album = field(f, 6);
                        String stream = field(f, 9);
                        if (artist.isEmpty() && !stream.isEmpty()) {
                           int dash = stream.indexOf(" - ");
                           if (dash > 0 && dash + 3 < stream.length()) {
                              artist = stream.substring(0, dash).strip();
                              title = stream.substring(dash + 3).strip();
                           } else {
                              title = stream;
                           }

                           album = "";
                        }

                        if (!title.isEmpty()) {
                           long length = Math.max(0L, Math.round(number(field(f, 2)) * (double)app.msPerDurationUnit()));
                           long position = Math.max(0L, Math.round(number(field(f, 3)) * 1000.0));
                           if (length > 0L) {
                              position = Math.min(position, length);
                           }

                           Track track = new Track(title, artist, album, length, field(f, 7), app.key(), uri);
                           players.add(new MacMediaSource.Reading(app, TitleCleaner.clean(track), position, playing));
                        }
                     }
                  }
               }
            }
         }
      }

      return new MacMediaSource.Answer(players, failures, ads, answered);
   }

   @Nullable
   private static MacMediaSource.App app(String name) {
      for (MacMediaSource.App app : APPS) {
         if (app.name().equals(name)) {
            return app;
         }
      }

      return null;
   }

   private static String field(String[] f, int i) {
      return i < f.length ? Normalizer.normalize(f[i].replaceAll("\\p{Cntrl}", "").strip(), Form.NFC) : "";
   }

   static double number(String s) {
      s = s.strip();
      if (s.indexOf(46) < 0) {
         s = s.replace(',', '.');
      }

      try {
         double d = Double.parseDouble(s);
         return Double.isFinite(d) ? d : 0.0;
      } catch (NumberFormatException var3) {
         return 0.0;
      }
   }

   private String osascript(List<String> args, boolean mayWait) throws IOException, InterruptedException {
      MacMediaSource.Run run = this.pending;
      if (run == null) {
         if (System.nanoTime() < this.retryAt) {
            throw new IOException(this.retryError);
         }

         try {
            run = this.runner.start(command(args));
         } catch (RuntimeException | IOException var9) {
            throw this.backOff(Tr.t("Couldn't start osascript: %s", var9.getMessage() == null ? var9.toString() : var9.getMessage()));
         }

         this.pending = run;
         this.pendingSince = System.nanoTime();
      }

      MacMediaSource.Result result = run.await(3000L);
      long finished = System.nanoTime();
      if (result == null) {
         if (!mayWait) {
            run.kill();
            this.pending = null;
            throw this.failed(Tr.t("osascript didn't answer in time"));
         } else if (System.nanoTime() - this.pendingSince > 60000000000L) {
            run.kill();
            this.pending = null;
            throw this.backOff(Tr.t("osascript didn't answer in time"), 120000000000L);
         } else {
            throw new IOException(Tr.t("Waiting for Spotify or Music. If macOS asks to let your launcher control them, click OK"));
         }
      } else {
         this.pending = null;
         this.ranFromNs = this.pendingSince;
         this.ranToNs = finished;
         if (result.exitCode() != 0) {
            String err = result.err().strip();
            int newline = err.indexOf(10);
            throw this.failed(
               Tr.t("osascript failed: %s", newline > 0 ? err.substring(0, newline) : (err.isEmpty() ? Tr.t("exit code %s", result.exitCode()) : err))
            );
         } else {
            this.fails = 0;
            this.loggedError = "";
            return result.out();
         }
      }
   }

   private IOException failed(String message) {
      return ++this.fails < 3 ? new IOException(message) : this.backOff(message);
   }

   private IOException backOff(String message) {
      return this.backOff(message, 15000000000L);
   }

   private IOException backOff(String message, long waitNs) {
      this.fails = 0;
      this.retryError = message;
      this.retryAt = System.nanoTime() + waitNs;
      if (!message.equals(this.loggedError)) {
         this.loggedError = message;
         LOG.warn("Couldn't read Spotify or Music: {}", LogText.scrub(message));
      }

      return new IOException(message);
   }

   static List<String> command(List<String> args) {
      List<String> command = new ArrayList<>();
      command.add("/usr/bin/osascript");

      for (String line : MAIN) {
         command.add("-e");
         command.add(line);
      }

      command.addAll(args);
      return command;
   }

   String checkScript() throws IOException, InterruptedException {
      return this.osascript(List.of(), false);
   }

   static MacMediaSource.Run startProcess(List<String> command) throws IOException {
      ProcessBuilder builder = new ProcessBuilder(command);
      builder.environment().put("LANG", "en_US.UTF-8");
      final Process p = builder.start();
      p.getOutputStream().close();
      final CompletableFuture<MacMediaSource.Result> done = new CompletableFuture<>();
      CompletableFuture<String> errText = new CompletableFuture<>();
      Thread errReader = new Thread(() -> {
         try {
            errText.complete(new String(p.getErrorStream().readAllBytes(), StandardCharsets.UTF_8));
         } catch (IOException var3x) {
            errText.complete(LogText.of(var3x));
         }
      }, "SkyLyrics osascript errors");
      errReader.setDaemon(true);
      Thread reader = new Thread(() -> {
         try {
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            String err = errText.get();
            done.complete(new MacMediaSource.Result(p.waitFor(), out, err));
         } catch (InterruptedException | ExecutionException | IOException var5x) {
            done.complete(new MacMediaSource.Result(-1, "", var5x.toString()));
         }
      }, "SkyLyrics osascript");
      reader.setDaemon(true);
      errReader.start();
      reader.start();
      return new MacMediaSource.Run() {
         @Nullable
         @Override
         public MacMediaSource.Result await(long ms) throws InterruptedException {
            try {
               return done.get(ms, TimeUnit.MILLISECONDS);
            } catch (TimeoutException var4) {
               return null;
            } catch (ExecutionException var5) {
               return new MacMediaSource.Result(-1, "", LogText.of(var5));
            }
         }

         @Override
         public void kill() {
            p.destroyForcibly();
         }
      };
   }

   private synchronized void control(String command) {
      MacMediaSource.App app = this.current;
      if (app != null && this.pending == null) {
         try {
            this.osascript(
               List.of(
                  app.name(),
                  "if not (running of application \""
                     + app.name()
                     + "\") then return {\"quit\"}\ntell application \""
                     + app.name()
                     + "\" to "
                     + command
                     + "\nreturn {\"done\"}"
               ),
               false
            );
         } catch (Exception var4) {
            LOG.debug("Player control failed: {}", LogText.of(var4));
         }

         this.haveLast = false;
      }
   }

   @Override
   public void playPause() {
      this.control("playpause");
   }

   @Override
   public void next() {
      this.control("next track");
   }

   @Override
   public void previous() {
      this.control("previous track");
   }

   @Override
   public void seek(long positionMs) {
      this.control(String.format(Locale.ROOT, "set player position to (%d / 1000)", Math.max(0L, positionMs)));
   }

   @Override
   public String displayName() {
      return this.currentDisplayName;
   }

   @Override
   public void standBy() {
      this.close();
   }

   @Override
   public void close() {
      MacMediaSource.Run run = this.pending;
      this.pending = null;
      if (run != null) {
         run.kill();
      }

      this.retryAt = 0L;
      this.fails = 0;
      this.deniedUntil.clear();
      this.frozenUntil.clear();
      this.seen.clear();
      this.haveLast = false;
   }

   static record Answer(
      List<MacMediaSource.Reading> players, List<MacMediaSource.Failure> failures, List<MacMediaSource.Reading> ads, Set<MacMediaSource.App> answered
   ) {
      static final MacMediaSource.Answer EMPTY = new MacMediaSource.Answer(List.of(), List.of(), List.of(), Set.of());
   }

   static record App(String name, String key, String displayName, long msPerDurationUnit, String readScript) {
   }

   static record Failure(MacMediaSource.App app, int code, String message) {
   }

   static record Reading(MacMediaSource.App app, Track track, long positionMs, boolean playing) {
   }

   static record Result(int exitCode, String out, String err) {
   }

   interface Run {
      @Nullable
      MacMediaSource.Result await(long var1) throws InterruptedException;

      void kill();
   }

   interface Runner {
      MacMediaSource.Run start(List<String> var1) throws IOException;
   }

   private static record Seen(MacMediaSource.Reading reading, long readAtNanos, long keepUntil) {
   }
}
