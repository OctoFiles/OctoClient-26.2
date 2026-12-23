package dev.beli.skylyrics.media;

import java.lang.Character.UnicodeScript;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

public final class TitleCleaner {
   private static final Set<String> BROWSERS = Set.of(
      "firefox",
      "chromium",
      "chrome",
      "google-chrome",
      "brave",
      "vivaldi",
      "opera",
      "edge",
      "msedge",
      "zen",
      "librewolf",
      "plasma-browser-integration",
      "floorp",
      "waterfox"
   );
   private static final Pattern BROWSER_NAMED = Pattern.compile("(?i)firefox|chromium|epiphany");
   private static final Pattern NOISE = Pattern.compile(
      "\\s*[(\\[（［【〔][^)\\]）］】〕]*(?:\\b(official|video|lyrics?|audio|visuali[sz]er|hd|hq|4k|mv|m/v|pv|clip|explicit|dance\\s+practice|relay\\s+dance|choreography)\\b|公式|官方|歌詞|歌词|字幕|中字|高音質|高音质|뮤직비디오|(?<![가-힣])가사)[^)\\]）］】〕]*[)\\]）］】〕]",
      2
   );
   private static final Pattern ARTIST_NOISE = Pattern.compile("(?i)(\\s*-\\s*topic|vevo|\\s+official)$");
   private static final String DASHES = "\\-‐‒–—―−－";
   private static final Pattern DASH = Pattern.compile("\\s+[\\-‐‒–—―−－|｜_]\\s+");
   private static final Pattern TOPIC = Pattern.compile("(?i).*\\s-\\s*topic$");
   private static final Pattern VERSION_TAG = Pattern.compile(
      "(?i)(\\d{4}\\s+)?(digital\\s+)?remaster(ed)?(\\s+(\\d{4}|version))?|(\\d{4}\\s+)?(mono|stereo)(\\s+(version|mix))?|live|live (at|from|in) .+|radio edit|(single|album|live|acoustic|demo) version|demo|acoustic|instrumental|stripped|(mtv\\s+)?unplugged|from\\s*[\"“”'‘’«(\\[].+|from\\s[^()\\[\\]]*?\\b(soundtrack|motion picture|film|movie|series|musical|ost)\\b.*|recorded\\s+(live\\s+)?(at|in|from|for|on)\\s.+|bonus track"
   );
   private static final Pattern VERSION_END = Pattern.compile("(?i).*\\b(remix|mix|edit|version|reverb|sped up|slowed(\\s+down)?|remaster(ed)?(\\s+\\d{4})?)$");
   private static final String NOISE_WORD = "(?:official|music|video|audio|lyrics?|visuali[sz]er|hd|4k|mv|clip)";
   private static final String NOISE_ALONE = "(?:official|lyrics?|visuali[sz]er|hd|4k|mv)";
   private static final Pattern NOISE_TAIL = Pattern.compile(
      "(?i)\\s+[|｜\\-‐‒–—―−－]\\s+(?:(?:official|music|video|audio|lyrics?|visuali[sz]er|hd|4k|mv|clip)(?:\\s+(?:official|music|video|audio|lyrics?|visuali[sz]er|hd|4k|mv|clip))+|(?:official|lyrics?|visuali[sz]er|hd|4k|mv))$"
   );
   private static final Pattern TAKE_SHOW = Pattern.compile("(?i)(?:\\s+/|\\s*／)\\s*the\\s+(?:first|home)\\s+take\\b.*$");
   private static final Pattern GUEST_BRACKETS = Pattern.compile(
      "\\s*[(\\[（［【〔]\\s*(?:(?:feat|ft|prod)\\.\\s*(?=[^\\s)\\]）］】〕])|(?:feat|ft|featuring|with|prod)[\\s：:])[^)\\]）］】〕]*[)\\]）］】〕]", 2
   );
   private static final Pattern GUEST_TAIL = Pattern.compile(
      "(?<=\\S)\\s+(?:(?:feat|ft)\\.\\s*|(?:ft|featuring)\\s+)\\S.*?(?=\\s+[(\\[（［【〔]|\\s+[\\-‐‒–—―−－]\\s|$)", 2
   );
   public static final int MAX_TEXT = 200;
   private static final Pattern STREAM = Pattern.compile("(?i)(https?|mms[htu]?|rtsp|rtmp|icyx?)://");
   private static final Pattern SPACED_DASH = Pattern.compile("\\s+[\\-‐‒–—―−－]\\s+");
   private static final Pattern TRACK_NUMBER = Pattern.compile("0\\d{0,2}|\\d{1,2}");
   private static final int STATION_NAME_MIN = 5;
   private static final Pattern FRONT_BRACKET = Pattern.compile("[(\\[（［【〔]([^)\\]）］】〕]*)[)\\]）］】〕]\\s*(\\S.*)");
   private static final Pattern FRONT_SINGER = Pattern.compile("[(\\[（［【〔]([^)\\]）］】〕]*)[)\\]）］】〕](?:(?<=[）］】〕])|(?=[\\s(\\[（［【〔]))\\s*(\\S.*)");
   private static final Pattern SERIES_TAG = Pattern.compile("(?i)\\s*(sm\\s+)?station\\b.*");
   private static final Pattern VOICE_SPLIT = Pattern.compile("\\s*[・&＆×/／,、+]\\s*");
   private static final Set<String> VOICES = Set.of(
      "初音ミク",
      "ミク",
      "hatsunemiku",
      "miku",
      "鏡音リン",
      "鏡音レン",
      "鏡音リンレン",
      "鏡音リン・レン",
      "kagaminerin",
      "kagaminelen",
      "巡音ルカ",
      "megurineluka",
      "gumi",
      "megpoid",
      "グミ",
      "meiko",
      "kaito",
      "重音テト",
      "kasaneteto",
      "可不",
      "kafu",
      "結月ゆかり",
      "yuzukiyukari",
      "レン",
      "リン",
      "ルカ",
      "luka"
   );
   private static final Pattern NOT_PRODUCER = Pattern.compile(
      "(?i).*(オリジナル|original|ボカロ|ボーカロ|vocaloid|新曲|曲|版|\\bver\\b|\\bmv\\b|\\bpv\\b|3d|歌|cover|カバー|feat|フィーチャリング|字幕|調教|\\b(?:remix|mix|edit|version|acoustic|english|piano|short|full|live|arrange|instrumental|inst|karaoke|off[ -]?vocal)\\b|アレンジ|ピアノ|英語|ライブ|リミックス|インスト|カラオケ).*"
   );
   private static final String OPEN_QUOTES = "「『'‘\"“";
   private static final String CLOSE_QUOTES = "」』'’\"”";
   private static final Pattern VIDEO_WORDS = Pattern.compile(
      "(?i)(?:(?:official|music|video|audio|lyrics?|mv|m/v|pv|clip|hd|4k|visuali[sz]er|performance|公式|官方)\\s*)+"
   );
   private static final Pattern MV_BEFORE = Pattern.compile("(?i)\\s+(?:mv|m/v|pv)$");
   private static final Pattern SLASH = Pattern.compile("\\s+/\\s+|\\s+／\\s*|／\\s+|(?<![\\p{IsLatin}\\p{Nd}])／|／(?![\\p{IsLatin}\\p{Nd}])");
   private static final Pattern WIDE_SLASH = Pattern.compile("\\s*／\\s*");
   private static final Pattern COVER_BRACKET = Pattern.compile(
      "\\s*[(\\[（［【〔]\\s*(?:歌ってみた|カバー|cover(?:ed)?(?:\\s+ver(?:sion|\\.)?)?)(?:\\s*(?:\\bby\\s+|[/／:：]\\s*)([^)\\]）］】〕]*[^\\s)\\]）］】〕]))?\\s*[)\\]）］】〕]", 2
   );
   private static final Pattern COVER_WORD = Pattern.compile("(?<=\\S)\\s*を?歌ってみた\\s*(?:[(\\[（［【〔]([^)\\]）］】〕]+)[)\\]）］】〕])?");
   private static final Pattern COVER_TAIL = Pattern.compile("(?i)(?<=[^\\s\\-–—|])\\s+cover(?:ed)?\\s+by\\s+(\\S.*)$");
   private static final Pattern LAST_BRACKET = Pattern.compile("\\s*[(\\[（［【〔]([^)\\]）］】〕]*)[)\\]）］】〕]$");
   private static final Pattern DASH_VERSION = Pattern.compile(
      "(?i)\\s+[\\-‐‒–—―−－]\\s+(\\d{4}\\s*)?(remaster(ed)?|mono|stereo|single|radio edit|live|version|edit|from .*|album version|acoustic|stripped|(mtv\\s+)?unplugged|demo|bonus track|recorded\\s+(live\\s+)?(at|in|from|for|on))\\b.*$"
   );
   private static final Pattern VERSION_BRACKET = Pattern.compile(
      "\\s*[(\\[（［【〔][^)\\]）］】〕]*\\b(remaster(ed)?|live|radio edit|edit|version|mix|mono|stereo|acoustic|demo|from [^)\\]）］】〕]+|feat\\.?|ft\\.?|featuring|with|prod\\.?)\\b[^)\\]）］】〕]*[)\\]）］】〕]",
      2
   );
   private static final Pattern ANY_BRACKET = Pattern.compile("\\s*[(\\[（［【〔]([^)\\]）］】〕]*)[)\\]）］】〕]");
   private static final Pattern OTHER_WORK = Pattern.compile("(?i)\\b(remix|part|pt|reprise|interlude|intro|outro|skit|cover)\\b");
   private static final String NO_VOCALS_CJK_WORDS = "伴奏|纯音乐|カラオケ|オフボーカル|インスト";
   private static final Pattern NO_VOCALS = Pattern.compile(
      "(?i)\\b(instrumental|inst|karaoke|backing track|a ?cap+ella|off[ -]vocal)\\b|伴奏|纯音乐|カラオケ|オフボーカル|インスト"
   );
   private static final Pattern NO_VOCALS_TAG = Pattern.compile(
      "(?i)(?:(?:\\d{4}|digital|remaster(?:ed)?|live|acoustic|studio|album|single|radio|demo|stripped|unplugged|mono|stereo|original|edit|version|piano|guitar|orchestral|extended|short|tv|size|sped|up|slowed|reverb|karaoke)\\s+)*(?:instrumental|inst\\.?|karaoke|backing track|a ?cap+ella|off[ -]vocal)(?:\\s+(?:version|ver\\.?|track|mix|edit))?"
   );
   private static final Pattern NO_VOCALS_CJK = Pattern.compile("伴奏|纯音乐|カラオケ|オフボーカル|インスト");
   private static final Pattern RETIMED = Pattern.compile("(?i)\\b(sped[ -]?up|speed[ -]?up|slowed|nightcore|daycore)\\b|(?:加速|降速|减速|減速|慢速|变速|變速)版|倍速");
   private static final Pattern REMIX = Pattern.compile("(?i)\\bremix\\b");
   private static final Pattern RETIMED_KEPT = Pattern.compile(
      "(?i)\\b(?:sped[ -]?up|speed[ -]?up|slowed(?:\\s+down)?|nightcore|daycore)\\b(?:\\s*(?:[+&]|and)\\s*reverb\\b)?|(?:加速|降速|减速|減速|慢速|变速|變速)版|倍速"
   );
   static final int SHOWN_ARTIST_MAX = 32;
   private static final Pattern CREDIT_SPLIT = Pattern.compile("(?i)\\s*,(?!\\s*the\\s)\\s*|\\s+(feat\\.?|ft\\.?)\\s+");
   private static final Pattern CREDIT_JOIN = Pattern.compile("\\s*(,|&|;|\\bfeat\\.?|\\bft\\.?|\\bx\\b)\\s*|\\s+/\\s+");

