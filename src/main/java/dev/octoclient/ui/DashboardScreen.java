package dev.octoclient.ui;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.ModuleSection;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.secret.SecretTabUnlock;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.Setting;
import dev.octoclient.module.setting.TextSetting;
import dev.octoclient.module.cosmetics.CosmeticKind;
import dev.octoclient.module.cosmetics.CosmeticPart;
import dev.octoclient.module.cosmetics.CosmeticPreviewState;
import dev.octoclient.module.cosmetics.Accessory;
import dev.octoclient.module.cosmetics.Aura;
import dev.octoclient.module.cosmetics.Bandana;
import dev.octoclient.module.cosmetics.CatalogCosmetic;
import dev.octoclient.module.cosmetics.Cape;
import dev.octoclient.module.cosmetics.Halo;
import dev.octoclient.module.cosmetics.Hat;
import dev.octoclient.module.cosmetics.HatDesign;
import dev.octoclient.module.cosmetics.Wings;
import dev.octoclient.network.CosmeticLoadout;
import dev.octoclient.module.settings.ClientSettings;
import dev.octoclient.module.hud.HudDrawContext;
import dev.octoclient.module.hud.HudModule;
import dev.octoclient.util.Anim;
import dev.octoclient.util.Draw;
import dev.octoclient.util.Ranks;
import dev.octoclient.util.UiFonts;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.entity.player.PlayerSkin;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;

/**
 * Liquid-glass dashboard — a 1:1 port of the web preview in {@code web/app.js}.
 *
 * <p>The whole screen lives in a fixed 996x560 design space, scaled by
 * {@code min(width/996, height/560)}. The classic three-panel shell puts the
 * nav column (118..222), the module sheet (230..685) and the docked inspector
 * (696..882) side by side as separate sheets, the way the dashboard looked
 * before the single-window glass rebuild.</p>
 *
 * <p>Animations are driven by real per-frame delta seconds and the same
 * exponential approach / spring integration the web uses, so they settle in
 * the same time at any frame rate.</p>
 */
public class DashboardScreen extends Screen {
    private static final Identifier TRANSPARENT_PREVIEW_TEXTURE =
            Identifier.fromNamespaceAndPath("octoclient", "textures/misc/cosmetic_preview_transparent.png");
    // ------------------------------------------------------------ design space
    private static final float VW = 996f;
    private static final float VH = 560f;

    // Shell: a rounded app window centred over the game, with a black nav rail
    // on the left, a slim top bar carrying the greeting, the clock and the
    // search field, and the module cards in two columns. The window is scaled
    // down a little so the world stays visible around it.
    private static final int APP_X = 0;
    private static final int APP_Y = 0;
    private static final int APP_W = (int) VW;
    private static final int APP_H = (int) VH;
    private static final float APP_R = 18f;
    /** Fraction of the screen the dashboard window occupies. */
    /** Reference framing: about 89% of a 16:9 view, leaving a slim world border. */
    private static final float WINDOW_FILL = 0.89f;
    private static final int WIN_X = APP_X;
    private static final int WIN_Y = APP_Y;
    private static final int WIN_W = (int) VW;
    private static final int WIN_H = APP_H;

    /** Height of the horizontal navigation bar; everything below is content. */
    private static final float NAV_H = 44f;
    private static final float NAV_PAD = 20f;
    private static final float TAB_H = 24f;
    private static final float TAB_GAP = 5f;
    private static final float PLAYER_PILL_W = 116f;
    /** Legacy rail metrics, kept for the helpers that still reference them. */
    private static final int SIDE_X = APP_X;
    private static final int SIDE_Y = APP_Y;
    private static final int SIDE_W = 0;
    private static final int SIDE_H = APP_H;
    private static final float SIDE_ROW_H = 28f;
    private static final float SIDE_ROW_STEP = 34f;
    private static final float RAIL_PAD = 12f;

    /* Wide inspector aligned to the screenshot's right third. */
    private static final int SET_W = 318;
    private static final int SET_X = 678;
    private static final int SET_Y = 59;
    private static final int SET_H = (int) VH - SET_Y - 14;
    private static final int SET_PAD = 12;
    /** Inspector cards sit inset from the pane edge, separated like the launcher panes. */
    private static final float SET_CARD_INSET = 6f;
    /** Height of the module header card (name, arrows, description). */
    private static final float HEADER_CARD_H = 76f;
    /** Collapsible group header: label left, chevron right. */
    private static final float SEC_HEADER_H = 22f;
    private static final float SEC_PAD_X = 10f;
    private static final float SEC_PAD_Y = 5f;
    /** Gap between two inspector cards, so their rounded corners stay apart. */
    private static final float SEC_GAP = 6f;
    /** Inspector header: step through the tab's modules, left of the close box. */
    private static final float PREV_X = SET_X + SET_W - 80f;
    private static final float NEXT_X = SET_X + SET_W - 58f;

    private static final int CARD_H = 58;
    private static final int COLUMNS = 3;
    private static final int GAP = 6;
    /** Inner bottom padding shared by the scissor and the scroll range. */
    private static final float MODULE_BOTTOM_INSET = 13f;
    private static final float INSPECTOR_BOTTOM_INSET = 14f;
    /** Vertical gap between card rows; tighter than the column gap. */
    private static final int CARD_GAP_Y = 7;
    /** Section header row inside the ??? tab grid. */
    private static final int GROUP_HEADER_H = 24;
    /** Default card rounding; each module can override it with its Radius setting. */
    private static final int CARD_PAD = 18;
    private static final float CARD_LIFT = 2f;

    /** Height of the cosmetics sub-tab chips and the gap below them. */
    private static final float SUBTAB_H = 26f;
    private static final float SUBTAB_GAP = 6f;
    private static final float SUBTAB_PAD = 12f;

    private static final float MODULE_PREVIEW_H = 86f;

    /** Module rows: under the top bar, full width of the free content area. */
    private static final int AX = 16;                                             // left content edge
    private static final int AY = (int) NAV_H + 9;
    private static final int AH = (int) VH - AY - 24;

    /** Search field in the top bar, right aligned. */
    private static final int SEARCH_W = 150;
    private static final int SEARCH_H = 24;
    private static final int SEARCH_Y = 10;
    /** Square icon buttons left of the search field (existing pages only). */
    private static final float HEADER_BTN = 26f;
    private static final float HEADER_BTN_GAP = 8f;

    private static final float INTRO_CX = VW / 2f;
    private static final float INTRO_CY = VH / 2f;

    // Minecraft size units: 1 = the vanilla 8 px glyphs. The UI font sheet is
    // filtered linearly, so the in-between sizes below stay readable instead of
    // stair-stepping, and the whole dashboard gains a step of text size.
    private static final float S_NAME = 1.06f;
    private static final float S_LABEL = 1.02f;
    /** Glyph advances are whole pixels, so the measured width is the real one. */
    private static final float WIDTH_SAFETY = 1.0f;
    private static final float S_TEXT = 1.02f;

    private static final int WHITE = 0xFFFFFF;

    /**
     * Render-only monochrome projection. Saved colours stay untouched, but
     * every decorative UI colour is mapped into the cool silver/ice range.
     * The online status dot is deliberately the only emerald exception.
     */
    private static int monochrome(int argb) {
        int alpha = (argb >>> 24) & 0xFF;
        float r = ((argb >> 16) & 0xFF) / 255f;
        float g = ((argb >> 8) & 0xFF) / 255f;
        float b = (argb & 0xFF) / 255f;
        float luma = r * 0.2126f + g * 0.7152f + b * 0.0722f;
        int silver = Theme.mix(0xFF9AA4B2, 0xFFF3F5F8, luma);
        return (alpha << 24) | (silver & 0xFFFFFF);
    }

    /** Accent from Client Settings ("Accent Color"), projected to cool silver. */
    private static int accent() {
        return monochrome(0xFF000000 | ClientSettings.accentRgb());
    }

    /** Slightly hotter accent, used for switch gradients and highlights. */
    private static int accentHot() {
        return Theme.mix(accent(), 0xFFFFFFFF, 0.4f);
    }

    // Flat anthracite shell with a black rail and one accent color, so the
    // the reference client: near-black sidebar, charcoal content, hairline
    // borders and magenta/pink switches.
    private static final int INK = 0xFFF3F5F8;
    private static final int INK_SOFT = 0xFFD9DFE8;
    /** Secondary ink: the reference's cool silver-gray. */
    private static final int INK_MUTED = 0xFF9AA4B2;
    private static final int INK_FAINT = 0xFF7E8896;
    /** Pane tint pushed into the glass shader; the body stays translucent. */
    private static final int PANE_TINT = 0xE9EDF7;
    /** Quick-pick swatches, shared by the colour row and its click handling. */
    /** Monochrome accent themes offered by the inspector's Accent Theme row. */
    private static final int[] ACCENT_SWATCHES = {
            0xFFFFFFFF, 0xFFE9EDF3, 0xFFD2D7DF, 0xFFB6BCC6,
            0xFF9AA1AC, 0xFF7D8591, 0xFF616873, 0xFF464C56
    };
    /** Left edge of accent swatch {@code i}, in a row whose content starts at x. */
    private static float accentSwatchX(float x, float w, int i) {
        float total = ACCENT_SWATCHES.length * 14f - 2f;
        return x + w - total + i * 14f;
    }

    private static final int[] COLOR_PALETTE = {
            0xFFFFFFFF, 0xFFFF5555, 0xFFFFAA00, 0xFFFFFF55,
            0xFF55FF55, 0xFF55FFFF, 0xFF5555FF, 0xFFFF55FF,
            0xFFFF8080, 0xFF80FF80, 0xFF80BFFF, 0xFFB080FF
    };
    /** Flat surfaces, kept as the non-glass fallback of the reference palette. */
    private static final int BG_APP = 0x9410141A;
    /**
     * The reference's single glass material: a deep smoked navy that lets the
     * blurred scene through. Every sheet (window, cards, inspector, controls)
     * is tinted from this palette, so nothing is painted as a flat plate.
     */
    private static final int GLASS_WINDOW_TINT = 0x161B22;
    private static final int GLASS_CARD_TINT = 0x1E252E;
    private static final int GLASS_PANE_TINT = 0x181E26;
    /** 1px rim: rgba(255,255,255,0.20), the shared hairline of every large sheet. */
    private static final int GLASS_RIM_ALPHA = 50;
    private static final int BG_PANEL = 0x9410141A;
    private static final int ROW_OFF = 0x8C0C1014;
    private static final int ROW_ON = 0x1FFFFFFF;
    private static final int LINE = 0x24FFFFFF;
    private static final int LINE_SOFT = 0x18FFFFFF;
    /** Header band sits a hair lighter than the card sheet. */

    /** Cached tab icons (ItemStack creation touches the registry, so keep one set). */
    private static final EnumMap<ModuleCategory, ItemStack> CATEGORY_ICONS = new EnumMap<>(ModuleCategory.class);
    /** Cached item icons for the sidebar's GENERAL rows. */
    private static final EnumMap<GeneralTab, ItemStack> GENERAL_ICONS = new EnumMap<>(GeneralTab.class);

    // ------------------------------------------------------------------- state
    private float ui = 1f;
    private float offX;
    private float offY;

    // Static: the category survives closing and reopening the dashboard, so
    // the menu comes back on the tab it was left on.
    private static ModuleCategory category = ModuleCategory.HUD;
    /** Cosmetics sub-tab (Capes / Wings / Hats / Aura); {@code null} = all. */
    private static CosmeticKind cosmeticFilter;
    private static CosmeticSection cosmeticSection = CosmeticSection.ALL;
    private final boolean cosmeticsOnly;
    /** Only a RSHIFT open plays the intro; every other entry point appears instantly. */
    private final boolean animateOpen;
    /** Module whose settings should be open as soon as init() runs, if any. */
    private final String initialModuleName;
    private String search = "";
    private boolean searchFocused;
    /** Ctrl+A in the search field: the next character or Backspace replaces everything. */
    private boolean searchSelectAll;
    /** Menu state kept across sessions for the Remember Menu setting. */
    private static float rememberedScroll;
    private static String rememberedSearch = "";
    private static ModuleCategory rememberedCategory;

    /** Cosmetic preview rotation, changed by dragging with the right mouse button. */
    private float previewYaw;
    private float previewPitch;
    private boolean previewDragging;
    private double previewDragX;
    private double previewDragY;
    private Module popupModule;
    private float popupProgress;
    private boolean popupClosing;
    private TextSetting editingText;
    private KeybindSetting capturingKeybind;
    /** Key presses consumed while binding also produce a char event; swallow it. */
    private long swallowCharUntil;
    private float popupScroll;
    /** Inspector groups the user opened, per module; absent = every group folded. */
    private final Map<Module, EnumSet<SettingSection>> openedSections = new IdentityHashMap<>();
    /** Total height of the inspector's cards, filled in by {@link #popupSections()}. */
    private float popupContentH;
    /** Inspector layout for the current module/scroll/fold state. */
    private List<Section> popupLayout;
    private int popupLayoutKey;
    /** Settings lists are fixed after construction, so build them once. */
    private final Map<Module, List<Setting<?>>> settingsCache = new IdentityHashMap<>();
    private final Map<Module, Long> settingsStamp = new IdentityHashMap<>();
    /** Dev-only frame-time sampling, enabled with -Pperf. */
    private final boolean perfLog = Boolean.getBoolean("octoclient.perf");
    private float perfSum;
    private float perfMax;
    private int perfFrames;

    private float scroll;
    private float scrollTarget;

    private float mx = -1f;
    private float my = -1f;
    private boolean inside;

    private float time;
    private float dt = 1f / 60f;
    private long lastFrameNanos;

    private float intro;
    private float catAnim;
    private float focusA;
    private float indY = -1f;
    private final float[] catLabelA = new float[ModuleCategory.values().length];

    private final Map<Module, CardAnim> cardAnims = new HashMap<>();
    private final Map<Setting<?>, SetAnim> setAnims = new IdentityHashMap<>();
    private final Map<ColorSetting, Boolean> colorOpen = new IdentityHashMap<>();
    private List<Module> visibleModulesCache;
    private List<GroupHeader> groupHeaders = List.of();
    private final List<GroupHeader> visibleGroupHeaders = new ArrayList<>();
    private List<CardRect> cardBases = List.of();
    private float gridHeight;
    private final List<CardRect> visibleCardRects = new ArrayList<>();
    private ModuleCategory cachedCategory;
    private CosmeticKind cachedCosmeticFilter;
    private String cachedSearch;
    private boolean cachedSecretUnlocked;
    private boolean cachedCosmeticsOnly;
    private CosmeticSection cachedCosmeticSection;
    private boolean cardLayoutDirty = true;
    private float cachedCardsTop = Float.NaN;
    private float cachedContentW = Float.NaN;
    private boolean cachedPopupSettings;
    private Module expandedModule;
    private int expandedIndex = -1;

    private NumberSetting draggedSlider;
    /** Dev-only: -PpinScroll holds the inspector at its top for reproducible captures. */
    private static final boolean PIN_SCROLL = Boolean.getBoolean("octoclient.pinScroll");
    private ColorSetting draggedColor;
    private int draggedColorChannel = -1;
    private boolean draggingScrollbar;
    private float scrollbarGrab;
    /** The inspector has its own scrollbar, independent of the card grid. */
    private boolean draggingPopupScrollbar;
    private float popupScrollbarGrab;
    private boolean layoutLogged;
    /** Design-space x shift that keeps the visible shell centred. */
    private float layoutShiftX;

    public DashboardScreen() {
        this(false, false, null);
    }

    /** Opened from the RSHIFT keybinding, so the window rises in instead of popping. */
    public static DashboardScreen opening() {
        return new DashboardScreen(false, true, null);
    }

    /** Opens the dashboard with one module's settings already in the inspector. */
    public static DashboardScreen forModule(String name) {
        return new DashboardScreen(false, false, name);
    }

    protected DashboardScreen(boolean cosmeticsOnly) {
        this(cosmeticsOnly, false, null);
    }

    protected DashboardScreen(boolean cosmeticsOnly, boolean animateOpen) {
        this(cosmeticsOnly, animateOpen, null);
    }

    private DashboardScreen(boolean cosmeticsOnly, boolean animateOpen, String initialModuleName) {
        super(Component.literal("OctoClient"));
        this.cosmeticsOnly = cosmeticsOnly;
        this.animateOpen = animateOpen;
        this.initialModuleName = initialModuleName;
        // Captures and menu shortcuts open instantly; only RSHIFT plays the intro.
        this.intro = animateOpen ? 0f : 1f;
    }

