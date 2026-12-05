package dev.octoclient.integration.oneconfig;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.ModuleManager;
import kotlin.Unit;
import kotlin.jvm.functions.Function2;
import kotlin.jvm.functions.Function3;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.BufferUtils;
import com.mojang.blaze3d.platform.InputConstants;
import org.polyfrost.oneconfig.api.config.v1.Property;
import org.polyfrost.oneconfig.api.config.v1.Tree;
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI;
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigDestination;
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage;
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPages;
import org.polyfrost.oneconfig.api.ui.v1.page.PageText;
import org.polyfrost.oneconfig.api.ui.v1.TreeHeaderDecorator;
import org.polyfrost.oneconfig.api.ui.v1.TreeHeaderDecorators;
import org.polyfrost.oneconfig.api.ui.v1.components.ControlStyle;
import org.polyfrost.oneconfig.api.ui.v1.components.MenuAction;
import org.polyfrost.oneconfig.api.ui.v1.components.MenuItemSize;
import org.polyfrost.oneconfig.api.ui.v1.components.OptionMenuContributors;

import androidx.compose.foundation.layout.BoxKt;
import androidx.compose.foundation.layout.BoxScope;
import androidx.compose.runtime.Composer;
import androidx.compose.ui.Alignment;
import androidx.compose.ui.Modifier;
import androidx.compose.ui.layout.LayoutCoordinates;
import androidx.compose.ui.layout.OnGloballyPositionedModifierKt;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;

import java.lang.reflect.Method;
import java.nio.DoubleBuffer;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * OctoClient's row behavior inside OneConfig's own module list.
 *
 * <p>Mouse input is handled from {@code MouseHandler} (see the mixin) instead of
 * a Compose overlay, because an overlay used to swallow the switch and the row
 * expander. Every module row records the rectangle Compose laid out for it, so
 * the handler can hit-test the pointer without touching OneConfig's widgets:</p>
 *
 * <ul>
 *   <li>left click on the module: toggle the module on/off</li>
 *   <li>right click on the module: open the module's OctoClient settings</li>
 *   <li>left press and drag onto another row: move the module there</li>
 * </ul>
 *
 * <p>The native switch and expander at the right end of a header keep working:
 * a left click there is left to OneConfig, only clicks on the module text toggle.</p>
 */
public final class OctoOneConfigUi {
    static final String MODULE_METADATA = "octoclient.module";
    /** Yellow of the favorite star and its row action (Compose packs ARGB in the high half). */
    private static final long FAVORITE_YELLOW = 0xFFFFD700L << 32;
    /** Module name to its row bounds ({x0, y0, x1, y1}) as laid out by Compose. */
    private static final Map<String, float[]> ROW_BOUNDS = new ConcurrentHashMap<>();
    /** The Compose node each row rectangle was measured from, so stale rows can be dropped. */
    private static final Map<String, LayoutCoordinates> ROW_NODES = new ConcurrentHashMap<>();
    private static final DoubleBuffer CURSOR_X = BufferUtils.createDoubleBuffer(1);
    private static final DoubleBuffer CURSOR_Y = BufferUtils.createDoubleBuffer(1);
    private static final boolean DEBUG = Boolean.getBoolean("octoclient.debugMenu");
    /** Pixels the pointer must travel before a press becomes a drag. */
    private static final double DRAG_THRESHOLD = 6.0;
    /**
     * Right-end pixel bands of a header that stay with OneConfig instead of the row click.
     *
     * <p>The switch is not one of them: OneConfig's switch expands the card as soon as it is
     * clicked, which is why a left click near the end of a row sometimes opened the settings.
     * The row click therefore covers the label, the switch and its "On"/"Off" label, and
     * only the fold chevron and the "…" menu keep OneConfig's own behavior.</p>
     */
    private static final double CHEVRON_FROM_RIGHT = 26d;
    /** Left edge of the "…" row menu, measured from the header's right end. */
    private static final double MORE_FROM_RIGHT = 100d;
    /** Right edge of the "…" row menu, measured from the header's right end. */
    private static final double MORE_FROM_RIGHT_END = 150d;
    /** Dev-only: {@code -Doctoclient.autoRowClick=left|right} fires one synthetic row click. */
    private static final String AUTO_CLICK = System.getProperty("octoclient.autoRowClick");
    /** Dev-only: {@code -Doctoclient.demoSequence=true} drives the list for a screencast. */
    private static final boolean DEMO = Boolean.getBoolean("octoclient.demoSequence");
    /** Dev-only: {@code -Doctoclient.openPage=cosmetics} opens that sidebar page for captures. */
    private static final String DEV_PAGE = System.getProperty("octoclient.openPage");

    private static boolean devPageOpened;
    /** Ticks since the dev page was first requested; -1 until the screen is up. */
    private static int devPageTicks = -1;

