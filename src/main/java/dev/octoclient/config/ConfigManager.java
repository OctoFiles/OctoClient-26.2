package dev.octoclient.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.cosmetics.Cape;
import dev.octoclient.module.hud.HudModule;
import dev.octoclient.module.hud.Waypoints;
import dev.octoclient.module.integration.JoruAdapter;
import dev.octoclient.module.integration.MeteorAdapter;
import dev.octoclient.module.render.ItemModel;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.Setting;
import dev.octoclient.module.setting.TextSetting;
import dev.octoclient.module.utility.Autotext;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

public final class ConfigManager {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir();
   public static final Path MAIN_CONFIG = CONFIG_DIR.resolve("octoclient.json");
   public static final Path HUD_CONFIG = CONFIG_DIR.resolve("client_hud.json");
   public static final Map<String, float[]> HUD_POSITIONS = new HashMap<>();

   private ConfigManager() {
   }

   public static boolean load() {
      boolean loaded = loadMain();
      ItemModel.loadSavedProfiles();
      loadHud();
      return loaded;
   }

   public static void save() {
      ItemModel.persistSavedProfiles();
      saveMain();
      saveHud();
   }

   private static boolean loadMain() {
      if (!Files.exists(MAIN_CONFIG)) {
         saveMain();
         return true;
      } else {
         try {
            JsonObject root = (JsonObject)GSON.fromJson(Files.readString(MAIN_CONFIG), JsonObject.class);
            if (root == null) {
               return false;
            } else {
               JsonArray modules = root.getAsJsonArray("modules");
               if (modules == null) {
                  return false;
               } else {
                  for (JsonElement el : modules) {
                     JsonObject obj = el.getAsJsonObject();
                     String name = obj.get("name").getAsString();
                     ModuleManager.get()
                        .byName(name)
                        .ifPresent(
                           module -> {
                              if (module instanceof Autotext autotext && obj.has("entries")) {
                                 autotext.loadEntries(obj.getAsJsonArray("entries"));
                              }

                              if (module instanceof Waypoints waypoints && obj.has("waypoints")) {
                                 waypoints.loadEntries(obj.getAsJsonArray("waypoints"));
                              }

                              if (obj.has("enabled") && module.getCategory() != ModuleCategory.SECRET && !isExternal(module)) {
                                 module.setEnabled(obj.get("enabled").getAsBoolean());
                              }

                              if (obj.has("favorited")) {
                                 module.setFavorited(obj.get("favorited").getAsBoolean());
                              }

                              if (obj.has("settings")) {
                                 JsonObject settings = obj.getAsJsonObject("settings");

                                 for (Setting<?> setting : module.getConfigSettings()) {
                                    JsonElement value = settings.get(setting.getName());
                                    if (value == null && setting.getName().equals("HUD Scale")) {
                                       value = settings.get("Size");
                                    }

                                    if (value == null && setting.getName().equals("Drop Key")) {
                                       value = settings.get("Drop Stack Key");
                                    }

                                    if (value == null && module.getName().equals("Item Counter") && setting.getName().equals("Search Item")) {
                                       value = settings.get("Item ID");
                                    }

                                    if (value == null && module.getName().equals("Low Fire") && setting.getName().equals("Low Fire Height")) {
                                       value = settings.get("Lower Amount");
                                    }

                                    if (value == null && module.getName().equals("Custom Crosshair") && setting.getName().equals("Style")) {
                                       value = settings.get("Shape");
                                    }

                                    if (value == null && module.getName().equals("Old Animations")) {
                                       String s0$ = setting.getName();

                                       value = switch (s0$) {
                                          case "Block Hitting" -> settings.get("Sword Blocking");
                                          case "Old Damage Tilt" -> settings.get("Damage Animation");
                                          default -> null;
                                       };
                                    }

                                    if (value == null && module.getName().equals("Weather Changer") && setting.getName().equals("Weather")) {
                                       boolean noRain = settings.has("No Rain") && settings.get("No Rain").getAsBoolean();
                                       boolean noThunder = settings.has("No Thunder") && settings.get("No Thunder").getAsBoolean();
                                       value = new JsonPrimitive(noRain ? "Clear" : (noThunder ? "Rain" : "Thunder"));
                                    }

                                    if (value != null) {
                                       if (setting instanceof BooleanSetting b) {
                                          b.setValue(Boolean.valueOf(value.getAsBoolean()));
                                       } else if (setting instanceof NumberSetting n) {
                                          n.setValue(Double.valueOf(value.getAsDouble()));
                                       } else if (setting instanceof ModeSetting m) {
                                          String modeValue = migrateMode(module, setting, value.getAsString());
                                          if (m.getOptions().contains(modeValue)) {
                                             m.setValue(modeValue);
                                          }
                                       } else if (setting instanceof ColorSetting c) {
                                          if (!value.isJsonPrimitive()
                                             || !value.getAsJsonPrimitive().isString()
                                             || !module.getName().equals("Sky Lyrics")
                                             || !setting.getName().equals("Main Color") && !setting.getName().equals("Fade Color")) {
                                             c.setValue(Integer.valueOf(value.getAsInt()));
                                          } else {
                                             int rgb = parseHexColor(value.getAsString(), c.getRgb());
                                             c.setValue(Integer.valueOf(0xFF000000 | rgb));
                                          }
                                       } else if (setting instanceof TextSetting t) {
                                          t.setValue(value.getAsString());
                                       } else if (setting instanceof KeybindSetting k) {
                                          k.setValue(Integer.valueOf(value.getAsInt()));
                                       }
                                    }
                                 }
                              }
                           }
                        );
                  }

                  return true;
               }
            }
         } catch (Exception var6) {
            System.err.println("[OctoClient] Failed to load config: " + var6.getMessage());
            return false;
         }
      }
   }

