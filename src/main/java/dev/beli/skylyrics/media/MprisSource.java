package dev.beli.skylyrics.media;

import dev.beli.skylyrics.Tr;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.freedesktop.dbus.DBusPath;
import org.freedesktop.dbus.annotations.DBusInterfaceName;
import org.freedesktop.dbus.connections.base.AbstractConnectionBase;
import org.freedesktop.dbus.connections.impl.DBusConnection;
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder;
import org.freedesktop.dbus.interfaces.DBus;
import org.freedesktop.dbus.interfaces.DBusInterface;
import org.freedesktop.dbus.interfaces.Properties;
import org.freedesktop.dbus.types.Variant;
import org.jspecify.annotations.Nullable;

public final class MprisSource implements MediaSource {
   private static final String PREFIX = "org.mpris.MediaPlayer2.";
   private static final String PATH = "/org/mpris/MediaPlayer2";
   private static final String PLAYER_IFACE = "org.mpris.MediaPlayer2.Player";
   private static final String APP_IFACE = "org.mpris.MediaPlayer2";
   private final Supplier<String> preferredPlayer;
   @Nullable
   private DBusConnection connection;
   @Nullable
   private String current;
   @Nullable
   private String currentTrackId;
   private volatile long lastPositionMs;
   private volatile long lastPositionAtNs;
   private volatile boolean lastPlaying;
   private volatile double lastRate = 1.0;
   private String currentDisplayName = "";
   private final MprisSource.Reader reader;
   private final BooleanSupplier flatpak;
   private int noPlayerPolls;
   static final int HIDDEN_POLLS = 3;
   private static final long RETRY_FIRST_NS = 5000000000L;
   private static final long RETRY_MAX_NS = 30000000000L;
   private MprisSource.Connector connector = MprisSource::connectSession;
   private LongSupplier nanos = System::nanoTime;
   private Predicate<DBusConnection> connected = AbstractConnectionBase::isConnected;
   private volatile int connectFailures;
   private volatile long retryAt;
   @Nullable
   private volatile IOException lastConnectFailure;
   static final int CONNECT_TIMEOUT_MS = 500;
   @Nullable
   private static String flatpakInfoText;
   private static boolean flatpakInfoRead;
   static final long ANSWER_WAIT_MS = 750L;
   long answerWaitMs = 750L;
   static final long KEEP_READING_MS = 5000L;
   private final ExecutorService readers = Executors.newCachedThreadPool(r -> {
      Thread t = new Thread(r, "SkyLyrics MPRIS read");
      t.setDaemon(true);
      return t;
   });
   private final Map<String, Future<MprisSource.Answered>> asked = new HashMap<>();
   private final Map<String, MprisSource.Remembered> lastGood = new HashMap<>();
   private final Map<String, String> browserNames = new ConcurrentHashMap<>();
   private int emptyPolls;
   static final int EMPTY_GRACE_POLLS = 2;
   private final ReentrantLock pollLock = new ReentrantLock();
   private volatile boolean closed;
   static final long CLOSE_WAIT_MS = 250L;
   private static final Pattern MEDIA_ENDING = Pattern.compile(
      "(?i)\\.(mp3|flac|ogg|oga|opus|m4a|m4b|aac|alac|wav|wave|wma|ape|wv|mpc|spx|tta|aif|aiff|aifc|dsf|dff|ac3|dts|mka|mkv|mp4|m4v|webm|mov|avi|wmv|flv|mpg|mpeg|ts|3gp)$"
   );
   private static final Pattern FILE_DASH = Pattern.compile("\\s+[-–—]\\s+");
   private static final Pattern TRACK_NUMBER = Pattern.compile("\\d{1,3}");
   private static final Pattern TITLE_BULLET = Pattern.compile("\\s*[\\u2022\\u00B7]\\s*");
   private static final Pattern SPOTIFY_SONG_URL = Pattern.compile("https://open\\.spotify\\.com/(track|episode)/([A-Za-z0-9]+)(?:[?#].*)?");
   private static final Set<String> SHARED_BROWSER_IDS = Set.of("chromium", "firefox");
   private static final String[][] BROWSER_WORDS = new String[][]{
      {"brave", "Brave"},
      {"edge", "Edge"},
      {"vivaldi", "Vivaldi"},
      {"opera", "Opera"},
      {"librewolf", "LibreWolf"},
      {"floorp", "Floorp"},
      {"waterfox", "Waterfox"},
      {"zen", "Zen"},
      {"chromium", "Chromium"},
      {"chrome", "Chrome"},
      {"firefox", "Firefox"}
   };
   static final int BROWSER_NAME_MAX = 24;

