package dev.beli.skylyrics.media;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.beli.skylyrics.Tr;
import dev.beli.skylyrics.gui.SettingsSearch;
import dev.beli.skylyrics.util.Leftovers;
import dev.beli.skylyrics.util.LogText;
import dev.beli.skylyrics.util.OnceGate;
import dev.beli.skylyrics.util.SafeFile;
import dev.beli.skylyrics.util.TextCut;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class HeardLibrary implements Library {
   static final Pattern OLD_TEMP = Pattern.compile("heard\\d+\\.tmp");
   private static final Logger LOG = LoggerFactory.getLogger("SkyLyrics");
   public static final int CAP = 200;
   static final int MAX_BYTES = 900000;
   static final int PAGE = 50;
   private static final int MAX_FIELD = 1000;
   public static final HeardLibrary.Opener NO_OPENER = new HeardLibrary.Opener() {
      @Override
      public boolean available() {
         return false;
      }

      @Nullable
      @Override
      public List<String> schemes(String player) {
         return null;
      }

      @Override
      public boolean open(String player, String uri) {
         return false;
      }
   };
   public static final HeardLibrary.Opener MPRIS = new HeardLibrary.Opener() {
      @Override
      public boolean available() {
         return true;
      }

      @Nullable
      @Override
      public List<String> schemes(String player) {
         return MprisSource.supportedSchemes(player);
      }

      @Override
      public boolean open(String player, String uri) {
         return MprisSource.openUri(player, uri);
      }
   };
   private final Path file;
   private final BooleanSupplier enabled;
   private final HeardLibrary.Opener opener;
   private final Object lock = new Object();
   private final List<HeardLibrary.Entry> songs = new ArrayList<>();
   private final ExecutorService writer = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "SkyLyrics heard");
      t.setDaemon(true);
      return t;
   });
   private final Set<String> baseline = new HashSet<>();
   private final SafeFile.Reader reader;
   private final SafeFile.Mover mover;
   private volatile boolean blockedLogged;
   private final OnceGate saveLog = new OnceGate();
   volatile long savePauseMs = 25L;
   private volatile int clears;

   public HeardLibrary(Path file, BooleanSupplier enabled, HeardLibrary.Opener opener) {
      this(file, enabled, opener, SafeFile::readText);
   }

   HeardLibrary(Path file, BooleanSupplier enabled, HeardLibrary.Opener opener, SafeFile.Reader reader) {
      this(file, enabled, opener, reader, Files::move);
   }

   HeardLibrary(Path file, BooleanSupplier enabled, HeardLibrary.Opener opener, SafeFile.Reader reader, SafeFile.Mover mover) {
      this.mover = mover;
      this.file = file;
      this.enabled = enabled;
      this.opener = opener;
      this.reader = reader;
      HeardLibrary.Loaded loaded = load(file, reader, 3, 150L);
      this.songs.addAll(loaded.songs());

      for (HeardLibrary.Entry e : loaded.songs()) {
         this.baseline.add(e.key());
      }
   }

   public boolean enabled() {
      return this.enabled.getAsBoolean();
   }

   public int size() {
      synchronized (this.lock) {
         return this.songs.size();
      }
   }

   public void record(Track track) {
      this.record(track, "");
   }

   public void record(Track track, String playerName) {
      if (this.enabled.getAsBoolean() && !track.isNone() && !track.sameSong(DemoSource.TRACK)) {
         HeardLibrary.Entry fresh = new HeardLibrary.Entry(
            clip(track.title()),
            clip(track.artist()),
            clip(track.album()),
            Math.max(0L, track.lengthMs()),
            remoteCover(clip(track.artUrl())),
            clip(track.uri()),
            clip(track.player()),
            clip(Track.clean(playerName))
         );
         synchronized (this.lock) {
            HeardLibrary.Entry old = null;

            for (int i = 0; i < this.songs.size(); i++) {
               if (this.songs.get(i).key().equals(fresh.key())) {
                  old = this.songs.remove(i);
                  break;
               }
            }

            if (old != null) {
               fresh = new HeardLibrary.Entry(
                  fresh.title,
                  fresh.artist,
                  fresh.album.isEmpty() ? old.album : fresh.album,
                  fresh.lengthMs > 0L ? fresh.lengthMs : old.lengthMs,
                  fresh.coverUrl.isEmpty() ? remoteCover(old.coverUrl) : fresh.coverUrl,
                  fresh.uri.isEmpty() ? old.uri : fresh.uri,
                  fresh.player.isEmpty() ? old.player : fresh.player,
                  !fresh.player.isEmpty() && (!fresh.playerName.isEmpty() || !fresh.player.equals(old.player)) ? fresh.playerName : old.playerName
               );
            }

            this.songs.addFirst(fresh);

            while (this.songs.size() > 200) {
               this.songs.removeLast();
            }
         }

         this.save();
      }
   }

   static String remoteCover(String url) {
      return url.regionMatches(true, 0, "file:", 0, 5) ? "" : url;
   }

   public void clear() {
      synchronized (this.lock) {
         this.songs.clear();
         this.clears++;
      }

      this.save();
   }

   public int clears() {
      return this.clears;
   }

   public void flush() {
      try {
         this.writer.submit(() -> {
         }).get();
      } catch (Exception var2) {
         Thread.currentThread().interrupt();
      }
   }

   public boolean flush(long timeoutMs) {
      Future<?> done;
      try {
         done = this.writer.submit(() -> {
         });
      } catch (RejectedExecutionException var8) {
         return true;
      }

      try {
         done.get(Math.max(0L, timeoutMs), TimeUnit.MILLISECONDS);
         return true;
      } catch (TimeoutException var5) {
         LOG.warn("The recently heard songs were still being saved after {} ms; closing without waiting longer", timeoutMs);
         return false;
      } catch (InterruptedException var6) {
         Thread.currentThread().interrupt();
         return false;
      } catch (ExecutionException var7) {
         return true;
      }
   }

   private static String clip(String s) {
      return TextCut.limit(s, 1000);
   }

   private List<HeardLibrary.Entry> snapshot() {
      synchronized (this.lock) {
         return List.copyOf(this.songs);
      }
   }

   private boolean mergeFile() {
      List<HeardLibrary.Entry> old = new ArrayList<>();

      try {
         String text = SafeFile.readText(this.file, this.reader, 3, 150L);
         if (!text.isBlank()) {
            readSongs(text, old);
         }
      } catch (CharacterCodingException | NoSuchFileException var7) {
         old.clear();
      } catch (IOException var8) {
         if (!this.blockedLogged) {
            this.blockedLogged = true;
            LOG.warn("Recently heard songs not saved: {} can't be read right now ({})", LogText.of(this.file), LogText.of(var8));
         }

         return false;
      } catch (RuntimeException var9) {
         old.clear();
         keepCopy(this.file);
      }

      synchronized (this.lock) {
         Set<String> seen = new HashSet<>();

         for (HeardLibrary.Entry e : this.songs) {
            seen.add(e.key());
         }

         for (HeardLibrary.Entry e : old) {
            if (!this.baseline.contains(e.key()) && seen.add(e.key())) {
               this.songs.add(e);
            }
         }

         while (this.songs.size() > 200) {
            this.songs.removeLast();
         }

         return true;
      }
   }

   private void save() {
      try {
         this.writer.execute(this::merged);
      } catch (RuntimeException var2) {
      }
   }

   private void merged() {
      if (this.mergeFile()) {
         List<HeardLibrary.Entry> all = this.snapshot();
         List<HeardLibrary.Entry> copy = fitting(all);
         if (copy.size() < all.size()) {
            synchronized (this.lock) {
               for (int drop = all.size() - copy.size(); drop > 0 && !this.songs.isEmpty(); drop--) {
                  this.songs.removeLast();
               }
            }
         }

         if (write(this.file, copy, this.mover, this.saveLog, this.savePauseMs)) {
            this.saveLog.reset();
            this.baseline.clear();

            for (HeardLibrary.Entry e : copy) {
               this.baseline.add(e.key());
            }
         }
      }
   }

   static boolean write(Path file, List<HeardLibrary.Entry> entries) {
      return write(file, entries, Files::move);
   }

   static boolean write(Path file, List<HeardLibrary.Entry> entries, SafeFile.Mover mover) {
      return write(file, entries, mover, new OnceGate(), 25L);
   }

   private static boolean write(Path file, List<HeardLibrary.Entry> entries, SafeFile.Mover mover, OnceGate log, long pauseMs) {
      try {
         Files.createDirectories(file.toAbsolutePath().getParent());
         Path target = SafeFile.writeTarget(file.toAbsolutePath());
         Path tmp = Files.createTempFile(target.getParent(), file.getFileName() + ".", ".tmp");

         try {
            SafeFile.writeDurably(tmp, toJson(entries));
            SafeFile.replace(tmp, target, mover, 6, pauseMs);
         } finally {
            Files.deleteIfExists(tmp);
         }

         return true;
      } catch (IOException var12) {
         if (log.shouldLog()) {
            LOG.warn("Couldn't save the recently heard songs (not logged again until a save works): {}", LogText.of(var12));
         }

         return false;
      }
   }

   static List<HeardLibrary.Entry> fitting(List<HeardLibrary.Entry> entries) {
      long bytes = 32L;

      for (int i = 0; i < entries.size(); i++) {
         bytes += (long)toJson(List.of(entries.get(i))).getBytes(StandardCharsets.UTF_8).length;
         if (bytes > 900000L) {
            return List.copyOf(entries.subList(0, i));
         }
      }

      return entries;
   }

   static String toJson(List<HeardLibrary.Entry> entries) {
      JsonArray array = new JsonArray();

      for (HeardLibrary.Entry e : entries) {
         JsonObject o = new JsonObject();
         o.addProperty("title", e.title);
         o.addProperty("artist", e.artist);
         o.addProperty("album", e.album);
         o.addProperty("lengthMs", e.lengthMs);
         o.addProperty("cover", e.coverUrl);
         o.addProperty("uri", e.uri);
         o.addProperty("player", e.player);
         if (!e.playerName.isEmpty()) {
            o.addProperty("playerName", e.playerName);
         }

         array.add(o);
      }

      JsonObject root = new JsonObject();
      root.add("songs", array);
      return new Gson().toJson(root);
   }

   static List<HeardLibrary.Entry> read(Path file) {
      return load(file, SafeFile::readText, 3, 150L).songs();
   }

   static HeardLibrary.Loaded load(Path file, SafeFile.Reader reader, int tries, long pauseMs) {
      return load(file, reader, tries, pauseMs, Files::isReadable);
   }

   static HeardLibrary.Loaded load(Path file, SafeFile.Reader reader, int tries, long pauseMs, Predicate<Path> readable) {
      List<HeardLibrary.Entry> out = new ArrayList<>();
      if (file.toAbsolutePath().getParent() != null) {
         Leftovers.cleanTempsOf(file.toAbsolutePath(), System.currentTimeMillis());
         Leftovers.cleanTemps(file.toAbsolutePath().getParent(), OLD_TEMP, System.currentTimeMillis());
      }

      if (!Files.isRegularFile(file)) {
         return new HeardLibrary.Loaded(out, false);
      } else if (SafeFile.tooBig(file)) {
         LOG.warn("The recently heard file is far too big to be ours, starting empty (kept a copy as heard.json.bad)");
         keepCopy(file);
         return new HeardLibrary.Loaded(out, false);
      } else {
         String text;
         try {
            text = SafeFile.readText(file, reader, tries, pauseMs);
         } catch (NoSuchFileException var12) {
            return new HeardLibrary.Loaded(out, false);
         } catch (CharacterCodingException var13) {
            LOG.warn("The recently heard file isn't valid text, starting empty (kept a copy as heard.json.bad): {}", LogText.of(var13));
            keepCopy(file);
            return new HeardLibrary.Loaded(out, false);
         } catch (IOException var14) {
            if (!readable.test(file)) {
               try {
                  Path moved = SafeFile.moveAside(file);
                  LOG.warn(
                     "The recently heard file {} can't be read (permissions), so it was moved to {} and a new one will be started.",
                     LogText.of(file),
                     LogText.of(moved)
                  );
                  return new HeardLibrary.Loaded(out, false);
               } catch (RuntimeException | IOException var11) {
                  LOG.warn("The recently heard file {} can't be read and couldn't be moved aside: {}", LogText.of(file), LogText.of(var11));
               }
            }

            LOG.warn(
               "Couldn't read {}; recently heard songs won't be saved this session. Check the file's permissions or whether another program has it open: {}",
               LogText.of(file),
               LogText.of(var14)
            );
            return new HeardLibrary.Loaded(out, true);
         }

         if (text.isBlank()) {
            return new HeardLibrary.Loaded(out, false);
         } else {
            try {
               readSongs(text, out);
            } catch (RuntimeException var10) {
               out.clear();
               LOG.warn("The recently heard file is damaged, starting empty (kept a copy as heard.json.bad): {}", LogText.of(var10));
               keepCopy(file);
            }

            return new HeardLibrary.Loaded(out, false);
         }
      }
   }

   private static void keepCopy(Path file) {
      try {
         SafeFile.keepBad(file);
      } catch (RuntimeException | IOException var2) {
         LOG.warn("Couldn't keep a copy of the damaged recently heard file: {}", LogText.of(var2));
      }
   }

   private static void readSongs(String text, List<HeardLibrary.Entry> out) {
      JsonElement root = (JsonElement)new Gson().fromJson(text, JsonElement.class);
      if (root != null && root.isJsonObject()) {
         JsonElement songs = root.getAsJsonObject().get("songs");
         if (songs != null && !songs.isJsonNull()) {
            if (!songs.isJsonArray()) {
               throw new IllegalStateException("\"songs\" is not a list");
            } else {
               Set<String> keys = new HashSet<>();

               for (HeardLibrary.Entry x : out) {
                  keys.add(x.key());
               }

               for (JsonElement e : songs.getAsJsonArray()) {
                  try {
                     if (e.isJsonObject()) {
                        JsonObject o = e.getAsJsonObject();
                        String title = text(o, "title");
                        if (!title.isEmpty()) {
                           HeardLibrary.Entry entry = new HeardLibrary.Entry(
                              title,
                              text(o, "artist"),
                              text(o, "album"),
                              Math.max(0L, number(o, "lengthMs")),
                              text(o, "cover"),
                              text(o, "uri"),
                              text(o, "player"),
                              text(o, "playerName")
                           );
                           if (out.size() < 200 && keys.add(entry.key())) {
                              out.add(entry);
                           }
                        }
                     }
                  } catch (RuntimeException var10) {
                  }
               }
            }
         }
      } else {
         throw new IllegalStateException("not a JSON object");
      }
   }

   private static String text(JsonObject o, String name) {
      JsonElement e = o.get(name);
      return e != null && e.isJsonPrimitive() ? clip(Track.clean(e.getAsString())) : "";
   }

   private static long number(JsonObject o, String name) {
      JsonElement e = o.get(name);

      try {
         return e != null && e.isJsonPrimitive() ? e.getAsLong() : 0L;
      } catch (NumberFormatException var4) {
         return 0L;
      }
   }

   static List<LibraryItem> filter(List<HeardLibrary.Entry> all, String query) {
      String[] words = SettingsSearch.fold(query).strip().split("\\s+");
      List<LibraryItem> found = new ArrayList<>();

      for (HeardLibrary.Entry e : all) {
         String hay = SettingsSearch.fold(e.title + " " + e.artist + " " + e.album);
         boolean matches = true;

         for (String w : words) {
            if (!hay.contains(w)) {
               matches = false;
               break;
            }
         }

         if (matches) {
            found.add(e.item());
         }
      }

      return found;
   }

   @Override
   public CompletableFuture<SpotifyLibrary.Page<LibraryItem>> search(String query, int offset) {
      return query.isBlank() ? done(SpotifyLibrary.Page.empty()) : done(page(filter(this.snapshot(), query), offset));
   }

   @Override
   public CompletableFuture<SpotifyLibrary.Page<LibraryItem>> liked(int offset) {
      return done(page(filter(this.snapshot(), ""), offset));
   }

   @Override
   public CompletableFuture<SpotifyLibrary.Page<LibraryPlaylist>> playlists(int offset) {
      return done(SpotifyLibrary.Page.empty());
   }

   @Override
   public CompletableFuture<SpotifyLibrary.Page<LibraryItem>> playlist(LibraryPlaylist playlist, int offset) {
      return done(SpotifyLibrary.Page.empty());
   }

   @Override
   public CompletableFuture<String> play(LibraryItem item, List<LibraryItem> after) {
      HeardLibrary.Entry entry = null;

      for (HeardLibrary.Entry e : this.snapshot()) {
         if (e.key().equals(item.id())) {
            entry = e;
            break;
         }
      }

      if (entry == null) {
         return done(Tr.t("This player can't start songs from here"));
      } else {
         HeardLibrary.Entry chosen = entry;
         return CompletableFuture.supplyAsync(() -> {
            return switch (this.start(chosen)) {
               case STARTED -> "";
               case CANT -> Tr.t("This player can't start songs from here");
               case NOT_RUNNING -> Tr.t("%s isn't open, so it can't play this", chosen.shownPlayer());
            };
         });
      }
   }

   @Override
   public CompletableFuture<String> playPlaylist(LibraryPlaylist playlist) {
      return done(Tr.t("This player can't start songs from here"));
   }

   HeardLibrary.Start start(HeardLibrary.Entry entry) {
      if (!entry.uri.isEmpty() && !entry.player.isEmpty() && this.opener.available()) {
         List<String> schemes = this.opener.schemes(entry.player);
         if (schemes == null) {
            return HeardLibrary.Start.NOT_RUNNING;
         } else {
            String uri = openableUri(entry.uri, schemes);
            return uri != null && this.opener.open(entry.player, uri) ? HeardLibrary.Start.STARTED : HeardLibrary.Start.CANT;
         }
      } else {
         return HeardLibrary.Start.CANT;
      }
   }

   @Nullable
   public static String openableUri(String uri, List<String> schemes) {
      String scheme = schemeOf(uri);
      if (scheme.equals("https") || scheme.equals("http")) {
         try {
            URI u = URI.create(uri);
            String[] parts = u.getPath() == null ? new String[0] : u.getPath().split("/");
            if ("open.spotify.com".equals(u.getHost()) && parts.length >= 3 && parts[1].equals("track") && !parts[2].isEmpty() && schemes.contains("spotify")) {
               return "spotify:track:" + parts[2];
            }
         } catch (IllegalArgumentException var5) {
            return null;
         }
      }

      if (scheme.isEmpty()) {
         return null;
      } else {
         boolean fileToo = scheme.equals("file") && (schemes.contains("http") || schemes.contains("https"));
         return !schemes.contains(scheme) && !fileToo ? null : uri;
      }
   }

   static String schemeOf(String uri) {
      int colon = uri.indexOf(58);
      if (colon <= 0) {
         return "";
      } else {
         String scheme = uri.substring(0, colon).toLowerCase(Locale.ROOT);
         return scheme.matches("[a-z][a-z0-9+.-]*") ? scheme : "";
      }
   }

   static <T> SpotifyLibrary.Page<T> page(List<T> all, int offset) {
      int from = Math.max(0, Math.min(offset, all.size()));
      return new SpotifyLibrary.Page<>(List.copyOf(all.subList(from, Math.min(all.size(), from + 50))), all.size(), from);
   }

   private static <T> CompletableFuture<T> done(T value) {
      return CompletableFuture.completedFuture(value);
   }

   static record Entry(String title, String artist, String album, long lengthMs, String coverUrl, String uri, String player, String playerName) {
      Entry(String title, String artist, String album, long lengthMs, String coverUrl, String uri, String player) {
         this(title, artist, album, lengthMs, coverUrl, uri, player, "");
      }

      String shownPlayer() {
         return this.playerName.isEmpty() ? MprisSource.prettyName(this.player) : this.playerName;
      }

      String key() {
         return (this.artist + " – " + this.title).toLowerCase(Locale.ROOT);
      }

      LibraryItem item() {
         return new LibraryItem(this.key(), this.uri, this.title, this.artist, this.album, this.coverUrl, this.lengthMs, "");
      }
   }

   static record Loaded(List<HeardLibrary.Entry> songs, boolean failed) {
   }

   public interface Opener {
      boolean available();

      @Nullable
      List<String> schemes(String var1);

      boolean open(String var1, String var2);
   }

   static enum Start {
      STARTED,
      CANT,
      NOT_RUNNING;
   }
}