   private static boolean browser(String player) {
      return BROWSERS.contains(player.toLowerCase(Locale.ROOT)) || BROWSER_NAMED.matcher(player).find();
   }

   private TitleCleaner() {
   }

   public static String capped(String s) {
      if (s.length() <= 200) {
         return s;
      } else {
         int end = Character.isHighSurrogate(s.charAt(199)) ? 199 : 200;
         return s.substring(0, end);
      }
   }

   private static String withoutArtistNoise(String artist) {
      int head = Math.max(0, artist.length() - 200);
      return (artist.substring(0, head) + ARTIST_NOISE.matcher(artist.substring(head)).replaceAll("")).trim();
   }

   private static boolean serverNamed(String name, String uri) {
      String k = key(name);
      if (k.length() < 5) {
         return false;
      } else {
         String server = capped(uri.substring(uri.indexOf("://") + 3)).split("[/?#]", 2)[0];
         return key(server).contains(k);
      }
   }

   public static Track clean(Track track) {
      String title = track.title();
      String artist = withoutArtistNoise(track.artist());
      if (browser(track.player())) {
         String raw = capped(title).trim();
         title = withoutNoise(raw).trim();
         title = NOISE_TAIL.matcher(title).replaceFirst("").trim();
         boolean videoTag = !title.equals(raw);
         title = TAKE_SHOW.matcher(title).replaceFirst("").trim();
         boolean topic = TOPIC.matcher(track.artist()).matches();
         String producer = null;
         if (!topic && track.album().isBlank()) {
            String[] tagged = withoutFrontTag(title);
            title = tagged[0];
            producer = tagged[1];
         }

         String[] parts = DASH.split(title, 2);
         String channel = key(artist);
         boolean channelFirst = parts.length == 2 && track.album().isBlank() && !channel.isEmpty() && key(parts[0]).equals(channel);
         String[] cover = !topic && track.album().isBlank() ? coverSong(title, channel) : null;
         if (cover != null) {
            artist = cover[0];
            title = cover[1];
         } else if (producer != null) {
            artist = producer;
         } else if (parts.length == 2
            && !parts[0].isBlank()
            && !parts[1].isBlank()
            && !topic
            && (channelFirst || !VERSION_TAG.matcher(parts[1].trim()).matches() && !versionEnd(parts[1].trim()))) {
            boolean songFirst = !channel.isEmpty() && key(parts[1]).equals(channel) && !key(parts[0]).equals(channel);
            artist = parts[songFirst ? 1 : 0].trim();
            title = unquoted(parts[songFirst ? 0 : 1].trim());
         } else if (!topic) {
            String[] quoted = quotedSong(title, videoTag);
            if (quoted == null && track.album().isBlank()) {
               quoted = slashSong(title, channel);
            }

            if (quoted != null) {
               artist = quoted[0];
               title = quoted[1];
            }
         }
      } else if (artist.isEmpty() && STREAM.matcher(track.uri()).lookingAt()) {
         String[] parts = SPACED_DASH.split(title, 2);
         if (parts.length == 2
            && !parts[0].isBlank()
            && !parts[1].isBlank()
            && !VERSION_TAG.matcher(parts[1].strip()).matches()
            && !versionEnd(parts[1].strip())) {
            if (TRACK_NUMBER.matcher(parts[0].strip()).matches()) {
               title = parts[1].strip();
            } else if (!serverNamed(parts[0], track.uri())) {
               artist = parts[0].strip();
               title = parts[1].strip();
            }
         }
      }

      return title.equals(track.title()) && artist.equals(track.artist())
         ? track
         : new Track(title, artist, track.album(), track.lengthMs(), track.artUrl(), track.player(), track.uri());
   }

