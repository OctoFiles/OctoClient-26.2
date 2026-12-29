package dev.octoclient;

import dev.octoclient.util.KeyState;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.octoclient.config.ConfigManager;
import dev.octoclient.config.LauncherCosmeticSync;
import dev.octoclient.integration.oneconfig.HomeStats;
import dev.octoclient.integration.oneconfig.MenuTab;
import dev.octoclient.integration.oneconfig.OctoHudBridge;
import dev.octoclient.integration.oneconfig.OctoHudEditor;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.octoclient.integration.oneconfig.OctoOneConfigUi;
import dev.octoclient.heriumui.CorzMenuScreen;
import dev.octoclient.heriumui.HeriumPanelScreen;
import dev.octoclient.heriumui.RShiftSetupScreen;
import dev.octoclient.menu.OctoMenuScreen;
import dev.octoclient.menu.OctoMenuState;
import dev.octoclient.menu.PurxiyBridge;
import dev.octoclient.menu.PurxiyMenuScreen;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.hud.HudDrawContext;
import dev.octoclient.module.hud.HudModule;
import dev.octoclient.module.hud.PerformanceOverlay;
import dev.octoclient.module.integration.MeteorLifecycle;
import dev.octoclient.module.port.PurxiyModules;
import dev.octoclient.module.render.CustomHitboxes;
import dev.octoclient.module.render.MotionBlur;
import dev.octoclient.module.secret.SecretTabUnlock;
import dev.octoclient.module.settings.ClientSettings;
import dev.octoclient.module.utility.AutoGG;
import dev.octoclient.module.utility.ChatSuffix;
import dev.octoclient.module.utility.FreeLook;
import dev.octoclient.module.utility.Panic;
import dev.octoclient.module.utility.StreamerMode;
import dev.octoclient.network.CapeSyncClient;
import dev.octoclient.network.CosmeticSyncClient;
import dev.octoclient.network.LauncherBridge;
import dev.octoclient.network.MobileCompanionServer;
import dev.octoclient.network.PingFeature;
import dev.octoclient.perf.FrametimeRecorder;
import dev.octoclient.perf.MenuPerformance;
import dev.octoclient.perf.PerfCommands;
import dev.octoclient.render.AnimatedCapeTextures;
import dev.octoclient.render.CatalogAnimatedTextures;
import dev.octoclient.render.CosmeticLayers;
import dev.octoclient.util.ClickCounter;
import dev.octoclient.util.FpsCounter;
import dev.octoclient.util.TargetTracker;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import kotlin.jvm.functions.Function1;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI;
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPages;

public class OctoClient implements ClientModInitializer {
   public static final String MOD_ID = "octoclient";
   public static final Category KEYS = Category.register(Identifier.fromNamespaceAndPath("octoclient", "main"));
   public static final String VERSION = "1.0.27";
   private KeyMapping cosmeticsKey;
   private KeyMapping hudEditorKey;
   private KeyMapping freeLookResetKey;
   private KeyMapping panicKey;
   private KeyMapping fullbrightKey;
   private KeyMapping rshiftMenuKey;
   private boolean rshiftMenuKeyDown;
   private static final boolean COSMETICS_AT_TITLE = Boolean.getBoolean("octoclient.cosmeticsAtTitle");
   private static final boolean RIGHT_SHIFT_AT_TITLE = Boolean.getBoolean("octoclient.rightShiftAtTitle");
   private static final boolean MODS_AT_TITLE = Boolean.getBoolean("octoclient.modsAtTitle");
   private static final boolean HUD_EDITOR_AT_WORLD = Boolean.getBoolean("octoclient.hudEditorAtWorld");
   private static final boolean EDIT_HUD_AT_WORLD = Boolean.getBoolean("octoclient.editHudAtWorld");
   private static final boolean ONE_CONFIG_AT_WORLD = Boolean.getBoolean("octoclient.oneConfigAtWorld");
   private static final int HUD_BLINK_TICKS = Integer.getInteger("octoclient.hudBlinkTicks", 0);
   private static final int MENU_TOGGLE_TICKS = Integer.getInteger("octoclient.menuToggleTicks", 0);
   private static final boolean RSHIFT_AT_WORLD = Boolean.getBoolean("octoclient.rshiftAtWorld");
   private static boolean openSecretPending;
   private static String startupMenuStyle;
   private static boolean setupChecked;
   private static final boolean PING_TEST = Boolean.getBoolean("octoclient.pingTest");
   private static final String PERF_RUN = System.getProperty("octoclient.perfRun");
   private static final String[] PERF_RUNS = PERF_RUN != null && !PERF_RUN.isBlank() ? PERF_RUN.split(";") : new String[0];
   private static final boolean DUMP_KEYBINDS = Boolean.getBoolean("octoclient.dumpKeybinds");
   private static final boolean PERF_LOG = Boolean.getBoolean("octoclient.perfLog");
   private static final String DEV_CLICK = System.getProperty("octoclient.devClick");
   private static final String[] DEV_CLICKS = DEV_CLICK != null && !DEV_CLICK.isBlank() ? DEV_CLICK.split(";") : new String[0];
   private int devClickIndex;
   private boolean autoDashboardShown;
   private int dashboardAtTitleTicks;
   private boolean hudEditorDevShown;
   private int hudEditorDevTicks;
   private boolean editHudDevShown;
   private int editHudDevTicks;
   private boolean oneConfigDevShown;
   private int oneConfigDevTicks;
   private boolean devClickDone;
   private int menuToggleTick;
   private boolean keybindDumpDone;
   private int keybindDumpTicks;
   private int devClickTicks;
   private int perfLogTicks;
   private int hudSyncTicks;
   private int pingTestTicks;
   private boolean pingTestDone;
   private int perfRunTicks;
   private boolean perfRunDone;
   private int perfRunIndex;
   private int perfGapTicks;
   private boolean perfSeriesDone;
   private final HudDrawContext hudContext = new HudDrawContext();
   private static boolean keybindTakenOver;
   private static int keybindReassertTicks;
   private static final boolean HUD_TIMING = Boolean.getBoolean("octoclient.perfLog");
   private static final Map<String, long[]> HUD_TIMING_ACC = new HashMap<>();
   private static long hudTimingStart;
   private static int hudTimingFrames;

