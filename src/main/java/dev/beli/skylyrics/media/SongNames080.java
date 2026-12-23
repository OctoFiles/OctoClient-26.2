package dev.beli.skylyrics.media;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

public final class SongNames080 {
   private static final Set<String> BROWSERS = Set.of(
      "firefox", "chromium", "chrome", "google-chrome", "brave", "vivaldi", "opera", "edge", "msedge", "zen", "librewolf", "plasma-browser-integration"
   );
   private static final Pattern NOISE = Pattern.compile(
      "\\s*[(\\[][^)\\]]*\\b(official|video|lyrics?|audio|visuali[sz]er|hd|hq|4k|mv|m/v|clip|explicit)\\b[^)\\]]*[)\\]]", 2
   );
   private static final Pattern ARTIST_NOISE = Pattern.compile("(?i)(\\s*-\\s*topic|vevo|\\s+official)$");
   private static final Pattern DASH = Pattern.compile("\\s+[-–—|]\\s+");
   private static final Pattern TOPIC = Pattern.compile("(?i).*\\s-\\s*topic$");
   private static final Pattern VERSION_TAG = Pattern.compile(
      "(?i)(\\d{4}\\s+)?(digital\\s+)?remaster(ed)?(\\s+(\\d{4}|version))?|(\\d{4}\\s+)?(mono|stereo)(\\s+(version|mix))?|live|live (at|from|in) .+|radio edit|(single|album|live|acoustic|demo) version|demo|acoustic|instrumental"
   );
   private static final int KEPT = 16;
   private static final Map<Track, Track> NAMED = new LinkedHashMap<Track, Track>(16, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<Track, Track> eldest) {
         return this.size() > 16;
      }
   };
   private static final Pattern BRACKET = Pattern.compile("\\s*[(\\[（［【〔][^)\\]）］】〕]*[)\\]）］】〕]");

   private SongNames080() {
   }

   public static Track note(Track sent, Track today) {
      if (!today.isNone() && sent.title().length() <= 200) {
         Track then = read(sent);
         if (!then.isNone() && (!then.title().equals(today.title()) || !then.artist().equals(today.artist())) && !withoutAKeptBracket(then, today)) {
            synchronized (NAMED) {
               NAMED.put(today, then);
               return today;
            }
         } else {
            return today;
         }
      } else {
         return today;
      }
   }

   private static boolean withoutAKeptBracket(Track then, Track today) {
      if (!then.artist().equalsIgnoreCase(today.artist())) {
         return false;
      } else {
         String title = today.title();
         Matcher bracket = BRACKET.matcher(title);

         while (bracket.find()) {
            String without = (title.substring(0, bracket.start()) + " " + title.substring(bracket.end())).replaceAll("\\s+", " ").strip();
            if (without.equalsIgnoreCase(then.title())) {
               return true;
            }
         }

         return false;
      }
   }

   @Nullable
   public static Track named080(Track today) {
      synchronized (NAMED) {
         return NAMED.get(today);
      }
   }

   private static Track read(Track track) {
      String title = track.title();
      String artist = ARTIST_NOISE.matcher(track.artist()).replaceAll("").trim();
      if (BROWSERS.contains(track.player().toLowerCase(Locale.ROOT))) {
         title = NOISE.matcher(title).replaceAll("").trim();
         String[] parts = DASH.split(title, 2);
         if (parts.length == 2
            && !parts[0].isBlank()
            && !parts[1].isBlank()
            && !TOPIC.matcher(track.artist()).matches()
            && !VERSION_TAG.matcher(parts[1].trim()).matches()) {
            artist = parts[0].trim();
            title = parts[1].trim();
         }
      }

      return new Track(title, artist, track.album(), track.lengthMs(), track.artUrl(), track.player(), track.uri());
   }
}
