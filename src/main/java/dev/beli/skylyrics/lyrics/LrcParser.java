package dev.beli.skylyrics.lyrics;

import dev.beli.skylyrics.media.Track;
import java.lang.Character.UnicodeScript;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

public final class LrcParser {
   private static final Pattern TIME = Pattern.compile("\\[\\s*(-)?(?:(\\d{1,2}):(?=\\d{1,3}:\\d{1,2}[.,]))?(\\d{1,3}):(\\d{1,2})(?:[.:,](\\d+))?\\s*]");
   private static final Pattern OFFSET = Pattern.compile("\\[offset:\\s*([+-]?\\d+)\\s*]", 2);
   private static final Pattern WORD_TIME = Pattern.compile("<-?(?:\\d{1,2}:)?\\d{1,3}:\\d{1,2}(?:[.:,]\\d+)?>");
   private static final Pattern FIRST_WORD_TIME = Pattern.compile("<(-)?(?:(\\d{1,2}):(?=\\d{1,3}:\\d{1,2}[.,]))?(\\d{1,3}):(\\d{1,2})(?:[.:,](\\d+))?>");
   private static final Pattern SECTION = Pattern.compile("\\[[^\\[\\]]*]");
   private static final Pattern MARKER = Pattern.compile(
      "[(\\[（【]\\s*(?:instrumental(?: break| interlude)?|music|musique|musica)\\s*[)\\]）】]|instrumental(?: break| interlude)?", 2
   );
   private static final Pattern FULL_WIDTH = Pattern.compile("［[-－]?[\\d：．.:]+］");
   private static final char BOM = '\ufeff';
   private static final String NOTE_CHARS = "[\\s♩♪♫♬\\x{1F3B5}\\x{1F3B6}]";
   private static final Pattern NOTES = Pattern.compile("[\\s♩♪♫♬\\x{1F3B5}\\x{1F3B6}]*");
   private static final Pattern PART_MARKER = Pattern.compile(
      "[(\\[（【]\\s*(?:intro|outro|interlude|solo|[\\p{L}]+ solo|instrumental(?: break| interlude)?)\\s*[)\\]）】]", 2
   );
   private static final Pattern LEADING_TAG = Pattern.compile(
      "^\\[\\s*(?:pre-?chorus|post-?chorus|chorus|verse|bridge|hook|outro|intro|refrain|interlude|breakdown)(?:\\s*\\d+)?(?:\\s*:[^\\[\\]]*]|\\s*])\\s*(?=\\S)",
      2
   );
   private static final Pattern SPACES = Pattern.compile("[\\s\\p{Zs}]+");
   private static final Pattern INVISIBLE = Pattern.compile("[\\u202A-\\u202E\\u2066-\\u2069]");
   private static final Pattern CONTROL = Pattern.compile("[\\p{Cc}&&[^\\t]]");
   private static final String UNSEEN = "[\\p{javaWhitespace}\\p{Zs}\\u200B\\u2060\\uFEFF\\u200E\\u200F\\u061C\\u202A-\\u202E\\u2066-\\u2069]";
   private static final Pattern LEADING = Pattern.compile(
      "^[\\p{javaWhitespace}\\p{Zs}\\u200B\\u2060\\uFEFF\\u200E\\u200F\\u061C\\u202A-\\u202E\\u2066-\\u2069]+"
   );
   private static final Pattern GAP = Pattern.compile("[\\p{javaWhitespace}\\p{Zs}\\u200B\\u2060\\uFEFF\\u200E\\u200F\\u061C\\u202A-\\u202E\\u2066-\\u2069]*");
   private static final Pattern FORMAT = Pattern.compile("\\p{Cf}+");
   static final int MAX_LINE = 500;
   static final int MAX_LINES = 5000;
   static final long MAX_OFFSET_MS = 3600000L;
   private static final int MAX_TAGS_BEFORE_OFFSET = 8;
   static final long ROMAJI_SLACK_MS = 250L;
   private static final double ROMAJI_LATIN_SHARE = 0.9;
   static final int MAX_RAW_LINE = 32768;
   static final int MAX_JOINED = 3;
   static final long SPREAD_MS = 3500L;

   private LrcParser() {
   }

   private static boolean isNote(int cp) {
      return cp == 9833 || cp == 9834 || cp == 9835 || cp == 9836 || cp == 127925 || cp == 127926;
   }

   static String withoutLeadingUnseen(String line) {
      return LEADING.matcher(line).replaceFirst("");
   }

