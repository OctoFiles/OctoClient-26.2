package dev.beli.skylyrics;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.beli.skylyrics.config.KeyMigration;
import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.beli.skylyrics.dev.DevTestHook;
import dev.beli.skylyrics.gui.IntroScreen;
import dev.beli.skylyrics.gui.LibraryScreen;
import dev.beli.skylyrics.gui.Narration;
import dev.beli.skylyrics.gui.SkyLyricsScreen;
import dev.beli.skylyrics.lyrics.FallbackSource;
import dev.beli.skylyrics.lyrics.LrclibClient;
import dev.beli.skylyrics.lyrics.Lyrics;
import dev.beli.skylyrics.lyrics.LyricsService;
import dev.beli.skylyrics.lyrics.NeteaseClient;
import dev.beli.skylyrics.media.ChosenSource;
import dev.beli.skylyrics.media.HeardLibrary;
import dev.beli.skylyrics.media.Library;
import dev.beli.skylyrics.media.MacMediaSource;
import dev.beli.skylyrics.media.MediaSource;
import dev.beli.skylyrics.media.MediaTracker;
import dev.beli.skylyrics.media.MprisSource;
import dev.beli.skylyrics.media.Snapshot;
import dev.beli.skylyrics.media.SpotifyLibrary;
import dev.beli.skylyrics.media.SpotifyPace;
import dev.beli.skylyrics.media.SpotifyWebSource;
import dev.beli.skylyrics.media.Track;
import dev.beli.skylyrics.media.WindowsMediaSource;
import dev.beli.skylyrics.render.AlbumArt;
import dev.beli.skylyrics.render.CoverCache;
import dev.beli.skylyrics.render.HatLayer;
import dev.beli.skylyrics.render.LyricsRenderer;
import dev.beli.skylyrics.render.MenuRoom;
import dev.beli.skylyrics.render.NowPlayingHud;
import dev.beli.skylyrics.render.RecordCard;
import dev.beli.skylyrics.render.SkyEffects;
import dev.beli.skylyrics.render.ViewLock;
import dev.beli.skylyrics.update.Updater;
import dev.beli.skylyrics.util.ErrorContext;
import dev.beli.skylyrics.util.Guard;
import dev.beli.skylyrics.util.Steps;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Join;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterExtract;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SkyLyricsClient implements ClientModInitializer {
   public static final String MOD_ID = "skylyrics";
   public static final Logger LOG = LoggerFactory.getLogger("SkyLyrics");
   private static SkyLyricsClient instance;
   private MediaTracker tracker;
   private SpotifyWebSource spotify;
   private Library library;
   private HeardLibrary heard;
   private LyricsService lyrics;
   private AlbumArt art;
   private CoverCache covers;
   private LyricsRenderer renderer;
   private WorldLeave leaving;
   private final AttackPress attackPress = new AttackPress();
   private final Map<KeyMapping, KeyPresses> presses = new HashMap<>();
   private final ClosedByKey settingsClosed = new ClosedByKey();
   private final ClosedByKey libraryClosed = new ClosedByKey();
   private SkyEffects sky;
   private NowPlayingHud hud;
   private RecordCard card;
   private DevTestHook testHook;
   private KeyMapping openSettings;
   private KeyMapping openLibrary;
   private KeyMapping toggleLyrics;
   private KeyMapping showNowPlaying;
   private KeyMapping playPause;
   private KeyMapping nextTrack;
   private KeyMapping previousTrack;
   private KeyMapping lyricsLate;
   private KeyMapping lyricsEarly;
   private KeyMapping lockView;
   private KeyMapping sayLineKey;
   private SayLine sayLine;
   private boolean keysChecked;
   private static final int TITLE_FOOTER = 12;
   private Component updateLine;
   private static final int SYNC_STEP_MS = 100;
   private static volatile boolean songScreenOpen;

   public static SkyLyricsClient get() {
      return instance;
   }

   public static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("skylyrics", path);
   }

   public static void trackChanged(Track track, Runnable cover, Runnable heard, Runnable lyrics, Runnable flash) {
      BiConsumer<String, RuntimeException> failed = (step, e) -> LOG.warn("Track change step '{}' failed, going on with the rest: {}", step, e.toString());
      Steps.run("cover", cover, failed);
      Steps.run("heard", heard, failed);
      Steps.run("lyrics", lyrics, failed);
      Steps.run("flash", flash, failed);
   }

   public static void listen(MediaTracker tracker, Consumer<Track> cover, Consumer<Track> heard, Consumer<Track> lyrics, Runnable flash) {
      tracker.onTrackChange(track -> trackChanged(track, () -> cover.accept(track), () -> heard.accept(track), () -> lyrics.accept(track), flash));
      tracker.onDetailsChange(track -> trackChanged(track, () -> cover.accept(track), () -> heard.accept(track), () -> lyrics.accept(track), () -> {
         }));
      tracker.onCoverChange(track -> {
         BiConsumer<String, RuntimeException> failed = (step, e) -> LOG.warn("Cover change step '{}' failed: {}", step, e.toString());
         Steps.run("cover", () -> cover.accept(track), failed);
      });
   }

   public void onInitializeClient() {
      instance = this;
      SkyLyricsConfig cfg = SkyLyricsConfig.get();
      String version = FabricLoader.getInstance().getModContainer("skylyrics").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("dev");
      Path cache = FabricLoader.getInstance().getGameDir().resolve(".cache").resolve("skylyrics");
      this.spotify = new SpotifyWebSource(() -> SkyLyricsConfig.get().spotifyClientId, cache.resolve("spotify-login.json"), SkyLyricsClient::anyoneLooking);
      this.library = !windows() && !mac() ? new SpotifyLibrary(this.spotify, MprisSource::openInSpotify) : new SpotifyLibrary(this.spotify);
      this.heard = new HeardLibrary(
         cache.resolve("heard.json"), () -> SkyLyricsConfig.get().recentSongs, !windows() && !mac() ? HeardLibrary.MPRIS : HeardLibrary.NO_OPENER
      );
      MediaSource reader = musicSource(cache);
      String readerName = reader.getClass().getSimpleName();
      Guard.setContext(() -> ErrorContext.tag(version, SkyLyricsConfig.get().layout, "LRCLIB+NetEase", readerName));
      MediaSource music = new ChosenSource(reader, this.spotify, () -> SkyLyricsConfig.get().preferredPlayer);
      this.tracker = new MediaTracker(music, () -> SkyLyricsConfig.get().demoMode);
      this.lyrics = new LyricsService(
         new FallbackSource(new LrclibClient(version), new NeteaseClient(version)),
         cache,
         () -> SkyLyricsConfig.get().enabled,
         () -> SkyLyricsConfig.get().showRomaji
      );
      this.art = new AlbumArt(() -> SkyLyricsConfig.get().enabled);
      this.covers = new CoverCache(cache.resolve("covers"));
      this.renderer = new LyricsRenderer(this.tracker, this.lyrics, this.art);
      this.leaving = new WorldLeave(this.renderer::onLeaveWorld);
      this.hud = new NowPlayingHud(this.tracker, this.lyrics, this.art);
      this.card = new RecordCard(this.tracker, this.art, this.hud);
      listen(this.tracker, this.art::load, track -> this.heard.record(track, this.tracker.sourceName()), this.lyrics::load, this.hud::flash);
      this.tracker.start(500L);
      this.registerKeys();
      this.sky = new SkyEffects(this.renderer, this.lyrics, this.art, this.tracker);
      LevelRenderEvents.COLLECT_SUBMITS.register(this.sky::render);
      LevelRenderEvents.COLLECT_SUBMITS.register(this.renderer::renderEarly);
      LevelRenderEvents.END_MAIN.register(this.renderer::renderLate);
      LivingEntityRenderLayerRegistrationCallback.EVENT.register((LivingEntityRenderLayerRegistrationCallback)(type, entityRenderer, layers, context) -> {
         if (entityRenderer instanceof AvatarRenderer<?> avatar) {
            Guard.run("hat layer", () -> layers.register(new HatLayer(avatar, this.renderer)));
         }
      });
      HudElementRegistry.addFirst(id("lyrics"), this.renderer::renderHud);
      HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, id("now_playing"), this.hud::render);
      HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, id("record_card"), this.card::render);
      ScreenEvents.AFTER_INIT.register((AfterInit)(client, screen, width, height) -> Guard.run("title screen hookup", () -> {
            if (screen instanceof TitleScreen) {
               if (!cfg.introSeen) {
                  client.execute(() -> Guard.run("intro screen", () -> {
                        if (IntroScreen.shouldOpen(client.gui.screen(), screen)) {
                           client.gui.setScreen(new IntroScreen(screen));
                        }
                     }));
               }

               ScreenEvents.afterExtract(screen).register((AfterExtract)(s, g, mouseX, mouseY, delta) -> this.renderTitle(s, g));
            }
         }));
      ClientTickEvents.END_CLIENT_TICK.register(this::tick);
      ClientPreAttackCallback.EVENT.register((ClientPreAttackCallback)(client, player, clicks) -> {
         Guard.run("attack key clicks", () -> this.attackPress.clicked(clicks));
         return false;
      });
      ClientPlayConnectionEvents.JOIN.register((Join)(handler, sender, client) -> this.leaving.joined(() -> {
            Guard.run("view lock on join", ViewLock::joined);
            Guard.run("lyrics on join", this.renderer::onJoinWorld);
            Guard.run("sky on join", this.sky::onJoinWorld);
         }));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> this.leaving.left());
      if (DevTestHook.enabled()) {
         this.testHook = new DevTestHook();
         ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> Guard.run("test hook tick", () -> this.testHook.tick(client)));
      }

      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> this.shutdown());
      Updater.start(cfg.updatesAtStart(), version);
      if (FabricLoader.getInstance().isModLoaded("exordium")) {
         LOG.info(
            "Exordium is installed: it redraws the HUD less often, so the lyrics may trail behind when you turn. Turn off Exordium's HUD buffering if they do."
         );
      }

      LOG.info("Beli's SkyLyrics {} ready (placement {}, demo {}) {}", new Object[]{version, cfg.placement, cfg.demoMode, Guard.contextTag()});
   }

   private void renderTitle(Screen screen, GuiGraphicsExtractor g) {
      Guard.run("title screen lyrics", () -> this.drawTitle(screen, g));
   }

   private void drawTitle(Screen screen, GuiGraphicsExtractor g) {
      int bottom = screen.height - 12;
      List<int[]> buttons = new ArrayList<>();

      for (AbstractWidget widget : Screens.getWidgets(screen)) {
         if (widget.visible) {
            buttons.add(new int[]{widget.getX(), widget.getWidth(), widget.getBottom()});
         }
      }

      MenuRoom.Room room = MenuRoom.of(screen.width, bottom, buttons.toArray(new int[0][]));
      this.renderer.renderMenu(g, (float)(room.top() + 4), (float)bottom, room.maxWidth());
   }

   public static boolean windows() {
      return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
   }

   public static boolean mac() {
      return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("mac");
   }

   private static MediaSource musicSource(Path cache) {
      if (windows()) {
         return new WindowsMediaSource(() -> SkyLyricsConfig.get().preferredPlayer, cache.resolve("windows"), SkyLyricsClient::anyoneLooking);
      } else {
         return (MediaSource)(mac()
            ? new MacMediaSource(() -> SkyLyricsConfig.get().preferredPlayer, SkyLyricsClient::anyoneLooking)
            : new MprisSource(() -> SkyLyricsConfig.get().preferredPlayer));
      }
   }

   private void registerKeys() {
      Category category = Category.register(id("main"));
      this.openSettings = this.key("open_settings", 74, category);
      this.openLibrary = this.key("library", 78, category);
      this.toggleLyrics = this.key("toggle", InputConstants.UNKNOWN.getValue(), category);
      this.showNowPlaying = this.key("now_playing", InputConstants.UNKNOWN.getValue(), category);
      this.playPause = this.key("play_pause", InputConstants.UNKNOWN.getValue(), category);
      this.nextTrack = this.key("next", InputConstants.UNKNOWN.getValue(), category);
      this.previousTrack = this.key("previous", InputConstants.UNKNOWN.getValue(), category);
      this.lyricsLate = this.key("lyrics_late", InputConstants.UNKNOWN.getValue(), category);
      this.lyricsEarly = this.key("lyrics_early", InputConstants.UNKNOWN.getValue(), category);
      this.lockView = this.key("lock_view", InputConstants.UNKNOWN.getValue(), category);
      this.sayLineKey = this.key("say_line", InputConstants.UNKNOWN.getValue(), category);
      this.sayLine = new SayLine(this.presses.get(this.sayLineKey));
   }

   private static void moveOffShaderToggle(Minecraft client, KeyMapping ours, SkyLyricsConfig cfg) {
      if (KeyMigration.due(cfg.keysMigrated)) {
         boolean moved = false;

         for (KeyMapping other : client.options.keyMappings) {
            if (other != ours
               && other.getName().equals("iris.keybind.toggleShaders")
               && KeyMigration.shouldMove(false, ours.saveString(), ours.getDefaultKey().getName(), other.saveString())) {
               ours.setKey(ours.getDefaultKey());
               moved = true;
            }
         }

         if (moved) {
            KeyMapping.resetMapping();
            client.options.save();
         }

         cfg.keysMigrated = true;
         cfg.save();
      }
   }

   private KeyMapping key(String name, int code, Category category) {
      KeyMapping mapping = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skylyrics." + name, code, category));
      this.presses.put(mapping, KeyPresses.of(name));
      return mapping;
   }

   private int acts(KeyMapping key) {
      return this.presses.get(key).acts(drain(key), key.isDown());
   }

   private void tick(Minecraft client) {
      Guard.run("leaving a world", this.leaving::apply);
      Guard.run("tick: song screen", () -> this.watchScreen(client));
      Guard.run("tick: lyrics and cover upkeep", this::upkeep);
      Guard.run("tick: update news", () -> this.updateNews(client));
      Guard.run("tick: music player notice", () -> this.playerNotice(client));
      Guard.run("tick: attack key", () -> this.attackKey(client));
      Guard.run("tick: settings and library keys", () -> this.screenKeys(client));
      Guard.run("tick: lyrics keys", () -> this.lyricsKeys(client));
      Guard.run("tick: player keys", this::playerKeys);
      Guard.run("tick: timing keys", () -> this.timingKeys(client));
      Guard.run("tick: lock view key", () -> this.lockViewKey(client));
   }

   private void watchScreen(Minecraft client) {
      Screen screen = client.gui.screen();
      ViewLock.tick(screen != null);
      songScreen(isSongScreen(screen));
   }

   private void upkeep() {
      this.lyrics.wake();
      this.art.wake();
      this.art.upload();
   }

   private void updateNews(Minecraft client) {
      Updater.Notice update = Updater.takeNotice();
      if (update != null) {
         boolean blocked = update.needs() != null;
         Component title = Component.literal(
            blocked
               ? Tr.t("SkyLyrics %s needs %s", update.version(), update.needs())
               : (update.downloaded() ? Tr.t("SkyLyrics %s downloaded", update.version()) : Tr.t("SkyLyrics %s is out", update.version()))
         );
         Component body = Component.literal(
            blocked
               ? Tr.t("Update %s to get it", update.what())
               : (update.downloaded() ? Tr.t("Restart Minecraft to use it") : Tr.t("Get it from the GitHub page"))
         );
         toast(client, SkyLyricsClient.Pop.UPDATE, title, body);
         this.updateLine = Component.literal(
            blocked
               ? Tr.t("SkyLyrics %s needs %s: update %s to get it", update.version(), update.needs(), update.what())
               : (
                  update.downloaded()
                     ? Tr.t("SkyLyrics %s is downloaded — restart Minecraft to use it", update.version())
                     : Tr.t("SkyLyrics %s is out", update.version())
               )
         );
      }

      if (client.player != null && this.updateLine != null) {
         Component line = this.updateLine;
         this.updateLine = null;
         client.gui.hud.getChat().addClientSystemMessage(line);
         narrate(client, line, false);
      }
   }

   private void playerNotice(Minecraft client) {
      if (this.tracker.takeReadFailure()) {
         KeyMapping settingsKey = this.openSettingsKey();
         Component title = Component.literal(
            this.tracker.networkDown() ? Tr.t("SkyLyrics can't reach the internet or Spotify") : Tr.t("SkyLyrics can't read your music player")
         );
         Component body = Component.literal(
            Tr.t("Open the settings (%s) → Music to see why", settingsKey == null ? "J" : settingsKey.getTranslatedKeyMessage().getString())
         );
         toast(client, SkyLyricsClient.Pop.PLAYER, title, body);
      }
   }

   private void attackKey(Minecraft client) {
      boolean inWorld = client.gui.screen() == null && client.player != null;
      if (this.attackPress.pressed(inWorld, client.options.keyAttack.isDown())) {
         this.renderer.swing();
      }
   }

   private void screenKeys(Minecraft client) {
      if (!this.keysChecked) {
         this.keysChecked = true;
         moveOffShaderToggle(client, this.openLibrary, SkyLyricsConfig.get());
      }

      if (this.settingsClosed.opens(drain(this.openSettings), heldNow(client, this.openSettings))) {
      }

      if (this.libraryClosed.opens(drain(this.openLibrary), heldNow(client, this.openLibrary)) && client.gui.screen() == null) {
         client.gui.setScreen(new LibraryScreen(null));
      }
   }

   private void lyricsKeys(Minecraft client) {
      if (this.acts(this.toggleLyrics) > 0) {
         SkyLyricsConfig cfg = SkyLyricsConfig.get();
         cfg.enabled = !cfg.enabled;
         cfg.save();
         String message = cfg.enabled ? "skylyrics.lyrics.on" : "skylyrics.lyrics.off";
         tell(client, Component.translatable(message));
      }

      for (int i = this.acts(this.showNowPlaying); i > 0; i--) {
         this.hud.toggleForced();
      }
   }

   private void playerKeys() {
      if (this.acts(this.playPause) > 0) {
         this.tracker.playPause();
      }

      if (this.acts(this.nextTrack) > 0) {
         this.tracker.next();
      }

      if (this.acts(this.previousTrack) > 0) {
         this.tracker.previous();
      }
   }

   private void timingKeys(Minecraft client) {
      for (int i = this.acts(this.lyricsLate); i > 0; i--) {
         this.nudgeTiming(client, 100);
      }

      for (int i = this.acts(this.lyricsEarly); i > 0; i--) {
         this.nudgeTiming(client, -100);
      }
   }

   private void lockViewKey(Minecraft client) {
      for (int i = this.acts(this.lockView); i > 0; i--) {
         SkyLyricsConfig cfg = SkyLyricsConfig.get();
         String message = ViewLock.press(cfg);
         cfg.save();
         tell(client, Component.translatable(message));
      }

      this.sayLine.tick(drain(this.sayLineKey), this.sayLineKey.isDown(), this::lineToSay, words -> narrate(client, words, true));
   }

   private Component lineToSay() {
      SkyLyricsConfig cfg = SkyLyricsConfig.get();
      Snapshot now = this.tracker.snapshot();
      Track playing = now.track();
      Lyrics words = LyricsRenderer.shownKind(this.lyrics.snapshot().forSong(playing).lyrics(), cfg);
      return SayLine.phrase(cfg.enabled, playing, words, LyricsRenderer.songTime(this.tracker.positionMs(now), cfg, playing));
   }

   private void nudgeTiming(Minecraft client, int ms) {
      Track track = this.tracker.track();
      if (track == Track.NONE) {
         tell(client, Component.translatable("skylyrics.timing.none"));
      } else {
         SkyLyricsConfig cfg = SkyLyricsConfig.get();
         cfg.setSongOffset(track, cfg.songOffset(track) + ms);
         cfg.save();
         tell(client, Component.translatable("skylyrics.timing.song", SkyLyricsScreen.seconds((double)cfg.songOffset(track))));
      }
   }

   private static void tell(Minecraft client, Component message) {
      client.gui.hud.setOverlayMessage(message, false);
      narrate(client, Narration.spoken(message), true);
   }

   public static void toast(Minecraft client, SkyLyricsClient.Pop kind, Component title, Component body) {
      SystemToast.addOrUpdate(client.gui.toastManager(), kind.id, title, body);
      narrate(client, title.copy().append(", ").append(body), false);
   }

   private static void narrate(Minecraft client, Component words, boolean now) {
      if (now) {
         client.getNarrator().saySystemNow(words);
      } else {
         client.getNarrator().saySystemQueued(words);
      }
   }

   private void shutdown() {
      Guard.run("closing: Spotify sign-in", this.spotify::cancelLogin);
      Guard.run("closing: music reader", this.tracker::shutdown);
      Guard.run("closing: lyrics", this.lyrics::shutdown);
      Guard.run("closing: recent songs", () -> this.heard.flush(2000L));
      Guard.run("closing: Spotify files", () -> this.spotify.awaitSaved(2000L));
      Guard.run("closing: settings", () -> SkyLyricsConfig.get().close(2000L));
      Guard.run("closing: covers on screen", this.art::close);
      Guard.run("closing: cover files", this.covers::close);
   }

   public MediaTracker tracker() {
      return this.tracker;
   }

   private static boolean anyoneLooking() {
      return looking(SkyLyricsConfig.get().enabled);
   }

   static boolean looking(boolean lyricsOn) {
      return SpotifyPace.looking(lyricsOn, songScreenOpen);
   }

   static void songScreen(boolean open) {
      songScreenOpen = open;
   }

   private static boolean isSongScreen(@Nullable Screen screen) {
      return screen instanceof SkyLyricsScreen || screen instanceof LibraryScreen || screen instanceof IntroScreen;
   }

   public SpotifyWebSource spotify() {
      return this.spotify;
   }

   public HeardLibrary heard() {
      return this.heard;
   }

   public Library library() {
      return this.library;
   }

   public LyricsService lyrics() {
      return this.lyrics;
   }

   public CoverCache covers() {
      return this.covers;
   }

   public AlbumArt art() {
      return this.art;
   }

   public void closedWithKey(KeyMapping key) {
      if (key == this.openSettings) {
         this.settingsClosed.closed();
      } else if (key == this.openLibrary) {
         this.libraryClosed.closed();
      }
   }

   private static boolean heldNow(Minecraft client, KeyMapping mapping) {
      Key key = KeyMappingHelper.getBoundKeyOf(mapping);
      return ClosedByKey.asksKeyboard(key.getType() == Type.KEYSYM, key.getValue()) && InputConstants.isKeyDown(client.getWindow(), key.getValue());
   }

   public KeyMapping openSettingsKey() {
      return this.openSettings;
   }

   public KeyMapping libraryKey() {
      return this.openLibrary;
   }

   public LyricsRenderer renderer() {
      return this.renderer;
   }

   public SkyEffects sky() {
      return this.sky;
   }

   public NowPlayingHud hud() {
      return this.hud;
   }

   private static int drain(KeyMapping key) {
      int clicks = 0;

      while (key.consumeClick()) {
         clicks++;
      }

      return clicks;
   }

   public static enum Pop {
      UPDATE,
      PLAYER,
      SCREEN_FAULT;

      final SystemToastId id = new SystemToastId();
   }
}