   public MprisSource(Supplier<String> preferredPlayer) {
      this.preferredPlayer = preferredPlayer;
      this.flatpak = () -> hidesPlayers(System.getenv(), flatpakInfo());
      this.reader = new MprisSource.Reader() {
         {
            Objects.requireNonNull(MprisSource.this);
         }

         @Override
         public List<String> names() throws Exception {
            return List.of(MprisSource.this.connection().getRemoteObject("org.freedesktop.DBus", "/org/freedesktop/DBus", DBus.class).ListNames());
         }

         @Nullable
         @Override
         public MprisSource.Reading read(String busName) throws Exception {
            return MprisSource.read(MprisSource.this.connection(), busName);
         }

         @Override
         public Map<String, Variant<?>> appProperties(String busName) throws Exception {
            return MprisSource.this.connection().getRemoteObject(busName, "/org/mpris/MediaPlayer2", Properties.class).GetAll("org.mpris.MediaPlayer2");
         }
      };
   }

   MprisSource(Supplier<String> preferredPlayer, MprisSource.Reader reader) {
      this(preferredPlayer, reader, () -> false);
   }

   MprisSource(Supplier<String> preferredPlayer, MprisSource.Reader reader, BooleanSupplier flatpak) {
      this.preferredPlayer = preferredPlayer;
      this.reader = reader;
      this.flatpak = flatpak;
   }

   MprisSource(Supplier<String> preferredPlayer, MprisSource.Reader reader, LongSupplier nanos) {
      this(preferredPlayer, reader, () -> false);
      this.nanos = nanos;
   }

   MprisSource(Supplier<String> preferredPlayer, MprisSource.Connector connector, Predicate<DBusConnection> connected, LongSupplier nanos) {
      this(preferredPlayer);
      this.connector = connector;
      this.connected = connected;
      this.nanos = nanos;
   }

   static long retryDelayNs(int failuresInARow) {
      int doublings = Math.max(0, Math.min(failuresInARow, 31) - 1);
      return Math.min(30000000000L, 5000000000L << Math.min(doublings, 10));
   }

   synchronized DBusConnection connection() throws Exception {
      if (this.connection == null || !this.connected.test(this.connection)) {
         IOException wait = this.lastConnectFailure;
         if (wait != null && this.nanos.getAsLong() - this.retryAt < 0L) {
            throw wait;
         }

         try {
            this.connection = this.connector.connect();
            this.connectFailures = 0;
            this.lastConnectFailure = null;
         } catch (Exception var4) {
            this.connectFailures++;
            this.retryAt = this.nanos.getAsLong() + retryDelayNs(this.connectFailures);
            IOException failure = new MprisSource.BusFailure(busFailureMessage(System.getenv(), Files.exists(Path.of("/.flatpak-info"))), var4);
            this.lastConnectFailure = failure;
            throw failure;
         }
      }

      return this.connection;
   }

   @Nullable
   static String sessionBusAddress(Map<String, String> env, Predicate<String> exists, String uid) {
      String given = env.get("DBUS_SESSION_BUS_ADDRESS");
      if (given != null && !given.isBlank()) {
         for (String entry : given.split(";")) {
            String e = entry.strip();
            if (e.startsWith("unix:path=")) {
               return e.equals(given.strip()) ? null : e;
            }
         }
      }

      return runtimeBusAddress(env, exists, uid);
   }

   @Nullable
   static String runtimeBusAddress(Map<String, String> env, Predicate<String> exists, String uid) {
      String runtime = env.get("XDG_RUNTIME_DIR");
      if (runtime != null && !runtime.isBlank()) {
         String socket = runtime.strip().replaceAll("/+$", "") + "/bus";
         if (exists.test(socket)) {
            return "unix:path=" + socket;
         }
      }

      if (!uid.isBlank()) {
         String socket = "/run/user/" + uid + "/bus";
         if (exists.test(socket)) {
            return "unix:path=" + socket;
         }
      }

      return null;
   }