   private static int parseHexColor(String hex, int fallback) {
      if (hex == null) {
         return fallback;
      } else {
         String digits = hex.strip();
         if (digits.startsWith("#")) {
            digits = digits.substring(1);
         }

         try {
            return (int)Long.parseLong(digits, 16) & 16777215;
         } catch (NumberFormatException var4) {
            return fallback;
         }
      }
   }

   public static boolean applySettingValue(Setting<?> setting, JsonElement value) {
      try {
         if (setting instanceof BooleanSetting b) {
            b.setValue(Boolean.valueOf(value.getAsBoolean()));
            return true;
         }

         if (setting instanceof NumberSetting n) {
            n.setRaw(value.getAsDouble());
            return true;
         }

         if (setting instanceof ModeSetting m) {
            if (value.getAsJsonPrimitive().isNumber()) {
               int index = value.getAsInt();
               if (index >= 0 && index < m.getOptions().size()) {
                  m.setValue(m.getOptions().get(index));
                  return true;
               }

               return false;
            }

            String mode = value.getAsString();
            if (m.getOptions().contains(mode)) {
               m.setValue(mode);
               return true;
            }

            return false;
         }

         if (setting instanceof ColorSetting c) {
            if (value.getAsJsonPrimitive().isString()) {
               c.setValue(Integer.valueOf(0xFF000000 | parseHexColor(value.getAsString(), c.getRgb())));
            } else {
               c.setValue(Integer.valueOf(value.getAsInt()));
            }

            return true;
         }

         if (setting instanceof TextSetting t) {
            t.setValue(value.getAsString());
            return true;
         }

         if (setting instanceof KeybindSetting k) {
            k.setValue(Integer.valueOf(value.getAsInt()));
            return true;
         }
      } catch (Exception var4) {
      }

      return false;
   }

