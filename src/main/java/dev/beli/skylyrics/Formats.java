package dev.beli.skylyrics;

import java.text.DateFormat;
import java.text.DecimalFormatSymbols;
import java.util.Arrays;
import java.util.IllegalFormatException;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.Locale.Category;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.LanguageManager;
import org.jspecify.annotations.Nullable;

public final class Formats {
   @Nullable
   static volatile String testLanguage;
   private static final Set<String> PLACELESS_ENGLISH = Set.of("en_us", "en_pt", "en_ud");
   @Nullable
   private static volatile Formats.Picked last;
   public static final Formats.Unit SECONDS = new Formats.Unit("skylyrics.format.seconds", "%s s");
   public static final Formats.Unit PERCENT = new Formats.Unit("skylyrics.format.percent", "%s%%");
   private static final Formats.Made[] MADE = new Formats.Made[64];
   private static int madeCount;

   private Formats() {
   }

   static String gameLanguage() {
      String test = testLanguage;
      if (test != null) {
         return test;
      } else {
         Minecraft mc = Minecraft.getInstance();
         LanguageManager languages = mc == null ? null : mc.getLanguageManager();
         String code = languages == null ? null : languages.getSelected();
         return code != null && !code.isBlank() ? code : "en_us";
      }
   }

   private static Formats.Picked picked() {
      String code = gameLanguage();
      Formats.Picked now = last;
      if (now == null || !now.code().equals(code)) {
         Locale locale = locale(code);
         char mark = (char)(DecimalFormatSymbols.getInstance(locale).getDecimalSeparator() == ',' ? 44 : 46);
         now = new Formats.Picked(code, locale, mark, PLACELESS_ENGLISH.contains(code) || !Formats.JavaTimes.has(locale));
         last = now;
      }

      return now;
   }

   static Locale locale(String code) {
      return code.equals("en_pt") ? Locale.ENGLISH : Locale.forLanguageTag(code.replace('_', '-'));
   }

   public static String number(String pattern, double value) {
      return number(pattern, value, null);
   }

   public static String seconds(String pattern, double seconds) {
      return number(pattern, seconds, SECONDS);
   }

   public static String percent(long whole) {
      return number("%.0f", (double)whole, PERCENT);
   }

   public static String afterNumber(Formats.Unit unit) {
      String written = Tr.pattern(unit.key(), unit.english());
      return written.startsWith("%s") ? written.substring(2).replace("%%", "%") : "";
   }

   private static String number(String pattern, double value, @Nullable Formats.Unit in) {
      char mark = picked().decimalMark();
      String unit = in == null ? null : Tr.pattern(in.key(), in.english());
      long bits = Double.doubleToRawLongBits(value);
      int slot = (int)(((long)pattern.hashCode() * -7046029254386353131L ^ bits) * -4658895280553007687L >>> 58);
      Formats.Made[] made = MADE;

      for (int i = 0; i < made.length; i++) {
         Formats.Made m = made[slot + i & made.length - 1];
         if (m == null) {
            break;
         }

         if (m.bits() == bits && m.mark() == mark && m.pattern().equals(pattern) && Objects.equals(m.unit(), unit)) {
            return m.text();
         }
      }

      String text = String.format(Locale.ROOT, pattern, value);
      if (mark != '.') {
         text = text.replace('.', mark);
      }

      if (in != null) {
         text = around(unit, in.english(), text);
      }

      keep(new Formats.Made(pattern, bits, mark, unit, text), slot);
      return text;
   }

   private static String around(String unit, String english, String number) {
      try {
         return String.format(Locale.ROOT, unit, number);
      } catch (IllegalFormatException var4) {
         return String.format(Locale.ROOT, english, number);
      }
   }

   private static void keep(Formats.Made entry, int slot) {
      Formats.Made[] made = MADE;
      if (madeCount >= made.length * 3 / 4) {
         Arrays.fill(made, null);
         madeCount = 0;
      }

      for (int i = 0; i < made.length; i++) {
         int at = slot + i & made.length - 1;
         if (made[at] == null) {
            made[at] = entry;
            madeCount++;
            return;
         }
      }
   }

   public static Locale clockLocale() {
      Formats.Picked picked = picked();
      return picked.computersClock() ? Locale.getDefault(Category.FORMAT) : picked.locale();
   }

   private static final class JavaTimes {
      private static final Set<String> LANGUAGES = Arrays.stream(DateFormat.getAvailableLocales())
         .map(Locale::getLanguage)
         .filter(language -> !language.isEmpty())
         .collect(Collectors.toUnmodifiableSet());

      static boolean has(Locale locale) {
         return LANGUAGES.contains(locale.getLanguage());
      }
   }

   private static record Made(String pattern, long bits, char mark, @Nullable String unit, String text) {
   }

   private static record Picked(String code, Locale locale, char decimalMark, boolean computersClock) {
   }

   public static record Unit(String key, String english) {
   }
}
