package dev.octoclient.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.cosmetics.Accessory;
import dev.octoclient.module.cosmetics.Aura;
import dev.octoclient.module.cosmetics.Bandana;
import dev.octoclient.module.cosmetics.Cape;
import dev.octoclient.module.cosmetics.CatalogCosmetic;
import dev.octoclient.module.cosmetics.ColoredName;
import dev.octoclient.module.cosmetics.CosmeticCatalog;
import dev.octoclient.module.cosmetics.CosmeticPart;
import dev.octoclient.module.cosmetics.Halo;
import dev.octoclient.module.cosmetics.Hat;
import dev.octoclient.module.cosmetics.HatDesign;
import dev.octoclient.module.cosmetics.NameText;
import dev.octoclient.module.cosmetics.Wings;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;

public final class LauncherCosmeticSync {
   private static final String FILE_NAME = "octoclient_launcher_loadout.json";
   private static final int VERSION = 1;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static long lastStamp = -1L;

   private LauncherCosmeticSync() {
   }

   public static Path loadoutFile() {
      return ConfigManager.MAIN_CONFIG.resolveSibling("octoclient_launcher_loadout.json");
   }

   public static void applyOnStartup() {
      apply(true);
   }

   public static void writeCurrent() {
      JsonObject root = new JsonObject();
      root.addProperty("version", 1);
      String targetIgn = readTargetIgn();
      if (!targetIgn.isEmpty()) {
         root.addProperty("ign", targetIgn);
      }
      JsonArray selection = new JsonArray();
      Map<String, String> byGroup = new LinkedHashMap<>();

      for (Module module : ModuleManager.get().getModules()) {
         if (module instanceof CosmeticPart && module.isEnabled()) {
            String group = groupOf(module);
            if (group != null) {
               if (module instanceof CatalogCosmetic cosmetic) {
                  byGroup.put(group, cosmetic.entry().type() + ":" + cosmetic.entry().id());
               } else {
                  byGroup.put(group, "BUILTIN:" + group + ":" + module.getName());
               }
            }
         }
      }

      byGroup.values().forEach(selection::add);
      root.add("selection", selection);

      try {
         Path file = loadoutFile();
         Files.createDirectories(file.getParent());
         Path temp = file.resolveSibling(file.getFileName() + ".tmp");
         Files.writeString(temp, GSON.toJson(root));

         try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (AtomicMoveNotSupportedException var7) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
         }

         lastStamp = Files.getLastModifiedTime(file).toMillis() ^ Files.size(file);
      } catch (IOException var8) {
         System.err.println("[OctoClient] Could not write launcher cosmetics: " + var8.getMessage());
      }
   }

   public static void tick() {
      Path file = loadoutFile();
      if (Files.isRegularFile(file)) {
         try {
            long stamp = Files.getLastModifiedTime(file).toMillis() ^ Files.size(file);
            if (stamp == lastStamp) {
               return;
            }

            lastStamp = stamp;
         } catch (IOException var3) {
            return;
         }

         apply(false);
      }
   }

   private static void apply(boolean startup) {
      Path file = loadoutFile();
      if (Files.isRegularFile(file)) {
         JsonArray tokens;
         String targetIgn;
         try {
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            JsonElement version = root.get("version");
            if (version == null || version.getAsInt() != 1) {
               return;
            }

            tokens = root.getAsJsonArray("selection");
            if (tokens == null) {
               return;
            }
            JsonElement ignEl = root.get("ign");
            targetIgn = ignEl != null && ignEl.isJsonPrimitive() ? ignEl.getAsString().trim() : "";
         } catch (RuntimeException | IOException var10) {
            System.err.println("[OctoClient] Could not read launcher cosmetics: " + var10.getMessage());
            return;
         }

         String playerName = currentPlayerName();
         if (targetIgn.isEmpty()) {
            if (!startup) {
               System.out.println("[OctoClient] Mobile App: Kein IGN gesetzt - Cosmetics werden nicht angewendet.");
            }
            clearApplied();
            return;
         }
         if (!targetIgn.equalsIgnoreCase(playerName)) {
            if (!startup || !playerName.isEmpty()) {
               System.out.println("[OctoClient] Mobile App: Loadout fuer " + targetIgn + " ignoriert (eingeloggt als " + (playerName.isEmpty() ? "?" : playerName) + ").");
            }
            clearApplied();
            return;
         }

         List<Module> modules = ModuleManager.get().getModules();
         Set<Module> selected = new LinkedHashSet<>();
         Set<String> usedGroups = new HashSet<>();

         for (JsonElement element : tokens) {
            Module module = resolve(element.getAsString(), modules);
            if (module != null && module instanceof CosmeticPart) {
               String group = groupOf(module);
               if (group != null && usedGroups.add(group)) {
                  selected.add(module);
               }
            }
         }

         for (Module module : modules) {
            if (module instanceof CosmeticPart && !selected.contains(module) && module.isEnabled()) {
               module.setEnabled(false);
            }
         }

         for (Module modulex : selected) {
            if (!modulex.isEnabled()) {
               modulex.setEnabled(true);
            }
         }

         if (tokens.size() > 0) {
            ConfigManager.save();
            System.out.println("[OctoClient] Applied " + selected.size() + " launcher cosmetics.");
         } else if (!startup) {
            ConfigManager.save();
            System.out.println("[OctoClient] Cleared every launcher cosmetic.");
         }
      }
   }

   private static void clearApplied() {
      boolean changed = false;
      for (Module module : ModuleManager.get().getModules()) {
         if (module instanceof CosmeticPart && module.isEnabled()) {
            module.setEnabled(false);
            changed = true;
         }
      }

      if (changed) {
         ConfigManager.save();
         System.out.println("[OctoClient] Mobile App: Cosmetics entfernt - Ziel-IGN ist nicht eingeloggt.");
      }
   }

   private static Module resolve(String token, List<Module> modules) {
      if (token.startsWith("BUILTIN:")) {
         String rest = token.substring("BUILTIN:".length());
         int separator = rest.indexOf(58);
         if (separator > 0 && separator != rest.length() - 1) {
            String group = rest.substring(0, separator);
            String name = rest.substring(separator + 1);

            List<Class<?>> types = switch (group) {
               case "CAPE" -> List.of(Cape.class);
               case "BANDANA" -> List.of(Bandana.class);
               case "WINGS" -> List.of(Wings.class);
               case "ACCESSORY" -> List.of(Accessory.class);
               case "HAT" -> List.of(Hat.class, HatDesign.class);
               case "AURA" -> List.of(Aura.class);
               case "HALO" -> List.of(Halo.class);
               case "COLORED_NAME" -> List.of(ColoredName.class);
               case "NAME_TEXT" -> List.of(NameText.class);
               default -> List.of();
            };
            return types.isEmpty()
               ? null
               : modules.stream()
                  .filter(module -> types.stream().anyMatch(type -> type.isInstance(module)))
                  .filter(module -> module.getName().equalsIgnoreCase(name))
                  .findFirst()
                  .orElse(null);
         } else {
            return null;
         }
      } else {
         int separator = token.indexOf(58);
         if (separator > 0 && separator < token.length() - 1) {
            try {
               CosmeticCatalog.Entry entry = CosmeticCatalog.byKey(token.substring(0, separator), Integer.parseInt(token.substring(separator + 1)));
               if (entry != null) {
                  return ModuleManager.get().byName(moduleName(entry)).orElse(null);
               }
            } catch (NumberFormatException var9) {
            }
         }

         return ModuleManager.get().byName(token).orElse(null);
      }
   }

   private static String groupOf(Module module) {
      if (module instanceof CatalogCosmetic cosmetic) {
         return cosmetic.entry().type();
      } else if (module instanceof Cape) {
         return "CAPE";
      } else if (module instanceof Bandana) {
         return "BANDANA";
      } else if (module instanceof Wings) {
         return "WINGS";
      } else if (module instanceof Accessory) {
         return "ACCESSORY";
      } else if (module instanceof Hat || module instanceof HatDesign) {
         return "HAT";
      } else if (module instanceof Aura) {
         return "AURA";
      } else if (module instanceof Halo) {
         return "HALO";
      } else if (module instanceof ColoredName) {
         return "COLORED_NAME";
      } else {
         return module instanceof NameText ? "NAME_TEXT" : null;
      }
   }

   private static String readTargetIgn() {
      try {
         Path file = loadoutFile();
         if (!Files.isRegularFile(file)) {
            return "";
         }
         JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
         JsonElement ign = root.get("ign");
         return ign != null && ign.isJsonPrimitive() ? ign.getAsString().trim() : "";
      } catch (Throwable failure) {
         return "";
      }
   }

   private static String currentPlayerName() {
      try {
         var user = Minecraft.getInstance().getUser();
         if (user != null && user.getName() != null) {
            return user.getName();
         }
         var profile = Minecraft.getInstance().getGameProfile();
         return profile == null || profile.name() == null ? "" : profile.name();
      } catch (Throwable failure) {
         return "";
      }
   }

   public static String moduleName(CosmeticCatalog.Entry entry) {
      return entry.type().replace('_', ' ') + ": " + entry.name() + " (#" + entry.id() + ")";
   }
}
