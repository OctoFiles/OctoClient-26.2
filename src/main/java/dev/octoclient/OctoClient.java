package dev.octoclient;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.config.ConfigManager;
import dev.octoclient.config.LauncherCosmeticSync;
import dev.octoclient.integration.oneconfig.OctoHudBridge;
import dev.octoclient.integration.oneconfig.OctoHudEditor;
import dev.octoclient.integration.oneconfig.OctoOneConfigUi;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.hud.HudDrawContext;
import dev.octoclient.module.hud.PerformanceOverlay;
import dev.octoclient.module.hud.HudModule;
import dev.octoclient.module.render.Zoom;
import dev.octoclient.module.render.MotionBlur;
import dev.octoclient.module.render.ColorSaturation;
import dev.octoclient.module.utility.AutoGG;
import dev.octoclient.module.utility.ChatSuffix;
import dev.octoclient.module.utility.FreeLook;
import dev.octoclient.module.utility.Panic;
import dev.octoclient.module.secret.SecretTabUnlock;
import dev.octoclient.module.utility.StreamerMode;
import dev.octoclient.network.CapeSyncClient;
import dev.octoclient.network.CosmeticSyncClient;
import dev.octoclient.network.LauncherBridge;
import dev.octoclient.perf.PerfCommands;
import dev.octoclient.render.AnimatedCapeTextures;
import dev.octoclient.render.CosmeticLayers;
import dev.octoclient.render.LiquidGlass;
import dev.octoclient.ui.CosmeticsScreen;
import dev.octoclient.ui.EditHudScreen;
import dev.octoclient.util.ClickCounter;
import dev.octoclient.util.FpsCounter;
import dev.octoclient.util.TargetTracker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.resources.Identifier;
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI;
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigDestination;
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPages;

import java.lang.reflect.Method;

import kotlin.jvm.functions.Function1;

/**
 * OctoClient — dark glassmorphism utility client.
 *
 * <p>RSHIFT: OneConfig GUI on the OctoClient modules | O: cosmetics | INSERT: HUD editor | Y/M: free look | DELETE: panic | C: zoom | G: fullbright</p>
 */
public class OctoClient implements ClientModInitializer {
    public static final String MOD_ID = "octoclient";
    /**
     * The group the client's own keys are listed under in the game's controls screen. Module keys
     * stay inside the client, so this is the only OctoClient entry there (and it used to be a
     * second, OneConfig-owned group full of every module key).
     */
    public static final KeyMapping.Category KEYS =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
    public static final String VERSION = "1.0.0";

    private KeyMapping cosmeticsKey;
    private KeyMapping hudEditorKey;
    private KeyMapping freeLookResetKey;
    private KeyMapping panicKey;
    private KeyMapping fullbrightKey;

