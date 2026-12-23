package dev.beli.skylyrics.render;

import java.text.Bidi;
import java.util.ArrayList;
import java.util.List;

final class TopBarWords {
   private TopBarWords() {
   }

   static List<TopBarWords.Piece> split(String text) {
      List<TopBarWords.Piece> out = new ArrayList<>();

      for (String part : text.trim().split(" +")) {
         if (!part.isEmpty()) {
            int[] cps = part.codePoints().toArray();
            boolean cjk = false;

            for (int cp : cps) {
               cjk |= WorldWords.cjk(cp);
            }

            if (!cjk) {
               out.add(new TopBarWords.Piece(part, true));
            } else {
               boolean first = true;

               for (int[] unit : WorldWords.cjkUnits(cps, 0, cps.length)) {
                  out.add(new TopBarWords.Piece(new String(cps, unit[0], unit[1] - unit[0]), first));
                  first = false;
               }
            }
         }
      }

      return out;
   }

   static boolean baseRtl(String text) {
      return !text.isEmpty() && !new Bidi(text, -2).baseIsLeftToRight();
   }

   static boolean vanilla(String word) {
      return word.codePoints().anyMatch(cp -> cp >= 1536 && cp <= 2303 && Character.getType(cp) == 6);
   }

   static String shown(String word, boolean lineRtl) {
      if (vanilla(word)) {
         return word;
      } else {
         int[] cps = LyricsRenderer.Display.of(word, lineRtl).cps();
         return new String(cps, 0, cps.length);
      }
   }

   static int[] visualOrder(List<TopBarWords.Piece> pieces) {
      int n = pieces.size();
      int[] order = new int[n];
      if (n == 0) {
         return order;
      } else {
         StringBuilder joined = new StringBuilder();
         int[] at = new int[n];

         for (int i = 0; i < n; i++) {
            if (i > 0 && pieces.get(i).gap()) {
               joined.append(' ');
            }

            at[i] = joined.length();
            joined.append(pieces.get(i).text());
         }

         Bidi bidi = new Bidi(joined.toString(), -2);
         byte[] levels = new byte[n];
         Integer[] ids = new Integer[n];

         for (int i = 0; i < n; i++) {
            String t = pieces.get(i).text();
            int pick = at[i];

            for (int k = 0; k < t.length(); k++) {
               if (strong(t.charAt(k))) {
                  pick = at[i] + k;
                  break;
               }
            }

            levels[i] = (byte)bidi.getLevelAt(pick);
            ids[i] = i;
         }

         Bidi.reorderVisually(levels, 0, ids, 0, n);

         for (int i = 0; i < n; i++) {
            order[i] = ids[i];
         }

         return order;
      }
   }

   static int[] visualRanks(List<TopBarWords.Piece> pieces) {
      int[] order = visualOrder(pieces);
      int[] rank = new int[order.length];
      int k = 0;

      while (k < order.length) {
         rank[order[k]] = k++;
      }

      return rank;
   }

   private static boolean strong(char c) {
      byte d = Character.getDirectionality(c);
      return d == 0 || d == 1 || d == 2 || d == 3 || d == 6;
   }

   static float[] leftEdges(List<TopBarWords.Piece> pieces, float[] widths, float gap) {
      int[] order = visualOrder(pieces);
      float[] x = new float[order.length];
      float at = 0.0F;

      for (int k = 0; k < order.length; k++) {
         int i = order[k];
         if (k > 0) {
            int before = order[k - 1];
            boolean joined = i == before + 1 && !pieces.get(i).gap() || before == i + 1 && !pieces.get(before).gap();
            at += joined ? 0.0F : gap;
         }

         x[i] = at;
         at += widths[i];
      }

      return x;
   }

   static record Piece(String text, boolean gap) {
   }
}