    @Override
    public void init() {
        super.init();
        // The selected tab is static state: closing the menu to look at the
        // character and opening it again comes back to the same tab (Skins,
        // Style, ??? as well), for the whole session.
        if (cosmeticsOnly) {
            category = ModuleCategory.COSMETICS;
        }
        if (minecraft != null && minecraft.gui != null) {
            minecraft.gui.toastManager().clear();
        }

        // The inspector column is always on screen: it shows Client Settings
        // until a card is opened, matching the reference layout.
        if (popupModule == null && !showsCosmeticPreview()) {
            ModuleManager.get().byName("Client Settings").ifPresent(module -> {
                popupModule = module;
                popupClosing = false;
                popupProgress = 1f;
                // Opening the dashboard always starts the inspector at its top.
                popupScroll = 0f;
            });
        }
        if (initialModuleName != null) {
            ModuleManager.get().byName(initialModuleName).ifPresent(module -> {
                category = module.getCategory();
                popupModule = module;
                popupClosing = false;
                popupProgress = 1f;
                popupScroll = 0f;
                expandedModule = null;
                expandedIndex = -1;
            });
        }

        // Remember Menu: reopen on the tab, scroll position and query the
        // dashboard was closed with.
        if (!cosmeticsOnly && initialModuleName == null && ClientSettings.rememberMenuState()) {
            if (rememberedCategory != null) {
                category = rememberedCategory;
            }
            search = rememberedSearch;
            scroll = scrollTarget = rememberedScroll;
            refreshLayout();
            float max = maxScroll();
            scroll = scrollTarget = Math.min(rememberedScroll, Math.max(0f, max));
        }

        // Dev-only: -Doctoclient.demoOpen="<module>" opens that module's
        // selected settings presentation for a capture without mouse input.
        String demo = System.getProperty("octoclient.demoOpen");
        if (demo != null && !demo.isEmpty()) {
            // A category id or title ("secret", "???") selects just the tab,
            // which is what the card-grid captures need.
            for (ModuleCategory c : ModuleCategory.values()) {
                if (demo.equalsIgnoreCase(c.id) || demo.equalsIgnoreCase(c.title)) {
                    category = c;
                }
            }
            // The Settings tab opens Client Settings itself, so a capture of it
            // also shows the inspector (a property value cannot contain spaces).
            if (demo.equalsIgnoreCase(ModuleCategory.SETTINGS.id)) {
                for (Module m : ModuleManager.get().getModules()) {
                    if (m instanceof ClientSettings) {
                        popupModule = m;
                    }
                }
            }
            for (Module m : ModuleManager.get().getModules()) {
                if (!m.getName().equalsIgnoreCase(demo)) {
                    continue;
                }

                category = m.getCategory();
                // Set the inspector directly: init() can run more than once
                // (window resize), and openSettings() would toggle it shut.
                popupModule = m;
                popupClosing = false;
                popupScroll = 0f;
                expandedModule = null;
                expandedIndex = -1;
                for (Setting<?> s : visibleSettings(m)) {
                    if (s instanceof ColorSetting c) {
                        colorOpen.put(c, true);
                    }
                }
            }
            refreshLayout();
            // Dev-only: the capture log then proves which cards the tab shows.
            StringBuilder names = new StringBuilder();
            for (Module m : ModuleManager.get().getModules()) {
                if (m.getCategory() == category) {
                    names.append(m.getName()).append(' ');
                }
            }
            System.out.println("[OctoClient] demo category=" + category.id + " modules=" + names.toString().trim());
        }
        // Dev-only: -Doctoclient.liquidGlass=true forces the glass look for captures.
        if (Boolean.getBoolean("octoclient.liquidGlass")) {
            ClientSettings.forceLiquidGlass(true);
        }
        // Dev-only: -Doctoclient.demoScroll=<px> prescrolls the inspector so a
        // capture can show controls below the fold without synthetic input.
        int demoScroll = Integer.getInteger("octoclient.demoScroll", 0);
        if (demoScroll > 0 && popupModule != null) {
            popupScroll = Math.min(demoScroll, popupMaxScroll());
        }
        // Dev-only: preselect a cosmetic sub-tab so captures can show the
        // contents of e.g. -Doctoclient.demoCosmeticKind=SHIELD without input.
        String demoKind = System.getProperty("octoclient.demoCosmeticKind");
        if (demoKind != null && !demoKind.isEmpty()) {
            for (CosmeticKind kind : CosmeticKind.values()) {
                if (kind.name().equalsIgnoreCase(demoKind)) {
                    category = ModuleCategory.COSMETICS;
                    cosmeticFilter = kind;
                    scroll = 0f;
                    scrollTarget = 0f;
                    break;
                }
            }
            refreshLayout();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------- frame

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
        ui = Math.max(0.35f, Math.min(width / VW, height / VH)
                * ClientSettings.dashboardScale() * WINDOW_FILL);
        offX = (width - VW * ui) / 2f;
        offY = (height - VH * ui) / 2f;

        dt = frameDelta();
        // The inspector only takes room while it is shown, so the cluster is
        // re-centred instead of leaving the gap on the right.
        // One fixed window: the inspector floats inside it, so nothing shifts.
        layoutShiftX = 0f;

        mx = (mouseX - offX) / ui - layoutShiftX;
        my = (mouseY - offY) / ui;

        if (!layoutLogged) {
            layoutLogged = true;
            System.out.printf(Locale.ROOT,
                    "[OctoClient] dashboard: screen=%dx%d ui=%.4f space=%.0fx%.0f window=%dx%d@%d,%d cardW=%.0f%n",
                    width, height, ui, VW, VH, WIN_W, WIN_H, WIN_X, WIN_Y, cardWidth());
        }

        tick(dt);

        // Backdrop: the scene behind the menu is frosted, the way the Blur mod
        // blurs it. The frost covers the window exactly, so the corners stay
        // square instead of being rounded off by a mask. While the frame copy
        // is still missing, keep the layered gradient so the screen never goes
        // bare.
        // The frost fades in with the intro, so the window never flashes open
        // over a sharp scene in the first frames.
        float openA = Anim.clamp01(intro);
        float blur = ClientSettings.blurStrength();
        if (!Draw.screenBlur(gfx, 0.020f * blur, 0.26f * blur * openA)) {
            gfx.fillGradient(0, 0, width, height, fade(0x3A090911, openA), fade(0x4405050A, openA));
            int topBand = Math.max(28, height / 4);
            int bottomBand = Math.max(36, height / 3);
            gfx.fillGradient(0, 0, width, topBand, fade(0x26000000, openA), fade(0x00000000, openA));
            gfx.fillGradient(0, height - bottomBand, width, height,
                    fade(0x00000000, openA), fade(0x38000000, openA));
        }

        Matrix3x2fStack pose = gfx.pose();
        pose.pushMatrix();
        pose.scale(ui, ui);
        pose.translate(offX / ui, offY / ui);
        pose.translate(layoutShiftX, 0f);
        // The whole cluster rises into place while it scales up, so opening the
        // dashboard reads as one movement instead of a pop.
        if (intro < 0.999f) {
            pose.translate(0f, (1f - intro) * 18f);
        }

        boolean scaled = intro < 0.999f;
        if (scaled) {
            float k = 0.982f + 0.018f * intro;
            pose.pushMatrix();
            pose.translate(INTRO_CX, INTRO_CY);
            pose.scale(k, k);
            pose.translate(-INTRO_CX, -INTRO_CY);
        }

        boolean radiusFocus = radiusFocusActive();
        drawShell(gfx);
        if (!radiusFocus) {
            drawTopBar(gfx);
            drawCosmeticTabs(gfx);
        }
        drawCards(gfx, partialTick);
        // The inspector appears only while a module's settings are open (or the
        // cosmetics tab needs its preview), as a flat panel on the right.
        boolean inspectorPane = popupModule != null || popupProgress > 0.01f || showsCosmeticPreview();
        // Opening and closing fade the whole inspector instead of popping it in
        // and out; a pane that already shows the cosmetics preview stays put.
        float contentA = Anim.clamp01(popupProgress);
        float paneA = showsCosmeticPreview() ? 1f : contentA;
        if (inspectorPane && ClientSettings.dashboardBackgroundEnabled()) {
            // Always a glass pane: the reference has no flat plates anywhere,
            // and the style setting only changes the density of the sheet.
            drawPanel(gfx, SET_X, SET_Y, SET_W, SET_H, ClientSettings.clientRadius(), paneA);
        }
        if (inspectorPane) {
            drawSettingsPanel(gfx, contentA);
        }
        if (!radiusFocus) {
            if (popupModule == null) {
                drawCosmeticPreview(gfx, partialTick);
            }
            drawScrollbar(gfx);
        }

        if (scaled) {
            pose.popMatrix();
        }
        pose.popMatrix();
    }

    private float frameDelta() {
        long now = System.nanoTime();
        float d = lastFrameNanos == 0L ? 1f / 60f : (now - lastFrameNanos) / 1_000_000_000f;
        lastFrameNanos = now;
        return Math.max(1f / 240f, Math.min(0.05f, d));
    }

    private void tick(float rawDt) {
        float speed = Math.max(0.15f, ClientSettings.animationSpeed());
        float d = rawDt * speed;
        time += rawDt;

        if (perfLog) {
            perfSum += rawDt;
            perfMax = Math.max(perfMax, rawDt);
            if (++perfFrames >= 240) {
                System.out.printf(Locale.ROOT, "[OctoClient] perf: avg=%.2fms max=%.2fms%n",
                        perfSum / perfFrames * 1000f, perfMax * 1000f);
                perfSum = 0f;
                perfMax = 0f;
                perfFrames = 0;
            }
        }

        if (category == ModuleCategory.SECRET && !SecretTabUnlock.isUnlocked()) {
            category = ModuleCategory.HUD;
            search = "";
            scroll = 0f;
            scrollTarget = 0f;
        }

        // One slider in Client Settings rounds every module at once.
        ClientSettings.syncGlobalRadius();
        // Same idea for the card style: one row styles every module.
        ClientSettings.syncModuleStyle();
        if (popupModule != null) {
            if (PIN_SCROLL) {
                popupScroll = 0f;
            }
            popupScroll = Math.min(popupScroll, popupMaxScroll());
        }

        inside = mx >= 0f && my >= 0f && mx <= VW && my <= VH;

        intro = approach(intro, 1f, 11f, d);
        catAnim = approach(catAnim, 1f, 11f, d);
        focusA = approach(focusA, searchFocused ? 1f : 0f, 22f, d);
        popupProgress = approach(popupProgress, popupClosing ? 0f : popupModule == null ? 0f : 1f, 18f, d);
        if (popupClosing && popupProgress < 0.005f) {
            popupModule = null;
            popupClosing = false;
        }

        List<ModuleCategory> side = sidebarCategories();
        int sideIndex = side.indexOf(category);
        if (sideIndex >= 0) {
            float indTarget = sidebarRowY(sideIndex);
            if (indY < 0f) {
                indY = indTarget;
            }
            indY = approach(indY, indTarget, 30f, d);
        }
        for (ModuleCategory c : visibleCategories()) {
            int i = c.ordinal();
            catLabelA[i] = approach(catLabelA[i], c == category ? 1f : 0f, 22f, d);
        }

        List<CardRect> cards = cardLayout();
        CardRect hovered = inside ? hitCard(mx, my, cards) : null;
        if (ClientSettings.popupSettingsEnabled() && expandedModule != null) {
            anim(expandedModule).open = false;
            expandedModule = null;
            expandedIndex = -1;
        }

        boolean expandedVisible = false;
        for (CardRect card : cards) {
            Module m = card.module;
            CardAnim a = anim(m);
            expandedVisible |= m == expandedModule;
            boolean on = m.isEnabled();

            float hoverTarget = hovered != null && hovered.module == m ? 1f : 0f;
            a.hover = approach(a.hover, hoverTarget, 36f, d);
            float[] lift = spring(a.lift, a.liftVel, hoverTarget, d, 420f, 26f);
            a.lift = Anim.clamp(lift[0], -0.12f, 1.12f);
            a.liftVel = lift[1];

            float[] tog = spring(a.onA, a.vel, on ? 1f : 0f, d, 520f, 25f);
            a.onA = Anim.clamp(tog[0], -0.12f, 1.12f);
            a.vel = tog[1];

            a.glow = approach(a.glow, on ? 1f : 0f, 22f, d);
            a.expand = approach(a.expand, a.open ? 1f : 0f, 24f, d);
            a.spin = approach(a.spin, a.open ? 1f : 0f, 20f, d);
            a.press = approach(a.press, 0f, 22f, d);
            a.flash = approach(a.flash, 0f, 9f, d);

            for (Setting<?> s : visibleSettings(m)) {
                if (s instanceof BooleanSetting b) {
                    SetAnim sa = anim(b);
                    float[] sw = spring(sa.a, sa.va, b.isEnabled() ? 1f : 0f, d, 520f, 30f);
                    sa.a = Anim.clamp(sw[0], -0.12f, 1.12f);
                    sa.va = sw[1];
                } else if (s instanceof ModeSetting mode) {
                    SetAnim sa = anim(s);
                    float target = Math.min(96f, Math.round(Draw.uiWidth(mode.getValue(), true) * S_LABEL) + 26f);
                    sa.pw = sa.pw < 0f ? target : approach(sa.pw, target, 30f, d);
                }
            }
        }

        if (expandedModule != null && !expandedVisible) {
            CardAnim a = anim(expandedModule);
            a.expand = approach(a.expand, a.open ? 1f : 0f, 24f, d);
            a.spin = approach(a.spin, a.open ? 1f : 0f, 20f, d);
        }

        if (expandedModule != null && !anim(expandedModule).open
                && anim(expandedModule).expand < 0.001f) {
            expandedModule = null;
            expandedIndex = -1;
        }

        float max = maxScroll();
        if (scrollTarget > max) {
            scrollTarget = max;
        }
        scroll = approach(scroll, scrollTarget, 26f, d);
    }

    private static float approach(float v, float target, float k, float d) {
        return v + (target - v) * (1f - (float) Math.exp(-k * d));
    }

    /** Single reusable spring result; callers copy both values out right away. */
    private static final float[] SPRING = new float[2];

    /** Critically-ish damped spring (toggle overshoot), identical to the web. */
    private static float[] spring(float v, float vel, float target, float d, float k, float damp) {
        float acc = (target - v) * k - vel * damp;
        float nv = vel + acc * d;
        SPRING[0] = v + nv * d;
        SPRING[1] = nv;
        return SPRING;
    }

    // -------------------------------------------------------------- animation

    private static final class CardAnim {
        float hover;
        /** Spring-driven hover lift, so the card overshoots a hair and settles. */
        float lift;
        float liftVel;
        float onA;
        float vel;
        float glow;
        float expand;
        float spin;
        float press;
        float flash;
        boolean open;

        CardAnim(boolean on) {
            onA = on ? 1f : 0f;
            glow = on ? 1f : 0f;
        }
    }

    private static final class SetAnim {
        float a;
        float va;
        float pw = -1f;

        SetAnim(boolean on) {
            a = on ? 1f : 0f;
        }
    }

    /** One section label row above a group of cards. */
    private static final class GroupHeader {
        final ModuleSection section;
        final float y;
        final float h;

        GroupHeader(ModuleSection section, float y, float h) {
            this.section = section;
            this.y = y;
            this.h = h;
        }
    }

    private static final class CardRect {
        final Module module;
        final float x;
        final float y;
        final float w;
        final float h;
        final int index;

        CardRect(Module module, float x, float y, float w, float h, int index) {
            this.module = module;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.index = index;
        }
    }

    private CardAnim anim(Module m) {
        return cardAnims.computeIfAbsent(m, k -> new CardAnim(k.isEnabled()));
    }

    private SetAnim anim(Setting<?> s) {
        return setAnims.computeIfAbsent(s, k -> new SetAnim(k instanceof BooleanSetting b && b.isEnabled()));
    }

    // ------------------------------------------------------------------ layout

    private List<Module> visibleModules() {
        boolean secretUnlocked = SecretTabUnlock.isUnlocked();
        if (visibleModulesCache != null && cachedCategory == category
                && cachedCosmeticFilter == cosmeticFilter && cachedSearch.equals(search)
                && cachedSecretUnlocked == secretUnlocked && cachedCosmeticsOnly == cosmeticsOnly
                && cachedCosmeticSection == cosmeticSection) {
            return visibleModulesCache;
        }

        if (!search.isEmpty()) {
            String needle = search.toLowerCase(Locale.ROOT);
            boolean cosmeticSearch = cosmeticsOnly || category == ModuleCategory.COSMETICS;
            visibleModulesCache = ModuleManager.get().getModules().stream()
                    .filter(m -> cosmeticSearch || m.getCategory() != ModuleCategory.COSMETICS)
                    .filter(m -> !cosmeticSearch || m.getCategory() == ModuleCategory.COSMETICS)
                    .filter(m -> m.getCategory() != ModuleCategory.SECRET || secretUnlocked)
                    .filter(m -> m.getName().toLowerCase(Locale.ROOT).contains(needle)
                            || m.getDescription().toLowerCase(Locale.ROOT).contains(needle))
                    .toList();
        } else if (cosmeticsOnly) {
            visibleModulesCache = ModuleManager.get().getByCategory(ModuleCategory.COSMETICS).stream()
                    .filter(this::matchesCosmeticSection)
                    .sorted(Comparator
                            .comparingInt((Module m) -> m instanceof CosmeticPart part
                                    ? part.kind().ordinal() : 99)
                            .thenComparing(Module::getName))
                    .toList();
        } else if (category == ModuleCategory.SECRET && !secretUnlocked) {
            visibleModulesCache = List.of();
        } else if (category == ModuleCategory.COSMETICS) {
            // Sorted by kind (Capes, Wings, Hats, Aura) and then by name, so the
            // grid always reads in the same order as the sub-tabs above it.
            visibleModulesCache = ModuleManager.get().getByCategory(ModuleCategory.COSMETICS).stream()
                    .filter(m -> cosmeticFilter == null
                            ? !(m instanceof CosmeticPart part && part.kind() == CosmeticKind.BLC_ICONS)
                            : (m instanceof CosmeticPart part && part.kind() == cosmeticFilter))
                    .sorted(Comparator
                            .comparingInt((Module m) -> m instanceof CosmeticPart part
                                    ? part.kind().ordinal() : 99)
                            .thenComparing(Module::getName))
                    .toList();
        } else {
            // Cosmetics live only in their own tab; a normal tab never lists them.
            visibleModulesCache = ModuleManager.get().getByCategory(category).stream()
                    .filter(m -> category == ModuleCategory.COSMETICS || !isCosmetic(m))
                    .toList();
        }

        cachedCategory = category;
        cachedCosmeticFilter = cosmeticFilter;
        cachedSearch = search;
        cachedSecretUnlocked = secretUnlocked;
        cachedCosmeticsOnly = cosmeticsOnly;
        cachedCosmeticSection = cosmeticSection;
        cardLayoutDirty = true;
        return visibleModulesCache;
    }

    /** A cosmetic, whatever category it was registered under. */
    private static boolean isCosmetic(Module module) {
        return module.getCategory() == ModuleCategory.COSMETICS
                || module.getClass().getPackageName().endsWith(".cosmetics");
    }

    private boolean matchesCosmeticSection(Module module) {
        if (cosmeticSection == CosmeticSection.ALL) {
            return true;
        }
        if (cosmeticSection == CosmeticSection.PREMIUM) {
            return module.isFavorited();
        }

        String type = module instanceof CatalogCosmetic catalog ? catalog.entry().type() : "";
        CosmeticKind kind = module instanceof CosmeticPart part ? part.kind() : null;
        return switch (cosmeticSection) {
            case CAPES -> type.equals("CAPE") || kind == CosmeticKind.CAPE;
            case ACCESSORIES -> (kind == CosmeticKind.ACCESSORY || kind == CosmeticKind.HAT)
                    && !isPetType(type);
            case BOOTS -> type.equals("BOOTS");
            case BANDANAS -> type.equals("BANDANA") || kind == CosmeticKind.BANDANA;
            case SHIELDS -> type.equals("SHIELD");
            case WINGS -> type.equals("WINGS") || kind == CosmeticKind.WINGS;
            case WEAPONS -> type.equals("SWORD") || type.equals("BOW");
            case PETS -> isPetType(type);
            case AURAS -> type.equals("AURA") || kind == CosmeticKind.AURA;
            case ICONS -> kind == CosmeticKind.NAMETAG;
            case BLC_ICONS -> type.equals("BLC_NAMETAG_ICON") || kind == CosmeticKind.BLC_ICONS;
            case ALL -> kind != CosmeticKind.BLC_ICONS;
            case PREMIUM -> true;
        };
    }

    private static boolean isPetType(String type) {
        return type.equals("PET") || type.equals("PLAYER_PET");
    }

    private static List<ModuleCategory> visibleCategories() {
        return java.util.Arrays.stream(ModuleCategory.values())
                .filter(cat -> cat != ModuleCategory.SECRET || SecretTabUnlock.isUnlocked())
                .toList();
    }

    /** Cards start below the cosmetics sub-tab row when it is shown. */
    private float cardsTop() {
        return showsCosmeticTabs() ? AY + SUBTAB_H + SUBTAB_GAP : AY;
    }

    private boolean showsCosmeticTabs() {
        return !cosmeticsOnly && category == ModuleCategory.COSMETICS && search.isEmpty();
    }

    /** The little model preview only makes sense while browsing cosmetics. */
    private boolean showsCosmeticPreview() {
        return cosmeticsOnly || (category == ModuleCategory.COSMETICS && search.isEmpty());
    }


    private float contentW() {
        // The inspector column is always reserved, so the card grid never
        // slides under it when a module's settings open.
        return SET_X - AX - 12f;
    }

    private int columns() {
        return COLUMNS;
    }

    /** Search field, sitting left of the clock and the player pill. */
    private float searchX() {
        return VW - 16f - PLAYER_PILL_W - 8f - 44f - 8f - SEARCH_W;
    }

    private float columnWidth() {
        int cols = columns();
        return (contentW() - GAP * (cols - 1)) / (float) cols;
    }

    private float cardWidth() {
        float scale = Math.max(0.6f, Math.min(1f, ClientSettings.cardWidthScale()));
        return columnWidth() * scale;
    }

    /** The inspector column doubles as the cosmetics preview. */
    private float previewX() {
        return SET_X + SET_PAD;
    }

    private float previewY() {
        return SET_Y + 46f;
    }

    private float previewW() {
        return SET_W - SET_PAD * 2f;
    }

    private float previewH() {
        return SET_H - 74f;
    }

    /** All settings of a module plus its "Reset" row, rebuilt when the list changes. */
    private List<Setting<?>> visibleSettings(Module module) {
        List<Setting<?>> own = module.getSettings();
        long stamp = settingsStamp(own);
        List<Setting<?>> cached = settingsCache.get(module);
        Long previous = settingsStamp.get(module);
        if (cached != null && previous != null && previous == stamp) {
            return cached;
        }
        List<Setting<?>> list = new ArrayList<>(own);
        if (!list.contains(module.resetAction())) {
            list.add(module.resetAction());
        }
        List<Setting<?>> fixed = List.copyOf(list);
        settingsCache.put(module, fixed);
        settingsStamp.put(module, stamp);
        return fixed;
    }

    /** Cheap change detector for a module's setting list (some edit theirs live). */
    private static long settingsStamp(List<Setting<?>> own) {
        int n = own.size();
        long first = n == 0 ? 0 : System.identityHashCode(own.get(0));
        long last = n == 0 ? 0 : System.identityHashCode(own.get(n - 1));
        return n * 2654435761L ^ first * 31L ^ last << 17;
    }

    private static float subTabWidth(String label) {
        return Draw.uiWidth(label, false) * S_LABEL + SUBTAB_PAD * 2f;
    }

    private float cardHeight(Module m) {
        CardAnim a = anim(m);
        if (m != expandedModule || ClientSettings.popupSettingsEnabled() || a.expand < 0.001f) {
            return CARD_H;
        }
        return CARD_H + a.expand * (settingsHeight(m) + 16f);
    }

    private float settingsHeight(Module m) {
        float h = 0f;
        for (Setting<?> s : visibleSettings(m)) {
            h += rowHeight(s);
        }
        if (previewModule(m) != null) {
            h += MODULE_PREVIEW_H;
        }
        return h;
    }

    private float rowHeight(Setting<?> s) {
        if (s instanceof BooleanSetting) {
            return 24f;
        }
        if (s instanceof ActionSetting) {
            return 26f;
        }
        if (s instanceof NumberSetting) {
            return 34f;
        }
        if (s instanceof ModeSetting) {
            return 26f;
        }
        if (s instanceof TextSetting) {
            return 28f;
        }
        if (s instanceof KeybindSetting) {
            return 26f;
        }
        if (s instanceof ColorSetting c) {
            return 26f + (isColorOpen(c) ? 14f + 72f + 4 * 22f : 0f);
        }
        return 26f;
    }

    private boolean isColorOpen(ColorSetting c) {
        return colorOpen.getOrDefault(c, false);
    }

    // ------------------------------------------------------------ module previews

    /**
     * HUD modules that show a self-contained panel and therefore can be drawn
     * inside the settings accordion without depending on the current screen.
     * Interactive HUDs (waypoints, target info, inventories) are left out.
     */
    private HudModule previewModule(Module m) {
        if (!(m instanceof HudModule hud)) {
            return null;
        }
        return switch (m.getName()) {
            case "Watermark", "Potion Status", "Keystrokes", "FPS", "CPS", "Clock", "Session",
                 "Coordinates", "Ping", "Armor Status", "Speed", "Memory", "TPS", "Uptime",
                 "Stats" -> hud;
            default -> null;
        };
    }

    private void drawModulePreview(GuiGraphicsExtractor gfx, Module m, float x, float y, float w, float alpha) {
        HudModule hud = previewModule(m);
        if (hud == null) {
            return;
        }
        float h = MODULE_PREVIEW_H - 4f;
        if (alpha < 0.02f || w < 40f) {
            return;
        }
        rrF(gfx, x, y, w, h, 8f, fade(B(72), alpha));
        roF(gfx, x, y, w, h, 8f, fade(W(16), alpha));
        Draw.ui(gfx, "PREVIEW", x + 9f, y + 6f, fade(INK_FAINT, alpha), S_TEXT, false, false);

        int sx0 = Math.round(x + 1f);
        int sy0 = Math.round(y + 15f);
        int sx1 = Math.round(x + w - 1f);
        int sy1 = Math.round(y + h - 1f);
        if (sx1 <= sx0 || sy1 <= sy0) {
            return;
        }

        float oldX = hud.x;
        float oldY = hud.y;
        float oldW = hud.width;
        float oldH = hud.height;
        gfx.enableScissor(sx0, sy0, sx1, sy1);
        try {
            hud.x = x + 12f;
            hud.y = y + 26f;
            hud.renderScaled(new HudDrawContext(gfx, Minecraft.getInstance(), 0f, (int) VW, (int) VH), 0f, true, false);
        } catch (RuntimeException ignored) {
            // A preview must never take the whole dashboard down.
        } finally {
            gfx.disableScissor();
            hud.x = oldX;
            hud.y = oldY;
            hud.width = oldW;
            hud.height = oldH;
        }
    }

    /** Uniform three-column grid; an expanded card grows its whole row. */
    private void ensureCardLayout() {
        List<Module> modules = visibleModules();
        float currentTop = cardsTop();
        boolean popupSettings = ClientSettings.popupSettingsEnabled();
        float currentContentW = contentW();
        if (!cardLayoutDirty && cachedCardsTop == currentTop && cachedPopupSettings == popupSettings
                && cachedContentW == currentContentW) {
            return;
        }

        if (expandedModule != null) {
            expandedIndex = modules.indexOf(expandedModule);
            if (expandedIndex < 0) {
                anim(expandedModule).open = false;
                expandedModule = null;
                expandedIndex = -1;
            }
        }
        float columnWidth = columnWidth();
        float currentWidth = cardWidth();
        List<CardRect> bases = new ArrayList<>();
        List<GroupHeader> headers = new ArrayList<>();
        float y = currentTop;
        int cols = columns();
        int index = 0;
        ModuleSection currentSection = null;
        // Section rows belong to the ??? tab itself, not to search results that
        // happen to include its modules from another category.
        boolean groupBySection = category == ModuleCategory.SECRET && search.isEmpty();
        while (index < modules.size()) {
            // The ??? tab draws a small section row before each module group.
            ModuleSection section = groupBySection ? modules.get(index).getSection() : null;
            if (section != null && section != currentSection) {
                currentSection = section;
                headers.add(new GroupHeader(section, y, GROUP_HEADER_H));
                y += GROUP_HEADER_H;
            }
            int rowCount = Math.min(cols, modules.size() - index);
            float rowHeight = CARD_H;
            if (expandedIndex >= index && expandedIndex < index + rowCount && !popupSettings) {
                rowHeight = cardHeight(expandedModule);
            }
            for (int column = 0; column < rowCount; column++) {
                bases.add(new CardRect(modules.get(index + column), AX + column * (columnWidth + GAP),
                        y, currentWidth, rowHeight, index + column));
            }
            y += rowHeight + CARD_GAP_Y;
            index += rowCount;
        }
        cardBases = List.copyOf(bases);
        groupHeaders = List.copyOf(headers);
        gridHeight = modules.isEmpty() ? 0f : y - currentTop - CARD_GAP_Y;
        cachedCardsTop = currentTop;
        cachedPopupSettings = popupSettings;
        cachedContentW = currentContentW;
        cardLayoutDirty = false;
    }

    private List<CardRect> cardLayout() {
        ensureCardLayout();
        visibleCardRects.clear();
        visibleGroupHeaders.clear();
        float offset = Math.min(scroll, maxScroll());
        float top = cardsTop();
        float bottom = AY + AH;
        for (GroupHeader header : groupHeaders) {
            float y = header.y - offset;
            if (y + header.h < top) {
                continue;
            }
            if (y > bottom) {
                break;
            }
            visibleGroupHeaders.add(new GroupHeader(header.section, y, header.h));
        }
        for (CardRect base : cardBases) {
            float y = base.y - offset;
            if (y + base.h < top) {
                continue;
            }
            if (y > bottom) {
                break;
            }
            float height = base.module == expandedModule ? cardHeight(base.module) : CARD_H;
            visibleCardRects.add(new CardRect(base.module, base.x, y, cardWidth(), height,
                    base.index));
        }
        return visibleCardRects;
    }

    /**
     * While a corner-radius slider is dragged the dashboard chrome is hidden so
     * the user only sees the module cards (all of them, or just the edited one).
     */
    private boolean radiusFocusActive() {
        if (draggedSlider == null) {
            return false;
        }
        String name = draggedSlider.getName();
        return name.equals("Corner Radius") || name.equals("Module Radius");
    }

    private boolean globalRadiusFocus() {
        return draggedSlider != null && draggedSlider.getName().equals("Module Radius");
    }

    /** Module whose own radius is being dragged, or null for the global slider. */
    private Module radiusFocusModule() {
        if (!radiusFocusActive() || globalRadiusFocus()) {
            return null;
        }
        for (Module m : ModuleManager.get().getModules()) {
            if (m.roundness() == draggedSlider) {
                return m;
            }
        }
        return null;
    }

    private float maxScroll() {
        ensureCardLayout();
        // Cards start at cardsTop(), not at AY, so the visible height is
        // smaller whenever the cosmetics sub-tabs are shown. The same inset as
        // the scissor keeps the last row fully reachable.
        float viewport = (AY + AH - MODULE_BOTTOM_INSET) - cardsTop();
        return Math.max(0f, gridHeight - viewport);
    }

    private float appear(int i) {
        // Stagger only the first screenful; cards further down must not stay
        // invisible once the category is fully faded in (long lists such as
        // Cosmetics earlier scrolled into an empty area).
        float delay = Math.min(i, 10) * 0.035f;
        float t = Anim.clamp01((catAnim - delay) / 0.55f);
        // Ease out instead of a linear ramp: the cards arrive with a quick
        // start and settle gently, which reads as motion rather than a wipe.
        return 1f - (1f - t) * (1f - t) * (1f - t);
    }

    private CardRect hitCard(float x, float y) {
        return hitCard(x, y, cardLayout());
    }

    private CardRect hitCard(float x, float y, List<CardRect> cards) {
        for (CardRect c : cards) {
            if (inRect(x, y, c.x, c.y, c.w, c.h)) {
                return c;
            }
        }
        return null;
    }

    private static final class Row {
        final Setting<?> setting;
        final float x;
        final float y;
        final float w;
        final float h;

        Row(Setting<?> setting, float x, float y, float w, float h) {
            this.setting = setting;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }
    }

    /** A collapsible group of the inspector's settings. */
    private enum SettingSection {
        OPTIONS("OPTIONS"),
        SLIDERS("SLIDERS"),
        COLORS("COLORS");

        final String label;

        SettingSection(String label) {
            this.label = label;
        }

        static SettingSection of(Setting<?> s) {
            if (s instanceof ColorSetting) {
                return COLORS;
            }
            if (s instanceof NumberSetting) {
                return SLIDERS;
            }
            return OPTIONS;
        }
    }

    /** One separated inspector card: a header row plus the settings it holds. */
    private static final class Section {
        final SettingSection kind;
        final float x;
        final float y;
        final float w;
        final float headerH;
        final boolean open;
        final List<Row> rows = new ArrayList<>();
        float h;

        Section(SettingSection kind, float x, float y, float w, float headerH, boolean open) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.w = w;
            this.headerH = headerH;
            this.open = open;
        }
    }