    /** Dev-only: open the cosmetics studio on the title screen instead. */
    private static final boolean COSMETICS_AT_TITLE = Boolean.getBoolean("octoclient.cosmeticsAtTitle");
    /** Dev-only: open the OneConfig RSHIFT menu on the title screen. */
    private static final boolean RIGHT_SHIFT_AT_TITLE = Boolean.getBoolean("octoclient.rightShiftAtTitle");
    /** Dev-only: open OneConfig's own Mods page on the title screen, for capture checks. */
    private static final boolean MODS_AT_TITLE = Boolean.getBoolean("octoclient.modsAtTitle");
    /** Dev-only: open OneConfig's HUD editor once a world is playable, for capture checks. */
    private static final boolean HUD_EDITOR_AT_WORLD = Boolean.getBoolean("octoclient.hudEditorAtWorld");
    /** Dev-only: open the client's own HUD editor once a world is playable, for captures. */
    private static final boolean EDIT_HUD_AT_WORLD = Boolean.getBoolean("octoclient.editHudAtWorld");
    /** Dev-only: open OneConfig's module tree once a world is playable, for click checks. */
    private static final boolean ONE_CONFIG_AT_WORLD = Boolean.getBoolean("octoclient.oneConfigAtWorld");
    /** Dev-only: -PpingTest places one ping at the crosshair, for capture checks. */
    private static final boolean PING_TEST = Boolean.getBoolean("octoclient.pingTest");
    /**
     * Dev-only: {@code -PperfRun=warmupSeconds:durationSeconds:label} records one
     * harness run as soon as a world is playable. Used as the in-game smoke test
     * for the measurement harness; inert in normal play.
     */
    private static final String PERF_RUN = System.getProperty("octoclient.perfRun");
    /** Several runs in one launch: {@code -PperfRun="10:40:a;10:40;b"}. */
    private static final String[] PERF_RUNS =
            PERF_RUN == null || PERF_RUN.isBlank() ? new String[0] : PERF_RUN.split(";");
    /** Dev-only: -PdumpKeybinds=true lists every key category once the game runs. */
    private static final boolean DUMP_KEYBINDS = Boolean.getBoolean("octoclient.dumpKeybinds");
    /** Dev-only: -PperfLog=true logs frame rate and glass copy count every 5 s. */
    private static final boolean PERF_LOG = Boolean.getBoolean("octoclient.perfLog");
    /** Dev-only: click one GUI-space point after OneConfig opens, for writeback checks. */
    private static final String DEV_CLICK = System.getProperty("octoclient.devClick");
    /** {@code -PdevClick=x,y;x2,y2} dispatches several clicks in order. */
    private static final String[] DEV_CLICKS = DEV_CLICK == null || DEV_CLICK.isBlank()
            ? new String[0] : DEV_CLICK.split(";");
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
    /** Reused HUD wrapper and the cached overlay module: nothing here is per-frame state. */
    private final HudDrawContext hudContext = new HudDrawContext();
    private ColorSaturation saturationModule;
    private static boolean keybindTakenOver;

    @Override
    public void onInitializeClient() {
        // Force module registry creation, then restore persisted state.
        ModuleManager.get();
        ConfigManager.load();
        // The ??? tab starts with every hidden module off, even when an older
        // config or a previous session left some of them enabled.
        for (dev.octoclient.module.Module module : ModuleManager.get().getModules()) {
            if (module.getCategory() == dev.octoclient.module.ModuleCategory.SECRET) {
                module.setEnabled(false);
            }
        }
        LauncherCosmeticSync.applyOnStartup();
        dev.skylyrics.SkyLyricsClient.initializeIntegrated();
        CapeSyncClient.initialize();
        CosmeticSyncClient.initialize();
        dev.octoclient.network.PingFeature.initialize();
        TargetTracker.get().init();
        AnimatedCapeTextures.initialize();
        CosmeticLayers.register();

        registerKeys();
        registerHud();
        registerTickHandler();
        // Phase 0 measurement harness: /octoperf start|profile|report|compare.
        PerfCommands.register();

        // Modules that hook Fabric events themselves.
        ModuleManager.get().byName("Chat Suffix", ChatSuffix.class).ifPresent(ChatSuffix::init);
        ModuleManager.get().byName("Auto GG", AutoGG.class).ifPresent(AutoGG::init);

        System.out.println("[OctoClient] v" + VERSION + " initialized (RSHIFT handled by OneConfig)");
        if (DEV_CLICK != null) {
            System.out.println("[OctoClient] dev click configured: " + DEV_CLICK);
        }
    }

    /**
     * OneConfig keeps its own keybind (and all of its GUI code); only the action invoked by that
     * keybind is replaced, so RSHIFT lands directly on our module tree. Called from the OneConfig
     * config entrypoint, which runs after OneConfig has installed its default action. Reflection
     * keeps this compatible with the published module jars, which do not expose the internal
     * config class at compile time.
     */
    public static void takeOverOneConfigKeybind() {
        if (keybindTakenOver) return;
        try {
            Class<?> configClass = Class.forName("org.polyfrost.oneconfig.internal.OneConfigConfig");
            Method setter = configClass.getMethod("setOpenAction", Function1.class);
            Function1<Boolean, Boolean> action = pressed -> {
                if (Boolean.TRUE.equals(pressed)) {
                    openOneConfigModules();
                }
                return true;
            };
            setter.invoke(null, action);
            keybindTakenOver = true;
            System.out.println("[OctoClient] OneConfig RSHIFT now opens the OctoClient module tree");
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not take over the OneConfig keybind: " + t);
        }
    }

