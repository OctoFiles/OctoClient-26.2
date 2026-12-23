package dev.beli.skylyrics.media;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.beli.skylyrics.Tr;
import dev.beli.skylyrics.lyrics.LrclibClient;
import dev.beli.skylyrics.util.LogText;
import java.io.IOException;
import java.net.URLEncoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SpotifyLibrary implements Library {
   private static final Logger LOG = LoggerFactory.getLogger("SkyLyrics");
   public static final int SEARCH_PAGE = 10;
   public static final int PAGE = 50;
   private static final long MAX_WAIT_S = 30L;
   static final int SEARCH_CAP = 1000;
   private final SpotifyWebSource spotify;
   private final Predicate<String> openHere;
   private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "SkyLyrics library");
      t.setDaemon(true);
      return t;
   });
   private final ExecutorService controls = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "SkyLyrics library play");
      t.setDaemon(true);
      return t;
   });
   private final SpotifyLibrary.OwnId me = new SpotifyLibrary.OwnId();
   private final ThreadLocal<CompletableFuture<?>> running = new ThreadLocal<>();
   private final SpotifyLibrary.Caller caller;

   public SpotifyLibrary(SpotifyWebSource spotify) {
      this(spotify, uri -> false);
   }

   public SpotifyLibrary(SpotifyWebSource spotify, Predicate<String> openHere) {
      this(spotify, openHere, spotify::call);
   }

   SpotifyLibrary(SpotifyWebSource spotify, Predicate<String> openHere, SpotifyLibrary.Caller caller) {
      this.spotify = spotify;
      this.openHere = openHere;
      this.caller = caller;
   }

   @Override
   public CompletableFuture<SpotifyLibrary.Page<LibraryItem>> search(String query, int offset) {
      String q = query.strip();
      return q.isEmpty()
         ? CompletableFuture.completedFuture(SpotifyLibrary.Page.empty())
         : this.run(() -> parseSearch(this.get("/search?type=track&limit=10&offset=" + offset + "&q=" + encode(q))).at(offset).capped(1000));
   }

   @Override
   public CompletableFuture<SpotifyLibrary.Page<LibraryItem>> liked(int offset) {
      return this.run(() -> parseSaved(this.get("/me/tracks?limit=50&offset=" + offset)).at(offset));
   }

   @Override
   public CompletableFuture<SpotifyLibrary.Page<LibraryPlaylist>> playlists(int offset) {
      return this.run(() -> parsePlaylists(this.get("/me/playlists?limit=50&offset=" + offset), this.myId()).at(offset));
   }

   @Override
   public CompletableFuture<SpotifyLibrary.Page<LibraryItem>> playlist(LibraryPlaylist playlist, int offset) {
      return this.run(
         () -> parsePlaylistItems(this.get("/playlists/" + encode(playlist.id()) + "/items?limit=50&offset=" + offset, true), playlist.uri()).at(offset)
      );
   }

   @Override
   public CompletableFuture<String> play(LibraryItem item, List<LibraryItem> after) {
      return this.send(playBody(item, after), item.uri());
   }

   @Override
   public CompletableFuture<String> playPlaylist(LibraryPlaylist playlist) {
      JsonObject body = new JsonObject();
      body.addProperty("context_uri", playlist.uri());
      return this.send(body.toString(), playlist.uri());
   }

   private CompletableFuture<String> send(String body, String uri) {
      return this.<String>run(this.controls, () -> {
         HttpResponse<String> response = this.caller.call("PUT", "/me/player/play", body);
         if (response.statusCode() == 404) {
            String device;
            try {
               device = firstDevice(this.get("/me/player/devices"));
            } catch (IOException var6) {
               device = null;
            }

            if (device != null) {
               response = this.caller.call("PUT", "/me/player/play?device_id=" + encode(device), body);
            }
         }

         String outcome = outcome(response.statusCode(), response.body(), uri, this.openHere);
         if (outcome.isEmpty() && this.spotify != null) {
            this.spotify.pressTaken();
         }

         return outcome;
      }).exceptionally(e -> {
         Throwable cause = e instanceof CompletionException && e.getCause() != null ? e.getCause() : e;
         boolean specific = cause instanceof SpotifyWebSource.NotSetUp || MediaTracker.networkFailure(cause);
         return specific ? errorText(cause) : Tr.t("Spotify didn't start the song, try again");
      });
   }

   static String outcome(int status, String uri, Predicate<String> openHere) {
      return outcome(status, null, uri, openHere);
   }

   static String outcome(int status, @Nullable String body, String uri, Predicate<String> openHere) {
      return switch (status) {
         case 200, 202, 204 -> "";
         case 403 -> openHere.test(uri)
         ? ""
         : (premiumMissing(body) ? Tr.t("Spotify Premium is needed to start songs") : Tr.t("Spotify didn't allow that on this device"));
         case 404 -> openHere.test(uri) ? "" : Tr.t("Open Spotify on your computer or phone first");
         default -> Tr.t("Spotify didn't start the song, try again");
      };
   }

   private static boolean premiumMissing(@Nullable String body) {
      JsonObject json = body == null ? null : SpotifyWebSource.object(body);
      JsonObject error = json == null ? null : SpotifyWebSource.child(json, "error");
      String reason = error == null ? null : SpotifyWebSource.string(error, "reason");
      return reason == null || reason.equals("PREMIUM_REQUIRED");
   }

   public static String errorText(@Nullable Throwable error) {
      if (error instanceof SpotifyWebSource.NotSetUp) {
         return Tr.t("Sign in to Spotify on the Music tab to see your songs here");
      } else if (MediaTracker.networkFailure(error)) {
         return Tr.t("Can't reach the internet or Spotify");
      } else {
         return error instanceof IOException && error.getMessage() != null ? error.getMessage() : Tr.t("Something went wrong, try again");
      }
   }

   private <T> CompletableFuture<T> run(SpotifyLibrary.Job<T> job) {
      return this.run(this.worker, job);
   }

   private <T> CompletableFuture<T> run(ExecutorService pool, SpotifyLibrary.Job<T> job) {
      CompletableFuture<T> result = new CompletableFuture<>();
      pool.execute(() -> {
         if (!result.isDone()) {
            this.running.set(result);

            try {
               result.complete(job.run());
            } catch (Throwable var8) {
               if (var8 instanceof IOException && !(var8 instanceof SpotifyWebSource.NotSetUp)) {
                  LOG.info("A Spotify song library request failed: {}", LogText.chain(var8));
               }

               result.completeExceptionally(var8);
               if (var8 instanceof Error error) {
                  throw error;
               }
            } finally {
               this.running.remove();
            }
         }
      });
      return result;
   }

   private void pause(long ms) throws InterruptedException {
      CompletableFuture<?> job = this.running.get();
      if (job == null) {
         Thread.sleep(ms);
      } else {
         try {
            job.get(ms, TimeUnit.MILLISECONDS);
         } catch (TimeoutException var5) {
         } catch (ExecutionException var6) {
         }
      }
   }

   private String get(String path) throws IOException, InterruptedException {
      return this.get(path, false);
   }

   private String get(String path, boolean playlistSongs) throws IOException, InterruptedException {
      HttpResponse<String> response = this.caller.call("GET", path, null);
      if (response.statusCode() == 429) {
         long wait = waitSeconds(response.headers().firstValue("Retry-After").orElse(null));
         if (wait > 30L) {
            throw new IOException(SpotifyWebSource.answerText(429));
         }

         this.pause(Math.max(1L, wait) * 1000L);
         response = this.caller.call("GET", path, null);
      }

      if (response.statusCode() == 403 && playlistSongs && this.spotify.canBrowse() && !SpotifyWebSource.ownerNeedsPremium(response.body())) {
         throw new SpotifyLibrary.SongsHidden();
      } else if (response.statusCode() < 300) {
         if (SpotifyWebSource.object(response.body()) == null) {
            throw new IOException(Tr.t("Spotify didn't answer, try again"));
         } else {
            return response.body();
         }
      } else {
         throw new IOException(
            response.statusCode() != 403
               ? SpotifyWebSource.answerText(response.statusCode())
               : (
                  !this.spotify.canBrowse() && !SpotifyWebSource.ownerNeedsPremium(response.body())
                     ? Tr.t("Sign out and sign in again on the Music tab to use the song library")
                     : SpotifyWebSource.forbiddenText(response.body())
               )
         );
      }
   }

   public static <T> List<T> withoutRepeats(List<?> shown, List<T> page) {
      Set<String> seen = new HashSet<>();

      for (Object o : shown) {
         if (o instanceof LibraryItem item) {
            seen.add(item.id());
         }
      }

      List<T> out = new ArrayList<>();

      for (T ox : page) {
         if (!(ox instanceof LibraryItem item) || seen.add(item.id())) {
            out.add(ox);
         }
      }

      return out;
   }

   static long waitSeconds(@Nullable String header) {
      if (header == null) {
         return 2L;
      } else {
         try {
            return Math.max(0L, Long.parseLong(header.strip()));
         } catch (NumberFormatException var4) {
            long ms = LrclibClient.retryAfterMs(header);
            return ms < 0L ? 2L : (ms + 999L) / 1000L;
         }
      }
   }

   private String myId() throws IOException, InterruptedException {
      return this.me.get(this.spotify.signInGeneration(), () -> {
         JsonObject json = SpotifyWebSource.object(this.get("/me"));
         return json == null ? "" : SpotifyWebSource.orEmpty(SpotifyWebSource.string(json, "id"));
      });
   }

   static String encode(String s) {
      return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
   }

   static SpotifyLibrary.Page<LibraryItem> parseSearch(String body) {
      JsonObject json = SpotifyWebSource.object(body);
      JsonObject tracks = json == null ? null : SpotifyWebSource.child(json, "tracks");
      return tracks == null ? SpotifyLibrary.Page.empty() : page(tracks, entry -> entry, "");
   }

   static SpotifyLibrary.Page<LibraryItem> parseSaved(String body) {
      JsonObject json = SpotifyWebSource.object(body);
      return json == null ? SpotifyLibrary.Page.empty() : page(json, entry -> SpotifyWebSource.child(entry, "track"), "");
   }

   static SpotifyLibrary.Page<LibraryItem> parsePlaylistItems(String body, String playlistUri) {
      JsonObject json = SpotifyWebSource.object(body);
      return json == null ? SpotifyLibrary.Page.empty() : page(json, entry -> {
         JsonObject song = SpotifyWebSource.child(entry, "item");
         return song != null ? song : SpotifyWebSource.child(entry, "track");
      }, playlistUri);
   }

   static SpotifyLibrary.Page<LibraryPlaylist> parsePlaylists(String body, String me) {
      JsonObject json = SpotifyWebSource.object(body);
      if (json == null) {
         return SpotifyLibrary.Page.empty();
      } else {
         List<LibraryPlaylist> out = new ArrayList<>();
         JsonArray entries = SpotifyWebSource.array(json, "items");

         for (JsonObject p : objects(entries)) {
            String id = SpotifyWebSource.string(p, "id");
            if (id != null) {
               JsonObject owner = SpotifyWebSource.child(p, "owner");
               boolean mine = me.isEmpty() || owner != null && me.equals(SpotifyWebSource.string(owner, "id"));
               JsonElement songs = p.get("collaborative");
               boolean shared = songs instanceof JsonElement && songs.isJsonPrimitive() && songs.getAsBoolean();
               JsonObject count = SpotifyWebSource.child(p, "items");
               if (count == null) {
                  count = SpotifyWebSource.child(p, "tracks");
               }

               int songsx = count == null ? 0 : (int)SpotifyWebSource.number(count, "total");
               out.add(
                  new LibraryPlaylist(
                     id,
                     SpotifyWebSource.orEmpty(SpotifyWebSource.string(p, "uri")),
                     plain(SpotifyWebSource.string(p, "name")),
                     SpotifyWebSource.bestImage(SpotifyWebSource.array(p, "images")),
                     songsx,
                     mine || shared
                  )
               );
            }
         }

         return new SpotifyLibrary.Page<>(
            List.copyOf(out), (int)SpotifyWebSource.number(json, "total"), (int)SpotifyWebSource.number(json, "offset"), entries == null ? 0 : entries.size()
         );
      }
   }

   private static SpotifyLibrary.Page<LibraryItem> page(JsonObject list, SpotifyLibrary.Unwrap unwrap, String context) {
      List<LibraryItem> out = new ArrayList<>();
      JsonArray entries = SpotifyWebSource.array(list, "items");

      for (JsonObject entry : objects(entries)) {
         JsonObject song = unwrap.song(entry);
         LibraryItem item = song == null ? null : item(song, context);
         if (item != null) {
            out.add(item);
         }
      }

      int total = (int)SpotifyWebSource.number(list, "total");
      return new SpotifyLibrary.Page<>(List.copyOf(out), total, (int)SpotifyWebSource.number(list, "offset"), entries == null ? 0 : entries.size());
   }

   @Nullable
   static LibraryItem item(JsonObject song, String context) {
      String id = SpotifyWebSource.string(song, "id");
      String uri = SpotifyWebSource.string(song, "uri");
      if (id != null && uri != null && uri.startsWith("spotify:track:")) {
         List<String> names = new ArrayList<>();

         for (JsonObject artist : objects(SpotifyWebSource.array(song, "artists"))) {
            String name = SpotifyWebSource.string(artist, "name");
            if (name != null) {
               names.add(plain(name));
            }
         }

         JsonObject album = SpotifyWebSource.child(song, "album");
         return new LibraryItem(
            id,
            uri,
            plain(SpotifyWebSource.string(song, "name")),
            String.join(", ", names),
            album == null ? "" : plain(SpotifyWebSource.string(album, "name")),
            album == null ? "" : SpotifyWebSource.bestImage(SpotifyWebSource.array(album, "images")),
            SpotifyWebSource.number(song, "duration_ms"),
            context
         );
      } else {
         return null;
      }
   }

   static String plain(@Nullable String name) {
      return Track.cap(Track.clean(SpotifyWebSource.orEmpty(name)), 500);
   }

   private static List<JsonObject> objects(@Nullable JsonArray array) {
      List<JsonObject> out = new ArrayList<>();
      if (array != null) {
         for (JsonElement e : array) {
            if (e.isJsonObject()) {
               out.add(e.getAsJsonObject());
            }
         }
      }

      return out;
   }

   static String playBody(LibraryItem item, List<LibraryItem> after) {
      JsonObject body = new JsonObject();
      if (!item.context().isEmpty()) {
         body.addProperty("context_uri", item.context());
         JsonObject offset = new JsonObject();
         offset.addProperty("uri", item.uri());
         body.add("offset", offset);
      } else {
         JsonArray uris = new JsonArray();
         uris.add(item.uri());

         for (LibraryItem next : after) {
            if (uris.size() >= 50) {
               break;
            }

            if (!next.uri().equals(item.uri())) {
               uris.add(next.uri());
            }
         }

         body.add("uris", uris);
      }

      return body.toString();
   }

   @Nullable
   static String firstDevice(String body) {
      JsonObject json = SpotifyWebSource.object(body);
      String computer = null;
      String any = null;

      for (JsonObject d : objects(json == null ? null : SpotifyWebSource.array(json, "devices"))) {
         if (!flag(d, "is_restricted")) {
            String id = SpotifyWebSource.string(d, "id");
            if (id != null) {
               if (flag(d, "is_active")) {
                  return id;
               }

               if (computer == null && "Computer".equals(SpotifyWebSource.string(d, "type"))) {
                  computer = id;
               }

               if (any == null) {
                  any = id;
               }
            }
         }
      }

      return computer != null ? computer : any;
   }

   private static boolean flag(JsonObject o, String key) {
      JsonElement var3 = o.get(key);
      return var3 instanceof JsonElement && var3.isJsonPrimitive() && var3.getAsBoolean();
   }

   interface Caller {
      HttpResponse<String> call(String var1, String var2, @Nullable String var3) throws IOException, InterruptedException;
   }

   private interface Job<T> {
      T run() throws IOException, InterruptedException;
   }

   static final class OwnId {
      @Nullable
      private String id;
      private long generation;

      synchronized String get(long signIn, SpotifyLibrary.OwnId.Fetch fetch) throws IOException, InterruptedException {
         if (this.id != null && this.generation == signIn) {
            return this.id;
         } else {
            String fresh = fetch.run();
            if (fresh.isEmpty()) {
               this.id = null;
            } else {
               this.id = fresh;
               this.generation = signIn;
            }

            return fresh;
         }
      }

      interface Fetch {
         String run() throws IOException, InterruptedException;
      }
   }

   public static record Page<T>(List<T> items, int total, int offset, int raw) {
      public Page(List<T> items, int total, int offset) {
         this(items, total, offset, items.size());
      }

      SpotifyLibrary.Page<T> at(int start) {
         return new SpotifyLibrary.Page<>(this.items, this.total, start, this.raw);
      }

      SpotifyLibrary.Page<T> capped(int limit) {
         return this.total <= limit ? this : new SpotifyLibrary.Page<>(this.items, limit, this.offset, this.raw);
      }

      public static <T> SpotifyLibrary.Page<T> empty() {
         return new SpotifyLibrary.Page<>(List.of(), 0, 0);
      }

      public int next() {
         int next = this.offset + this.raw;
         return this.raw != 0 && next < this.total ? next : -1;
      }
   }

   public static final class SongsHidden extends IOException {
      public SongsHidden() {
         super(Tr.t("Spotify keeps this playlist's songs hidden, so it plays from the top"));
      }
   }

   private interface Unwrap {
      @Nullable
      JsonObject song(JsonObject var1);
   }
}