    private List<Row> settingsLayout(CardRect c) {
        List<Row> rows = new ArrayList<>();
        float y = c.y + CARD_H + 10f;
        float x = c.x + CARD_PAD + 4f;
        float w = c.w - (CARD_PAD + 4f) * 2f;
        for (Setting<?> s : visibleSettings(c.module)) {
            float h = rowHeight(s);
            rows.add(new Row(s, x, y, w, h));
            y += h;
        }
        return rows;
    }

    // ------------------------------------------------------------------- draw

    private static int W(int a) {
        return Theme.withAlpha(WHITE, a);
    }

    private static int B(int a) {
        return Theme.withAlpha(0x000000, a);
    }

    private static int fade(int argb, float a) {
        int al = Math.round(((argb >>> 24) & 0xFF) * Anim.clamp01(a));
        return (al << 24) | (argb & 0xFFFFFF);
    }

    /** Rounded rect at a float position (keeps the sub-pixel offset). */
    private static void rrF(GuiGraphicsExtractor gfx, float x, float y, float w, float h, float r, int argb) {
        if (w <= 0f || h <= 0f) {
            return;
        }
        // Antialiased SDF shape: integer roundedRect turned every corner into a
        // stair step once the dashboard scaled it up.
        Draw.shapeF(gfx, x, y, w, h, r, argb);
    }

    private static void roF(GuiGraphicsExtractor gfx, float x, float y, float w, float h, float r, int argb) {
        if (w <= 0f || h <= 0f) {
            return;
        }
        Draw.pushSnap(gfx, x, y);
        Draw.roundedOutline(gfx, Math.round(x), Math.round(y), Math.round(w), Math.round(h), Math.round(r), argb);
        Draw.popSnap(gfx);
    }

    /**
     * Non-refractive glass: the layered translucent sheet used when the shader
     * path is switched off. It is still frosted glass over the scene, never a
     * flat or opaque Minecraft rectangle.
     */
    private static void glassFallback(GuiGraphicsExtractor gfx, float x, float y, float w, float h,
                                      float r, float alpha) {
        if (alpha < 0.01f || w <= 0f || h <= 0f) {
            return;
        }
        Draw.glassPanel(gfx, Math.round(x), Math.round(y), Math.round(w), Math.round(h),
                Math.round(r), GLASS_CARD_TINT, Math.max(0.05f, Math.min(1f, alpha)));
    }

    /**
     * Soft bottom fade so scrolled rows dissolve into the window edge instead of
     * being clipped flush against the rim. Bands are translucent, never opaque.
     */
    private static void bottomFade(GuiGraphicsExtractor gfx, float x, float y, float w, float h,
                                   int tint, float alpha) {
        if (alpha < 0.02f || w <= 0f || h <= 0f) {
            return;
        }
        int bands = 8;
        for (int i = 0; i < bands; i++) {
            float t = (i + 1) / (float) bands;
            int a = Math.round(t * t * 238f * alpha);
            Draw.shapeF(gfx, x, y + h * i / bands, w, h / bands + 0.6f, 0f,
                    (a << 24) | (tint & 0xFFFFFF));
        }
    }

    private void drawShell(GuiGraphicsExtractor gfx) {
        if (!ClientSettings.dashboardBackgroundEnabled()) {
            // "No background" mode: the module rows and text float directly
            // over the game instead of sitting on the app surface.
            return;
        }
        // Floating window: a soft, layered contact shadow and one continuous
        // liquid-glass sheet. There is deliberately no plate underneath — the
        // shader is the only thing that fills the window, so the scene stays
        // refracted instead of being covered by an opaque rectangle.
        if (ClientSettings.liquidGlassEnabled()) {
            Draw.liquidGlass(gfx, Math.round(APP_X), Math.round(APP_Y), Math.round(APP_W),
                    Math.round(APP_H), Math.round(APP_R),
                    GLASS_WINDOW_TINT, 0.50f, 0f, GLASS_RIM_ALPHA);
        } else {
            glassFallback(gfx, APP_X, APP_Y, APP_W, APP_H, APP_R, 0.90f);
        }
        // The nav strip reads as its own pane: a translucent top-light wash,
        // then a hairline that divides the top bar from the module area.
        Draw.shapeF(gfx, APP_X + 1f, APP_Y + 1f, APP_W - 2f, NAV_H - 1f,
                Math.max(0f, APP_R - 1f), 0x08FFFFFF);
        Draw.shapeF(gfx, APP_X + APP_R, APP_Y + NAV_H, APP_W - APP_R * 2f, 1f, 0.5f,
                0x22FFFFFF);
        // Fine outer rim so the window reads as a floating pane.
        roF(gfx, APP_X, APP_Y, APP_W, APP_H, APP_R, 0x38FFFFFF);
    }

    /**
     * Dashboard background sheet. "Glass" keeps the original refractive look;
     * the other Dashboard Style values reuse the same vocabulary as module cards.
     */
    private static void drawPanel(GuiGraphicsExtractor gfx, float x, float y, float w, float h, float r,
                                  float alpha) {
        if (alpha < 0.01f || w <= 0f || h <= 0f) {
            return;
        }
        int ix = Math.round(x);
        int iy = Math.round(y);
        int iw = Math.round(w);
        int ih = Math.round(h);
        int ir = Math.round(r);
        String style = ClientSettings.dashboardStyle();

        if (ClientSettings.STYLE_FROSTED.equals(style)) {
            Draw.frostedGlass(gfx, ix, iy, iw, ih, ir, GLASS_PANE_TINT, 0.92f * alpha, 0f, 64);
            return;
        }
        if ("Clear".equals(style)) {
            Draw.liquidGlassClear(gfx, ix, iy, iw, ih, ir, GLASS_PANE_TINT,
                    0.34f * alpha, 0f, Math.round(52 * alpha));
            return;
        }
        if ("Solid".equals(style)) {
            // "Solid" is simply the densest glass: the shader still refracts the
            // scene and draws the rim, it just lets less of the scene through.
            Draw.liquidGlass(gfx, ix, iy, iw, ih, ir, GLASS_PANE_TINT, 0.86f * alpha, 0f,
                    Math.round(40 * alpha));
            return;
        }

        // Inspector pane: the same smoked glass as the window, a touch lighter
        // so the settings column reads as an elevated surface.
        Draw.liquidGlass(gfx, ix, iy, iw, ih, ir, GLASS_PANE_TINT, 0.58f * alpha, 0f,
                Math.round(GLASS_RIM_ALPHA * alpha));
    }


    /** Glass pill switch: smoked track, white body when on. */
    private static void switchLight(GuiGraphicsExtractor gfx, float x, float y, float w, float h, float on) {
        Draw.switchF(gfx, x, y, w, h, on);
    }

    /**
     * Pill switch, strictly monochrome: frosted ice-white when on, charcoal
     * track when off, dark charcoal thumb. Delegates to the shared switch so
     * cards, inspector rows and every other toggle use the same geometry.
     */
    private static void toggleSwitch(GuiGraphicsExtractor gfx, float x, float y, float w, float h, float on) {
        Draw.switchF(gfx, x, y, w, h, on);
    }

    /** Key label shown next to "KeyBind:" in a module row. */
    private static String keybindLabel(Module module) {
        try {
            String name = module.toggleKeySetting().getDisplayName();
            return name == null || name.isBlank() ? "Unbound" : name;
        } catch (RuntimeException ignored) {
            return "Unbound";
        }
    }