    /**
     * OneConfig stays unmodified: RSHIFT opens OneConfig's own config page for OctoClient, with
     * its native category tabs, module cards, switches and sliders - the same page its mod list
     * leads to, just without the extra mod-card gallery in between.
     */
    private static void openOneConfigModules() {
        OctoOneConfigUi.requestModuleList();
    }

    /** Dev-only: opens OneConfig's own Mods page, so its content can be captured. */
    private static void openOneConfigMods() {
        OneConfigUI.open(OneConfigPages.byId("oneconfig:mods") == null ? null : "oneconfig:mods");
    }

    /** Dev-only: dispatch one real mouse click through OneConfig's own screen handler. */
    private static void sendDevClick(Screen screen, String spec) {
        try {
            String[] parts = spec.split(",");
            double x = Double.parseDouble(parts[0].trim());
            double y = Double.parseDouble(parts[1].trim());
            int button = parts.length > 2 ? Integer.parseInt(parts[2].trim()) : 0;
            // PolyCompose reads MouseHandler.xpos/ypos (raw window-space pixels)
            // unless a test pointer is injected, so seed that exact field.
            net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getInstance();
            System.out.println("[OctoClient] dev click window=" + client.getWindow().getWidth() + "x"
                    + client.getWindow().getHeight() + " screen=" + screen.width + "x" + screen.height
                    + " guiScale=" + client.getWindow().getGuiScale());
            double scale = client.getWindow().getGuiScale();
            float rawX = (float) (x * scale);
            float rawY = (float) (y * scale);
            Class<?> offsetClass = Class.forName("androidx.compose.ui.geometry.Offset");
            long packed = ((long) Float.floatToRawIntBits(rawX) << 32)
                    | (Float.floatToRawIntBits(rawY) & 0xFFFFFFFFL);
            Object offset = offsetClass.getMethod("box-impl", long.class).invoke(null, packed);
            screen.getClass().getMethod("setTestPointer-_kEHs6E", offsetClass).invoke(screen, offset);
            MouseButtonEvent event = new MouseButtonEvent(x, y, new MouseButtonInfo(button, 0));
            screen.mouseClicked(event, false);
            screen.mouseReleased(event);
            OctoOneConfigUi.devMouse(rawX, rawY, button);
            System.out.println("[OctoClient] dev click " + x + "," + y + " button=" + button + " on "
                    + screen.getClass().getSimpleName());
        } catch (Throwable t) {
            System.err.println("[OctoClient] dev click failed: " + t);
        }
    }

    /** Dev-only: opens OneConfig's own HUD editor without changing the RSHIFT binding. */
    private static void openOneConfigHudEditor() {
        try {
            Class<?> managerClass = Class.forName("org.polyfrost.oneconfig.api.hud.v1.HudManager");
            Object manager = managerClass.getField("INSTANCE").get(null);
            managerClass.getMethod("openEditor").invoke(manager);
            System.out.println("[OctoClient] opened OneConfig HUD editor for capture");
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not open OneConfig HUD editor: " + t);
        }
    }

