package dev.octoclient.module.settings;

import androidx.compose.runtime.MutableIntState;
import androidx.compose.runtime.SnapshotIntStateKt;
import dev.octoclient.config.ConfigManager;
import dev.octoclient.integration.oneconfig.PolyTheme;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.Setting;
import dev.octoclient.module.setting.TextSetting;
import dev.octoclient.ui.CustomMenuImage;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;

public class ClientSettings extends Module {
   public static final String STYLE_FROSTED = "Dark Frosted Glass";
   public static final List<String> THEME_STYLES = PolyTheme.STYLES;
   public static final List<String> CARD_STYLES = Stream.concat(Stream.of("Glass", "Clear", "Dark Frosted Glass", "Solid"), THEME_STYLES.stream()).toList();
   public static final String SHAPE_ROUNDED = "Rounded";
   public static final String SHAPE_SQUARE = "Square";
   private static final int DEFAULT_DASHBOARD_COLOR = 10133948;
   private static final MutableIntState SETTINGS_REVISION = SnapshotIntStateKt.mutableIntStateOf(0);
   public static final String FONT_SEGOE = "Segoe UI";
   public static final String FONT_VANILLA = "Vanilla";
   public static final String FONT_BOLD = "Bold";
   public static final String FONT_ITALIC = "Italic";
   public static final String FONT_BOLD_ITALIC = "Bold Italic";
   public static final String FONT_GALACTIC = "Galactic";
   public static final String FONT_ILLAGERALT = "Illageralt";
   private static ClientSettings instance;
   private final ColorSetting accent = new ColorSetting("Accent Color", "UI accent color", -1906448);
   private final ColorSetting moduleColor = new ColorSetting("Module Color", "Accent color for every HUD module", -4907020);
   private final BooleanSetting hudTextColorEnabled = new BooleanSetting("Custom HUD Text Color", "Use one custom text color for every HUD module", true);
   private final ColorSetting hudTextColor = new ColorSetting("HUD Text Color", "Text color for every HUD module", -1);
   private final BooleanSetting hudIcons = new BooleanSetting("HUD Icons", "Show the icon on HUD modules", false);
   private final BooleanSetting hudModuleBackground = new BooleanSetting("HUD Background", "Show a background behind HUD modules", true);
   private final ModeSetting uiFont = new ModeSetting(
      "Font", "Typeface for dashboard and HUD text", "Segoe UI", List.of("Segoe UI", "Vanilla", "Bold", "Italic", "Bold Italic", "Galactic", "Illageralt")
   );
   private final ModeSetting moduleFont = new ModeSetting(
      "Module Font", "Typeface for every module in the RightShift menu (Default = Inter)", "Default", List.of("Default", "Segoe UI", "Vanilla", "Bold", "Italic", "Bold Italic", "Galactic", "Illageralt")
   );
   private final ModeSetting hudFont = new ModeSetting(
      "HUD Font", "Typeface for every in-game HUD module (Default = Inter)", "Default", List.of("Default", "Segoe UI", "Vanilla", "Bold", "Italic", "Bold Italic", "Galactic", "Illageralt")
   );
   private final NumberSetting textThickness = new NumberSetting(
      "Text Thickness", "Stroke thickness of every text: 0 is normal, higher is thicker, lower is thinner", 0.0, -2.0, 4.0, 0.05
   );
   private final NumberSetting animationSpeed = new NumberSetting("Animation Speed", "How fast UI animations settle", 1.0, 0.3, 2.5, 0.1);
   private final NumberSetting allRadius = new NumberSetting("Module Radius", "Corner rounding applied to every module at once", 12.0, 0.0, 24.0, 1.0);
   private final NumberSetting buttonRadius = new NumberSetting("Button Roundness", "Corner radius for Minecraft menu buttons", 0.0, 0.0, 24.0, 1.0);
   private final NumberSetting dashboardScale = new NumberSetting("Client Size", "Scale the in-game OctoClient dashboard", 0.85, 0.6, 1.0, 0.05);
   private final BooleanSetting tooltips = new BooleanSetting("Tooltips", "Show hover tooltips", true);
   private final NumberSetting blurStrength = new NumberSetting("Blur Strength", "How strongly the dashboard frosts the scene behind it", 0.5, 0.0, 1.0, 0.05);
   private final BooleanSetting dashboardBackground = new BooleanSetting("Dashboard Background", "Show the sheet behind the dashboard", true);
   private final BooleanSetting liquidGlass = new BooleanSetting(
      "Liquid Glass", "Render dashboard rows and panels as liquid glass instead of flat panels", true
   );
   private final BooleanSetting hudRefraction = new BooleanSetting(
      "HUD Refraction", "Refractive HUD panels in the world (costs a full-frame copy per frame)", false
   );
   public static final String HUD_BG_CLEAR = "Clear";
   public static final String HUD_BG_FROSTED = "Frosted Glass";
   public static final String HUD_BG_NORISK = "No Risk";
   private final ModeSetting hudBackground = new ModeSetting(
      "HUD Background",
      "Background of every in-game HUD element: clear glass, frosted glass or the flat No Risk panels",
      "Clear",
      List.of("Clear", "Frosted Glass", "No Risk")
   );
   private final ModeSetting dashboardStyle = new ModeSetting(
      "Dashboard Style", "Dashboard background: glass, clear, dark frosted glass or solid", "Glass", CARD_STYLES
   );
   private final ColorSetting dashboardColor = new ColorSetting("Background Color", "Tint of the dashboard glass sheet", -6643268);
   private final BooleanSetting clearMultiplayerBackground = new BooleanSetting(
      "Clear Multiplayer Background", "Keep the multiplayer menu panorama clear instead of blurred", false
   );
   private final ModeSetting moduleStyle = new ModeSetting(
      "Module Style",
      "Default card look: glass, clear outline, dark frosted glass, solid panel or a OneConfig theme (Polyfrosted, PolyGlass, ...)",
      "Glass",
      CARD_STYLES
   );
   private final ModeSetting allModulesStyle = new ModeSetting(
      "All Module Styles", "Card style applied to every module at once", "Default", Stream.concat(Stream.of("Default"), CARD_STYLES.stream()).toList()
   );
   private final BooleanSetting matchMenuStyle = new BooleanSetting(
      "Match Menu Style", "Modules and HUD panels take the RightShift menu's own background style", false
   );
   private final ModeSetting moduleShape = new ModeSetting(
      "Module Corners", "Square or rounded module cards and HUD panels", "Rounded", List.of("Rounded", "Square")
   );
   private final ModeSetting clientShape = new ModeSetting("Client Corners", "Square or rounded dashboard window", "Rounded", List.of("Rounded", "Square"));
   private final NumberSetting cardWidth = new NumberSetting("Card Width", "Width of every dashboard card", 1.0, 0.6, 1.0, 0.05);
   private final ModeSetting settingsPresentation = new ModeSetting(
      "Module Settings", "Open module settings in the inspector panel or inline accordion", "Popup", List.of("Popup", "Accordion")
   );
   private final NumberSetting menuWidth = new NumberSetting("Menu Width", "Width of the RightShift menu as a share of the screen", 0.84, 0.4, 1.0, 0.02);
   private final NumberSetting menuHeight = new NumberSetting("Menu Height", "Height of the RightShift menu as a share of the screen", 0.94, 0.4, 1.0, 0.02);
   private final NumberSetting menuSize = new NumberSetting(
      "Menu Size", "Size of the RightShift menu in every menu style (OctoClient, Purxiy, Purxiy Screen and Herium)", 1.15, 0.5, 1.5, 0.05
   );
   public static final String RSHIFT_OCTOCLIENT = "OctoClient";
   public static final String RSHIFT_PURXIY = "Purxiy";
   public static final String RSHIFT_PURXIY_SCREEN = "Purxiy Screen";
   public static final String RSHIFT_HERIUM = "Herium";
   public static final String RSHIFT_CORZ = "Corz";
   public static final List<String> RSHIFT_MENU_STYLES = List.of(RSHIFT_OCTOCLIENT, RSHIFT_PURXIY, RSHIFT_PURXIY_SCREEN, RSHIFT_HERIUM, RSHIFT_CORZ);
   private final ModeSetting rshiftMenu = new ModeSetting(
      "RShift Menu", "Choose which RightShift menu opens", RSHIFT_CORZ, RSHIFT_MENU_STYLES
   );
   private final ModeSetting menuSidebarPosition = new ModeSetting(
      "Sidebar Position", "Position of the RightShift menu navigation bar", "Left", List.of("Left", "Right", "Top", "Bottom")
   );
   private final NumberSetting menuSidebarGap = new NumberSetting(
      "Sidebar Spacing", "Space between the navigation bar and the selected page", 14.0, 0.0, 48.0, 1.0
   );
   private final BooleanSetting rememberMenuState = new BooleanSetting(
      "Remember Menu", "Reopen the dashboard where you left it: same tab, scroll position and search", true
   );
   private final BooleanSetting modulePreview = new BooleanSetting(
      "Module Preview",
      "Hold the mouse on a visual module in the RightShift menu to preview it in your world and hide the menu. Off turns the preview off.",
      true
   );
   private final ModeSetting menuBackground = new ModeSetting(
      "Menu Background",
      "RightShift menu backdrop: keep the game clear, frost it, fill one color or use liquid glass",
      "Clear",
      List.of("Clear", "Frosted Glass", "One Color", "Liquid Glass")
   );
   private final ColorSetting menuBackgroundColor = new ColorSetting(
      "Background Color", "Fill color of the One Color menu backdrop", -15132390
   );
   private final ColorSetting buttonColor = new ColorSetting(
      "Menu Button Color", "Fill color of the main menu buttons", -15132390
   );
   private final ColorSetting menuButtonAccent = new ColorSetting(
      "RShift Button Color", "Fill color of the toggle switches and active chips in the RightShift menu", -1643019
   );
   private final ColorSetting logoColor = new ColorSetting(
      "Logo Color", "Color of the OctoClient logo inside the Right Shift menu", -1
   );
   private final ColorSetting mainMenuBackgroundColor = new ColorSetting(
      "Menu Background Color", "Solid color behind the main menu when no picture is set", -15987187
   );
   private final ColorSetting menuTextColor = new ColorSetting(
      "Menu Text Color", "Color of the main menu labels and the wordmark", -1051656
   );
   private final TextSetting menuTitle = new TextSetting(
      "Menu Title", "Word under the logo on the main menu", "OCTOCLIENT", 24
   );
   private final ModeSetting soundMode = new ModeSetting(
      "Client Sounds",
      "Sound only in the RightShift menu: off, the 67Client clicks or Minecraft clicks",
      "67Client",
      List.of("None", "67Client", "Minecraft")
   );
   private final TextSetting mainMenuImage = new TextSetting(
      "Main Menu Picture", "Full path of a PNG or JPG behind the title screen. Empty turns it off.", "", 260
   );
   private final TextSetting rshiftMenuImage = new TextSetting(
      "RShift Menu Picture", "Full path of a PNG drawn inside the RightShift menu. Empty turns it off.", "", 260
   );
   private final TextSetting singleplayerMenuImage = new TextSetting(
      "Singleplayer Menu Picture", "Full path of a PNG or JPG behind the singleplayer screens. Empty uses the main menu picture.", "", 260
   );
   private final TextSetting multiplayerMenuImage = new TextSetting(
      "Multiplayer Menu Picture", "Full path of a PNG or JPG behind the multiplayer screens. Empty uses the main menu picture.", "", 260
   );
   private final TextSetting optionsMenuImage = new TextSetting(
      "Options Menu Picture", "Full path of a PNG or JPG behind the options screens. Empty uses the main menu picture.", "", 260
   );
   private final ActionSetting importMainMenuImage = new ActionSetting(
      "Import Main Menu Picture", "Pick a PNG or JPG that is drawn behind the title screen", "Choose picture...", () -> CustomMenuImage.pickAndImport("main-menu")
   );
   private final ActionSetting importSingleplayerMenuImage = new ActionSetting(
      "Import Singleplayer Picture", "Pick a PNG or JPG for the singleplayer screens", "Choose picture...", () -> CustomMenuImage.pickAndImport("singleplayer-menu")
   );
   private final ActionSetting importMultiplayerMenuImage = new ActionSetting(
      "Import Multiplayer Picture", "Pick a PNG or JPG for the multiplayer screens", "Choose picture...", () -> CustomMenuImage.pickAndImport("multiplayer-menu")
   );
   private final ActionSetting importOptionsMenuImage = new ActionSetting(
      "Import Options Picture", "Pick a PNG or JPG for the options screens", "Choose picture...", () -> CustomMenuImage.pickAndImport("options-menu")
   );
   private final ActionSetting importRshiftMenuImage = new ActionSetting(
      "Import RShift Menu Picture", "Pick a PNG shown only inside the RightShift menu", "Choose PNG...", () -> CustomMenuImage.pickAndImport("rshift-menu")
   );
   private final ActionSetting clearMenuImages = new ActionSetting(
      "Remove Pictures", "Clear all custom menu pictures", "Remove", () -> {
         instance.mainMenuImage.setValue("");
         instance.rshiftMenuImage.setValue("");
         instance.singleplayerMenuImage.setValue("");
         instance.multiplayerMenuImage.setValue("");
         instance.optionsMenuImage.setValue("");
         CustomMenuImage.forget("main-menu");
         CustomMenuImage.forget("rshift-menu");
         CustomMenuImage.forget("singleplayer-menu");
         CustomMenuImage.forget("multiplayer-menu");
         CustomMenuImage.forget("options-menu");
         ConfigManager.save();
      }
   );
   private final ModeSetting glassRefresh = new ModeSetting(
      "Glass Refresh",
      "How often the backdrop behind glass panels is re-copied; a slower refresh costs less",
      "Every 2nd Frame",
      List.of("Every Frame", "Every 2nd Frame", "Every 3rd Frame")
   );
   private final ModeSetting blurQuality = new ModeSetting(
      "Blur Quality", "Backdrop frost quality: High samples the full disc, Low is the cheapest", "Medium", List.of("High", "Medium", "Low")
   );
   private final NumberSetting blurRadius = new NumberSetting("Blur Radius", "Radius of the dashboard frost; a wider frost costs more", 1.0, 0.2, 2.5, 0.1);
   private final ModeSetting fpsAveraging = new ModeSetting(
      "FPS Averaging",
      "How quickly the HUD frame counter follows the real frame rate",
      "Normal (500 ms)",
      List.of("Fast (250 ms)", "Normal (500 ms)", "Smooth (1000 ms)")
   );
   private final ColorSetting oneConfigButtonColor = new ColorSetting("OneConfig Buttons", "Color for OneConfig buttons and toggles (white by default)", -1);
   private double pushedRadius = -1.0;
   private String pushedModuleStyle;
   private Boolean pushedModuleBackground;
   private Integer pushedModuleColor;
   private long colorSaveAt;
   private boolean colorSavePending;

