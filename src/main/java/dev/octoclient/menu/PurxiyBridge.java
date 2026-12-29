package dev.octoclient.menu;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.module.settings.ClientSettings;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Hands the RShift menu over to the real Purxiy menu.
 *
 * The original Purxiy mod jar is bundled as a nested mod, so its own
 * PurxiyMenuScreen, modules, fonts and renderer are available. This bridge
 * opens that screen when the user selects the Purxiy RShift menu, takes
 * Purxiy's own RShift key over so both menus do not open at the same time, and
 * skips Purxiy's first-start welcome screen because OctoClient is the host.
 */
public final class PurxiyBridge {
   private static final String PURXIY = "dev.purxiy.Purxiy";
   private static final String MENU = "dev.purxiy.gui.menu.PurxiyMenuScreen";
   private static final String IDENTITY = "dev.purxiy.identity.IdentityFile";
   private static boolean initialized;
   private static boolean available;
   private static Method closeOpen;
   private static Class<?> menuClass;
   private static boolean welcomeChecked;
   private static boolean keyTaken;
   private static boolean keyFailureLogged;
   private static boolean rshiftAligned;

   private PurxiyBridge() {
   }

   /**
    * Makes OctoClient's saved RShift menu style win on startup. The bundled Purxiy mod keeps
    * its own copy of the style; when it is stale (default "Purxiy"), it would otherwise
    * overwrite the style the user picked in OctoClient right after launch.
    */
   public static synchronized void alignRShiftMenu(String style) {
      if (rshiftAligned) {
         return;
      }

      rshiftAligned = true;
      if (style == null || !resolve()) {
         return;
      }

      try {
         Object module = Class.forName("dev.purxiy.module.ModuleManager").getField("RSHIFT_MENU").get(null);
         Object mode = module.getClass().getField("menu").get(module);
         Method getter = mode.getClass().getMethod("get");
         Object current = getter.invoke(mode);
         if (!style.equals(ClientSettings.rshiftMenuStyle())) {
            ClientSettings.setRshiftMenuStyle(style);
         }

         if (!style.equals(current)) {
            for (Method candidate : mode.getClass().getMethods()) {
               if (candidate.getName().equals("set") && candidate.getParameterCount() == 1) {
                  candidate.invoke(mode, style);
                  break;
               }
            }

            Class.forName("dev.purxiy.config.ConfigManager").getMethod("save").invoke(null);
            System.out.println("[OctoClient] RShift menu style aligned to the OctoClient setting: " + current + " -> " + style);
         }
      } catch (Throwable failure) {
         System.out.println("[OctoClient] Could not align the Purxiy RShift menu setting: " + failure);
      }
   }

   private static synchronized boolean resolve() {
      if (initialized) {
         return available;
      }

      initialized = true;
      try {
         Class.forName(PURXIY);
         menuClass = Class.forName(MENU);
         closeOpen = menuClass.getDeclaredMethod("closeOpen");
         closeOpen.setAccessible(true);
         available = true;
      } catch (Throwable failure) {
         available = false;
         System.out.println("[OctoClient] Purxiy menu bridge unavailable: " + failure);
      }

      return available;
   }

   /** Called on every client tick. Suppresses Purxiy's first-start screen and its own RShift key. */
   public static void onTick() {
      if (!resolve()) {
         return;
      }

      if (!welcomeChecked) {
         welcomeChecked = true;
         try {
            Class.forName(IDENTITY).getMethod("setWelcomeDone", boolean.class).invoke(null, true);
         } catch (Throwable failure) {
            System.out.println("[OctoClient] Could not skip the Purxiy welcome screen: " + failure);
         }
      }

      ensureCorzOption();
      if (!keyTaken) {
         try {
            Object key = Class.forName(PURXIY).getMethod("menuKey").invoke(null);
            if (key instanceof KeyMapping mapping) {
               mapping.setKey(InputConstants.UNKNOWN);
               KeyMapping.resetMapping();
               keyTaken = true;
               System.out.println("[OctoClient] RShift routing active; the real Purxiy menu opens when 'RShift Menu' is Purxiy");
            }
         } catch (Throwable failure) {
            if (!keyFailureLogged) {
               keyFailureLogged = true;
               System.out.println("[OctoClient] Could not take over the Purxiy menu key: " + failure);
            }
         }
      }
   }

