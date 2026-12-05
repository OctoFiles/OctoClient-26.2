package dev.octoclient.integration.oneconfig;

import dev.octoclient.module.settings.ClientSettings;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screens.Screen;
import org.polyfrost.compose.render.PolyColor;
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTheme;

import java.lang.reflect.Method;

/**
 * Keeps OneConfig's normal window look and only changes branding plus the configurable accent.
 *
 * <p>No custom theme is registered any more: an OctoClient theme used to be added to OneConfig's
 * theme registry and forced active on every launch, which left the Themes page pointing at a
 * half-registered theme. Instead the stock Polyfrosted Dark theme stays in charge and OctoClient
 * only supplies the accent colour, so switches, sliders and action buttons are white (or whatever
 * Client Settings → OneConfig Buttons is set to) while the backgrounds stay untouched. A stale
 * saved theme id from an older build is reset once to the stock theme.</p>
 */
public final class OctoConfigTheme {
    private static final String LEGACY_THEME_ID = "octoclient";
    private static final String THEME_NAME = "OctoClient";
    private static final String LOGO_PATH = "assets/octoclient/brand/octoclient-logo.svg";
    private static final String ONE_CONFIG_SCREEN =
            "org.polyfrost.oneconfig.internal.ui.compose.impls.OneConfigUIScreen";

    private static boolean installed;
    private static Screen lastScreen;
    /** Last colour that was logged, so the many tree callbacks do not spam the log. */
    private static int loggedButtonColor = Integer.MIN_VALUE;

    private OctoConfigTheme() {
    }

    /** Called once from the OneConfig config entrypoint. */
    public static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        apply();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Screen screen = client.gui.screen();
            if (screen == lastScreen) {
                return;
            }
            lastScreen = screen;
            if (screen != null && screen.getClass().getName().startsWith(ONE_CONFIG_SCREEN)) {
                restoreStockThemeIfStale();
                syncAccent();
                OctoOneConfig.syncFromClient();
                setVersionLabel();
            }
        });
    }

    /** Rebuilds the accent after any OctoClient setting changes. */
    public static void refresh() {
        if (installed) {
            apply();
        }
    }

    private static void apply() {
        try {
            OneConfigTheme.overrideLogo(LOGO_PATH);
            restoreStockThemeIfStale();
            syncAccent();
            setVersionLabel();
            int button = ClientSettings.oneConfigButtonColor();
            if (button != loggedButtonColor) {
                loggedButtonColor = button;
                System.out.println("[OctoClient] OneConfig buttons: " + Integer.toHexString(button));
            }
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not style the OneConfig window: " + t);
        }
    }

    /**
     * OneConfig can have a theme id from an older OctoClient build saved as active; that theme no
     * longer exists and would leave the Themes page empty, so fall back to the stock theme once.
     */
    private static void restoreStockThemeIfStale() {
        if (!LEGACY_THEME_ID.equals(configuredTheme()) && !danglingCustomTheme()) {
            return;
        }
        try {
            OneConfigTheme.activate(OneConfigTheme.getPOLYFROSTED_DARK());
            System.out.println("[OctoClient] reset the stale OneConfig theme to Polyfrosted Dark");
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not reset the OneConfig theme: " + rootCause(t));
        }
    }

    /**
     * A saved custom theme id whose theme no longer exists would leave OneConfig on its own
     * default palette, which paints the switches and sliders in OneConfig's lilac instead of the
     * configured OctoClient button colour.
     */
    private static boolean danglingCustomTheme() {
        String active = configuredTheme();
        if (!active.startsWith("custom:")) {
            return false;
        }
        String id = active.substring("custom:".length());
        try {
            Class<?> custom = Class.forName("org.polyfrost.oneconfig.internal.ui.themes.CustomThemes");
            Object instance = custom.getField("INSTANCE").get(null);
            Object specs = custom.getMethod("getSpecs").invoke(instance);
            if (specs instanceof java.util.List<?> list) {
                for (Object spec : list) {
                    if (id.equals(spec.getClass().getMethod("getId").invoke(spec))) {
                        return false;
                    }
                }
            }
        } catch (Throwable ignored) {
            // Treat an unreadable custom theme list as missing.
        }
        return true;
    }

    /** OneConfig themes can carry a palette that overrides the global accent on every button. */
    private static void syncAccent() {
        PolyColor color = new PolyColor(ClientSettings.oneConfigButtonColor(), false, 1f);
        try {
            clearPalette("mod-" + LEGACY_THEME_ID);
            clearPalette(LEGACY_THEME_ID);
            Class<?> config = Class.forName("org.polyfrost.oneconfig.internal.ThemeConfig");
            config.getField("accentColor").set(null, color);
            setThemeProperty(config, "accentColor", color);
            try {
                config.getField("paletteAccents").set(null, "");
                setThemeProperty(config, "paletteAccents", "");
            } catch (Throwable ignored) {
                // Older OneConfig builds do not have palette accents.
            }
            Class.forName("org.polyfrost.oneconfig.internal.ui.themes.ProviderKt")
                    .getMethod("updateAccent").invoke(null);
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not sync the OneConfig button color: " + rootCause(t));
        }
        // The config entrypoint runs before OneConfig registers themes.json, so the first save is
        // deliberately deferred until the screen-open sync.
        try {
            Class<?> config = Class.forName("org.polyfrost.oneconfig.internal.ThemeConfig");
            Object instance = config.getField("INSTANCE").get(null);
            config.getMethod("save").invoke(instance);
        } catch (Throwable t) {
            System.err.println("[OctoClient] OneConfig themes.json save deferred: " + rootCause(t));
        }
    }

    /** Sets the serialized property, not only the static field OneConfig reads at runtime. */
    private static void setThemeProperty(Class<?> config, String key, Object value) throws Exception {
        Object instance = config.getField("INSTANCE").get(null);
        if (instance == null) {
            return;
        }
        Method getProperty = config.getSuperclass().getDeclaredMethod("getProperty", String.class);
        getProperty.setAccessible(true);
        Object property = getProperty.invoke(instance, key);
        if (property != null) {
            property.getClass().getMethod("setAs", Object.class).invoke(property, value);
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
            Class.forName("org.polyfrost.oneconfig.internal.ui.themes.ThemeExtrasKt")
                    .getMethod("clearPalette", String.class).invoke(null, id);
        } catch (Throwable ignored) {
            // No palette for that id.
        }
    }

    private static String configuredTheme() {
        try {
            return String.valueOf(Class.forName("org.polyfrost.oneconfig.internal.ThemeConfig")
                    .getField("activeTheme").get(null));
        } catch (Throwable t) {
            return "<unknown>";
        }
    }

    private static void setVersionLabel() {
        try {
            Class<?> controller = Class.forName("org.polyfrost.oneconfig.internal.ui.shell.ShellController");
            Object shared = controller.getMethod("getShared").invoke(null);
            Object session = controller.getMethod("getSession").invoke(shared);
            session.getClass().getMethod("updateVersionLabel", String.class).invoke(session, THEME_NAME);
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not set the OneConfig version label: " + t);
        }
    }
}
