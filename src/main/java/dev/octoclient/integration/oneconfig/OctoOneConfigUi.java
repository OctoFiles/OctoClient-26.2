package dev.octoclient.integration.oneconfig;

import androidx.compose.foundation.layout.BoxKt;
import androidx.compose.foundation.layout.BoxScope;
import androidx.compose.runtime.Composer;
import androidx.compose.ui.Alignment;
import androidx.compose.ui.Modifier;
import androidx.compose.ui.graphics.painter.Painter;
import androidx.compose.ui.layout.LayoutCoordinates;
import androidx.compose.ui.layout.OnGloballyPositionedModifierKt;
import dev.octoclient.config.ConfigManager;
import dev.octoclient.menu.OctoMenuScreen;
import dev.octoclient.menu.OctoMenuState;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.DoubleBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function2;
import kotlin.jvm.functions.Function3;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import org.lwjgl.BufferUtils;
import org.polyfrost.oneconfig.api.config.v1.Property;
import org.polyfrost.oneconfig.api.config.v1.Tree;
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI;
import org.polyfrost.oneconfig.api.ui.v1.TreeHeaderDecorator;
import org.polyfrost.oneconfig.api.ui.v1.TreeHeaderDecorators;
import org.polyfrost.oneconfig.api.ui.v1.components.ControlStyle;
import org.polyfrost.oneconfig.api.ui.v1.components.MenuAction;
import org.polyfrost.oneconfig.api.ui.v1.components.MenuItemSize;
import org.polyfrost.oneconfig.api.ui.v1.components.OptionMenuContributors;
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigDestination;
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage;
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPages;
import org.polyfrost.oneconfig.api.ui.v1.page.PageText;
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigDestination.ModConfig;
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigDestination.Page;

public final class OctoOneConfigUi {
   static final String MODULE_METADATA = "octoclient.module";
   private static final long FAVORITE_YELLOW = -45079976738816L;
   private static final Map<String, float[]> ROW_BOUNDS = new ConcurrentHashMap<>();
   private static final Map<String, LayoutCoordinates> ROW_NODES = new ConcurrentHashMap<>();
   private static final DoubleBuffer CURSOR_X = BufferUtils.createDoubleBuffer(1);
   private static final DoubleBuffer CURSOR_Y = BufferUtils.createDoubleBuffer(1);
   private static final boolean DEBUG = Boolean.getBoolean("octoclient.debugMenu");
   private static final double DRAG_THRESHOLD = 6.0;
   private static final double CHEVRON_FROM_RIGHT = 26.0;
   private static final double MORE_FROM_RIGHT = 100.0;
   private static final double MORE_FROM_RIGHT_END = 150.0;
   private static final String AUTO_CLICK = System.getProperty("octoclient.autoRowClick");
   private static final boolean DEMO = Boolean.getBoolean("octoclient.demoSequence");
   private static final String DEV_PAGE = System.getProperty("octoclient.openPage");
   private static final String DEV_SHEET = System.getProperty("octoclient.sheetModule");
   private static boolean devSheetOpened;
   private static int devSheetTicks;
   private static boolean devPageOpened;
   private static int devPageTicks = -1;
   private static int demoTick;
   private static int demoStage;
   private static boolean demoAnnounced;
   private static int menuRetryTicks = -1;
   private static boolean modsTabHidden;
   private static final Set<String> HIDDEN_SIDEBAR_TITLES = Set.of("Mods", "Profiles", "Keybinds", "Themes", "Preferences", "OctoClient", "Credits");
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
   private static final Set<String> SEEN_TREES = ConcurrentHashMap.newKeySet();
   private static final Set<String> WAITING_LOGGED = ConcurrentHashMap.newKeySet();
   private static volatile String openModule;
   private static boolean openFailureLogged;
   private static volatile Object lastPageDestination;
   private static String pendingFold;
   private static int pendingFoldTicks = -1;
   private static Method favoriteIcon;
   private static boolean starFailureLogged;

   private OctoOneConfigUi() {
   }