   public ClientSettings() {
      super("Client Settings", "Dashboard appearance and behavior", 'D');
      this.addSetting(this.rshiftMenu);
      this.addSetting(this.accent);
      this.addSetting(this.moduleColor);
      this.addSetting(this.hudTextColorEnabled);
      this.addSetting(this.hudTextColor);
      this.addSetting(this.hudIcons);
      this.addSetting(this.hudModuleBackground);
      this.addSetting(this.uiFont);
      this.addSetting(this.moduleFont);
      this.addSetting(this.hudFont);
      this.addSetting(this.textThickness);
      this.addSetting(this.animationSpeed);
      this.addSetting(this.allRadius);
      this.addSetting(this.buttonRadius);
      this.addSetting(this.dashboardScale);
      this.addSetting(this.tooltips);
      this.addSetting(this.blurStrength);
      this.addSetting(this.dashboardBackground);
      this.addSetting(this.liquidGlass);
      this.addSetting(this.hudRefraction);
      this.addSetting(this.hudBackground);
      this.addSetting(this.dashboardStyle);
      this.addSetting(this.dashboardColor);
      this.addSetting(this.clearMultiplayerBackground);
      this.addSetting(this.moduleStyle);
      this.addSetting(this.allModulesStyle);
      this.addSetting(this.matchMenuStyle);
      this.addSetting(this.moduleShape);
      this.addSetting(this.clientShape);
      this.addSetting(this.cardWidth);
      this.addSetting(this.settingsPresentation);
      this.addSetting(this.menuWidth);
      this.addSetting(this.menuHeight);
      this.addSetting(this.menuSize);
      this.addSetting(this.menuSidebarPosition);
      this.addSetting(this.menuSidebarGap);
      this.addSetting(this.rememberMenuState);
      this.addSetting(this.modulePreview);
      this.addSetting(this.menuBackground);
      this.addSetting(this.menuBackgroundColor);
      this.addSetting(this.buttonColor);
      this.addSetting(this.menuButtonAccent);
      this.addSetting(this.logoColor);
      this.addSetting(this.mainMenuBackgroundColor);
      this.addSetting(this.menuTextColor);
      this.addSetting(this.menuTitle);
      this.addSetting(this.soundMode);
      this.addSetting(this.mainMenuImage);
      this.addSetting(this.singleplayerMenuImage);
      this.addSetting(this.multiplayerMenuImage);
      this.addSetting(this.optionsMenuImage);
      this.addSetting(this.rshiftMenuImage);
      this.addSetting(this.importMainMenuImage);
      this.addSetting(this.importSingleplayerMenuImage);
      this.addSetting(this.importMultiplayerMenuImage);
      this.addSetting(this.importOptionsMenuImage);
      this.addSetting(this.importRshiftMenuImage);
      this.addSetting(this.clearMenuImages);
      this.addSetting(this.glassRefresh);
      this.addSetting(this.blurQuality);
      this.addSetting(this.blurRadius);
      this.addSetting(this.fpsAveraging);
      this.addSetting(this.oneConfigButtonColor);
      instance = this;
      for (Setting<?> setting : this.getSettings()) {
         setting.setChangeListener(ClientSettings::notifyUiSettingsChanged);
      }
   }

