package dev.octoclient.module.settings;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.ModeSetting;

import java.util.List;

/** Client-wide dashboard settings. */
public class ClientSettings extends Module {
    /** Style value for the dark frosted glass card look (Module/Card Style). */
    public static final String STYLE_FROSTED = "Dark Frosted Glass";
    /**
     * Card styles that borrow one of OneConfig's own Compose themes, so a card
     * can match the RightShift menu surface (Polyfrosted, PolyGlass, ...) or the
     * theme the composer currently has active.
     */
    public static final java.util.List<String> THEME_STYLES =
            dev.octoclient.integration.oneconfig.PolyTheme.STYLES;
    /** Every card style the module settings offer, in menu order. */
    public static final java.util.List<String> CARD_STYLES = java.util.stream.Stream
            .concat(java.util.stream.Stream.of("Glass", "Clear", STYLE_FROSTED, "Solid"), THEME_STYLES.stream())
            .toList();
    /** Corner shape values shared by the module and client shape settings. */
    public static final String SHAPE_ROUNDED = "Rounded";
    public static final String SHAPE_SQUARE = "Square";
    /** Default tint of the dashboard glass sheet (RGB). */
    private static final int DEFAULT_DASHBOARD_COLOR = 0x9AA1BC;
    /** UI typeface choices: the client's smooth TTF plus every Minecraft face. */
    public static final String FONT_SEGOE = "Segoe UI";
    public static final String FONT_VANILLA = "Vanilla";
    public static final String FONT_BOLD = "Bold";
    public static final String FONT_ITALIC = "Italic";
    public static final String FONT_BOLD_ITALIC = "Bold Italic";
    public static final String FONT_GALACTIC = "Galactic";
    public static final String FONT_ILLAGERALT = "Illageralt";

    private static ClientSettings instance;