    /** Card name size: full size when it fits, else the largest that does. */
    private static float cardNameScale(String name, float available) {
        if (Draw.uiWidth(name, true) * S_NAME <= available) {
            return S_NAME;
        }
        for (float scale = S_NAME - 0.02f; scale >= 0.86f; scale -= 0.02f) {
            if (Draw.uiWidth(name, true) * scale <= available) {
                return scale;
            }
        }
        return 0.86f;
    }

    /** Centre of the info marker after a card's name, shared by draw and click. */
    private static float cardInfoX(Module module, float x, float w) {
        float nameScale = cardNameScale(module.getName(), w - 90f);
        String nameText = fit(module.getName(), w - 90f, nameScale, true);
        return x + 14f + Draw.uiWidth(nameText, true) * nameScale + 8f;
    }

    /** Glass slider with a white knob. */
    private static void sliderLight(GuiGraphicsExtractor gfx, float x, float y, float w, float frac, float alpha) {
        Draw.sliderF(gfx, x, y, w, frac, fade(0xF2F2F7, alpha), true);
    }

    /** Glass control chip (mode pills, text fields, keybind fields). */
    private static void controlPill(GuiGraphicsExtractor gfx, float x, float y, float w, float h,
                                    boolean hot, float alpha) {
        Draw.shapeF(gfx, x, y, w, h, h / 2f, fade(W(hot ? 54 : 30), alpha));
        Draw.shapeF(gfx, x + 1f, y + 1f, w - 2f, h - 2f, (h - 2f) / 2f, fade(B(hot ? 100 : 72), alpha));
        // Rim: the interactive fields are the important rows, so they read as
        // outlined controls instead of flat text.
        roF(gfx, x, y, w, h, h / 2f, fade(W(hot ? 96 : 46), alpha));
    }

    /** Every module category is a nav tab; configs lives in the bottom row. */
    private List<ModuleCategory> sidebarCategories() {
        return visibleCategories().stream()
                .filter(cat -> cat != ModuleCategory.SETTINGS)
                .toList();
    }

    /** One representative vanilla item per category. */
    private static ItemStack categoryIcon(ModuleCategory cat) {
        ItemStack cached = CATEGORY_ICONS.get(cat);
        if (cached != null) {
            return cached;
        }
        ItemStack stack;
        try {
            stack = new ItemStack(switch (cat) {
                case HUD -> Items.CLOCK;
                case RENDER -> Items.ENDER_EYE;
                case UTILITY -> Items.CRAFTING_TABLE;
                case COSMETICS -> Items.ELYTRA;
                case SETTINGS -> Items.COMPARATOR;
                case SECRET -> Items.NETHER_STAR;
            });
        } catch (RuntimeException componentsNotBoundYet) {
            // The dashboard is drawn over the title screen too, where item
            // components may still be unbound; a tab icon must never crash it.
            return ItemStack.EMPTY;
        }
        CATEGORY_ICONS.put(cat, stack);
        return stack;
    }

    /** Item icon at a 16x16 design-space slot. */
    private static void drawStackIcon(GuiGraphicsExtractor gfx, ItemStack stack, float x, float y) {
        if (stack.isEmpty()) {
            return;
        }
        Draw.pushSnap(gfx, x, y);
        gfx.item(stack, Math.round(x), Math.round(y));
        Draw.popSnap(gfx);
    }


    /** Rects of the navigation tabs, rebuilt while the bar is drawn. */
    private final List<NavTab> navTabs = new ArrayList<>();

    private record NavTab(ModuleCategory category, boolean hudEditor, CosmeticSection section,
                          float x, float y, float w, float h) {
    }

    private static float navTabWidth(String label) {
        return Draw.uiWidth(label, false) * 0.78f + 30f;
    }

    /** Horizontal navigation: brand, module tabs, search, clock and player pill. */
    private void drawTopBar(GuiGraphicsExtractor gfx) {
        navTabs.clear();
        float mark = 26f;
        float my = (NAV_H - mark) / 2f;
        gfx.blitSprite(RenderPipelines.GUI_TEXTURED, BRAND_SPRITE,
                Math.round(NAV_PAD), Math.round(my), Math.round(mark), Math.round(mark));
        float brandX = NAV_PAD + mark + 9f;
        Draw.ui(gfx, "OCTO", brandX, 9f, INK, 1.12f, true, false);
        Draw.ui(gfx, "CLIENT v2.2.0", brandX + 1f, 23f, INK_MUTED, 0.56f, false, false);

        float tabY = (NAV_H - TAB_H) / 2f;
        float x = brandX + 82f;
        if (!cosmeticsOnly) {
            // Module tabs, then the HUD editor shortcut, then Client Settings at
            // the far right of the group, matching the reference order.
            for (ModuleCategory cat : visibleCategories()) {
                if (cat == ModuleCategory.SETTINGS) {
                    continue;
                }
                String label = cat.title;
                float w = navTabWidth(label);
                boolean active = search.isEmpty() && cat == category;
                drawNavTab(gfx, cat, false, x, tabY, w, label, categoryGlyph(cat), active,
                        categoryCount(cat));
                navTabs.add(new NavTab(cat, false, null, x, tabY, w, TAB_H));
                x += w + TAB_GAP;
            }
            float hudW = navTabWidth("HUD Layout");
            drawNavTab(gfx, null, true, x, tabY, hudW, "HUD Layout", UiFonts.ICON_GAUGE, false, 0);
            navTabs.add(new NavTab(null, true, null, x, tabY, hudW, TAB_H));
            x += hudW + TAB_GAP;
            if (visibleCategories().contains(ModuleCategory.SETTINGS)) {
                float setW = navTabWidth("Settings");
                boolean active = search.isEmpty() && category == ModuleCategory.SETTINGS;
                drawNavTab(gfx, ModuleCategory.SETTINGS, false, x, tabY, setW, "Settings",
                        UiFonts.ICON_SLIDERS, active, 0);
                navTabs.add(new NavTab(ModuleCategory.SETTINGS, false, null, x, tabY, setW, TAB_H));
            }
        } else {
            // Cosmetics screen: the collection sections live in the same bar.
            for (CosmeticSection section : CosmeticSection.values()) {
                float w = navTabWidth(section.title);
                boolean active = section == cosmeticSection;
                drawNavTab(gfx, null, false, x, tabY, w, section.title, UiFonts.ICON_SHIRT, active, 0);
                navTabs.add(new NavTab(null, false, section, x, tabY, w, TAB_H));
                x += w + TAB_GAP;
            }
        }

        // Search pill.
        drawSearchBar(gfx);

        // Clock, then the account pill at the far right.
        String clock = java.time.LocalTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
        Draw.uiCentered(gfx, clock, VW - 16f - PLAYER_PILL_W - 8f - 22f, 18f, INK, 0.92f, false, false);
        drawPlayerPill(gfx);
    }

    private void drawNavTab(GuiGraphicsExtractor gfx, ModuleCategory cat, boolean hudEditor,
                            float x, float y, float w, String label, int glyph,
                            boolean active, int count) {
        boolean hover = inside && inRect(mx, my, x, y, w, TAB_H);
        if (active) {
            // Clean underline below the active tab, matching the reference header.
            Draw.shapeF(gfx, x + 6f, y + TAB_H - 1.5f, w - 12f, 1.6f, 0.8f,
                    0xF0FFFFFF);
        } else if (hover) {
            Draw.shapeF(gfx, x, y, w, TAB_H, 7f, W(12));
        }
        float ix = x + 11f;
        Draw.uiIcon(gfx, glyph, ix, y + TAB_H / 2f, active ? 0xFFFFFFFF : (hover ? INK_SOFT : INK_MUTED), 0.64f);
        Draw.ui(gfx, label, ix + 8f, y + (TAB_H - 8f * 0.80f) / 2f + 1f,
                active ? 0xFFFFFFFF : (hover ? INK : INK_MUTED), 0.80f, active, false);
    }

    /** Account chip: name, rank or "Lifetime", head and the online dot. */
    private void drawPlayerPill(GuiGraphicsExtractor gfx) {
        float x = VW - 16f - PLAYER_PILL_W;
        float y = 8f;
        float h = NAV_H - 16f;
        Draw.liquidGlass(gfx, Math.round(x), Math.round(y), Math.round(PLAYER_PILL_W),
                Math.round(h), 9, GLASS_CARD_TINT, 0.70f, 0f, GLASS_RIM_ALPHA);
        String name = minecraft.player != null ? minecraft.player.getName().getString() : "Player";
        Ranks.Rank rank = minecraft.player == null ? null
                : Ranks.of(minecraft.player.getGameProfile().id(), name);
        Draw.ui(gfx, fit(name, PLAYER_PILL_W - 48f, 0.76f, true), x + 34f, y + 5f,
                INK, 0.76f, true, false);
        Draw.ui(gfx, rank != null ? rank.label() : "Lifetime", x + 34f, y + 18f,
                rank != null ? monochrome(rank.color()) : INK_FAINT, 0.56f, false, false);
        drawPlayerHead(gfx, x + 6f, y + 5f, 22f,
                name.isEmpty() ? "O" : name.substring(0, 1).toUpperCase(Locale.ROOT));
        // Status dot with a dark collar so it stays readable on the pale rim.
        Draw.shapeF(gfx, x + PLAYER_PILL_W - 14f, y + h / 2f - 4f, 8f, 8f, 4f, 0x66000000);
        Draw.shapeF(gfx, x + PLAYER_PILL_W - 13f, y + h / 2f - 3f, 6f, 6f, 3f, 0xFF22C55E);
    }

    /** Top bar: greeting on the left, the client clock centred, tools right. */
    private void drawHeader(GuiGraphicsExtractor gfx) {
        String name = minecraft.player != null ? minecraft.player.getName().getString() : "Player";
        Draw.ui(gfx, fit("Hello, " + name, 300f, 0.98f), AX + 10f, 22f, INK, 0.98f, false, false);
        String clock = java.time.LocalTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
        Draw.uiCentered(gfx, clock, VW / 2f, 20f, accent(), 0.98f, true, false);

        // Two square tool buttons that open existing pages (settings, HUD
        // editor), so the header cluster is functional instead of decorative.
        float by = (AY - HEADER_BTN) / 2f;
        float right = searchX() - HEADER_BTN_GAP;
        float hudX = right - HEADER_BTN;
        float setX = hudX - HEADER_BTN_GAP - HEADER_BTN;
        headerButton(gfx, setX, by, UiFonts.ICON_SLIDERS,
                category == ModuleCategory.SETTINGS && search.isEmpty());
        headerButton(gfx, hudX, by, UiFonts.ICON_GAUGE, false);
    }

    private void headerButton(GuiGraphicsExtractor gfx, float x, float y, int glyph, boolean active) {
        boolean hover = inside && inRect(mx, my, x, y, HEADER_BTN, HEADER_BTN);
        // Glass button; the active state is a brighter rim, not a flat plate.
        Draw.liquidGlass(gfx, Math.round(x), Math.round(y), Math.round(HEADER_BTN),
                Math.round(HEADER_BTN), 9, GLASS_CARD_TINT,
                active ? 0.82f : (hover ? 0.76f : 0.70f), hover ? 0.35f : 0f,
                active ? 110 : (hover ? 60 : 30));
        Draw.uiIcon(gfx, glyph, x + HEADER_BTN / 2f, y + HEADER_BTN / 2f,
                active ? accent() : (hover ? INK : INK_MUTED), 0.68f);
    }

    /** Full-height nav panel: brand, module tabs with counts, general rows, user card. */
    private void drawSidebar(GuiGraphicsExtractor gfx) {
        // Brand block at the top of the rail: the octopus mark and the wordmark.
        drawBrand(gfx, "CLIENT");

        Draw.ui(gfx, "MODULES", SIDE_X + RAIL_PAD + 4f, 64f, INK_FAINT, 0.6f, false, false);
        List<ModuleCategory> cats = sidebarCategories();
        for (int i = 0; i < cats.size(); i++) {
            ModuleCategory cat = cats.get(i);
            boolean active = search.isEmpty() && cat == category;
            navRow(gfx, sidebarRowY(i), cat.title, categoryIcon(cat), categoryGlyph(cat),
                    active, categoryCount(cat), false);
        }
        // One marker for the whole category list, sliding between the rows instead
        // of jumping, so switching tabs reads as a movement.
        if (!sidebarCategories().isEmpty() && indY >= 0f) {
            float mh = SIDE_ROW_H - 12f;
            float mx = SIDE_X + RAIL_PAD;
            Draw.shapeF(gfx, mx - 1.5f, indY + 4f, 6.5f, mh + 4f, 3.25f,
                    Theme.withAlpha(accent(), 46));
            Draw.shapeF(gfx, mx, indY + 6f, 2.5f, mh, 1.25f, accent());
        }

        Draw.ui(gfx, "GENERAL", SIDE_X + RAIL_PAD + 4f, configRowY() - 17f, INK_FAINT, 0.6f, false, false);
        navRow(gfx, configRowY(), "Settings", generalIcon(GeneralTab.SETTINGS),
                UiFonts.ICON_SLIDERS, category == ModuleCategory.SETTINGS && search.isEmpty(), 0);
        navRow(gfx, hudRowY(), "HUD Layout", generalIcon(GeneralTab.HUD),
                UiFonts.ICON_GAUGE, false, 0);

        // Profile card pinned to the bottom, like the reference's account strip.
        float cardY = SIDE_Y + SIDE_H - 62f;
        float cardX = SIDE_X + 12f;
        float cardW = SIDE_W - 24f;
        if (ClientSettings.liquidGlassEnabled()) {
            Draw.liquidGlass(gfx, Math.round(cardX), Math.round(cardY), Math.round(cardW), 50, 8,
                    Theme.mix(0xFF0D0F14,
                            monochrome(0xFF000000 | ClientSettings.dashboardColorRgb()), 0.2f),
                    0.82f, 0f, 96);
        } else {
            glassFallback(gfx, cardX, cardY, cardW, 50f, 8f, 0.88f);
        }
        String name = minecraft.player != null ? minecraft.player.getName().getString() : "Player";
        rrF(gfx, cardX + 8f, cardY + 8f, 34f, 34f, 8f,
                Draw.withAlphaF(accent(), 0.18f));
        roF(gfx, cardX + 8f, cardY + 8f, 34f, 34f, 8f, Theme.withAlpha(accent(), 120));
        // The player's own skin head, so the card shows who is logged in.
        drawPlayerHead(gfx, cardX + 9f, cardY + 9f, 32f,
                name.isEmpty() ? "O" : name.substring(0, 1).toUpperCase(Locale.ROOT));
        Draw.ui(gfx, fit(name, cardW - 62f, 0.82f, true), cardX + 50f, cardY + 11f,
                INK, 0.82f, true, false);
        // Under the name sits the member's rank as its own coloured chip, so
        // HeadDev/Owner, Dev/Owner and Owner are told apart at a glance. Known
        // accounts also fall back to the role on their player list entry, so
        // every ranked member shows a chip instead of a blank label.
        Ranks.Rank rank = minecraft.player == null ? null
                : Ranks.of(minecraft.player.getGameProfile().id(), name);
        if (rank == null && minecraft.getConnection() != null) {
            var entry = minecraft.getConnection().getPlayerInfo(minecraft.player.getUUID());
            if (entry != null) {
                rank = entry.getTabListDisplayName() == null
                        ? null
                        : Ranks.byRole(entry.getTabListDisplayName().getString());
            }
        }
        if (rank != null) {
            float pillX = cardX + 50f;
            float pillY = cardY + 24f;
            float pillH = 16f;
            float textW = Math.min(Draw.uiWidth(rank.label(), true) * 0.7f, cardW - 78f);
            float pillW = textW + 20f;
            int rankInk = monochrome(rank.color());
            rrF(gfx, pillX, pillY, pillW, pillH, pillH / 2f, Theme.withAlpha(rankInk, 38));
            Draw.roundedOutline(gfx, Math.round(pillX), Math.round(pillY), Math.round(pillW),
                    Math.round(pillH), Math.round(pillH / 2f), Theme.withAlpha(rankInk, 120));
            Draw.shapeF(gfx, pillX + 7f, pillY + pillH / 2f - 1.5f, 3f, 3f, 1.5f, rankInk);
            Draw.ui(gfx, fit(rank.label(), textW, 0.7f, true), pillX + 13f, pillY + 4f,
                    rankInk, 0.7f, true, false);
        } else {
            Draw.ui(gfx, "Lifetime", cardX + 50f, cardY + 27f, INK_FAINT, 0.62f, false, false);
        }
        // Green online dot at the right of the card.
        Draw.shapeF(gfx, cardX + cardW - 18f, cardY + 28f, 6f, 6f, 3f, 0xFF22C55E);
    }

    /** The client mark, drawn from the logo sprite instead of a single letter. */
    private static final Identifier BRAND_SPRITE =
            Identifier.fromNamespaceAndPath("octoclient", "logo_silver");

    private void drawBrand(GuiGraphicsExtractor gfx, String wordmark) {
        float mark = 30f;
        float x = SIDE_X + 12f;
        float y = 10f;
        gfx.blitSprite(RenderPipelines.GUI_TEXTURED, BRAND_SPRITE,
                Math.round(x), Math.round(y), Math.round(mark), Math.round(mark));
        Draw.ui(gfx, wordmark, x + mark + 7f, 15f, INK, 1.25f, true, false);
        Draw.ui(gfx, "v2.2.0", x + mark + 8f, 33f, INK_FAINT, 0.6f, false, false);
    }

    /** Rows outside the module tabs: the client settings and the HUD editor. */
    private enum GeneralTab { SETTINGS, HUD }

    /** Item shown in the GENERAL rows of the sidebar. */
    private static ItemStack generalIcon(GeneralTab tab) {
        ItemStack cached = GENERAL_ICONS.get(tab);
        if (cached != null) {
            return cached;
        }
        ItemStack stack;
        try {
            stack = new ItemStack(tab == GeneralTab.SETTINGS ? Items.COMPARATOR : Items.ITEM_FRAME);
        } catch (RuntimeException componentsNotBoundYet) {
            return ItemStack.EMPTY;
        }
        GENERAL_ICONS.put(tab, stack);
        return stack;
    }