   /** Lets the bundled Purxiy menu accept the Corz style so it does not overwrite it back. */
   private static void ensureCorzOption() {
      try {
         Object module = Class.forName("dev.purxiy.module.ModuleManager").getField("RSHIFT_MENU").get(null);
         Object menu = module.getClass().getField("menu").get(module);
         Field modesField = menu.getClass().getDeclaredField("modes");
         modesField.setAccessible(true);
         Object current = modesField.get(menu);
         if (current instanceof List<?> list && !list.contains("Corz")) {
            List<String> copy = new java.util.ArrayList<>();

            for (Object item : list) {
               copy.add(String.valueOf(item));
            }

            copy.add("Corz");
            modesField.set(menu, List.copyOf(copy));
            System.out.println("[OctoClient] Purxiy menu options extended with Corz");
         }
      } catch (Throwable ignored) {
      }
   }

   /** Writes the selected RightShift menu style into the bundled Purxiy menu setting. */
   public static void syncMenuStyle(String style) {
      if (!resolve() || style == null) {
         return;
      }

      try {
         ensureCorzOption();
         Object module = Class.forName("dev.purxiy.module.ModuleManager").getField("RSHIFT_MENU").get(null);
         Object menu = module.getClass().getField("menu").get(module);
         if (!style.equals(menu.getClass().getMethod("get").invoke(menu))) {
            setValue(menu, style);
            Class.forName("dev.purxiy.config.ConfigManager").getMethod("save").invoke(null);
         }
      } catch (Throwable failure) {
         System.out.println("[OctoClient] Could not sync the Purxiy menu style: " + failure);
      }
   }

   /** Pushes the menu accent colour into the bundled Purxiy Interface settings. */
   public static void applyAccent(int accentRgb) {
      if (!resolve()) {
         return;
      }

      try {
         Object module = Class.forName("dev.purxiy.module.ModuleManager").getField("INTERFACE").get(null);
         Object accent = module.getClass().getField("accent").get(module);
         setValue(accent, Integer.valueOf(accentRgb | 0xFF000000));
      } catch (Throwable failure) {
         System.out.println("[OctoClient] Could not apply the Purxiy menu accent: " + failure);
      }
   }

   /** Writes the Purxiy settings to purxiy.json after the setup changed colours. */
   public static void saveConfig() {
      if (!resolve()) {
         return;
      }

      try {
         Class.forName("dev.purxiy.config.ConfigManager").getMethod("save").invoke(null);
      } catch (Throwable failure) {
         System.out.println("[OctoClient] Could not save the Purxiy settings: " + failure);
      }
   }

   /** Pushes a custom logo colour into the bundled Purxiy Interface settings. */
   public static void applyLogo(int logoRgb) {
      if (!resolve()) {
         return;
      }

      try {
         Object module = Class.forName("dev.purxiy.module.ModuleManager").getField("INTERFACE").get(null);
         Class<?> type = module.getClass();
         Object logo = type.getField("logo").get(module);
         Object logoColor = type.getField("logoColor").get(module);
         setValue(logo, "Custom");
         setValue(logoColor, Integer.valueOf(logoRgb | 0xFF000000));
      } catch (Throwable failure) {
         System.out.println("[OctoClient] Could not apply the Purxiy logo colour: " + failure);
      }
   }

   private static void setValue(Object setting, Object value) throws Exception {
      for (Method candidate : setting.getClass().getMethods()) {
         if (candidate.getName().equals("set") && candidate.getParameterCount() == 1) {
            candidate.invoke(setting, value);
            return;
         }
      }
   }

   /** Opens or closes the real Purxiy menu. Returns false when Purxiy is not available. */
   // (setup colours are pushed with applyAccent / applyLogo above)
   public static boolean openOrClose(Minecraft client) {
      return openOrClose(client, false);
   }

   /** Opens or closes the real Purxiy menu, optionally directly inside the category screen. */
   public static boolean openOrClose(Minecraft client, boolean startInCategory) {
      if (!resolve()) {
         return false;
      }

      try {
         Screen current = client.gui.screen();
         if (current != null && MENU.equals(current.getClass().getName())) {
            closeOpen.invoke(null);
            return true;
         }

         Object screen;
         if (startInCategory) {
            try {
               screen = menuClass.getConstructor(Screen.class, boolean.class).newInstance(current, true);
            } catch (NoSuchMethodException missingDirectMode) {
               screen = menuClass.getConstructor(Screen.class).newInstance(current);
            }
         } else {
            screen = menuClass.getConstructor(Screen.class).newInstance(current);
         }

         client.gui.setScreen((Screen)screen);
         return true;
      } catch (Throwable failure) {
         System.out.println("[OctoClient] Could not open the Purxiy menu: " + failure);
         return false;
      }
   }
}