   public static void notifyUiSettingsChanged() {
      SETTINGS_REVISION.setIntValue(SETTINGS_REVISION.getIntValue() + 1);
   }

   public static int observeUiSettings() {
      return SETTINGS_REVISION.getIntValue();
   }

   public ColorSetting accentSetting() {
      return this.accent;
   }

   public static String uiFontName() {
      return instance == null ? "Segoe UI" : instance.uiFont.getValue();
   }

   public static String moduleFontName() {
      return instance == null ? "Default" : instance.moduleFont.getValue();
   }

   public static String hudFontName() {
      return instance == null ? "Default" : instance.hudFont.getValue();
   }

   public static float textThickness() {
      return instance == null ? 0.0F : instance.textThickness.getFloat();
   }

   public static int accentRgb() {
      return instance == null ? 14870768 : instance.accent.getRgb();
   }

   public static float animationSpeed() {
      return instance == null ? 1.0F : instance.animationSpeed.getFloat();
   }

   public static int buttonRadius() {
      return instance == null ? 0 : instance.buttonRadius.getInt();
   }

   public static float dashboardScale() {
      return instance == null ? 1.0F : instance.dashboardScale.getFloat();
   }

   public static String rshiftMenuStyle() {
      String value = instance == null ? RSHIFT_PURXIY : instance.rshiftMenu.getValue();
      return value != null && RSHIFT_MENU_STYLES.contains(value) ? value : RSHIFT_PURXIY;
   }