   static boolean isMarkerOnly(String text) {
      text = FORMAT.matcher(text).replaceAll("");
      return NOTES.matcher(text).matches()
         || notesAroundWord(text)
         || PART_MARKER.matcher(text).matches()
         || SECTION.matcher(text).matches()
         || MARKER.matcher(text).matches();
   }

   static boolean notesAroundWord(String text) {
      int start = 0;
      int end = text.length();
      boolean note = false;

      while (start < end) {
         int cp = text.codePointAt(start);
         if (!Character.isWhitespace(cp) && !isNote(cp)) {
            break;
         }

         note |= isNote(cp);
         start += Character.charCount(cp);
      }

      while (end > start) {
         int cp = text.codePointBefore(end);
         if (!Character.isWhitespace(cp) && !isNote(cp)) {
            break;
         }

         note |= isNote(cp);
         end -= Character.charCount(cp);
      }

      String word = text.substring(start, end);
      return note && (word.equalsIgnoreCase("instrumental") || word.equalsIgnoreCase("music"));
   }

   private static Matcher offsetAt(String raw) {
      Matcher off = OFFSET.matcher(raw);
      int pos = 0;

      for (int tags = 0; tags < 8 && pos < raw.length() && raw.charAt(pos) == '['; tags++) {
         if (off.region(pos, raw.length()).lookingAt()) {
            return off;
         }

         if (TIME.matcher(raw).region(pos, raw.length()).lookingAt()) {
            return null;
         }

         int close = raw.indexOf(93, pos);
         if (close < 0) {
            return null;
         }

         pos = close + 1;

         while (pos < raw.length() && Character.isWhitespace(raw.charAt(pos))) {
            pos++;
         }
      }

      return null;
   }

   public static Lyrics parseSynced(String lrc) {
      if (lrc != null && !lrc.isBlank()) {
         long offset = 0L;
         List<LyricLine> lines = new ArrayList<>();

         label136:
         for (String raw : lines(lrc)) {
            if (raw.indexOf(91) >= 0 || raw.indexOf(65339) >= 0 || raw.indexOf(60) >= 0) {
               raw = FULL_WIDTH.matcher(LEADING.matcher(raw).replaceFirst(""))
                  .replaceAll(r -> r.group().replace('［', '[').replace('］', ']').replace('：', ':').replace('．', '.').replace('－', '-'));
               Matcher off = offsetAt(raw);
               if (off != null) {
                  try {
                     long value = Long.parseLong(off.group(1));
                     if (value >= -3600000L && value <= 3600000L) {
                        offset = value;
                     }
                  } catch (NumberFormatException var15) {
                  }

                  String rest = LEADING.matcher(raw.substring(off.end())).replaceFirst("");
                  if (!TIME.matcher(rest).lookingAt() && !FIRST_WORD_TIME.matcher(rest).lookingAt()) {
                     continue;
                  }

                  raw = rest;
               }

               Matcher m = TIME.matcher(raw);
               List<Long> times = new ArrayList<>();

               int end;
               for (end = 0; m.find() && GAP.matcher(raw).region(end, m.start()).matches(); end = m.end()) {
                  long t = toMillis(m.group(2), m.group(3), m.group(4), m.group(5));
                  times.add(m.group(1) != null ? -t : t);
               }

               if (times.isEmpty()) {
                  Matcher first = FIRST_WORD_TIME.matcher(raw);
                  if (!first.lookingAt()) {
                     continue;
                  }

                  long t = toMillis(first.group(2), first.group(3), first.group(4), first.group(5));
                  times.add(first.group(1) != null ? -t : t);
               }

               String text = tidy(TIME.matcher(WORD_TIME.matcher(raw.substring(end)).replaceAll("")).replaceAll(" "));
               text = LEADING_TAG.matcher(text).replaceFirst("");
               if (isMarkerOnly(text)) {
                  text = "";
               }

               text = Track.cap(text, 500);
               Iterator var30 = times.iterator();

               while (true) {
                  if (var30.hasNext()) {
                     long t = (Long)var30.next();
                     if (lines.size() < 5000) {
                        lines.add(new LyricLine(t, text));
                        continue;
                     }
                  }

                  if (lines.size() >= 5000) {
                     break label136;
                  }
                  break;
               }
            }
         }

         if (lines.isEmpty()) {
            return Lyrics.NONE;
         } else {
            long shift = -offset;
            List<LyricLine> shifted = new ArrayList<>(lines.size());

            for (LyricLine line : lines) {
               shifted.add(new LyricLine(line.timeMs() + shift, line.text()));
            }

            shifted.sort(Comparator.comparingLong(LyricLine::timeMs));
            int firstKept = 0;

            while (firstKept < shifted.size() && shifted.get(firstKept).timeMs() < 0L) {
               firstKept++;
            }

            long cap = firstKept < shifted.size() ? Math.max(0L, shifted.get(firstKept).timeMs() - 1L) : Long.MAX_VALUE;
            long clamped = -1L;
            long previous = Long.MIN_VALUE;

            for (int i = 0; i < firstKept; i++) {
               if (shifted.get(i).timeMs() != previous) {
                  previous = shifted.get(i).timeMs();
                  clamped++;
               }

               shifted.set(i, new LyricLine(Math.min(clamped, cap), shifted.get(i).text()));
            }

            return shifted.stream().allMatch(LyricLine::isBreak) ? Lyrics.INSTRUMENTAL : new Lyrics(collapseBreaks(joinSameStamp(shifted)), true, false);
         }
      } else {
         return Lyrics.NONE;
      }
   }