   private static String currentUid() {
      try {
         return String.valueOf(Files.getAttribute(Path.of("/proc/self"), "unix:uid"));
      } catch (LinkageError | Exception var1) {
         return "";
      }
   }

   private static DBusConnection build(DBusConnectionBuilder bus) throws Exception {
      return bus.withShared(false).transportConfig().withTimeout(500).back().build();
   }

   static String socketPath(@Nullable String address) {
      if (address != null && address.strip().startsWith("unix:path=")) {
         String rest = address.strip().substring("unix:path=".length());
         int comma = rest.indexOf(44);
         return comma < 0 ? rest : rest.substring(0, comma);
      } else {
         return "";
      }
   }

   private static DBusConnection connectSession() throws Exception {
      return connectSession(System.getenv(), p -> Files.exists(Path.of(p)), currentUid());
   }

   static DBusConnection connectSession(Map<String, String> env, Predicate<String> exists, String uid) throws Exception {
      String tried = sessionBusAddress(env, exists, uid);

      try {
         return build(tried == null ? DBusConnectionBuilder.forSessionBus() : DBusConnectionBuilder.forAddress(tried));
      } catch (Exception var9) {
         String effective = tried != null ? tried : env.get("DBUS_SESSION_BUS_ADDRESS");
         String runtime = runtimeBusAddress(env, exists, uid);
         if (runtime != null && !socketPath(runtime).equals(socketPath(effective))) {
            try {
               return build(DBusConnectionBuilder.forAddress(runtime));
            } catch (Exception var8) {
               var9.addSuppressed(var8);
               throw var9;
            }
         } else {
            throw var9;
         }
      }
   }

   @Nullable
   private static synchronized String flatpakInfo() {
      if (!flatpakInfoRead) {
         flatpakInfoRead = true;

         try {
            flatpakInfoText = Files.readString(Path.of("/.flatpak-info"));
         } catch (Exception var1) {
            flatpakInfoText = null;
         }
      }

      return flatpakInfoText;
   }

   static boolean hidesPlayers(Map<String, String> env, @Nullable String info) {
      if (info == null) {
         return false;
      } else {
         String section = "";

         for (String raw : info.split("\\R")) {
            String line = raw.strip();
            if (line.startsWith("[") && line.endsWith("]")) {
               section = line.substring(1, line.length() - 1);
            } else {
               int eq = line.indexOf(61);
               if (eq >= 0) {
                  String key = line.substring(0, eq).strip();
                  String value = line.substring(eq + 1).strip();
                  if (section.equals("Context") && key.equals("sockets")) {
                     for (String socket : value.split(";")) {
                        if (socket.strip().equals("session-bus")) {
                           return false;
                        }
                     }
                  } else if (section.equals("Session Bus Policy") && key.startsWith("org.mpris.MediaPlayer2") && (value.equals("talk") || value.equals("own"))) {
                     return false;
                  }
               }
            }
         }

         return true;
      }
   }

   static boolean inFlatpak(Map<String, String> env, boolean flatpakInfoExists) {
      String id = env.get("FLATPAK_ID");
      return id != null && !id.isBlank() || flatpakInfoExists;
   }

   static String flatpakAppId(Map<String, String> env) {
      String id = env.get("FLATPAK_ID");
      return id != null && !id.isBlank() ? id.strip() : "<app id>";
   }

   static String busFailureMessage(Map<String, String> env, boolean flatpakInfoExists) {
      return inFlatpak(env, flatpakInfoExists)
         ? Tr.t(
            "Minecraft runs as a Flatpak and can't see your music players. Allow it with: flatpak override --user --talk-name=org.mpris.MediaPlayer2.* %s",
            flatpakAppId(env)
         )
         : Tr.t("Can't reach your music players (no D-Bus session). Start the game from your desktop session.");
   }

   @Override
   public Snapshot poll() throws Exception {
      this.pollLock.lock();

      Snapshot var1;
      try {
         var1 = this.pollLocked();
      } finally {
         if (this.closed) {
            this.closed = false;
            this.clearReads();
         }

         this.pollLock.unlock();
      }

      return var1;
   }

   @Override
   public void standBy() {
      this.pollLock.lock();

      try {
         this.clearReads();
      } finally {
         this.pollLock.unlock();
      }
   }