   public static boolean isPurxiyMenuStyle(String style) {
      return RSHIFT_PURXIY.equals(style) || RSHIFT_PURXIY_SCREEN.equals(style);
   }

   public static boolean isPurxiyScreenStyle(String style) {
      return RSHIFT_PURXIY_SCREEN.equals(style);
   }

   public static boolean isHeriumMenuStyle(String style) {
      return RSHIFT_HERIUM.equals(style);
   }

   public static boolean isCorzMenuStyle(String style) {
      return RSHIFT_CORZ.equals(style);
   }

   public static int logoColorArgb() {
      return instance == null ? -1 : instance.logoColor.getValue();
   }

   public static void setAccentRgb(int rgb) {
      if (instance != null) {
         instance.accent.setRgba(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, 255);
      }
   }

   public static void setMenuButtonAccentRgb(int rgb) {
      if (instance != null) {
         instance.menuButtonAccent.setRgba(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, 255);
      }
   }

   public static void setLogoColorRgb(int rgb) {
      if (instance != null) {
         instance.logoColor.setRgba(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, 255);
      }
   }

   public static void setRshiftMenuStyle(String style) {
      if (instance != null && RSHIFT_MENU_STYLES.contains(style)) {
         instance.rshiftMenu.select(style);
         ConfigManager.save();
      }
   }

