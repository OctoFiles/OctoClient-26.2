package dev.beli.skylyrics;

import java.util.IllegalFormatException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.regex.Pattern;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;

public final class Tr {
   private static final Map<String, String> KEYS = new ConcurrentHashMap<>();
   private static final Map<String, Set<String>> SOURCE = new ConcurrentHashMap<>();
   private static final String LABEL = "skylyrics.format.label";
   private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9]+");
   private static final Pattern EDGES = Pattern.compile("^_+|_+$");
   private static final Pattern TAIL = Pattern.compile("_+$");

   private Tr() {
   }

   public static String t(String english, Object... args) {
      String key = KEYS.computeIfAbsent(english, Tr::key);
      if (Language.getInstance().has(key)) {
         String shown = I18n.get(key, args);
         if (args.length == 0 && !shown.equals(english)) {
            remember(shown, english);
         }

         return shown;
      } else {
         return args.length == 0 ? english : String.format(Locale.ROOT, english, args);
      }
   }

   public static String label(String name, String value) {
      try {
         return String.format(Locale.ROOT, pattern("skylyrics.format.label", "%s: %s"), name, value);
      } catch (IllegalFormatException var3) {
         return name + ": " + value;
      }
   }

   static String pattern(String key, String english) {
      return Language.getInstance().getOrDefault(key, english);
   }

   static void remember(String shown, String english) {
      SOURCE.computeIfAbsent(shown, k -> new ConcurrentSkipListSet<>()).add(english);
   }

   public static String english(String shown) {
      if (shown == null) {
         return "";
      } else {
         Set<String> all = SOURCE.get(shown);
         return all != null && !all.isEmpty() ? String.join(" ", all) : shown;
      }
   }

   public static String key(String english) {
      String slug = EDGES.matcher(NON_ALNUM.matcher(english.toLowerCase(Locale.ROOT)).replaceAll("_")).replaceAll("");
      if (slug.length() > 48) {
         slug = TAIL.matcher(slug.substring(0, 48)).replaceAll("");
      }

      return "skylyrics.ui." + slug;
   }
}
