package dev.beli.skylyrics.lyrics;

import java.util.ArrayList;
import java.util.List;

public final class HangulRomanizer {
   private static final int FIRST = 44032;
   private static final int LAST = 55203;
   private static final String ONSETS = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ";
   private static final String[] VOWELS = new String[]{
      "a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i"
   };
   private static final String[] CODAS = new String[]{
      "", "ㄱ", "ㄲ", "ㄱㅅ", "ㄴ", "ㄴㅈ", "ㄴㅎ", "ㄷ", "ㄹ", "ㄹㄱ", "ㄹㅁ", "ㄹㅂ", "ㄹㅅ", "ㄹㅌ", "ㄹㅍ", "ㄹㅎ", "ㅁ", "ㅂ", "ㅂㅅ", "ㅅ", "ㅆ", "ㅇ", "ㅈ", "ㅊ", "ㅋ", "ㅌ", "ㅍ", "ㅎ"
   };
   private static final int VOWEL_I = 20;

   private HangulRomanizer() {
   }

   public static boolean hasHangul(String text) {
      for (int i = 0; i < text.length(); i++) {
         if (isSyllable(text.charAt(i))) {
            return true;
         }
      }

      return false;
   }

   private static boolean isSyllable(char c) {
      return c >= '가' && c <= '힣';
   }

   public static String romanize(String text) {
      StringBuilder out = new StringBuilder(text.length() * 2);
      List<HangulRomanizer.Syllable> word = new ArrayList<>();

      for (int i = 0; i < text.length(); i++) {
         char c = text.charAt(i);
         if (isSyllable(c)) {
            word.add(new HangulRomanizer.Syllable(c));
         } else {
            flush(word, out);
            out.append(c);
         }
      }

      flush(word, out);
      return out.toString();
   }

   private static void flush(List<HangulRomanizer.Syllable> word, StringBuilder out) {
      if (!word.isEmpty()) {
         for (int i = 0; i + 1 < word.size(); i++) {
            soundChange(word.get(i), word.get(i + 1));
         }

         HangulRomanizer.Syllable end = word.get(word.size() - 1);
         end.coda = end.coda.isEmpty() ? "" : String.valueOf(said(end.coda));
         char before = 0;

         for (HangulRomanizer.Syllable s : word) {
            write(s, before, out);
            before = s.coda.isEmpty() ? 0 : s.coda.charAt(0);
         }

         word.clear();
      }
   }

   private static void soundChange(HangulRomanizer.Syllable a, HangulRomanizer.Syllable b) {
      String coda = a.coda;
      if (!coda.isEmpty()) {
         char last = coda.charAt(coda.length() - 1);
         if (b.onset == 12615) {
            if (!coda.equals("ㅇ")) {
               if (last == 12622) {
                  coda = coda.substring(0, coda.length() - 1);
               }

               if (coda.isEmpty()) {
                  a.coda = "";
               } else {
                  last = coda.charAt(coda.length() - 1);
                  a.coda = coda.substring(0, coda.length() - 1);
                  b.onset = (char)(b.vowel == 20 && (last == 12599 || last == 12620) ? (last == 12599 ? 12616 : 12618) : last);
               }
            }
         } else if (b.onset == 12622) {
            aspirate(a, b);
         } else {
            if (last == 12622) {
               coda = coda.substring(0, coda.length() - 1);
               if ("ㄱㄷㅈㅂ".indexOf(b.onset) >= 0) {
                  b.onset = aspirated(b.onset);
                  a.coda = coda;
                  return;
               }

               if (coda.isEmpty()) {
                  if ("ㄴㅁ".indexOf(b.onset) < 0) {
                     a.coda = "";
                     return;
                  }

                  coda = "ㄷ";
               }
            }

            char r = said(coda);
            if (coda.equals("ㄹㄱ") && b.onset == 12593) {
               r = 12601;
            }

            char next = b.onset;
            if (next == 12601) {
               if (r == 12593 || r == 12610) {
                  next = 12596;
                  r = (char)(r == 12593 ? 12615 : 12609);
               } else if (r == 12609 || r == 12615) {
                  next = 12596;
               } else if (r == 12596) {
                  r = 12601;
               }
            } else if (next == 12596 || next == 12609) {
               if (r == 12593) {
                  r = 12615;
               } else if (r == 12599) {
                  r = 12596;
               } else if (r == 12610) {
                  r = 12609;
               } else if (r == 12601 && next == 12596) {
                  next = 12601;
               }
            }

            b.onset = next;
            a.coda = String.valueOf(r);
         }
      }
   }