   private void clearReads() {
      for (Future<MprisSource.Answered> f : this.asked.values()) {
         f.cancel(true);
      }

      this.asked.clear();
      this.lastGood.clear();
      this.browserNames.clear();
   }

   private Snapshot pollLocked() throws Exception {
      List<String> names = new ArrayList<>();

      for (String name : this.reader.names()) {
         if (name.startsWith("org.mpris.MediaPlayer2.") && !name.equals("org.mpris.MediaPlayer2.playerctld")) {
            names.add(name);
         }
      }

      if (names.isEmpty() && this.flatpak.getAsBoolean()) {
         if (++this.noPlayerPolls >= 3) {
            throw new IOException(
               Tr.t(
                  "If music is playing and nothing shows: Minecraft runs as a Flatpak and may not see your music players. Allow it with: flatpak override --user --talk-name=org.mpris.MediaPlayer2.* %s",
                  flatpakAppId(System.getenv())
               )
            );
         }
      } else {
         this.noPlayerPolls = 0;
      }

      this.asked.keySet().removeIf(n -> {
         if (names.contains(n)) {
            return false;
         } else {
            this.asked.get(n).cancel(true);
            return true;
         }
      });
      this.lastGood.keySet().retainAll(names);
      this.browserNames.keySet().retainAll(names);
      Set<String> fresh = new HashSet<>();

      for (String namex : names) {
         if (!this.asked.containsKey(namex)) {
            this.asked.put(namex, this.readers.submit(() -> {
               MprisSource.Reading answer = this.reader.read(name);
               long atx = this.nanos.getAsLong();
               this.learnBrowserName(name, answer);
               return new MprisSource.Answered(answer, atx);
            }));
            fresh.add(namex);
         }
      }

      long deadline = System.nanoTime() + this.answerWaitMs * 1000000L;
      List<MprisSource.Reading> readings = new ArrayList<>();
      List<MprisSource.Reading> ads = new ArrayList<>();
      Map<MprisSource.Reading, Long> readAt = new IdentityHashMap<>();

      for (String namexx : names) {
         Future<MprisSource.Answered> future = this.asked.get(namexx);
         MprisSource.Reading reading = null;
         long answeredAt = 0L;
         boolean answered = false;

         try {
            long wait = fresh.contains(namexx) ? Math.max(0L, deadline - System.nanoTime()) : 0L;
            MprisSource.Answered a = future.get(wait, TimeUnit.NANOSECONDS);
            reading = a.reading();
            answeredAt = a.atNanos();
            answered = true;
         } catch (TimeoutException var21) {
         } catch (ExecutionException var22) {
         }

         if (answered || future.isDone()) {
            this.asked.remove(namexx);
         }

         if (answered) {
            if (reading != null && (!reading.track.isNone() || reading.ad)) {
               if (namexx.equals(this.current)) {
                  this.emptyPolls = 0;
               }

               this.lastGood.put(namexx, new MprisSource.Remembered(reading, answeredAt));
               (reading.ad ? ads : readings).add(reading);
               readAt.put(reading, answeredAt);
               continue;
            }

            if (!namexx.equals(this.current) || !this.lastGood.containsKey(namexx) || ++this.emptyPolls > 2) {
               this.lastGood.remove(namexx);
               continue;
            }

            if (reading != null && !reading.playing) {
               MprisSource.Remembered kept = this.lastGood.get(namexx);
               long now = this.nanos.getAsLong();
               long ageMs = (now - kept.atNanos) / 1000000L;
               MprisSource.Reading got = kept.reading.positionMs == 0L ? kept.reading : kept.reading.advancedBy(ageMs);
               this.lastGood.put(namexx, new MprisSource.Remembered(got.halted(), now));
            }
         }

         MprisSource.Remembered kept = this.lastGood.get(namexx);
         if (kept != null) {
            long ageMs = (this.nanos.getAsLong() - kept.atNanos) / 1000000L;
            if (ageMs <= 5000L) {
               (kept.reading.ad ? ads : readings).add(kept.reading);
               readAt.put(kept.reading, kept.atNanos);
            } else {
               this.lastGood.remove(namexx);
            }
         }
      }

      String held = this.emptyPolls > 0 ? this.current : null;
      readings.addAll(ads);
      MprisSource.Reading chosen = PlayerPicker.choose(
         readings,
         MprisSource.Reading::busName,
         r -> r.track.player(),
         r -> r.playing || r.busName.equals(held),
         playerName(this.preferredPlayer.get()),
         this.current,
         r -> {
            if (r.track.isNone()) {
               return 0;
            } else {
               int score = 1;
               if (!r.track.artist().isBlank()) {
                  score += 4;
               }

               if (!r.track.album().isBlank()) {
                  score += 2;
               }

               if (!r.track.uri().isBlank()) {
                  score += 2;
               }

               if (r.positionMs > 0L) {
                  score++;
               }

               if (!r.track.artUrl().isBlank()) {
                  score++;
               }

               return score;
            }
         }
      );
      if (chosen == null) {
         this.current = null;
         this.emptyPolls = 0;
         this.currentTrackId = null;
         return Snapshot.NOTHING;
      } else {
         if (!chosen.busName.equals(this.current)) {
            this.emptyPolls = 0;
         }

         this.current = chosen.busName;
         this.currentTrackId = chosen.trackId;
         this.lastPositionMs = chosen.positionMs;
         Long at = readAt.get(chosen);
         this.lastPositionAtNs = at != null ? at : this.nanos.getAsLong();
         this.lastPlaying = chosen.playing;
         this.lastRate = chosen.rate;
         String browser = this.browserNames.get(chosen.busName);
         this.currentDisplayName = browser != null && !browser.isEmpty() ? browser : prettyName(chosen.track.player());
         return chosen.ad ? Snapshot.NOTHING : new Snapshot(chosen.track, chosen.positionMs, chosen.playing, readAt.get(chosen), chosen.rate);
      }
   }