   private static boolean notProducer(String who) {
      return NOT_PRODUCER.matcher(who).matches() || VERSION_TAG.matcher(who).matches() || VERSION_END.matcher(who).matches() || NO_VOCALS.matcher(who).find();
   }

   private static boolean voices(String words) {
      boolean any = false;

      for (String name : VOICE_SPLIT.split(words.strip())) {
         if (!VOICES.contains(key(name))) {
            return false;
         }

         any = true;
      }

      return any;
   }

   private static String[] withoutFrontTag(String title) {
      Matcher front = FRONT_BRACKET.matcher(title);
      if (!front.matches()) {
         return new String[]{title, null};
      } else {
         String rest = front.group(2).strip();
         if (SERIES_TAG.matcher(front.group(1)).matches()) {
            return new String[]{rest, null};
         } else if (!voices(front.group(1))) {
            return new String[]{title, null};
         } else {
            Matcher last = LAST_BRACKET.matcher(rest);
            if (last.find() && last.start() > 0) {
               String who = last.group(1).strip();
               if (notProducer(who)) {
                  return new String[]{rest.substring(0, last.start()).strip(), null};
               }

               if (!who.isEmpty() && !voices(who)) {
                  return new String[]{rest.substring(0, last.start()).strip(), who};
               }
            }

            return new String[]{rest, null};
         }
      }
   }

