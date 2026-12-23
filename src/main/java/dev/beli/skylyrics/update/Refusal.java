package dev.beli.skylyrics.update;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.beli.skylyrics.util.Leftovers;
import dev.beli.skylyrics.util.LogText;
import dev.beli.skylyrics.util.SafeFile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

record Refusal(String asset, String sha256, Map<String, String> running, String name, List<String> constraints) {
   private static final Logger LOG = LoggerFactory.getLogger("SkyLyrics");
   private static final String[] IDS = new String[]{"minecraft", "fabric-api", "fabricloader", "java"};

   static Refusal of(UpdateCheck.Asset asset, UnaryOperator<String> running, Needs.Unmet unmet) {
      return new Refusal(asset.name(), asset.sha256(), versions(running), unmet.name(), unmet.constraints());
   }

   static Map<String, String> versions(UnaryOperator<String> running) {
      Map<String, String> out = new LinkedHashMap<>();

      for (String id : IDS) {
         String v = running.apply(id);
         out.put(id, v == null ? "" : v);
      }

      return out;
   }

   boolean matches(UpdateCheck.Asset other, UnaryOperator<String> now) {
      return this.sha256 != null
         && !this.sha256.isEmpty()
         && other.sha256() != null
         && this.asset.equals(other.name())
         && this.sha256.equalsIgnoreCase(other.sha256())
         && this.running.equals(versions(now));
   }

   Needs.Unmet unmet() {
      return new Needs.Unmet(this.name, this.constraints);
   }

   static Refusal read(Path file) {
      if (file == null) {
         return null;
      } else {
         if (file.toAbsolutePath().getParent() != null) {
            Leftovers.cleanTemps(file.toAbsolutePath().getParent(), file.getFileName().toString(), System.currentTimeMillis());
         }

         try {
            if (Files.isRegularFile(file) && Files.size(file) <= 16384L) {
               if (JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)) instanceof JsonObject o
                  && o.get("running") instanceof JsonObject r
                  && o.get("constraints") instanceof JsonArray list) {
                  Map<String, String> running = new LinkedHashMap<>();

                  for (String id : IDS) {
                     String v = text(r, id);
                     if (v == null) {
                        return null;
                     }

                     running.put(id, v);
                  }

                  List<String> constraints = new ArrayList<>();

                  for (JsonElement c : list) {
                     if (!(c instanceof JsonPrimitive p)) {
                        return null;
                     }

                     constraints.add(p.getAsString());
                  }

                  String asset = text(o, "asset");
                  String sha256 = text(o, "sha256");
                  String name = text(o, "name");
                  if (asset != null && sha256 != null && name != null && !name.isEmpty()) {
                     return new Refusal(asset, sha256, running, name, constraints);
                  }

                  return null;
               }

               return null;
            } else {
               return null;
            }
         } catch (RuntimeException | IOException var10) {
            return null;
         }
      }
   }

   private static String text(JsonObject o, String key) {
      return o.get(key) instanceof JsonPrimitive p ? p.getAsString() : null;
   }

   void write(Path file) {
      if (file != null) {
         Path tmp = null;

         try {
            JsonObject r = new JsonObject();
            this.running.forEach(r::addProperty);
            JsonObject o = new JsonObject();
            o.addProperty("asset", this.asset);
            o.addProperty("sha256", this.sha256);
            o.add("running", r);
            o.addProperty("name", this.name);
            JsonArray c = new JsonArray();
            this.constraints.forEach(c::add);
            o.add("constraints", c);
            o.addProperty("needs", this.unmet().needs());
            Files.createDirectories(file.getParent());
            tmp = Files.createTempFile(file.getParent(), file.getFileName() + ".", ".tmp");
            Files.writeString(tmp, o.toString(), StandardCharsets.UTF_8);
            SafeFile.replace(tmp, file);
         } catch (RuntimeException | IOException var7) {
            LOG.info("Could not remember the refused update: {}", LogText.of(var7));

            try {
               if (tmp != null) {
                  Files.deleteIfExists(tmp);
               }
            } catch (IOException var6) {
            }
         }
      }
   }

   static void forget(Path file) {
      if (file != null) {
         try {
            Files.deleteIfExists(file);
         } catch (RuntimeException | IOException var2) {
            LOG.info("Could not forget the refused update: {}", LogText.of(var2));
         }
      }
   }
}