   /**
    * Some bundled/other mods leave non-daemon worker threads alive after Minecraft's main thread
    * returns. The JVM then hangs in DestroyJavaVM and the client shutdown watchdog writes a bogus
    * crash report ("Client shutdown from post-main"). This daemon guard waits for the main thread
    * to finish and gives shutdown hooks a short grace period before forcing a clean exit.
    */
   private static void installShutdownGuard() {
      Thread main = Thread.currentThread();
      Thread guard = new Thread(() -> {
         try {
            main.join();
            Thread.sleep(6000L);
         } catch (InterruptedException ignored) {
            return;
         }

         Runtime.getRuntime().halt(0);
      }, "OctoClient Shutdown Guard");
      guard.setDaemon(true);
      guard.start();
   }

   public void onInitializeClient() {
      installShutdownGuard();
      ModuleManager.get();
      boolean freshInstall = !java.nio.file.Files.exists(ConfigManager.MAIN_CONFIG);
      PurxiyModules.install(ModuleManager.get());
      if (ModuleManager.get().byName("Custom Hitboxes").isEmpty()) {
         ModuleManager.get().register(new CustomHitboxes());
      }
      if (ModuleManager.get().byName("Totem Pop Charm").isEmpty()) {
         ModuleManager.get().register(new dev.octoclient.module.render.TotemPopCharm());
      }
      if (ModuleManager.get().byName("Totem Tweaks").isEmpty()) {
         ModuleManager.get().register(new dev.octoclient.module.render.TotemTweaks());
      }
      hideBundledModsInModMenu();
      ConfigManager.load();

      // One-time default switch: the old default style was Herium; the Corz style is the new default.
      // Users can still pick Herium again in Settings after this runs once.
      try {
         java.nio.file.Path corzDefaultMarker = net.fabricmc.loader.api.FabricLoader.getInstance()
            .getConfigDir()
            .resolve("octoclient.corz-default");
         if (!java.nio.file.Files.exists(corzDefaultMarker)) {
            if (ClientSettings.RSHIFT_HERIUM.equals(ClientSettings.rshiftMenuStyle())) {
               ClientSettings.setRshiftMenuStyle(ClientSettings.RSHIFT_CORZ);
            }
            java.nio.file.Files.writeString(corzDefaultMarker, "1");
         }
      } catch (Throwable ignored) {
      }

      startupMenuStyle = ClientSettings.rshiftMenuStyle();

      if (freshInstall) {
         int turnedOff = 0;

         for (Module module : ModuleManager.get().getModules()) {
            if (module.isEnabled()) {
               module.setEnabled(false);
               turnedOff++;
            }
         }

         ConfigManager.save();
         MeteorLifecycle.markFreshInstall();
         System.out.println("[OctoClient] Fresh install: all modules off (" + turnedOff + " default modules disabled)");
      }

      for (Module module : ModuleManager.get().getModules()) {
         // Purxiy proxies only mirror real Purxiy modules (Sky, Haze, Bokeh, ...).
         // Turning them off here would switch the real Purxiy visuals off on every start.
         if (module.getCategory() == ModuleCategory.SECRET
            && !(module instanceof dev.octoclient.module.port.PurxiyModule)) {
            module.setEnabled(false);
         }
      }

      LauncherCosmeticSync.applyOnStartup();
      MobileCompanionServer.initialize();
      initializeBundledLyrics();
      CapeSyncClient.initialize();
      CosmeticSyncClient.initialize();
      PingFeature.initialize();
      TargetTracker.get().init();
      AnimatedCapeTextures.initialize();
      CatalogAnimatedTextures.initialize();
      CosmeticLayers.register();
      this.registerKeys();
      this.registerHud();
      this.registerTickHandler();
      SecretTabUnlock.onUnlockChanged(() -> dev.octoclient.integration.oneconfig.OctoOneConfig.requestRebuild());
      MeteorLifecycle.install();
      PerfCommands.register();
      ModuleManager.get().byName("Chat Suffix", ChatSuffix.class).ifPresent(ChatSuffix::init);
      ModuleManager.get().byName("Auto GG", AutoGG.class).ifPresent(AutoGG::init);
      System.out.println("[OctoClient] v1.0.27 initialized (RShift menu keybind + arrow sequence Up-Down-Right-Left; Meteor loads on menu open)");
      if (DEV_CLICK != null) {
         System.out.println("[OctoClient] dev click configured: " + DEV_CLICK);
      }
   }

