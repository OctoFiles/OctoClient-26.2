package dev.beli.skylyrics.update;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class UpdateCheck {
   private UpdateCheck() {
   }

   public static UpdateCheck.Release parse(String json) {
      try {
         if (JsonParser.parseString(json) instanceof JsonObject root) {
            String tag = string(root, "tag_name");
            if (tag != null) {
               tag = tag.replaceAll("[\\p{Cntrl}§]", "");
            }

            if (tag != null && unset(root, "draft") && unset(root, "prerelease")) {
               List<UpdateCheck.Asset> assets = new ArrayList<>();
               if (root.has("assets") && root.get("assets").isJsonArray()) {
                  for (JsonElement e : root.getAsJsonArray("assets")) {
                     if (e instanceof JsonObject) {
                        JsonObject a = (JsonObject)e;
                        String name = string(a, "name");
                        String url = string(a, "browser_download_url");
                        if (name != null && url != null) {
                           String digest = string(a, "digest");
                           String sha = digest != null && digest.toLowerCase(Locale.ROOT).startsWith("sha256:")
                              ? digest.substring(7).toLowerCase(Locale.ROOT)
                              : null;
                           assets.add(new UpdateCheck.Asset(name, url, sha));
                        }
                     }
                  }
               }

               return new UpdateCheck.Release(!tag.startsWith("v") && !tag.startsWith("V") ? tag : tag.substring(1), assets);
            } else {
               return null;
            }
         } else {
            return null;
         }
      } catch (RuntimeException var11) {
         return null;
      }
   }

   private static boolean unset(JsonObject o, String key) {
      JsonElement e = o.get(key);
      if (e == null) {
         return true;
      } else {
         if (e instanceof JsonPrimitive p && !p.getAsBoolean()) {
            return true;
         }

         return false;
      }
   }

   private static String string(JsonObject o, String key) {
      JsonElement e = o.get(key);
      return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
   }

   public static int compare(String a, String b) {
      String[] pa = core(a).split("-", 2);
      String[] pb = core(b).split("-", 2);
      String[] na = pa[0].split("\\.");
      String[] nb = pb[0].split("\\.");

      for (int i = 0; i < Math.max(na.length, nb.length); i++) {
         int c = Long.compare(number(na, i), number(nb, i));
         if (c != 0) {
            return c;
         }
      }

      if (pa.length != pb.length) {
         return pa.length == 1 ? 1 : -1;
      } else {
         return pa.length == 1 ? 0 : comparePre(pa[1], pb[1]);
      }
   }

   private static int comparePre(String a, String b) {
      String[] x = a.split("\\.", -1);
      String[] y = b.split("\\.", -1);

      for (int i = 0; i < Math.min(x.length, y.length); i++) {
         boolean nx = !x[i].isEmpty() && x[i].chars().allMatch(cx -> cx >= 48 && cx <= 57);
         boolean ny = !y[i].isEmpty() && y[i].chars().allMatch(cx -> cx >= 48 && cx <= 57);
         int c;
         if (nx && ny) {
            String dx = x[i].replaceFirst("^0+(?=.)", "");
            String dy = y[i].replaceFirst("^0+(?=.)", "");
            c = dx.length() != dy.length() ? Integer.compare(dx.length(), dy.length()) : dx.compareTo(dy);
         } else if (nx != ny) {
            c = nx ? -1 : 1;
         } else {
            c = x[i].compareTo(y[i]);
         }

         if (c != 0) {
            return c;
         }
      }

      return Integer.compare(x.length, y.length);
   }

   private static String core(String v) {
      String s = v.trim();
      if (s.startsWith("v") || s.startsWith("V")) {
         s = s.substring(1);
      }

      int plus = s.indexOf(43);
      return plus >= 0 ? s.substring(0, plus) : s;
   }

   private static long number(String[] parts, int i) {
      if (i >= parts.length) {
         return 0L;
      } else {
         String digits = parts[i].replaceAll("\\D.*$", "");

         try {
            return digits.isEmpty() ? 0L : Long.parseLong(digits);
         } catch (NumberFormatException var4) {
            return 0L;
         }
      }
   }

   public static String mcKey(String modVersion) {
      int plus = modVersion.indexOf(43);
      return plus >= 0 && plus < modVersion.length() - 1 ? modVersion.substring(plus + 1) : null;
   }

   public static UpdateCheck.Asset pick(UpdateCheck.Release release, String mcKey) {
      for (UpdateCheck.Asset a : release.assets()) {
         if (a.name().equals("belis-skylyrics-" + release.version() + "+" + mcKey + ".jar")) {
            return a;
         }
      }

      return null;
   }

   public static record Asset(String name, String url, String sha256) {
   }

   public static record Release(String version, List<UpdateCheck.Asset> assets) {
   }
}
