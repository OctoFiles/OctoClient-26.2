package dev.octoclient.integration.oneconfig;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public final class MenuOrder {
   private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("octoclient_menu_order.json");
   private static final List<String> ORDER = new ArrayList<>();

   private MenuOrder() {
   }

   public static synchronized int rank(String moduleName) {
      int index = ORDER.indexOf(moduleName);
      return index < 0 ? Integer.MAX_VALUE : index;
   }

   static synchronized void move(String dragged, String target) {
      if (dragged != null && target != null && !dragged.equals(target)) {
         fill();
         ORDER.remove(dragged);
         int index = ORDER.indexOf(target);
         if (index < 0) {
            ORDER.add(dragged);
         } else {
            ORDER.add(index, dragged);
         }

         save();
      }
   }

   private static void fill() {
      for (Module module : ModuleManager.get().getModules()) {
         if (!ORDER.contains(module.getName())) {
            ORDER.add(module.getName());
         }
      }
   }

   private static void load() {
      try {
         if (!Files.exists(FILE)) {
            return;
         }

         String json = Files.readString(FILE, StandardCharsets.UTF_8);
         JsonElement parsed = JsonParser.parseString(json);
         if (!parsed.isJsonArray()) {
            return;
         }

         for (JsonElement element : parsed.getAsJsonArray()) {
            if (element.isJsonPrimitive()) {
               ORDER.add(element.getAsString());
            }
         }
      } catch (Throwable var5) {
         System.err.println("[OctoClient] could not read the menu order: " + var5);
      }
   }

   private static void save() {
      try {
         JsonArray array = new JsonArray();

         for (String name : ORDER) {
            array.add(name);
         }

         Path parent = FILE.getParent();
         if (parent != null) {
            Files.createDirectories(parent);
         }

         Files.writeString(FILE, array.toString(), StandardCharsets.UTF_8);
      } catch (Throwable var3) {
         System.err.println("[OctoClient] could not write the menu order: " + var3);
      }
   }

   static {
      load();
   }
}