   public static synchronized void install() {
      if (!installed) {
         installed = true;
         OptionMenuContributors.register(property -> settingsMenu(property));
         TreeHeaderDecorators.register(new OctoOneConfigUi.ModuleHeaderDecorator());
         ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
            rememberPage();
            devOpenPage();
            devAutoClick();
            devSequence();
            devOpenSheet();
            if (!Boolean.getBoolean("octoclient.noSidebarPages")) {
               hideModsTab(client.gui.screen());
            }

            if (client.gui.screen() == null || !OneConfigUI.isOneConfigScreen(client.gui.screen())) {
               ModulesMenuState.INSTANCE.clear();
            }

            keepModuleList();
            settleFoldedCard();
            pruneDetachedRows();
            applyPendingOpen();
            OctoOneConfig.applyPendingRebuild();
         });
         System.out.println("[OctoClient] module row input active");
      }
   }

   private static List<MenuAction> settingsMenu(Property<?> property) {
      return settingsMenuForName((String)property.getMetadata("octoclient.module"));
   }

   private static List<MenuAction> settingsMenuForName(String moduleName) {
      if (moduleName == null) {
         return Collections.emptyList();
      } else {
         Module module = ModuleManager.get().byName(moduleName).orElse(null);
         boolean favorite = module != null && module.isFavorited();
         return Collections.singletonList(favoriteAction(moduleName, favorite));
      }
   }

   private static MenuAction favoriteAction(String moduleName, boolean favorite) {
      Function0<Unit> click = () -> toggleFavorite(moduleName);
      String label = favorite ? "Remove favorite" : "Add favorite";
      String detail = "Mark this module with a yellow star";

      try {
         Constructor<MenuAction> constructor = MenuAction.class
            .getDeclaredConstructor(
               PageText.class,
               Function0.class,
               String.class,
               Painter.class,
               String.class,
               ControlStyle.class,
               boolean.class,
               String.class,
               Boolean.class,
               String.class,
               String.class,
               MenuItemSize.class,
               Function2.class,
               List.class,
               boolean.class,
               boolean.class,
               long.class
            );
         constructor.setAccessible(true);
         return constructor.newInstance(
            PageText.literal(label),
            click,
            "star",
            null,
            detail,
            ControlStyle.Ghost,
            true,
            null,
            null,
            null,
            null,
            MenuItemSize.Compact,
            null,
            Collections.emptyList(),
            true,
            true,
            -45079976738816L
         );
      } catch (Throwable var6) {
         return new MenuAction(label, "star", detail, false, true, click);
      }
   }

   public static void openCategorySettings(String categoryTitle) {
      openClientMenu(true);
   }

   private static void openClientMenu(boolean settings) {
      try {
         if (settings) {
            OctoMenuState.openSettings();
         } else {
            OctoMenuState.openMods();
         }

         showClientMenu();
      } catch (Throwable var2) {
         System.err.println("[OctoClient] could not open the client menu: " + var2);
      }
   }

   private static void showClientMenu() {
      Minecraft client = Minecraft.getInstance();
      if (client != null) {
         Screen current = client.gui.screen();
         if (!(current instanceof OctoMenuScreen)) {
            client.setScreenAndShow(new OctoMenuScreen(current));
         }
      }
   }

   private static Unit openSettings(String moduleName) {
      openModuleSettings(moduleName);
      return Unit.INSTANCE;
   }

   public static void openModuleSettings(String moduleName) {
      Minecraft client = Minecraft.getInstance();
      if (client != null) {
         try {
            showClientMenu();
            OctoMenuState.openModuleSettings(moduleName);
         } catch (Throwable var3) {
            System.err.println("[OctoClient] could not open a module's settings: " + var3);
         }
      }
   }

   public static void openModuleSettings(Module module) {
      Minecraft client = Minecraft.getInstance();
      if (client != null && module != null) {
         try {
            showClientMenu();
            OctoMenuState.openModuleSettings(module);
         } catch (Throwable var3) {
            System.err.println("[OctoClient] could not open a module's settings: " + var3);
         }
      }
   }

   private static void applyPendingOpen() {
      String moduleName = openModule;
      if (moduleName != null && moduleListShowing()) {
         openModule = null;
         unfoldCard(moduleName);
      }
   }

   private static void unfoldCard(String moduleName) {
      float[] bounds = ROW_BOUNDS.get(moduleName);
      Minecraft minecraft = Minecraft.getInstance();
      Screen screen = minecraft == null ? null : minecraft.gui.screen();
      if (bounds != null && screen != null) {
         double x = bounds[0] + (bounds[2] - bounds[0]) * 0.3;
         double y = (bounds[1] + bounds[3]) / 2.0;

         try {
            Object offset = null;
            Method pinPointer = null;

            try {
               Class<?> offsetClass = Class.forName("androidx.compose.ui.geometry.Offset");
               offset = offsetClass.getMethod("box-impl", long.class).invoke(null, packOffset((float)x, (float)y));
               pinPointer = screen.getClass().getMethod("setTestPointer-_kEHs6E", offsetClass);
               pinPointer.invoke(screen, offset);
            } catch (Throwable var11) {
               pinPointer = null;
            }

            MouseButtonEvent click = new MouseButtonEvent(x, y, new MouseButtonInfo(0, 0));
            screen.mouseClicked(click, false);
            screen.mouseReleased(click);
            if (pinPointer != null) {
               pinPointer.invoke(screen, null);
            }

            System.out.println("[OctoClient] module settings toggled in the menu: " + moduleName);
         } catch (Throwable var12) {
            if (openFailureLogged) {
               return;
            }

            openFailureLogged = true;
            System.err.println("[OctoClient] could not open a module's settings: " + var12);
         }
      }
   }

   private static Unit toggleFavorite(String moduleName) {
      ModuleManager.get().byName(moduleName).ifPresent(module -> {
         module.setFavorited(!module.isFavorited());
         ConfigManager.save();
         OctoOneConfig.requestRebuild();
         System.out.println("[OctoClient] favorite " + moduleName + "=" + module.isFavorited());
      });
      return Unit.INSTANCE;
   }

   private static void rememberPage() {
      try {
         if (OneConfigUI.getCurrentPageArgument() instanceof OneConfigDestination destination && !(destination instanceof ModConfig)) {
            lastPageDestination = destination;
         }
      } catch (Throwable var2) {
      }
   }

   public static void requestModuleList() {
      menuRetryTicks = -1;
      openClientMenu(false);
   }

   private static void openModulesPage() {
      openClientMenu(false);
   }

   private static OneConfigPage gridPage() {
      try {
         OneConfigPage builtinSlot = OneConfigPages.byId("oneconfig:octoclient_menu");
         if (builtinSlot instanceof ModulesOneConfigPage) {
            return builtinSlot;
         }

         OneConfigPage ownPage = OneConfigPages.byId("octoclient:modules");
         if (ownPage instanceof ModulesOneConfigPage) {
            return ownPage;
         }
      } catch (Throwable var2) {
      }

      return null;
   }

   public static void openModConfig() {
      openClientMenu(true);
   }

   private static boolean moduleListShowing() {
      Minecraft minecraft = Minecraft.getInstance();
      Screen screen = minecraft == null ? null : minecraft.gui.screen();
      if (screen != null && OneConfigUI.isOneConfigScreen(screen)) {
         pruneDetachedRows();
         return !ROW_BOUNDS.isEmpty();
      } else {
         return false;
      }
   }

   private static boolean onConfigPage() {
      return OneConfigUI.getCurrentPageArgument() instanceof ModConfig config && octoConfig(config.getTarget().getModId());
   }

   private static boolean octoConfig(String modId) {
      return "octoclient".equals(modId);
   }

   private static void hideModsTab(Screen screen) {
      if (!modsTabHidden && screen != null && OneConfigUI.isOneConfigScreen(screen)) {
         modsTabHidden = true;

         try {
            for (OneConfigPage page : new ArrayList(OneConfigPages.all())) {
               PageText title = page.getTitle();
               if (title != null && HIDDEN_SIDEBAR_TITLES.contains(title.getFallback())) {
                  OneConfigPages.unregister(page.getId());
                  System.out.println("[OctoClient] hid OneConfig's Mods tab: " + page.getId());
               }
            }
         } catch (Throwable var4) {
            System.err.println("[OctoClient] could not hide OneConfig's Mods tab: " + var4);
         }
      }
   }

   private static void keepModuleList() {
      if (menuRetryTicks > 0) {
         Minecraft minecraft = Minecraft.getInstance();
         Screen screen = minecraft == null ? null : minecraft.gui.screen();
         if (screen instanceof OctoMenuScreen) {
            menuRetryTicks = -1;
         } else if (screen != null && OneConfigUI.isOneConfigScreen(screen)) {
            boolean onModuleList = onConfigPage() || ModulesMenuState.INSTANCE.getVisible() || !ROW_BOUNDS.isEmpty();
            if (onModuleList) {
               menuRetryTicks = -1;
            } else {
               if (menuRetryTicks-- % 20 == 0) {
                  openModulesPage();
               }
            }
         }
      }
   }

   private static void toggle(String moduleName) {
      ModuleManager.get().byName(moduleName).ifPresent(module -> {
         module.setEnabled(!module.isEnabled());
         OctoOneConfig.setModuleCollapsed(moduleName, true);
         ConfigManager.save();
         OctoConfigTheme.refresh();
         pendingFold = moduleName;
         pendingFoldTicks = 2;
         System.out.println("[OctoClient] module row click " + moduleName + "=" + module.isEnabled());
      });
   }

   private static void settleFoldedCard() {
      String moduleName = pendingFold;
      if (moduleName != null && pendingFoldTicks >= 0 && --pendingFoldTicks < 0) {
         pendingFold = null;
         if (!OctoOneConfig.isModuleCollapsed(moduleName)) {
            OctoOneConfig.setModuleCollapsed(moduleName, true);
            OctoOneConfig.rebuild();
            System.out.println("[OctoClient] folded the clicked card again: " + moduleName);
         }
      }
   }

   private static void drawFavoriteStar(BoxScope scope, Composer composer) {
      try {
         if (favoriteIcon == null) {
            favoriteIcon = Class.forName("org.polyfrost.oneconfig.api.ui.v1.components.IconKt")
               .getMethod("Icon-iJQMabo", String.class, long.class, Modifier.class, Composer.class, int.class);
         }

         Modifier modifier = scope.align(Modifier.Companion, Alignment.Companion.getTopEnd());
         favoriteIcon.invoke(null, "star-filled", -45079976738816L, modifier, composer, 0);
      } catch (Throwable var3) {
         if (starFailureLogged) {
            return;
         }

         starFailureLogged = true;
         System.err.println("[OctoClient] could not draw the favorite star: " + var3);
      }
   }

   public static boolean onMouseButton(int button, int action) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft == null) {
         return false;
      } else {
         Screen screen = minecraft.gui.screen();
         boolean inMenu = screen != null && OneConfigUI.isOneConfigScreen(screen);
         if (action == 1) {
            if (!inMenu) {
               return false;
            } else {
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
                  System.out
                     .println("[OctoClient] press button=" + button + " at " + cursorX + "," + cursorY + " row=" + pressedRow + " rows=" + ROW_BOUNDS.size());
               }

               return pressedRow != null;
            }
         } else if (action == 0 && pressed) {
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
            } else if (moved && target != null && !target.equals(row)) {
               MenuOrder.move(row, target);
               OctoOneConfig.rebuild();
               System.out.println("[OctoClient] moved " + row + " onto " + target);
               return true;
            } else if (usedButton == 1) {
               openSettings(row);
               return true;
            } else if (usedButton != 0) {
               return true;
            } else if (inChevronZone(row, pressX)) {
               OctoOneConfig.setModuleCollapsed(row, !OctoOneConfig.isModuleCollapsed(row));
               OctoOneConfig.rebuild();
               return true;
            } else {
               toggle(row);
               return true;
            }
         } else {
            return false;
         }
      }
   }

   public static void onMouseMove(double x, double y) {
      cursorX = x;
      cursorY = y;
      if (pressed && pressedButton == 0 && pressedRow != null) {
         if (!dragging) {
            double dx = cursorX - pressX;
            double dy = cursorY - pressY;
            if (dx * dx + dy * dy < 36.0) {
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
   }

   private static void refreshCursor() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null) {
         long window = minecraft.getWindow().handle();
         CURSOR_X.clear();
         CURSOR_Y.clear();
         cursorX = minecraft.mouseHandler.xpos();
         cursorY = minecraft.mouseHandler.ypos();
      }
   }

   private static void recordBounds(String moduleName, LayoutCoordinates coordinates) {
      float[] bounds = boundsOf(coordinates);
      if (bounds == null) {
         ROW_BOUNDS.remove(moduleName);
         ROW_NODES.remove(moduleName);
      } else {
         ROW_BOUNDS.put(moduleName, bounds);
         ROW_NODES.put(moduleName, coordinates);
      }
   }

   private static void pruneDetachedRows() {
      Iterator<Entry<String, LayoutCoordinates>> iterator = ROW_NODES.entrySet().iterator();
      int dropped = 0;

      while (iterator.hasNext()) {
         Entry<String, LayoutCoordinates> entry = iterator.next();

         boolean attached;
         try {
            attached = entry.getValue().isAttached();
         } catch (Throwable var5) {
            attached = false;
         }

         if (!attached) {
            ROW_BOUNDS.remove(entry.getKey());
            iterator.remove();
            dropped++;
         }
      }

      if (DEBUG && dropped > 0) {
         System.out.println("[OctoClient] dropped " + dropped + " module rows that left the menu page, left=" + ROW_BOUNDS.size());
      }
   }

   private static float[] boundsOf(LayoutCoordinates coordinates) {
      try {
         if (localToWindow == null) {
            localToWindow = LayoutCoordinates.class.getMethod("localToWindow-MK-Hz9U", long.class);
            sizeOf = LayoutCoordinates.class.getMethod("getSize-YbymL2g");
         }

         long position = (Long)localToWindow.invoke(coordinates, packOffset(0.0F, 0.0F));
         long size = (Long)sizeOf.invoke(coordinates);
         float x = Float.intBitsToFloat((int)(position >> 32));
         float y = Float.intBitsToFloat((int)position);
         float width = (int)(size >> 32);
         float height = (int)size;
         return new float[]{x, y, x + width, y + height};
      } catch (Throwable var9) {
         if (!boundsFailureLogged) {
            boundsFailureLogged = true;
            System.err.println("[OctoClient] could not read OneConfig row bounds: " + var9);
         }

         return null;
      }
   }

   private static long packOffset(float x, float y) {
      return (long)Float.floatToRawIntBits(x) << 32 | Float.floatToRawIntBits(y) & 4294967295L;
   }

   private static double composeX(double x) {
      return x * pixelRatio();
   }

   private static double composeY(double y) {
      return y * pixelRatio();
   }

   private static double pixelRatio() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft == null) {
         return 1.0;
      } else {
         int screenWidth = minecraft.getWindow().getScreenWidth();
         int framebufferWidth = minecraft.getWindow().getWidth();
         return screenWidth > 0 && framebufferWidth > 0 ? (double)framebufferWidth / screenWidth : 1.0;
      }
   }

   private static boolean inToggleZone(String row, double x) {
      float[] bounds = ROW_BOUNDS.get(row);
      if (bounds == null) {
         return true;
      } else {
         double cursor = composeX(x);
         if (!(cursor < bounds[0]) && !(cursor > bounds[2])) {
            double fromRight = bounds[2] - cursor;
            return fromRight < 26.0 ? false : fromRight < 100.0 || fromRight > 150.0;
         } else {
            return true;
         }
      }
   }

   private static boolean inChevronZone(String row, double x) {
      float[] bounds = ROW_BOUNDS.get(row);
      if (bounds == null) {
         return false;
      } else {
         double cursor = composeX(x);
         return cursor <= bounds[2] && cursor >= bounds[0] && bounds[2] - cursor < 26.0;
      }
   }

   private static String rowAt(double x, double y) {
      if (Minecraft.getInstance() == null) {
         return null;
      } else {
         String hit = moduleAt(composeX(x), composeY(y));
         if (DEBUG && hit != null) {
            System.out.println("[OctoClient] row hit -> " + hit);
         }

         return hit;
      }
   }

   private static String moduleAt(double x, double y) {
      for (Entry<String, float[]> entry : ROW_BOUNDS.entrySet()) {
         float[] bounds = entry.getValue();
         if (x >= bounds[0] && x <= bounds[2] && y >= bounds[1] && y <= bounds[3]) {
            return entry.getKey();
         }
      }

      return null;
   }

   public static void devMouse(double x, double y, int button) {
      pressAt(x, y, button);
      onMouseButton(button, 0);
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
      System.out.println("[OctoClient] press at " + x + "," + y + " button=" + button + " row=" + pressedRow + " rows=" + ROW_BOUNDS.size());
   }

   private static void devSequence() {
      if (DEMO) {
         Minecraft minecraft = Minecraft.getInstance();
         Screen screen = minecraft == null ? null : minecraft.gui.screen();
         if (screen != null && OneConfigUI.isOneConfigScreen(screen) && !ROW_BOUNDS.isEmpty()) {
            demoTick++;
            if (!demoAnnounced) {
               demoAnnounced = true;
               System.out.println("[OctoClient] demo: menu open rows=" + ROW_BOUNDS.size());
            }

            if (demoStage == 0 && demoTick > 100) {
               demoStage = 1;
               demoClick(0, 0);
            } else if (demoStage == 1 && demoTick > 160) {
               demoStage = 2;
               demoClick(0, 0);
            } else if (demoStage == 2 && demoTick > 220) {
               demoStage = 3;
               demoDrag(1, 4);
            } else if (demoStage == 3 && demoTick > 280) {
               demoStage = 4;
               demoClick(1, 1);
            }
         } else {
            demoTick = 0;
            demoStage = 0;
            demoAnnounced = false;
         }
      }
   }

   private static List<String> rowsByPosition() {
      List<Entry<String, float[]>> rows = new ArrayList<>(ROW_BOUNDS.entrySet());
      rows.sort((a, b) -> Float.compare(a.getValue()[1], b.getValue()[1]));
      List<String> names = new ArrayList<>(rows.size());

      for (Entry<String, float[]> row : rows) {
         names.add(row.getKey());
      }

      return names;
   }

   private static void demoClick(int index, int button) {
      List<String> rows = rowsByPosition();
      if (index < rows.size()) {
         String name = rows.get(index);
         float[] bounds = ROW_BOUNDS.get(name);
         float x = bounds[0] + (bounds[2] - bounds[0]) * 0.25F;
         float y = (bounds[1] + bounds[3]) / 2.0F;
         System.out.println("[OctoClient] demo click row=" + name + " button=" + button);
         pressAt(x, y, button);
         onMouseButton(button, 0);
      }
   }

   private static void demoDrag(int from, int to) {
      List<String> rows = rowsByPosition();
      if (from < rows.size() && to < rows.size()) {
         String dragged = rows.get(from);
         String target = rows.get(to);
         float[] start = ROW_BOUNDS.get(dragged);
         float[] end = ROW_BOUNDS.get(target);
         System.out.println("[OctoClient] demo drag " + dragged + " onto " + target);
         pressAt((start[0] + start[2]) / 2.0F, (start[1] + start[3]) / 2.0F, 0);
         float targetX = (end[0] + end[2]) / 2.0F;
         float targetY = (end[1] + end[3]) / 2.0F;
         onMouseMove(targetX, targetY);
         onMouseButton(0, 0);
      }
   }

   private static void devOpenPage() {
      if (DEV_PAGE != null && !DEV_PAGE.isEmpty()) {
         Minecraft minecraft = Minecraft.getInstance();
         Screen screen = minecraft == null ? null : minecraft.gui.screen();
         if (screen != null && OneConfigUI.isOneConfigScreen(screen)) {
            if (devPageTicks < 0) {
               devPageTicks = 0;
            }

            if (++devPageTicks >= 120 && devPageTicks <= 600 && devPageTicks % 20 == 0) {
               devPageOpened = true;
               String pageId = DEV_PAGE.toLowerCase(Locale.ROOT).startsWith("tab:")
                  ? "octoclient:tab_" + DEV_PAGE.substring(4).trim().toLowerCase(Locale.ROOT)
                  : (
                     "home".equalsIgnoreCase(DEV_PAGE)
                        ? "octoclient:home"
                        : (
                           "cosmetics".equalsIgnoreCase(DEV_PAGE)
                              ? "octoclient:cosmetics"
                              : (
                                 "styles".equalsIgnoreCase(DEV_PAGE)
                                    ? "octoclient:styles"
                                    : ("credits".equalsIgnoreCase(DEV_PAGE) ? "octoclient:credits" : "oneconfig:octoclient_menu")
                              )
                        )
                  );
               OneConfigPage page = OneConfigPages.byId(pageId);
               System.out.println("[OctoClient] dev open page " + pageId + " registered=" + (page != null));
               if (page != null) {
                  OneConfigUI.open(page);
               } else {
                  OneConfigUI.open(new Page(pageId));
               }
            }
         }
      }
   }

   private static void devOpenSheet() {
      if (DEV_SHEET != null && !DEV_SHEET.isEmpty() && !devSheetOpened) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.gui.screen() instanceof OctoMenuScreen) {
            if (++devSheetTicks >= 5) {
               devSheetOpened = true;
               OctoMenuState.openModuleSettings(DEV_SHEET);
               System.out.println("[OctoClient] dev opened the settings sheet of " + DEV_SHEET);
            }
         }
      }
   }

   private static void devAutoClick() {
      if (AUTO_CLICK != null && !AUTO_CLICK.isEmpty() && !autoClicked) {
         Minecraft minecraft = Minecraft.getInstance();
         Screen screen = minecraft == null ? null : minecraft.gui.screen();
         if (screen != null && WAITING_LOGGED.add(screen.getClass().getName())) {
            System.out
               .println(
                  "[OctoClient] screen " + screen.getClass().getName() + " oneConfig=" + OneConfigUI.isOneConfigScreen(screen) + " rows=" + ROW_BOUNDS.size()
               );
         }

         if (screen != null && OneConfigUI.isOneConfigScreen(screen) && !ROW_BOUNDS.isEmpty()) {
            Entry<String, float[]> first = ROW_BOUNDS.entrySet().stream().min((a, b) -> Float.compare(a.getValue()[1], b.getValue()[1])).orElse(null);
            if (first != null) {
               autoClicked = true;
               float[] bounds = first.getValue();
               System.out
                  .println(
                     "[OctoClient] auto row click "
                        + AUTO_CLICK
                        + " on "
                        + first.getKey()
                        + " bounds="
                        + bounds[0]
                        + ","
                        + bounds[1]
                        + ","
                        + bounds[2]
                        + ","
                        + bounds[3]
                  );
               String mode = AUTO_CLICK.toLowerCase(Locale.ROOT);
               int button = mode.startsWith("right") ? 1 : 0;
               float centerX = bounds[0] + (bounds[2] - bounds[0]) * 0.25F;
               if (mode.startsWith("switch")) {
                  centerX = bounds[2] - 50.0F;
               }

               float centerY = (bounds[1] + bounds[3]) / 2.0F;
               pressAt(centerX, centerY, button);
               onMouseButton(button, 0);
               if ("both".equalsIgnoreCase(AUTO_CLICK)) {
                  pressAt(centerX, centerY, 1);
                  onMouseButton(1, 0);
               }

               if ("right2".equalsIgnoreCase(AUTO_CLICK)) {
                  pressAt(centerX, centerY, 1);
                  onMouseButton(1, 0);
               }
            }
         }
      }
   }

   private static final class ModuleHeaderDecorator extends TreeHeaderDecorator {
      public void Decorate(Tree tree, Function2<? super Composer, ? super Integer, Unit> content, Composer composer, int changed) {
         String title = tree.getTitle() == null ? null : String.valueOf(tree.getTitle());
         String moduleName = (String)tree.getMetadata("octoclient.module");
         if (moduleName == null && title != null && ModuleManager.get().byName(title).isPresent()) {
            moduleName = title;
         }

         if (OctoOneConfigUi.DEBUG && OctoOneConfigUi.SEEN_TREES.add(String.valueOf(title))) {
            System.out.println("[OctoClient] decorate title=" + title + " module=" + moduleName);
         }

         if (moduleName == null) {
            content.invoke(composer, changed);
         } else {
            String rowName = moduleName;
            boolean favorite = ModuleManager.get().byName(moduleName).<Boolean>map(Module::isFavorited).orElse(false);
            Function3<BoxScope, Composer, Integer, Unit> decorated = (scope, childComposer, flags) -> {
               content.invoke(childComposer, changed);
               if (favorite) {
                  OctoOneConfigUi.drawFavoriteStar(scope, childComposer);
               }

               return Unit.INSTANCE;
            };
            Modifier modifier = OnGloballyPositionedModifierKt.onGloballyPositioned(Modifier.Companion, coordinates -> {
               OctoOneConfigUi.recordBounds(rowName, coordinates);
               return Unit.INSTANCE;
            });
            BoxKt.Box(modifier, Alignment.Companion.getCenter(), false, decorated, composer, changed, 0);
         }
      }
   }
}
