package dev.beli.skylyrics.update;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.beli.skylyrics.Tr;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;

final class Needs {
   private static final String[][] CHECKED = new String[][]{
      {"minecraft", "Minecraft"}, {"fabric-api", "Fabric API"}, {"fabricloader", "Fabric Loader"}, {"java", "Java"}
   };

   private Needs() {
   }

   static Needs.Unmet unmet(JsonObject depends, UnaryOperator<String> running) {
      if (depends == null) {
         return null;
      } else {
         for (String[] entry : CHECKED) {
            if (depends.has(entry[0])) {
               List<String> constraints = constraints(depends.get(entry[0]));
               String have = running.apply(entry[0]);
               if (!met(constraints, have)) {
                  return new Needs.Unmet(entry[1], constraints);
               }
            }
         }

         return null;
      }
   }

   private static List<String> constraints(JsonElement value) {
      List<String> out = new ArrayList<>();
      if (value != null && value.isJsonPrimitive()) {
         out.add(value.getAsString());
      } else if (value != null && value.isJsonArray()) {
         for (JsonElement e : value.getAsJsonArray()) {
            if (!e.isJsonPrimitive()) {
               return List.of();
            }

            out.add(e.getAsString());
         }
      }

      return out;
   }

   private static boolean met(List<String> constraints, String have) {
      if (!constraints.isEmpty() && have != null) {
         Version version;
         try {
            version = Version.parse(have);
         } catch (Exception var7) {
            return false;
         }

         for (String constraint : constraints) {
            try {
               if (VersionPredicate.parse(constraint).test(version)) {
                  return true;
               }
            } catch (Exception var6) {
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static String tilde(String version) {
      Matcher m = Pattern.compile("(\\d+)\\.(\\d{1,9})\\.\\d+").matcher(version);
      return m.matches() ? ">=" + version + " <" + m.group(1) + "." + (Integer.parseInt(m.group(2)) + 1) + ".0" : version + ".x";
   }

   static String describe(List<String> constraints) {
      List<String> parts = new ArrayList<>();

      for (String c : constraints) {
         String s = c.trim();
         if (s.startsWith(">=") && s.indexOf(32) < 0) {
            parts.add(Tr.t("%s or newer", s.substring(2)));
         } else if (s.startsWith("~") && s.indexOf(32) < 0) {
            parts.add(tilde(s.substring(1)));
         } else {
            parts.add(s);
         }
      }

      if (parts.isEmpty()) {
         return Tr.t("a version it can't tell");
      } else {
         String all = parts.get(0);

         for (int i = 1; i < parts.size(); i++) {
            all = Tr.t("%s or %s", all, parts.get(i));
         }

         return all;
      }
   }

   static record Unmet(String name, List<String> constraints) {
      Unmet(String name, List<String> constraints) {
         constraints = List.copyOf(constraints);
         this.name = name;
         this.constraints = constraints;
      }

      String needs() {
         return Needs.describe(this.constraints);
      }

      String text() {
         return this.name + " " + this.needs();
      }
   }
}