   private static String migrateMode(Module module, Setting<?> setting, String value) {
      if (!(module instanceof Cape)) {
         return value;
      } else {
         String var3 = setting.getName();

         return switch (var3) {
            case "Cape Style" -> value.equalsIgnoreCase("Wavey") ? "Smooth" : value;
            case "Cape Movement" -> value.equalsIgnoreCase("Physics") ? "Simulation V2" : value;
            case "Wind Mode" -> value.equalsIgnoreCase("Dynamic") ? "Waves" : value;
            default -> value;
         };
      }
   }

   private static boolean isExternal(Module module) {
      return module instanceof JoruAdapter || module instanceof MeteorAdapter;
   }

   private static void saveMain() {
      try {
         JsonObject root = new JsonObject();
         JsonArray modules = new JsonArray();

         for (Module module : ModuleManager.get().getModules()) {
            JsonObject obj = new JsonObject();
            obj.addProperty("name", module.getName());
            if (!isExternal(module)) {
               obj.addProperty("enabled", module.isEnabled());
            }

            obj.addProperty("favorited", module.isFavorited());
            JsonObject settings = new JsonObject();

            for (Setting<?> setting : module.getConfigSettings()) {
               if (setting instanceof BooleanSetting b) {
                  settings.addProperty(setting.getName(), b.getValue());
               } else if (setting instanceof NumberSetting n) {
                  settings.addProperty(setting.getName(), n.getValue());
               } else if (setting instanceof ModeSetting m) {
                  settings.addProperty(setting.getName(), m.getValue());
               } else if (setting instanceof ColorSetting c) {
                  settings.addProperty(setting.getName(), c.getValue());
               } else if (setting instanceof TextSetting t) {
                  settings.addProperty(setting.getName(), t.getValue());
               } else if (setting instanceof KeybindSetting k) {
                  settings.addProperty(setting.getName(), k.getKeyCode());
               }
            }

            obj.add("settings", settings);
            if (module instanceof Autotext autotext) {
               obj.add("entries", autotext.saveEntries());
            }

            if (module instanceof Waypoints waypoints) {
               obj.add("waypoints", waypoints.saveEntries());
            }

            modules.add(obj);
         }

         root.add("modules", modules);
         Files.createDirectories(CONFIG_DIR);
         Files.writeString(MAIN_CONFIG, GSON.toJson(root));
      } catch (IOException var14) {
         System.err.println("[OctoClient] Failed to save config: " + var14.getMessage());
      }
   }

   public static void loadHud() {
      HUD_POSITIONS.clear();
      if (Files.exists(HUD_CONFIG)) {
         try {
            applyHud((JsonObject)GSON.fromJson(Files.readString(HUD_CONFIG), JsonObject.class));
         } catch (Exception var1) {
            System.err.println("[OctoClient] Failed to load HUD config: " + var1.getMessage());
         }
      }
   }

   public static void applyHud(JsonObject root) {
      HUD_POSITIONS.clear();
      if (root != null) {
         for (String key : root.keySet()) {
            try {
               JsonElement element = root.get(key);
               if (element != null && element.isJsonArray()) {
                  JsonArray arr = element.getAsJsonArray();
                  if (arr.size() >= 2) {
                     HUD_POSITIONS.put(key, new float[]{arr.get(0).getAsFloat(), arr.get(1).getAsFloat()});
                  }
               }
            } catch (Exception var5) {
            }
         }
      }

      for (HudModule hud : ModuleManager.get().getHudModules()) {
         float[] pos = HUD_POSITIONS.get(hud.getName());
         if (pos != null) {
            hud.x = pos[0];
            hud.y = pos[1];
         }
      }
   }

   public static void saveHud() {
      try {
         JsonObject root = new JsonObject();

         for (HudModule hud : ModuleManager.get().getHudModules()) {
            JsonArray arr = new JsonArray();
            arr.add(hud.x);
            arr.add(hud.y);
            root.add(hud.getName(), arr);
         }

         Files.createDirectories(CONFIG_DIR);
         Files.writeString(HUD_CONFIG, GSON.toJson(root));
      } catch (IOException var4) {
         System.err.println("[OctoClient] Failed to save HUD config: " + var4.getMessage());
      }
   }
}
