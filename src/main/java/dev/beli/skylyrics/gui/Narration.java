package dev.beli.skylyrics.gui;

import dev.beli.skylyrics.Formats;
import dev.beli.skylyrics.Tr;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class Narration {
   private Narration() {
   }

   public static Component spoken(Component message) {
      if (message.getContents() instanceof TranslatableContents words && message.getSiblings().isEmpty()) {
         Object[] args = (Object[])words.getArgs().clone();
         boolean changed = false;

         for (int i = 0; i < args.length; i++) {
            if (args[i] instanceof String value) {
               String said = speakable(value, Tr.t("percent"), Tr.t("degrees"), Tr.t("times"), Tr.t("seconds"));
               changed |= !said.equals(value);
               args[i] = said;
            }
         }

         return (Component)(changed ? Component.translatableWithFallback(words.getKey(), words.getFallback(), args) : message);
      }

      return message;
   }

   static String join(String... parts) {
      StringBuilder out = new StringBuilder();
      String last = null;

      for (String part : parts) {
         if (part != null && !part.isBlank() && !part.strip().equalsIgnoreCase(last)) {
            if (!out.isEmpty()) {
               out.append(", ");
            }

            out.append(part.strip());
            last = part.strip();
         }
      }

      return out.toString();
   }

   static String choice(String name, String kind, String value, String place) {
      return join(name, kind, value, place);
   }

   static String previewOr(boolean previewing, String preview, String otherwise) {
      return previewing ? preview : otherwise;
   }

   static String button(String label, String kind) {
      return join(label, kind);
   }

   static String searchBox(String name, String kind, String typed) {
      return join(name, kind, typed);
   }

   static String card(String section, String error, String title, String under, String place) {
      return join(section, error, title, under, place);
   }

   static String speakable(String value, String percent, String degrees, String times, String seconds) {
      String said = value.replace(" %", "%").replace("%", " " + percent).replace("°", " " + degrees).replace("×", " " + times);
      String unit = Formats.afterNumber(Formats.SECONDS);
      int number = said.length() - unit.length();
      return !unit.isEmpty() && number > 0 && said.endsWith(unit) && Character.isDigit(said.charAt(number - 1))
         ? said.substring(0, number) + " " + seconds
         : said;
   }

   static String tab(String name, String kind, String place, String row) {
      return join(choice(name, kind, "", place), row);
   }

   static String row(String narration, boolean hidden, String notInUse) {
      return join(narration, hidden ? notInUse : "");
   }

   static String section(boolean say, boolean playlistOpen, String playlistName, String sectionName) {
      return !say ? "" : (playlistOpen ? playlistName : sectionName);
   }

   static String shelfState(int count, boolean loaded, boolean busy, String error, String loading, String empty) {
      if (count <= 0 && error.isEmpty()) {
         return !busy && loaded ? empty : loading;
      } else {
         return "";
      }
   }

   static String resultCount(boolean typed, boolean busy, int count, String searching, String none, String one, String many) {
      if (!typed) {
         return "";
      } else if (busy) {
         return searching;
      } else {
         return count == 1 ? one : (count == 0 ? none : many);
      }
   }

   static String signIn(String text, String open, String made, int focus, String kind) {
      return join(text, button(focus <= 0 ? open : made, kind));
   }

   static String underPlaying(String under, boolean current, String nowPlaying) {
      return join(under, current ? nowPlaying : "");
   }

   static String hinted(String narration, String hint) {
      return join(narration, hint);
   }

   static String landed(String words, String place, String hint) {
      return join(words, place, hint);
   }

   static String searchCleared(boolean typed, String cleared, String focused, String tab) {
      return join(typed ? cleared : "", focused.isBlank() ? tab : focused);
   }

   static boolean countsResults(boolean typing, boolean afterChip) {
      return typing || afterChip;
   }

   static String tile(String card, String action) {
      return join(card, action);
   }

   static String listState(String state, int count, String one, String many) {
      return state.isEmpty() && count > 0 ? (count == 1 ? one : many) : state;
   }

   static String footer(boolean loading, String loadingWord, String error, String tryAgain, String kind) {
      return loading ? loadingWord : join(error, button(tryAgain, kind));
   }
}
