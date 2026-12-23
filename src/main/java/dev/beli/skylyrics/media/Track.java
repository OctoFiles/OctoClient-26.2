package dev.beli.skylyrics.media;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.regex.Pattern;

public record Track(String title, String artist, String album, long lengthMs, String artUrl, String player, String uri) {
   private static final Pattern SPACES = Pattern.compile("[\\s\\p{Z}]+");
   public static final int MAX_TEXT = 500;
   public static final Track NONE = new Track("", "", "", 0L, "", "");

   public Track(String title, String artist, String album, long lengthMs, String artUrl, String player, String uri) {
      title = cap(clean(title), 500);
      if (!anyVisible(title)) {
         title = "";
      }

      artist = cap(clean(artist), 500);
      album = cap(clean(album), 500);
      this.title = title;
      this.artist = artist;
      this.album = album;
      this.lengthMs = lengthMs;
      this.artUrl = artUrl;
      this.player = player;
      this.uri = uri;
   }

   public Track(String title, String artist, String album, long lengthMs, String artUrl, String player) {
      this(title, artist, album, lengthMs, artUrl, player, "");
   }

   public static String clean(String s) {
      if (s == null) {
         return "";
      } else {
         s = stripCodes(s);
         StringBuilder b = new StringBuilder(s.length());

         for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c < 8234 || c > 8238) && (c < 8294 || c > 8297) && c != 8206 && c != 8207 && c != 1564 && !drawnAsBox(s, i)) {
               b.append(Character.getType(c) == 15 ? ' ' : c);
            }
         }

         String spaced = SPACES.matcher(b).replaceAll(" ").strip();
         return Normalizer.isNormalized(spaced, Form.NFC) ? spaced : Normalizer.normalize(spaced, Form.NFC);
      }
   }

   public static String dropBoxes(String s) {
      for (int i = 0; i < s.length(); i++) {
         if (drawnAsBox(s, i)) {
            StringBuilder b;
            for (b = new StringBuilder(s.length()).append(s, 0, i); i < s.length(); i++) {
               if (!drawnAsBox(s, i)) {
                  b.append(s.charAt(i));
               }
            }

            return b.toString();
         }
      }

      return s;
   }

   private static boolean drawnAsBox(String s, int i) {
      char c = s.charAt(i);
      if ((c < '︀' || c > '️') && c != 8288 && c != 8203 && c != '\ufeff') {
         if (c == '\udb40' && i + 1 < s.length()) {
            char low = s.charAt(i + 1);
            return low >= '\udd00' && low <= '\uddef';
         } else {
            return c >= '\udd00' && c <= '\uddef' && i > 0 && s.charAt(i - 1) == '\udb40';
         }
      } else {
         return true;
      }
   }

   public static String cap(String s, int max) {
      if (s.length() <= max) {
         return s;
      } else {
         int cut = max;
         int space = s.lastIndexOf(32, max);
         if (space >= max / 2) {
            cut = space;
         }

         while (cut > 0 && (Character.isLowSurrogate(s.charAt(cut)) || joins(s, cut))) {
            cut--;
         }

         if (cut == 0) {
            cut = Character.isLowSurrogate(s.charAt(max)) ? max - 1 : max;
         }

         return s.substring(0, cut).stripTrailing();
      }
   }

   private static boolean anyVisible(String s) {
      int i = 0;

      while (i < s.length()) {
         int cp = s.codePointAt(i);
         i += Character.charCount(cp);
         if (!Character.isWhitespace(cp)
            && !Character.isSpaceChar(cp)
            && Character.getType(cp) != 16
            && cp != 12644
            && cp != 10240
            && cp != 4447
            && cp != 4448
            && cp != 6068
            && cp != 6069
            && cp != 65440) {
            return true;
         }
      }

      return false;
   }

   private static boolean joins(String s, int cut) {
      int next = s.codePointAt(cut);
      int type = Character.getType(next);
      return next == 8205
         || next >= 65024 && next <= 65039
         || next >= 127995 && next <= 127999
         || type == 6
         || type == 7
         || type == 8
         || s.charAt(cut - 1) == 8205;
   }

   public static String stripCodes(String s) {
      int at = s.indexOf(167);
      if (at < 0) {
         return s;
      } else {
         StringBuilder b = new StringBuilder(s.length());
         int i = 0;

         while (i < s.length()) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            if (cp == 167) {
               if (i < s.length()) {
                  i += Character.charCount(s.codePointAt(i));
               }
            } else {
               b.appendCodePoint(cp);
            }
         }

         return b.toString();
      }
   }

   public boolean isNone() {
      return this.title.isEmpty();
   }

   public boolean otherUri(Track other) {
      return this.uri.startsWith("spotify:") && other.uri.startsWith("spotify:") && !this.uri.equals(other.uri);
   }

   public boolean sameSong(Track other) {
      return this.title.equals(other.title) && this.artist.equals(other.artist) && this.album.equals(other.album) && !this.otherUri(other);
   }

   public String key() {
      return this.artist + " – " + this.title;
   }
}