   /** Keeps bundled helper mods out of Mod Menu so only OctoClient and external mods show up. */
   private static void hideBundledModsInModMenu() {
      try {
         java.nio.file.Path configDir = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
         java.nio.file.Path file = configDir.resolve("modmenu.json");
         JsonObject root;
         if (java.nio.file.Files.isRegularFile(file)) {
            try (java.io.Reader reader = java.nio.file.Files.newBufferedReader(file)) {
               JsonElement parsed = JsonParser.parseReader(reader);
               root = parsed != null && parsed.isJsonObject() ? parsed.getAsJsonObject() : new JsonObject();
            }
         } else {
            root = new JsonObject();
         }
         JsonArray hidden = root.has("hidden_mods") && root.get("hidden_mods").isJsonArray()
            ? root.getAsJsonArray("hidden_mods")
            : new JsonArray();
         String[] ids = {
            "oneconfig", "jorumod", "purxiy", "meteor-client", "meteor-rejects", "baritone-meteor",
            "polycompose", "phone", "fabric-language-kotlin", "sodium", "sodium-extra", "lithium", "krypton",
            "ferritecore", "immediatelyfast", "dynamic_fps", "naturalmotionblur", "notexturerotations",
            "yet_another_config_lib_v3", "org_polyfrost_oneconfig_config", "org_polyfrost_oneconfig_config-impl",
            "org_polyfrost_oneconfig_events", "org_polyfrost_oneconfig_hud", "org_polyfrost_oneconfig_internal",
            "org_polyfrost_oneconfig_mod-toggles", "org_polyfrost_oneconfig_notifications", "org_polyfrost_oneconfig_ui",
            "org_polyfrost_oneconfig_utils"
         };
         java.util.Set<String> present = new java.util.HashSet<>();
         for (JsonElement element : hidden) {
            if (element.isJsonPrimitive()) {
               present.add(element.getAsString());
            }
         }
         for (String id : ids) {
            if (present.add(id)) {
               hidden.add(id);
            }
         }
         root.add("hidden_mods", hidden);
         root.addProperty("count_hidden_mods", false);
         root.addProperty("show_libraries", "off");
         java.nio.file.Files.createDirectories(configDir);
         try (java.io.Writer writer = java.nio.file.Files.newBufferedWriter(file)) {
            new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(root, writer);
         }
      } catch (Throwable failure) {
         System.err.println("[OctoClient] could not update Mod Menu hidden mods: " + failure);
      }
   }

   private static void initializeBundledLyrics() {
      try {
         Class.forName("dev.skylyrics.SkyLyricsClient").getMethod("initializeIntegrated").invoke(null);
      } catch (Throwable var1) {
      }
   }

   public static void takeOverOneConfigKeybind() {
      installOneConfigOpenAction();
   }