   static long positionMicros(Map<String, Variant<?>> all, Callable<Object> getPosition) {
      if (all.containsKey("Position")) {
         return number(value(all.get("Position")));
      } else {
         try {
            return number(value(getPosition.call()));
         } catch (Exception var3) {
            return 0L;
         }
      }
   }

   static boolean stopped(Map<String, Variant<?>> all) {
      return "Stopped".equals(value(all.get("PlaybackStatus")));
   }

   @Nullable
   private static MprisSource.Reading read(DBusConnection conn, String busName) throws Exception {
      Properties props = conn.getRemoteObject(busName, "/org/mpris/MediaPlayer2", Properties.class);
      return reading(busName, props.GetAll("org.mpris.MediaPlayer2.Player"), () -> props.Get("org.mpris.MediaPlayer2.Player", "Position"));
   }

   @Nullable
   static MprisSource.Reading reading(String busName, Map<String, Variant<?>> all, Callable<Object> getPosition) {
      if (stopped(all)) {
         return new MprisSource.Reading(busName, Track.NONE, 0L, false, "");
      } else {
         boolean playing = "Playing".equals(value(all.get("PlaybackStatus")));
         long positionUs = positionMicros(all, getPosition);
         if (value(all.get("Metadata")) instanceof Map<?, ?> meta) {
            String title = string(meta.get("xesam:title"));
            String artist = joined(meta.get("xesam:artist"));
            if (artist.isEmpty() && !title.isEmpty()) {
               String[] parts = TITLE_BULLET.split(title, 2);
               if (parts.length == 2 && !parts[0].isBlank() && !parts[1].isBlank()) {
                  title = parts[0].strip();
                  artist = parts[1].strip();
               }
            }

            String album = string(meta.get("xesam:album"));
            long lengthUs = number(value(meta.get("mpris:length")));
            String art = string(meta.get("mpris:artUrl"));
            String trackId = string(meta.get("mpris:trackid"));
            String url = string(meta.get("xesam:url"));
            String sentTitle = title;
            String sentArtist = artist;
            String file = fileName(url);
            if (!file.isEmpty() && (title.isEmpty() || title.equals(file))) {
               title = MEDIA_ENDING.matcher(file).replaceFirst("").strip();
               String[] parts = FILE_DASH.split(title, 2);
               if (artist.isEmpty() && parts.length == 2 && !parts[0].isBlank() && !parts[1].isBlank()) {
                  title = parts[1].strip();
                  if (!TRACK_NUMBER.matcher(parts[0].strip()).matches()) {
                     artist = parts[0].strip();
                  }
               }
            }

            String player = playerId(busName);
            double rate = value(all.get("Rate")) instanceof Number n ? n.doubleValue() : 1.0;
            if (spotifyAd(trackId, url)) {
               return new MprisSource.Reading(busName, new Track("", "", "", 0L, "", player), Math.max(0L, positionUs / 1000L), playing, trackId, rate, true);
            } else {
               Track track = TitleCleaner.clean(new Track(title, artist, album, lengthUs / 1000L, art, player, url.length() > 1000 ? "" : songUri(player, url)));
               track = SongNames080.note(new Track(sentTitle, sentArtist, album, 0L, "", player), track);
               return new MprisSource.Reading(busName, track, Math.max(0L, positionUs / 1000L), playing, trackId, rate);
            }
         } else {
            return null;
         }
      }
   }