   private static int closingQuote(String title, int open) {
      int kind = "「『'‘\"“".indexOf(title.charAt(open));
      char close = "」』'’\"”".charAt(kind);

      for (int at = title.indexOf(close, open + 1); at >= 0; at = title.indexOf(close, at + 1)) {
         if (kind < 2 || at + 1 == title.length() || Character.isWhitespace(title.charAt(at + 1)) || "([（［【〔".indexOf(title.charAt(at + 1)) >= 0) {
            return at;
         }
      }

      return -1;
   }

   private static boolean onlyVideoWords(String rest) {
      String words = ANY_BRACKET.matcher(rest).replaceAll(" ").strip();
      return words.isEmpty() || VIDEO_WORDS.matcher(words).matches();
   }

   @Nullable
   private static String[] quotedSong(String title, boolean videoTag) {
      for (int open = 1; open < title.length(); open++) {
         int kind = "「『'‘\"“".indexOf(title.charAt(open));
         if (kind >= 0 && (kind < 2 || Character.isWhitespace(title.charAt(open - 1)))) {
            int close = closingQuote(title, open);
            if (close >= 0) {
               String artist = title.substring(0, open).strip();
               String song = title.substring(open + 1, close).strip();
               String rest = title.substring(close + 1);
               Matcher mv = MV_BEFORE.matcher(artist);
               boolean mvBefore = mv.find();
               if (mvBefore) {
                  artist = artist.substring(0, mv.start()).strip();
               }

               boolean videoWord = !ANY_BRACKET.matcher(rest).replaceAll(" ").isBlank();
               if (!artist.isEmpty() && !song.isEmpty() && onlyVideoWords(rest) && (videoWord || mvBefore || videoTag)) {
                  return new String[]{artist, song};
               }
            }
         }
      }

      return null;
   }

