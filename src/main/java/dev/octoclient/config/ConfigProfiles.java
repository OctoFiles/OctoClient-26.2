package dev.octoclient.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.octoclient.integration.oneconfig.OctoConfigTheme;
import dev.octoclient.integration.oneconfig.OctoOneConfig;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.hud.Waypoints;
import dev.octoclient.module.setting.Setting;
import dev.octoclient.module.utility.Autotext;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public final class ConfigProfiles {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("octoclient-profiles");
   private static final String PROFILE_FORMAT = "octoclient-profile";
   private static final String SHARE_FORMAT = "octoclient-setup";
   private static final int VERSION = 1;
   private static final int MAX_NAME = 40;
   private static final long MAX_FILE = 33554432L;
   private static final String BACKUP_NAME = "[Auto] Before load";
   private static final String BACKUP_OLDER_NAME = "[Auto] Before load (older)";

   private ConfigProfiles() {
   }

   public static List<ConfigProfiles.Profile> list() {
      List<ConfigProfiles.Profile> profiles = new ArrayList<>();
      if (!Files.isDirectory(DIR)) {
         return profiles;
      } else {
         try (DirectoryStream<Path> stream = Files.newDirectoryStream(DIR, "*.meta")) {
            for (Path metaPath : stream) {
               JsonObject meta = readObject(metaPath);
               if (meta != null) {
                  String name = string(meta, "name");
                  if (name != null && cleanName(name) != null && metaPath.equals(metaFile(name)) && Files.isRegularFile(dataFile(name))) {
                     profiles.add(
                        new ConfigProfiles.Profile(
                           name, number(meta, "savedAt", 0L).longValue(), number(meta, "modules", 0).intValue(), number(meta, "active", 0).intValue()
                        )
                     );
                  }
               }
            }
         } catch (IOException var8) {
         }

         profiles.sort(
            Comparator.comparingLong(ConfigProfiles.Profile::savedAt).reversed().thenComparing(ConfigProfiles.Profile::name, String.CASE_INSENSITIVE_ORDER)
         );
         return profiles;
      }
   }

   public static ConfigProfiles.Result save(String rawName) {
      String name = cleanName(rawName);
      if (name == null) {
         return error("Use a name with 1 to 40 characters.");
      } else {
         name = existingName(name);

         try {
            ConfigManager.save();
            JsonObject main = readObject(ConfigManager.MAIN_CONFIG);
            if (main == null) {
               return error("Could not read the current config.");
            } else {
               JsonElement modules = main.get("modules");
               if (modules != null && modules.isJsonArray()) {
                  JsonObject hud = readObject(ConfigManager.HUD_CONFIG);
                  if (hud == null) {
                     hud = new JsonObject();
                  }

                  long savedAt = System.currentTimeMillis();
                  JsonObject root = new JsonObject();
                  root.addProperty("format", "octoclient-profile");
                  root.addProperty("version", 1);
                  root.addProperty("name", name);
                  root.addProperty("savedAt", savedAt);
                  root.add("modules", modules.deepCopy());
                  root.add("hud", hud.deepCopy());
                  Files.createDirectories(DIR);
                  writeAtomic(dataFile(name), GSON.toJson(root));
                  JsonObject meta = new JsonObject();
                  meta.addProperty("name", name);
                  meta.addProperty("savedAt", savedAt);
                  meta.addProperty("modules", modules.getAsJsonArray().size());
                  meta.addProperty("active", countEnabled(modules.getAsJsonArray()));
                  writeAtomic(metaFile(name), GSON.toJson(meta));
                  return ok("Saved config \"" + name + "\".");
               } else {
                  return error("The current config has no module list.");
               }
            }
         } catch (Exception var9) {
            return error("Could not save the config: " + messageOf(var9));
         }
      }
   }

   public static ConfigProfiles.Result load(String rawName) {
      String name = cleanName(rawName);
      if (name == null) {
         return error("Unknown config.");
      } else {
         JsonObject root = readObject(dataFile(name));
         if (root == null) {
            return error("Could not find config \"" + name + "\".");
         } else if (!"octoclient-profile".equals(string(root, "format"))) {
            return error("\"" + name + "\" is not an OctoClient config.");
         } else if (number(root, "version", 0L).longValue() > 1L) {
            return error("This config comes from a newer OctoClient.");
         } else {
            JsonArray modules = array(root, "modules");
            if (modules == null) {
               return error("The config has no module list.");
            } else {
               JsonObject hud = object(root, "hud");
               if (hud == null) {
                  hud = new JsonObject();
               }

               if (!isBackup(name)) {
                  backupCurrent();
               }

               try {
                  JsonObject main = new JsonObject();
                  main.add("modules", modules.deepCopy());
                  writeAtomic(ConfigManager.MAIN_CONFIG, GSON.toJson(main));
                  writeAtomic(ConfigManager.HUD_CONFIG, GSON.toJson(hud));
                  if (!ConfigManager.load()) {
                     return error("The config was written but could not be applied. See the log.");
                  } else {
                     syncAfterChange();
                     return ok("Loaded config \"" + name + "\". The old state is in [Auto] Before load.");
                  }
               } catch (Exception var6) {
                  return error("Could not load the config: " + messageOf(var6));
               }
            }
         }
      }
   }

   public static ConfigProfiles.Result delete(String rawName) {
      String name = cleanName(rawName);
      if (name == null) {
         return error("Unknown config.");
      } else {
         try {
            boolean removed = Files.deleteIfExists(dataFile(name));
            Files.deleteIfExists(metaFile(name));
            return removed ? ok("Deleted config \"" + name + "\".") : error("Could not find config \"" + name + "\".");
         } catch (IOException var3) {
            return error("Could not delete the config: " + messageOf(var3));
         }
      }
   }

   public static ConfigProfiles.Share buildShare() {
      try {
         ConfigManager.save();
         JsonObject main = readObject(ConfigManager.MAIN_CONFIG);
         return main == null
            ? new ConfigProfiles.Share(false, "Could not read the current config.", "", 0)
            : shareFrom(array(main, "modules"), readObject(ConfigManager.HUD_CONFIG));
      } catch (Exception var1) {
         return new ConfigProfiles.Share(false, "Could not build a share code: " + messageOf(var1), "", 0);
      }
   }

   public static ConfigProfiles.Share buildShareFromProfile(String rawName) {
      String name = cleanName(rawName);
      if (name == null) {
         return new ConfigProfiles.Share(false, "Unknown config.", "", 0);
      } else {
         JsonObject profile = readObject(dataFile(existingName(name)));
         return profile == null
            ? new ConfigProfiles.Share(false, "Could not find config \"" + name + "\".", "", 0)
            : shareFrom(array(profile, "modules"), object(profile, "hud"));
      }
   }

   public static ConfigProfiles.Result writeShareFile(String code) {
      if (code != null && !code.isBlank()) {
         try {
            Files.createDirectories(DIR);
            writeAtomic(DIR.resolve("share-code.txt"), code + System.lineSeparator());
            return ok("Saved share-code.txt in config/octoclient-profiles.");
         } catch (Exception var2) {
            return error("Could not write the share file: " + messageOf(var2));
         }
      } else {
         return error("Build a share code first.");
      }
   }

   public static ConfigProfiles.Result importShare(String code) {
      JsonObject root;
      try {
         String json = ShareCode.decode(code);
         root = (JsonObject)GSON.fromJson(json, JsonObject.class);
      } catch (Exception var16) {
         return error(messageOf(var16));
      }

      if (root == null) {
         return error("The setup code is empty.");
      } else if (!"octoclient-setup".equals(string(root, "format"))) {
         return error("This is not an OctoClient setup.");
      } else {
         long version = number(root, "version", 0L).longValue();
         if (version > 1L) {
            return error("This setup comes from a newer OctoClient.");
         } else {
            backupCurrent();
            JsonArray modules = array(root, "modules");
            int applied = 0;
            if (modules != null) {
               for (JsonElement element : modules) {
                  if (element.isJsonObject()) {
                     JsonObject data = element.getAsJsonObject();
                     String name = string(data, "name");
                     if (name != null) {
                        Module module = ModuleManager.get().byName(name).orElse(null);
                        if (module != null) {
                           try {
                              JsonObject settings = object(data, "settings");
                              if (settings != null) {
                                 for (Setting<?> setting : module.getConfigSettings()) {
                                    JsonElement value = settings.get(setting.getName());
                                    if (value != null && !value.isJsonNull()) {
                                       ConfigManager.applySettingValue(setting, value);
                                    }
                                 }
                              }

                              if (module instanceof Autotext autotext && data.has("entries")) {
                                 autotext.loadEntries(data.getAsJsonArray("entries"));
                              }

                              if (module instanceof Waypoints waypoints && data.has("waypoints")) {
                                 waypoints.loadEntries(data.getAsJsonArray("waypoints"));
                              }

                              if (data.has("favorited") && data.get("favorited").getAsBoolean()) {
                                 module.setFavorited(true);
                              }

                              if (data.has("enabled") && data.get("enabled").getAsBoolean()) {
                                 module.setEnabled(true);
                              }

                              applied++;
                           } catch (Exception var17) {
                           }
                        }
                     }
                  }
               }
            }

            JsonArray favorites = array(root, "favorites");
            if (favorites != null) {
               for (JsonElement elementx : favorites) {
                  if (elementx.isJsonPrimitive()) {
                     ModuleManager.get().byName(elementx.getAsString()).ifPresent(modulex -> modulex.setFavorited(true));
                  }
               }
            }

            JsonObject hud = object(root, "hud");
            if (hud != null) {
               ConfigManager.applyHud(hud);
            }

            try {
               ConfigManager.save();
               syncAfterChange();
               return ok("Imported " + applied + " modules. The old state is in [Auto] Before load.");
            } catch (Exception var15) {
               return error("Could not save the imported setup: " + messageOf(var15));
            }
         }
      }
   }

   private static ConfigProfiles.Share shareFrom(JsonArray modules, JsonObject hud) {
      try {
         JsonObject root = new JsonObject();
         root.addProperty("format", "octoclient-setup");
         root.addProperty("version", 1);
         root.addProperty("created", System.currentTimeMillis());
         JsonArray shared = new JsonArray();
         JsonArray favorites = new JsonArray();
         int included = 0;
         if (modules != null) {
            for (JsonElement element : modules) {
               if (element.isJsonObject()) {
                  JsonObject data = element.getAsJsonObject();
                  String name = string(data, "name");
                  if (name != null) {
                     Module module = ModuleManager.get().byName(name).orElse(null);
                     if (module != null) {
                        boolean enabled = data.has("enabled") && data.get("enabled").getAsBoolean();
                        boolean favorited = data.has("favorited") && data.get("favorited").getAsBoolean();
                        if (favorited) {
                           favorites.add(name);
                        }

                        JsonObject changed = nonDefaultSettings(data, module);
                        if (enabled || changed.size() != 0) {
                           JsonObject out = new JsonObject();
                           out.addProperty("name", name);
                           out.addProperty("enabled", enabled);
                           out.add("settings", changed);
                           if (favorited) {
                              out.addProperty("favorited", true);
                           }

                           shared.add(out);
                           included++;
                        }
                     }
                  }
               }
            }
         }

         root.add("modules", shared);
         root.add("favorites", favorites);
         root.add("hud", hud == null ? new JsonObject() : hud.deepCopy());
         String code = ShareCode.encode(GSON.toJson(root));
         return new ConfigProfiles.Share(true, "Share code ready (" + included + " modules, " + code.length() + " characters).", code, included);
      } catch (Exception var15) {
         return new ConfigProfiles.Share(false, "Could not build a share code: " + messageOf(var15), "", 0);
      }
   }

   private static JsonObject nonDefaultSettings(JsonObject data, Module module) {
      JsonObject changed = new JsonObject();
      JsonObject settings = object(data, "settings");
      if (settings == null) {
         return changed;
      } else {
         for (Setting<?> setting : module.getConfigSettings()) {
            JsonElement value = settings.get(setting.getName());
            if (value != null && !value.isJsonNull()) {
               Object defaultValue = setting.getDefaultValue();
               if (defaultValue != null && !matchesDefault(value, defaultValue)) {
                  changed.add(setting.getName(), value.deepCopy());
               }
            }
         }

         return changed;
      }
   }

   private static boolean matchesDefault(JsonElement value, Object defaultValue) {
      try {
         if (defaultValue instanceof Boolean bool) {
            return value.getAsBoolean() == bool;
         }

         if (defaultValue instanceof Number number) {
            return Double.compare(value.getAsDouble(), number.doubleValue()) == 0;
         }

         if (defaultValue instanceof String text) {
            return value.getAsString().equals(text);
         }
      } catch (Exception var3) {
      }

      return false;
   }

   private static void syncAfterChange() {
      try {
         LauncherCosmeticSync.writeCurrent();
      } catch (Throwable var2) {
         System.err.println("[OctoClient] could not write the cosmetic loadout: " + var2);
      }

      try {
         OctoOneConfig.syncFromClient();
         OctoOneConfig.requestRebuild();
         OctoConfigTheme.refresh();
      } catch (Throwable var1) {
         System.err.println("[OctoClient] could not refresh the menu after a config change: " + var1);
      }
   }

   private static int countEnabled(JsonArray modules) {
      int active = 0;

      for (JsonElement element : modules) {
         if (element.isJsonObject()) {
            JsonElement enabled = element.getAsJsonObject().get("enabled");
            if (enabled != null && enabled.isJsonPrimitive() && enabled.getAsBoolean()) {
               active++;
            }
         }
      }

      return active;
   }

   private static Path dataFile(String name) {
      return DIR.resolve(fileStem(name) + ".json");
   }

   private static Path metaFile(String name) {
      return DIR.resolve(fileStem(name) + ".meta");
   }

   private static String fileStem(String name) {
      return Base64.getUrlEncoder().withoutPadding().encodeToString(name.getBytes(StandardCharsets.UTF_8));
   }

   private static void backupCurrent() {
      try {
         Files.deleteIfExists(dataFile("[Auto] Before load (older)"));
         Files.deleteIfExists(metaFile("[Auto] Before load (older)"));
         JsonObject previousMeta = readObject(metaFile("[Auto] Before load"));
         if (Files.isRegularFile(dataFile("[Auto] Before load")) && previousMeta != null) {
            Files.copy(dataFile("[Auto] Before load"), dataFile("[Auto] Before load (older)"), StandardCopyOption.REPLACE_EXISTING);
            previousMeta.addProperty("name", "[Auto] Before load (older)");
            writeAtomic(metaFile("[Auto] Before load (older)"), GSON.toJson(previousMeta));
         }
      } catch (Exception var1) {
         System.err.println("[OctoClient] could not rotate the config backup: " + messageOf(var1));
      }

      save("[Auto] Before load");
   }

   private static boolean isBackup(String name) {
      return "[Auto] Before load".equals(name) || "[Auto] Before load (older)".equals(name);
   }

   private static String existingName(String name) {
      for (ConfigProfiles.Profile profile : list()) {
         if (profile.name().equalsIgnoreCase(name)) {
            return profile.name();
         }
      }

      return name;
   }

   private static String cleanName(String rawName) {
      if (rawName == null) {
         return null;
      } else {
         String name = rawName.strip();
         if (!name.isEmpty() && name.length() <= 40) {
            for (int i = 0; i < name.length(); i++) {
               if (Character.isISOControl(name.charAt(i))) {
                  return null;
               }
            }

            return name;
         } else {
            return null;
         }
      }
   }

   private static JsonObject readObject(Path file) {
      if (file != null && Files.isRegularFile(file)) {
         try {
            if (Files.size(file) > 33554432L) {
               return null;
            } else {
               JsonObject var3;
               try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                  JsonElement element = (JsonElement)GSON.fromJson(reader, JsonElement.class);
                  var3 = element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
               }

               return var3;
            }
         } catch (Exception var6) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static void writeAtomic(Path file, String text) throws IOException {
      Files.createDirectories(file.getParent());
      Path temp = file.resolveSibling(file.getFileName() + ".tmp");
      Files.writeString(temp, text, StandardCharsets.UTF_8);

      try {
         Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException var4) {
         Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
      }
   }

   private static JsonArray array(JsonObject object, String key) {
      JsonElement element = object.get(key);
      return element != null && element.isJsonArray() ? element.getAsJsonArray() : null;
   }

   private static JsonObject object(JsonObject object, String key) {
      JsonElement element = object.get(key);
      return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
   }

   private static String string(JsonObject object, String key) {
      JsonElement element = object.get(key);
      return element != null && element.isJsonPrimitive() ? element.getAsString() : null;
   }

   private static Number number(JsonObject object, String key, Number fallback) {
      JsonElement element = object.get(key);

      try {
         return element != null && element.isJsonPrimitive() ? element.getAsNumber() : fallback;
      } catch (Exception var5) {
         return fallback;
      }
   }

   private static ConfigProfiles.Result ok(String message) {
      return new ConfigProfiles.Result(true, message);
   }

   private static ConfigProfiles.Result error(String message) {
      return new ConfigProfiles.Result(false, message);
   }

   private static String messageOf(Throwable throwable) {
      String message = throwable.getMessage();
      return message != null && !message.isBlank() ? message : throwable.getClass().getSimpleName();
   }

   public static record Profile(String name, long savedAt, int modules, int active) {
   }

   public static record Result(boolean ok, String message) {
   }

   public static record Share(boolean ok, String message, String code, int modules) {
   }
}