   public static boolean clearMultiplayerBackground() {
      return instance != null && instance.clearMultiplayerBackground.isEnabled();
   }

   public static float menuWidthFraction() {
      observeUiSettings();
      float width = instance == null ? 0.78F : instance.menuWidth.getFloat();
      return Math.max(0.4F, Math.min(1.0F, width * dashboardScale() * rshiftMenuSize()));
   }

   public static float menuHeightFraction() {
      observeUiSettings();
      float height = instance == null ? 0.86F : instance.menuHeight.getFloat();
      return Math.max(0.4F, Math.min(1.0F, height * dashboardScale() * rshiftMenuSize()));
   }

   public static float rshiftMenuSize() {
      return instance == null ? 1.0F : instance.menuSize.getFloat();
   }

   public static void setRshiftMenuSize(float value) {
      if (instance != null) {
         instance.menuSize.setRaw(value);
         ConfigManager.save();
      }
   }

   public static String menuSidebarPosition() {
      return instance == null ? "Left" : instance.menuSidebarPosition.getValue();
   }

   public static float menuSidebarGap() {
      return instance == null ? 14.0F : instance.menuSidebarGap.getFloat();
   }

   public static boolean rememberMenuState() {
      return instance == null || instance.rememberMenuState.isEnabled();
   }