   static boolean spotifyAd(String trackId, String url) {
      return trackId.startsWith("/com/spotify/ad/")
         || trackId.startsWith("spotify:ad:")
         || url.startsWith("https://open.spotify.com/ad/")
         || url.startsWith("spotify:ad:");
   }

   static String fileName(String url) {
      String path;
      if (url.startsWith("file://")) {
         try {
            path = new URI(url).getPath();
         } catch (URISyntaxException var3) {
            path = url.substring("file://".length());
         }
      } else {
         if (!url.startsWith("/")) {
            return "";
         }

         path = url;
      }

      return path == null ? "" : path.substring(path.lastIndexOf(47) + 1).strip();
   }

   static String songUri(String player, String url) {
      if ("spotify".equals(player)) {
         Matcher m = SPOTIFY_SONG_URL.matcher(url);
         if (m.matches()) {
            return "spotify:" + m.group(1) + ":" + m.group(2);
         }
      }

      return url;
   }

   static String playerId(String busName) {
      String id = busName.startsWith("org.mpris.MediaPlayer2.") ? busName.substring("org.mpris.MediaPlayer2.".length()) : busName;
      id = id.replaceFirst("(\\.Sandboxed)?\\.instance[-_0-9]*$", "");
      long dots = id.chars().filter(c -> c == 46).count();
      int first = id.indexOf(46);
      return dots == 1L && first > 0 ? id.substring(0, first) : id;
   }

   static String playerName(String preferred) {
      String name = preferred.strip();
      if (name.regionMatches(true, 0, "org.mpris.MediaPlayer2.", 0, "org.mpris.MediaPlayer2.".length())) {
         name = name.substring("org.mpris.MediaPlayer2.".length());
      }

      return name.replaceFirst("(?i)(\\.Sandboxed)?\\.instance[-_0-9]*$", "");
   }

   private void learnBrowserName(String busName, @Nullable MprisSource.Reading answer) {
      if (answer != null && !this.browserNames.containsKey(busName) && SHARED_BROWSER_IDS.contains(answer.track.player())) {
         String shown = "";

         try {
            shown = browserName(answer.track.player(), this.reader.appProperties(busName));
         } catch (Exception var5) {
            if (Thread.currentThread().isInterrupted()) {
               return;
            }
         }

         this.browserNames.put(busName, shown);
      }
   }

   static String browserName(String player, Map<String, Variant<?>> app) {
      String entry = Track.clean(string(app.get("DesktopEntry")));
      String identity = Track.clean(string(app.get("Identity")));

      for (String text : List.of(entry, identity)) {
         List<String> words = List.of(text.toLowerCase(Locale.ROOT).split("[^\\p{L}]+"));

         for (String[] known : BROWSER_WORDS) {
            if (words.contains(known[0])) {
               return known[1];
            }
         }
      }

      String other = player.equals("chromium") ? identity : entry.substring(entry.lastIndexOf(46) + 1).split("[^\\p{L}\\p{N}]+", 2)[0];
      return other.isEmpty() ? "" : Track.cap(Character.toUpperCase(other.charAt(0)) + other.substring(1), 24);
   }

   static String prettyName(String player) {
      int dot = player.lastIndexOf(46);
      if (dot > 0 && dot < player.length() - 1) {
         player = player.substring(dot + 1);
      }

      String var2 = player.toLowerCase(Locale.ROOT);

      return switch (var2) {
         case "spotify" -> "Spotify";
         case "firefox" -> "Firefox";
         case "chromium", "chrome", "google-chrome" -> "Chrome";
         case "brave" -> "Brave";
         case "epiphany" -> "GNOME Web";
         case "vlc" -> "VLC";
         case "mpv" -> "mpv";
         case "" -> "";
         default -> Character.toUpperCase(player.charAt(0)) + player.substring(1);
      };
   }