    private static int demoTick;
    private static int demoStage;
    private static boolean demoAnnounced;

    /** Ticks left to bring OneConfig back to the module list; -1 once it is the current page. */
    private static int menuRetryTicks = -1;
    /** Set once OneConfig's own Mods tab has been taken out of the sidebar. */
    private static boolean modsTabHidden;

    private static boolean installed;
    private static Method localToWindow;
    private static Method sizeOf;
    private static boolean boundsFailureLogged;

    private static double cursorX;
    private static double cursorY;
    private static double pressX;
    private static double pressY;
    private static boolean pressed;
    private static int pressedButton = -1;
    private static String pressedRow;
    private static boolean dragging;
    private static String dropRow;
    private static boolean autoClicked;
    private static final java.util.Set<String> SEEN_TREES = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static final java.util.Set<String> WAITING_LOGGED =
            java.util.concurrent.ConcurrentHashMap.newKeySet();

    private OctoOneConfigUi() {
    }

    public static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        OptionMenuContributors.register(property -> settingsMenu(property));
        // The sidebar gets an OctoClient and a Cosmetics button, both opening their card page.
        if (!Boolean.getBoolean("octoclient.noSidebarPages")) {
            OctoConfigPage.install();
        }
        // OneConfig's native module cards: the header decorator only measures each
        // row, so the raw mouse path can toggle on left click and open the module
        // settings on right click without swallowing OneConfig's own widgets.
        TreeHeaderDecorators.register(new ModuleHeaderDecorator());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            rememberPage();
            devOpenPage();
            devAutoClick();
            devSequence();
            if (!Boolean.getBoolean("octoclient.noSidebarPages")) {
                hideModsTab(client.gui.screen());
            }
            keepModuleList();
            // A click only switches the module; its settings stay folded.
            settleFoldedCard();
            // Rows of a page that was left must not swallow clicks on the new one.
            pruneDetachedRows();
            // A right click asked for one module's settings before its page was ready.
            applyPendingOpen();
            // Property edits (the favorite star) rebuild the tree outside the click.
            OctoOneConfig.applyPendingRebuild();
        });
        System.out.println("[OctoClient] module row input active");
    }

    private static List<MenuAction> settingsMenu(Property<?> property) {
        return settingsMenuForName(property.getMetadata(MODULE_METADATA));
    }

    private static List<MenuAction> settingsMenuForName(String moduleName) {
        if (moduleName == null) {
            return Collections.emptyList();
        }
        dev.octoclient.module.Module module = ModuleManager.get().byName(moduleName).orElse(null);
        boolean favorite = module != null && module.isFavorited();
        // Settings need no entry here: right click opens them. The one action left is the
        // favorite star, drawn in yellow so it reads as a star and not as a danger action.
        return Collections.singletonList(favoriteAction(moduleName, favorite));
    }

    /**
     * The yellow favorite action of a module row.
     *
     * <p>OneConfig's coloured constructor is private in the bytecode and its public
     * wrappers are synthetic, so the colour goes in through reflection; without it the
     * action still works, just in the theme's normal text colour.</p>
     */
    private static MenuAction favoriteAction(String moduleName, boolean favorite) {
        kotlin.jvm.functions.Function0<Unit> click = () -> toggleFavorite(moduleName);
        String label = favorite ? "Remove favorite" : "Add favorite";
        String detail = "Mark this module with a yellow star";
        try {
            java.lang.reflect.Constructor<MenuAction> constructor = MenuAction.class.getDeclaredConstructor(
                    PageText.class, kotlin.jvm.functions.Function0.class, String.class,
                    androidx.compose.ui.graphics.painter.Painter.class, String.class, ControlStyle.class,
                    boolean.class, String.class, Boolean.class, String.class, String.class,
                    MenuItemSize.class, kotlin.jvm.functions.Function2.class, List.class,
                    boolean.class, boolean.class, long.class);
            constructor.setAccessible(true);
            return constructor.newInstance(PageText.literal(label), click, "star", null, detail,
                    ControlStyle.Ghost, true, null, null, null, null, MenuItemSize.Compact, null,
                    Collections.emptyList(), true, true, FAVORITE_YELLOW);
        } catch (Throwable noColorConstructor) {
            return new MenuAction(label, "star", detail, false, true, click);
        }
    }

    /** Folds or unfolds the module's settings inside the menu. */
    private static Unit openSettings(String moduleName) {
        openModuleSettings(moduleName);
        return Unit.INSTANCE;
    }

    /** Module whose settings were asked for before its list was on screen. */
    private static volatile String openModule;
    private static boolean openFailureLogged;

    /**
     * Switches one module's settings, unfolding a folded card and folding an open one.
     *
     * <p>Whether a card is folded lives in Compose, so no rebuild and no tree metadata
     * can open it: only a click on the header does, and that same click folds it again.
     * Right click therefore plays that click for the row it landed on, straight into
     * OneConfig's own scene.</p>
     */
    public static void openModuleSettings(String moduleName) {
        if (!moduleListShowing()) {
            openModule = moduleName;
            requestModuleList();
            return;
        }
        unfoldCard(moduleName);
    }

    /** Applies an open request that arrived before the module list was on screen. */
    private static void applyPendingOpen() {
        String moduleName = openModule;
        if (moduleName == null || !moduleListShowing()) {
            return;
        }
        openModule = null;
        unfoldCard(moduleName);
    }

    /**
     * Clicks the module's header inside OneConfig's scene. The pointer is pinned to the
     * header for the click, so it lands on that row no matter where the cursor sits, and
     * the app is left with the real cursor again afterwards. OneConfig folds an unfolded
     * card on the same click, so this both opens and closes the settings.
     */
    private static void unfoldCard(String moduleName) {
        float[] bounds = ROW_BOUNDS.get(moduleName);
        Minecraft minecraft = Minecraft.getInstance();
        Screen screen = minecraft == null ? null : minecraft.gui.screen();
        if (bounds == null || screen == null) {
            return;
        }
        // The label bar, well left of the switch and the fold chevron.
        double x = bounds[0] + (bounds[2] - bounds[0]) * 0.3d;
        double y = (bounds[1] + bounds[3]) / 2d;
        try {
            Object offset = null;
            java.lang.reflect.Method pinPointer = null;
            try {
                Class<?> offsetClass = Class.forName("androidx.compose.ui.geometry.Offset");
                offset = offsetClass.getMethod("box-impl", long.class)
                        .invoke(null, packOffset((float) x, (float) y));
                pinPointer = screen.getClass().getMethod("setTestPointer-_kEHs6E", offsetClass);
                pinPointer.invoke(screen, offset);
            } catch (Throwable noScene) {
                pinPointer = null;
            }
            MouseButtonEvent click = new MouseButtonEvent(x, y,
                    new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
            screen.mouseClicked(click, false);
            screen.mouseReleased(click);
            if (pinPointer != null) {
                pinPointer.invoke(screen, new Object[]{null});
            }
            System.out.println("[OctoClient] module settings toggled in the menu: " + moduleName);
        } catch (Throwable t) {
            if (openFailureLogged) {
                return;
            }
            openFailureLogged = true;
            System.err.println("[OctoClient] could not open a module's settings: " + t);
        }
    }

    /** Toggles the favorite star that the old dashboard used to offer. */
    private static Unit toggleFavorite(String moduleName) {
        ModuleManager.get().byName(moduleName).ifPresent(module -> {
            module.setFavorited(!module.isFavorited());
            ConfigManager.save();
            OctoOneConfig.requestRebuild();
            System.out.println("[OctoClient] favorite " + moduleName + "=" + module.isFavorited());
        });
        return Unit.INSTANCE;
    }

    /**
     * Last Cosmetics / Styles / Credits page the user visited. The menu reopens on it
     * instead of the module list, so stepping out to look at the character and back in
     * does not lose the tab. The module list stays one click away in the sidebar.
     */
    private static volatile Object lastPageDestination;

    /** Records the current page while the menu is open (the module list is not recorded). */
    private static void rememberPage() {
        try {
            Object argument = OneConfigUI.getCurrentPageArgument();
            if (argument instanceof OneConfigDestination destination
                    && !(destination instanceof OneConfigDestination.ModConfig)) {
                lastPageDestination = destination;
            }
        } catch (Throwable ignored) {
            // A page that is not readable yet simply is not remembered.
        }
    }

    /** Opens the module list from the RSHIFT shortcut, retrying while the config registers. */
    public static void requestModuleList() {
        menuRetryTicks = 80;
        Object last = lastPageDestination;
        if (last instanceof OneConfigDestination destination) {
            try {
                OneConfigUI.open(destination);
                System.out.println("[OctoClient] reopened the last menu page");
                return;
            } catch (Throwable ignored) {
                // Fall back to the module list if the page is gone.
            }
        }
        openModConfig();
    }

    /** OneConfig's native page for OctoClient: category tabs plus module cards. */
    private static void openModConfig() {
        OneConfigUI.open(new OneConfigDestination.ModConfig(
                OneConfigPages.modConfig(OctoOneConfig.CONFIG_ID)));
    }

    /**
     * Whether the module list is laid out on screen right now: OneConfig reports no page
     * argument while a config page is open, so the measured rows are the reliable signal.
     */
    private static boolean moduleListShowing() {
        Minecraft minecraft = Minecraft.getInstance();
        Screen screen = minecraft == null ? null : minecraft.gui.screen();
        if (screen == null || !OneConfigUI.isOneConfigScreen(screen)) {
            return false;
        }
        pruneDetachedRows();
        return !ROW_BOUNDS.isEmpty();
    }

    /** Whether the window is currently showing one of the OctoClient card pages. */
    private static boolean onConfigPage() {
        Object argument = OneConfigUI.getCurrentPageArgument();
        return argument instanceof OneConfigDestination.ModConfig config
                && octoConfig(config.getTarget().getModId());
    }

    /** Both the OctoClient cards and the Cosmetics cards belong to this client's menu. */
    private static boolean octoConfig(String modId) {
        return OctoOneConfig.CONFIG_ID.equals(modId);
    }

    /**
     * Takes OneConfig's built-in "Mods" page out of the navigation sidebar, so the stock mod
     * gallery is gone; Profiles, Keybinds, Themes and Preferences stay. RSHIFT still lands on the
     * OctoClient card page itself.
     */
    private static void hideModsTab(Screen screen) {
        if (modsTabHidden || screen == null || !OneConfigUI.isOneConfigScreen(screen)) {
            return;
        }
        modsTabHidden = true;
        try {
            for (OneConfigPage page : new java.util.ArrayList<>(OneConfigPages.all())) {
                PageText title = page.getTitle();
                if (title != null && "Mods".equalsIgnoreCase(title.getFallback())) {
                    OneConfigPages.unregister(page.getId());
                    System.out.println("[OctoClient] hid OneConfig's Mods tab: " + page.getId());
                }
            }
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not hide OneConfig's Mods tab: " + t);
        }
    }

    /**
     * The mod gallery is not part of the OctoClient menu: RSHIFT and the sidebar entry belong on
     * the module list, so OneConfig's page is checked until it really shows that list. Right after
     * a launch the config can still be registering, and OneConfig then falls back to the gallery.
     */
    private static void keepModuleList() {
        if (menuRetryTicks <= 0) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Screen screen = minecraft == null ? null : minecraft.gui.screen();
        if (screen == null || !OneConfigUI.isOneConfigScreen(screen)) {
            return;
        }
        // OneConfig reports no page argument while a config page is open, so the module rows
        // Compose actually laid out are the reliable signal that the list is on screen.
        boolean onModuleList = onConfigPage() || !ROW_BOUNDS.isEmpty();
        if (onModuleList) {
            menuRetryTicks = -1;
            return;
        }
        // Few attempts only: every open rebuilds OneConfig's page, which is the most
        // expensive thing the menu does while it opens.
        if (menuRetryTicks-- % 20 == 0) {
            openModConfig();
        }
    }

    private static void toggle(String moduleName) {
        ModuleManager.get().byName(moduleName).ifPresent(module -> {
            module.setEnabled(!module.isEnabled());
            // A card click only switches the module: keep its settings folded either way,
            // otherwise switching a module on opened its settings as well.
            OctoOneConfig.setModuleCollapsed(moduleName, true);
            ConfigManager.save();
            OctoConfigTheme.refresh();
            // OneConfig can still fold the card open on the release it saw, so fold it
            // back once more on the next ticks instead of leaving its settings open.
            pendingFold = moduleName;
            pendingFoldTicks = 2;
            System.out.println("[OctoClient] module row click " + moduleName + "="
                    + module.isEnabled());
        });
    }

    /** Card whose settings must stay folded after its click; -1 ticks once done. */
    private static String pendingFold;
    private static int pendingFoldTicks = -1;

    /** Folds the settings of the last clicked card again, in case OneConfig opened them. */
    private static void settleFoldedCard() {
        String moduleName = pendingFold;
        if (moduleName == null || pendingFoldTicks < 0 || --pendingFoldTicks >= 0) {
            return;
        }
        pendingFold = null;
        if (!OctoOneConfig.isModuleCollapsed(moduleName)) {
            OctoOneConfig.setModuleCollapsed(moduleName, true);
            OctoOneConfig.rebuild();
            System.out.println("[OctoClient] folded the clicked card again: " + moduleName);
        }
    }

    private static final class ModuleHeaderDecorator extends TreeHeaderDecorator {
        @Override
        public void Decorate(Tree tree, Function2<? super Composer, ? super Integer, Unit> content,
                             Composer composer, int changed) {
            String title = tree.getTitle() == null ? null : String.valueOf(tree.getTitle());
            String moduleName = tree.getMetadata(MODULE_METADATA);
            if (moduleName == null && title != null
                    && ModuleManager.get().byName(title).isPresent()) {
                moduleName = title;
            }
            if (DEBUG && SEEN_TREES.add(String.valueOf(title))) {
                System.out.println("[OctoClient] decorate title=" + title
                        + " module=" + moduleName);
            }
            if (moduleName == null) {
                content.invoke(composer, changed);
                return;
            }
            final String rowName = moduleName;
            final boolean favorite = ModuleManager.get().byName(moduleName)
                    .map(dev.octoclient.module.Module::isFavorited).orElse(false);

            Function3<BoxScope, Composer, Integer, Unit> decorated = (scope, childComposer, flags) -> {
                content.invoke(childComposer, changed);
                if (favorite) {
                    drawFavoriteStar(scope, childComposer);
                }
                return Unit.INSTANCE;
            };
            // The box only measures the header: its own bounds are the row's real width and
            // height, which the raw mouse hit test needs. It takes no clicks, so OneConfig's
            // own switch and expander keep working.
            Modifier modifier = OnGloballyPositionedModifierKt.onGloballyPositioned(
                    Modifier.Companion, coordinates -> {
                        recordBounds(rowName, coordinates);
                        return Unit.INSTANCE;
                    });
            BoxKt.Box(modifier, Alignment.Companion.getCenter(), false,
                    decorated, composer, changed, 0);
        }
    }

    /** Cached composable star icon; its Kotlin name carries the Color value-class suffix. */
    private static Method favoriteIcon;
    private static boolean starFailureLogged;

    /**
     * Draws the favorite star in yellow over the top right of the module header, so a
     * starred module reads at a glance instead of only in its settings.
     */
    private static void drawFavoriteStar(BoxScope scope, Composer composer) {
        try {
            if (favoriteIcon == null) {
                favoriteIcon = Class.forName("org.polyfrost.oneconfig.api.ui.v1.components.IconKt")
                        .getMethod("Icon-iJQMabo", String.class, long.class, Modifier.class,
                                Composer.class, int.class);
            }
            Modifier modifier = scope.align(Modifier.Companion, Alignment.Companion.getTopEnd());
            favoriteIcon.invoke(null, "star-filled", FAVORITE_YELLOW, modifier, composer, 0);
        } catch (Throwable t) {
            if (starFailureLogged) {
                return;
            }
            starFailureLogged = true;
            System.err.println("[OctoClient] could not draw the favorite star: " + t);
        }
    }

    // ------------------------------------------------------------- mouse input

    /** Called from the mouse mixin for every button press and release. */
    /**
     * One click of the module list.
     *
     * <p>Left click anywhere on a module card except its own switch and fold chevron
     * turns the module on or off; right click on a card unfolds its settings inside the
     * menu and folds them again on the next right click. Clicks on the switch and the
     * chevron are left to OneConfig, which owns those two widgets.</p>
     *
     * @return whether this click was one of ours and the menu must not handle it too
     */
    public static boolean onMouseButton(int button, int action) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return false;
        }
        Screen screen = minecraft.gui.screen();
        boolean inMenu = screen != null && OneConfigUI.isOneConfigScreen(screen);
        if (action == InputConstants.PRESS) {
            if (!inMenu) {
                return false;
            }
            pruneDetachedRows();
            refreshCursor();
            pressX = cursorX;
            pressY = cursorY;
            pressed = true;
            pressedButton = button;
            dragging = false;
            dropRow = null;
            pressedRow = rowAt(cursorX, cursorY);
            if (DEBUG) {
                System.out.println("[OctoClient] press button=" + button + " at " + cursorX + ","
                        + cursorY + " row=" + pressedRow + " rows=" + ROW_BOUNDS.size());
            }
            // Every press on a card is ours: OneConfig folds a card open on its own
            // press, and letting even the chevron or the "…" band through meant a
            // left click opened the settings instead of switching the module.
            return pressedRow != null;
        }
        if (action != InputConstants.RELEASE || !pressed) {
            return false;
        }
        pressed = false;
        String row = pressedRow;
        String target = dropRow;
        boolean moved = dragging;
        int usedButton = pressedButton;
        pressedRow = null;
        pressedButton = -1;
        dragging = false;
        dropRow = null;
        if (row == null) {
            return false;
        }
        if (moved && target != null && !target.equals(row)) {
            MenuOrder.move(row, target);
            OctoOneConfig.rebuild();
            System.out.println("[OctoClient] moved " + row + " onto " + target);
            return true;
        }
        if (usedButton == InputConstants.MOUSE_BUTTON_RIGHT) {
            openSettings(row);
            return true;
        }
        if (usedButton == InputConstants.MOUSE_BUTTON_LEFT) {
            if (inChevronZone(row, pressX)) {
                // The chevron at the right end folds the settings. OneConfig keeps that
                // state only in the row's composition, so record it for the rebuilt row.
                OctoOneConfig.setModuleCollapsed(row, !OctoOneConfig.isModuleCollapsed(row));
                OctoOneConfig.rebuild();
                return true;
            }
            toggle(row);
            return true;
        }
        return true;
    }

    /** Called from the mouse mixin while the pointer moves. */
    public static void onMouseMove(double x, double y) {
        cursorX = x;
        cursorY = y;
        if (!pressed || pressedButton != InputConstants.MOUSE_BUTTON_LEFT || pressedRow == null) {
            return;
        }
        if (!dragging) {
            double dx = cursorX - pressX;
            double dy = cursorY - pressY;
            if (dx * dx + dy * dy < DRAG_THRESHOLD * DRAG_THRESHOLD) {
                return;
            }
            dragging = true;
            if (DEBUG) {
                System.out.println("[OctoClient] dragging " + pressedRow);
            }
        }
        String over = rowAt(cursorX, cursorY);
        if (over != null) {
            dropRow = over;
        }
    }

    private static void refreshCursor() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return;
        }
        long window = minecraft.getWindow().handle();
        CURSOR_X.clear();
        CURSOR_Y.clear();
        cursorX = minecraft.mouseHandler.xpos();
        cursorY = minecraft.mouseHandler.ypos();
    }

    // ------------------------------------------------------------- row geometry

    /** Stores the row rectangle Compose laid out, so raw mouse input can hit-test it. */
    private static void recordBounds(String moduleName, LayoutCoordinates coordinates) {
        float[] bounds = boundsOf(coordinates);
        if (bounds == null) {
            ROW_BOUNDS.remove(moduleName);
            ROW_NODES.remove(moduleName);
            return;
        }
        ROW_BOUNDS.put(moduleName, bounds);
        ROW_NODES.put(moduleName, coordinates);
    }

    /**
     * Drops the rows whose Compose node left the composition.
     *
     * <p>{@link #ROW_BOUNDS} used to outlive the module list: opening Styles, Cosmetics or
     * OneConfig's Preferences leaves the last rectangles behind, and a raw click that landed
     * on one of them was swallowed and toggled a module instead of reaching the page - which is
     * why nothing on those pages reacted to the mouse. A row node is removed from the
     * composition when its page is left, so {@code isAttached()} says exactly which rectangles
     * still belong to the page on screen.</p>
     */
    private static void pruneDetachedRows() {
        java.util.Iterator<Map.Entry<String, LayoutCoordinates>> iterator =
                ROW_NODES.entrySet().iterator();
        int dropped = 0;
        while (iterator.hasNext()) {
            Map.Entry<String, LayoutCoordinates> entry = iterator.next();
            boolean attached;
            try {
                attached = entry.getValue().isAttached();
            } catch (Throwable gone) {
                attached = false;
            }
            if (!attached) {
                ROW_BOUNDS.remove(entry.getKey());
                iterator.remove();
                dropped++;
            }
        }
        if (DEBUG && dropped > 0) {
            System.out.println("[OctoClient] dropped " + dropped
                    + " module rows that left the menu page, left=" + ROW_BOUNDS.size());
        }
    }

    private static float[] boundsOf(LayoutCoordinates coordinates) {
        try {
            if (localToWindow == null) {
                localToWindow = LayoutCoordinates.class.getMethod("localToWindow-MK-Hz9U", long.class);
                sizeOf = LayoutCoordinates.class.getMethod("getSize-YbymL2g");
            }
            long position = (Long) localToWindow.invoke(coordinates, packOffset(0f, 0f));
            long size = (Long) sizeOf.invoke(coordinates);
            float x = Float.intBitsToFloat((int) (position >> 32));
            float y = Float.intBitsToFloat((int) position);
            float width = (int) (size >> 32);
            float height = (int) size;
            return new float[]{x, y, x + width, y + height};
        } catch (Throwable t) {
            if (!boundsFailureLogged) {
                boundsFailureLogged = true;
                System.err.println("[OctoClient] could not read OneConfig row bounds: " + t);
            }
            return null;
        }
    }

    private static long packOffset(float x, float y) {
        return ((long) Float.floatToRawIntBits(x) << 32)
                | (Float.floatToRawIntBits(y) & 0xFFFFFFFFL);
    }

    /**
     * Raw cursor position in Compose's own pixel space.
     *
     * <p>One conversion only: the window may render at a different pixel size than it reports
     * as its screen size, and Compose lays the rows out in that framebuffer space. Trying
     * several guessed scalings instead (as this used to) made clicks land on rows they were
     * never over - a press on a page tab was read as a press on the module card below it.</p>
     */
    private static double composeX(double x) {
        return x * pixelRatio();
    }

    private static double composeY(double y) {
        return y * pixelRatio();
    }

    /** Framebuffer pixels per cursor pixel. */
    private static double pixelRatio() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return 1d;
        }
        int screenWidth = minecraft.getWindow().getScreenWidth();
        int framebufferWidth = minecraft.getWindow().getWidth();
        return screenWidth > 0 && framebufferWidth > 0
                ? (double) framebufferWidth / screenWidth : 1d;
    }

    /** Whether the press was on the part of the row that switches the module. */
    private static boolean inToggleZone(String row, double x) {
        float[] bounds = ROW_BOUNDS.get(row);
        if (bounds == null) {
            return true;
        }
        double cursor = composeX(x);
        if (cursor < bounds[0] || cursor > bounds[2]) {
            return true;
        }
        double fromRight = bounds[2] - cursor;
        if (fromRight < CHEVRON_FROM_RIGHT) {
            return false;
        }
        return fromRight < MORE_FROM_RIGHT || fromRight > MORE_FROM_RIGHT_END;
    }

    /** Whether the press was on the fold chevron at the right end of the row. */
    private static boolean inChevronZone(String row, double x) {
        float[] bounds = ROW_BOUNDS.get(row);
        if (bounds == null) {
            return false;
        }
        double cursor = composeX(x);
        return cursor <= bounds[2] && cursor >= bounds[0]
                && bounds[2] - cursor < CHEVRON_FROM_RIGHT;
    }

    /** Row under the pointer, or null when the pointer is somewhere else on the page. */
    private static String rowAt(double x, double y) {
        if (Minecraft.getInstance() == null) {
            return null;
        }
        String hit = moduleAt(composeX(x), composeY(y));
        if (DEBUG && hit != null) {
            System.out.println("[OctoClient] row hit -> " + hit);
        }
        return hit;
    }

    private static String moduleAt(double x, double y) {
        for (Map.Entry<String, float[]> entry : ROW_BOUNDS.entrySet()) {
            float[] bounds = entry.getValue();
            if (x >= bounds[0] && x <= bounds[2] && y >= bounds[1] && y <= bounds[3]) {
                return entry.getKey();
            }
        }
        return null;
    }

    /** Dev-only: runs the press/release path at explicit coordinates. */
    public static void devMouse(double x, double y, int button) {
        pressAt(x, y, button);
        onMouseButton(button, InputConstants.RELEASE);
    }

    private static void pressAt(double x, double y, int button) {
        cursorX = x;
        cursorY = y;
        pressX = x;
        pressY = y;
        pressed = true;
        pressedButton = button;
        dragging = false;
        dropRow = null;
        pressedRow = rowAt(x, y);
        System.out.println("[OctoClient] press at " + x + "," + y + " button=" + button
                + " row=" + pressedRow + " rows=" + ROW_BOUNDS.size());
    }

    // ------------------------------------------------------------------ dev aid

    /**
     * Dev-only: plays the menu for a screencast, so the recording shows the row
     * behavior without synthetic mouse input on the desktop: a left click turns a
     * module off and on again, a drag moves a row, a right click opens settings.
     */
    private static void devSequence() {
        if (!DEMO) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Screen screen = minecraft == null ? null : minecraft.gui.screen();
        if (screen == null || !OneConfigUI.isOneConfigScreen(screen) || ROW_BOUNDS.isEmpty()) {
            demoTick = 0;
            demoStage = 0;
            demoAnnounced = false;
            return;
        }
        demoTick++;
        if (!demoAnnounced) {
            demoAnnounced = true;
            System.out.println("[OctoClient] demo: menu open rows=" + ROW_BOUNDS.size());
        }
        if (demoStage == 0 && demoTick > 100) {
            demoStage = 1;
            demoClick(0, InputConstants.MOUSE_BUTTON_LEFT);
        } else if (demoStage == 1 && demoTick > 160) {
            demoStage = 2;
            demoClick(0, InputConstants.MOUSE_BUTTON_LEFT);
        } else if (demoStage == 2 && demoTick > 220) {
            demoStage = 3;
            demoDrag(1, 4);
        } else if (demoStage == 3 && demoTick > 280) {
            demoStage = 4;
            demoClick(1, InputConstants.MOUSE_BUTTON_RIGHT);
        }
    }

    /** Module names of the laid-out rows, top to bottom. */
    private static List<String> rowsByPosition() {
        List<Map.Entry<String, float[]>> rows = new java.util.ArrayList<>(ROW_BOUNDS.entrySet());
        rows.sort((a, b) -> Float.compare(a.getValue()[1], b.getValue()[1]));
        List<String> names = new java.util.ArrayList<>(rows.size());
        for (Map.Entry<String, float[]> row : rows) {
            names.add(row.getKey());
        }
        return names;
    }

    private static void demoClick(int index, int button) {
        List<String> rows = rowsByPosition();
        if (index >= rows.size()) {
            return;
        }
        String name = rows.get(index);
        float[] bounds = ROW_BOUNDS.get(name);
        float x = bounds[0] + (bounds[2] - bounds[0]) * 0.25f;
        float y = (bounds[1] + bounds[3]) / 2f;
        System.out.println("[OctoClient] demo click row=" + name + " button=" + button);
        pressAt(x, y, button);
        onMouseButton(button, InputConstants.RELEASE);
    }

    private static void demoDrag(int from, int to) {
        List<String> rows = rowsByPosition();
        if (from >= rows.size() || to >= rows.size()) {
            return;
        }
        String dragged = rows.get(from);
        String target = rows.get(to);
        float[] start = ROW_BOUNDS.get(dragged);
        float[] end = ROW_BOUNDS.get(target);
        System.out.println("[OctoClient] demo drag " + dragged + " onto " + target);
        pressAt((start[0] + start[2]) / 2f, (start[1] + start[3]) / 2f,
                InputConstants.MOUSE_BUTTON_LEFT);
        float targetX = (end[0] + end[2]) / 2f;
        float targetY = (end[1] + end[3]) / 2f;
        onMouseMove(targetX, targetY);
        onMouseButton(InputConstants.MOUSE_BUTTON_LEFT, InputConstants.RELEASE);
    }

    /** Dev-only: opens one of the sidebar pages so a capture can show it without input. */
    private static void devOpenPage() {
        if (DEV_PAGE == null || DEV_PAGE.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Screen screen = minecraft == null ? null : minecraft.gui.screen();
        if (screen == null || !OneConfigUI.isOneConfigScreen(screen)) {
            return;
        }
        // keepModuleList() reopens the module list for the first ~80 ticks after the
        // menu opens, which used to undo a single page request. Ask again once that
        // retry has given up, so a capture actually lands on the page.
        if (devPageTicks < 0) {
            devPageTicks = 0;
        }
        if (++devPageTicks < 120 || devPageTicks > 600 || devPageTicks % 20 != 0) {
            return;
        }
        devPageOpened = true;
        String pageId = "cosmetics".equalsIgnoreCase(DEV_PAGE)
                ? OctoConfigPage.COSMETICS_PAGE_ID
                : ("styles".equalsIgnoreCase(DEV_PAGE)
                        ? OctoConfigPage.STYLES_PAGE_ID
                        : ("credits".equalsIgnoreCase(DEV_PAGE)
                                ? OctoConfigPage.CREDITS_PAGE_ID
                                : OctoConfigPage.OCTOCLIENT_PAGE_ID));
        OneConfigPage page = OneConfigPages.byId(pageId);
        System.out.println("[OctoClient] dev open page " + pageId + " registered=" + (page != null));
        if (page != null) {
            OneConfigUI.open(page);
        } else {
            OneConfigUI.open(new OneConfigDestination.Page(pageId));
        }
    }

    /** Dev-only: fires one row click through the real handler for a capture check. */
    private static void devAutoClick() {
        if (AUTO_CLICK == null || AUTO_CLICK.isEmpty() || autoClicked) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Screen screen = minecraft == null ? null : minecraft.gui.screen();
        if (screen != null && WAITING_LOGGED.add(screen.getClass().getName())) {
            System.out.println("[OctoClient] screen " + screen.getClass().getName()
                    + " oneConfig=" + OneConfigUI.isOneConfigScreen(screen)
                    + " rows=" + ROW_BOUNDS.size());
        }
        if (screen == null || !OneConfigUI.isOneConfigScreen(screen) || ROW_BOUNDS.isEmpty()) {
            return;
        }
        Map.Entry<String, float[]> first = ROW_BOUNDS.entrySet().stream()
                .min((a, b) -> Float.compare(a.getValue()[1], b.getValue()[1]))
                .orElse(null);
        if (first == null) {
            return;
        }
        autoClicked = true;
        float[] bounds = first.getValue();
        System.out.println("[OctoClient] auto row click " + AUTO_CLICK + " on " + first.getKey()
                + " bounds=" + bounds[0] + "," + bounds[1] + "," + bounds[2] + "," + bounds[3]);
        String mode = AUTO_CLICK.toLowerCase(java.util.Locale.ROOT);
        int button = mode.startsWith("right")
                ? InputConstants.MOUSE_BUTTON_RIGHT : InputConstants.MOUSE_BUTTON_LEFT;
        float centerX = bounds[0] + (bounds[2] - bounds[0]) * 0.25f;
        // Dev-only: -PautoRowClick=switch clicks OneConfig's switch at the row's right end.
        if (mode.startsWith("switch")) {
            centerX = bounds[2] - 50f;
        }
        float centerY = (bounds[1] + bounds[3]) / 2f;
        pressAt(centerX, centerY, button);
        onMouseButton(button, InputConstants.RELEASE);
        if ("both".equalsIgnoreCase(AUTO_CLICK)) {
            pressAt(centerX, centerY, InputConstants.MOUSE_BUTTON_RIGHT);
            onMouseButton(InputConstants.MOUSE_BUTTON_RIGHT, InputConstants.RELEASE);
        }
        // Dev-only: a second right click proves that the settings fold again.
        if ("right2".equalsIgnoreCase(AUTO_CLICK)) {
            pressAt(centerX, centerY, InputConstants.MOUSE_BUTTON_RIGHT);
            onMouseButton(InputConstants.MOUSE_BUTTON_RIGHT, InputConstants.RELEASE);
        }
    }
}