    private final ColorSetting accent = new ColorSetting("Accent Color", "UI accent color", 0xFFE2E8F0);
    /** Typeface for every dashboard and HUD label; see {@link dev.octoclient.util.UiFonts}. */
    private final ModeSetting uiFont = new ModeSetting("Font",
            "Typeface for dashboard and HUD text", FONT_SEGOE,
            List.of(FONT_SEGOE, FONT_VANILLA, FONT_BOLD, FONT_ITALIC, FONT_BOLD_ITALIC,
                    FONT_GALACTIC, FONT_ILLAGERALT));
    private final NumberSetting animationSpeed = new NumberSetting("Animation Speed",
            "How fast UI animations settle", 1.0, 0.3, 2.5, 0.1);
    /**
     * Writes into every module's own Radius setting. Per-module sliders keep
     * working afterwards; this one is the "round everything at once" control.
     */
    private final NumberSetting allRadius = new NumberSetting("Module Radius",
            "Corner rounding applied to every module at once", 12, 0, 24, 1);
    private final NumberSetting buttonRadius = new NumberSetting("Button Roundness",
            "Corner radius for Minecraft menu buttons", 0, 0, 24, 1);
    private final NumberSetting dashboardScale = new NumberSetting("Client Size",
            "Scale the in-game OctoClient dashboard", 1.0, 0.6, 1.0, 0.05);
    private final BooleanSetting tooltips = new BooleanSetting("Tooltips", "Show hover tooltips", true);
    /** Strength of the frost behind the dashboard, 0..1 (slider in the inspector). */
    private final NumberSetting blurStrength = new NumberSetting("Blur Strength",
            "How strongly the dashboard frosts the scene behind it", 0.5, 0.0, 1.0, 0.05);
    private final BooleanSetting noBackground =
            new BooleanSetting("No Background", "Hide backgrounds on all HUD elements", false);
    private final BooleanSetting dashboardBackground = new BooleanSetting("Dashboard Background",
            "Show the sheet behind the dashboard", true);
    /** Flat dark surfaces (off) or the refractive liquid glass look (on). */
    private final BooleanSetting liquidGlass = new BooleanSetting("Liquid Glass",
            "Render dashboard rows and panels as liquid glass instead of flat panels", true);
    /**
     * Refraction on the in-world HUD. Off by default: the HUD redraws every
     * frame, and the refractive path needs a full-frame copy per refresh, which
     * is a pipeline stall on Vulkan. Screens keep their glass either way.
     */
    private final BooleanSetting hudRefraction = new BooleanSetting("HUD Refraction",
            "Refractive HUD panels in the world (costs a full-frame copy per frame)", false);
    /**
     * Panel look of the in-world HUD. Fast draws one quad per element, Glass the
     * full layered sheet. The HUD redraws every frame, so this is the largest
     * single lever on HUD cost; screens keep their glass either way.
     */
    private final ModeSetting hudStyle = new ModeSetting("HUD Style",
            "In-world HUD panels: Fast (one quad) or Glass (layered sheet)",
            "Fast", List.of("Fast", "Glass"));
    /** Background sheet style; Frosted reuses the dark-glassmorphism look. */
    private final ModeSetting dashboardStyle = new ModeSetting("Dashboard Style",
            "Dashboard background: glass, clear, dark frosted glass or solid",
            "Glass", CARD_STYLES);
    private final ColorSetting dashboardColor = new ColorSetting("Background Color",
            "Tint of the dashboard glass sheet", 0xFF000000 | DEFAULT_DASHBOARD_COLOR);
    private final BooleanSetting clearMultiplayerBackground = new BooleanSetting("Clear Multiplayer Background",
            "Keep the multiplayer menu panorama clear instead of blurred", false);
    private final ModeSetting moduleStyle = new ModeSetting("Module Style",
            "Default card look: glass, clear outline, dark frosted glass, solid panel "
                    + "or a OneConfig theme (Polyfrosted, PolyGlass, ...)",
            "Glass", CARD_STYLES);
    /**
     * Writes one style into every module card and HUD panel at once. The
     * per-module Card Style settings keep working afterwards, exactly like the
     * global radius slider.
     */
    private final ModeSetting allModulesStyle = new ModeSetting("All Module Styles",
            "Card style applied to every module at once", "Default",
            java.util.stream.Stream.concat(java.util.stream.Stream.of("Default"), CARD_STYLES.stream())
                    .toList());
    /** Makes the modules follow the RightShift menu's own sheet style. */
    private final BooleanSetting matchMenuStyle = new BooleanSetting("Match Menu Style",
            "Modules and HUD panels take the RightShift menu's own background style", false);
    /** Forces every module card and HUD panel square without touching saved radii. */
    private final ModeSetting moduleShape = new ModeSetting("Module Corners",
            "Square or rounded module cards and HUD panels", SHAPE_ROUNDED,
            List.of(SHAPE_ROUNDED, SHAPE_SQUARE));
    /** Corner shape of the dashboard window itself. */
    private final ModeSetting clientShape = new ModeSetting("Client Corners",
            "Square or rounded dashboard window", SHAPE_ROUNDED,
            List.of(SHAPE_ROUNDED, SHAPE_SQUARE));
    private final NumberSetting cardWidth = new NumberSetting("Card Width",
            "Width of every dashboard card", 1.0, 0.6, 1.0, 0.05);
    private final ModeSetting settingsPresentation = new ModeSetting("Module Settings",
            "Open module settings in the inspector panel or inline accordion", "Popup", List.of("Popup", "Accordion"));
    /** Reopen the dashboard on the tab, scroll position and search it was closed with. */
    private final BooleanSetting rememberMenuState = new BooleanSetting("Remember Menu",
            "Reopen the dashboard where you left it: same tab, scroll position and search", true);
    /** Backdrop of the RightShift menu: the frosted game view or an animated scene. */
    private final ModeSetting menuBackground = new ModeSetting("Menu Background",
            "RightShift menu backdrop: frosted game, Aurora, Stars or both",
            "Blur", List.of("Blur", "Aurora", "Stars", "Aurora + Stars"));

