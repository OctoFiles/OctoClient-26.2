package dev.beli.skylyrics.lyrics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.beli.skylyrics.media.TitleCleaner;
import dev.beli.skylyrics.media.Track;
import dev.beli.skylyrics.util.Net;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.function.BooleanSupplier;
import org.jspecify.annotations.Nullable;

public final class LrclibClient implements LyricsSource {
   private static final String BASE = "https://lrclib.net/api";
   private static final double DURATION_SLACK_S = 4.0;
   private static final double DURATION_MAX_S = 20.0;
   private static final double NO_ARTIST_SLACK_S = 3.0;
   static final int MAX_REPLY = 2097152;
   private static final Duration BODY_TIMEOUT = Duration.ofSeconds(20L);
   @Nullable
   private volatile HttpClient httpClient;
   private final String userAgent;
   private final String base;
   private static final int EXACT_TITLE_BONUS = 5;

   private HttpClient http() {
      HttpClient c = this.httpClient;
      if (c == null) {
         synchronized (this) {
            c = this.httpClient;
            if (c == null) {
               this.httpClient = c = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6L)).followRedirects(Redirect.NEVER).build();
            }
         }
      }

      return c;
   }

   public LrclibClient(String version) {
      this(version, "https://lrclib.net/api");
   }

   LrclibClient(String version, String base) {
      this.userAgent = "BelisSkyLyrics/" + version + " (https://github.com/arbelonson-source/belis-skylyrics)";
      this.base = base;
   }

   @Override
   public LrclibClient.Result find(Track track) throws IOException, InterruptedException {
      return this.find(track, () -> true);
   }

   @Override
   public LrclibClient.Result find(Track track, BooleanSupplier wanted) throws IOException, InterruptedException {
      String title = TitleCleaner.forSearch(track.title());
      String artist = track.artist();
      double seconds = (double)track.lengthMs() / 1000.0;
      LrclibClient.Result weakExact = null;
      if (!artist.isEmpty() && seconds > 0.0) {
         Map<String, String> q = new LinkedHashMap<>();
         q.put("track_name", title);
         q.put("artist_name", artist);
         if (!track.album().isEmpty()) {
            q.put("album_name", track.album());
         }

         q.put("duration", Long.toString(Math.round(seconds)));
         JsonElement exact = null;

         try {
            exact = this.get("/get", q, wanted);
         } catch (LrclibClient.StatusException var13) {
            if (var13.status() < 500) {
               throw var13;
            }
         }

         if (exact != null && exact.isJsonObject()) {
            LrclibClient.Result r = toResult(exact.getAsJsonObject());
            if (r.found()) {
               if (r.hasTimedLines() || r.instrumental()) {
                  return r;
               }

               weakExact = r;
            }
         }
      }

      boolean titleOnly = artist.isEmpty();
      String main = TitleCleaner.mainArtist(artist);
      LrclibClient.Result[] far = new LrclibClient.Result[]{null};
      LrclibClient.Result best = this.searchBest(Map.of("track_name", title, "artist_name", artist), seconds, title, null, titleOnly, far, wanted);
      if (best == null && !artist.isEmpty() && !main.equals(artist)) {
         best = this.searchBest(Map.of("track_name", title, "artist_name", main), seconds, title, null, false, far, wanted);
      }

      if (best == null) {
         best = this.searchBest(Map.of("q", (title + " " + main).trim()), seconds, title, main, titleOnly, far, wanted);
      }

      if (best == null && weakExact == null) {
         String bare = TitleCleaner.withoutVersionBrackets(track.title());
         if (!bare.isBlank() && !bare.equals(title)) {
            best = this.searchBest(Map.of("track_name", bare, "artist_name", artist), seconds, title, null, titleOnly, far, wanted);
            if (best == null) {
               best = this.searchBest(Map.of("q", (bare + " " + main).trim()), seconds, title, main, titleOnly, far, wanted);
            }
         }
      }

      if (best == null) {
         best = far[0];
      }

      if (best == null || weakExact != null && shows(best, track.lengthMs()) <= shows(weakExact, track.lengthMs())) {
         return weakExact != null ? weakExact : LrclibClient.Result.NOT_FOUND;
      } else {
         return best;
      }
   }

   private static int shows(LrclibClient.Result r, long lengthMs) {
      Lyrics shown = LyricsService.parse(r, lengthMs);
      return shown.isEmpty() ? 0 : (shown.synced() ? 2 : 1);
   }

   @Nullable
   private LrclibClient.Result searchBest(
      Map<String, String> query,
      double seconds,
      String title,
      @Nullable String mainArtist,
      boolean titleOnly,
      LrclibClient.Result[] far,
      BooleanSupplier wanted
   ) throws IOException, InterruptedException {
      if (query.values().stream().allMatch(String::isBlank)) {
         return null;
      } else {
         JsonElement json = this.get("/search", query, wanted);
         if (json == null) {
            return null;
         } else if (!json.isJsonArray()) {
            throw new IOException("LRCLIB sent a search reply that isn't a list");
         } else {
            JsonArray results = json.getAsJsonArray();
            String wantArtist = mainArtist == null ? "" : TitleCleaner.key(mainArtist);
            JsonObject best = null;
            int bestScore = Integer.MIN_VALUE;
            Set<String> sameTitleArtists = new HashSet<>();

            for (JsonElement e : results) {
               if (e.isJsonObject()) {
                  JsonObject o = e.getAsJsonObject();
                  if (TitleCleaner.sameSong(title, string(o, "trackName"))) {
                     if (!wantArtist.isEmpty()) {
                        String name = TitleCleaner.key(string(o, "artistName"));
                        if (name.isEmpty() || !name.contains(wantArtist) && !wantArtist.contains(name)) {
                           continue;
                        }
                     }

                     int score = 0;
                     boolean lengthScored = false;
                     Lyrics shown = LyricsService.parse(toResult(o), Math.round(seconds * 1000.0));
                     if (shown.synced() && !shown.isEmpty()) {
                        score += 100;
                     } else if (!shown.isEmpty()) {
                        score += 20;
                     } else if (!shown.instrumental()) {
                        continue;
                     }

                     Double duration = duration(o);
                     if ((!(seconds > 0.0) || duration != null || !o.has("duration") || o.get("duration").isJsonNull())
                        && (!titleOnly || !(seconds > 0.0) || duration != null)) {
                        if (seconds > 0.0 && duration != null) {
                           lengthScored = true;
                           double diff = Math.abs(duration - seconds);
                           if (diff > 20.0 || titleOnly && diff > 3.0 || shown.isEmpty() && diff > 4.0) {
                              continue;
                           }

                           if (diff <= 4.0) {
                              score += 60 - (int)(diff * 5.0);
                           } else {
                              score -= (int)Math.min(200.0, diff * 2.0);
                           }
                        }

                        if (!lengthScored
                           && TitleCleaner.key(TitleCleaner.forSearch(string(o, "trackName"))).equals(TitleCleaner.key(TitleCleaner.forSearch(title)))) {
                           score += 5;
                        }

                        if (titleOnly) {
                           sameTitleArtists.add(TitleCleaner.key(string(o, "artistName")));
                        }

                        if (score > bestScore) {
                           bestScore = score;
                           best = o;
                        }
                     }
                  }
               }
            }

            if (best == null) {
               return null;
            } else if (titleOnly && sameTitleArtists.size() > 1) {
               return null;
            } else if (bestScore < 0) {
               if (far[0] == null) {
                  far[0] = toResult(best);
               }

               return null;
            } else {
               return toResult(best);
            }
         }
      }
   }

   @Nullable
   private static Double duration(JsonObject o) {
      if (!hasText(o, "duration")) {
         return null;
      } else {
         try {
            double d = o.get("duration").getAsDouble();
            return Double.isFinite(d) ? d : null;
         } catch (NumberFormatException var3) {
            return null;
         }
      }
   }

   private static LrclibClient.Result toResult(JsonObject o) {
      return new LrclibClient.Result(lyricsText(o, "syncedLyrics"), lyricsText(o, "plainLyrics"), bool(o, "instrumental"));
   }

   @Nullable
   private static String lyricsText(JsonObject o, String key) {
      return hasText(o, key) ? withoutCredits(o.get(key).getAsString()) : null;
   }

   @Nullable
   static String withoutCredits(@Nullable String text) {
      if (text == null) {
         return null;
      } else {
         String rest = NeteaseClient.withoutLeadingCredits(text);
         return rest.isBlank() ? null : rest;
      }
   }

   private static boolean hasText(JsonObject o, String key) {
      return o.has(key) && o.get(key).isJsonPrimitive() && !o.get(key).getAsString().isBlank();
   }

   private static String string(JsonObject o, String key) {
      return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : "";
   }

   private static boolean bool(JsonObject o, String key) {
      return o.has(key) && o.get(key).isJsonPrimitive() && o.get(key).getAsBoolean();
   }

   @Nullable
   private JsonElement get(String path, Map<String, String> query, BooleanSupplier wanted) throws IOException, InterruptedException {
      LyricsSource.stopUnlessWanted(wanted);
      StringJoiner qs = new StringJoiner("&");
      query.forEach((k, v) -> {
         if (!v.isBlank()) {
            qs.add(k + "=" + URLEncoder.encode(v, StandardCharsets.UTF_8));
         }
      });
      HttpRequest request = HttpRequest.newBuilder(URI.create(this.base + path + "?" + qs))
         .timeout(Duration.ofSeconds(10L))
         .header("User-Agent", this.userAgent)
         .header("Accept", "application/json")
         .GET()
         .build();
      HttpResponse<InputStream> response = Net.getFromSite(this.http(), request);

      String body;
      try (InputStream in = response.body()) {
         if (response.statusCode() == 404) {
            return null;
         }

         if (response.statusCode() / 100 != 2) {
            throw new LrclibClient.StatusException(response.statusCode(), retryAfterMs(response.headers().firstValue("Retry-After").orElse(null)));
         }

         Net.closeAfter(in, BODY_TIMEOUT);
         body = Net.readText(in, 2097152);
      }

      if (body.isBlank()) {
         throw new IOException("LRCLIB sent an empty reply");
      } else {
         JsonElement json;
         try {
            json = JsonParser.parseString(body);
         } catch (JsonParseException var12) {
            throw new IOException("LRCLIB sent a reply that isn't JSON", var12);
         }

         if (!json.isJsonObject() && !json.isJsonArray()) {
            throw new IOException("LRCLIB sent a reply that isn't lyrics data");
         } else {
            return json;
         }
      }
   }

   public static long retryAfterMs(@Nullable String header) {
      return retryAfterMs(header, Instant.now());
   }

   static long retryAfterMs(@Nullable String header, Instant now) {
      if (header == null) {
         return -1L;
      } else {
         String text = header.strip();

         try {
            long seconds = Long.parseLong(text);
            return seconds >= 0L && seconds <= 86400L ? seconds * 1000L : -1L;
         } catch (NumberFormatException var6) {
            try {
               long ms = Duration.between(now, ZonedDateTime.parse(text, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant()).toMillis();
               return ms > 0L && ms <= 86400000L ? ms : -1L;
            } catch (ArithmeticException | DateTimeParseException var5) {
               return -1L;
            }
         }
      }
   }

   public static record Result(
      @Nullable String synced, @Nullable String plain, boolean instrumental, boolean stopgap, boolean fromBackup, @Nullable String romaji
   ) {
      public static final LrclibClient.Result NOT_FOUND = new LrclibClient.Result(null, null, false);

      public Result(@Nullable String synced, @Nullable String plain, boolean instrumental, boolean stopgap, boolean fromBackup) {
         this(synced, plain, instrumental, stopgap, fromBackup, null);
      }

      public Result(@Nullable String synced, @Nullable String plain, boolean instrumental) {
         this(synced, plain, instrumental, false, false);
      }

      public Result(@Nullable String synced, @Nullable String plain, boolean instrumental, boolean stopgap) {
         this(synced, plain, instrumental, stopgap, false);
      }

      public LrclibClient.Result asFromBackup() {
         return new LrclibClient.Result(this.synced, this.plain, this.instrumental, this.stopgap, true, this.romaji);
      }

      public LrclibClient.Result asStopgap() {
         return new LrclibClient.Result(this.synced, this.plain, this.instrumental, true, this.fromBackup, this.romaji);
      }

      public LrclibClient.Result withRomaji(@Nullable String romajiText) {
         return new LrclibClient.Result(
            this.synced, this.plain, this.instrumental, this.stopgap, this.fromBackup, romajiText != null && !romajiText.isBlank() ? romajiText : null
         );
      }

      public boolean hasSynced() {
         if (this.synced == null) {
            return false;
         } else {
            Lyrics parsed = LrcParser.parseSynced(this.synced);
            return !parsed.isEmpty() || parsed.instrumental();
         }
      }

      public boolean hasTimedLines() {
         return this.synced != null && !LrcParser.parseSynced(this.synced).isEmpty();
      }

      public boolean found() {
         return this.instrumental || this.hasSynced() || this.plain != null;
      }
   }

   public static final class StatusException extends IOException {
      private final int status;
      private final long retryAfterMs;

      StatusException(int status) {
         this(status, -1L);
      }

      StatusException(int status, long retryAfterMs) {
         super("LRCLIB answered " + status);
         this.status = status;
         this.retryAfterMs = retryAfterMs;
      }

      public int status() {
         return this.status;
      }

      public long retryAfterMs() {
         return this.retryAfterMs;
      }
   }
}