   public static Lyrics withRomaji(Lyrics main, @Nullable String romajiLrc) {
      if (romajiLrc != null && !romajiLrc.isBlank() && !main.isEmpty() && main.synced()) {
         List<LyricLine> theirs = parseSynced(romajiLrc).lines();
         if (theirs.isEmpty()) {
            return main;
         } else {
            List<LyricLine> mine = main.lines();
            String[] matched = new String[mine.size()];
            boolean[] used = new boolean[theirs.size()];
            boolean any = false;

            for (long slack : new long[]{0L, 250L}) {
               List<long[]> pairs = new ArrayList<>();

               for (int i = 0; i < mine.size(); i++) {
                  LyricLine line = mine.get(i);
                  if (matched[i] == null && !line.isBreak()) {
                     for (int j = firstAtOrAfter(theirs, line.timeMs() - slack); j < theirs.size() && theirs.get(j).timeMs() <= line.timeMs() + slack; j++) {
                        if (!used[j]) {
                           pairs.add(new long[]{Math.abs(theirs.get(j).timeMs() - line.timeMs()), (long)i, (long)j});
                        }
                     }
                  }
               }

               pairs.sort(Comparator.<long[]>comparingLong(x -> x[0]).thenComparingLong(x -> x[1]).thenComparingLong(x -> x[2]));
               boolean[] handled = new boolean[mine.size()];

               for (long[] pair : pairs) {
                  int ix = (int)pair[1];
                  int jx = (int)pair[2];
                  if (!handled[ix] && !used[jx]) {
                     handled[ix] = true;
                     used[jx] = true;
                     String text = theirs.get(jx).text();
                     if (isRomaji(text, mine.get(ix).text())) {
                        matched[ix] = text;
                        any = true;
                     }
                  }
               }
            }

            if (!any) {
               return main;
            } else {
               List<LyricLine> out = new ArrayList<>(mine.size());

               for (int ix = 0; ix < mine.size(); ix++) {
                  LyricLine line = mine.get(ix);
                  out.add(matched[ix] == null ? line : new LyricLine(line.timeMs(), line.text(), matched[ix]));
               }

               return new Lyrics(out, main.synced(), main.instrumental());
            }
         }
      } else {
         return main;
      }
   }

   private static int firstAtOrAfter(List<LyricLine> sorted, long timeMs) {
      int lo = 0;
      int hi = sorted.size();

      while (lo < hi) {
         int mid = lo + hi >>> 1;
         if (sorted.get(mid).timeMs() < timeMs) {
            lo = mid + 1;
         } else {
            hi = mid;
         }
      }

      return lo;
   }

   public static boolean isRomaji(String romaji, String main) {
      int letters = 0;
      int latin = 0;
      int i = 0;

      while (i < romaji.length()) {
         int cp = romaji.codePointAt(i);
         i += Character.charCount(cp);
         if (Character.isLetter(cp)) {
            letters++;
            if (UnicodeScript.of(cp) == UnicodeScript.LATIN) {
               latin++;
            }
         }
      }

      if (letters != 0 && !((double)latin < (double)letters * 0.9)) {
         String key = lettersOnly(romaji);

         for (String part : main.split(" / ")) {
            if (key.equals(lettersOnly(part))) {
               return false;
            }
         }

         return !key.equals(lettersOnly(main));
      } else {
         return false;
      }
   }

   private static String lettersOnly(String text) {
      StringBuilder b = new StringBuilder(text.length());
      text.codePoints().filter(Character::isLetterOrDigit).forEach(cp -> b.appendCodePoint(Character.toLowerCase(cp)));
      return b.toString();
   }

