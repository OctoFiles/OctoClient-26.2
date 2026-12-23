package dev.beli.skylyrics.gui;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Locale;
import java.util.regex.Pattern;

public final class SettingsSearch {
   private static final String[][] SPELLINGS = new String[][]{{"colour", "color"}, {"centred", "centered"}, {"centre", "center"}, {"grey", "gray"}};
   private static final Pattern SPACES = Pattern.compile("[\\s\\p{Z}\u0085]+");
   private static final Pattern INVISIBLE = Pattern.compile("\\p{Cf}");
   private static final Pattern MARKS = Pattern.compile("\\p{M}");
   private static final String FINALS = "ךםןףץ";
   private static final String PLAIN = "כמנפצ";

   private SettingsSearch() {
   }

   static boolean matches(String text, String query) {
      String hay = fold(text);
      String us = american(hay);
      String q = fold(query).strip();
      if (q.isEmpty()) {
         return false;
      } else {
         for (String word : q.split("\\s+")) {
            if (!hay.contains(word) && !us.contains(american(word))) {
               return false;
            }
         }

         return true;
      }
   }

   static String pasted(String query, String clip) {
      StringBuilder out = new StringBuilder(query);
      clean(clip).codePoints().filter(SettingsSearch::allowed).forEach(out::appendCodePoint);
      return out.toString();
   }

   static String clean(String s) {
      return SPACES.matcher(INVISIBLE.matcher(s).replaceAll("")).replaceAll(" ");
   }

   public static String fold(String s) {
      String d = MARKS.matcher(Normalizer.normalize(clean(s), Form.NFD)).replaceAll("");
      d = d.toLowerCase(Locale.ROOT);
      StringBuilder out = new StringBuilder(d.length());

      for (int i = 0; i < d.length(); i++) {
         char c = d.charAt(i);
         switch (c) {
            case 'ß':
               out.append("ss");
               break;
            case 'æ':
               out.append("ae");
               break;
            case 'ı':
               out.append('i');
               break;
            case 'œ':
               out.append("oe");
               break;
            case 'ʼ':
            case '‘':
            case '’':
               out.append('\'');
               break;
            default:
               int at = "ךםןףץ".indexOf(c);
               out.append(at < 0 ? c : "כמנפצ".charAt(at));
         }
      }

      return out.toString();
   }

   static boolean allowed(int cp) {
      return cp != 167 && cp >= 32 && cp != 127 && Character.getType(cp) != 16;
   }

   private static String american(String s) {
      for (String[] pair : SPELLINGS) {
         s = s.replace(pair[0], pair[1]);
      }

      return s;
   }
}
