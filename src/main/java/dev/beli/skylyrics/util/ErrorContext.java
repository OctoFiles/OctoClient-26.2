package dev.beli.skylyrics.util;

import java.util.regex.Pattern;

public final class ErrorContext {
   private static final Pattern PLAIN = Pattern.compile("[A-Za-z0-9.+_-]{1,40}");

   private ErrorContext() {
   }

   public static String tag(String version, Enum<?> layout, String lyricsSource, String musicReader) {
      return LogText.scrub(
         "[SkyLyrics "
            + plain(version)
            + ", layout "
            + plain(layout == null ? null : layout.name())
            + ", lyrics "
            + plain(lyricsSource)
            + ", player "
            + plain(musicReader)
            + "]"
      );
   }

   private static String plain(String value) {
      return value != null && PLAIN.matcher(value).matches() ? value : "?";
   }
}