   public static boolean modulePreview() {
      return instance == null || instance.modulePreview.isEnabled();
   }

   public static boolean tooltipsEnabled() {
      return instance != null && instance.tooltips.isEnabled();
   }

   public static boolean dashboardBackgroundEnabled() {
      return instance == null || instance.dashboardBackground.isEnabled();
   }

   public static boolean liquidGlassEnabled() {
      return instance != null && instance.liquidGlass.isEnabled() && !dev.octoclient.perf.PerfGuard.lowPower();
   }

   public static boolean hudRefractionEnabled() {
      return instance != null && instance.hudRefraction.isEnabled() && !dev.octoclient.perf.PerfGuard.lowPower();
   }

   public static boolean hudFrosted() {
      return instance != null && "Frosted Glass".equals(instance.hudBackground.getValue());
   }

   public static boolean hudNoRisk() {
      return instance != null && "No Risk".equals(instance.hudBackground.getValue());
   }

   public static String hudBackgroundStyle() {
      return instance == null ? "Clear" : instance.hudBackground.getValue();
   }

   public static void setHudBackgroundStyle(String style) {
      if (instance != null && ("Clear".equals(style) || "Frosted Glass".equals(style) || "No Risk".equals(style))) {
         instance.hudBackground.setValue(style);
      }
   }

   public static String mainMenuImagePath() {
      return instance == null ? "" : instance.mainMenuImage.getValue();
   }

   public static String rshiftMenuImagePath() {
      return instance == null ? "" : instance.rshiftMenuImage.getValue();
   }

   public static String singleplayerMenuImagePath() {
      return instance == null ? "" : instance.singleplayerMenuImage.getValue();
   }

   public static String multiplayerMenuImagePath() {
      return instance == null ? "" : instance.multiplayerMenuImage.getValue();
   }

   public static String optionsMenuImagePath() {
      return instance == null ? "" : instance.optionsMenuImage.getValue();
   }

   public static void setMainMenuImagePath(String path) {
      if (instance != null) {
         instance.mainMenuImage.setValue(path == null ? "" : path);
         ConfigManager.save();
      }
   }

   public static void setSingleplayerMenuImagePath(String path) {
      if (instance != null) {
         instance.singleplayerMenuImage.setValue(path == null ? "" : path);
         ConfigManager.save();
      }
   }

   public static void setMultiplayerMenuImagePath(String path) {
      if (instance != null) {
         instance.multiplayerMenuImage.setValue(path == null ? "" : path);
         ConfigManager.save();
      }
   }

   public static void setOptionsMenuImagePath(String path) {
      if (instance != null) {
         instance.optionsMenuImage.setValue(path == null ? "" : path);
         ConfigManager.save();
      }
   }

   public static void setRshiftMenuImagePath(String path) {
      if (instance != null) {
         instance.rshiftMenuImage.setValue(path == null ? "" : path);
         ConfigManager.save();
      }
   }

   public static ColorSetting accentThemeSetting() {
      return instance == null ? null : instance.accent;
   }

   public static int moduleColor() {
      return instance == null ? -4907020 : instance.moduleColor.getValue();
   }

   public static boolean hudTextColorEnabled() {
      return instance == null || instance.hudTextColorEnabled.isEnabled();
   }

   public static int hudTextColor() {
      return instance == null ? -1 : instance.hudTextColor.getValue();
   }

   public static boolean hudIcons() {
      return instance != null && instance.hudIcons.isEnabled();
   }

   public static boolean hudModuleBackground() {
      return instance == null || instance.hudModuleBackground.isEnabled();
   }

