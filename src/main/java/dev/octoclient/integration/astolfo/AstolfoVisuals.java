package dev.octoclient.integration.astolfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class AstolfoVisuals {
   private static final String MANAGER = "xyz.angames.astolfoclient.client.module.ModuleManager";
   private static final String MODULE = "xyz.angames.astolfoclient.client.module.Module";
   private static final String CLICK_GUI = "xyz.angames.astolfoclient.client.gui.ClickGuiScreen";
   private static boolean missing;
   private static Field listField;
   private static Method setEnabled;
   private static Method isEnabled;
   private static Method getName;
   private static Method getDescription;
   private static Class<?> clickGui;

   private static boolean resolve() {
      if (missing) {
         return false;
      } else if (listField != null) {
         return true;
      } else {
         try {
            Class<?> manager = Class.forName("xyz.angames.astolfoclient.client.module.ModuleManager");
            listField = manager.getField("modules");
            Class<?> module = Class.forName("xyz.angames.astolfoclient.client.module.Module");
            getName = module.getMethod("getName");
            getDescription = module.getMethod("getDescription");
            isEnabled = module.getMethod("isEnabled");
            setEnabled = module.getMethod("setEnabled", boolean.class);
            return true;
         } catch (Throwable var2) {
            missing = true;
            System.err.println("[OctoClient] Astolfo Visuals not installed: " + var2);
            return false;
         }
      }
   }

   public static boolean available() {
      return resolve();
   }

   public static List<AstolfoVisuals.Entry> entries() {
      if (!resolve()) {
         return List.of();
      } else {
         try {
            List<?> modules = modules();
            if (modules == null) {
               return List.of();
            } else {
               List<AstolfoVisuals.Entry> entries = new ArrayList<>(modules.size());

               for (Object module : modules) {
                  if (module != null) {
                     Object description = getDescription.invoke(module);
                     entries.add(
                        new AstolfoVisuals.Entry(
                           String.valueOf(getName.invoke(module)),
                           description == null ? "" : description.toString(),
                           Boolean.TRUE.equals(isEnabled.invoke(module))
                        )
                     );
                  }
               }

               return entries;
            }
         } catch (Throwable var5) {
            missing = true;
            System.err.println("[OctoClient] could not read Astolfo Visuals modules: " + var5);
            return List.of();
         }
      }
   }

   public static boolean setEnabled(String name, boolean enabled) {
      if (resolve() && name != null) {
         try {
            List<?> modules = modules();
            if (modules == null) {
               return false;
            }

            for (Object module : modules) {
               if (module != null && name.equals(String.valueOf(getName.invoke(module)))) {
                  setEnabled.invoke(module, enabled);
                  return true;
               }
            }
         } catch (Throwable var5) {
            System.err.println("[OctoClient] could not switch Astolfo module " + name + ": " + var5);
         }

         return false;
      } else {
         return false;
      }
   }

   public static boolean covers(String catalogName) {
      if (resolve() && catalogName != null) {
         String wanted = normalize(catalogName);

         wanted = switch (wanted) {
            case "babyplayers" -> "babyplayer";
            case "damageindicator" -> "damageindicators";
            case "crosshaircustomizer" -> "crosshair";
            default -> wanted;
         };

         for (AstolfoVisuals.Entry entry : entries()) {
            if (normalize(entry.name()).equals(wanted)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static String normalize(String value) {
      return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
   }

   public static boolean isClickGuiOpen() {
      if (!resolve()) {
         return false;
      } else {
         Screen screen = Minecraft.getInstance().gui.screen();
         if (screen == null) {
            return false;
         } else {
            if (clickGui == null) {
               try {
                  clickGui = Class.forName("xyz.angames.astolfoclient.client.gui.ClickGuiScreen");
               } catch (Throwable var2) {
                  return false;
               }
            }

            return clickGui.isInstance(screen);
         }
      }
   }

   public static void devOpenClickGui() {
      if ("true".equals(System.getProperty("octoclient.astolfoClickGui"))) {
         Minecraft client = Minecraft.getInstance();
         if (client.player == null) {
            try {
               System.setProperty("octoclient.astolfoClickGui", "done");
               Class<?> gui = Class.forName("xyz.angames.astolfoclient.client.gui.ClickGuiScreen");
               client.setScreenAndShow((Screen)gui.getConstructor().newInstance());
               System.out.println("[OctoClient] dev opened Astolfo's own ClickGUI");
            } catch (Throwable var2) {
               System.err.println("[OctoClient] dev could not open Astolfo's ClickGUI: " + var2);
            }
         }
      }
   }

   private static List<?> modules() throws IllegalAccessException {
      return listField.get(null) instanceof List<?> modules ? modules : null;
   }

   public static record Entry(String name, String description, boolean enabled) {
   }
}
