package dev.beli.skylyrics.util;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class TextCut {
   public static final int MAX_INITIAL = 12;

   private TextCut() {
   }

   private static List<Integer> boundaries(String text) {
      List<Integer> out = new ArrayList<>();
      BreakIterator it = BreakIterator.getCharacterInstance();
      it.setText(text);
      out.add(0);

      int b;
      while ((b = it.next()) != -1) {
         out.add(b);
      }

      return out;
   }

   public static String prefix(String text, Predicate<String> fits) {
      List<Integer> cuts = boundaries(text);
      int lo = 0;
      int hi = cuts.size() - 1;

      while (lo < hi) {
         int mid = (lo + hi + 1) / 2;
         if (fits.test(text.substring(0, cuts.get(mid)))) {
            lo = mid;
         } else {
            hi = mid - 1;
         }
      }

      return text.substring(0, cuts.get(lo));
   }

   public static String limit(String text, int max) {
      return text.length() <= max ? text : prefix(text, t -> t.length() <= max);
   }

   public static String suffix(String text, Predicate<String> fits) {
      for (int cut : boundaries(text)) {
         String s = text.substring(cut);
         if (fits.test(s)) {
            return s;
         }
      }

      return "";
   }

   public static String first(String text) {
      String s = visible(text);
      return s.isEmpty() ? "" : firstOf(s);
   }

   private static String visible(String text) {
      int i = 0;

      while (i < text.length()) {
         int cp = text.codePointAt(i);
         if (!Character.isWhitespace(cp) && !Character.isSpaceChar(cp) && Character.getType(cp) != 16 && !Character.isISOControl(cp)) {
            break;
         }

         i += Character.charCount(cp);
      }

      return text.substring(i);
   }

   public static String initial(String text) {
      String s = visible(text);
      if (s.isEmpty()) {
         return "";
      } else {
         String f = firstOf(s.length() > 64 ? s.substring(0, 64) : s);
         return f.length() <= 12 ? f : f.substring(0, f.offsetByCodePoints(0, 1));
      }
   }

   public static List<String> graphemes(String text) {
      List<String> out = new ArrayList<>();
      List<Integer> cuts = boundaries(text);

      for (int i = 1; i < cuts.size(); i++) {
         out.add(text.substring(cuts.get(i - 1), cuts.get(i)));
      }

      return out;
   }

   public static int[] clusterStarts(String text) {
      int n = text.codePointCount(0, text.length());
      int[] out = new int[n];
      if (mayJoin(text)) {
         BreakIterator it = BreakIterator.getCharacterInstance();
         it.setText(text);
         it.first();
         int boundary = it.next();
         int start = 0;
         int off = 0;

         for (int cp = 0; off < text.length(); cp++) {
            if (off == boundary) {
               start = cp;
               boundary = it.next();
            }

            out[cp] = start;
            off += Character.charCount(text.codePointAt(off));
         }

         return out;
      } else {
         int i = 0;

         while (i < n) {
            out[i] = i++;
         }

         return out;
      }
   }

   private static boolean mayJoin(String text) {
      for (int i = 0; i < text.length(); i++) {
         if (text.charAt(i) >= 768) {
            return true;
         }
      }

      return false;
   }

   public static String head(String text) {
      return text.isEmpty() ? "" : firstOf(text);
   }

   private static String firstOf(String s) {
      BreakIterator it = BreakIterator.getCharacterInstance();
      it.setText(s);
      return s.substring(0, it.next());
   }
}
