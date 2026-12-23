package dev.beli.skylyrics.dev;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class SongArg {
   private static final Pattern ESCAPE = Pattern.compile("\\\\u([0-9A-Fa-f]{4})");

   private SongArg() {
   }

   static String[] parse(String arg) {
      int bar = arg.lastIndexOf(124);
      String title = bar < 0 ? arg : arg.substring(0, bar);
      String artist = bar < 0 ? "" : arg.substring(bar + 1);
      return new String[]{unescape(title).strip(), unescape(artist).strip()};
   }

   static String unescape(String s) {
      Matcher m = ESCAPE.matcher(s);
      StringBuilder out = new StringBuilder(s.length());

      while (m.find()) {
         m.appendReplacement(out, Matcher.quoteReplacement(String.valueOf((char)Integer.parseInt(m.group(1), 16))));
      }

      m.appendTail(out);
      return out.toString();
   }
}