   @Nullable
   private MprisSource.Player player() {
      try {
         return this.current == null ? null : this.connection().getRemoteObject(this.current, "/org/mpris/MediaPlayer2", MprisSource.Player.class);
      } catch (Exception var2) {
         return null;
      }
   }

   private static List<String> busNames(DBus bus, String player) {
      List<String> found = new ArrayList<>();

      for (String name : bus.ListNames()) {
         if (name.equals("org.mpris.MediaPlayer2." + player) || name.startsWith("org.mpris.MediaPlayer2." + player + ".")) {
            found.add(name);
         }
      }

      return found;
   }

   @Nullable
   public static List<String> supportedSchemes(String player) {
      try {
         Object list;
         try (DBusConnection conn = connectSession()) {
            DBus bus = conn.getRemoteObject("org.freedesktop.DBus", "/org/freedesktop/DBus", DBus.class);
            List<String> names = busNames(bus, player);
            if (names.isEmpty()) {
               return null;
            }

            List<String> schemes = new ArrayList<>();

            try {
               list = value(
                  conn.getRemoteObject(names.getFirst(), "/org/mpris/MediaPlayer2", Properties.class).Get("org.mpris.MediaPlayer2", "SupportedUriSchemes")
               );
               if (list instanceof Object[] array) {
                  list = List.of(array);
               }

               if (list instanceof Collection) {
                  for (Object item : (Collection)list) {
                     schemes.add(string(item).toLowerCase(Locale.ROOT));
                  }
               }
            } catch (Exception var10) {
            }

            list = schemes;
         }

         return (List<String>)list;
      } catch (Exception var12) {
         return null;
      }
   }

   public static boolean openUri(String player, String uri) {
      try (DBusConnection conn = connectSession()) {
         DBus bus = conn.getRemoteObject("org.freedesktop.DBus", "/org/freedesktop/DBus", DBus.class);
         Iterator var4 = busNames(bus, player).iterator();
         if (var4.hasNext()) {
            String name = (String)var4.next();
            conn.getRemoteObject(name, "/org/mpris/MediaPlayer2", MprisSource.Player.class).OpenUri(uri);
            return true;
         } else {
            return false;
         }
      } catch (Exception var9) {
         return false;
      }
   }

   public static boolean openInSpotify(String uri) {
      return openUri("spotify", uri);
   }

   @Override
   public void playPause() {
      MprisSource.Player p = this.player();
      if (p != null) {
         p.PlayPause();
      }
   }

   @Override
   public void next() {
      MprisSource.Player p = this.player();
      if (p != null) {
         p.Next();
      }
   }

   @Override
   public void previous() {
      MprisSource.Player p = this.player();
      if (p != null) {
         p.Previous();
      }
   }

   @Override
   public void seek(long positionMs) {
      MprisSource.Player p = this.player();
      if (p != null) {
         this.seekPlayer(p, positionMs);
      }
   }

   void seekPlayer(MprisSource.Player p, long positionMs) {
      long known = this.lastPositionMs;
      if (this.lastPlaying) {
         known += (long)((double)((this.nanos.getAsLong() - this.lastPositionAtNs) / 1000000L) * this.lastRate);
      }

      seekIfTrack(p, this.currentTrackId, positionMs, known);
   }

   static void seekIfTrack(MprisSource.Player p, @Nullable String trackId, long targetMs, long knownMs) {
      seek(p, trackId == null ? "" : trackId, targetMs, knownMs);
   }

   static void seek(MprisSource.Player p, String trackId, long targetMs, long knownMs) {
      if (usableTrackId(trackId)) {
         p.SetPosition(new DBusPath(trackId), targetMs * 1000L);
      } else {
         p.Seek((targetMs - knownMs) * 1000L);
      }
   }

   static boolean usableTrackId(String id) {
      return validObjectPath(id) && !id.equals("/org/mpris/MediaPlayer2/TrackList/NoTrack");
   }