   public static float cardCornerRadius() {
      if (instance == null) {
         return 18.0F;
      }
      if ("Square".equals(instance.moduleShape.getValue())) {
         return 0.0F;
      }
      return Math.max(0.0F, Math.min(30.0F, 6.0F + instance.allRadius.getFloat()));
   }

   public static float hudCornerRadius(float base, float height) {
      float limit = Math.max(0.0F, height / 2.0F);
      if (instance == null) {
         return Math.max(0.0F, Math.min(base, limit));
      }
      if ("Square".equals(instance.moduleShape.getValue())) {
         return 0.0F;
      }
      float radius = instance.allRadius.getFloat();
      if (Math.abs(radius - 12.0F) < 0.01F) {
         return Math.max(0.0F, Math.min(base, limit));
      }
      return Math.max(0.0F, Math.min(radius, limit));
   }

   public static NumberSetting blurStrengthSetting() {
      return instance == null ? null : instance.blurStrength;
   }

   public static float blurStrength() {
      return instance == null ? 0.5F : instance.blurStrength.getFloat();
   }

   public static void forceLiquidGlass(boolean on) {
      if (instance != null && instance.liquidGlass.isEnabled() != on) {
         instance.liquidGlass.toggle();
      }
   }

   public static String dashboardStyle() {
      return instance == null ? "Glass" : instance.dashboardStyle.getValue();
   }

   public static int dashboardColorRgb() {
      return instance == null ? 10133948 : instance.dashboardColor.getRgb() & 16777215;
   }

   public static boolean modulesSquare() {
      return instance != null && "Square".equals(instance.moduleShape.getValue());
   }

   public static float clientRadius() {
      return instance != null && "Square".equals(instance.clientShape.getValue()) ? 0.0F : 22.0F;
   }

   public static float cardWidthScale() {
      return instance == null ? 1.0F : instance.cardWidth.getFloat();
   }

   public static String moduleStyle() {
      return instance == null ? "Glass" : instance.moduleStyle.getValue();
   }

   public static boolean matchMenuStyle() {
      return instance != null && instance.matchMenuStyle.isEnabled();
   }



   public static String menuBackground() {
      return instance == null ? "Clear" : instance.menuBackground.getValue();
   }

   public static int menuBackgroundColorArgb() {
      return instance == null ? -15132390 : 0xFF000000 | instance.menuBackgroundColor.getValue() & 0xFFFFFF;
   }

   public static int menuButtonAccentArgb() {
      return instance == null ? -1643019 : instance.menuButtonAccent.getValue();
   }

   public static int buttonColorRgb() {
      return instance == null ? -15132390 : 0xFF000000 | instance.buttonColor.getValue() & 0xFFFFFF;
   }

   public static int mainMenuBackgroundArgb() {
      return instance == null ? -15987187 : instance.mainMenuBackgroundColor.getValue();
   }

   public static int menuTextColorArgb() {
      return instance == null ? -1051656 : instance.menuTextColor.getValue();
   }

   public static boolean mainMenuCustomized() {
      return instance != null
         && (
            CustomMenuImage.hasImage(CustomMenuImage.MAIN_MENU)
               || buttonColorRgb() != -15132390
               || mainMenuBackgroundArgb() != -15987187
               || menuTextColorArgb() != -1051656
               || !"OCTOCLIENT".equals(instance.menuTitle.getValue())
         );
   }

   public static String menuTitleText() {
      String value = instance == null ? "" : instance.menuTitle.getValue();
      return value == null || value.isBlank() ? "OCTOCLIENT" : value;
   }

   public static String soundMode() {
      return instance == null ? "67Client" : instance.soundMode.getValue();
   }

   public static void setSoundMode(String mode) {
      if (instance != null) {
         instance.soundMode.select(mode);
      }
   }


   public static int glassRefreshInterval() {
      if (instance == null) {
         return 2;
      } else {
         String var0 = instance.glassRefresh.getValue();
         int interval = switch (var0) {
            case "Every Frame" -> 1;
            case "Every 3rd Frame" -> 3;
            default -> 2;
         };
         return dev.octoclient.perf.PerfGuard.lowPower() ? Math.max(3, interval) : interval;
      }
   }

   public static float blurQualityScale() {
      if (instance == null) {
         return 1.0F;
      } else {
         String var0 = instance.blurQuality.getValue();
         float scale = switch (var0) {
            case "Low" -> 0.35F;
            case "Medium" -> 0.6F;
            default -> 1.0F;
         };
         return dev.octoclient.perf.PerfGuard.lowPower() ? Math.min(scale, 0.35F) : scale;
      }
   }

