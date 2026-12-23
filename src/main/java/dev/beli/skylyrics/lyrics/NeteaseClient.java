package dev.beli.skylyrics.lyrics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.beli.skylyrics.media.TitleCleaner;
import dev.beli.skylyrics.media.Track;
import dev.beli.skylyrics.util.Net;
import java.io.IOException;
import java.io.InputStream;
import java.lang.Character.UnicodeScript;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

public final class NeteaseClient implements LyricsSource {
   private static final String BASE = "https://music.163.com/api";
   private static final double DURATION_SLACK_S = 4.0;
   private static final double STRICT_SLACK_S = 1.0;
   private static final Pattern LABELLED = Pattern.compile("\\s*([^:：\\[\\]]{1,20}?)\\s*[:：].*");
   private static final Set<String> CREDIT_LABELS = Set.of(
      "作词",
      "作曲",
      "编曲",
      "词",
      "曲",
      "编",
      "制作",
      "制作人",
      "监制",
      "策划",
      "统筹",
      "出品",
      "发行",
      "演唱",
      "主唱",
      "主人声",
      "和声",
      "和音",
      "和声编写",
      "合声",
      "配唱",
      "配唱制作人",
      "人声编辑",
      "吉他",
      "贝斯",
      "鼓",
      "键盘",
      "弦乐",
      "钢琴",
      "打击乐",
      "录音",
      "录音师",
      "录音工程",
      "录音助理",
      "录音工程师",
      "混音",
      "混音师",
      "混音助理",
      "混音工程师",
      "母带",
      "母带处理",
      "母带工程师",
      "音频工程师",
      "歌词翻译",
      "翻译",
      "歌词",
      "文案",
      "封面",
      "企划",
      "制作公司",
      "录音室",
      "混音室",
      "母带室",
      "op",
      "sp",
      "lyrics",
      "lyricist",
      "music",
      "composer",
      "arranger",
      "arrangement",
      "producer",
      "producers",
      "vocals",
      "chorus",
      "backing vocals",
      "guitar",
      "guitars",
      "bass",
      "drums",
      "keyboards",
      "piano",
      "percussion",
      "strings",
      "mixing",
      "mastering",
      "recording",
      "engineering",
      "programming",
      "translation",
      "作詞",
      "作曲家",
      "編曲"
   );
   private static final Pattern CREDIT_WORD = Pattern.compile("作|编|制|录|混|母带|监|策划|统筹|出品|发行|吉他|贝斯|鼓|键盘|弦|和声|和音|人声|版权|翻译|企划|总监|工程");
   private static final Pattern HAN_ONLY = Pattern.compile("\\p{IsHan}+");
   private static final Pattern HAN_LABEL = Pattern.compile("\\p{IsHan}{2,8}");
   private static final Pattern TIMED = Pattern.compile("(?m)^\\[\\d{1,3}:\\d{1,2}");
   private static final Pattern PLACEHOLDER = Pattern.compile("纯音乐(?:\\s*[,，、:：-]?\\s*(?:请欣赏|请您欣赏))?[\\s。.!！]*|.{0,15}纯音乐.{0,10}请[您你]?欣赏[\\s。.!！]*");
   static final int MAX_REPLY = 2097152;
   private static final Duration BODY_TIMEOUT = Duration.ofSeconds(20L);
   @Nullable
   private volatile HttpClient httpClient;
   private final String userAgent;
   private final String base;
   private static final double EXACT_TITLE_RANK = 0.25;
   static final int MAX_COPIES = 3;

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

   public NeteaseClient(String modVersion) {
      this(modVersion, "https://music.163.com/api");
   }

   NeteaseClient(String modVersion, String base) {
      this.userAgent = "BelisSkyLyrics/" + modVersion + " (https://github.com/arbelonson-source/belis-skylyrics)";
      this.base = base;
   }

   @Override
   public LrclibClient.Result find(Track track) throws IOException, InterruptedException {
      return this.find(track, () -> true);
   }

   @Override
   public LrclibClient.Result find(Track track, BooleanSupplier wanted) throws IOException, InterruptedException {
      String title = TitleCleaner.forSearch(track.title());
      if (title.isBlank()) {
         return LrclibClient.Result.NOT_FOUND;
      } else {
         String artist = TitleCleaner.mainArtist(track.artist());
         List<Long> ids = this.bestMatches(title + " " + artist, track, wanted);
         if (ids.isEmpty() && !artist.isBlank()) {
            ids = this.bestMatches(title, track, wanted);
         }

         for (long id : ids) {
            LrclibClient.Result r = this.lyrics(id, wanted);
            if (r.found()) {
               return r;
            }
         }

         return LrclibClient.Result.NOT_FOUND;
      }
   }