   private static void installOneConfigOpenAction() {
      try {
         Class<?> configClass = Class.forName("org.polyfrost.oneconfig.internal.OneConfigConfig");
         Method setter = configClass.getMethod("setOpenAction", Function1.class);
         Function1<Boolean, Boolean> action = pressed -> true;
         setter.invoke(null, action);
         if (!keybindTakenOver) {
            keybindTakenOver = true;
            System.out.println("[OctoClient] OneConfig RSHIFT suppressed; the OctoClient RShift keybind/arrow sequence opens the menu");
         }
      } catch (Throwable var3) {
         if (!keybindTakenOver) {
            System.err.println("[OctoClient] could not take over the OneConfig keybind: " + var3);
         }
      }
   }

   private static void openOneConfigModules() {
      try {
         Minecraft client = Minecraft.getInstance();
         if (isRShiftMenuScreen(client.gui.screen())) {
            return;
         }

         boolean openSecret = openSecretPending;
         openSecretPending = false;
         if (openSecret) {
            MeteorLifecycle.loadForMenuOpen();
         }
         String style = ClientSettings.rshiftMenuStyle();
         if (ClientSettings.isHeriumMenuStyle(style)) {
            client.setScreenAndShow(new HeriumPanelScreen(client.gui.screen(), openSecret));
            return;
         }

         if (ClientSettings.isCorzMenuStyle(style)) {
            client.setScreenAndShow(new CorzMenuScreen(client.gui.screen(), openSecret));
            return;
         }

         if (ClientSettings.isPurxiyMenuStyle(style)) {
            if (PurxiyBridge.openOrClose(client, ClientSettings.isPurxiyScreenStyle(style))) {
               return;
            }

            client.setScreenAndShow(new PurxiyMenuScreen(client.gui.screen()));
            return;
         }

         if (openSecret) {
            OctoMenuState.openSecret();
         }

         client.setScreenAndShow(new OctoMenuScreen(client.gui.screen()));
      } catch (Throwable var1) {
         System.err.println("[OctoClient] could not open the client menu: " + var1);
      }
   }

   public static boolean isRShiftMenuScreen(Screen screen) {
      if (screen == null) {
         return false;
      }

      return screen instanceof OctoMenuScreen
         || screen instanceof PurxiyMenuScreen
         || screen instanceof HeriumPanelScreen
         || screen instanceof CorzMenuScreen
         || "dev.purxiy.gui.menu.PurxiyMenuScreen".equals(screen.getClass().getName());
   }

   /** True while the ??? tab is visible (or a Meteor settings screen opened from it). */
   public static boolean isSecretTabOpen(Screen screen) {
      if (screen == null) {
         return false;
      }

      if (screen instanceof HeriumPanelScreen) {
         return HeriumPanelScreen.isSecretTabOpen();
      }

      if (screen instanceof CorzMenuScreen corz) {
         return corz.isSecretTabOpen();
      }

      if (screen instanceof OctoMenuScreen) {
         return dev.octoclient.menu.OctoMenuState.INSTANCE.getPage() == dev.octoclient.menu.MenuPage.Secret.INSTANCE;
      }

      return screen.getClass().getName().startsWith("meteordevelopment.meteorclient.");
   }

   public static boolean isRShiftContextScreen(Screen screen) {
      return isRShiftMenuScreen(screen)
         || screen != null && screen.getClass().getName().startsWith("meteordevelopment.meteorclient.");
   }

   public static void toggleRShiftMenu() {
      try {
         Minecraft client = Minecraft.getInstance();
         Screen screen = client.gui.screen();
         if (isRShiftMenuScreen(screen)) {
            closeRShiftMenu(client, screen);
         } else if (screen == null || screen instanceof TitleScreen) {
            openOneConfigModules();
         }
      } catch (Throwable var2) {
         System.err.println("[OctoClient] could not toggle the RShift menu: " + var2);
      }
   }

   private static void closeRShiftMenu(Minecraft client, Screen screen) {
      boolean animatedPurxiy = !(screen instanceof OctoMenuScreen) && !(screen instanceof PurxiyMenuScreen) && !(screen instanceof HeriumPanelScreen) && !(screen instanceof CorzMenuScreen);
      if (!animatedPurxiy) {
         client.setScreenAndShow(null);
      } else {
         PurxiyBridge.openOrClose(client, ClientSettings.isPurxiyScreenStyle(ClientSettings.rshiftMenuStyle()));
      }

      MeteorLifecycle.saveAndUnload();
   }