    /*
     * Render budget. The glass path is the only per-frame cost the client owns,
     * so its levers are exposed instead of being hardcoded: how often the frame
     * copy is taken, how many taps the frost samples, how wide that frost is and
     * how quickly the frame counter follows the real rate.
     */

    /** How often the frame copy behind glass panels is taken. */
    private final ModeSetting glassRefresh = new ModeSetting("Glass Refresh",
            "How often the backdrop behind glass panels is re-copied; a slower refresh costs less",
            "Every 2nd Frame", List.of("Every Frame", "Every 2nd Frame", "Every 3rd Frame"));
    /** Tap count of the dashboard frost, as a fraction of the full disc. */
    private final ModeSetting blurQuality = new ModeSetting("Blur Quality",
            "Backdrop frost quality: High samples the full disc, Low is the cheapest",
            "High", List.of("High", "Medium", "Low"));
    /** Multiplier on the dashboard frost radius. */
    private final NumberSetting blurRadius = new NumberSetting("Blur Radius",
            "Radius of the dashboard frost; a wider frost costs more", 1.0, 0.2, 2.5, 0.1);
    /** Averaging window of the HUD frame counter. */
    private final ModeSetting fpsAveraging = new ModeSetting("FPS Averaging",
            "How quickly the HUD frame counter follows the real frame rate",
            "Normal (500 ms)", List.of("Fast (250 ms)", "Normal (500 ms)", "Smooth (1000 ms)"));

    /*
     * OneConfig button accent. The window background stays on OneConfig's normal
     * theme; only the buttons/toggles use this configurable color (white by default).
     */
    private final ColorSetting oneConfigButtonColor = new ColorSetting("OneConfig Buttons",
            "Color for OneConfig buttons and toggles (white by default)", 0xFFFFFFFF);

    /** Last value pushed to the modules; {@code -1} until the first sync. */
    private double pushedRadius = -1;
    /** Last all-modules style pushed out; {@code null} until the first sync. */
    private String pushedModuleStyle;

    public ClientSettings() {
        super("Client Settings", "Dashboard appearance and behavior", 'D');
        addSetting(accent);
        addSetting(uiFont);
        addSetting(animationSpeed);
        addSetting(allRadius);
        addSetting(buttonRadius);
        addSetting(dashboardScale);
        addSetting(tooltips);
        addSetting(blurStrength);
        addSetting(noBackground);
        addSetting(dashboardBackground);
        addSetting(liquidGlass);
        addSetting(hudRefraction);
        addSetting(hudStyle);
        addSetting(dashboardStyle);
        addSetting(dashboardColor);
        addSetting(clearMultiplayerBackground);
        addSetting(moduleStyle);
        addSetting(allModulesStyle);
        addSetting(matchMenuStyle);
        addSetting(moduleShape);
        addSetting(clientShape);
        addSetting(cardWidth);
        addSetting(settingsPresentation);
        addSetting(rememberMenuState);
        addSetting(menuBackground);
        addSetting(glassRefresh);
        addSetting(blurQuality);
        addSetting(blurRadius);
        addSetting(fpsAveraging);
        addSetting(oneConfigButtonColor);
        instance = this;
    }

    public ColorSetting accentSetting() {
        return accent;
    }

    /** Selected UI typeface name, one of the {@code FONT_*} constants. */
    public static String uiFontName() {
        return instance == null ? FONT_SEGOE : instance.uiFont.getValue();
    }

    /** Accent color without alpha for fills. */
    public static int accentRgb() {
        if (instance == null) {
            return 0xE2E8F0;
        }
        return instance.accent.getRgb();
    }

    public static float animationSpeed() {
        if (instance == null) {
            return 1.0f;
        }
        return instance.animationSpeed.getFloat();
    }

    public static int buttonRadius() {
        return instance == null ? 0 : instance.buttonRadius.getInt();
    }