   private List<Long> bestMatches(String query, Track track, BooleanSupplier wanted) throws IOException, InterruptedException {
      JsonObject answer = this.get("/search/get?type=1&limit=20&s=" + URLEncoder.encode(query.strip(), StandardCharsets.UTF_8), wanted);
      JsonObject result = object(answer, "result");
      if (result != null && result.get("songs") instanceof JsonArray songs) {
         String var24 = key(TitleCleaner.mainArtist(track.artist()));
         String wantTitle = key(TitleCleaner.forSearch(track.title()));
         double seconds = (double)track.lengthMs() / 1000.0;
         LinkedHashMap ranks = new LinkedHashMap();
         HashSet fittingArtists = new HashSet();

         for (JsonElement el : songs) {
            if (el instanceof JsonObject) {
               JsonObject song = (JsonObject)el;
               if (TitleCleaner.sameSong(track.title(), string(song, "name"))) {
                  Long songId = number(song, "id");
                  if (songId != null) {
                     Long duration = number(song, "duration");
                     double diff = seconds > 0.0 && duration != null ? Math.abs((double)duration.longValue() / 1000.0 - seconds) : -1.0;
                     boolean sameArtist = sameArtist(song, var24);
                     if (sameArtist || !otherLatinArtist(song, var24)) {
                        boolean ok = diff < 0.0 ? sameArtist : (sameArtist ? diff <= 4.0 : diff <= 1.0);
                        double rank = diff < 0.0 ? 0.0 : diff + (sameArtist ? 0.0 : 4.0);
                        if (!key(TitleCleaner.forSearch(string(song, "name"))).equals(wantTitle)) {
                           rank += 0.25;
                        }

                        if (ok && var24.isEmpty()) {
                           fittingArtists.add(firstArtist(song));
                        }

                        if (ok && rank < ranks.getOrDefault(songId, Double.MAX_VALUE)) {
                           ranks.put(songId, rank);
                        }
                     }
                  }
               }
            }
         }

         return fittingArtists.size() > 1 ? List.of() : ranks.entrySet().stream().sorted(Entry.comparingByValue()).limit(3L).map(Entry::getKey).toList();
      } else {
         return List.of();
      }
   }

   private static String firstArtist(JsonObject song) {
      if (song.get("artists") instanceof JsonArray artists && !artists.isEmpty() && artists.get(0) instanceof JsonObject o) {
         return key(string(o, "name"));
      }

      return "";
   }

   private static boolean otherLatinArtist(JsonObject song, String wantArtist) {
      if (!wantArtist.isEmpty() && latin(wantArtist) && song.get("artists") instanceof JsonArray artists) {
         boolean var8 = false;

         for (JsonElement a : artists) {
            if (a instanceof JsonObject) {
               JsonObject o = (JsonObject)a;
               String name = key(string(o, "name"));
               if (!name.isEmpty()) {
                  if (!latin(name)) {
                     return false;
                  }

                  var8 = true;
               }
            }
         }

         return var8;
      } else {
         return false;
      }
   }

   private static boolean latin(String key) {
      return key.codePoints().allMatch(c -> !Character.isLetter(c) || UnicodeScript.of(c) == UnicodeScript.LATIN);
   }