   private void pollSetupScreen(Minecraft client) {
      if (setupChecked || !client.isGameLoadFinished() || client.gui.overlay() != null) {
         return;
      }

      Screen screen = client.gui.screen();
      if (!(screen instanceof TitleScreen)) {
         return;
      }

      setupChecked = true;
      if (!RShiftSetupScreen.isDone()) {
         client.setScreenAndShow(new RShiftSetupScreen(screen));
      }
   }

   private void pollRShiftToggle(Minecraft client) {
      if (client.getWindow() == null) {
         return;
      }

      Screen screen = client.gui.screen();
      boolean menuScreen = isRShiftMenuScreen(screen);
      boolean eligible = screen == null || screen instanceof TitleScreen || menuScreen;
      boolean keyDown = false;
      if (this.rshiftMenuKey != null) {
         InputConstants.Key key = KeyMappingHelper.getBoundKeyOf(this.rshiftMenuKey);
         if (key.getType() == Type.KEYSYM && key.getValue() != -1) {
            keyDown = KeyState.isDown(key.getValue());
         }
      }

      boolean toggle = eligible && keyDown && !this.rshiftMenuKeyDown;
      this.rshiftMenuKeyDown = keyDown;
      if (toggle) {
         toggleRShiftMenu();
      }
   }

   public static void openCosmeticsPage() {
      try {
         OctoMenuState.openTab(MenuTab.SKIN);
         Minecraft client = Minecraft.getInstance();
         client.setScreenAndShow(new OctoMenuScreen(client.gui.screen()));
      } catch (Throwable var1) {
         System.err.println("[OctoClient] could not open the cosmetics page: " + var1);
      }
   }

   private static void openOneConfigMods() {
      OneConfigUI.open(OneConfigPages.byId("oneconfig:mods") == null ? null : "oneconfig:mods");
   }

   private static void sendDevClick(Screen screen, String spec) {
      try {
         String[] parts = spec.split(",");
         double x = Double.parseDouble(parts[0].trim());
         double y = Double.parseDouble(parts[1].trim());
         int button = parts.length > 2 ? Integer.parseInt(parts[2].trim()) : 0;
         Minecraft client = Minecraft.getInstance();
         System.out
            .println(
               "[OctoClient] dev click window="
                  + client.getWindow().getWidth()
                  + "x"
                  + client.getWindow().getHeight()
                  + " screen="
                  + screen.width
                  + "x"
                  + screen.height
                  + " guiScale="
                  + client.getWindow().getGuiScale()
            );
         double scale = (double)client.getWindow().getGuiScale();
         float rawX = (float)(x * scale);
         float rawY = (float)(y * scale);
         Class<?> offsetClass = Class.forName("androidx.compose.ui.geometry.Offset");
         long packed = (long)Float.floatToRawIntBits(rawX) << 32 | (long)Float.floatToRawIntBits(rawY) & 4294967295L;
         Object offset = offsetClass.getMethod("box-impl", long.class).invoke(null, packed);
         screen.getClass().getMethod("setTestPointer-_kEHs6E", offsetClass).invoke(screen, offset);
         MouseButtonEvent event = new MouseButtonEvent(x, y, new MouseButtonInfo(button, 0));
         screen.mouseClicked(event, false);
         screen.mouseReleased(event);
         if (!Boolean.getBoolean("octoclient.devClickSkipOneConfig")) {
            OctoOneConfigUi.devMouse((double)rawX, (double)rawY, button);
         }

         System.out.println("[OctoClient] dev click " + x + "," + y + " button=" + button + " on " + screen.getClass().getSimpleName());
      } catch (Throwable var18) {
         System.err.println("[OctoClient] dev click failed: " + var18);
      }
   }

   public static void openOneConfigHudEditor() {
      try {
         Class<?> managerClass = Class.forName("org.polyfrost.oneconfig.api.hud.v1.HudManager");
         Object manager = managerClass.getField("INSTANCE").get(null);
         managerClass.getMethod("openEditor").invoke(manager);
         System.out.println("[OctoClient] opened OneConfig HUD editor for capture");
      } catch (Throwable var2) {
         System.err.println("[OctoClient] could not open OneConfig HUD editor: " + var2);
      }
   }

