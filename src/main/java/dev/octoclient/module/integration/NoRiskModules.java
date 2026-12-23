package dev.octoclient.module.integration;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.ModuleSection;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.Setting;
import dev.octoclient.module.setting.TextSetting;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class NoRiskModules {
   private static final String RESOURCE = "/assets/octoclient/norisk_modules.json";
   private static boolean installed;
   private static int lastRows;
   private static int lastSettings;

   private NoRiskModules() {
   }

   public static int installedRows() {
      return lastRows;
   }

   public static int installedSettings() {
      return lastSettings;
   }

   public static synchronized int install() {
      if (installed) {
         return 0;
      } else {
         installed = true;
         List<JsonObject> modules = read();
         if (modules.isEmpty()) {
            System.out.println("[OctoClient] NoRisk catalog missing or unreadable");
            return 0;
         } else {
            int replaced = 0;
            int added = 0;
            int renamed = 0;
            int settings = 0;

            for (JsonObject entry : modules) {
               try {
                  NoRiskModules.NoRiskAdapter adapter = build(entry);
                  settings += Math.max(0, adapter.getSettings().size() - 3);
                  if (ModuleManager.get().replaceOwnRow(adapter)) {
                     replaced++;
                  } else if (ModuleManager.get().addExternalIfAbsent(adapter)) {
                     added++;
                  } else {
                     NoRiskModules.NoRiskAdapter suffix = build(entry, adapter.getName() + " (NoRisk)");
                     if (ModuleManager.get().addExternalIfAbsent(suffix)) {
                        added++;
                        renamed++;
                     }
                  }
               } catch (Throwable var9) {
                  System.out.println("[OctoClient] NoRisk module \"" + entry.get("name").getAsString() + "\" skipped: " + var9);
               }
            }

            lastRows = replaced + added;
            lastSettings = settings;
            System.out
               .println(
                  "[OctoClient] NoRisk: "
                     + replaced
                     + " rows replaced ours, "
                     + added
                     + " added ("
                     + renamed
                     + " under \"(NoRisk)\"), "
                     + settings
                     + " settings mirrored"
               );
            return lastRows;
         }
      }
   }

   private static List<JsonObject> read() {
      List<JsonObject> modules = new ArrayList<>();

      try {
         label63: {
            Object var10;
            try (InputStream in = NoRiskModules.class.getResourceAsStream("/assets/octoclient/norisk_modules.json")) {
               if (in != null) {
                  String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                  JsonObject root = JsonParser.parseString(text).getAsJsonObject();

                  for (JsonElement element : root.getAsJsonArray("modules")) {
                     modules.add(element.getAsJsonObject());
                  }
                  break label63;
               }

               var10 = modules;
            }

            return (List<JsonObject>)var10;
         }
      } catch (Throwable var9) {
         System.out.println("[OctoClient] could not read the NoRisk catalog: " + var9);
      }

      return modules;
   }

   private static NoRiskModules.NoRiskAdapter build(JsonObject entry) {
      return build(entry, entry.get("name").getAsString());
   }

   private static NoRiskModules.NoRiskAdapter build(JsonObject entry, String name) {
      String category = entry.has("category") ? entry.get("category").getAsString() : "";
      ModuleSection section = sectionFor(category);
      NoRiskModules.NoRiskAdapter adapter = new NoRiskModules.NoRiskAdapter(name, section, iconFor(section));
      Set<String> used = new HashSet<>();

      for (JsonElement rowElement : entry.has("settings") ? entry.getAsJsonArray("settings") : new JsonArray()) {
         JsonObject row = rowElement.getAsJsonObject();
         String type = row.get("t").getAsString();
         String label = unique(used, row.get("n").getAsString());
         String description = "NoRisk setting (mirrored; it changes this client's saved value only)";

         try {
            switch (type) {
               case "bool":
                  adapter.add(new BooleanSetting(label, description, row.get("d").getAsBoolean()));
                  break;
               case "num":
                  adapter.add(
                     new NumberSetting(
                        label,
                        description,
                        row.get("d").getAsDouble(),
                        row.get("min").getAsDouble(),
                        row.get("max").getAsDouble(),
                        row.get("step").getAsDouble()
                     )
                  );
                  break;
               case "mode":
                  adapter.add(new ModeSetting(label, description, row.get("d").getAsString(), options(row)));
                  break;
               case "text":
                  adapter.add(new TextSetting(label, description, row.get("d").getAsString(), row.get("max").getAsInt()));
                  break;
               case "color":
                  adapter.add(new ColorSetting(label, description, row.get("d").getAsInt()));
                  break;
               case "key":
                  adapter.add(new KeybindSetting(label, description, row.get("d").getAsInt()));
            }
         } catch (Throwable var15) {
            System.out.println("[OctoClient] NoRisk setting \"" + label + "\" of " + name + " skipped: " + var15);
         }
      }

      return adapter;
   }

   private static String unique(Set<String> used, String label) {
      if (used.add(label)) {
         return label;
      } else {
         int index = 2;

         while (!used.add(label + " (" + index + ")")) {
            index++;
         }

         return label + " (" + index + ")";
      }
   }

   private static List<String> options(JsonObject row) {
      List<String> options = new ArrayList<>();

      for (JsonElement option : row.getAsJsonArray("opts")) {
         options.add(option.getAsString());
      }

      return options;
   }

   private static ModuleSection sectionFor(String category) {
      String var1 = category == null ? "" : category.toUpperCase(Locale.ROOT);

      return switch (var1) {
         case "VISUAL" -> ModuleSection.NORISK_VISUAL;
         case "HUD" -> ModuleSection.NORISK_HUD;
         case "PVP" -> ModuleSection.NORISK_PVP;
         default -> ModuleSection.NORISK_QOL;
      };
   }

   private static Item iconFor(ModuleSection section) {
      return switch (section) {
         case NORISK_VISUAL -> Items.ENDER_EYE;
         case NORISK_HUD -> Items.CLOCK;
         case NORISK_PVP -> Items.NETHERITE_SWORD;
         default -> Items.AMETHYST_SHARD;
      };
   }

   public static final class NoRiskAdapter extends Module {
      NoRiskAdapter(String name, ModuleSection section, Item icon) {
         super(name, "NoRisk module (mirrored catalog row; its code does not run in this client)", ModuleCategory.SECRET, '•');
         this.withSection(section);
         this.withIconItem(icon);
      }

      void add(Setting<?> setting) {
         this.addSetting(setting);
      }
   }
}
