package dev.octoclient.integration.oneconfig;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Turns OneConfig's own Compose themes into card colours for OctoClient's module
 * cards and HUD panels, so a module can look exactly like the Polyfrosted or
 * PolyGlass surface of the OneConfig menu.
 *
 * <p>OneConfig only exposes the palettes through Kotlin interfaces whose colour
 * getters are value-class accessors ({@code getModCardBackground-0d7_KjU}), which
 * plain Java cannot call. Everything here is therefore reflective and optional:
 * without OneConfig, or when a name cannot be resolved, the styles fall back to
 * the client's own glass instead of drawing something wrong.</p>
 */
public final class PolyTheme {
    /** "Whatever theme the composer currently has active", including custom themes. */
    public static final String COMPOSER = "Composer";
    public static final String POLYFROSTED = "Polyfrosted";
    public static final String POLYGLASS = "Polyglass";
    public static final String MINECRAFT = "Minecraft";
    public static final String CATPPUCCIN = "Catppuccin";
    public static final String NORD = "Nord";

    /** Every OneConfig palette offered as a module style, in menu order. */
    public static final List<String> STYLES =
            List.of(POLYFROSTED, POLYGLASS, MINECRAFT, CATPPUCCIN, NORD, COMPOSER);

    private static final String REGISTRY = "org.polyfrost.oneconfig.internal.ui.themes.ThemeRegistry";
    /** Mangled accessors of androidx.compose.ui.graphics.Color (inline class). */
    private static final String CARD_BG = "getModCardBackground-0d7_KjU";
    private static final String BORDER = "getBorderColor-0d7_KjU";
    private static final String TEXT = "getTextColor-0d7_KjU";
    private static final String TEXT_MUTED = "getTextColorSecondary-0d7_KjU";

    /** Resolved palettes, keyed by style plus theme identity so edits re-read. */
    private static final Map<String, int[]> CACHE = new ConcurrentHashMap<>();
    private static final int CACHE_LIMIT = 64;

    private PolyTheme() {
    }

    /** Whether this card style comes from OneConfig rather than OctoClient's own glass. */
    public static boolean isThemeStyle(String style) {
        return style != null && STYLES.contains(style);
    }

    /**
     * How a theme style builds its card surface on top of the palette.
     *
     * <p>OneConfig's Polyfrosted, Polyglass and Composer themes expose almost
     * the same card colour ({@code #59232D32} / {@code #6620232A}), so a flat
     * fill made them indistinguishable. The surface gives each of the three its
     * own treatment while keeping the theme's own tint and rim.</p>
     */
    public enum Surface {
        /** Flat plate in exactly the theme's palette (Minecraft, Catppuccin, Nord). */
        PLATE,
        /** Polyfrosted: matte backdrop frost behind the theme tint. */
        FROSTED,
        /** Polyglass: clear glass with the theme tint and a lit rim. */
        CLEAR,
        /** Composer: the composer palette on the client's smoked glass. */
        SMOKED
    }

    /** Surface treatment of a theme style. */
    public static Surface surface(String style) {
        if (POLYFROSTED.equals(style)) {
            return Surface.FROSTED;
        }
        if (POLYGLASS.equals(style)) {
            return Surface.CLEAR;
        }
        if (COMPOSER.equals(style)) {
            return Surface.SMOKED;
        }
        return Surface.PLATE;
    }

    /**
     * Colours of one style.
     *
     * @return {@code {background, border, text, muted}} as ARGB, or {@code null}
     *         when the style is not a OneConfig palette or OneConfig is absent
     */
    public static int[] colors(String style) {
        if (!isThemeStyle(style)) {
            return null;
        }
        Object theme;
        try {
            theme = resolve(style);
        } catch (Throwable missing) {
            // OneConfig not installed, or an older build without the registry.
            return null;
        }
        if (theme == null) {
            return null;
        }
        String key = style + '|' + theme.getClass().getName() + '|' + name(theme);
        int[] cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        try {
            int[] colors = {
                    argb(theme, CARD_BG), argb(theme, BORDER), argb(theme, TEXT), argb(theme, TEXT_MUTED)
            };
            if (CACHE.size() > CACHE_LIMIT) {
                CACHE.clear();
            }
            CACHE.put(key, colors);
            return colors;
        } catch (Throwable t) {
            // A theme without the expected getters keeps the client's own look.
            return null;
        }
    }

    /**
     * Logs which palettes resolved, once, so a missing OneConfig theme shows up in
     * the client log instead of silently falling back to glass.
     */
    public static void report() {
        StringBuilder line = new StringBuilder("[OctoClient] OneConfig palettes:");
        for (String style : STYLES) {
            int[] colors = colors(style);
            line.append(' ').append(style).append('=');
            line.append(colors == null ? "unavailable" : String.format("#%08X", colors[0]));
        }
        System.out.println(line);
    }

    /** The theme object behind one style: the active one for Composer, else by name. */
    private static Object resolve(String style) throws ReflectiveOperationException {
        Class<?> registry = Class.forName(REGISTRY);
        Object instance = registry.getField("INSTANCE").get(null);
        Object active = registry.getMethod("getActiveTheme$internal").invoke(instance);
        if (COMPOSER.equals(style)) {
            return active;
        }
        if (!(registry.getMethod("getRegistry$internal").invoke(instance) instanceof Iterable<?> themes)) {
            return null;
        }
        boolean activeLight = active != null && lower(name(active)).contains("light");
        // Catppuccin has flavour names instead of Dark/Light; Mocha is its dark set.
        String preferred = CATPPUCCIN.equals(style) ? "mocha" : "dark";
        String fallback = CATPPUCCIN.equals(style) ? "latte" : "light";
        Object best = null;
        Object worst = null;
        Object first = null;
        for (Object theme : themes) {
            String themeName = lower(name(theme));
            if (themeName == null || !themeName.startsWith(lower(style))) {
                continue;
            }
            if (first == null) {
                first = theme;
            }
            String want = activeLight ? fallback : preferred;
            String avoid = activeLight ? preferred : fallback;
            if (themeName.contains(want) && best == null) {
                best = theme;
            } else if (themeName.contains(avoid) && worst == null) {
                worst = theme;
            }
        }
        if (best != null) {
            return best;
        }
        return first != null ? first : worst;
    }

    private static String name(Object theme) {
        try {
            Object value = theme.getClass().getMethod("getName").invoke(theme);
            return value == null ? null : value.toString();
        } catch (Throwable t) {
            return null;
        }
    }

    private static String lower(String value) {
        return value == null ? null : value.toLowerCase(Locale.ROOT);
    }

    /** Compose packs sRGB colours in the high half of the value-class long. */
    private static int argb(Object theme, String getter) throws ReflectiveOperationException {
        long packed = ((Number) theme.getClass().getMethod(getter).invoke(theme)).longValue();
        return (int) (packed >>> 32);
    }
}