   private void registerKeys() {
      ModuleManager.get().byName("Free Look", FreeLook.class).ifPresent(FreeLook::registerKeyMappings);
      this.cosmeticsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.octoclient.cosmetics", Type.KEYSYM, 79, KEYS));
      this.hudEditorKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.octoclient.hud_editor", Type.KEYSYM, 260, KEYS));
      this.freeLookResetKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.octoclient.free_look_reset", Type.KEYSYM, 82, KEYS));
      this.panicKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.octoclient.panic", Type.KEYSYM, 261, KEYS));
      this.fullbrightKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.octoclient.fullbright", Type.KEYSYM, 71, KEYS));
      this.rshiftMenuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.octoclient.rshift_menu", Type.KEYSYM, 344, KEYS));
   }

   private void dumpKeybinds(Minecraft client) {
      StringBuilder dump = new StringBuilder();

      for (KeyMapping mapping : client.options.keyMappings) {
         dump.append("\n  [")
            .append(mapping.getCategory().id())
            .append("] ")
            .append(mapping.getCategory().label().getString())
            .append(" -> ")
            .append(mapping.getName());
      }

      System.out.println("[OctoClient] keybind categories:" + dump);
   }

   private void startNextPerfRun(Minecraft client) {
      if (client.player != null && client.player.connection != null) {
         if (this.perfRunIndex >= PERF_RUNS.length) {
            this.perfSeriesDone = true;
            client.player.connection.sendCommand("octoperf status");
            client.player.connection.sendCommand("octoperf report");
            client.player.connection.sendCommand("octoperf compare 3");
         } else {
            String spec = PERF_RUNS[this.perfRunIndex++];
            String[] parts = spec.split(":");
            int warmup = parts.length > 0 ? devInt(parts[0], 5) : 5;
            int duration = parts.length > 1 ? devInt(parts[1], 10) : 10;
            String label = parts.length > 2 ? parts[2] : "devrun";
            System.out.println("[OctoClient] perf run " + this.perfRunIndex + "/" + PERF_RUNS.length + ": /octoperf registered=" + PerfCommands.isRegistered());
            boolean jfr = label.startsWith("jfr");
            client.player.connection.sendCommand((jfr ? "octoperf profile " : "octoperf start ") + warmup + " " + duration + " " + label);
         }
      }
   }

   private static int devInt(String value, int fallback) {
      try {
         return Integer.parseInt(value.trim());
      } catch (NumberFormatException var3) {
         return fallback;
      }
   }

   public static boolean hudBlinkVisible() {
      if (HUD_BLINK_TICKS <= 0) {
         return true;
      } else {
         LocalPlayer player = Minecraft.getInstance().player;
         return player == null || player.tickCount / HUD_BLINK_TICKS % 2 == 0;
      }
   }

   private static void hudTimingSample(String name, long nanos) {
      long[] acc = HUD_TIMING_ACC.computeIfAbsent(name, key -> new long[2]);
      acc[0] += nanos;
      acc[1]++;
   }

