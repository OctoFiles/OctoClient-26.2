package dev.octoclient.integration.oneconfig;

import dev.octoclient.module.settings.ClientSettings;
import java.lang.reflect.Method;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.minecraft.client.gui.screens.Screen;
import org.polyfrost.compose.render.PolyColor;
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTheme;

public final class OctoConfigTheme {
   private static final String LEGACY_THEME_ID = "octoclient";
   private static final String THEME_NAME = "OctoClient";
   private static final String LOGO_PATH = "assets/octoclient/brand/octoclient-logo.svg";
   private static final String ONE_CONFIG_SCREEN = "org.polyfrost.oneconfig.internal.ui.compose.impls.OneConfigUIScreen";
   private static boolean installed;
   private static Screen lastScreen;
   private static int loggedButtonColor = Integer.MIN_VALUE;

   private OctoConfigTheme() {
   }

   public static synchronized void install() {
      if (!installed) {
         installed = true;
         apply();
         ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
            Screen screen = client.gui.screen();
            if (screen != lastScreen) {
               lastScreen = screen;
               if (screen != null && screen.getClass().getName().startsWith("org.polyfrost.oneconfig.internal.ui.compose.impls.OneConfigUIScreen")) {
                  restoreStockThemeIfStale();
                  syncAccent();
                  OctoOneConfig.syncFromClient();
                  setVersionLabel();
               }
            }
         });
      }
   }

   public static void refresh() {
      if (installed) {
         apply();
      }
   }

   private static void apply() {
      try {
         OneConfigTheme.overrideLogo("assets/octoclient/brand/octoclient-logo.svg");
         restoreStockThemeIfStale();
         syncAccent();
         setVersionLabel();
         int button = ClientSettings.oneConfigButtonColor();
         if (button != loggedButtonColor) {
            loggedButtonColor = button;
            System.out.println("[OctoClient] OneConfig buttons: " + Integer.toHexString(button));
         }
      } catch (Throwable var1) {
         System.err.println("[OctoClient] could not style the OneConfig window: " + var1);
      }
   }

   private static void restoreStockThemeIfStale() {
      if ("octoclient".equals(configuredTheme()) || danglingCustomTheme()) {
         try {
            OneConfigTheme.activate(OneConfigTheme.getPOLYFROSTED_DARK());
            System.out.println("[OctoClient] reset the stale OneConfig theme to Polyfrosted Dark");
         } catch (Throwable var1) {
            System.err.println("[OctoClient] could not reset the OneConfig theme: " + rootCause(var1));
         }
      }
   }

   private static boolean danglingCustomTheme() {
      String active = configuredTheme();
      if (!active.startsWith("custom:")) {
         return false;
      } else {
         String id = active.substring("custom:".length());

         try {
            Class<?> custom = Class.forName("org.polyfrost.oneconfig.internal.ui.themes.CustomThemes");
            Object instance = custom.getField("INSTANCE").get(null);
            Object specs = custom.getMethod("getSpecs").invoke(instance);
            if (specs instanceof List) {
               for (Object spec : (List)specs) {
                  if (id.equals(spec.getClass().getMethod("getId").invoke(spec))) {
                     return false;
                  }
               }
            }
         } catch (Throwable var8) {
         }

         return true;
      }
   }

   private static void syncAccent() {
      PolyColor color = new PolyColor(ClientSettings.oneConfigButtonColor(), false, 1.0F);

      try {
         clearPalette("mod-octoclient");
         clearPalette("octoclient");
         Class<?> config = Class.forName("org.polyfrost.oneconfig.internal.ThemeConfig");
         config.getField("accentColor").set(null, color);
         setThemeProperty(config, "accentColor", color);

         try {
            config.getField("paletteAccents").set(null, "");
            setThemeProperty(config, "paletteAccents", "");
         } catch (Throwable var4) {
         }

         Class<?> provider;
         try {
            provider = Class.forName("org.polyfrost.design.ui.internal.themes.ProviderKt");
         } catch (ClassNotFoundException ignored) {
            provider = Class.forName("org.polyfrost.oneconfig.internal.ui.themes.ProviderKt");
         }
         provider.getMethod("updateAccent").invoke(null);
      } catch (Throwable var5) {
         System.err.println("[OctoClient] could not sync the OneConfig button color: " + rootCause(var5));
      }

      try {
         Class<?> config = Class.forName("org.polyfrost.oneconfig.internal.ThemeConfig");
         Object instance = config.getField("INSTANCE").get(null);
         config.getMethod("save").invoke(instance);
      } catch (Throwable var3) {
         System.err.println("[OctoClient] OneConfig themes.json save deferred: " + rootCause(var3));
      }
   }

   private static void setThemeProperty(Class<?> config, String key, Object value) throws Exception {
      Object instance = config.getField("INSTANCE").get(null);
      if (instance != null) {
         Method getProperty = config.getSuperclass().getDeclaredMethod("getProperty", String.class);
         getProperty.setAccessible(true);
         Object property = getProperty.invoke(instance, key);
         if (property != null) {
            property.getClass().getMethod("setAs", Object.class).invoke(property, value);
         }
      }
   }

   private static String rootCause(Throwable t) {
      Throwable cause = t;

      while (cause.getCause() != null) {
         cause = cause.getCause();
      }

      return cause.getClass().getName() + ": " + cause.getMessage();
   }

   private static void clearPalette(String id) {
      try {
         Class.forName("org.polyfrost.oneconfig.internal.ui.themes.ThemeExtrasKt").getMethod("clearPalette", String.class).invoke(null, id);
      } catch (Throwable var2) {
      }
   }

   private static String configuredTheme() {
      try {
         return String.valueOf(Class.forName("org.polyfrost.oneconfig.internal.ThemeConfig").getField("activeTheme").get(null));
      } catch (Throwable var1) {
         return "<unknown>";
      }
   }

   private static void setVersionLabel() {
      try {
         Class<?> controller = Class.forName("org.polyfrost.oneconfig.internal.ui.shell.ShellController");
         Object shared = controller.getMethod("getShared").invoke(null);
         Object session = controller.getMethod("getSession").invoke(shared);
         session.getClass().getMethod("updateVersionLabel", String.class).invoke(session, "OctoClient");
      } catch (Throwable var3) {
         System.err.println("[OctoClient] could not set the OneConfig version label: " + var3);
      }
   }
}