   private static boolean sameArtist(JsonObject song, String wantArtist) {
      if (!wantArtist.isEmpty() && song.get("artists") instanceof JsonArray artists) {
         for (JsonElement a : artists) {
            if (a instanceof JsonObject o) {
               String name = key(string(o, "name"));
               if (!name.isEmpty() && (name.contains(wantArtist) || wantArtist.contains(name))) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   static boolean isPlaceholder(String text) {
      boolean any = false;

      for (String row : text.split("\\R")) {
         String line = row.replaceAll("\\[[^\\[\\]]*]", "").strip();
         if (!line.isEmpty()) {
            if (!PLACEHOLDER.matcher(line).matches()) {
               return false;
            }

            any = true;
         }
      }

      return any;
   }

   private LrclibClient.Result lyrics(long id, BooleanSupplier wanted) throws IOException, InterruptedException {
      JsonObject answer = this.get("/song/lyric?lv=1&tv=-1&rv=-1&id=" + id, wanted);
      JsonObject lrc = object(answer, "lrc");
      String text = lrc == null ? "" : clean(string(lrc, "lyric"));
      if (bool(answer, "pureMusic") || isPlaceholder(text)) {
         return new LrclibClient.Result(null, null, true);
      } else if (text.isBlank()) {
         return LrclibClient.Result.NOT_FOUND;
      } else {
         return TIMED.matcher(text).find()
            ? new LrclibClient.Result(text, null, false).withRomaji(romanised(answer))
            : new LrclibClient.Result(null, text, false);
      }
   }

   @Nullable
   private static String romanised(JsonObject answer) {
      JsonObject roman = object(answer, "romalrc");
      String text = roman == null ? "" : clean(string(roman, "lyric"));
      return TIMED.matcher(text).find() ? text : null;
   }

   static String clean(String lyric) {
      String[] lines = lyric.split("\\R");
      boolean[] drop = new boolean[lines.length];

      for (int i = 0; i < lines.length; i++) {
         drop[i] = lines[i].strip().startsWith("{");
      }

      for (int i = 0; i < lines.length && neutralOrCredit(lines[i]); i++) {
         drop[i] |= isCredit(lines[i]);
      }

      for (int i = lines.length - 1; i >= 0 && neutralOrCredit(lines[i]); i--) {
         drop[i] |= isCredit(lines[i]);
      }

      StringBuilder out = new StringBuilder();

      for (int i = 0; i < lines.length; i++) {
         if (!drop[i]) {
            out.append(lines[i]).append('\n');
         }
      }

      return out.toString().strip();
   }

   static String withoutLeadingCredits(String lyric) {
      String[] lines = lyric.split("\\R");
      boolean[] drop = new boolean[lines.length];
      boolean any = false;

      for (int i = 0; i < lines.length; i++) {
         String t = LrcParser.withoutLeadingUnseen(lines[i]).strip();
         if (listedHanCredit(t)) {
            any = true;
            drop[i] = true;
         } else if (!t.isEmpty() && !onlyBrackets(t)) {
            break;
         }
      }

      if (!any) {
         return lyric;
      } else {
         StringBuilder out = new StringBuilder();

         for (int ix = 0; ix < lines.length; ix++) {
            if (!drop[ix]) {
               out.append(lines[ix]).append('\n');
            }
         }

         return out.toString().strip();
      }
   }

   private static boolean listedHanCredit(String line) {
      String label = label(line);
      return label != null && HAN_ONLY.matcher(label).matches() && CREDIT_LABELS.contains(label);
   }

   private static int afterBrackets(String line) {
      int i = 0;

      while (i < line.length() && line.charAt(i) == '[') {
         int close = line.indexOf(93, i + 1);
         if (close < 0) {
            break;
         }

         i = close + 1;
      }

      return i;
   }

   private static boolean onlyBrackets(String line) {
      return afterBrackets(line) == line.length();
   }

   @Nullable
   private static String label(String line) {
      Matcher m = LABELLED.matcher(line).region(afterBrackets(line), line.length());
      return m.matches() ? m.group(1).strip() : null;
   }

   private static boolean neutralOrCredit(String line) {
      String t = line.strip();
      return t.isEmpty() || t.startsWith("{") || onlyBrackets(t) || isCredit(t);
   }

   private static boolean isCredit(String line) {
      String label = label(line.strip());
      return label == null
         ? false
         : CREDIT_LABELS.contains(label.toLowerCase(Locale.ROOT)) || HAN_LABEL.matcher(label).matches() && CREDIT_WORD.matcher(label).find();
   }

   static String key(String s) {
      return TitleCleaner.key(s);
   }

   private static String string(JsonObject o, String key) {
      return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : "";
   }

   private static boolean bool(JsonObject o, String key) {
      return o.has(key) && o.get(key).isJsonPrimitive() && o.get(key).getAsBoolean();
   }

   @Nullable
   private static JsonObject object(JsonObject o, String key) {
      return o.get(key) instanceof JsonObject child ? child : null;
   }

   private JsonObject get(String pathAndQuery, BooleanSupplier wanted) throws IOException, InterruptedException {
      LyricsSource.stopUnlessWanted(wanted);
      HttpRequest request = HttpRequest.newBuilder(URI.create(this.base + pathAndQuery))
         .timeout(Duration.ofSeconds(10L))
         .header("User-Agent", this.userAgent)
         .header("Accept", "application/json")
         .GET()
         .build();
      HttpResponse<InputStream> response = Net.getFromSite(this.http(), request);

      String body;
      try (InputStream in = response.body()) {
         if (response.statusCode() / 100 != 2) {
            throw new LrclibClient.StatusException(response.statusCode(), LrclibClient.retryAfterMs(response.headers().firstValue("Retry-After").orElse(null)));
         }

         Net.closeAfter(in, BODY_TIMEOUT);
         body = Net.readText(in, 2097152);
      }

      if (JsonParser.parseString(body) instanceof JsonObject o && codeOk(o)) {
         return o;
      }

      throw new IOException("NetEase refused the request: " + body.substring(0, Math.min(120, body.length())));
   }

   static boolean codeOk(JsonObject o) {
      if (!o.has("code")) {
         return true;
      } else {
         JsonElement code = o.get("code");
         if (!code.isJsonPrimitive()) {
            return false;
         } else {
            try {
               return code.getAsInt() == 200;
            } catch (NumberFormatException var3) {
               return false;
            }
         }
      }
   }

   @Nullable
   private static Long number(JsonObject o, String key) {
      JsonElement e = o.get(key);
      if (e != null && e.isJsonPrimitive()) {
         try {
            return e.getAsLong();
         } catch (NumberFormatException var4) {
            return null;
         }
      } else {
         return null;
      }
   }
}