    public static float dashboardScale() {
        return instance == null ? 1f : instance.dashboardScale.getFloat();
    }

    public static boolean clearMultiplayerBackground() {
        return instance != null && instance.clearMultiplayerBackground.isEnabled();
    }

    /** Restore tab, scroll and search of the previous dashboard session. */
    public static boolean rememberMenuState() {
        return instance == null || instance.rememberMenuState.isEnabled();
    }

    public static boolean tooltipsEnabled() {
        return instance != null && instance.tooltips.isEnabled();
    }

    public static boolean noBackgroundEnabled() {
        return instance != null && instance.noBackground.isEnabled();
    }

    /** When off the dashboard drops the glass sheet and its chrome washes. */
    public static boolean dashboardBackgroundEnabled() {
        return instance == null || instance.dashboardBackground.isEnabled();
    }

    /** Sheet look behind the dashboard: Glass, Clear, Dark Frosted Glass or Solid. */
    /** True when the dashboard should draw its surfaces as liquid glass. */
    public static boolean liquidGlassEnabled() {
        return instance != null && instance.liquidGlass.isEnabled();
    }

    /** True when in-world HUD panels may use the refractive path (off by default). */
    public static boolean hudRefractionEnabled() {
        return instance != null && instance.hudRefraction.isEnabled();
    }

    /** True when HUD panels should be a single flat quad instead of a glass sheet. */
    public static boolean hudStyleFast() {
        return instance == null || "Fast".equals(instance.hudStyle.getValue());
    }

    /** The accent colour setting, presented as the inspector's Accent Theme row. */
    public static ColorSetting accentThemeSetting() {
        return instance == null ? null : instance.accent;
    }

    /** The blur strength setting, shown in the inspector's OPTIONS group. */
    public static NumberSetting blurStrengthSetting() {
        return instance == null ? null : instance.blurStrength;
    }

    /** Frost strength behind the dashboard, 0..1. */
    public static float blurStrength() {
        return instance == null ? 0.5f : instance.blurStrength.getFloat();
    }

    /** Dev helper: force the liquid glass look on or off (used by captures). */
    public static void forceLiquidGlass(boolean on) {
        if (instance != null && instance.liquidGlass.isEnabled() != on) {
            instance.liquidGlass.toggle();
        }
    }

    public static String dashboardStyle() {
        return instance == null ? "Glass" : instance.dashboardStyle.getValue();
    }

    /** Tint of the dashboard glass sheet, RGB only. */
    public static int dashboardColorRgb() {
        if (instance == null) {
            return DEFAULT_DASHBOARD_COLOR;
        }
        return instance.dashboardColor.getRgb() & 0xFFFFFF;
    }

    /** True when all module cards and HUD panels should have square corners. */
    public static boolean modulesSquare() {
        return instance != null && SHAPE_SQUARE.equals(instance.moduleShape.getValue());
    }

    /** Corner radius of the dashboard window and its side/inspector panels. */
    public static float clientRadius() {
        return instance != null && SHAPE_SQUARE.equals(instance.clientShape.getValue()) ? 0f : 22f;
    }

    /** Width factor applied to every dashboard card (1.0 = full column). */
    public static float cardWidthScale() {
        if (instance == null) {
            return 1f;
        }
        return instance.cardWidth.getFloat();
    }

    /** Global dashboard card style: Glass, Clear or Solid. */
    public static String moduleStyle() {
        if (instance == null) {
            return "Glass";
        }
        return instance.moduleStyle.getValue();
    }

    /** True when every module should borrow the RightShift menu's sheet style. */
    public static boolean matchMenuStyle() {
        return instance != null && instance.matchMenuStyle.isEnabled();
    }

    /** RightShift menu backdrop: Blur, Aurora, Stars or Aurora + Stars. */
    public static String menuBackground() {
        return instance == null ? "Blur" : instance.menuBackground.getValue();
    }