   static boolean validObjectPath(String path) {
      if (path.equals("/")) {
         return true;
      } else if (path.length() >= 2 && path.charAt(0) == '/' && path.charAt(path.length() - 1) != '/') {
         boolean segmentStart = true;

         for (int i = 1; i < path.length(); i++) {
            char c = path.charAt(i);
            if (c == '/') {
               if (segmentStart) {
                  return false;
               }

               segmentStart = true;
            } else {
               if ((c < 'a' || c > 'z') && (c < 'A' || c > 'Z') && (c < '0' || c > '9') && c != '_') {
                  return false;
               }

               segmentStart = false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   @Override
   public String displayName() {
      return this.currentDisplayName;
   }

   @Override
   public void close() {
      this.closed = true;
      this.connectFailures = 0;
      this.retryAt = 0L;
      this.lastConnectFailure = null;
      boolean got = false;

      try {
         got = this.pollLock.tryLock(250L, TimeUnit.MILLISECONDS);
      } catch (InterruptedException var7) {
         Thread.currentThread().interrupt();
      }

      if (got) {
         try {
            this.closed = false;
            this.clearReads();
         } finally {
            this.pollLock.unlock();
         }
      }

      if (this.connection != null) {
         this.connection.disconnect();
         this.connection = null;
      }
   }

   @Nullable
   private static Object value(@Nullable Object o) {
      while (o instanceof Variant) {
         Variant<?> v = (Variant<?>)o;
         o = v.getValue();
      }

      return o;
   }

   private static String string(@Nullable Object o) {
      o = value(o);
      if (o instanceof DBusPath path) {
         return path.getPath();
      } else {
         return o == null ? "" : o.toString().trim();
      }
   }

   private static String joined(@Nullable Object o) {
      o = value(o);
      if (o instanceof Object[] array) {
         o = List.of(array);
      }

      if (o instanceof Collection<?> list) {
         List<String> parts = new ArrayList<>();

         for (Object part : list) {
            String s = string(part);
            if (!s.isEmpty()) {
               parts.add(s);
            }
         }

         return String.join(", ", parts);
      } else {
         return string(o);
      }
   }

   private static long number(@Nullable Object o) {
      return value(o) instanceof Number n ? n.longValue() : 0L;
   }

   private static record Answered(@Nullable MprisSource.Reading reading, long atNanos) {
   }

   static final class BusFailure extends IOException {
      BusFailure(String message, Throwable cause) {
         super(message, cause);
      }
   }

   interface Connector {
      DBusConnection connect() throws Exception;
   }

   @DBusInterfaceName("org.mpris.MediaPlayer2.Player")
   public interface Player extends DBusInterface {
      void PlayPause();

      void Next();

      void Previous();

      void SetPosition(DBusPath var1, long var2);

      void Seek(long var1);

      void OpenUri(String var1);
   }

   interface Reader {
      List<String> names() throws Exception;

      @Nullable
      MprisSource.Reading read(String var1) throws Exception;

      default Map<String, Variant<?>> appProperties(String busName) throws Exception {
         return Map.of();
      }
   }

   static record Reading(String busName, Track track, long positionMs, boolean playing, String trackId, double rate, boolean ad) {
      Reading(String busName, Track track, long positionMs, boolean playing, String trackId, double rate, boolean ad) {
         rate = Snapshot.usableRate(rate);
         this.busName = busName;
         this.track = track;
         this.positionMs = positionMs;
         this.playing = playing;
         this.trackId = trackId;
         this.rate = rate;
         this.ad = ad;
      }

      Reading(String busName, Track track, long positionMs, boolean playing, String trackId, double rate) {
         this(busName, track, positionMs, playing, trackId, rate, false);
      }

      Reading(String busName, Track track, long positionMs, boolean playing, String trackId) {
         this(busName, track, positionMs, playing, trackId, 1.0);
      }

      MprisSource.Reading halted() {
         return new MprisSource.Reading(this.busName, this.track, this.positionMs, false, this.trackId, this.rate, this.ad);
      }

      MprisSource.Reading advancedBy(long ms) {
         long pos = this.playing ? this.positionMs + (long)((double)ms * this.rate) : this.positionMs;
         if (this.track.lengthMs() > 0L) {
            pos = Math.min(pos, this.track.lengthMs());
         }

         return new MprisSource.Reading(this.busName, this.track, pos, this.playing, this.trackId, this.rate, this.ad);
      }
   }

   private static record Remembered(MprisSource.Reading reading, long atNanos) {
   }
}