   private static void hudTimingReport() {
      if (hudTimingStart == 0L) {
         hudTimingStart = System.nanoTime();
      } else if (++hudTimingFrames >= 120) {
         long elapsed = System.nanoTime() - hudTimingStart;
         StringBuilder out = new StringBuilder("[OctoClient] hud-time ")
            .append(String.format(Locale.ROOT, "%.2f", (double)elapsed / 1000000.0 / (double)hudTimingFrames))
            .append(" ms/frame:");
         HUD_TIMING_ACC.entrySet()
            .stream()
            .sorted((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]))
            .forEach(
               e -> out.append(' ')
                     .append(e.getKey())
                     .append('=')
                     .append(String.format(Locale.ROOT, "%.3f", (double)e.getValue()[0] / 1000000.0 / (double)Math.max(1L, e.getValue()[1])))
            );
         System.out.println(out);
         HUD_TIMING_ACC.clear();
         hudTimingFrames = 0;
         hudTimingStart = System.nanoTime();
      }
   }

   private void registerHud() {
      HudElementRegistry.addLast(
         Identifier.fromNamespaceAndPath("octoclient", "hud"),
         (gfx, deltaTracker) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.level != null) {
               if (hudBlinkVisible()) {
                  boolean editing = OctoHudEditor.isEditing();
                  if (editing != HudModule.isPreviewTransparent()) {
                     System.out
                        .println(
                           "[OctoClient] HUD preview transparent="
                              + editing
                              + " screen="
                              + (mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getName())
                        );
                  }

                  HudModule.setPreviewTransparent(editing);
                  float tickDelta = deltaTracker.getGameTimeDeltaPartialTick(false);
                  FpsCounter.get().onFrame();
                  ClickCounter.get().sample();
                  HudDrawContext ctx = this.hudContext.set(gfx, mc, tickDelta, gfx.guiWidth(), gfx.guiHeight());
                  boolean perfTiming = PerformanceOverlay.active();
                  long hudStart = perfTiming ? System.nanoTime() : 0L;

                  for (HudModule module : ModuleManager.get().getHudModules()) {
                     if (module.isEnabled()) {
                        long moduleStart = HUD_TIMING ? System.nanoTime() : 0L;

                        try {
                           module.renderScaled(ctx, tickDelta, false, false);
                        } catch (Exception var18) {
                           System.err.println("[OctoClient] HUD " + module.getName() + " failed: " + var18);
                        } finally {
                           if (HUD_TIMING) {
                              hudTimingSample(module.getName(), System.nanoTime() - moduleStart);
                           }
                        }
                     }
                  }

                  if (HUD_TIMING) {
                     hudTimingReport();
                  }

                  if (perfTiming) {
                     PerformanceOverlay.recordHudMillis((double)(System.nanoTime() - hudStart) / 1000000.0);
                  }

               }
            }
         }
      );
   }

   private void registerTickHandler() {
      ClientTickEvents.END_CLIENT_TICK
         .register(
            (EndTick)client -> {
               PurxiyBridge.alignRShiftMenu(startupMenuStyle);
               PurxiyBridge.onTick();
               SecretTabUnlock.tick(client);
               int secretAction = SecretTabUnlock.consumeAction();
               if (secretAction == SecretTabUnlock.ACTION_OPEN) {
                  openSecretPending = true;
                  openOneConfigModules();
               } else if (secretAction == SecretTabUnlock.ACTION_CLOSE) {
                  Screen current = client.gui.screen();
                  if (isRShiftMenuScreen(current) && !"dev.purxiy.gui.menu.PurxiyMenuScreen".equals(current.getClass().getName())) {
                     closeRShiftMenu(client, current);
                  }
               }

               this.pollSetupScreen(client);
               this.pollRShiftToggle(client);
               MeteorLifecycle.tick(client, isSecretTabOpen(client.gui.screen()));
               HomeStats.onTick();
               if (++keybindReassertTicks >= 40) {
                  keybindReassertTicks = 0;
                  installOneConfigOpenAction();
               }

               if (DUMP_KEYBINDS && !this.keybindDumpDone && ++this.keybindDumpTicks > 150) {
                  this.keybindDumpDone = true;
                  this.dumpKeybinds(client);
               }

               LauncherCosmeticSync.tick();
               MobileCompanionServer.tick();
               LauncherBridge.tick(client);
               OctoHudEditor.tick();
               if (++this.hudSyncTicks >= 20) {
                  this.hudSyncTicks = 0;
                  OctoHudBridge.sync();
               }

               FpsCounter.get().setWindowMillis(ClientSettings.fpsWindowMillis());
               if (PERF_LOG && ++this.perfLogTicks >= 100) {
                  this.perfLogTicks = 0;
                  System.out.println("[OctoClient] perf fps=" + client.getFps() + " hudFps=" + FpsCounter.get().getFps() + " glassCopies=0");
               }

               if (PING_TEST && !this.pingTestDone && client.player != null && client.gui.screen() == null && ++this.pingTestTicks > 140) {
                  this.pingTestDone = true;
                  client.player.setYRot(0.0F);
                  client.player.setXRot(60.0F);
                  System.out.println("[OctoClient] ping test placed=" + PingFeature.onMiddleClick());
               }

               if (PERF_RUNS.length > 0 && client.player != null && client.gui.screen() == null) {
                  if (!this.perfRunDone) {
                     if (++this.perfRunTicks > 100) {
                        this.perfRunDone = true;
                        this.startNextPerfRun(client);
                     }
                  } else if (!this.perfSeriesDone && !FrametimeRecorder.get().isRunning() && ++this.perfGapTicks > 60) {
                     this.perfGapTicks = 0;
                     this.startNextPerfRun(client);
                  }
               }

               ModuleManager.get().byName("Motion Blur", MotionBlur.class).ifPresent(MotionBlur::syncExternalConfig);
               ModuleManager.get().byName("Streamer Mode", StreamerMode.class).ifPresent(StreamerMode::syncTextureProtection);
               if (HUD_EDITOR_AT_WORLD && !this.hudEditorDevShown && client.player != null && client.gui.screen() == null && ++this.hudEditorDevTicks > 100) {
                  this.hudEditorDevShown = true;
                  openOneConfigHudEditor();
               }

               if (EDIT_HUD_AT_WORLD && !this.editHudDevShown && client.player != null && client.gui.screen() == null && ++this.editHudDevTicks > 100) {
                  this.editHudDevShown = true;
                  openOneConfigHudEditor();
               }

               if (ONE_CONFIG_AT_WORLD && !this.oneConfigDevShown && client.player != null && client.gui.screen() == null && ++this.oneConfigDevTicks > 100) {
                  this.oneConfigDevShown = true;
                  openOneConfigModules();
               }

               if (RSHIFT_AT_WORLD && !this.oneConfigDevShown && client.player != null && client.gui.screen() == null && ++this.oneConfigDevTicks > 100) {
                  this.oneConfigDevShown = true;
                  openOneConfigModules();
               }

               if (MENU_TOGGLE_TICKS > 0 && ++this.menuToggleTick >= MENU_TOGGLE_TICKS) {
                  this.menuToggleTick = 0;
                  Screen shown = client.gui.screen();
                  if (shown instanceof OctoMenuScreen) {
                     client.setScreenAndShow(null);
                  } else if (shown == null && client.level != null || shown instanceof TitleScreen) {
                     openOneConfigModules();
                  }
               }

               if (DEV_CLICKS.length > 0
                  && client.gui.screen() != null
                  && (OneConfigUI.isOneConfigScreen(client.gui.screen()) || client.gui.screen() instanceof OctoMenuScreen)
                  && this.devClickIndex < DEV_CLICKS.length) {
                  int delay = this.devClickIndex == 0 ? 30 : 25;
                  if (++this.devClickTicks > delay) {
                     String spec = DEV_CLICKS[this.devClickIndex++];
                     this.devClickTicks = 0;
                     sendDevClick(client.gui.screen(), spec);
                     this.devClickDone = this.devClickIndex >= DEV_CLICKS.length;
                  }
               }

               if ((COSMETICS_AT_TITLE || RIGHT_SHIFT_AT_TITLE || MODS_AT_TITLE)
                  && !this.autoDashboardShown
                  && client.player == null
                  && client.gui.screen() instanceof TitleScreen
                  && ++this.dashboardAtTitleTicks > 120) {
                  this.autoDashboardShown = true;
                  if (MODS_AT_TITLE) {
                     openOneConfigMods();
                  } else if (RIGHT_SHIFT_AT_TITLE && !COSMETICS_AT_TITLE) {
                     openOneConfigModules();
                  } else if (COSMETICS_AT_TITLE) {
                     openCosmeticsPage();
                  }
               }

               if (this.cosmeticsKey.consumeClick() && client.player != null) {
                  if (client.gui.screen() != null && OneConfigUI.isOneConfigScreen(client.gui.screen())) {
                     client.setScreenAndShow(null);
                  } else if (client.gui.screen() == null || client.gui.screen() instanceof PauseScreen) {
                     openCosmeticsPage();
                  }
               }

               if (this.hudEditorKey.consumeClick() && client.player != null && client.gui.screen() == null) {
                  openOneConfigHudEditor();
               }

               if (this.freeLookResetKey.consumeClick()) {
                  ModuleManager.get().byName("Free Look", FreeLook.class).filter(FreeLook::isFreeLooking).ifPresent(FreeLook::resetView);
               }

               if (this.panicKey.consumeClick()) {
                  ModuleManager.get().byName("Panic", Panic.class).filter(Module::isEnabled).ifPresent(Panic::trigger);
               }

               if (this.fullbrightKey.consumeClick()) {
                  ModuleManager.get().byName("Fullbright").ifPresent(m -> m.setEnabled(!m.isEnabled()));
               }

               MenuPerformance.tick(client);
               ClientSettings.syncModuleStyle();
               ClientSettings.syncGlobalRadius();
               ClientSettings.syncGlobalColor();
               boolean perfTiming = PerformanceOverlay.active();
               long tickStart = perfTiming ? System.nanoTime() : 0L;

               for (Module module : ModuleManager.get().getModules()) {
                  module.pollToggleKey(client, client.player != null && client.gui.screen() == null);
                  if (module.isEnabled() && module instanceof Module.Tickable) {
                     Module.Tickable tickable = (Module.Tickable)module;

                     try {
                        tickable.onTick(client);
                     } catch (Exception var9) {
                        System.err.println("[OctoClient] Tick " + module.getName() + " failed: " + var9);
                     }
                  }
               }

               if (perfTiming) {
                  PerformanceOverlay.recordTickMillis((double)(System.nanoTime() - tickStart) / 1000000.0);
               }
            }
         );
   }
}