    /** 1, 2 or 3: refresh the glass backdrop copy every Nth frame. */
    public static int glassRefreshInterval() {
        if (instance == null) {
            return 2;
        }
        return switch (instance.glassRefresh.getValue()) {
            case "Every Frame" -> 1;
            case "Every 3rd Frame" -> 3;
            default -> 2;
        };
    }

    /** Fraction of the full frost disc that is sampled: 1.0, 0.6 or 0.35. */
    public static float blurQualityScale() {
        if (instance == null) {
            return 1f;
        }
        return switch (instance.blurQuality.getValue()) {
            case "Low" -> 0.35f;
            case "Medium" -> 0.6f;
            default -> 1f;
        };
    }

    /** Multiplier applied to the dashboard frost radius. */
    public static float blurRadiusScale() {
        return instance == null ? 1f : instance.blurRadius.getFloat();
    }

    /** Averaging window of the HUD frame counter, in milliseconds. */
    public static int fpsWindowMillis() {
        if (instance == null) {
            return 500;
        }
        return switch (instance.fpsAveraging.getValue()) {
            case "Fast (250 ms)" -> 250;
            case "Smooth (1000 ms)" -> 1000;
            default -> 500;
        };
    }

    public static boolean popupSettingsEnabled() {
        return instance != null && instance.settingsPresentation.getValue().equals("Popup");
    }

    /** Button/toggle color of the bundled OneConfig window, packed ARGB. */
    public static int oneConfigButtonColor() {
        return instance == null ? 0xFFFFFFFF : instance.oneConfigButtonColor.getValue();
    }


    /**
     * Style currently shown as the applied one; {@code Default} means every module
     * keeps its own Card Style.
     */
    public static String appliedModuleStyle() {
        return instance == null ? "Default" : instance.allModulesStyle.getValue();
    }

    /**
     * Applies one card style to every module card and HUD panel at once.
     *
     * <p>This is what the style picker calls. It writes the global setting first so
     * the menu reads back the chosen style, then pushes it into the modules right
     * away - the per-tick sync would also do it, but a preview has to be live.</p>
     */
    public static void applyModuleStyle(String style) {
        if (instance == null || style == null) {
            return;
        }
        instance.allModulesStyle.select(style);
        instance.pushedModuleStyle = style;
        for (Module module : ModuleManager.get().getModules()) {
            if (module == instance) {
                continue;
            }
            module.setCardStyle(style);
        }
        dev.octoclient.config.ConfigManager.save();
    }

    /**
     * Copies the all-modules style into every module when the user changes it.
     *
     * <p>Like the radius sync, the first call only records the loaded value, so a
     * launch never overwrites the per-module styles saved in the config.</p>
     */
    public static void syncModuleStyle() {
        if (instance == null) {
            return;
        }
        String value = instance.allModulesStyle.getValue();
        if (instance.pushedModuleStyle == null) {
            instance.pushedModuleStyle = value;
            return;
        }
        if (value.equals(instance.pushedModuleStyle)) {
            return;
        }
        instance.pushedModuleStyle = value;
        for (Module module : ModuleManager.get().getModules()) {
            if (module == instance) {
                continue;
            }
            module.setCardStyle(value);
        }
    }

    /**
     * Applies the global radius to every module when the user moves it.
     *
     * <p>The first call only records the loaded value: otherwise every launch
     * would flatten the per-module radii that were saved to the config. After
     * that, a changed value is copied into all modules — including this one.</p>
     */
    public static void syncGlobalRadius() {
        if (instance == null) {
            return;
        }
        double value = instance.allRadius.getSnapped();
        if (instance.pushedRadius < 0) {
            instance.pushedRadius = value;
            return;
        }
        if (Math.abs(value - instance.pushedRadius) < 1.0e-6) {
            return;
        }
        instance.pushedRadius = value;
        for (Module module : ModuleManager.get().getModules()) {
            if (module == instance) {
                continue;
            }
            module.roundness().setRaw(value);
        }
    }
}
