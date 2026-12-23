package dev.beli.skylyrics.media;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.beli.skylyrics.Tr;
import dev.beli.skylyrics.util.Leftovers;
import dev.beli.skylyrics.util.LogText;
import dev.beli.skylyrics.util.SafeFile;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BooleanSupplier;
import java.util.function.LongFunction;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WindowsMediaSource implements MediaSource {
   private static final Logger LOG = LoggerFactory.getLogger("SkyLyrics");
   private static final String SCRIPT = "windows-media.ps1";
   private static final long START_TIMEOUT_MS = 20000L;
   private static final long FIRST_START_TIMEOUT_MS = 45000L;
   private static final long REPLY_TIMEOUT_MS = 4000L;
   private static final long START_WAIT_MS = 2000L;
   private static final long RETRY_NS = 15000000000L;
   private static final long MAX_RETRY_NS = 300000000000L;
   private static final long EARLY_EXIT_NS = 10000000000L;
   private static final int MAX_MISSED = 3;
   static final int SONG_HELD_POLLS = 3;
   private static final long JUST_WRITTEN_MS = 1000L;
   private static final long NEXT_TIMELINE_MS = 20000L;
   private static final long OWN_START_MS = 3000L;
   private static final Pattern HASH_ID = Pattern.compile("[0-9A-Fa-f]{16}");
   private static final String END = new String("end");
   static final long QUIET_POLL_NS = 15000000000L;
   private static final long RECHECK_NS = 1000000000L;
   private final Supplier<String> preferredPlayer;
   private final Path dir;
   private final WindowsMediaSource.Launcher launcher;
   private final long startTimeoutMs;
   volatile long replyTimeoutMs;
   volatile long startWaitMs = Long.MAX_VALUE;
   private final BooleanSupplier looking;
   static final long NO_TIME = Long.MIN_VALUE;
   private final LongSupplier clock;
   LongSupplier wallMillis = System::currentTimeMillis;
   LongSupplier monoNanos = System::nanoTime;
   static final long BETWEEN_GRACE_MS = 5000L;
   @Nullable
   private String betweenKey;
   private long betweenSinceNs;
   Supplier<InputStream> bundledScript = () -> WindowsMediaSource.class.getResourceAsStream("/skylyrics/windows-media.ps1");
   private final WindowsMediaSource.Requester requester;
   private boolean wasLooking = true;
   private volatile int closes;
   @Nullable
   private volatile Snapshot cached;
   private long cachedAt;
   private long cachedFor = 15000000000L;
   private boolean sawJustWritten;
   @Nullable
   private volatile Snapshot lastRead;
   private int failedSinceRead;
   @Nullable
   private volatile Throwable restarting;
   @Nullable
   private volatile Process process;
   private final Object startLock = new Object();
   private volatile WindowsMediaSource.Start starting;
   @Nullable
   private volatile Writer input;
   private BlockingQueue<String> replies = new LinkedBlockingQueue<>();
   private long seq;
   private int missed;
   private long retryAt;
   private int failuresInARow;
   private String loggedStartError = "";
   private long startedAt;
   private boolean answered;
   private int silentInARow;
   private boolean everReady;
   private String startError = "";
   @Nullable
   private String current;
   @Nullable
   private WindowsMediaSource.Session currentSession;
   private Map<String, WindowsMediaSource.Seen> seen = new HashMap<>();
   private String currentDisplayName = "";
   private static final Pattern SPOTIFY_AD_TITLE = Pattern.compile("(?i)advertisement|spotify|spotify\\s*[-–—]\\s*advertisement");
   private static final Pattern SPOTIFY_AD_ARTIST = Pattern.compile("(?i)advertisement\\b.*");
   private static final Pattern MEDIA_ENDING = Pattern.compile(
      "(?i)\\.(mp3|flac|ogg|oga|opus|m4a|m4b|aac|alac|wav|wave|wma|ape|wv|mpc|spx|tta|aif|aiff|aifc|dsf|dff|ac3|dts|mka|mkv|mp4|m4v|webm|mov|avi|wmv|flv|mpg|mpeg|ts|3gp)$"
   );
   private static final Pattern FILE_DASH = Pattern.compile("\\s+[-–—]\\s+");
   private static final Pattern TRACK_NUMBER = Pattern.compile("\\d{1,3}");
   private static final Pattern COVER_NAME = Pattern.compile("cover-(\\d+)-(?:[0-9a-f]{8}-)?\\d+\\.img");
   private static final long STRANGE_FILE_AGE_MS = 86400000L;

   public WindowsMediaSource(Supplier<String> preferredPlayer, Path dir) {
      this(preferredPlayer, dir, () -> true);
   }

   public WindowsMediaSource(Supplier<String> preferredPlayer, Path dir, BooleanSupplier looking) {
      this(preferredPlayer, dir, WindowsMediaSource::powershell, 20000L, 4000L, looking, System::nanoTime, null);
      this.startWaitMs = 2000L;
   }

   WindowsMediaSource(Supplier<String> preferredPlayer, Path dir, WindowsMediaSource.Launcher launcher, long startTimeoutMs, long replyTimeoutMs) {
      this(preferredPlayer, dir, launcher, startTimeoutMs, replyTimeoutMs, () -> true, System::nanoTime, null);
   }

   WindowsMediaSource(
      Supplier<String> preferredPlayer,
      Path dir,
      WindowsMediaSource.Launcher launcher,
      long startTimeoutMs,
      long replyTimeoutMs,
      BooleanSupplier looking,
      LongSupplier clock,
      @Nullable WindowsMediaSource.Requester requester
   ) {
      this.looking = looking;
      this.clock = clock;
      this.requester = requester != null ? requester : this::request;
      this.preferredPlayer = preferredPlayer;
      this.dir = dir;
      this.launcher = launcher;
      this.startTimeoutMs = startTimeoutMs;
      this.replyTimeoutMs = replyTimeoutMs;
   }

   @Override
   public synchronized Snapshot poll() throws Exception {
      boolean lookingNow = this.looking.getAsBoolean();
      boolean returned = lookingNow && !this.wasLooking;
      this.wasLooking = lookingNow;
      Snapshot reuse = this.cached;
      long since = this.clock.getAsLong() - this.cachedAt;
      if (reuse != null && !lookingNow && !returned && since < this.cachedFor) {
         return reuse;
      } else {
         boolean early = reuse != null && !lookingNow && !returned && since < 15000000000L;
         this.cached = null;
         this.restarting = null;
         int generation = this.closes;

         Snapshot fresh;
         try {
            fresh = this.ask();
         } catch (SpotifyWebSource.NotSetUp var11) {
            Snapshot last = this.lastRead;
            if (last != null && generation == this.closes && this.failedSinceRead <= 3) {
               this.restarting = var11;
               return last;
            }

            this.failedSinceRead++;
            throw var11;
         } catch (Error | Exception var12) {
            this.failedSinceRead++;
            throw var12;
         }

         this.failedSinceRead = 0;
         if (generation == this.closes) {
            this.cached = fresh;
            this.cachedAt = this.clock.getAsLong();
            this.cachedFor = this.sawJustWritten && !early ? 1000000000L : 15000000000L;
            this.lastRead = fresh;
         }

         return fresh;
      }
   }

   private boolean betweenSongs(List<WindowsMediaSource.Session> sessions, @Nullable String follow) {
      WindowsMediaSource.Session followed = follow == null ? null : sessions.stream().filter(s -> s.key().equals(follow)).findFirst().orElse(null);
      if (followed != null && followed.between()) {
         long now = this.monoNanos.getAsLong();
         if (!follow.equals(this.betweenKey)) {
            this.betweenKey = follow;
            this.betweenSinceNs = now;
         }

         return now - this.betweenSinceNs < 5000000000L;
      } else {
         this.betweenKey = null;
         return false;
      }
   }

   @Nullable
   @Override
   public Throwable failing() {
      return this.restarting;
   }

   private Snapshot ask() throws Exception {
      Map<String, WindowsMediaSource.Seen> next = new HashMap<>();
      List<WindowsMediaSource.Session> sessions = sessions(
         this.requester.ask("poll"), this.wallMillis.getAsLong(), this.monoNanos.getAsLong() / 1000000L, this.seen, next
      );
      this.seen = next;
      this.sawJustWritten = next.values().stream().anyMatch(s -> s.playing() && s.justWritten());
      List<WindowsMediaSource.Session> candidates = new ArrayList<>(sessions.size());
      sessions.stream().filter(s -> !s.track().isNone()).forEach(candidates::add);
      sessions.stream().filter(s -> s.track().isNone()).forEach(candidates::add);
      String follow = followKey(sessions, this.current);
      boolean holdFollow = this.betweenSongs(sessions, follow);
      WindowsMediaSource.Session chosen = PlayerPicker.choose(
         candidates,
         WindowsMediaSource.Session::key,
         s -> s.track().player(),
         s -> s.playing() || holdFollow && s.key().equals(follow),
         this.preferredPlayer.get(),
         follow
      );
      this.currentSession = chosen;
      if (chosen == null) {
         this.current = null;
         return Snapshot.NOTHING;
      } else {
         this.current = chosen.key();
         this.currentDisplayName = prettyName(chosen.track().player());
         return chosen.track().isNone()
            ? Snapshot.NOTHING
            : new Snapshot(chosen.track(), chosen.positionMs(), chosen.playing(), System.nanoTime(), chosen.rate());
      }
   }

   @Nullable
   static String followKey(List<WindowsMediaSource.Session> sessions, @Nullable String current) {
      if (current == null) {
         return null;
      } else {
         for (WindowsMediaSource.Session s : sessions) {
            if (s.key().equals(current)) {
               return current;
            }
         }

         int hash = current.lastIndexOf(35);
         String id = hash < 0 ? current : current.substring(0, hash);
         WindowsMediaSource.Session same = null;

         for (WindowsMediaSource.Session sx : sessions) {
            if (sx.id().equals(id) && (same == null || sx.playing() && !same.playing())) {
               same = sx;
            }
         }

         return same == null ? current : same.key();
      }
   }

   static long countFrom(boolean playing, long reportedMs, long updatedMs, long nowMs, @Nullable WindowsMediaSource.Seen prev) {
      if (!playing) {
         return updatedMs;
      } else if (prev == null) {
         return updatedMs != Long.MIN_VALUE ? updatedMs : nowMs;
      } else if (!prev.playing()) {
         return updatedMs > prev.polledMs() ? updatedMs : nowMs;
      } else if (reportedMs == prev.reportedMs() && updatedMs <= prev.countFromMs()) {
         return prev.countFromMs();
      } else {
         return updatedMs != Long.MIN_VALUE ? updatedMs : nowMs;
      }
   }

   static List<WindowsMediaSource.Session> sessions(JsonObject reply, long nowMs) {
      return sessions(reply, nowMs, Map.of(), new HashMap<>());
   }

   static List<WindowsMediaSource.Session> sessions(
      JsonObject reply, long nowMs, Map<String, WindowsMediaSource.Seen> before, Map<String, WindowsMediaSource.Seen> after
   ) {
      return sessions(reply, nowMs, nowMs, before, after);
   }

   static List<WindowsMediaSource.Session> sessions(
      JsonObject reply, long wallMs, long monoMs, Map<String, WindowsMediaSource.Seen> before, Map<String, WindowsMediaSource.Seen> after
   ) {
      long nowMs = monoMs;
      List<WindowsMediaSource.Session> out = new ArrayList<>();
      JsonElement list = reply.get("sessions");
      if (list != null && list.isJsonArray()) {
         for (JsonElement e : list.getAsJsonArray()) {
            if (e.isJsonObject()) {
               JsonObject o = e.getAsJsonObject();
               String title = string(o, "title");
               if (!title.isEmpty()) {
                  String id = string(o, "id");
                  boolean playing = "Playing".equalsIgnoreCase(string(o, "status"));
                  boolean between = "Changing".equalsIgnoreCase(string(o, "status")) || "Opened".equalsIgnoreCase(string(o, "status"));
                  long start = number(o, "startMs");
                  long length = Math.max(0L, number(o, "endMs") - start);
                  double rate = rate(o);
                  long reported = number(o, "positionMs") - start;
                  long updated = number(o, "updatedMs");
                  String key = id + "#" + (int)number(o, "index");
                  WindowsMediaSource.Seen prev = before.get(key);
                  boolean sameTitle = prev != null && prev.title().equals(title);
                  boolean otherLength = sameTitle && length > 0L && prev.titleLengthMs() > 0L && length != prev.titleLengthMs();
                  long nextSince = !otherLength
                     ? Long.MIN_VALUE
                     : (prev.nextSinceMs() != Long.MIN_VALUE && prev.lengthMs() == length ? prev.nextSinceMs() : nowMs);
                  boolean oldTimeline = prev != null
                     && length > 0L
                     && prev.sameTimeline(length, reported, updated)
                     && (prev.oldTimeline() || !sameTitle && !prev.nextTimeline(nowMs));
                  long titleLength = oldTimeline ? 0L : (sameTitle && prev.titleLengthMs() > 0L ? prev.titleLengthMs() : length);
                  long shownLength = oldTimeline ? 0L : length;
                  WindowsMediaSource.Seen same = prev != null && prev.sameSong(title, length) ? prev : null;
                  boolean sameReport = same != null && same.reportedMs() == reported && same.updatedRawMs() == updated;
                  long base = reported;
                  boolean justWritten = false;
                  long from;
                  if (sameReport && playing && same.playing()) {
                     from = same.countFromMs();
                     base = same.baseMs();
                  } else if (sameReport) {
                     boolean pausedThere = !playing && same.playing() && same.justWritten();
                     base = !playing && same.playing() && !pausedThere
                        ? position(same.baseMs(), same.countFromMs(), true, shownLength, nowMs, rate)
                        : same.baseMs();
                     from = playing ? nowMs : Long.MIN_VALUE;
                  } else {
                     long age = updated > 0L ? Math.max(0L, wallMs - updated) : 0L;
                     justWritten = updated > 0L && age < 1000L;
                     if (length > 0L) {
                        age = Math.min(age, length);
                     }

                     from = countFrom(playing, reported, updated > 0L ? monoMs - age : Long.MIN_VALUE, nowMs, same);
                  }

                  if (oldTimeline && !sameTitle && position(base, from, playing, 0L, nowMs, rate) > 3000L) {
                     base = 0L;
                     from = playing ? nowMs : Long.MIN_VALUE;
                     justWritten = false;
                  }

                  after.put(
                     key,
                     new WindowsMediaSource.Seen(title, length, playing, reported, nowMs, from, updated, base, oldTimeline, justWritten, titleLength, nextSince)
                  );
                  long position = position(base, from, playing, shownLength, nowMs, rate);
                  String artist = string(o, "artist");
                  String album = string(o, "album");
                  String player = playerKey(id);
                  Track sent = new Track(title, artist, album, shownLength, coverUrl(string(o, "cover")), player);
                  Track track = spotifyAd(player, title, artist, album)
                     ? new Track("", "", "", 0L, "", player)
                     : SongNames080.note(sent, TitleCleaner.clean(fromFileName(sent)));
                  out.add(new WindowsMediaSource.Session((int)number(o, "index"), id, track, position, playing, rate, between));
               }
            }
         }

         return out;
      } else {
         return out;
      }
   }

   static boolean spotifyAd(String player, String title, String artist, String album) {
      return player.equals("spotify") && album.isEmpty() && (SPOTIFY_AD_TITLE.matcher(title).matches() || SPOTIFY_AD_ARTIST.matcher(artist).matches());
   }

   static Track fromFileName(Track track) {
      Matcher ending = MEDIA_ENDING.matcher(track.title());
      if (!ending.find()) {
         return track;
      } else {
         String title = track.title().substring(0, ending.start()).strip();
         if (title.isEmpty()) {
            return track;
         } else {
            String artist = track.artist();
            String[] parts = FILE_DASH.split(title, 2);
            if (artist.isEmpty() && parts.length == 2 && !parts[0].isBlank() && !parts[1].isBlank()) {
               title = parts[1].strip();
               if (!TRACK_NUMBER.matcher(parts[0].strip()).matches()) {
                  artist = parts[0].strip();
               }
            }

            return new Track(title, artist, track.album(), track.lengthMs(), track.artUrl(), track.player(), track.uri());
         }
      }
   }

   static long position(long positionMs, long updatedMs, boolean playing, long lengthMs, long nowMs) {
      return position(positionMs, updatedMs, playing, lengthMs, nowMs, 1.0);
   }

   static long position(long positionMs, long updatedMs, boolean playing, long lengthMs, long nowMs, double rate) {
      long pos = positionMs;
      if (playing && updatedMs != Long.MIN_VALUE && nowMs > updatedMs) {
         pos = positionMs + (long)((double)(nowMs - updatedMs) * saneRate(rate));
      }

      if (lengthMs > 0L) {
         pos = Math.min(pos, lengthMs);
      }

      return Math.max(0L, pos);
   }

   static double saneRate(double rate) {
      return rate > 0.0 && rate <= 4.0 ? rate : 1.0;
   }

   private static double rate(JsonObject o) {
      JsonElement e = o.get("rate");

      try {
         return e != null && e.isJsonPrimitive() ? saneRate(e.getAsDouble()) : 1.0;
      } catch (NumberFormatException var3) {
         return 1.0;
      }
   }

   private static String coverUrl(String file) {
      if (file.isEmpty()) {
         return "";
      } else {
         try {
            return Path.of(file).toUri().toString();
         } catch (RuntimeException var2) {
            return "";
         }
      }
   }

   static String playerKey(String id) {
      String a = id.toLowerCase(Locale.ROOT);
      if (a.contains("spotify")) {
         return "spotify";
      } else if (a.contains("msedge") || a.contains("microsoftedge")) {
         return "edge";
      } else if (a.contains("chrome")) {
         return "chrome";
      } else if (a.contains("firefox") || HASH_ID.matcher(id).matches()) {
         return "firefox";
      } else if (a.contains("zunemusic")) {
         return "media player";
      } else if (a.contains("applemusic")) {
         return "apple music";
      } else if (a.contains("appletv")) {
         return "apple tv";
      } else if (a.contains("zunevideo")) {
         return "movies & tv";
      } else if (a.contains("windows.mediaplayer")) {
         return "wmp";
      } else if (!a.contains("amazonmusic") && !a.contains("amazon music")) {
         if (!a.contains("youtube-music") && !a.contains("youtube music") && !a.contains("youtubemusic")) {
            for (String name : List.of(
               "brave", "opera", "vivaldi", "vlc", "tidal", "deezer", "foobar2000", "musicbee", "aimp", "mpc-hc", "mpc-be", "potplayer", "mediamonkey"
            )) {
               if (a.contains(name)) {
                  return name;
               }
            }

            String namex = a.substring(a.indexOf(33) + 1);
            namex = namex.substring(namex.lastIndexOf(92) + 1);
            return namex.endsWith(".exe") ? namex.substring(0, namex.length() - 4) : namex;
         } else {
            return "youtube music";
         }
      } else {
         return "amazon music";
      }
   }

   static String prettyName(String player) {
      return switch (player) {
         case "spotify" -> "Spotify";
         case "edge" -> "Edge";
         case "chrome" -> "Chrome";
         case "firefox" -> "Firefox";
         case "media player" -> "Media Player";
         case "apple music" -> "Apple Music";
         case "vlc" -> "VLC";
         case "tidal" -> "TIDAL";
         case "musicbee" -> "MusicBee";
         case "aimp" -> "AIMP";
         case "itunes" -> "iTunes";
         case "foobar2000" -> "foobar2000";
         case "apple tv" -> "Apple TV";
         case "movies & tv" -> "Movies & TV";
         case "wmp" -> "Windows Media Player";
         case "amazon music" -> "Amazon Music";
         case "youtube music" -> "YouTube Music";
         case "mpc-hc" -> "MPC-HC";
         case "mpc-be" -> "MPC-BE";
         case "potplayer" -> "PotPlayer";
         case "mediamonkey" -> "MediaMonkey";
         case "mpv" -> "mpv";
         case "" -> "";
         default -> Character.toUpperCase(player.charAt(0)) + player.substring(1);
      };
   }

   private JsonObject request(String command) throws IOException, InterruptedException {
      this.ensureStarted();
      long id = ++this.seq;
      BlockingQueue<String> queue = this.replies;
      Writer w = this.input;

      try {
         if (w == null) {
            throw new IOException("closed");
         }

         w.write(id + " " + command + "\n");
         w.flush();
      } catch (IOException var14) {
         this.stop();
         this.backOffIfEarly();
         throw new IOException(Tr.t("The Windows music reader stopped"));
      }

      long deadline = System.nanoTime() + this.replyTimeoutMs * 1000000L;

      JsonObject reply;
      do {
         long left = deadline - System.nanoTime();
         String line = left > 0L ? queue.poll(left, TimeUnit.NANOSECONDS) : null;
         if (line == END) {
            this.stop();
            this.backOffIfEarly();
            throw new IOException(Tr.t("The Windows music reader stopped"));
         }

         if (line == null) {
            String late = Tr.t("Windows didn't say what's playing in time");
            if (++this.missed >= 3) {
               this.silentInARow = this.answered ? 0 : this.silentInARow + 1;
               this.stop();
               if (this.silentInARow >= 2) {
                  this.startError = late;
                  this.failuresInARow++;
                  this.retryAt = System.nanoTime() + retryDelayNs(this.failuresInARow);
               }
            }

            throw new IOException(late);
         }

         reply = parse(line);
      } while (reply == null || number(reply, "seq") != id);

      this.missed = 0;
      this.answered = true;
      this.silentInARow = 0;
      JsonElement ok = reply.get("ok");
      if (ok != null && ok.isJsonPrimitive() && ok.getAsBoolean()) {
         this.failuresInARow = 0;
         this.loggedStartError = "";
      }

      if (ok != null && ok.isJsonPrimitive() && ok.getAsBoolean()) {
         return reply;
      } else {
         String error = helperError(reply);
         throw new IOException(error.isEmpty() ? Tr.t("The Windows music reader sent something unexpected") : error);
      }
   }

   private void ensureStarted() throws IOException, InterruptedException {
      Process p = this.process;
      if (p == null || !p.isAlive()) {
         int generation = this.closes;
         WindowsMediaSource.Start s = this.starting;
         if (s == null) {
            boolean died = p != null;
            this.stop();
            if (died) {
               this.backOffIfEarly();
            }

            if (System.nanoTime() < this.retryAt) {
               throw new IOException(this.startError);
            }

            s = new WindowsMediaSource.Start(startLimitMs(this.startTimeoutMs, this.everReady));
            synchronized (this.startLock) {
               if (this.closes != generation) {
                  throw new IOException(Tr.t("The Windows music reader stopped"));
               }

               this.starting = s;
            }

            try {
               Thread t = new Thread(s, "SkyLyrics Windows media start");
               t.setDaemon(true);
               t.start();
            } catch (Error | RuntimeException var14) {
               synchronized (this.startLock) {
                  if (this.starting == s) {
                     this.starting = null;
                  }
               }

               throw var14;
            }
         }

         WindowsMediaSource.Started ready;
         try {
            long waitMs = this.startWaitMs;
            ready = waitMs == Long.MAX_VALUE ? s.done.get() : s.done.get(waitMs, TimeUnit.MILLISECONDS);
         } catch (TimeoutException var11) {
            throw new SpotifyWebSource.NotSetUp(Tr.t("Starting %s…", "Windows PowerShell"));
         } catch (ExecutionException var12) {
            synchronized (this.startLock) {
               if (this.starting != s) {
                  throw new IOException(Tr.t("The Windows music reader stopped"));
               }

               this.starting = null;
            }

            Throwable cause = var12.getCause();
            if (cause instanceof Error error) {
               throw error;
            }

            this.startError = detail(cause);
            this.failuresInARow++;
            this.retryAt = System.nanoTime() + retryDelayNs(this.failuresInARow);
            if (!this.startError.equals(this.loggedStartError)) {
               this.loggedStartError = this.startError;
               LOG.warn("Couldn't read Windows' media controls: {}", LogText.redact(this.startError, System.getProperty("user.home")));
            }

            throw new IOException(this.startError, cause);
         }

         synchronized (this.startLock) {
            if (this.starting != s) {
               throw new IOException(Tr.t("The Windows music reader stopped"));
            }

            this.starting = null;
            this.replies = ready.replies();
            this.input = ready.input();
            this.process = ready.process();
            this.startedAt = ready.startedAt();
         }

         this.answered = false;
         this.everReady = true;
         LOG.info("Reading music from Windows' media controls");
      }
   }

   synchronized int failuresInARow() {
      return this.failuresInARow;
   }

   synchronized void retryNow() {
      this.retryAt = 0L;
   }

   static long startLimitMs(long normalMs, boolean everReady) {
      return everReady ? normalMs : Math.max(normalMs, 45000L);
   }

   private static String detail(Throwable e) {
      return e.getMessage() != null && !e.getMessage().isEmpty() ? e.getMessage() : e.toString();
   }

   static String helperError(JsonObject reply) {
      String detail = string(reply, "detail");
      String var2 = string(reply, "code");

      return switch (var2) {
         case "unavailable" -> Tr.t("Windows' media controls aren't available (%s)", detail);
         case "stopped" -> Tr.t("Windows' media controls stopped answering (%s)", detail);
         case "no_web" -> Tr.t("Windows is missing a part the music reader needs (System.Web)");
         default -> string(reply, "error");
      };
   }

   private void backOffIfEarly() {
      if (shouldBackOff(false, this.startedAt, System.nanoTime())) {
         this.startError = Tr.t("The Windows music reader keeps stopping (see windows-media.log)");
         this.failuresInARow++;
         this.retryAt = System.nanoTime() + retryDelayNs(this.failuresInARow);
      }
   }

   static long retryDelayNs(int failuresInARow) {
      int doublings = Math.max(0, Math.min(failuresInARow, 31) - 1);
      return Math.min(300000000000L, 15000000000L << Math.min(doublings, 10));
   }

   static boolean shouldBackOff(boolean alive, long startedAtNanos, long nowNanos) {
      return !alive && nowNanos - startedAtNanos < 10000000000L;
   }

   static void writeScript(Path script, byte[] bytes, SafeFile.Mover mover) throws IOException {
      Path tmp = Files.createTempFile(script.getParent(), script.getFileName() + ".", ".tmp");

      try {
         Files.write(tmp, bytes);
      } catch (RuntimeException | IOException var5) {
         Files.deleteIfExists(tmp);
         throw var5;
      }

      SafeFile.replace(tmp, script, mover, 6, 25L);
   }

   static byte[] scriptBytes(Supplier<InputStream> jar) throws IOException {
      String again = Tr.t("The Windows music reader is missing from the mod. Download SkyLyrics again");
      InputStream in = jar.get();
      if (in == null) {
         throw new IOException(again, new FileNotFoundException("windows-media.ps1 is not in the mod's jar"));
      } else {
         try {
            InputStream e = in;

            byte[] var4;
            try {
               var4 = in.readAllBytes();
            } catch (Throwable var7) {
               if (in != null) {
                  try {
                     e.close();
                  } catch (Throwable var6) {
                     var7.addSuppressed(var6);
                  }
               }

               throw var7;
            }

            if (in != null) {
               in.close();
            }

            return var4;
         } catch (IOException var8) {
            throw new IOException(again, var8);
         }
      }
   }

   private WindowsMediaSource.Started launch(WindowsMediaSource.Start s, long limitMs) throws IOException, InterruptedException {
      Path covers = this.dir.resolve("covers");
      Path script = this.dir.resolve("windows-media.ps1");
      byte[] bytes = scriptBytes(this.bundledScript);

      try {
         Files.createDirectories(covers);
         deleteStaleCovers(covers);
         Leftovers.cleanTemps(this.dir, "windows-media.ps1", System.currentTimeMillis());
         if (!Files.isRegularFile(script) || !Arrays.equals(Files.readAllBytes(script), bytes)) {
            writeScript(script, bytes, Files::move);
         }
      } catch (IOException var19) {
         throw new IOException(Tr.t("Couldn't prepare the Windows music reader (%s)", detail(var19)), var19);
      }

      ProcessBuilder builder = new ProcessBuilder(this.launcher.command(script, covers));
      builder.redirectError(this.dir.resolve("windows-media.log").toFile());
      builder.environment().remove("PSModulePath");

      Process p;
      try {
         p = builder.start();
      } catch (IOException var17) {
         throw new IOException(
            Tr.t("Couldn't start the Windows music reader. Check that Windows PowerShell is installed, then reopen the game. (%s)", var17.getMessage()), var17
         );
      }

      Writer w = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), StandardCharsets.UTF_8));

      try {
         if (!s.began(p, w)) {
            throw new IOException(Tr.t("The Windows music reader stopped"));
         } else {
            BlockingQueue<String> queue = new LinkedBlockingQueue<>();
            Thread reader = new Thread(() -> read(p, queue), "SkyLyrics Windows media");
            reader.setDaemon(true);
            reader.start();
            long startedAt = System.nanoTime();
            String first = queue.poll(limitMs, TimeUnit.MILLISECONDS);
            JsonObject hello = first != null && first != END ? parse(first) : null;
            if (hello != null && hello.has("ready") && hello.get("ready").getAsBoolean()) {
               return new WindowsMediaSource.Started(p, w, queue, startedAt);
            } else {
               String error = hello == null ? "" : helperError(hello);
               throw new IOException(
                  !error.isEmpty()
                     ? error
                     : (
                        first == null
                           ? Tr.t("The Windows music reader took too long to start. Reopen the game and give it a moment.")
                           : Tr.t("The Windows music reader stopped right away. Check that Windows PowerShell is installed, then reopen the game.")
                              + lastLogLine(this.dir.resolve("windows-media.log"))
                     )
               );
            }
         }
      } catch (RuntimeException | InterruptedException | IOException var18) {
         end(p, w);
         throw var18;
      }
   }

   static String lastLogLine(Path log) {
      try {
         if (Files.isRegularFile(log) && Files.size(log) <= 1000000L) {
            String text = new String(Files.readAllBytes(log), StandardCharsets.UTF_8).replace("\u0000", "").replace("\ufeff", "");
            String last = "";

            for (String line : text.split("\\R")) {
               if (!line.isBlank()) {
                  last = line.strip();
               }
            }

            return last.isEmpty() ? "" : " (" + (last.length() > 200 ? last.substring(0, 200) + "…" : last) + ")";
         } else {
            return "";
         }
      } catch (RuntimeException | IOException var7) {
         return "";
      }
   }

   private static void read(Process p, BlockingQueue<String> queue) {
      String line;
      try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
         while ((line = r.readLine()) != null) {
            line = line.strip();
            if (line.startsWith("\ufeff")) {
               line = line.substring(1);
            }

            if (line.startsWith("{")) {
               queue.offer(line);
            }
         }
      } catch (IOException var7) {
      }

      queue.offer(END);
   }

   private void stop() {
      Process p = this.process;
      Writer w = this.input;
      this.process = null;
      this.input = null;
      this.missed = 0;
      if (p != null) {
         end(p, w);
      }
   }

   private static void end(Process p, @Nullable Writer w) {
      try {
         if (w != null) {
            w.close();
         }
      } catch (IOException var4) {
      }

      try {
         if (!p.waitFor(500L, TimeUnit.MILLISECONDS)) {
            p.destroyForcibly();
            p.waitFor(2L, TimeUnit.SECONDS);
         }
      } catch (InterruptedException var3) {
         p.destroyForcibly();
         Thread.currentThread().interrupt();
      }
   }

   static boolean staleCover(String name, LongFunction<String> commandOf, long ageMs) {
      Matcher m = COVER_NAME.matcher(name);
      if (!m.matches()) {
         return ageMs > 86400000L;
      } else {
         try {
            String command = commandOf.apply(Long.parseLong(m.group(1)));
            if (command == null) {
               return true;
            } else if (command.isEmpty()) {
               return ageMs > 86400000L;
            } else {
               String lower = command.toLowerCase(Locale.ROOT);
               return !lower.endsWith("powershell.exe") && !lower.endsWith("pwsh.exe");
            }
         } catch (NumberFormatException var7) {
            return ageMs > 86400000L;
         }
      }
   }

   private static String commandOf(long pid) {
      return ProcessHandle.of(pid).map(h -> h.info().command().orElse("")).orElse(null);
   }

   private static void deleteStaleCovers(Path dir) {
      try (Stream<Path> files = Files.list(dir)) {
         long now = System.currentTimeMillis();
         files.forEach(f -> {
            try {
               long age = now - Files.getLastModifiedTime(f).toMillis();
               if (staleCover(f.getFileName().toString(), WindowsMediaSource::commandOf, age)) {
                  Files.deleteIfExists(f);
               }
            } catch (IOException var5) {
            }
         });
      } catch (IOException var6) {
         LOG.debug("Couldn't tidy up old covers: {}", LogText.of(var6));
      }
   }

   static List<String> powershell(Path script, Path coverDir) {
      String exe = "powershell.exe";
      String root = System.getenv("SystemRoot");
      if (root != null) {
         Path full = Path.of(root, "System32", "WindowsPowerShell", "v1.0", "powershell.exe");
         if (Files.isRegularFile(full)) {
            exe = full.toString();
         }
      }

      return command(exe, script, coverDir);
   }

   static List<String> command(String exe, Path script, Path coverDir) {
      String run = ". ([scriptblock]::Create([IO.File]::ReadAllText(" + quote(script) + "))) -CoverDir " + quote(coverDir);
      return List.of(exe, "-NoLogo", "-NoProfile", "-NonInteractive", "-Command", run);
   }

   static String quote(Path path) {
      StringBuilder out = new StringBuilder("'");

      for (char c : path.toString().toCharArray()) {
         out.append(c);
         if (c == '\'' || c == 8216 || c == 8217 || c == 8218 || c == 8219) {
            out.append(c);
         }
      }

      return out.append('\'').toString();
   }

   private synchronized void control(String command) {
      WindowsMediaSource.Session s = this.currentSession;
      if (s != null) {
         this.cached = null;

         try {
            this.request(command + " " + s.index() + " " + s.id());
         } catch (Exception var4) {
            LOG.debug("Player control failed: {}", LogText.of(var4));
         }
      }
   }

   @Override
   public void playPause() {
      this.control("toggle");
   }

   @Override
   public void next() {
      this.control("next");
   }

   @Override
   public void previous() {
      this.control("prev");
   }

   @Override
   public void seek(long positionMs) {
      this.control("seek " + Math.max(0L, positionMs));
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
      this.closes++;
      this.cached = null;
      this.lastRead = null;
      WindowsMediaSource.Start s;
      synchronized (this.startLock) {
         s = this.starting;
         this.starting = null;
      }

      if (s != null) {
         s.cancel();
      }

      this.stop();
      this.retryAt = 0L;
   }

   @Nullable
   private static JsonObject parse(String line) {
      try {
         JsonElement e = JsonParser.parseString(line);
         return e.isJsonObject() ? e.getAsJsonObject() : null;
      } catch (RuntimeException var2) {
         return null;
      }
   }

   private static String string(JsonObject o, String key) {
      JsonElement e = o.get(key);
      return e != null && e.isJsonPrimitive() ? e.getAsString().strip() : "";
   }

   private static long number(JsonObject o, String key) {
      JsonElement e = o.get(key);

      try {
         return e != null && e.isJsonPrimitive() ? e.getAsLong() : 0L;
      } catch (NumberFormatException var4) {
         return 0L;
      }
   }

   interface Launcher {
      List<String> command(Path var1, Path var2);
   }

   interface Requester {
      JsonObject ask(String var1) throws Exception;
   }

   static record Seen(
      String title,
      long lengthMs,
      boolean playing,
      long reportedMs,
      long polledMs,
      long countFromMs,
      long updatedRawMs,
      long baseMs,
      boolean oldTimeline,
      boolean justWritten,
      long titleLengthMs,
      long nextSinceMs
   ) {
      boolean nextTimeline(long nowMs) {
         return this.nextSinceMs != Long.MIN_VALUE && nowMs - this.nextSinceMs < 20000L;
      }

      boolean sameSong(String title, long lengthMs) {
         return this.title.equals(title) && this.lengthMs == lengthMs;
      }

      boolean sameTimeline(long lengthMs, long reportedMs, long updatedRawMs) {
         return this.lengthMs == lengthMs && this.reportedMs == reportedMs && this.updatedRawMs == updatedRawMs;
      }
   }

   static record Session(int index, String id, Track track, long positionMs, boolean playing, double rate, boolean between) {
      Session(int index, String id, Track track, long positionMs, boolean playing, double rate) {
         this(index, id, track, positionMs, playing, rate, false);
      }

      String key() {
         return this.id + "#" + this.index;
      }
   }

   private final class Start implements Runnable {
      final CompletableFuture<WindowsMediaSource.Started> done;
      private final long limitMs;
      @Nullable
      private volatile Process process;
      @Nullable
      private volatile Writer input;
      private volatile boolean cancelled;

      Start(long limitMs) {
         Objects.requireNonNull(WindowsMediaSource.this);
         super();
         this.done = new CompletableFuture<>();
         this.limitMs = limitMs;
      }

      @Override
      public void run() {
         try {
            this.done.complete(WindowsMediaSource.this.launch(this, this.limitMs));
         } catch (Throwable var2) {
            this.done.completeExceptionally(var2);
         }
      }

      boolean began(Process p, Writer w) {
         this.process = p;
         this.input = w;
         return !this.cancelled;
      }

      void cancel() {
         this.cancelled = true;
         Process p = this.process;
         if (p != null) {
            WindowsMediaSource.end(p, this.input);
         }
      }
   }

   private static record Started(Process process, Writer input, BlockingQueue<String> replies, long startedAt) {
   }
}