   private static void aspirate(HangulRomanizer.Syllable a, HangulRomanizer.Syllable b) {
      String coda = a.coda;
      char last = coda.charAt(coda.length() - 1);
      if (last == 12622) {
         a.coda = coda.substring(0, coda.length() - 1);
         if (!a.coda.isEmpty()) {
            a.coda = String.valueOf(said(a.coda));
         }
      } else if (coda.length() == 2 && "ㄴㄹ".indexOf(coda.charAt(0)) >= 0 && "ㄱㅂㅈㅌㅍ".indexOf(last) >= 0) {
         a.coda = coda.substring(0, 1);
         b.onset = aspirated(last);
      } else {
         char r = said(coda);
         if (r != 12593 && r != 12599 && r != 12610) {
            a.coda = String.valueOf(r);
         } else {
            boolean d = coda.equals("ㄷ") || coda.equals("ㅌ");
            b.onset = d && b.vowel == 20 ? 12618 : (coda.equals("ㅈ") ? 12618 : aspirated(r));
            a.coda = "";
         }
      }
   }

   private static char aspirated(char c) {
      return switch (c) {
         case 'ㄱ' -> 'ㅋ';
         case 'ㄷ' -> 'ㅌ';
         case 'ㅂ' -> 'ㅍ';
         case 'ㅈ' -> 'ㅊ';
         default -> c;
      };
   }

   private static char said(String coda) {
      return switch (coda) {
         case "ㄱㅅ", "ㄹㄱ" -> 'ㄱ';
         case "ㄴㅈ", "ㄴㅎ" -> 'ㄴ';
         case "ㄹㅁ" -> 'ㅁ';
         case "ㄹㅂ", "ㄹㅅ", "ㄹㅌ", "ㄹㅎ" -> 'ㄹ';
         case "ㄹㅍ", "ㅂㅅ" -> 'ㅂ';
         default -> {
            switch (coda.charAt(0)) {
               case 'ㄱ':
               case 'ㄲ':
               case 'ㅋ':
                  yield 'ㄱ';
                  break;
               case 'ㄳ':
               case 'ㄴ':
               case 'ㄵ':
               case 'ㄶ':
               case 'ㄸ':
               case 'ㄹ':
               case 'ㄺ':
               case 'ㄻ':
               case 'ㄼ':
               case 'ㄽ':
               case 'ㄾ':
               case 'ㄿ':
               case 'ㅀ':
               case 'ㅁ':
               case 'ㅃ':
               case 'ㅄ':
               case 'ㅇ':
               case 'ㅉ':
               default:
                  yield coda.charAt(0);
                  break;
               case 'ㄷ':
               case 'ㅅ':
               case 'ㅆ':
               case 'ㅈ':
               case 'ㅊ':
               case 'ㅌ':
               case 'ㅎ':
                  yield 'ㄷ';
                  break;
               case 'ㅂ':
               case 'ㅍ':
                  yield 'ㅂ';
            }
         }
      };
   }

   private static void write(HangulRomanizer.Syllable s, char before, StringBuilder out) {
      switch (s.onset) {
         case 'ㄱ':
            out.append('g');
            break;
         case 'ㄲ':
            out.append("kk");
         case 'ㄳ':
         case 'ㄵ':
         case 'ㄶ':
         case 'ㄺ':
         case 'ㄻ':
         case 'ㄼ':
         case 'ㄽ':
         case 'ㄾ':
         case 'ㄿ':
         case 'ㅀ':
         case 'ㅄ':
         case 'ㅇ':
         default:
            break;
         case 'ㄴ':
            out.append('n');
            break;
         case 'ㄷ':
            out.append('d');
            break;
         case 'ㄸ':
            out.append("tt");
            break;
         case 'ㄹ':
            out.append((char)(before == 12601 ? 'l' : 'r'));
            break;
         case 'ㅁ':
            out.append('m');
            break;
         case 'ㅂ':
            out.append('b');
            break;
         case 'ㅃ':
            out.append("pp");
            break;
         case 'ㅅ':
            out.append('s');
            break;
         case 'ㅆ':
            out.append("ss");
            break;
         case 'ㅈ':
            out.append('j');
            break;
         case 'ㅉ':
            out.append("jj");
            break;
         case 'ㅊ':
            out.append("ch");
            break;
         case 'ㅋ':
            out.append('k');
            break;
         case 'ㅌ':
            out.append('t');
            break;
         case 'ㅍ':
            out.append('p');
            break;
         case 'ㅎ':
            out.append('h');
      }

      out.append(VOWELS[s.vowel]);
      if (!s.coda.isEmpty()) {
         out.append(switch (s.coda.charAt(0)) {
            case 'ㄱ' -> "k";
            default -> "";
            case 'ㄴ' -> "n";
            case 'ㄷ' -> "t";
            case 'ㄹ' -> "l";
            case 'ㅁ' -> "m";
            case 'ㅂ' -> "p";
            case 'ㅇ' -> "ng";
         });
      }
   }

   private static final class Syllable {
      char onset;
      final int vowel;
      String coda;

      Syllable(char c) {
         int n = c - '가';
         this.onset = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ".charAt(n / 588);
         this.vowel = n % 588 / 28;
         this.coda = HangulRomanizer.CODAS[n % 28];
      }
   }
}