    /**
     * The local player's head as a player-head item (face plus hat layer, straight
     * from their skin) scaled into the profile card, with a letter fallback while
     * no world is loaded.
     */
    private void drawPlayerHead(GuiGraphicsExtractor gfx, float x, float y, float size, String fallback) {
        ItemStack head = playerHead();
        if (head.isEmpty()) {
            Draw.shapeF(gfx, x, y, size, size, 5f, 0xCC222933);
            roF(gfx, x, y, size, size, 5f, 0x38FFFFFF);
            Draw.uiCentered(gfx, fallback, x + size / 2f, y + size / 2f - 4f, INK, 0.85f, true, false);
            return;
        }
        float scale = size / 16f;
        Matrix3x2fStack pose = gfx.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);
        gfx.item(head, 0, 0);
        pose.popMatrix();
    }

    /** Cached player-head stack for the profile card (rebuilt when the name changes). */
    private static ItemStack PLAYER_HEAD_ITEM;
    private static String PLAYER_HEAD_NAME;

    private ItemStack playerHead() {
        if (minecraft.player == null) {
            return ItemStack.EMPTY;
        }
        String name = minecraft.player.getName().getString();
        if (name.equals(PLAYER_HEAD_NAME) && PLAYER_HEAD_ITEM != null) {
            return PLAYER_HEAD_ITEM;
        }
        try {
            ItemStack stack = new ItemStack(Items.PLAYER_HEAD);
            stack.set(DataComponents.PROFILE,
                    ResolvableProfile.createResolved(minecraft.player.getGameProfile()));
            PLAYER_HEAD_ITEM = stack;
            PLAYER_HEAD_NAME = name;
            return stack;
        } catch (RuntimeException componentsNotBoundYet) {
            return ItemStack.EMPTY;
        }
    }

    /**
     * One nav row: Minecraft item icon and label, optional count badge and the
     * accent marker when active. Over the title screen item components are not
     * bound yet, so the Font Awesome glyph stands in for the sprite.
     */
    private void navRow(GuiGraphicsExtractor gfx, float y, String label, ItemStack icon,
                        int fallbackGlyph, boolean active, int count) {
        navRow(gfx, y, label, icon, fallbackGlyph, active, count, true);
    }

    /** Same row, with control over the accent marker (categories share one sliding marker). */
    private void navRow(GuiGraphicsExtractor gfx, float y, String label, ItemStack icon,
                        int fallbackGlyph, boolean active, int count, boolean marker) {
        float x = SIDE_X + RAIL_PAD;
        float w = SIDE_W - RAIL_PAD * 2f;
        boolean hovered = inside && inRect(mx, my, x, y, w, SIDE_ROW_H);
        boolean glass = ClientSettings.liquidGlassEnabled();
        if (active) {
            if (glass) {
                // Tinted glass selection so the rail keeps the shared material.
                Draw.liquidGlass(gfx, Math.round(x), Math.round(y), Math.round(w),
                        Math.round(SIDE_ROW_H), 6, GLASS_CARD_TINT, 0.76f, 0f, 80);
            } else {
                glassFallback(gfx, x, y, w, SIDE_ROW_H, 6f, 0.72f);
            }
            if (marker) {
                rrF(gfx, x, y + 6f, 2.5f, SIDE_ROW_H - 12f, 1.25f, accent());
            }
        } else if (hovered) {
            rrF(gfx, x, y, w, SIDE_ROW_H, 6f, W(10));
        }
        if (!icon.isEmpty()) {
            // The Minecraft item tiles are the rail's visual anchor, so they run
            // larger than the label text next to them.
            float is = 20f;
            drawStackIcon(gfx, icon, x + 6f, y + (SIDE_ROW_H - is) / 2f);
        } else {
            Draw.uiIcon(gfx, fallbackGlyph, x + 17f, y + SIDE_ROW_H / 2f,
                    active ? accent() : (hovered ? INK_SOFT : INK_MUTED), 0.8f);
        }
        Draw.ui(gfx, fit(label, w - 58f, 0.9f), x + 31f, y + (SIDE_ROW_H - 8f * 0.9f) / 2f + 1f,
                active ? 0xFFEDEEF3 : (hovered ? INK : INK_MUTED), 0.9f, active, false);
        if (count > 0) {
            // Cosmetic tabs list thousands of entries; keep the badge readable.
            String c = count >= 1000 ? String.format(Locale.ROOT, "%.1fk", count / 1000f)
                    : Integer.toString(count);
            float tw = Draw.uiWidth(c, true) * 0.58f;
            float bw = Math.max(16f, tw + 9f);
            float bx = x + w - bw - 7f;
            rrF(gfx, bx, y + (SIDE_ROW_H - 14f) / 2f, bw, 14f, 7f,
                    active ? accent() : W(14));
            Draw.uiCentered(gfx, c, bx + bw / 2f, y + (SIDE_ROW_H - 8f * 0.58f) / 2f,
                    active ? 0xFFFFFFFF : INK_FAINT, 0.58f, true, false);
        }
    }

    /** How many modules a tab lists, shown as the small badge in the nav row. */
    private static int categoryCount(ModuleCategory cat) {
        int count = 0;
        for (Module module : ModuleManager.get().getModules()) {
            if (module.getCategory() == cat) {
                count++;
            }
        }
        return count;
    }

    /** Line icon for a nav tab, so it stays legible on the light active pill. */
    private static int categoryGlyph(ModuleCategory cat) {
        return switch (cat) {
            case HUD -> UiFonts.ICON_GAUGE;
            case RENDER -> UiFonts.ICON_EYE;
            case UTILITY -> UiFonts.ICON_SCREWDRIVER;
            case COSMETICS -> UiFonts.ICON_SHIRT;
            case SECRET -> UiFonts.ICON_SHIELD;
            case SETTINGS -> UiFonts.ICON_SLIDERS;
        };
    }

    /**
     * Item glyph that survives a screen drawn before item components are bound
     * (the dashboard and the cosmetics studio also open over the title screen).
     */
    private static void drawItemSafe(GuiGraphicsExtractor gfx, Item item, float x, float y) {
        try {
            ItemStack stack = new ItemStack(item);
            Draw.pushSnap(gfx, x, y);
            gfx.item(stack, Math.round(x), Math.round(y));
            Draw.popSnap(gfx);
        } catch (RuntimeException componentsNotBoundYet) {
            // No item registry yet: skip the glyph instead of taking the screen down.
        }
    }

    /** Vertical position of a rail tile, under the header. */
    private static float sidebarRowY(int index) {
        return 78f + index * SIDE_ROW_STEP;
    }

    /** The client settings row, under the GENERAL caption. */
    private float configRowY() {
        return sidebarRowY(sidebarCategories().size()) + 26f;
    }

    /** HUD editor row, right under the settings row. */
    private float hudRowY() {
        return configRowY() + SIDE_ROW_STEP;
    }

    private void drawCosmeticsSidebar(GuiGraphicsExtractor gfx) {
        drawBrand(gfx, "COSMETICS");
        Draw.ui(gfx, "COLLECTION", SIDE_X + RAIL_PAD + 4f, 64f, INK_FAINT, 0.6f, false, false);

        float pillX = SIDE_X + 12f;
        float pillW = SIDE_W - 24f;
        float rowH = 26f;
        float rowStep = 34f;
        for (int i = 0; i < CosmeticSection.values().length; i++) {
            CosmeticSection section = CosmeticSection.values()[i];
            float y = SIDE_Y + 78f + i * rowStep;
            boolean active = section == cosmeticSection;
            boolean hovered = inside && inRect(mx, my, pillX, y, pillW, rowH) && !active;
            if (active) {
                Draw.liquidGlass(gfx, Math.round(pillX), Math.round(y), Math.round(pillW),
                        Math.round(rowH), 6, GLASS_CARD_TINT, 0.76f, 0f, 80);
                Draw.shapeF(gfx, pillX, y + 6f, 2.5f, rowH - 12f, 1.25f, accent());
            } else if (hovered) {
                glassFallback(gfx, pillX, y, pillW, rowH, 6f, 0.42f);
            }
            int color = active ? 0xFFEDEEF3 : (hovered ? INK_SOFT : INK_MUTED);
            drawItemSafe(gfx, section.icon, pillX + 9f, y + 5f);
            Draw.ui(gfx, section.title, pillX + 32f, y + (rowH - 8f * 0.9f) / 2f + 1f,
                    color, 0.9f, active, false);
        }
    }

    /** Flat search field in the top bar, with the shortcut chip on the right. */
    private void drawSearchBar(GuiGraphicsExtractor gfx) {
        float x = searchX();
        float y = SEARCH_Y;
        float w = SEARCH_W;
        float h = SEARCH_H;
        float textScale = 0.78f;
        if (ClientSettings.liquidGlassEnabled()) {
            // Glass field instead of the black pill, so the topbar stays one material.
            Draw.liquidGlass(gfx, Math.round(x), Math.round(y), Math.round(w), Math.round(h), 6,
                    GLASS_CARD_TINT, 0.74f, focusA * 0.1f, focusA > 0.4f ? 140 : 80);
        } else {
            glassFallback(gfx, x, y, w, h, 6f, 0.88f);
            roF(gfx, x, y, w, h, 6f, focusA > 0.4f ? accent() : LINE);
        }
        Draw.uiIcon(gfx, UiFonts.ICON_SEARCH, x + 12f, y + h / 2f, INK_MUTED, 0.6f);

        float textX = x + 24f;
        float textY = y + (h - 8f * textScale) / 2f;
        if (!search.isEmpty()) {
            float tw = Draw.uiWidth(search, false) * textScale;
            if (searchSelectAll) {
                // Selected state: the whole query is highlighted like a text field.
                Draw.shapeF(gfx, textX - 2f, textY - 1f, tw + 6f, 9f, 3f,
                        Theme.withAlpha(accent(), 80));
            }
            Draw.ui(gfx, fit(search, w - 54f, textScale), textX, textY, INK, textScale,
                    false, false);
            if (searchFocused && !searchSelectAll && ((int) Math.floor(time * 2f)) % 2 == 0) {
                float caretX = textX + tw + 1f;
                rrF(gfx, caretX, textY, 1f, 9f, 0f, 0xCCD400FF);
            }
            boolean clearHover = inside && inRect(mx, my, x + w - 24f, y, 24f, h);
            Draw.uiIcon(gfx, UiFonts.ICON_XMARK, x + w - 12f, y + h / 2f,
                    clearHover ? INK : INK_FAINT, 0.62f);
        } else {
            Draw.ui(gfx, cosmeticsOnly ? "Search cosmetics" : "Search modules...",
                    textX, textY, INK_FAINT, textScale, false, false);
            String hint = "K";
            float hw = Draw.uiWidth(hint, false) * 0.55f + 9f;
            rrF(gfx, x + w - hw - 6f, y + 5f, hw, h - 10f, 4f, W(12));
            roF(gfx, x + w - hw - 6f, y + 5f, hw, h - 10f, 4f, W(24));
            Draw.uiCentered(gfx, hint, x + w - hw / 2f - 6f, y + h / 2f - 3f,
                    INK_FAINT, 0.55f, false, false);
        }
    }

    /** Sub-tabs of the Cosmetics tab: All + one chip per cosmetic group. */
    private void drawCosmeticTabs(GuiGraphicsExtractor gfx) {
        if (!showsCosmeticTabs()) {
            return;
        }
        float x = AX;
        x = drawSubTab(gfx, x, "All", cosmeticFilter == null);
        for (CosmeticKind kind : CosmeticKind.values()) {
            x = drawSubTab(gfx, x, kind.title, cosmeticFilter == kind);
        }
        if (Boolean.getBoolean("octoclient.debugTabs") && !octoclient$tabsLogged) {
            octoclient$tabsLogged = true;
            System.out.println("[OctoClient] cosmetic tabs end=" + (x - SUBTAB_GAP)
                    + " available=" + (AX + contentW()) + " overflow=" + (x - SUBTAB_GAP > AX + contentW()));
        }
    }

    private static boolean octoclient$tabsLogged;

    private float drawSubTab(GuiGraphicsExtractor gfx, float x, String label, boolean active) {
        float w = subTabWidth(label);
        boolean hover = inside && inRect(mx, my, x, AY, w, SUBTAB_H);
        Draw.liquidGlass(gfx, Math.round(x), Math.round(AY), Math.round(w),
                Math.round(SUBTAB_H), 8, GLASS_CARD_TINT,
                active ? 0.78f : (hover ? 0.72f : 0.64f), hover ? 0.3f : 0f,
                active ? 76 : (hover ? 46 : 26));
        Draw.ui(gfx, label, x + SUBTAB_PAD,
                AY + (SUBTAB_H - 8f * S_LABEL) / 2f + 1f,
                active ? Theme.TEXT_PRIMARY : (hover ? Theme.TEXT_SECONDARY : Theme.TEXT_MUTED),
                S_LABEL, false, false);
        return x + w + SUBTAB_GAP;
    }

    /** @return true when the click landed on the cosmetics sub-tab row. */
    private boolean clickCosmeticTabs(float x, float y) {
        if (!showsCosmeticTabs() || !inRect(x, y, AX, AY, contentW(), SUBTAB_H)) {
            return false;
        }
        float cx = AX;
        if (x < cx + subTabWidth("All")) {
            selectCosmetic(null);
            return true;
        }
        cx += subTabWidth("All") + SUBTAB_GAP;
        for (CosmeticKind kind : CosmeticKind.values()) {
            float w = subTabWidth(kind.title);
            if (x < cx + w) {
                selectCosmetic(kind);
                return true;
            }
            cx += w + SUBTAB_GAP;
        }
        return true;
    }

    private void selectCosmetic(CosmeticKind kind) {
        if (cosmeticFilter == kind) {
            return;
        }
        cosmeticFilter = kind;
        scroll = 0f;
        scrollTarget = 0f;
        refreshLayout();
    }

    private void selectCategory(ModuleCategory cat) {
        boolean sameTab = cat == category;
        if (!sameTab) {
            catAnim = 0f;
        }
        category = cat;
        search = "";
        scroll = 0f;
        scrollTarget = 0f;
        for (CardAnim a : cardAnims.values()) {
            a.open = false;
        }
        expandedModule = null;
        expandedIndex = -1;
        if (!sameTab) {
            // The inspector belongs to the tab it was opened from: on Settings
            // Client Settings opens straight away, on every other tab the old
            // inspector closes with the tab.
            Module settings = cat == ModuleCategory.SETTINGS && ClientSettings.popupSettingsEnabled()
                    ? ModuleManager.get().getModules().stream()
                            .filter(m -> m instanceof ClientSettings).findFirst().orElse(null)
                    : null;
            popupModule = settings;
            popupClosing = settings == null;
            popupScroll = 0f;
            editingText = null;
            capturingKeybind = null;
        }
        refreshLayout();
    }

    private void drawCards(GuiGraphicsExtractor gfx, float partialTick) {
        int top = Math.round(cardsTop());
        // Bottom inset: the last card row must not sit on the window border.
        gfx.enableScissor(AX, top, AX + Math.round(contentW()),
                Math.round(AY + AH - MODULE_BOTTOM_INSET));

        List<CardRect> list = cardLayout();
        for (GroupHeader header : visibleGroupHeaders) {
            String label = header.section.label;
            Draw.ui(gfx, label, AX + 2f, header.y + 8f, fade(INK_FAINT, catAnim), 0.62f, false, false);
            float labelW = Draw.uiWidth(label, false) * 0.62f + 10f;
            int lineY = Math.round(header.y + 12f);
            Draw.shapeF(gfx, AX + labelW, lineY, contentW() - labelW, 1f, 0.5f,
                    fade(W(14), catAnim));
            int count = 0;
            for (Module module : visibleModules()) {
                if (module.getSection() == header.section) {
                    count++;
                }
            }
            String countText = Integer.toString(count);
            Draw.ui(gfx, countText, AX + contentW() - Draw.uiWidth(countText, false) * 0.62f,
                    header.y + 8f, fade(INK_FAINT, catAnim), 0.62f, false, false);
        }
        Module radiusOnly = radiusFocusModule();
        for (int i = 0; i < list.size(); i++) {
            CardRect c = list.get(i);
            Module m = c.module;
            if (radiusOnly != null && m != radiusOnly) {
                continue;
            }
            CardAnim a = anim(m);
            float appear = appear(i);
            if (appear < 0.02f) {
                continue;
            }

            float lift = a.expand > 0.02f ? 0f : a.lift * CARD_LIFT;
            float x = c.x;
            float y = c.y - lift + (1f - appear) * 10f;
            float w = c.w;
            float h = c.h;
            if (y + h < cardsTop() || y > AY + AH) {
                continue;
            }
            // Per-module roundness: the slider on the card also shapes the HUD panel.
            float cardR = Math.min(m.cornerRadiusPx(), Math.min(w, h) / 2f);
            // OneConfig palette styles (Polyfrosted, PolyGlass, the active composer
            // theme) paint the card with the menu's own surface instead of glass.
            int[] polyCard = dev.octoclient.integration.oneconfig.PolyTheme.colors(m.effectiveCardStyle());

            // Flat card: name + info marker and the keybind on the left, the switch
            // on the right. Active cards get an accent rim and a darker tint.
            float on = Anim.clamp01(a.onA);
            boolean hovered = inside && inRect(mx, my, x, y, w, h);

            // A soft accent bloom behind an active row.
            if (a.glow > 0.01f) {
                Draw.shapeF(gfx, x - 2f, y - 2f, w + 4f, h + 4f, cardR + 2f,
                        Draw.withAlphaF(accent(), (10f * a.glow + 10f * a.flash) / 255f * appear));
            }

            Draw.pushSnap(gfx, x, y);
            if (polyCard != null) {
                // Theme card: the menu's card fill with its own hairline rim, so the
                // module reads as one surface with OneConfig's RightShift menu.
                rrF(gfx, x, y, w, h, cardR, fade(polyCard[0], appear));
                roF(gfx, x, y, w, h, cardR, fade(polyCard[1], appear));
            } else if (ClientSettings.liquidGlassEnabled()) {
                // Frosted glass card: translucent slate-glass with a clean 1px rim
                // that brightens on hover or when the module is active.
                Draw.liquidGlass(gfx, Math.round(x), Math.round(y), Math.round(w), Math.round(h),
                        Math.round(cardR), GLASS_CARD_TINT,
                        (0.50f + a.hover * 0.08f + on * 0.07f) * appear, a.hover,
                        Math.round((GLASS_RIM_ALPHA + 28 * a.hover + 28 * on) * appear));
            } else {
                glassFallback(gfx, x, y, w, h, cardR, 0.88f * appear);
            }
            if (on > 0.01f) {
                // Active rows pick up a soft frosted silver glow inside the glass.
                Draw.shapeF(gfx, x + 1f, y + 1f, w - 2f, h - 2f, Math.max(0f, cardR - 1f),
                        Draw.withAlphaF(0xDCE6F5, 0.06f * on * appear));
            }

            // Module name + info marker on the left, clean and well-padded.
            float nameScale = cardNameScale(m.getName(), w - 90f);
            String nameText = fit(m.getName(), w - 90f, nameScale, true);
            float nameW = Draw.uiWidth(nameText, true) * nameScale;
            float nameX = x + 14f;
            float nameY = y + 11f;
            Draw.ui(gfx, nameText, nameX, nameY, fade(polyCard != null ? polyCard[2] : INK, appear), nameScale, true,
                    ClientSettings.liquidGlassEnabled());
            float infoCx = nameX + nameW + 8f;
            Draw.uiIcon(gfx, UiFonts.ICON_INFO, infoCx, nameY + 4f,
                    fade(on > 0.5f ? 0xFFC9CCD6 : INK_FAINT, appear), 0.55f);
            if (!m.isAvailable()) {
                // Red marker for a module this build cannot run.
                Draw.shapeF(gfx, infoCx + 9f, nameY + 1.5f, 5f, 5f, 2.5f,
                        fade(monochrome(0xFFFF4D5E), appear));
            }

            Draw.ui(gfx, "Keybind", x + 14f, y + 34f, fade(polyCard != null ? polyCard[3] : INK_MUTED, appear), 0.62f, false, false);
            String bind = keybindLabel(m);
            float keyLabelW = Draw.uiWidth("Keybind", false) * 0.62f;
            float bindX = x + 14f + keyLabelW + 7f;
            float bw = Draw.uiWidth(bind, false) * 0.62f + 12f;
            Draw.shapeF(gfx, bindX, y + 30.5f, bw, 14.5f, 4f, fade(0x220B0E14, appear));
            roF(gfx, bindX, y + 30.5f, bw, 14.5f, 4f, fade(0x22FFFFFF, appear));
            Draw.ui(gfx, bind, bindX + 6f, y + 34f, fade(INK_SOFT, appear), 0.62f, false, false);

            // Settings handle: appears on hover, plus the always-visible info
            // marker after the name. Both open the same inspector.
            boolean hasSettings = !visibleSettings(m).isEmpty();
            if (hovered || a.open) {
                Draw.uiIcon(gfx, UiFonts.ICON_GEAR, x + w - 62f, y + h / 2f,
                        hasSettings ? INK : fade(INK_FAINT, 0.3f), 0.66f);
            }

            // The favourite star only shows on starred rows.
            if (m.isFavorited()) {
                Draw.uiIcon(gfx, UiFonts.ICON_STAR, x + w - 82f, y + h / 2f,
                        monochrome(0xFFE0B04A), 0.66f);
            }

            toggleSwitch(gfx, x + w - 48f, y + (h - 17f) / 2f, 34f, 17f, a.onA);

            if (a.press > 0.01f) {
                Draw.shapeF(gfx, x, y, w, h, cardR, B(Math.round(70f * a.press)));
            }

            if (a.expand > 0.02f) {
                drawAccordion(gfx, c, a, x, y, w, h);
            }

            Draw.popSnap(gfx);
        }

        if (list.isEmpty()) {
            String hint = search.isEmpty() ? "Nothing here" : "No utility found";
            Draw.ui(gfx, hint, AX + contentW() / 2f - Draw.uiWidth(hint, false) * S_TEXT / 2f, cardsTop() + 20f,
                    fade(Theme.TEXT_FAINT, catAnim), S_TEXT, false, false);
        }

        if (ClientSettings.dashboardBackgroundEnabled()) {
            bottomFade(gfx, AX, AY + AH - 26f, contentW(), 26f, GLASS_WINDOW_TINT, catAnim);
        }
        gfx.disableScissor();
    }

    /**
     * Side panel in the Cosmetics category: the local player rendered with all
     * currently selected cosmetics, so the design choice is visible immediately.
     */
    private void drawCosmeticPreview(GuiGraphicsExtractor gfx, float partialTick) {
        if (!showsCosmeticPreview()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        float px = previewX();
        float py = previewY();
        float pw = previewW();
        float ph = previewH();
        if (ph < 40f) {
            return;
        }

        Draw.uiIcon(gfx, UiFonts.ICON_SHIRT, px + 7f, SET_Y + 20f, INK_MUTED, 1.0f);
        Draw.ui(gfx, "Preview", px + 20f, SET_Y + 13f, INK, 1.2f, true, false);

        float top = py + 8f;
        float bottom = py + ph - 24f;
        int x0 = Math.round(offX + px * ui);
        int y0 = Math.round(offY + top * ui);
        int x1 = Math.round(offX + (px + pw) * ui);
        int y1 = Math.round(offY + bottom * ui);
        if (x1 - x0 > 8 && y1 - y0 > 8) {
            // The entity is a picture-in-picture texture placed in raw GUI
            // pixels, so use screen coordinates for the panel rect.
            int size = Math.max(10, Math.round(Math.min((x1 - x0) / 2.6f, (y1 - y0) / 2.6f)));
            renderPreviewEntity(gfx, mc, x0, y0, x1, y1, size, partialTick, null);
        }

        String name = mc.player.getName().getString();
        Draw.ui(gfx, fit(name, pw, 0.95f), px, SET_Y + SET_H - 46f, INK_SOFT, 0.95f, false, false);
        Draw.ui(gfx, "Drag to rotate", px, SET_Y + SET_H - 32f, INK_FAINT, 0.92f, false, false);
    }

    /**
     * Renders the local player into the preview panel: no nametag above the
     * model, and the rotation follows right-mouse dragging.
     */
    private void renderPreviewEntity(GuiGraphicsExtractor gfx, Minecraft mc, int x0, int y0, int x1, int y1,
                                     int size, float partialTick, CosmeticLoadout cosmeticPreview) {
        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        EntityRenderState state = dispatcher.getRenderer(mc.player).createRenderState(mc.player, partialTick);
        if (state instanceof AvatarRenderState avatar) {
            avatar.headEquipment = ItemStack.EMPTY;
            avatar.chestEquipment = ItemStack.EMPTY;
            avatar.legsEquipment = ItemStack.EMPTY;
            avatar.feetEquipment = ItemStack.EMPTY;
            avatar.rightHandItemStack = ItemStack.EMPTY;
            avatar.leftHandItemStack = ItemStack.EMPTY;
            avatar.showCape = false;
            CosmeticPreviewState previewState = (CosmeticPreviewState) avatar;
            previewState.octoclient$setCosmeticPreview(cosmeticPreview != null);
            previewState.octoclient$setCosmeticPreviewLoadout(cosmeticPreview);
            if (cosmeticPreview != null && avatar.skin != null) {
                ClientAsset.Texture transparentTexture = new ClientAsset.Texture() {
                    @Override
                    public Identifier id() {
                        return TRANSPARENT_PREVIEW_TEXTURE;
                    }

                    @Override
                    public Identifier texturePath() {
                        return TRANSPARENT_PREVIEW_TEXTURE;
                    }
                };
                PlayerSkin skin = avatar.skin;
                avatar.skin = new PlayerSkin(transparentTexture, skin.cape(), skin.elytra(),
                        skin.model(), skin.secure());
            }
        }
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = 180f + (cosmeticPreview == null ? previewYaw : 0f);
            living.yRot = 0f;
            living.xRot = 0f;
            living.boundingBoxWidth /= living.scale;
            living.boundingBoxHeight /= living.scale;
            living.scale = 1f;
        }
        // The floating name tag must not appear inside the preview.
        state.nameTag = null;
        state.shadowPieces.clear();
        state.outlineColor = 0;
        float bob = state.boundingBoxHeight / 2f + 0.0625f;
        if (cosmeticPreview == null) {
            bob += (float) Math.sin(time * 1.8f) * 0.0125f;
        }
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI);
        float pitch = cosmeticPreview == null ? previewPitch : 0f;
        Quaternionf xRotation = new Quaternionf().rotateX(pitch * (float) (Math.PI / 180.0));
        rotation.mul(xRotation);
        gfx.entity(state, size, new Vector3f(0f, bob, 0f), rotation, xRotation, x0, y0, x1, y1);
    }


    /** True when the design-space point lies on the cosmetics preview panel. */
    private boolean inPreviewPanel(float x, float y) {
        if (!showsCosmeticPreview()) {
            return false;
        }
        return inRect(x, y, previewX(), previewY(), previewW(), previewH());
    }

    // The settings live in the right-hand inspector, like the reference: a
    // single scrolling column under the module description, split into a
    // CONTROL and a VISUAL group.
    private float popupWidth() {
        return SET_W - SET_PAD * 2f;
    }

    /** Shared lower edge of the inspector's scrollable content. */
    private static float inspectorBottom() {
        return SET_Y + SET_H - INSPECTOR_BOTTOM_INSET;
    }

    private float popupHeight() {
        return inspectorBottom() - popupY();
    }

    private float popupX() {
        return SET_X + SET_PAD;
    }

    private float popupY() {
        return SET_Y + 88f;
    }

    private boolean isSectionCollapsed(Module module, SettingSection section) {
        EnumSet<SettingSection> open = openedSections.get(module);
        return open == null || !open.contains(section);
    }

    private void toggleSection(Module module, SettingSection section) {
        EnumSet<SettingSection> open = openedSections.computeIfAbsent(module,
                k -> EnumSet.noneOf(SettingSection.class));
        if (!open.remove(section)) {
            open.add(section);
        }
    }

    /**
     * The inspector laid out as separated cards: one header card, then one card
     * per setting group. Groups start folded, so opening the inspector shows a
     * short overview instead of every setting at once; clicking a header opens
     * its group and the choice is kept while scrolling.
     */
    private List<Section> popupSections() {
        if (popupModule == null) {
            popupContentH = 0f;
            popupLayout = null;
            return List.of();
        }
        // The inspector is laid out several times per frame (draw, scroll range,
        // hit test). An idle frame has the same module, scroll and fold state, so
        // it can reuse the previous layout instead of allocating a new one.
        int key = popupLayoutSignature();
        if (popupLayout != null && key == popupLayoutKey) {
            return popupLayout;
        }
        popupLayoutKey = key;
        List<Section> sections = new ArrayList<>();
        // The reference panel groups the accent row with the sliders (last,
        // under Card Width) and Blur Strength with the options. Both keep their
        // normal setting identity, so persistence and clicks are unchanged.
        Setting<?> accentTheme = popupModule instanceof ClientSettings
                ? ClientSettings.accentThemeSetting() : null;
        Setting<?> blurRow = popupModule instanceof ClientSettings
                ? ClientSettings.blurStrengthSetting() : null;
        Map<SettingSection, List<Setting<?>>> groups = new LinkedHashMap<>();
        for (Setting<?> s : visibleSettings(popupModule)) {
            SettingSection group;
            if (s == accentTheme) {
                group = SettingSection.SLIDERS;
            } else if (s == blurRow) {
                group = SettingSection.OPTIONS;
            } else {
                group = SettingSection.of(s);
            }
            groups.computeIfAbsent(group, k -> new ArrayList<>()).add(s);
        }
        if (accentTheme != null) {
            List<Setting<?>> sliders = groups.get(SettingSection.SLIDERS);
            if (sliders != null) {
                sliders.remove(accentTheme);
                sliders.add(accentTheme);
            }
        }
        float x = SET_X + SET_CARD_INSET;
        float w = SET_W - SET_CARD_INSET * 2f;
        float y = popupY() - popupScroll;
        for (Map.Entry<SettingSection, List<Setting<?>>> entry : groups.entrySet()) {
            SettingSection kind = entry.getKey();
            List<Setting<?>> list = entry.getValue();
            float headerH = list.size() > 1 ? SEC_HEADER_H : 0f;
            Section sec = new Section(kind, x, y, w, headerH,
                    headerH == 0f || !isSectionCollapsed(popupModule, kind));
            float rowsY = y + headerH + SEC_PAD_Y;
            float rowsH = 0f;
            if (sec.open) {
                float rowX = x + SEC_PAD_X;
                float rowW = w - SEC_PAD_X * 2f;
                float ry = rowsY;
                for (Setting<?> s : list) {
                    float rh = rowHeight(s);
                    sec.rows.add(new Row(s, rowX, ry, rowW, rh));
                    ry += rh;
                }
                rowsH = ry - rowsY;
            }
            sec.h = headerH + SEC_PAD_Y + rowsH + SEC_PAD_Y;
            sections.add(sec);
            y += sec.h + SEC_GAP;
        }
        popupContentH = Math.max(0f, y - SEC_GAP - (popupY() - popupScroll));
        popupLayout = sections;
        return sections;
    }

    /** Identity of everything the inspector layout depends on. */
    private int popupLayoutSignature() {
        int sig = System.identityHashCode(popupModule) * 31 + Float.floatToIntBits(popupScroll);
        // A setting that appears or disappears changes the row layout too.
        sig = sig * 31 + visibleSettings(popupModule).size();
        EnumSet<SettingSection> open = openedSections.get(popupModule);
        sig = sig * 31 + (open == null ? 0 : open.hashCode());
        for (Setting<?> s : visibleSettings(popupModule)) {
            if (s instanceof ColorSetting c && isColorOpen(c)) {
                sig = sig * 31 + System.identityHashCode(c);
            }
        }
        return sig;
    }

    private List<Row> popupSettingsLayout() {
        List<Row> rows = new ArrayList<>();
        for (Section sec : popupSections()) {
            rows.addAll(sec.rows);
        }
        return rows;
    }

    private float popupTrackY() {
        return SET_Y + 92f;
    }

    private float popupTrackH() {
        return inspectorBottom() - popupTrackY();
    }

    private float popupThumbH(float max) {
        float trackH = popupTrackH();
        return Math.max(24f, trackH * trackH / (trackH + max));
    }

    private float popupMaxScroll() {
        if (popupModule == null) {
            return 0f;
        }
        popupSections();
        float total = popupContentH;
        if (previewModule(popupModule) != null) {
            total += MODULE_PREVIEW_H + 10f;
        }
        return Math.max(0f, total - popupHeight());
    }

    /** Steps the inspector to the previous/next module of the current tab. */
    private void switchModule(int delta) {
        List<Module> list = visibleModules();
        if (list.isEmpty()) {
            return;
        }
        int index = list.indexOf(popupModule);
        index = index < 0 ? 0 : Math.floorMod(index + delta, list.size());
        popupModule = list.get(index);
        popupClosing = false;
        popupScroll = 0f;
        editingText = null;
        capturingKeybind = null;
    }

    /** Right-hand inspector: separate rounded cards over the pane, like the launcher. */
    private void drawSettingsPanel(GuiGraphicsExtractor gfx, float alpha) {
        if (popupModule == null || alpha < 0.01f) {
            // Nothing open: the column either shows the cosmetics preview or
            // stays empty, so no empty settings card is drawn.
            return;
        }
        float cardX = SET_X + SET_CARD_INSET;
        float cardW = SET_W - SET_CARD_INSET * 2f;
        float headY = SET_Y + SET_CARD_INSET;

        // Header card: the open module plus arrows that step through the tab's
        // modules, so another module is one click away.
        inspectorCard(gfx, cardX, headY, cardW, HEADER_CARD_H, alpha, false);
        float padX = cardX + 12f;
        Draw.ui(gfx, fit(popupModule.getName(), cardW - 96f, 1.05f), padX, headY + 10f,
                fade(INK, alpha), 1.05f, true, false);
        boolean activeMod = popupModule.isEnabled();
        Draw.shapeF(gfx, padX, headY + 26.5f, 5f, 5f, 2.5f,
                fade(activeMod ? 0xFF22C55E : INK_FAINT, alpha));
        String status = (popupModule.getSection() != null
                ? popupModule.getSection().label + " · " : "") + popupModule.statusLine();
        Draw.ui(gfx, fit(status, cardW - 106f, 0.68f), padX + 8f, headY + 25f,
                fade(activeMod ? 0xFF4ADE80 : INK_MUTED, alpha), 0.68f, false, false);
        boolean prevHover = inside && inRect(mx, my, PREV_X, SET_Y + 8f, 20f, 24f);
        boolean nextHover = inside && inRect(mx, my, NEXT_X, SET_Y + 8f, 20f, 24f);
        Draw.uiIcon(gfx, UiFonts.ICON_CHEVRON_LEFT, PREV_X + 10f, SET_Y + 20f,
                fade(prevHover ? INK : INK_FAINT, alpha), 0.7f);
        Draw.uiIcon(gfx, UiFonts.ICON_CHEVRON_RIGHT, NEXT_X + 10f, SET_Y + 20f,
                fade(nextHover ? INK : INK_FAINT, alpha), 0.7f);

        boolean closeHover = inside && inRect(mx, my, SET_X + SET_W - 34f, SET_Y + 8f, 30f, 28f);
        Draw.uiIcon(gfx, UiFonts.ICON_XMARK, SET_X + SET_W - 19f, SET_Y + 22f,
                fade(closeHover ? INK : INK_FAINT, alpha), 0.9f);

        drawWrapped(gfx, popupModule.getDescription(), padX, headY + 41f,
                cardW - 24f, fade(INK_MUTED, alpha), 0.80f, 2);

        int top = SET_Y + 88;
        // Bottom inset so the last inspector row clears the pane border.
        int bottom = Math.round(inspectorBottom());
        gfx.enableScissor(Math.round(SET_X + 2f), top, Math.round(SET_X + SET_W - 4f), bottom);
        List<Section> sections = popupSections();
        for (Section sec : sections) {
            if (sec.y + sec.h < top || sec.y > bottom) {
                continue;
            }
            drawSection(gfx, sec, alpha);
        }
        if (previewModule(popupModule) != null) {
            float py = popupY() - popupScroll + popupContentH + 8f;
            drawModulePreview(gfx, popupModule, SET_X + SET_CARD_INSET + SEC_PAD_X, py,
                    SET_W - (SET_CARD_INSET + SEC_PAD_X) * 2f, alpha);
        }
        if (ClientSettings.dashboardBackgroundEnabled()) {
            bottomFade(gfx, SET_X + SET_CARD_INSET, bottom - INSPECTOR_BOTTOM_INSET,
                    cardW, INSPECTOR_BOTTOM_INSET, GLASS_PANE_TINT, alpha);
        }
        gfx.disableScissor();

        // Scrollbar for a long settings list. It is draggable, not just a
        // position indicator, so every setting can be reached without a wheel.
        float max = popupMaxScroll();
        if (max > 0f) {
            float trackX = SET_X + SET_W - 6f;
            float trackY = popupTrackY();
            float trackH = popupTrackH();
            boolean hover = inside && inRect(mx, my, trackX - 5f, trackY, 10f, trackH);
            Draw.shapeF(gfx, trackX, trackY, 2f, trackH, 1f, fade(W(hover ? 30 : 16), alpha));
            float thumbH = popupThumbH(max);
            float thumbY = trackY + Anim.clamp01(popupScroll / max) * (trackH - thumbH);
            Draw.shapeF(gfx, trackX, thumbY, 2f, thumbH, 1f, fade(W(hover ? 140 : 95), alpha));
        }
    }

    /**
     * Slider readout in the reference badge style: radii and roundness read in
     * px, speed and scale factors in x, everything else stays a plain number.
     */
    private static String sliderReadout(NumberSetting setting) {
        String unit = switch (setting.getName()) {
            case "Corner Radius", "Module Radius", "Button Roundness" -> "px";
            case "Animation Speed", "Client Size", "Card Width" -> "x";
            case "Blur Strength" -> "%";
            default -> "";
        };
        // Percent values are already 0..1, so the unit is appended exactly once.
        if (unit.equals("%")) {
            return Integer.toString((int) Math.round(setting.getSnapped() * 100.0)) + "%";
        }
        String raw = formatNumber(setting.getSnapped());
        if (unit.equals("x") && !raw.contains(".") && !raw.contains(",")) {
            raw = raw + ".0";
        }
        return raw + unit;
    }

    /** One separated inspector card: liquid glass when enabled, flat otherwise. */
    private static void inspectorCard(GuiGraphicsExtractor gfx, float x, float y, float w, float h,
                                      float alpha, boolean hovered) {
        if (alpha < 0.01f || w <= 0f || h <= 0f) {
            return;
        }
        if (ClientSettings.liquidGlassEnabled()) {
            // Reference inspector card: the same smoked glass as the module
            // rows, with a brighter hairline and rim under the pointer.
            Draw.liquidGlass(gfx, Math.round(x), Math.round(y), Math.round(w), Math.round(h), 12,
                    GLASS_CARD_TINT, (0.62f + (hovered ? 0.06f : 0f)) * alpha,
                    hovered ? 0.4f : 0f,
                    Math.round((GLASS_RIM_ALPHA + (hovered ? 24 : 0)) * alpha));
            return;
        }
        glassFallback(gfx, x, y, w, h, 12f, 0.90f * alpha);
    }

    /** A group card: clickable header with chevron, then its settings rows. */
    private void drawSection(GuiGraphicsExtractor gfx, Section sec, float alpha) {
        boolean headHover = sec.headerH > 0f && inside
                && inRect(mx, my, sec.x, sec.y, sec.w, sec.headerH);
        inspectorCard(gfx, sec.x, sec.y, sec.w, sec.h, alpha, headHover);
        if (sec.headerH > 0f) {
            if (headHover) {
                rrF(gfx, sec.x + 1f, sec.y + 1f, sec.w - 2f, sec.headerH - 2f, 7f, fade(W(8), alpha));
            }
            Draw.ui(gfx, sec.kind.label, sec.x + SEC_PAD_X, sec.y + 7f,
                    fade(headHover ? INK : INK_MUTED, alpha),
                    0.78f, false, false);
            Draw.uiIcon(gfx, sec.open ? UiFonts.ICON_CHEVRON_UP : UiFonts.ICON_CHEVRON,
                    sec.x + sec.w - 13f, sec.y + 11f,
                    fade(headHover ? INK : INK_FAINT, alpha), 0.65f);
            Draw.shapeF(gfx, sec.x + 1f, sec.y + sec.headerH, sec.w - 2f, 1f, 0.5f,
                    fade(LINE_SOFT, alpha));
        }
        for (Row row : sec.rows) {
            drawSettingRow(gfx, row, row.y, alpha);
        }
    }

    /** Word-wrapped muted paragraph, capped at {@code maxLines} lines. */
    private static void drawWrapped(GuiGraphicsExtractor gfx, String text, float x, float y,
                                    float width, int argb, float scale, int maxLines) {
        if (text == null || text.isEmpty()) {
            return;
        }
        List<String> lines = wrap(text, width, scale, maxLines);
        for (int i = 0; i < lines.size(); i++) {
            Draw.ui(gfx, lines.get(i), x, y + i * 13f, argb, scale, false, false);
        }
    }

    private static List<String> wrap(String text, float width, float scale, int maxLines) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (line.length() == 0 || Draw.uiWidth(candidate, false) * scale <= width) {
                line.setLength(0);
                line.append(candidate);
            } else {
                lines.add(line.toString());
                line.setLength(0);
                line.append(word);
            }
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        if (lines.size() > maxLines) {
            List<String> cut = new ArrayList<>(lines.subList(0, maxLines));
            cut.set(maxLines - 1, cut.get(maxLines - 1) + " ...");
            return cut;
        }
        return lines;
    }

    private void drawAccordion(GuiGraphicsExtractor gfx, CardRect c, CardAnim a,
                                float x, float y, float w, float h) {
        int sx0 = Math.round(x);
        int sy0 = Math.round(y + CARD_H - 2f);
        gfx.enableScissor(sx0, sy0, sx0 + Math.round(w), sy0 + Math.round(h - CARD_H + 2f));

        float fadeAmt = Anim.clamp01((a.expand - 0.02f) / 0.5f);
        float wellH = Math.max(0f, h - CARD_H - 6f);
        Draw.liquidGlass(gfx, Math.round(x + 8f), Math.round(y + CARD_H + 3f),
                Math.round(w - 16f), Math.round(wellH), 9, GLASS_WINDOW_TINT,
                0.74f * fadeAmt, 0f, Math.round(30 * fadeAmt));
        Draw.shapeF(gfx, x + 18f, y + CARD_H + 3f, w - 36f, 1f, 0.5f, fade(W(12), fadeAmt));

        List<Row> rows = settingsLayout(c);
        float n = Math.max(1, rows.size());
        for (int ri = 0; ri < rows.size(); ri++) {
            Row row = rows.get(ri);
            float ra = Anim.clamp01((a.expand * 1.3f - (ri / n) * 0.55f) / 0.55f);
            if (ra < 0.02f) {
                continue;
            }
            drawSettingRow(gfx, row, row.y + (1f - ra) * 7f, fadeAmt * ra);
        }

        if (previewModule(c.module) != null) {
            float py = c.y + CARD_H + 10f;
            for (Row row : rows) {
                py += row.h;
            }
            drawModulePreview(gfx, c.module, x + CARD_PAD + 4f, py + 2f,
                    w - (CARD_PAD + 4f) * 2f, fadeAmt);
        }

        gfx.disableScissor();
    }

    private void drawSettingRow(GuiGraphicsExtractor gfx, Row row, float y, float alpha) {
        Setting<?> s = row.setting;
        float x = row.x;
        float w = row.w;
        boolean hoverRow = inside && inRect(mx, my, x, y, w, row.h);

        if (s instanceof BooleanSetting b) {
            Draw.ui(gfx, fit(b.getName(), w - 40f, S_LABEL, true), x, y + 7f,
                    fade(INK_SOFT, alpha), S_LABEL, true, false);
            SetAnim sa = anim(b);
            switchLight(gfx, x + w - 30f, y + 5.5f, 30f, 15f, sa.a);
            return;
        }

        if (s instanceof NumberSetting n) {
            // Reference badge: the readout sits in its own recessed pill, and
            // the label gets every pixel that is not taken by it.
            String val = sliderReadout(n);
            float vw = Math.round(Draw.uiWidth(val, true) * S_LABEL) + 14f;
            float vx = x + w - vw;
            Draw.ui(gfx, fit(n.getName(), w - vw - 12f, S_LABEL, true), x, y + 3f,
                    fade(INK_SOFT, alpha), S_LABEL, true, false);
            boolean valHover = inside && inRect(mx, my, vx, y + 1f, vw, 15f);
            controlPill(gfx, vx, y + 1f, vw, 15f, valHover, alpha);
            Draw.ui(gfx, val, vx + 7f, y + 5f,
                    fade(INK, alpha), S_LABEL, true, false);
            sliderLight(gfx, x, y + 22f, w, n.getFraction(), alpha);
            return;
        }

        if (s instanceof ModeSetting mode) {
            if (mode.getOptions().size() == 2) {
                // Two options read as a switch: one click flips it, no list to open.
                boolean on = mode.getOptions().indexOf(mode.getValue()) == 1;
                Draw.ui(gfx, fit(mode.getName(), w - 44f, S_LABEL, true), x, y + 7f,
                        fade(INK_SOFT, alpha), S_LABEL, true, false);
                switchLight(gfx, x + w - 30f, y + 5.5f, 30f, 15f, on ? 1f : 0f);
                return;
            }
            // Longer lists step to the next option on a single click.
            SetAnim sa = anim(mode);
            float pw = sa.pw < 0f ? Math.min(96f, Math.round(Draw.uiWidth(mode.getValue(), true)
                    * S_LABEL) + 26f) : sa.pw;
            float px = x + w - pw;
            Draw.ui(gfx, fit(mode.getName(), w - pw - 10f, S_LABEL, true), x, y + 7f,
                    fade(INK_SOFT, alpha), S_LABEL, true, false);
            boolean pillHover = inside && inRect(mx, my, px, y + 4f, pw, 18f);
            controlPill(gfx, px, y + 4f, pw, 18f, pillHover, alpha);
            Draw.ui(gfx, fit(mode.getValue(), pw - 18f, S_LABEL, true), px + 7f, y + 8f,
                    fade(INK, alpha), S_LABEL, true, false);
            Draw.uiIcon(gfx, UiFonts.ICON_CHEVRON, px + pw - 9f, y + 13f,
                    fade(pillHover ? INK_SOFT : INK_FAINT, alpha), 0.6f);
            return;
        }

        if (s instanceof TextSetting text) {
            Draw.ui(gfx, fit(text.getName(), w - 112f, S_LABEL, true), x, y + 12f,
                    fade(INK_SOFT, alpha), S_LABEL, true, false);
            float fieldX = x + w - 104f;
            boolean focused = editingText == text;
            boolean fieldHover = inside && inRect(mx, my, fieldX, y + 7f, 104f, 22f);
            controlPill(gfx, fieldX, y + 7f, 104f, 22f, fieldHover || focused, alpha);
            String value = fit(text.getValue(), 88f, S_LABEL, true);
            Draw.ui(gfx, value, fieldX + 6f, y + 14f,
                    fade(INK, alpha), S_LABEL, true, false);
            if (focused && ((int) Math.floor(time * 2f)) % 2 == 0) {
                float caretX = fieldX + 6f + Draw.uiWidth(value, false) * S_LABEL + 1f;
                rrF(gfx, Math.min(fieldX + 96f, caretX), y + 13f, 1f, 10f, 0f, fade(0xCC000000, alpha));
            }
            return;
        }

        if (s instanceof KeybindSetting keybind) {
            Draw.ui(gfx, fit(keybind.getName(), w - 112f, S_LABEL, true), x, y + 7f,
                    fade(INK_SOFT, alpha), S_LABEL, true, false);
            float fieldX = x + w - 104f;
            boolean capturing = capturingKeybind == keybind;
            String label = capturing ? "Press key..." : keybind.getDisplayName();
            controlPill(gfx, fieldX, y + 3f, 104f, 22f,
                    inside && inRect(mx, my, fieldX, y + 3f, 104f, 22f), alpha);
            if (capturing) {
                roF(gfx, fieldX, y + 3f, 104f, 22f, 7f, fade(accent(), alpha));
            }
            Draw.ui(gfx, fit(label, 92f, S_LABEL), fieldX + 6f, y + 10f,
                    fade(capturing ? accent() : INK, alpha), S_LABEL, false, false);
            return;
        }

        if (s instanceof ActionSetting action) {
            Draw.ui(gfx, fit(action.getName(), w - 112f, S_LABEL, true), x, y + 7f,
                    fade(INK_SOFT, alpha), S_LABEL, true, false);
            float fieldX = x + w - 104f;
            boolean hover = inside && inRect(mx, my, fieldX, y + 3f, 104f, 22f);
            controlPill(gfx, fieldX, y + 3f, 104f, 22f, hover, alpha);
            Draw.ui(gfx, fit(action.getValue(), 92f, S_LABEL), fieldX + 6f, y + 10f,
                    fade(hover ? INK : INK_SOFT, alpha), S_LABEL, false, false);
            return;
        }

        if (s instanceof ColorSetting col) {
            boolean accentTheme = col == ClientSettings.accentThemeSetting();
            Draw.ui(gfx, fit(accentTheme ? "Accent Theme" : col.getName(),
                            accentTheme ? w - 112f : w - 56f, S_LABEL, true), x, y + 7f,
                    fade(INK_SOFT, alpha), S_LABEL, true, false);

            if (accentTheme) {
                // Reference row: a strip of rounded theme swatches.
                for (int i = 0; i < ACCENT_SWATCHES.length; i++) {
                    float px = accentSwatchX(x, w, i);
                    Draw.shapeF(gfx, px, y + 5f, 12f, 12f, 3.5f,
                            fade(ACCENT_SWATCHES[i], alpha));
                    if ((col.getRgb() & 0xFFFFFF) == (ACCENT_SWATCHES[i] & 0xFFFFFF)) {
                        roF(gfx, px - 1f, y + 4f, 14f, 14f, 4f, fade(W(235), alpha));
                    }
                }
            } else {
                float swX = x + w - 44f;
                boolean swHover = inside && inRect(mx, my, swX, y + 4f, 44f, 18f);
                controlPill(gfx, swX, y + 4f, 44f, 18f, swHover, alpha);
                Draw.shapeF(gfx, swX + 4f, y + 8f, 36f, 10f, 3f,
                        fade(colorArgb(col), alpha));
            }

            if (isColorOpen(col)) {
                int[] vals = {col.getRed(), col.getGreen(), col.getBlue(), col.getAlpha()};
                String[] names = {"R", "G", "B", "A"};
                int[] cols = {0xFFFF6B6B, 0xFF6BFF8E, 0xFF6B8EFF, 0xFFE8E8E8};
                int[] palette = COLOR_PALETTE;
                float paletteX = x + 18f;
                for (int i = 0; i < palette.length; i++) {
                    float px = paletteX + i * 15f;
                    rrF(gfx, px, y + 30f, 12f, 10f, 2f, fade(palette[i], alpha));
                    if ((col.getValue() & 0xFFFFFF) == (palette[i] & 0xFFFFFF)) {
                        roF(gfx, px - 1f, y + 29f, 14f, 12f, 3f, fade(W(220), alpha));
                    }
                }
                float hueX = x + 18f;
                float hueY = y + 44f;
                float pickerW = w - 48f;
                for (int i = 0; i < 24; i++) {
                    float segmentX = hueX + pickerW * i / 24f;
                    float segmentRight = hueX + pickerW * (i + 1) / 24f;
                    int hueColor = 0xFF000000 | net.minecraft.util.Mth.hsvToRgb(i / 24f, 1f, 1f);
                    gfx.fill(Math.round(segmentX), Math.round(hueY),
                            Math.max(Math.round(segmentX) + 1, Math.round(segmentRight)),
                            Math.round(hueY + 10f), fade(hueColor, alpha));
                }
                float[] hsv = rgbToHsv(col.getRed(), col.getGreen(), col.getBlue());
                float squareY = y + 58f;
                float squareH = 48f;
                int columns = 32;
                int rows = 12;
                for (int pickerRow = 0; pickerRow < rows; pickerRow++) {
                    float value = 1f - pickerRow / (float) (rows - 1);
                    for (int column = 0; column < columns; column++) {
                        float saturation = column / (float) (columns - 1);
                        int color = 0xFF000000 | net.minecraft.util.Mth.hsvToRgb(hsv[0], saturation, value);
                        int left = Math.round(hueX + pickerW * column / columns);
                        int right = Math.max(left + 1, Math.round(hueX + pickerW * (column + 1) / columns));
                        int top = Math.round(squareY + squareH * pickerRow / rows);
                        int bottom = Math.max(top + 1, Math.round(squareY + squareH * (pickerRow + 1) / rows));
                        gfx.fill(left, top, right, bottom, fade(color, alpha));
                    }
                }
                float selectorX = hueX + hsv[1] * pickerW;
                float selectorY = squareY + (1f - hsv[2]) * squareH;
                rrF(gfx, selectorX - 2f, selectorY - 2f, 5f, 5f, 2.5f, fade(0xFF101116, alpha));
                roF(gfx, selectorX - 2f, selectorY - 2f, 5f, 5f, 2.5f, fade(0xFFFFFFFF, alpha));
                float hueSelectorX = hueX + hsv[0] * pickerW;
                gfx.fill(Math.round(hueSelectorX) - 1, Math.round(hueY) - 1,
                        Math.round(hueSelectorX) + 2, Math.round(hueY + 11f),
                        fade(0xFFFFFFFF, alpha));
                for (int i = 0; i < 4; i++) {
                    float ry = y + 112f + i * 22f;
                    Draw.ui(gfx, names[i], x, ry + 4f, fade(Theme.TEXT_FAINT, alpha),
                            S_TEXT, false, false);
                    float barX = x + 18f;
                    float barW = w - 18f - 30f;
                    boolean hot = draggedColor == col && draggedColorChannel == i;
                    Draw.sliderF(gfx, barX, ry + 6f, barW, vals[i] / 255f,
                            fade(cols[i], alpha), hot);
                    String vs = String.valueOf(vals[i]);
                    Draw.ui(gfx, vs, x + w - Draw.uiWidth(vs, false) * S_TEXT, ry + 4f,
                            fade(Theme.TEXT_FAINT, alpha), S_TEXT, false, false);
                }
            }
        }
    }

    private static int colorArgb(ColorSetting c) {
        return (c.getAlpha() << 24) | (c.getRed() << 16) | (c.getGreen() << 8) | c.getBlue();
    }

    private static float[] rgbToHsv(int red, int green, int blue) {
        float r = red / 255f;
        float g = green / 255f;
        float b = blue / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        float hue = 0f;
        if (delta > 0f) {
            if (max == r) {
                hue = ((g - b) / delta) % 6f;
            } else if (max == g) {
                hue = (b - r) / delta + 2f;
            } else {
                hue = (r - g) / delta + 4f;
            }
            hue /= 6f;
            if (hue < 0f) {
                hue += 1f;
            }
        }
        float saturation = max == 0f ? 0f : delta / max;
        return new float[]{hue, saturation, max};
    }

    private void drawScrollbar(GuiGraphicsExtractor gfx) {
        float max = maxScroll();
        if (max <= 0f) {
            return;
        }
        float sbX = AX + contentW() + 6f;
        float thumbH = Math.max(28f, AH * AH / (AH + max));
        float t = Anim.clamp01(scroll / max);
        Draw.shapeF(gfx, sbX, AY, 2f, AH, 1f, W(26));
        Draw.shapeF(gfx, sbX, AY + t * (AH - thumbH), 2f, thumbH, 1f, W(130));
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        // Ignore clicks while the window is still scaling in.
        if (intro < 0.98f) {
            return true;
        }
        float x = (float) ((event.x() - offX) / ui) - layoutShiftX;
        float y = (float) ((event.y() - offY) / ui);
        mx = x;
        my = y;
        inside = x >= 0f && y >= 0f && x <= VW && y <= VH;
        if (popupClosing) {
            return true;
        }
        // The inspector is a persistent side panel: clicks inside it belong to
        // its settings, and it does not close when the module sheet is clicked.
        if (popupModule != null) {
            if (inRect(x, y, PREV_X, SET_Y + 8f, 20f, 24f)) {
                switchModule(-1);
                return true;
            }
            if (inRect(x, y, NEXT_X, SET_Y + 8f, 20f, 24f)) {
                switchModule(1);
                return true;
            }
            if (inRect(x, y, SET_X + SET_W - 34f, SET_Y + 8f, 30f, 28f)) {
                closePopup();
                return true;
            }
            for (Section sec : popupSections()) {
                if (sec.headerH > 0f && inRect(x, y, sec.x, sec.y, sec.w, sec.headerH)) {
                    toggleSection(popupModule, sec.kind);
                    return true;
                }
            }
            float popupMax = popupMaxScroll();
            if (popupMax > 0f
                    && inRect(x, y, SET_X + SET_W - 11f, popupTrackY() - 4f, 10f, popupTrackH() + 8f)) {
                float thumbH = popupThumbH(popupMax);
                float travel = Math.max(1f, popupTrackH() - thumbH);
                float thumbY = popupTrackY() + Anim.clamp01(popupScroll / popupMax) * travel;
                popupScrollbarGrab = Anim.clamp01((y - thumbY) / Math.max(1f, thumbH));
                if (y < thumbY || y > thumbY + thumbH) {
                    popupScroll = Anim.clamp((y - popupTrackY() - thumbH * 0.5f) / travel * popupMax,
                            0f, popupMax);
                }
                draggingPopupScrollbar = true;
                return true;
            }
            for (Row row : popupSettingsLayout()) {
                if (inRect(x, y, row.x, row.y, row.w, row.h)) {
                    clickSetting(row, x, y);
                    return true;
                }
            }
            if (inRect(x, y, SET_X, SET_Y, SET_W, SET_H)) {
                return true;
            }
        }
        editingText = null;
        // The nav column and the inspector sit beside the sheet, so their clicks
        // must not be filtered out by a sheet-only bounds check.
        if (!inside) {
            return true;
        }

        // Right click on a module opens its settings (and closes the others)
        // without toggling the module itself; right clicking the open card
        // again closes it.
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            if (inPreviewPanel(x, y)) {
                previewDragging = true;
                previewDragX = x;
                previewDragY = y;
                return true;
            }
            CardRect rc = hitCard(x, y);
            if (rc != null && !visibleSettings(rc.module).isEmpty()) {
                openSettings(rc.module);
                anim(rc.module).press = 1f;
                refreshLayout();
            }
            return true;
        }

        // Left click on the preview rotates the model too, like right click.
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && inPreviewPanel(x, y)) {
            previewDragging = true;
            previewDragX = x;
            previewDragY = y;
            return true;
        }

        // Search field (clear button takes priority when the field has text).
        if (inRect(x, y, searchX(), SEARCH_Y, SEARCH_W, SEARCH_H)) {
            if (!search.isEmpty() && inRect(x, y, searchX() + SEARCH_W - 30f, SEARCH_Y, 30f, SEARCH_H)) {
                search = "";
                refreshLayout();
                return true;
            }
            searchFocused = true;
            searchSelectAll = false;
            return true;
        }
        searchFocused = false;
        searchSelectAll = false;

        // Top navigation tabs, including the HUD editor shortcut and, on the
        // cosmetics screen, the collection sections.
        for (NavTab tab : navTabs) {
            if (!inRect(x, y, tab.x(), tab.y(), tab.w(), tab.h())) {
                continue;
            }
            if (tab.hudEditor()) {
                ConfigManager.save();
                minecraft.setScreenAndShow(new EditHudScreen());
            } else if (tab.section() != null) {
                if (tab.section() != cosmeticSection) {
                    cosmeticSection = tab.section();
                    scroll = 0f;
                    scrollTarget = 0f;
                    refreshLayout();
                }
            } else {
                selectCategory(tab.category());
            }
            return true;
        }

        // Cosmetics sub-tabs (Capes / Wings / Hats / Aura).
        if (!cosmeticsOnly && clickCosmeticTabs(x, y)) {
            return true;
        }

        // Scrollbar.
        if (maxScroll() > 0f) {
            float sbX = AX + contentW() + 6f;
            if (inRect(x, y, sbX - 4f, AY, 10f, AH)) {
                draggingScrollbar = true;
                scrollbarGrab = Anim.clamp01(scroll / Math.max(1e-3f, maxScroll()));
                return true;
            }
        }

        CardRect c = hitCard(x, y);
        if (c == null) {
            return true;
        }
        Module m = c.module;
        CardAnim a = anim(m);

        // The info marker after the name opens the inspector, and the gear
        // beside the switch does the same. The star toggles the favourite.
        float infoCx = cardInfoX(m, c.x, c.w);
        if (!visibleSettings(m).isEmpty()
                && inRect(x, y, infoCx - 8f, c.y + 4f, 16f, 18f)) {
            openSettings(m);
            a.press = 1f;
            refreshLayout();
            return true;
        }
        if (!visibleSettings(m).isEmpty()
                && inRect(x, y, c.x + c.w - 69f, c.y + 18f, 22f, 22f)) {
            openSettings(m);
            a.press = 1f;
            refreshLayout();
            return true;
        }
        if (inRect(x, y, c.x + c.w - 89f, c.y + 16f, 22f, 24f)) {
            m.setFavorited(!m.isFavorited());
            ConfigManager.save();
            return true;
        }

        // Settings controls.
        if (a.expand > 0.3f) {
            for (Row row : settingsLayout(c)) {
                if (clickSetting(row, x, y)) {
                    return true;
                }
            }
        }

        // A left click anywhere on the card switches the module on or off; its
        // settings open with a right click (the gear and info icons above stay
        // as extra shortcuts into the inspector).
        m.toggle();
        a.flash = m.isEnabled() ? 1f : 0f;
        a.press = 1f;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        float x = (float) ((event.x() - offX) / ui) - layoutShiftX;
        float y = (float) ((event.y() - offY) / ui);
        mx = x;
        my = y;

        if (previewDragging) {
            previewYaw += (float) (x - previewDragX) * 1.2f;
            previewPitch = Anim.clamp(previewPitch + (float) (y - previewDragY) * 0.8f, -35f, 35f);
            previewDragX = x;
            previewDragY = y;
            return true;
        }

        if (draggingScrollbar) {
            float frac = (y - AY) / Math.max(1f, AH);
            scrollTarget = Anim.clamp(frac * maxScroll(), 0f, maxScroll());
            return true;
        }
        if (draggingPopupScrollbar) {
            float max = popupMaxScroll();
            float thumbH = popupThumbH(max);
            float travel = Math.max(1f, popupTrackH() - thumbH);
            float frac = (y - popupTrackY() - popupScrollbarGrab * thumbH) / travel;
            popupScroll = Anim.clamp(frac * max, 0f, max);
            return true;
        }
        if (draggedSlider != null) {
            if (popupModule != null) {
                for (Row row : popupSettingsLayout()) {
                    if (row.setting == draggedSlider) {
                        draggedSlider.setFraction(Anim.clamp01((x - row.x) / row.w));
                        return true;
                    }
                }
                return true;
            }
            for (CardRect c : cardLayout()) {
                if (!visibleSettings(c.module).contains(draggedSlider)) {
                    continue;
                }
                for (Row row : settingsLayout(c)) {
                    if (row.setting == draggedSlider) {
                        draggedSlider.setFraction(Anim.clamp01((x - row.x) / row.w));
                        return true;
                    }
                }
            }
            return true;
        }
        if (draggedColor != null) {
            if (popupModule != null) {
                for (Row row : popupSettingsLayout()) {
                    if (row.setting == draggedColor) {
                        applyColorDrag(row, x, y);
                        return true;
                    }
                }
                return true;
            }
            for (CardRect c : cardLayout()) {
                if (!visibleSettings(c.module).contains(draggedColor)) {
                    continue;
                }
                for (Row row : settingsLayout(c)) {
                    if (row.setting == draggedColor) {
                        applyColorDrag(row, x, y);
                        return true;
                    }
                }
            }
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        draggedSlider = null;
        draggedColor = null;
        draggedColorChannel = -1;
        draggingScrollbar = false;
        draggingPopupScrollbar = false;
        previewDragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        // While the search field has focus the player is typing a query, so the
        // wheel must not drag the list out from under the caret.
        if (searchFocused) {
            return true;
        }
        float x = (float) ((mouseX - offX) / ui) - layoutShiftX;
        float y = (float) ((mouseY - offY) / ui);
        // The wheel belongs to the panel under the pointer: the inspector
        // scrolls its settings, the module sheet scrolls the card grid.
        if (popupModule != null && inRect(x, y, SET_X, SET_Y, SET_W, SET_H)) {
            popupScroll = Anim.clamp(popupScroll - (float) scrollY * 35f, 0f, popupMaxScroll());
            return true;
        }
        float max = maxScroll();
        if (max <= 0f) {
            return true;
        }
        scrollTarget = Anim.clamp(scrollTarget - (float) scrollY * 35f, 0f, max);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (capturingKeybind != null) {
            if (event.key() == InputConstants.KEY_ESCAPE) {
                capturingKeybind = null;
                swallowCharUntil = System.currentTimeMillis() + 200L;
                return true;
            }
            if (event.key() == InputConstants.KEY_DELETE) {
                capturingKeybind.setValue(0);
                capturingKeybind = null;
                swallowCharUntil = System.currentTimeMillis() + 200L;
                return true;
            }
            capturingKeybind.setValue(event.key());
            capturingKeybind = null;
            // Minecraft sends charTyped separately from keyPressed, so without
            // this the bound letter would also be typed into the search bar.
            swallowCharUntil = System.currentTimeMillis() + 200L;
            return true;
        }
        if (popupModule != null && event.key() == InputConstants.KEY_ESCAPE) {
            closePopup();
            return true;
        }
        if (popupModule != null
                && (event.key() == InputConstants.KEY_LSHIFT || event.key() == InputConstants.KEY_RSHIFT)) {
            closePopup();
            return true;
        }
        if (popupModule != null
                && (event.key() == InputConstants.KEY_PAGEDOWN || event.key() == InputConstants.KEY_PAGEUP)) {
            float page = popupHeight() * 0.8f;
            popupScroll = Anim.clamp(
                    popupScroll + (event.key() == InputConstants.KEY_PAGEDOWN ? page : -page),
                    0f, popupMaxScroll());
            return true;
        }
        if (editingText != null) {
            if (event.key() == InputConstants.KEY_BACKSPACE) {
                String value = editingText.getValue();
                if (!value.isEmpty()) {
                    editingText.setValue(value.substring(0, value.length() - 1));
                }
                return true;
            }
            if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_ESCAPE) {
                editingText = null;
                return true;
            }
        }
        if (event.key() == InputConstants.KEY_RSHIFT || event.key() == InputConstants.KEY_ESCAPE) {
            onClose();
            return true;
        }
        // Ctrl+A: focus the field and select the whole query, so the next
        // character or Delete replaces it.
        if (capturingKeybind == null && editingText == null && event.isSelectAll()) {
            searchFocused = true;
            searchSelectAll = !search.isEmpty();
            return true;
        }
        // Backspace and Delete edit the query whenever the field is focused or
        // holds a selected query; Delete clears a selection in one keystroke.
        boolean erase = event.key() == InputConstants.KEY_BACKSPACE || event.key() == InputConstants.KEY_DELETE;
        if (erase && (!search.isEmpty() || searchFocused)) {
            if (searchSelectAll) {
                search = "";
            } else if (!search.isEmpty()) {
                search = search.substring(0, search.length() - 1);
            }
            searchSelectAll = false;
            searchFocused = true;
            refreshLayout();
            return true;
        }
        if (event.key() == InputConstants.KEY_RETURN) {
            searchFocused = false;
            searchSelectAll = false;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (System.currentTimeMillis() <= swallowCharUntil) {
            return true;
        }
        if (editingText != null) {
            String typed = event.codepointAsString();
            if (typed != null && !typed.isEmpty() && !Character.isISOControl(typed.charAt(0))
                    && editingText.getValue().length() < editingText.getMaxLength()) {
                editingText.setValue(editingText.getValue() + typed);
            }
            return true;
        }
        // Any printable key types into the search field, even when it was not
        // clicked first: the dashboard is meant to be searchable right away.
        if (capturingKeybind == null) {
            String typed = event.codepointAsString();
            if (typed != null && !typed.isBlank()) {
                if (searchSelectAll) {
                    // Typing over a Ctrl+A selection replaces the whole query.
                    search = "";
                    searchSelectAll = false;
                    catAnim = 0f;
                }
                if (search.length() < 24) {
                    searchFocused = true;
                    if (search.isEmpty()) {
                        catAnim = 0f;
                    }
                    search += typed;
                    // Only clamp to the new (possibly shorter) result list; the
                    // wheel keeps working while the query is typed.
                    refreshLayout();
                }
                return true;
            }
        }
        return super.charTyped(event);
    }

    @Override
    public void onClose() {
        if (ClientSettings.rememberMenuState()) {
            rememberedSearch = search;
            rememberedScroll = scrollTarget;
            rememberedCategory = category;
        }
        ConfigManager.save();
        super.onClose();
    }

    private void refreshLayout() {
        // The visible list changed, so the scroll range may have shrunk.
        visibleModulesCache = null;
        cardLayoutDirty = true;
        float max = maxScroll();
        if (scrollTarget > max) {
            scrollTarget = max;
        }
    }

    private void openSettings(Module module) {
        editingText = null;
        if (ClientSettings.popupSettingsEnabled()) {
            if (popupModule == module) {
                closePopup();
                return;
            }
            popupModule = module;
            popupClosing = false;
            popupScroll = 0f;
            return;
        }
        popupModule = null;
        if (expandedModule != null && expandedModule != module) {
            CardAnim closing = anim(expandedModule);
            closing.expand = 0f;
            closing.spin = 0f;
        }
        boolean wasOpen = anim(module).open;
        for (Map.Entry<Module, CardAnim> entry : cardAnims.entrySet()) {
            entry.getValue().open = !wasOpen && entry.getKey() == module;
        }
        expandedModule = module;
        expandedIndex = visibleModules().indexOf(module);
    }

    private void closePopup() {
        popupClosing = true;
        editingText = null;
        capturingKeybind = null;
    }

    private boolean clickSetting(Row row, float x, float y) {
        if (!inRect(x, y, row.x, row.y, row.w, row.h)) {
            return false;
        }
        Setting<?> setting = row.setting;
        if (setting instanceof BooleanSetting bool) {
            bool.toggle();
        } else if (setting instanceof NumberSetting number) {
            draggedSlider = number;
            number.setFraction(Anim.clamp01((x - row.x) / row.w));
        } else if (setting instanceof ModeSetting mode) {
            // One click changes the value: switch, or next option on longer lists.
            mode.cycle();
        } else if (setting instanceof TextSetting text) {
            editingText = text;
        } else if (setting instanceof KeybindSetting keybind) {
            capturingKeybind = keybind;
            editingText = null;
        } else if (setting instanceof ActionSetting action) {
            action.activate();
            // Reset may change row heights (color pickers, mode values).
            refreshLayout();
        } else if (setting instanceof ColorSetting color) {
            if (color == ClientSettings.accentThemeSetting()) {
                for (int i = 0; i < ACCENT_SWATCHES.length; i++) {
                    if (inRect(x, y, accentSwatchX(row.x, row.w, i), row.y + 4f, 14f, 14f)) {
                        color.setValue((color.getAlpha() << 24) | (ACCENT_SWATCHES[i] & 0xFFFFFF));
                        ConfigManager.save();
                        return true;
                    }
                }
            }
            if (inRect(x, y, row.x, row.y, row.w, 30f)) {
                colorOpen.put(color, !isColorOpen(color));
                refreshLayout();
                return true;
            }
            if (isColorOpen(color)) {
                int[] palette = COLOR_PALETTE;
                float paletteX = row.x + 18f;
                float paletteY = row.y + 30f;
                for (int i = 0; i < palette.length; i++) {
                    float swatchX = paletteX + i * 15f;
                    if (inRect(x, y, swatchX, paletteY, 12f, 10f)) {
                        color.setValue((color.getAlpha() << 24) | (palette[i] & 0xFFFFFF));
                        return true;
                    }
                }
                float barX = row.x + 18f;
                float barW = row.w - 48f;
                float hueY = row.y + 44f;
                if (inRect(x, y, barX, hueY, barW, 10f)) {
                    draggedColor = color;
                    draggedColorChannel = 4;
                    applyColorPicker(color, row, x, y, 4);
                    return true;
                }
                float squareY = row.y + 58f;
                if (inRect(x, y, barX, squareY, barW, 48f)) {
                    draggedColor = color;
                    draggedColorChannel = 5;
                    applyColorPicker(color, row, x, y, 5);
                    return true;
                }
                for (int i = 0; i < 4; i++) {
                    float barY = row.y + 118f + i * 22f;
                    if (inRect(x, y, barX, barY, barW, 16f)) {
                        applyColorChannel(color, i,
                                Math.round(255f * Anim.clamp01((x - barX) / barW)));
                        draggedColor = color;
                        draggedColorChannel = i;
                        return true;
                    }
                }
            }
        }
        return true;
    }

    private void applyColorDrag(Row row, float x, float y) {
        if (draggedColorChannel >= 4) {
            applyColorPicker(draggedColor, row, x, y, draggedColorChannel);
            return;
        }
        float barX = row.x + 18f;
        float barW = row.w - 48f;
        applyColorChannel(draggedColor, draggedColorChannel,
                Math.round(255f * Anim.clamp01((x - barX) / barW)));
    }

    private void applyColorPicker(ColorSetting color, Row row, float x, float y, int control) {
        float hueX = row.x + 18f;
        float pickerW = row.w - 48f;
        float[] hsv = rgbToHsv(color.getRed(), color.getGreen(), color.getBlue());
        if (control == 4) {
            hsv[0] = Anim.clamp01((x - hueX) / pickerW);
        } else {
            hsv[1] = Anim.clamp01((x - hueX) / pickerW);
            hsv[2] = 1f - Anim.clamp01((y - (row.y + 58f)) / 48f);
        }
        int rgb = net.minecraft.util.Mth.hsvToRgb(hsv[0], hsv[1], hsv[2]);
        color.setRgba((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, color.getAlpha());
    }

    private void applyColorChannel(ColorSetting color, int channel, int v) {
        int r = color.getRed();
        int g = color.getGreen();
        int b = color.getBlue();
        int a = color.getAlpha();
        switch (channel) {
            case 0 -> r = v;
            case 1 -> g = v;
            case 2 -> b = v;
            default -> a = v;
        }
        color.setRgba(r, g, b, a);
    }

    // ---------------------------------------------------------------- helpers

    private static boolean inRect(double px, double py, double x, double y, double w, double h) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    /**
     * Truncates to {@code maxWidth} design pixels at the given text scale.
     * The safety margin compensates for Minecraft rounding every glyph advance
     * up to a whole pixel inside the scaled pose, which makes rendered text a
     * few percent wider than the measured width.
     */
    private static String fit(String text, float maxWidth, float scale) {
        return fit(text, maxWidth, scale, false);
    }

    private static String fit(String text, float maxWidth, float scale, boolean bold) {
        float limit = maxWidth / WIDTH_SAFETY;
        if (Draw.uiWidth(text, bold) * scale <= limit) {
            return text;
        }
        String out = text;
        while (!out.isEmpty() && Draw.uiWidth(out + "...", bold) * scale > limit) {
            out = out.substring(0, out.length() - 1);
        }
        return out + "...";
    }

    private static String formatNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < 1.0E-6) {
            return String.valueOf((long) Math.rint(value));
        }
        String s = String.format(Locale.ROOT, "%.2f", value);
        while (s.endsWith("0")) {
            s = s.substring(0, s.length() - 1);
        }
        if (s.endsWith(".")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    private enum CosmeticSection {
        ALL("All Cosmetics", Items.ENDER_CHEST),
        PREMIUM("Premium", Items.NETHER_STAR),
        CAPES("Cloaks", Items.ELYTRA),
        ACCESSORIES("Accessories", Items.LEATHER_CHESTPLATE),
        BOOTS("Boots", Items.DIAMOND_BOOTS),
        BANDANAS("Bandanas", Items.LEATHER_HELMET),
        SHIELDS("Shields", Items.SHIELD),
        WINGS("Wings", Items.PHANTOM_MEMBRANE),
        PETS("Pets", Items.BONE),
        WEAPONS("Weapons", Items.DIAMOND_SWORD),
        AURAS("Auras", Items.END_ROD),
        ICONS("Icons", Items.NAME_TAG),
        BLC_ICONS("BLC Icons", Items.NAME_TAG);

        private final String title;
        private final Item icon;

        CosmeticSection(String title, Item icon) {
            this.title = title;
            this.icon = icon;
        }
    }
}