   public static Lyrics parsePlain(String text, long durationMs) {
      if (text != null && !text.isBlank()) {
         List<String> rows = new ArrayList<>();

         for (String raw : lines(text)) {
            if (rows.size() >= 5000) {
               break;
            }

            String row = Track.cap(tidy(raw), 500);
            if (!SECTION.matcher(row).matches()) {
               row = LEADING_TAG.matcher(row).replaceFirst("");
               rows.add(NOTES.matcher(FORMAT.matcher(row).replaceAll("")).matches() ? "" : row);
            }
         }

         while (!rows.isEmpty() && rows.getFirst().isEmpty()) {
            rows.removeFirst();
         }

         while (!rows.isEmpty() && rows.getLast().isEmpty()) {
            rows.removeLast();
         }

         if (rows.isEmpty()) {
            return Lyrics.NONE;
         } else {
            long length = durationMs > 0L ? durationMs : (long)rows.size() * 3500L;
            long intro = Math.min(8000L, length / 12L);
            long step = Math.max(1200L, (length - intro) / (long)rows.size());
            List<LyricLine> lines = new ArrayList<>(rows.size());

            for (int i = 0; i < rows.size(); i++) {
               lines.add(new LyricLine(intro + (long)i * step, rows.get(i)));
            }

            return new Lyrics(collapseBreaks(lines), false, false);
         }
      } else {
         return Lyrics.NONE;
      }
   }

   private static Iterable<String> lines(String text) {
      String all = text.charAt(0) == '\ufeff' ? text.substring(1) : text;
      return () -> new Iterator<String>() {
            private int pos = 0;

            @Override
            public boolean hasNext() {
               return this.pos <= all.length();
            }

            public String next() {
               int end;
               for (end = this.pos; end < all.length(); end++) {
                  char c = all.charAt(end);
                  if (c == '\n' || c == '\r' || c == 8232 || c == 8233) {
                     break;
                  }
               }

               String line = all.substring(this.pos, Math.min(end, this.pos + 32768));
               if (end >= all.length()) {
                  this.pos = all.length() + 1;
               } else {
                  this.pos = end + (all.charAt(end) == '\r' && end + 1 < all.length() && all.charAt(end + 1) == '\n' ? 2 : 1);
               }

               return line;
            }
         };
   }

   static String tidy(String text) {
      String visible = Track.dropBoxes(INVISIBLE.matcher(Track.stripCodes(text)).replaceAll(""));
      return SPACES.matcher(CONTROL.matcher(visible).replaceAll("")).replaceAll(" ").strip();
   }

   static List<LyricLine> joinSameStamp(List<LyricLine> lines) {
      List<LyricLine> out = new ArrayList<>(lines.size());
      int i = 0;

      while (i < lines.size()) {
         long t = lines.get(i).timeMs();
         int j = i;
         List<String> texts = new ArrayList<>();

         for (Set<String> seen = new HashSet<>(); j < lines.size() && lines.get(j).timeMs() == t; j++) {
            LyricLine line = lines.get(j);
            if (!line.isBreak() && seen.add(line.text())) {
               texts.add(line.text());
            }
         }

         if (texts.isEmpty()) {
            out.add(lines.get(i));
         } else if (texts.size() <= 3) {
            out.add(new LyricLine(t, String.join(" / ", texts)));
         } else {
            long next = j < lines.size() ? lines.get(j).timeMs() : t + (long)texts.size() * 3500L;
            long step = Math.max(1L, (next - t) / (long)texts.size());

            for (int k = 0; k < texts.size(); k++) {
               out.add(new LyricLine(Math.min(t + (long)k * step, Math.max(t, next - 1L)), texts.get(k)));
            }
         }

         i = j;
      }

      return out;
   }

   private static List<LyricLine> collapseBreaks(List<LyricLine> lines) {
      List<LyricLine> out = new ArrayList<>(lines.size());

      for (LyricLine line : lines) {
         if (!line.isBreak() || out.isEmpty() || !out.getLast().isBreak()) {
            out.add(line);
         }
      }

      return out;
   }

   private static long toMillis(String hour, String min, String sec, String frac) {
      long ms = (hour == null ? 0L : Long.parseLong(hour) * 3600000L) + Long.parseLong(min) * 60000L + Long.parseLong(sec) * 1000L;
      if (frac != null) {
         String padded = (frac + "00").substring(0, 3);
         ms += Long.parseLong(padded);
      }

      return ms;
   }
}