   public static float blurRadiusScale() {
      return instance == null ? 1.0F : instance.blurRadius.getFloat();
   }

   public static int fpsWindowMillis() {
      if (instance == null) {
         return 500;
      } else {
         String var0 = instance.fpsAveraging.getValue();

         return switch (var0) {
            case "Fast (250 ms)" -> 250;
            case "Smooth (1000 ms)" -> 1000;
            default -> 500;
         };
      }
   }

   public static boolean popupSettingsEnabled() {
      return instance != null && instance.settingsPresentation.getValue().equals("Popup");
   }

   public static int oneConfigButtonColor() {
      return instance == null ? -1 : instance.oneConfigButtonColor.getValue();
   }

   public static String appliedModuleStyle() {
      return instance == null ? "Default" : instance.allModulesStyle.getValue();
   }

   public static void applyModuleStyle(String style) {
      if (instance != null && style != null) {
         instance.allModulesStyle.select(style);
         instance.pushedModuleStyle = style;

         for (Module module : ModuleManager.get().getModules()) {
            if (module != instance) {
               module.setCardStyle(style);
            }
         }

         syncModuleBackgrounds();
         ConfigManager.save();
      }
   }

   public static void syncModuleStyle() {
      if (instance != null) {
         String value = instance.allModulesStyle.getValue();
         if (instance.pushedModuleStyle == null) {
            instance.pushedModuleStyle = value;
         } else if (!value.equals(instance.pushedModuleStyle)) {
            instance.pushedModuleStyle = value;

            for (Module module : ModuleManager.get().getModules()) {
               if (module != instance) {
                  module.setCardStyle(value);
               }
            }
         }

         syncModuleBackgrounds();
      }
   }

   /** True if the main module style setting still gives module cards a background. */
   public static boolean globalModuleBackground() {
      if (instance == null) {
         return true;
      }
      String style;
      if (instance.matchMenuStyle.isEnabled()) {
         style = instance.dashboardStyle.getValue();
      } else if (instance.allModulesStyle.getValue() != null && !"Default".equals(instance.allModulesStyle.getValue())) {
         style = instance.allModulesStyle.getValue();
      } else {
         style = instance.moduleStyle.getValue();
      }
      return style == null || !"Clear".equals(style);
   }

   /** Turns every module background off or on together when the main setting changes. */
   private static void syncModuleBackgrounds() {
      if (instance == null) {
         return;
      }
      boolean on = globalModuleBackground();
      if (instance.pushedModuleBackground == null) {
         instance.pushedModuleBackground = on;
         if (on) {
            return;
         }
      } else if (instance.pushedModuleBackground == on) {
         return;
      }
      instance.pushedModuleBackground = on;
      for (Module module : ModuleManager.get().getModules()) {
         if (module != instance) {
            module.setModuleBackground(on);
         }
      }
   }

   public static void syncGlobalRadius() {
      if (instance != null) {
         double value = instance.allRadius.getSnapped();
         if (instance.pushedRadius < 0.0) {
            instance.pushedRadius = value;
         } else if (!(Math.abs(value - instance.pushedRadius) < 1.0E-6)) {
            instance.pushedRadius = value;

            for (Module module : ModuleManager.get().getModules()) {
               if (module != instance) {
                  module.roundness().setRaw(value);
               }
            }
         }
      }
   }

   public static void syncGlobalColor() {
      if (instance != null) {
         int value = instance.moduleColor.getValue();
         if (instance.pushedModuleColor == null) {
            instance.pushedModuleColor = value;
         } else if (instance.pushedModuleColor != value) {
            instance.pushedModuleColor = value;

            // Only HUD modules take the global Module Color; other modules keep their own colors.
            int opaque = value | 0xFF000000;
            for (Module module : ModuleManager.get().getModules()) {
               if (module != instance && module.getCategory() == ModuleCategory.HUD) {
                  module.applyAccentColor(opaque);
               }
            }

            instance.colorSavePending = true;
            instance.colorSaveAt = System.nanoTime();
         }

         if (instance.colorSavePending && System.nanoTime() - instance.colorSaveAt > 800_000_000L) {
            instance.colorSavePending = false;
            ConfigManager.save();
         }
      }
   }
}