    private void registerKeys() {
        ModuleManager.get().byName("Free Look", FreeLook.class)
                .ifPresent(FreeLook::registerKeyMappings);

        cosmeticsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.octoclient.cosmetics",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_O,
                KEYS));

        hudEditorKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.octoclient.hud_editor",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_INSERT,
                KEYS));

        freeLookResetKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.octoclient.free_look_reset",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_R,
                KEYS));

        panicKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.octoclient.panic",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_DELETE,
                KEYS));

        fullbrightKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.octoclient.fullbright",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_G,
                KEYS));
    }

    /**
     * Dev-only ({@code -PdumpKeybinds=true}): lists every key category once the
     * game is up, so a stray OneConfig-mirrored group can be traced.
     */
    private void dumpKeybinds(Minecraft client) {
        StringBuilder dump = new StringBuilder();
        for (KeyMapping mapping : client.options.keyMappings) {
            dump.append("\n  [").append(mapping.getCategory().id()).append("] ")
                    .append(mapping.getCategory().label().getString())
                    .append(" -> ").append(mapping.getName());
        }
        System.out.println("[OctoClient] keybind categories:" + dump);
    }

    /**
     * Dev-only ({@code -PperfRun=warmup:duration:label[;...]}): starts the next
     * harness run through the real chat command, so the measurement driver covers
     * the same path a user takes. After the last run it prints the report.
     */
    private void startNextPerfRun(Minecraft client) {
        if (client.player == null || client.player.connection == null) {
            return;
        }
        if (perfRunIndex >= PERF_RUNS.length) {
            perfSeriesDone = true;
            client.player.connection.sendCommand("octoperf status");
            client.player.connection.sendCommand("octoperf report");
            client.player.connection.sendCommand("octoperf compare 3");
            return;
        }
        String spec = PERF_RUNS[perfRunIndex++];
        String[] parts = spec.split(":");
        int warmup = parts.length > 0 ? devInt(parts[0], 5) : 5;
        int duration = parts.length > 1 ? devInt(parts[1], 10) : 10;
        String label = parts.length > 2 ? parts[2] : "devrun";
        System.out.println("[OctoClient] perf run " + perfRunIndex + "/" + PERF_RUNS.length
                + ": /octoperf registered=" + PerfCommands.isRegistered());
        // A label starting with "jfr" records a JFR profile window as well; the
        // recording costs CPU, so it stays opt-in per run.
        boolean jfr = label.startsWith("jfr");
        client.player.connection.sendCommand((jfr ? "octoperf profile " : "octoperf start ")
                + warmup + " " + duration + " " + label);
    }

    private static int devInt(String value, int fallback) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /**
     * Dev-only per-module timing of the HUD pass. Shares the {@code -PperfLog}
     * switch with the perf log, because it only exists to answer "which module
     * eats the frame" and is meant to be off in normal play.
     */
    private static final boolean HUD_TIMING = Boolean.getBoolean("octoclient.perfLog");
    private static final java.util.Map<String, long[]> HUD_TIMING_ACC = new java.util.HashMap<>();
    private static long hudTimingStart;
    private static int hudTimingFrames;

    private static void hudTimingSample(String name, long nanos) {
        long[] acc = HUD_TIMING_ACC.computeIfAbsent(name, key -> new long[2]);
        acc[0] += nanos;
        acc[1]++;
    }

    /** Prints the per-module average once every 120 HUD frames, worst first. */
    private static void hudTimingReport() {
        if (hudTimingStart == 0L) {
            hudTimingStart = System.nanoTime();
            return;
        }
        if (++hudTimingFrames < 120) {
            return;
        }
        long elapsed = System.nanoTime() - hudTimingStart;
        StringBuilder out = new StringBuilder("[OctoClient] hud-time ")
                .append(String.format(java.util.Locale.ROOT, "%.2f", elapsed / 1.0e6 / hudTimingFrames))
                .append(" ms/frame:");
        HUD_TIMING_ACC.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]))
                .forEach(e -> out.append(' ').append(e.getKey()).append('=')
                        .append(String.format(java.util.Locale.ROOT, "%.3f",
                                e.getValue()[0] / 1.0e6 / Math.max(1, e.getValue()[1]))));
        System.out.println(out);
        HUD_TIMING_ACC.clear();
        hudTimingFrames = 0;
        hudTimingStart = System.nanoTime();
    }

    private void registerHud() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "hud"), (gfx, deltaTracker) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) {
                return;
            }
            // The HUD editor draws its own previews.
            if (mc.gui.screen() instanceof EditHudScreen) {
                return;
            }
            // OneConfig's design studio shows the elements itself: keep the text so
            // they can be found, but skip the panels that would stack up as dark
            // bars over the world.
            boolean editing = OctoHudEditor.isEditing();
            if (editing != HudModule.isPreviewTransparent()) {
                System.out.println("[OctoClient] HUD preview transparent=" + editing + " screen="
                        + (mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getName()));
            }
            HudModule.setPreviewTransparent(editing);

            float tickDelta = deltaTracker.getGameTimeDeltaPartialTick(false);
            FpsCounter.get().onFrame();
            ClickCounter.get().sample();

            HudDrawContext ctx = hudContext.set(gfx, mc, tickDelta,
                    gfx.guiWidth(), gfx.guiHeight());
            // Only timed while the optional overlay is on: two nanoTime calls per
            // frame otherwise, for a number nobody is looking at.
            boolean perfTiming = PerformanceOverlay.active();
            long hudStart = perfTiming ? System.nanoTime() : 0L;
            for (HudModule module : ModuleManager.get().getHudModules()) {
                if (module.isEnabled()) {
                    long moduleStart = HUD_TIMING ? System.nanoTime() : 0L;
                    try {
                        module.renderScaled(ctx, tickDelta, false, false);
                    } catch (Exception e) {
                        System.err.println("[OctoClient] HUD " + module.getName() + " failed: " + e);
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
                PerformanceOverlay.recordHudMillis((System.nanoTime() - hudStart) / 1.0e6);
            }
            // Resolved once and cached; the per-frame name lookup allocated an
            // Optional and streamed the whole catalog for nothing.
            ColorSaturation saturation = saturationModule;
            if (saturation == null) {
                saturationModule = saturation = ModuleManager.get()
                        .byName("Color Saturation", ColorSaturation.class).orElse(null);
            }
            if (saturation != null) {
                saturation.renderOverlay(gfx);
            }
        });
    }

    private void registerTickHandler() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Wait a moment: OneConfig registers its mirrored bindings during config load
            // and OctoKeybindFilter cleans them up on the first ticks after that.
            if (DUMP_KEYBINDS && !keybindDumpDone && ++keybindDumpTicks > 150) {
                keybindDumpDone = true;
                dumpKeybinds(client);
            }
            // Launcher bridge: picks up cosmetics equipped in the launcher while
            // the game runs, reports the current server and joins on request.
            LauncherCosmeticSync.tick();
            LauncherBridge.tick(client);
            OctoHudEditor.tick();
            // Switched modules join OneConfig's HUD list and switched-off ones leave
            // it, so its studio only ever holds the elements that are really on.
            if (++hudSyncTicks >= 20) {
                hudSyncTicks = 0;
                OctoHudBridge.sync();
            }
            // Render budget: the HUD and glass paths read these every frame, so the
            // settings are resolved once per tick instead of once per frame.
            FpsCounter.get().setWindowMillis(
                    dev.octoclient.module.settings.ClientSettings.fpsWindowMillis());
            if (PERF_LOG && ++perfLogTicks >= 100) {
                perfLogTicks = 0;
                System.out.println("[OctoClient] perf fps=" + client.getFps()
                        + " hudFps=" + FpsCounter.get().getFps()
                        + " glassCopies=" + 0);
            }
            // Dev-only capture path: place one real ping so its marker can be captured
            // without driving the mouse.
            if (PING_TEST && !pingTestDone && client.player != null
                    && client.gui.screen() == null && ++pingTestTicks > 140) {
                pingTestDone = true;
                // Look at the floor, so the ray has a block to land on.
                client.player.setYRot(0f);
                client.player.setXRot(60f);
                System.out.println("[OctoClient] ping test placed="
                        + dev.octoclient.network.PingFeature.onMiddleClick());
            }
            // Dev-only harness driver: one or more runs per launch, each started
            // through the real chat command, then the reporting commands.
            if (PERF_RUNS.length > 0 && client.player != null && client.gui.screen() == null) {
                if (!perfRunDone) {
                    if (++perfRunTicks > 100) {
                        perfRunDone = true;
                        startNextPerfRun(client);
                    }
                } else if (!perfSeriesDone && !dev.octoclient.perf.FrametimeRecorder.get().isRunning()
                        && ++perfGapTicks > 60) {
                    perfGapTicks = 0;
                    startNextPerfRun(client);
                }
            }
            SecretTabUnlock.tick(client);
            ModuleManager.get().byName("Motion Blur", MotionBlur.class)
                    .ifPresent(MotionBlur::syncExternalConfig);
            ModuleManager.get().byName("Streamer Mode", StreamerMode.class)
                    .ifPresent(StreamerMode::syncTextureProtection);

            // Dev-only capture path: the dashboard needs no world, so a title
            // screen run can grab it without loading a save.
            // The loading overlay still draws over the title screen and item
            // components are only bound afterwards, so wait a moment first.
            if (HUD_EDITOR_AT_WORLD && !hudEditorDevShown && client.player != null && client.gui.screen() == null
                    && ++hudEditorDevTicks > 100) {
                hudEditorDevShown = true;
                openOneConfigHudEditor();
            }
            if (EDIT_HUD_AT_WORLD && !editHudDevShown && client.player != null
                    && client.gui.screen() == null && ++editHudDevTicks > 100) {
                editHudDevShown = true;
                client.setScreenAndShow(new EditHudScreen());
            }
            if (ONE_CONFIG_AT_WORLD && !oneConfigDevShown && client.player != null && client.gui.screen() == null
                    && ++oneConfigDevTicks > 100) {
                oneConfigDevShown = true;
                openOneConfigModules();
            }
            if (DEV_CLICKS.length > 0 && client.gui.screen() != null
                    && OneConfigUI.isOneConfigScreen(client.gui.screen())
                    && devClickIndex < DEV_CLICKS.length) {
                // The clicks are dispatched one after another, so a run can open a page
                // and then click inside it.
                int delay = devClickIndex == 0 ? 30 : 25;
                if (++devClickTicks > delay) {
                    String spec = DEV_CLICKS[devClickIndex++];
                    devClickTicks = 0;
                    sendDevClick(client.gui.screen(), spec);
                    devClickDone = devClickIndex >= DEV_CLICKS.length;
                }
            }
            // Dev-only capture path: the dashboard needs no world, so a title
            // screen run can grab it without loading a save.
            // The loading overlay still draws over the title screen and item
            // components are only bound afterwards, so wait a moment first.
            if ((COSMETICS_AT_TITLE || RIGHT_SHIFT_AT_TITLE || MODS_AT_TITLE)
                    && !autoDashboardShown
                    && client.player == null
                    && client.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen) {
                // Give the loading overlay time to close before the capture.
                if (++dashboardAtTitleTicks > 120) {
                    autoDashboardShown = true;
                    // The RSHIFT shortcut uses OneConfig's own GUI unmodified;
                    // OctoClient only supplies the settings tree. The old dashboard
                    // is gone, so every capture opens the menu or the cosmetics page.
                    if (MODS_AT_TITLE) {
                        openOneConfigMods();
                    } else if (RIGHT_SHIFT_AT_TITLE && !COSMETICS_AT_TITLE) {
                        openOneConfigModules();
                    } else if (COSMETICS_AT_TITLE) {
                        client.setScreenAndShow(new CosmeticsScreen());
                    }
                }
            }
            if (cosmeticsKey.consumeClick() && client.player != null) {
                if (client.gui.screen() instanceof CosmeticsScreen) {
                    client.setScreenAndShow(null);
                } else if (client.gui.screen() == null || client.gui.screen() instanceof PauseScreen) {
                    client.setScreenAndShow(new CosmeticsScreen());
                }
            }
            if (hudEditorKey.consumeClick() && client.player != null && client.gui.screen() == null) {
                client.setScreenAndShow(new EditHudScreen());
            }
            if (freeLookResetKey.consumeClick()) {
                ModuleManager.get().byName("Free Look", FreeLook.class)
                        .filter(FreeLook::isFreeLooking)
                        .ifPresent(FreeLook::resetView);
            }
            if (panicKey.consumeClick()) {
                ModuleManager.get().byName("Panic", Panic.class)
                        .filter(Module::isEnabled)
                        .ifPresent(Panic::trigger);
            }
            if (fullbrightKey.consumeClick()) {
                ModuleManager.get().byName("Fullbright")
                        .ifPresent(m -> m.setEnabled(!m.isEnabled()));
            }
            // The global style/radius controls write into every module; the old
            // dashboard used to run this sync, so it has to happen somewhere else
            // now that the menu is OneConfig's. Both calls only compare values.
            dev.octoclient.module.settings.ClientSettings.syncModuleStyle();
            dev.octoclient.module.settings.ClientSettings.syncGlobalRadius();
            // Tick enabled utility modules.
            boolean perfTiming = PerformanceOverlay.active();
            long tickStart = perfTiming ? System.nanoTime() : 0L;
            for (Module module : ModuleManager.get().getModules()) {
                module.pollToggleKey(client, client.player != null && client.gui.screen() == null);
                if (module.isEnabled() && module instanceof Module.Tickable tickable) {
                    try {
                        tickable.onTick(client);
                    } catch (Exception e) {
                        System.err.println("[OctoClient] Tick " + module.getName() + " failed: " + e);
                    }
                }
            }
            if (perfTiming) {
                PerformanceOverlay.recordTickMillis((System.nanoTime() - tickStart) / 1.0e6);
            }
        });
    }
}