   @Nullable
   private static String[] slashSong(String title, String channel) {
      String[] parts = SLASH.split(title, 2);
      boolean wide = parts.length != 2;
      if (wide) {
         parts = WIDE_SLASH.split(title, 2);
      }

      if (parts.length == 2 && !parts[0].isBlank() && !parts[1].isBlank()) {
         String first = parts[0].strip();
         String second = parts[1].strip();
         if (!VERSION_TAG.matcher(second).matches() && !versionEnd(second)) {
            boolean secondIsChannel = channelNames(channel, second);
            String firstOutside = ANY_BRACKET.matcher(first).replaceAll(" ").strip();
            if (channelNames(channel, firstOutside.isEmpty() ? first : firstOutside) && !secondIsChannel) {
               return new String[]{first, unquoted(second)};
            } else {
               return !secondIsChannel && (wide || !hanOrKana(title)) ? null : new String[]{second, unquoted(first)};
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   @Nullable
   private static String[] coverSong(String title, String channel) {
      List<String> singers = new ArrayList<>();
      String t = title;
      boolean cover = false;

      for (Pattern tag : new Pattern[]{COVER_BRACKET, COVER_WORD, COVER_TAIL}) {
         Matcher m = tag.matcher(t);
         if (m.find()) {
            cover = true;
            if (m.group(1) != null) {
               singers.add(m.group(1));
            }

            t = (t.substring(0, m.start()) + " " + t.substring(m.end())).strip();
         }
      }

      if (cover && !t.isEmpty()) {
         Matcher front = FRONT_SINGER.matcher(t);
         if (front.matches() && !front.group(1).isBlank()) {
            singers.add(front.group(1).strip());
            t = front.group(2).strip();
         }

         Matcher last = LAST_BRACKET.matcher(t);
         if (last.find() && last.start() > 0 && singer(last.group(1), channel, singers)) {
            t = t.substring(0, last.start()).strip();
         }

         String[] parts = SLASH.split(t, 2);
         boolean slash = parts.length == 2;
         if (!slash) {
            String[] wide = WIDE_SLASH.split(t, 2);
            slash = wide.length == 2 && (singer(wide[0], channel, singers) || singer(wide[1], channel, singers));
            parts = slash ? wide : DASH.split(t, 2);
         }

         if (parts.length == 2 && !parts[0].isBlank() && !parts[1].isBlank()) {
            String first = parts[0].strip();
            String second = parts[1].strip();
            if (VERSION_TAG.matcher(second).matches() || versionEnd(second)) {
               return new String[]{"", t};
            } else if (singer(second, channel, singers)) {
               return new String[]{"", unquoted(first)};
            } else if (singer(first, channel, singers)) {
               return new String[]{"", unquoted(second)};
            } else {
               return slash ? new String[]{second, unquoted(first)} : new String[]{first, unquoted(second)};
            }
         } else {
            return new String[]{"", unquoted(t)};
         }
      } else {
         return null;
      }
   }

   private static boolean singer(String part, String channel, List<String> singers) {
      if (channelNames(channel, part)) {
         return true;
      } else {
         for (String s : singers) {
            if (channelNames(key(s), part)) {
               return true;
            }
         }

         return false;
      }
   }

   private static boolean channelNames(String channel, String part) {
      String k = key(part);
      return !channel.isEmpty() && !k.isEmpty()
         ? k.equals(channel) || k.length() >= 3 && channel.contains(k) || channel.length() >= 3 && k.contains(channel)
         : false;
   }

   private static boolean hanOrKana(String s) {
      return s.codePoints().anyMatch(c -> {
         UnicodeScript script = UnicodeScript.of(c);
         return script == UnicodeScript.HAN || script == UnicodeScript.HIRAGANA || script == UnicodeScript.KATAKANA;
      });
   }

   private static String unquoted(String title) {
      if (!title.isEmpty() && "「『'‘\"“".indexOf(title.charAt(0)) >= 0) {
         int close = closingQuote(title, 0);
         if (close >= 0 && onlyVideoWords(title.substring(close + 1))) {
            String song = title.substring(1, close).strip();
            return song.isEmpty() ? title : song;
         } else {
            return title;
         }
      } else {
         return title;
      }
   }

   private static boolean versionEnd(String afterDash) {
      return !DASH.matcher(afterDash).find() && VERSION_END.matcher(afterDash).matches();
   }

   private static String withoutNoise(String title) {
      return NOISE.matcher(title).replaceAll(m -> {
         StringBuilder kept = new StringBuilder();
         Matcher vocals = NO_VOCALS.matcher(m.group());
         if (vocals.find()) {
            kept.append(" (").append(vocals.group()).append(')');
         }

         if (REMIX.matcher(m.group()).find()) {
            kept.append(" (Remix)");
         }

         Matcher speed = RETIMED_KEPT.matcher(m.group());
         if (speed.find()) {
            kept.append(" (").append(speed.group()).append(')');
         }

         return Matcher.quoteReplacement(kept.toString());
      });
   }

   public static String forSearch(String title) {
      String t = withoutNoise(capped(title));
      t = NOISE_TAIL.matcher(t.trim()).replaceFirst("");
      Matcher version = DASH_VERSION.matcher(t);
      if (version.find() && !noVocals(version.group())) {
         t = t.substring(0, version.start());
      }

      String bracketed = GUEST_BRACKETS.matcher(t).replaceAll("");
      t = bracketed.isBlank() ? t : bracketed;
      t = GUEST_TAIL.matcher(t.trim()).replaceFirst("");
      return t.trim();
   }

   public static String withoutVersionBrackets(String title) {
      String t = forSearch(title);
      return !noVocals(title) && !retimed(title) && withoutBrackets(title) != null ? VERSION_BRACKET.matcher(t).replaceAll("").trim() : t;
   }

   public static String key(String s) {
      String t = Normalizer.normalize(s.toLowerCase(Locale.ROOT), Form.NFKD);
      StringBuilder out = new StringBuilder(t.length());
      boolean foldable = false;
      int i = 0;

      while (i < t.length()) {
         int c = t.codePointAt(i);
         i += Character.charCount(c);
         if ((c < 65024 || c > 65039) && (c < 917760 || c > 917999)) {
            if (Character.getType(c) != 6 && Character.getType(c) != 8 && Character.getType(c) != 7) {
               if (!Character.isLetterOrDigit(c)) {
                  foldable = false;
               } else {
                  UnicodeScript script = UnicodeScript.of(c);
                  foldable = script == UnicodeScript.LATIN
                     || script == UnicodeScript.GREEK
                     || script == UnicodeScript.CYRILLIC
                     || script == UnicodeScript.ARABIC
                     || script == UnicodeScript.HEBREW;
                  out.appendCodePoint(c);
               }
            } else if (!foldable) {
               out.appendCodePoint(c);
            }
         }
      }

      return out.toString();
   }

   static String songKey(String title) {
      String t = VERSION_BRACKET.matcher(forSearch(title)).replaceAll("").replace("&", " and ");
      String k = key(t);
      return k.isEmpty() ? title.strip().toLowerCase(Locale.ROOT) : k;
   }

   private static boolean noVocalsTag(String title) {
      String[] parts = SPACED_DASH.split(title);

      for (int i = 1; i < parts.length; i++) {
         String part = ANY_BRACKET.matcher(parts[i]).replaceAll(" ").strip();
         if (NO_VOCALS_TAG.matcher(part).matches() || NO_VOCALS_CJK.matcher(part).find()) {
            return true;
         }
      }

      return false;
   }

   private static boolean noVocals(String title) {
      String t = capped(title);
      Matcher m = ANY_BRACKET.matcher(t);

      while (m.find()) {
         if (NO_VOCALS.matcher(m.group(1)).find()) {
            return true;
         }
      }

      return noVocalsTag(t);
   }

   private static boolean retimed(String title) {
      return RETIMED.matcher(capped(title)).find();
   }

   public static boolean sameSong(String wanted, String found) {
      if (found.isBlank()) {
         return false;
      } else if (noVocals(wanted) != noVocals(found)) {
         return false;
      } else if (retimed(wanted) != retimed(found)) {
         return false;
      } else if (songKey(wanted).equals(songKey(found))) {
         return true;
      } else {
         String w = withoutBrackets(wanted);
         String f = withoutBrackets(found);
         return w != null && f != null && !w.isBlank() && !f.isBlank() && songKey(w).equals(songKey(f));
      }
   }

   @Nullable
   static String withoutBrackets(String title) {
      Matcher m = ANY_BRACKET.matcher(capped(title));
      StringBuilder out = new StringBuilder();

      while (m.find()) {
         if (OTHER_WORK.matcher(m.group(1)).find()) {
            return null;
         }

         m.appendReplacement(out, "");
      }

      m.appendTail(out);
      return out.toString();
   }

   public static String shownArtist(String artist) {
      String a = artist.trim();
      return a.length() <= 32 ? a : CREDIT_SPLIT.split(a, 2)[0].trim();
   }

   public static String mainArtist(String artist) {
      String a = artist.trim();
      Matcher m = CREDIT_JOIN.matcher(a).region(0, capped(a).length());

      while (m.find()) {
         if (m.start() > 0) {
            return a.substring(0, m.start()).trim();
         }
      }

      return a;
   }
}
