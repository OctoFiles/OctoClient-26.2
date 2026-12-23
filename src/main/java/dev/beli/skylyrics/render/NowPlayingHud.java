package dev.beli.skylyrics.render;

import dev.beli.skylyrics.Formats;
import dev.beli.skylyrics.SkyLyricsClient;
import dev.beli.skylyrics.Tr;
import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.beli.skylyrics.gui.ClipBox;
import dev.beli.skylyrics.gui.SkyLyricsScreen;
import dev.beli.skylyrics.gui.ToastTime;
import dev.beli.skylyrics.lyrics.LyricLine;
import dev.beli.skylyrics.lyrics.Lyrics;
import dev.beli.skylyrics.lyrics.LyricsService;
import dev.beli.skylyrics.media.MediaTracker;
import dev.beli.skylyrics.media.Snapshot;
import dev.beli.skylyrics.media.Track;
import dev.beli.skylyrics.mixin.BossHealthOverlayAccessor;
import dev.beli.skylyrics.mixin.GuiOverlayAccessor;
import dev.beli.skylyrics.mixin.SubtitleOverlayAccessor;
import dev.beli.skylyrics.mixin.SubtitleTextAccessor;
import dev.beli.skylyrics.util.Guard;
import dev.beli.skylyrics.util.TextCut;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.ToIntFunction;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.SubtitleOverlay;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.TeamColor;
import org.jspecify.annotations.Nullable;

public final class NowPlayingHud {
   private static final long SHOW_NS = 6000000000L;
   private static final long TITLE_NS = 3500000000L;
   private static final long SWAP_NS = 180000000L;
   private static final long RESIZE_NS = 290000000L;
   private static final float HL_RATE = 18.0F;
   private static final float SCROLL_RATE = 5.0F;
   private static final float HL_START_W = 2.5F;
   private static final float HL_H = 12.0F;
   private static final float HL_RADIUS = 3.0F;
   private static final float TEXT_SCALE = 0.75F;
   private static final float CLOCK_SCALE = 0.85F;
   private static final float PIXEL_FONT_SCALE = 1.0F;
   private static final int FILL = 1578275;
   private static final int FILL_ALPHA = 255;
   private static final int BORDER = 4933221;
   private static final float BORDER_W = 0.6666667F;
   static final int SUNG = 16578815;
   private static final int UPCOMING = 9209758;
   private static final int HIGHLIGHT = 9596126;
   private static final int EQ_COLOR = 10516212;
   static final int CLOCK = 15790320;
   static final int STAT_TEXT = 9078425;
   static final boolean ON_WORLD_SHADOW = true;
   private static final int SIGNAL_OFF = 5127266;
   private static final int NO_ART = 3812956;
   private static final float EQ_MIN = 2.0F;
   private static final float EQ_MAX = 6.6666665F;
   private static final float PROGRESS_UP = 2.3333333F;
   private static final float PROGRESS_H = 0.6666667F;
   private static final float PROGRESS_TRACK = 0.25F;
   private static final float EQ_STEPS_PER_S = 4.0F;
   private static final float[] SIGNAL_H = new float[]{1.6666666F, 3.6666667F, 5.6666665F, 7.6666665F};
   private static final float SIGNAL_BOTTOM = 3.8F;
   private static final float SIGNAL_TEXT_GAP = 5.0F;
   private static final float SIGNAL_W = 11.0F;
   private static final String FPS = " fps";
   private static final String FPS_SAMPLE = "000 fps";
   private static final long LAST_LINE_MS = 8000L;
   private final MediaTracker tracker;
   private final LyricsService service;
   private final AlbumArt art;
   private long shownAt;
   private long lastFrame;
   private float alpha;
   private boolean forced;
   @Nullable
   private NowPlayingHud.Content content;
   @Nullable
   private NowPlayingHud.Content old;
   @Nullable
   private Snapshot shownReading;
   private boolean coverShown;
   private int accentShown;
   private long swappedAt;
   private float width = -1.0F;
   private float widthFrom;
   private float widthTo;
   private float widthSpeed;
   private float clipSize = 1.0F;
   private float clipPivotY;
   private float clipGuiWidth;
   private int textClipLeft;
   private int textClipRight;
   private long resizedAt;
   private float top = -1.0F;
   private float hlLeft;
   private float hlRight = -1.0F;
   private float scroll;
   private float oldScroll;
   private final float[] eq = new float[4];
   private float spin;
   private float spinSpeed;
   private long clockMinute = Long.MIN_VALUE;
   private Locale clockLocale = Locale.ROOT;
   private String clockText = "";
   private final SmallCache<LineKey, NowPlayingHud.Laid> laid = new SmallCache<>(3);
   private double guiScale;
   private boolean wasLoading;
   private int fpsShown = -1;
   private String fpsText = "";
   @Nullable
   private NowPlayingHud.LineText lineText;
   @Nullable
   private NowPlayingHud.SongSource songSource;
   @Nullable
   private NowPlayingHud.Content songContent;
   private static final NowPlayingHud.VisualKey VISUAL_PROBE = new NowPlayingHud.VisualKey("", Style.EMPTY, null);
   private static final SmallCache<NowPlayingHud.VisualKey, FormattedCharSequence> VISUAL = new SmallCache<>(12);
   private static final String NOTE = "♪";
   static final float NOTE_SCALE = 0.85F;
   @Nullable
   private static Language noteLanguage;
   @Nullable
   private static FormattedCharSequence noteOrder;
   private static final NowPlayingHud.ClipKey CLIP_PROBE = new NowPlayingHud.ClipKey(null, Style.EMPTY, "", 0, null, 0L);
   private static final SmallCache<NowPlayingHud.ClipKey, String> CLIPS = new SmallCache<>(8);
   private static final SmallCache<NowPlayingHud.TitleKey, NowPlayingHud.TitleCut> TITLES = new SmallCache<>(3);
   private static final SmallCache<String, String> DOTTED = new SmallCache<>(4);
   private static final Style CLOCK_SMOOTH = Style.EMPTY.withFont(LyricsFont.BOLD);
   private static final Style CLOCK_PIXEL = Style.EMPTY.withBold(true);
   @Nullable
   private NowPlayingHud.Sizes sized;
   @Nullable
   private Object sizedFont;
   @Nullable
   private Object sizedLanguage;
   @Nullable
   private String sizedClock;
   private boolean sizedSmooth;
   private boolean sizedPing;
   private boolean sizedStats;
   private int sizedGuiWidth;
   private float sizedBarSize;
   private long sizedReloads;
   static final float[][] NO_LINES = new float[0][];
   private static final NowPlayingHud.SidebarCache SIDEBAR = new NowPlayingHud.SidebarCache();
   private static volatile float[] bottomBox;
   private static volatile float[] topBox;
   private static volatile long bottomBoxAt;
   private static volatile long bottomBoxBefore;
   private static final NowPlayingHud.TitleProbe TITLE_PROBE = new NowPlayingHud.TitleProbe();
   static final float SUB_MIN = 30.0F;
   private final NowPlayingHud.LineProbe lineProbe = new NowPlayingHud.LineProbe();
   private final LyricLine[] neighbourLine = new LyricLine[2];
   private final boolean[] neighbourUpper = new boolean[2];
   private final String[] neighbourText = new String[2];
   private boolean lineKept;
   @Nullable
   private Lyrics lineLyrics;
   private long lineTime;
   private boolean lineKaraoke;
   private boolean lineUpper;
   @Nullable
   private NowPlayingHud.Content lineMade;

   static float noteSize(double guiScale, float barSize) {
      return RecordCard.smallSize(false, 0.85F, (float)guiScale * barSize);
   }

   static FormattedCharSequence note(Language language) {
      FormattedCharSequence order = noteOrder;
      if (order == null || language != noteLanguage) {
         noteOrder = order = language.getVisualOrder(FormattedText.of("♪"));
         noteLanguage = language;
      }

      return order;
   }

   public NowPlayingHud(MediaTracker tracker, LyricsService service, AlbumArt art) {
      this.tracker = tracker;
      this.service = service;
      this.art = art;
   }

   static boolean songNameUp(long sinceNs, double notices) {
      return sinceNs < noticeNs(6000000000L, notices);
   }

   static boolean titleDone(long sinceNs, double notices) {
      return sinceNs >= noticeNs(3500000000L, notices);
   }

   private static long noticeNs(long ns, double notices) {
      return (long)((double)ToastTime.shownFor((float)ns / 1.0E9F, notices) * 1.0E9);
   }

   public void flash() {
      this.shownAt = System.nanoTime();
   }

   public void toggleForced() {
      this.forced = !this.forced;
      this.flash();
   }

   public void render(GuiGraphicsExtractor g, DeltaTracker delta) {
      Guard.run("now-playing bar", () -> this.draw(g, delta));
   }

   private void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
      Minecraft mc = Minecraft.getInstance();
      SkyLyricsConfig cfg = SkyLyricsConfig.get();
      long now = System.nanoTime();
      boolean loading = loadingScreenUp(mc);
      if (loading || this.wasLoading) {
         LyricsFont.fontsReloaded();
      }

      this.wasLoading = loading;
      LyricsFont.checkFonts(mc.font);
      this.guiScale = (double)mc.getWindow().getGuiScale();
      long gap = this.lastFrame == 0L ? 0L : now - this.lastFrame;
      float dt = TopBarLayout.frameStep(gap);
      this.lastFrame = now;
      Track track = this.tracker.track();
      LyricsService.Snapshot snap = this.service.snapshot().forSong(track);
      NowPlayingHud.Content line = cfg.barLyrics ? this.currentLine(cfg, snap.lyrics()) : null;
      float[][] pinned = pinnedLines(mc, now);
      double notices = ToastTime.multiplier();
      boolean info = this.forced
         || !cfg.hudOnlyOnChange
         || songNameUp(now - this.shownAt, notices)
         || cfg.barLyrics && singing(snap.lyrics(), this.lyricsTime(cfg));
      boolean want = cfg.enabled
         && cfg.nowPlayingHud
         && !track.equals(Track.NONE)
         && !mc.gui.hud.isHidden()
         && (info || line != null)
         && !Visibility.hidden(mc, cfg)
         && !Visibility.hiddenByChoice(mc, cfg, this.tracker.playing())
         && !this.f3HidesBar(mc, cfg, g, now, pinned)
         && (cfg.barPosition == SkyLyricsConfig.BarPosition.BOTTOM || !tabListUp(mc))
         && (cfg.barShow == SkyLyricsConfig.BarShow.ALWAYS || !LyricsInView.onScreen())
         && (!(mc.gui.screen() instanceof SkyLyricsScreen settings) || !settings.coversTopBar());
      this.alpha = TopBarLayout.fade(this.alpha, want, gap, gameFrameNs(delta));
      if (this.alpha <= 0.01F) {
         bottomBox = null;
         topBox = null;
         this.content = null;
         this.old = null;
         this.shownReading = null;
         this.width = -1.0F;
         this.widthSpeed = 0.0F;
         this.top = -1.0F;
      } else {
         NowPlayingHud.Content next = TopBarLayout.keptWhileFading(
            want, this.content, line != null && titleDone(now - this.shownAt, notices) ? line : this.songInfo(track, snap.state())
         );
         this.frameSong(want, this.tracker.snapshot());
         if (this.content == null || !this.content.key().equals(next.key())) {
            this.old = this.content;
            this.oldScroll = this.scroll;
            this.swappedAt = now;
            this.hlRight = -1.0F;
            this.scroll = 0.0F;
         }

         this.content = next;
         this.art.upload();
         Font font = mc.font;
         NowPlayingHud.Sizes sizes = this.sizes(mc, cfg, g.guiWidth());
         Style style = sizes.style();
         float textScale = sizes.textScale();
         Style clockStyle = sizes.clockStyle();
         float clockScale = sizes.clockScale();
         String clock = sizes.clock();
         float clockW = sizes.clockW();
         float statsW = sizes.statsW();
         TopBarLayout.Fit fit = sizes.fit();
         float target = TopBarLayout.pillFor(this.contentWidth(font, style, textScale, next), fit.pill());
         if (this.width < 0.0F) {
            this.width = this.widthFrom = this.widthTo = target;
            this.widthSpeed = 0.0F;
         } else if (Math.abs(target - this.widthTo) > 0.25F) {
            this.widthTo = target;
         }

         float spring = 15.0F;
         int steps = Math.max(1, (int)Math.ceil((double)(dt * 240.0F)));
         float step = dt / (float)steps;

         for (int i = 0; i < steps; i++) {
            this.widthSpeed = this.widthSpeed + (spring * spring * (this.widthTo - this.width) - 2.0F * spring * this.widthSpeed) * step;
            this.width = this.width + this.widthSpeed * step;
         }

         float x = ((float)g.guiWidth() - this.width) / 2.0F;
         float topTarget = cfg.barPosition == SkyLyricsConfig.BarPosition.BOTTOM
            ? bottomTopNow(mc, g.guiHeight())
            : topNow(mc, cfg, g.guiWidth(), g.guiHeight(), sizes, pinned);
         if (Float.isNaN(topTarget)) {
            topTarget = Math.max(this.top, 0.0F);
         }

         float k = 1.0F - (float)Math.exp((double)(-dt * 12.0F));
         this.top = this.top < 0.0F ? topTarget : this.top + (topTarget - this.top) * k;
         float y = this.top - (1.0F - easeOut(this.alpha)) * 10.0F;
         boxesDrawn(
            cfg.barPosition == SkyLyricsConfig.BarPosition.BOTTOM
               ? TopBarLayout.barBox((float)g.guiWidth(), cfg.barSize, fit.pill(), clockW, fit.clock(), statsW, fit.stats(), this.top)
               : null,
            cfg.barPosition == SkyLyricsConfig.BarPosition.BOTTOM
               ? null
               : TopBarLayout.topBarBox((float)g.guiWidth(), cfg.barSize, fit.pill(), clockW, fit.clock(), statsW, fit.stats(), this.top),
            now
         );
         float barSize = cfg.barSize;
         g.pose().pushMatrix();

         try {
            float pivotY = TopBarLayout.pivotY(cfg.barPosition == SkyLyricsConfig.BarPosition.BOTTOM, y);
            this.clipSize = barSize;
            this.clipPivotY = pivotY;
            this.clipGuiWidth = (float)g.guiWidth();
            g.pose().translate((1.0F - barSize) * (float)g.guiWidth() / 2.0F, (1.0F - barSize) * pivotY);
            g.pose().scale(barSize, barSize);
            this.drawPill(g, mc, x, y, now, dt);
            float midY = y + 9.666667F;
            if (fit.clock()) {
               text(g, font, visual(clock, clockStyle), x - 11.0F - clockW, midY, clockScale, fade(this.alpha, 15790320), true);
            }

            if (fit.stats()) {
               this.drawStats(g, mc, font, style, textScale, x + this.width + 10.0F, midY);
            }

            this.drawText(g, font, style, textScale, x, midY, now, dt);
         } finally {
            g.pose().popMatrix();
         }
      }
   }

   private NowPlayingHud.Sizes sizes(Minecraft mc, SkyLyricsConfig cfg, int guiWidth) {
      return this.sizes(mc.font, cfg, guiWidth);
   }

   private NowPlayingHud.Sizes sizes(Font font, SkyLyricsConfig cfg, int guiWidth) {
      String clock = cfg.barClock ? this.clock() : "";
      Object language = Language.getInstance();
      long reloads = LyricsFont.reloadCount();
      NowPlayingHud.Sizes kept = this.sized;
      if (kept != null
         && font == this.sizedFont
         && language == this.sizedLanguage
         && reloads == this.sizedReloads
         && clock.equals(this.sizedClock)
         && cfg.smoothFont == this.sizedSmooth
         && cfg.barPing == this.sizedPing
         && cfg.barStats == this.sizedStats
         && guiWidth == this.sizedGuiWidth
         && Float.compare(cfg.barSize, this.sizedBarSize) == 0) {
         return kept;
      } else {
         Style style = LyricsFont.base(cfg);
         float textScale = cfg.smoothFont ? 0.75F : 1.0F;
         Style clockStyle = cfg.smoothFont ? CLOCK_SMOOTH : CLOCK_PIXEL;
         float clockScale = cfg.smoothFont ? 0.85F : 1.0F;
         float clockW = clock.isEmpty() ? 0.0F : LyricsFont.cachedWidth(font, clockStyle, clock) * clockScale;
         float statsW = this.statsWidth(cfg, font, style, textScale);
         NowPlayingHud.Sizes made = new NowPlayingHud.Sizes(
            style, textScale, clockStyle, clockScale, clock, clockW, statsW, TopBarLayout.fit((float)guiWidth, cfg.barSize, clockW, statsW)
         );
         this.sized = made;
         this.sizedFont = font;
         this.sizedLanguage = language;
         this.sizedReloads = reloads;
         this.sizedClock = clock;
         this.sizedSmooth = cfg.smoothFont;
         this.sizedPing = cfg.barPing;
         this.sizedStats = cfg.barStats;
         this.sizedGuiWidth = guiWidth;
         this.sizedBarSize = cfg.barSize;
         return made;
      }
   }

   private static float bottomTopNow(Minecraft mc, int guiHeight) {
      return TopBarLayout.bottomTop(guiHeight, mc.gameMode == null || mc.gameMode.canHurtPlayer(), healthTopUp(mc), actionBarShowing(mc));
   }

   private static float topClearNow(Minecraft mc, SkyLyricsConfig cfg, int guiWidth, int guiHeight, NowPlayingHud.Sizes sizes) {
      TopBarLayout.Fit fit = sizes.fit();
      float[] widest = widestTopBox(cfg, guiWidth, sizes, 0.0F);
      return Math.max(
         Math.max(
            Math.max(
               Math.max(topBelowBossBars(mc, guiHeight), effectsClear(mc, guiWidth, cfg, fit, sizes.statsW())), TopBarLayout.pauseClear(menuLessPause(mc))
            ),
            TopPanel.clearBelow(widest[0], widest[2], System.nanoTime())
         ),
         TopBarLayout.demoClear(
            mc.isDemo(), (float)guiWidth, demoTimerWidth(mc), TopBarLayout.barRight((float)guiWidth, cfg.barSize, fit.pill(), sizes.statsW(), fit.stats())
         )
      );
   }

   private static float[] widestTopBox(SkyLyricsConfig cfg, int guiWidth, NowPlayingHud.Sizes sizes, float top) {
      TopBarLayout.Fit fit = sizes.fit();
      return TopBarLayout.topBarBox((float)guiWidth, cfg.barSize, fit.pill(), sizes.clockW(), fit.clock(), sizes.statsW(), fit.stats(), top);
   }

   private static float topNow(Minecraft mc, SkyLyricsConfig cfg, int guiWidth, int guiHeight, NowPlayingHud.Sizes sizes, float[][] pinned) {
      float top = topClearNow(mc, cfg, guiWidth, guiHeight, sizes);
      return pinned.length == 0 ? top : topBelowPinned(top, widestTopBox(cfg, guiWidth, sizes, top), pinned, guiHeight);
   }

   private boolean f3HidesBar(Minecraft mc, SkyLyricsConfig cfg, GuiGraphicsExtractor g, long now, float[][] pinned) {
      if (!f3Open(mc)) {
         if (pinned.length == 0) {
            return false;
         } else {
            NowPlayingHud.Sizes sizes = this.sizes(mc, cfg, g.guiWidth());
            boolean bottom = cfg.barPosition == SkyLyricsConfig.BarPosition.BOTTOM;
            float[] box = bottom
               ? TopBarLayout.barBox(
                  (float)g.guiWidth(),
                  cfg.barSize,
                  sizes.fit().pill(),
                  sizes.clockW(),
                  sizes.fit().clock(),
                  sizes.statsW(),
                  sizes.fit().stats(),
                  bottomTopNow(mc, g.guiHeight())
               )
               : widestTopBox(cfg, g.guiWidth(), sizes, topClearNow(mc, cfg, g.guiWidth(), g.guiHeight(), sizes));
            return pinnedHides(bottom, box, pinned, g.guiHeight());
         }
      } else if (cfg.barPosition != SkyLyricsConfig.BarPosition.BOTTOM) {
         return f3Hides(false, true, null, null);
      } else {
         NowPlayingHud.Sizes sizes = this.sizes(mc, cfg, g.guiWidth());
         TopBarLayout.Fit fit = sizes.fit();
         float[] box = TopBarLayout.barBox(
            (float)g.guiWidth(), cfg.barSize, fit.pill(), sizes.clockW(), fit.clock(), sizes.statsW(), fit.stats(), bottomTopNow(mc, g.guiHeight())
         );
         return f3Hides(true, true, box, DebugText.recent(now), DebugCharts.shown(mc, g.guiWidth(), g.guiHeight()));
      }
   }

   static boolean f3Hides(boolean atBottom, boolean f3Open, @Nullable float[] barBox, @Nullable float[][] f3Lines) {
      return f3Hides(atBottom, f3Open, barBox, f3Lines, new float[0][]);
   }

   static boolean f3Hides(boolean atBottom, boolean f3Open, @Nullable float[] barBox, @Nullable float[][] f3Lines, float[][] f3Charts) {
      if (!f3Open) {
         return false;
      } else if (!atBottom || barBox == null) {
         return true;
      } else if (DebugText.covers(barBox, f3Charts)) {
         return true;
      } else {
         return f3Lines == null ? barBox[1] < 320.0F : DebugText.covers(barBox, f3Lines);
      }
   }

   static float[][] pinnedLines(Minecraft mc, long now) {
      if (!f3Open(mc) && !mc.debugEntries.getCurrentlyEnabled().isEmpty()) {
         float[][] lines = DebugText.recent(now);
         return lines == null ? NO_LINES : lines;
      } else {
         return NO_LINES;
      }
   }

   static float topBelowPinned(float top, float[] barBox, float[][] pinned, int guiHeight) {
      float clear = DebugText.clearBelow(pinned, barBox[0], barBox[2]);
      if (clear <= top) {
         return top;
      } else {
         return clear > (float)guiHeight / 3.0F ? Float.NaN : clear;
      }
   }

   static boolean pinnedHides(boolean atBottom, float[] barBox, float[][] pinned, int guiHeight) {
      return atBottom ? DebugText.covers(barBox, pinned) : Float.isNaN(topBelowPinned(barBox[1], barBox, pinned, guiHeight));
   }

   static long gameFrameNs(DeltaTracker delta) {
      return (long)(delta.getRealtimeDeltaTicks() * 5.0E7F);
   }

   private static boolean loadingScreenUp(Minecraft mc) {
      return mc.gui.overlay() != null;
   }

   static float demoTimerWidth(Minecraft mc) {
      if (!mc.isDemo()) {
         return 0.0F;
      } else {
         try {
            return (float)Math.max(
               mc.font.width(Component.translatable("demo.remainingTime", "00:00")), mc.font.width(Component.translatable("demo.demoExpired"))
            );
         } catch (RuntimeException var2) {
            return 0.0F;
         }
      }
   }

   static boolean menuLessPause(@Nullable Screen screen) {
      if (screen instanceof PauseScreen pause && !pause.showsPauseMenu()) {
         return true;
      }

      return false;
   }

   private static boolean menuLessPause(Minecraft mc) {
      return menuLessPause(mc.gui.screen());
   }

   static boolean chatOpen(Minecraft mc) {
      return mc.gui.screen() instanceof ChatScreen;
   }

   static float[] subtitleBox(Minecraft mc, int guiW, int guiH) {
      try {
         SubtitleOverlay overlay = ((GuiOverlayAccessor)mc.gui.hud).skylyrics$getSubtitleOverlay();
         List<?> shown = ((SubtitleOverlayAccessor)overlay).skylyrics$getAudibleSubtitles();
         int count = shown.size();
         if (count == 0) {
            return null;
         } else {
            int widest = 0;

            for (int i = 0; i < count; i++) {
               Component text = ((SubtitleTextAccessor)shown.get(i)).skylyrics$getText();
               widest = Math.max(widest, mc.font.width(text));
            }

            int margin = mc.font.width("<") + mc.font.width(" ") + mc.font.width(">") + mc.font.width(" ");
            return TopBarLayout.subtitleBox(guiW, guiH, count, widest, margin);
         }
      } catch (LinkageError | RuntimeException var9) {
         return TopBarLayout.subtitleBoxGuess(guiW, guiH);
      }
   }

   static float[] sidebarBox(Minecraft mc, int guiW, int guiH) {
      try {
         if (mc.level != null && mc.player != null) {
            Scoreboard scoreboard = mc.level.getScoreboard();
            Objective objective = sidebarObjective(scoreboard, mc.player.getScoreboardName());
            if (objective == null) {
               return null;
            } else {
               long now = System.nanoTime();
               float[] hit = SIDEBAR.lookup(scoreboard, objective, mc.font, guiW, guiH, now);
               return hit != null ? hit : SIDEBAR.store(measureSidebar(scoreboard, objective, mc.font::width, guiW, guiH), now);
            }
         } else {
            return null;
         }
      } catch (LinkageError | RuntimeException var8) {
         return null;
      }
   }

   static Objective sidebarObjective(Scoreboard scoreboard, String playerName) {
      Objective objective = null;
      PlayerTeam team = scoreboard.getPlayersTeam(playerName);
      if (team != null) {
         DisplaySlot slot = team.getColor().map(TeamColor::displaySlot).orElse(null);
         if (slot != null) {
            objective = scoreboard.getDisplayObjective(slot);
         }
      }

      return objective != null ? objective : scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
   }

   static float[] measureSidebar(Scoreboard scoreboard, Objective objective, ToIntFunction<FormattedText> width, int guiW, int guiH) {
      NumberFormat format = objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
      List<PlayerScoreEntry> entries = scoreboard.listPlayerScores(objective)
         .stream()
         .filter(entryx -> !entryx.isHidden())
         .sorted(Comparator.comparing(PlayerScoreEntry::value).reversed().thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER))
         .limit(15L)
         .toList();
      int[] nameW = new int[entries.size()];
      int[] scoreW = new int[entries.size()];

      for (int i = 0; i < nameW.length; i++) {
         PlayerScoreEntry entry = entries.get(i);
         nameW[i] = width.applyAsInt(PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(entry.owner()), entry.ownerName()));
         scoreW[i] = width.applyAsInt(entry.formatValue(format));
      }

      int widest = TopBarLayout.sidebarWidth(width.applyAsInt(objective.getDisplayName()), width.applyAsInt(Component.literal(": ")), nameW, scoreW);
      return TopBarLayout.sidebarBox(guiW, guiH, nameW.length, widest);
   }

   private static float effectsClear(Minecraft mc, int guiWidth, SkyLyricsConfig cfg, TopBarLayout.Fit fit, float statsW) {
      int[] counts = RecordCard.effectCounts(mc);
      if (counts[0] + counts[1] == 0) {
         return 0.0F;
      } else {
         float right = TopBarLayout.barRight((float)guiWidth, cfg.barSize, fit.pill(), statsW, fit.stats());
         return TopBarLayout.effectsClear(
            (float)guiWidth, right, counts[0], counts[1], TopBarLayout.effectRow(25, mc.isDemo()), TopBarLayout.effectRow(51, mc.isDemo())
         );
      }
   }

   static float topBelowBossBars(Minecraft mc, int guiHeight) {
      return topBelowBossBars(bossBarCount(mc), guiHeight);
   }

   static boolean f3Open(Minecraft mc) {
      return mc.debugEntries.isOverlayVisible();
   }

   static void boxesDrawn(float[] bottom, float[] top, long now) {
      bottomBox = bottom;
      topBox = top;
      bottomBoxBefore = bottomBoxAt;
      bottomBoxAt = now;
   }

   static float[] topBox() {
      return topBox(System.nanoTime());
   }

   static float[] topBox(long now) {
      return DrawnLately.drawn(now, bottomBoxAt, bottomBoxBefore) ? topBox : null;
   }

   static float[] bottomBox() {
      return bottomBox(System.nanoTime());
   }

   static float[] bottomBox(long now) {
      return DrawnLately.drawn(now, bottomBoxAt, bottomBoxBefore) ? bottomBox : null;
   }

   static float healthTopUp(Minecraft mc) {
      return mc.player == null
         ? TopBarLayout.healthTopUp(20.0F, 0.0F, 0)
         : TopBarLayout.healthTopUp(Math.max(mc.player.getMaxHealth(), mc.player.getHealth()), mc.player.getAbsorptionAmount(), mc.player.getArmorValue());
   }

   static boolean actionBarShowing(Minecraft mc) {
      try {
         GuiOverlayAccessor overlay = (GuiOverlayAccessor)mc.gui.hud;
         return actionBarShowing(overlay.skylyrics$getOverlayMessageTime(), overlay.skylyrics$getOverlayMessageString());
      } catch (LinkageError | RuntimeException var2) {
         return false;
      }
   }

   static boolean actionBarShowing(int ticksLeft, Component text) {
      return ticksLeft > 0 && text != null && actionBarShowing(ticksLeft, text.getString());
   }

   static boolean actionBarShowing(int ticksLeft, String text) {
      return ticksLeft > 0 && !text.isEmpty();
   }

   static boolean tabListShown(boolean keyDown, boolean localServer, int listedPlayers, boolean listObjective) {
      return keyDown && (!localServer || listedPlayers > 1 || listObjective);
   }

   static boolean tabListUp(Minecraft mc) {
      try {
         return mc.options.keyPlayerList.isDown() && mc.player != null && mc.level != null
            ? tabListShown(
               true,
               mc.isLocalServer(),
               mc.player.connection.getListedOnlinePlayers().size(),
               mc.level.getScoreboard().getDisplayObjective(DisplaySlot.LIST) != null
            )
            : false;
      } catch (LinkageError | RuntimeException var2) {
         return false;
      }
   }

   static int bossBarCount(Minecraft mc) {
      return ((BossHealthOverlayAccessor)mc.gui.hud.getBossOverlay()).skylyrics$getEvents().size();
   }

   static float topBelowBossBars(int count, int guiHeight) {
      int shown = 0;

      for (int y = 12; shown < count && y < guiHeight / 3; y += 19) {
         shown++;
      }

      return shown == 0 ? 5.0F : (float)(12 + 19 * (shown - 1) + 5 + 4);
   }

   private String clock() {
      return this.clock(System.currentTimeMillis());
   }

   String clock(long millis) {
      long minute = Math.floorDiv(millis, 60000L);
      Locale locale = Formats.clockLocale();
      if (minute != this.clockMinute || !locale.equals(this.clockLocale)) {
         this.clockMinute = minute;
         this.clockLocale = locale;
         this.clockText = clockText(LocalTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault()), locale);
      }

      return this.clockText;
   }

   static String clockText(LocalTime time) {
      return clockText(time, Formats.clockLocale());
   }

   private static String clockText(LocalTime time, Locale locale) {
      return DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(time).replace(' ', ' ').replace(' ', ' ');
   }

   private void drawPill(GuiGraphicsExtractor g, Minecraft mc, float x, float y, long now, float dt) {
      float a = this.alpha;
      float s = (float)mc.getWindow().getGuiScale();
      float swap = Mth.clamp((float)(now - this.swappedAt) / 1.8E8F, 0.0F, 1.0F);
      float dim = this.old == null ? 1.0F : 1.0F - 0.35F * Mth.sin((double)(swap * (float) Math.PI));
      SkyLyricsConfig cfg = SkyLyricsConfig.get();
      g.pose().pushMatrix();

      try {
         g.pose().scale(1.0F / s, 1.0F / s);
         float px = (float)Math.round(x * s);
         float py = (float)Math.round(y * s);
         float pw = (float)Math.round(this.width * s);
         float ph = (float)Math.round(19.333334F * s);
         float b = (float)Math.max(1, Math.round(0.6666667F * s));
         roundRect(g, px, py, pw, ph, ph / 2.0F, ARGB.color(Math.round(a * 255.0F), 4933221));
         roundRect(g, px + b, py + b, pw - 2.0F * b, ph - 2.0F * b, ph / 2.0F - b, ARGB.color(Math.round(a * 255.0F * cfg.barBackground), 1578275));
         int artPx = Math.round(12.0F * s);
         int artX = Math.round(px + 5.6666665F * s);
         int artY = Math.round(py + (ph - (float)artPx) / 2.0F);
         this.spinSpeed = cfg.barSpin ? TopBarLayout.spinSpeed(this.spinSpeed, this.tracker.playing(), dt) : 0.0F;
         this.spin = cfg.barSpin ? TopBarLayout.spinStep(this.spin, this.spinSpeed, 0.15F, dt, Calm.motion()) : 0.0F;
         if (cfg.barArt && this.coverShown) {
            float cx = (float)artX + (float)artPx / 2.0F;
            float cy = (float)artY + (float)artPx / 2.0F;
            g.pose().pushMatrix();
            g.pose().translate(cx, cy);
            g.pose().rotate(this.spin);
            g.pose().translate(-cx, -cy);
            g.blit(RenderPipelines.GUI_TEXTURED, AlbumArt.TEXTURE, artX, artY, 0.0F, 0.0F, artPx, artPx, 64, 64, 64, 64, ARGB.white(a * dim));
            g.pose().popMatrix();
            if (cfg.barSpin) {
               float hole = (float)Math.max(3, Math.round((float)artPx * 0.16F));
               float rim = (float)Math.max(1, Math.round(s / 2.0F));
               roundRect(
                  g,
                  cx - hole / 2.0F - rim,
                  cy - hole / 2.0F - rim,
                  hole + 2.0F * rim,
                  hole + 2.0F * rim,
                  hole / 2.0F + rim,
                  ARGB.color(Math.round(a * dim * 150.0F), 16777215)
               );
               roundRect(g, cx - hole / 2.0F, cy - hole / 2.0F, hole, hole, hole / 2.0F, ARGB.color(Math.round(a * 255.0F), 1578275));
            }
         } else if (cfg.barArt) {
            roundRect(g, (float)artX, (float)artY, (float)artPx, (float)artPx, (float)artPx / 2.0F, ARGB.color(Math.round(a * dim * 255.0F), 3812956));
         }

         float barW = 2.0F * s;
         float barGap = 1.0F * s;
         float eqX = px + pw - 20.0F * s;

         for (int i = 0; i < this.eq.length; i++) {
            float target = 0.0F;
            if (this.tracker.playing()) {
               long n = (long)((double)now / 1.0E9 * 4.0 + (double)((float)i * 0.25F));
               target = 0.15F + 0.85F * hash01(n * 31L + (long)(i * 7919));
            }

            this.eq[i] = this.eq[i] + (target - this.eq[i]) * Math.min(1.0F, dt * 16.0F);
            float bh = (float)Math.round(Math.max(barW, (2.0F + 4.6666665F * this.eq[i]) * s));
            if (cfg.barEqualiser) {
               roundRect(
                  g,
                  (float)Math.round(eqX + (float)i * (barW + barGap)),
                  (float)Math.round(py + (ph - bh) / 2.0F),
                  barW,
                  bh,
                  barW / 2.0F,
                  ARGB.color(Math.round(a * dim * 255.0F), this.accent(cfg))
               );
            }
         }

         Snapshot reading = this.shownReading;
         Track track = reading == null ? null : reading.track();
         float done = track == null ? -1.0F : TopBarLayout.progress(this.tracker.positionMs(reading), track.lengthMs());
         if (cfg.barProgress && done >= 0.0F) {
            float lx = (float)Math.round((x + 5.6666665F + 12.0F + 5.6666665F) * s);
            float lw = (float)Math.round(TopBarLayout.textRoom(this.width) * s);
            float lh = (float)Math.max(1, Math.round(0.6666667F * s));
            float ly = (float)Math.round(py + ph - 2.3333333F * s);
            roundRect(g, lx, ly, lw, lh, lh / 2.0F, ARGB.color(Math.round(a * 0.25F * 255.0F), this.accent(cfg)));
            roundRect(g, lx, ly, Math.max(lh, (float)Math.round(lw * done)), lh, lh / 2.0F, ARGB.color(Math.round(a * 255.0F), this.accent(cfg)));
         }
      } finally {
         g.pose().popMatrix();
      }

      if (cfg.barArt && !this.coverShown) {
         Font font = mc.font;
         g.pose().pushMatrix();

         try {
            g.pose().translate(x + 5.6666665F + 6.0F, y + 9.666667F);
            float noteSize = noteSize(this.guiScale, cfg.barSize);
            g.pose().scale(noteSize, noteSize);
            FormattedCharSequence note = note(Language.getInstance());
            g.text(font, note, -font.width(note) / 2, -4, noteColor(a * dim), true);
         } finally {
            g.pose().popMatrix();
         }
      }
   }

   void frameSong(boolean showing, Snapshot reading) {
      boolean kept = !showing && this.shownReading != null;
      this.shownReading = TopBarLayout.keptWhileFading(showing, this.shownReading, reading);
      if (!kept) {
         this.coverShown = this.art.hasTexture();
         this.accentShown = this.art.color();
      }
   }

   static int noteColor(float a) {
      return ARGB.color(Math.max(4, Math.round(a * 230.0F)), 16777215);
   }

   private static float hash01(long seed) {
      long z = seed * -7046029254386353131L;
      z = (z ^ z >>> 31) * -4658895280553007687L;
      return (float)((z ^ z >>> 29) >>> 40) / 1.6777216E7F;
   }

   private float statsWidth(SkyLyricsConfig cfg, Font font, Style style, float textScale) {
      float w = cfg.barPing ? 11.0F : 0.0F;
      if (cfg.barStats) {
         w += (cfg.barPing ? 5.0F : 0.0F) + LyricsFont.cachedWidth(font, style, "000 fps") * textScale;
      }

      return w;
   }

   private void drawStats(GuiGraphicsExtractor g, Minecraft mc, Font font, Style style, float textScale, float x, float midY) {
      SkyLyricsConfig cfg = SkyLyricsConfig.get();
      float a = this.alpha;
      if (cfg.barStats) {
         float tx = cfg.barPing ? x + 11.0F + 5.0F : x;
         int fps = mc.getFps();
         if (fps != this.fpsShown) {
            this.fpsShown = fps;
            this.fpsText = fps + " fps";
         }

         text(g, font, visual(this.fpsText, style), tx, midY, textScale, fade(a, 9078425), true);
      }

      if (cfg.barPing) {
         int lit = 0;
         ClientPacketListener connection = mc.getConnection();
         if (!mc.isLocalServer() && connection != null && mc.player != null) {
            PlayerInfo me = connection.getPlayerInfo(mc.player.getUUID());
            lit = TopBarLayout.signalBars(me == null ? -1 : me.getLatency());
         }

         float s = (float)mc.getWindow().getGuiScale();
         g.pose().pushMatrix();

         try {
            g.pose().scale(1.0F / s, 1.0F / s);
            float barW = (float)Math.round(2.0F * s);
            float pitch = 3.0F * s;
            float bottom = (float)Math.round((midY + 3.8F) * s);

            for (int i = 0; i < SIGNAL_H.length; i++) {
               float h = Math.max(barW, (float)Math.round(SIGNAL_H[i] * s));
               int color = i < lit ? this.accent(cfg) : 5127266;
               roundRect(g, (float)Math.round(x * s + (float)i * pitch), bottom - h, barW, h, barW / 2.0F, ARGB.color(Math.round(a * 255.0F), color));
            }
         } finally {
            g.pose().popMatrix();
         }
      }
   }

   private void drawText(GuiGraphicsExtractor g, Font font, Style style, float scale, float x, float midY, long now, float dt) {
      float tx = x + 5.6666665F + 12.0F + 5.6666665F;
      float room = TopBarLayout.textRoom(this.width);
      float p = Mth.clamp((float)(now - this.swappedAt) / 1.8E8F, 0.0F, 1.0F);
      int clipLeft = TopBarLayout.textClipLeft(x);
      int clipRight = TopBarLayout.textClipRight(x, this.width, clipLeft, this.clipSize, this.clipGuiWidth);
      int clipTop = Math.round(midY - 9.666667F) + 1;
      int clipBottom = Math.round(midY + 9.666667F) - 1;
      this.textClipLeft = clipLeft;
      this.textClipRight = clipRight;
      boolean clipped = ClipBox.open(g, clipLeft, clipTop, clipRight, clipBottom);
      if (clipped) {
         try {
            if (this.old != null && p < 1.0F) {
               this.drawContent(g, font, style, scale, this.old, tx, midY, room, this.alpha * (1.0F - p), false, dt);
            } else {
               this.old = null;
            }

            if (this.content != null) {
               this.drawContent(g, font, style, scale, this.content, tx, midY, room, this.alpha * (this.old == null ? 1.0F : p), true, dt);
            }
         } finally {
            g.disableScissor();
         }
      }
   }

   private void drawContent(
      GuiGraphicsExtractor g, Font font, Style style, float scale, NowPlayingHud.Content c, float x, float midY, float room, float a, boolean live, float dt
   ) {
      if (!(a <= 0.02F)) {
         if (!c.lyric()) {
            float limit = room / scale;
            NowPlayingHud.TitleCut cut = titleCut(font, style, c.text(), c.sub(), limit);
            text(g, font, style, cut.title(), x, midY, scale, fade(a, 16578815));
            if (cut.sub() != null) {
               text(g, font, style, cut.sub(), x + cut.used() * scale, midY, scale, fade(a, 9209758));
            }
         } else {
            this.drawLyric(g, font, style, scale, c, x, midY, room, a, live, dt);
         }
      }
   }

   private void drawLyric(
      GuiGraphicsExtractor g, Font font, Style style, float scale, NowPlayingHud.Content c, float x, float midY, float room, float a, boolean live, float dt
   ) {
      NowPlayingHud.Laid lay = this.laid(font, style, scale, c.text());
      LineLayout words = lay.layout();
      int n = words.size();
      if (n != 0) {
         boolean rtl = words.rtl;
         float total = words.extent;
         boolean probe = BarProbe.begin(live);
         int current = 0;

         for (int i = 0; i < n; i++) {
            if (words.sung(i, c.sung())) {
               current = i;
            }
         }

         int prev = Math.max(0, current - 1);
         float wordGap = words.gap;
         float pad = TopBarLayout.highlightPad(wordGap);
         float target = TopBarLayout.lineShift(total, words.x[current], words.x[current] + words.w[current], room, pad);
         float k = 1.0F - (float)Math.exp((double)(-dt * 5.0F));
         float shift;
         if (live) {
            this.scroll = this.scroll + (target - this.scroll) * k;
            shift = this.scroll;
         } else {
            shift = this.oldScroll;
         }

         float start;
         if (rtl) {
            start = (total + pad > room ? x + room - pad : x + total) + shift;
         } else {
            start = x - shift;
         }

         if (probe) {
            BarProbe.line(c.text(), rtl, scale, start, shift, pad, wordGap, total, g);
            BarProbe.clip(this.textClipLeft, this.textClipRight);
         }

         if (live) {
            float left = Math.min(words.x[prev], words.x[current]);
            float right = Math.max(words.x[prev] + words.w[prev], words.x[current] + words.w[current]);
            if (this.hlRight < 0.0F) {
               this.hlLeft = words.x[0];
               this.hlRight = this.hlLeft + 2.5F;
            }

            float hk = 1.0F - (float)Math.exp((double)(-dt * 18.0F));
            this.hlLeft = this.hlLeft + (left - this.hlLeft) * hk;
            this.hlRight = this.hlRight + (right - this.hlRight) * hk;
            float x0 = rtl ? start - this.hlRight : start + this.hlLeft;
            float hw = this.hlRight - this.hlLeft;
            if (probe) {
               BarProbe.highlight(current, left, right, this.hlLeft, this.hlRight, x0);
            }

            roundRectGui(
               g, x0 - pad, midY - 6.0F, hw + 2.0F * pad, 12.0F, 3.0F, ARGB.color(Math.round(a * 255.0F), highlight(this.accent(SkyLyricsConfig.get())))
            );
         }

         int sung = fade(a, 16578815);
         int upcoming = fade(a, 9209758);

         for (int ix = 0; ix < n; ix++) {
            int color = live && words.sung(ix, c.sung()) ? sung : upcoming;
            float wx = rtl ? start - words.x[ix] - words.w[ix] : start + words.x[ix];
            if (probe) {
               BarProbe.word(font, style, words.texts[ix], rtl, words.x[ix], words.w[ix], wx, scale);
            }

            text(g, font, lay.seqs()[ix], wx, midY, scale, color);
         }

         if (probe) {
            BarProbe.end();
         }
      }
   }

   private static NowPlayingHud.TitleCut titleCut(Font font, Style style, String title, String sub, float limit) {
      Language language = Language.getInstance();
      long reloads = LyricsFont.reloadCount();
      NowPlayingHud.TitleProbe probe = TITLE_PROBE;
      probe.set(font, style, title, sub, titleRoom(limit), clipRoom(limit), language, reloads);
      NowPlayingHud.TitleCut known = TITLES.find(probe);
      if (known != null) {
         return known;
      } else {
         NowPlayingHud.TitleKey key = new NowPlayingHud.TitleKey(font, style, title, sub, titleRoom(limit), clipRoom(limit), language, reloads);
         NowPlayingHud.TitleCut made = cutTitle(key);
         TITLES.put(key, made);
         return made;
      }
   }

   private static NowPlayingHud.TitleCut cutTitle(NowPlayingHud.TitleKey k) {
      Font f = (Font)k.font();
      float room = (float)k.limit();
      String t = LyricsFont.cachedWidth(f, k.style(), k.title()) <= room ? k.title() : clip(f, k.style(), k.title(), (float)k.floor());
      float used = LyricsFont.cachedWidth(f, k.style(), t);
      String s = null;
      if (!k.sub().isEmpty()) {
         String dotted = dotted(k.sub());
         if (subFits(used, room, LyricsFont.cachedWidth(f, k.style(), dotted))) {
            s = clip(f, k.style(), dotted, room - used);
         }
      }

      return new NowPlayingHud.TitleCut(t, used, s);
   }

   static boolean subFits(float used, float room, float subW) {
      return used + subW <= room || used < room - 30.0F;
   }

   static int clipRoom(float maxW) {
      return (int)Math.floor((double)maxW);
   }

   static int titleRoom(float limit) {
      return (int)Math.ceil((double)limit);
   }

   static String dotted(String sub) {
      return DOTTED.get(sub, x -> "\u200e  ·  \u2068" + x + "\u2069");
   }

   private static float wordGap(Font font, Style style, float scale) {
      return LyricsFont.width(font, style, " ") * scale + 0.6F;
   }

   private NowPlayingHud.Laid laid(Font font, Style style, float scale, String text) {
      Language language = Language.getInstance();
      long reloads = LyricsFont.reloadCount();
      NowPlayingHud.LineProbe probe = this.lineProbe;
      probe.set(text, font, style, scale, language, this.guiScale, reloads);
      NowPlayingHud.Laid known = this.laid.find(probe);
      if (known != null) {
         return known;
      } else {
         LineKey key = new LineKey(text, font, style, scale, language, this.guiScale, reloads);
         NowPlayingHud.Laid made = lay(key);
         this.laid.put(key, made);
         return made;
      }
   }

   private static NowPlayingHud.Laid lay(LineKey k) {
      Font font = (Font)k.font();
      Style style = (Style)k.style();
      LineLayout layout = LineLayout.build(k.text(), k.scale(), wordGap(font, style, k.scale()), (piece, rtl) -> wordWidth(font, style, piece, rtl));
      FormattedCharSequence[] seqs = new FormattedCharSequence[layout.size()];

      for (int i = 0; i < seqs.length; i++) {
         seqs[i] = wordSeq(layout.texts[i], layout.rtl, style);
      }

      return new NowPlayingHud.Laid(layout, seqs);
   }

   private static void text(GuiGraphicsExtractor g, Font font, Style style, String text, float x, float midY, float scale, int color) {
      text(g, font, visual(text, style), x, midY, scale, color);
   }

   static FormattedCharSequence visual(String text, Style style) {
      Language language = Language.getInstance();
      NowPlayingHud.VisualKey probe = VISUAL_PROBE;
      probe.text = text;
      probe.style = style;
      probe.language = language;
      FormattedCharSequence known = VISUAL.find(probe);
      if (known != null) {
         return known;
      } else {
         FormattedCharSequence made = LyricsFont.dropMarks(language.getVisualOrder(FormattedText.of(text, style)));
         VISUAL.put(new NowPlayingHud.VisualKey(text, style, language), made);
         return made;
      }
   }

   private static void text(GuiGraphicsExtractor g, Font font, FormattedCharSequence seq, float x, float midY, float scale, int color) {
      text(g, font, seq, x, midY, scale, color, false);
   }

   private static void text(GuiGraphicsExtractor g, Font font, FormattedCharSequence seq, float x, float midY, float scale, int color, boolean shadow) {
      g.pose().pushMatrix();

      try {
         g.pose().translate(x, midY);
         g.pose().scale(scale, scale);
         if (BarProbe.on()) {
            BarProbe.wordPose(g);
         }

         g.text(font, seq, 0, -4, color, shadow);
      } finally {
         g.pose().popMatrix();
      }
   }

   private static float wordWidth(Font font, Style style, String text, boolean lineRtl) {
      return TopBarWords.vanilla(text) ? font.getSplitter().stringWidth(visual(text, style)) : LyricsFont.width(font, style, TopBarWords.shown(text, lineRtl));
   }

   static FormattedCharSequence wordSeq(String text, boolean lineRtl, Style style) {
      if (TopBarWords.vanilla(text)) {
         return visual(text, style);
      } else {
         String shown = TopBarWords.shown(text, lineRtl);
         return sink -> {
            int i = 0;

            for (int v = 0; i < shown.length(); v++) {
               int cp = shown.codePointAt(i);
               if (!sink.accept(v, style, cp)) {
                  return false;
               }

               i += Character.charCount(cp);
            }

            return true;
         };
      }
   }

   private static int fade(float a, int rgb) {
      return ARGB.color(Math.max(4, Math.round(a * 255.0F)), rgb);
   }

   static int highlight(int accent) {
      return Contrast.deepen(accent, 16578815, 3.0);
   }

   int accent(SkyLyricsConfig cfg) {
      return switch (cfg.barAccent) {
         case ALBUM -> this.accentShown;
         case LYRICS -> SkyLyricsClient.get().renderer().color();
         case FIXED -> cfg.barAccentColor;
      };
   }

   @Nullable
   String singingNow(SkyLyricsConfig cfg) {
      NowPlayingHud.Content line = this.currentLine(cfg, this.lyricsNow());
      return line == null ? null : line.text();
   }

   float singingThrough(SkyLyricsConfig cfg) {
      NowPlayingHud.Content line = this.currentLine(cfg, this.lyricsNow());
      return line == null ? 0.0F : line.through();
   }

   @Nullable
   String singingNeighbour(SkyLyricsConfig cfg, int delta) {
      Lyrics lyrics = this.lyricsNow();
      if (lyrics.synced() && !lyrics.isEmpty()) {
         long time = this.lyricsTime(cfg);
         int i = lyrics.indexAt(time);
         if (i < lyrics.lines().size() && (i < 0 || time <= lyrics.lineEnd(i) + 1500L || lyrics.get(i).isBreak())) {
            int j = i < 0 ? (delta > 0 ? delta - 1 : -1) : i + delta;
            if (j >= 0 && j < lyrics.lines().size()) {
               LyricLine line = lyrics.get(j);
               int slot = delta < 0 ? 0 : 1;
               if (line == this.neighbourLine[slot] && cfg.uppercase == this.neighbourUpper[slot]) {
                  return this.neighbourText[slot];
               } else {
                  String made = neighbourText(line, cfg.uppercase);
                  this.neighbourLine[slot] = line;
                  this.neighbourUpper[slot] = cfg.uppercase;
                  this.neighbourText[slot] = made;
                  return made;
               }
            } else {
               return null;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   @Nullable
   private static String neighbourText(LyricLine line, boolean uppercase) {
      String raw = line.text();
      return !line.isBreak() && !raw.isBlank() ? (uppercase ? WorldWords.capitals(raw) : raw).strip() : null;
   }

   private long lyricsTime(SkyLyricsConfig cfg) {
      Snapshot now = this.tracker.snapshot();
      return LyricsRenderer.songTime(this.tracker.positionMs(now), cfg, now.track());
   }

   static boolean singing(Lyrics lyrics, long time) {
      return lyrics.synced() && !lyrics.isEmpty() ? lyrics.indexAt(time) >= 0 && time <= lyrics.get(lyrics.lines().size() - 1).timeMs() + 8000L : false;
   }

   private Lyrics lyricsNow() {
      return this.service.snapshot().forSong(this.tracker.track()).lyrics();
   }

   @Nullable
   private NowPlayingHud.Content currentLine(SkyLyricsConfig cfg, Lyrics lyrics) {
      if (lyrics.synced() && !lyrics.isEmpty()) {
         long time = this.lyricsTime(cfg);
         if (this.lineKept && lyrics == this.lineLyrics && time == this.lineTime && cfg.karaoke == this.lineKaraoke && cfg.uppercase == this.lineUpper) {
            return this.lineMade;
         } else {
            NowPlayingHud.Content made = this.lineAt(cfg, lyrics, time);
            this.lineKept = true;
            this.lineLyrics = lyrics;
            this.lineTime = time;
            this.lineKaraoke = cfg.karaoke;
            this.lineUpper = cfg.uppercase;
            this.lineMade = made;
            return made;
         }
      } else {
         return null;
      }
   }

   @Nullable
   private NowPlayingHud.Content lineAt(SkyLyricsConfig cfg, Lyrics lyrics, long time) {
      int i = lyrics.sungIndexAt(time);
      if (i < 0) {
         return null;
      } else {
         LyricLine line = lyrics.get(i);
         if (!line.isBreak() && !line.text().isBlank()) {
            long end = lyrics.sungEnd(i);
            float through = Mth.clamp((float)(time - line.timeMs()) / (float)Math.max(1L, end - line.timeMs()), 0.0F, 1.0F);
            float sung = cfg.karaoke ? through : 1.0F;
            NowPlayingHud.LineText shown = this.lineText;
            if (shown == null || shown.source().index() != i || !shown.source().line().equals(line) || shown.source().uppercase() != cfg.uppercase) {
               String text = cfg.uppercase ? WorldWords.capitals(line.text()) : line.text();
               shown = new NowPlayingHud.LineText(new NowPlayingHud.LineSource(i, line, cfg.uppercase), "L" + i + text, text.strip());
               this.lineText = shown;
            }

            return new NowPlayingHud.Content(shown.key(), true, shown.text(), "", sung, through);
         } else {
            return null;
         }
      }
   }

   private NowPlayingHud.Content songInfo(Track track, LyricsService.State state) {
      String player = this.tracker.sourceName();
      Object language = Language.getInstance();
      boolean demo = SkyLyricsConfig.get().demoMode;
      NowPlayingHud.Content kept = this.songContent;
      NowPlayingHud.SongSource was = this.songSource;
      if (kept != null
         && was != null
         && Objects.equals(was.title(), track.title())
         && Objects.equals(was.artist(), track.artist())
         && Objects.equals(was.source(), player)
         && was.state() == state
         && Objects.equals(was.language(), language)
         && was.demo() == demo) {
         return kept;
      } else {
         NowPlayingHud.SongSource source = new NowPlayingHud.SongSource(track.title(), track.artist(), player, state, language, demo);
         NowPlayingHud.Content made = this.buildSongInfo(track, state, source.demo());
         this.songSource = source;
         this.songContent = made;
         return made;
      }
   }

   static String subText(String base, String status, String demoMark) {
      StringBuilder sb = new StringBuilder(base);

      for (String part : new String[]{status, demoMark}) {
         if (!part.isEmpty()) {
            sb.append(sb.length() == 0 ? "" : "  ·  ").append(part);
         }
      }

      return sb.toString();
   }

   private NowPlayingHud.Content buildSongInfo(Track track, LyricsService.State state, boolean demo) {
      String sub = track.artist().isEmpty() ? this.tracker.sourceName() : track.artist();

      String status = switch (state) {
         case LOADING -> Tr.t("finding lyrics…");
         case NOT_FOUND -> Tr.t("no lyrics");
         case ERROR -> Tr.t("lyrics sites unreachable");
         default -> "";
      };
      sub = subText(sub, status, demo ? Tr.t("Demo") : "");
      String title = track.title().isEmpty() ? Tr.t("Unknown song") : track.title();
      return new NowPlayingHud.Content("S" + title + "\n" + sub, false, title, sub, 1.0F, 1.0F);
   }

   private float contentWidth(Font font, Style style, float scale, NowPlayingHud.Content c) {
      if (c.lyric()) {
         return this.laid(font, style, scale, c.text()).layout().extent;
      } else {
         float w = LyricsFont.cachedWidth(font, style, c.text());
         if (!c.sub().isEmpty()) {
            w += LyricsFont.cachedWidth(font, style, dotted(c.sub()));
         }

         return w * scale;
      }
   }

   static boolean isRtl(String text) {
      for (int i = 0; i < text.length(); i++) {
         byte d = Character.getDirectionality(text.charAt(i));
         if (d == 1 || d == 2) {
            return true;
         }

         if (d == 0) {
            return false;
         }
      }

      return false;
   }

   static String clip(Font font, Style style, String text, float maxW) {
      if (LyricsFont.cachedWidth(font, style, text) <= maxW) {
         return text;
      } else {
         int room = clipRoom(maxW);
         Language language = Language.getInstance();
         long reloads = LyricsFont.reloadCount();
         CLIP_PROBE.set(font, style, text, room, language, reloads);
         String known = CLIPS.find(CLIP_PROBE);
         if (known != null) {
            return known;
         } else {
            String made = cut(font, style, text, room);
            CLIPS.put(new NowPlayingHud.ClipKey(font, style, text, room, language, reloads), made);
            return made;
         }
      }
   }

   private static String cut(Font font, Style style, String text, int maxW) {
      return cut(font.getSplitter(), style, text, maxW);
   }

   static String cut(StringSplitter splitter, Style style, String text, int maxW) {
      float room = (float)maxW - LyricsFont.drawnWidth(splitter, style, "…");
      return TextCut.prefix(text, t -> LyricsFont.drawnWidth(splitter, style, t) <= room).stripTrailing() + "…";
   }

   static void roundRectGui(GuiGraphicsExtractor g, float x, float y, float w, float h, float r, int color) {
      float s = (float)Minecraft.getInstance().getWindow().getGuiScale();
      String before = BarProbe.on() ? BarProbe.pose(g) : null;
      g.pose().pushMatrix();

      try {
         g.pose().scale(1.0F / s, 1.0F / s);
         if (before != null) {
            BarProbe.box(x, w, before, BarProbe.pose(g));
         }

         roundRect(g, x * s, y * s, w * s, h * s, r * s, color);
      } finally {
         g.pose().popMatrix();
      }
   }

   static void roundRect(GuiGraphicsExtractor g, float x, float y, float w, float h, float r, int color) {
      RoundRect.draw(g, x, y, w, h, r, color);
   }

   private static float easeOut(float t) {
      return 1.0F - (1.0F - t) * (1.0F - t);
   }

   private static float easeOutCubic(float t) {
      float u = 1.0F - t;
      return 1.0F - u * u * u;
   }

   private static final class ClipKey {
      Object font;
      Style style;
      String str;
      int maxW;
      Object language;
      long reloads;

      ClipKey(Object font, Style style, String str, int maxW, Object language, long reloads) {
         this.set(font, style, str, maxW, language, reloads);
      }

      void set(Object font, Style style, String str, int maxW, Object language, long reloads) {
         this.font = font;
         this.style = style;
         this.str = str;
         this.maxW = maxW;
         this.language = language;
         this.reloads = reloads;
      }

      @Override
      public boolean equals(Object o) {
         if (o instanceof NowPlayingHud.ClipKey k
            && Objects.equals(this.font, k.font)
            && this.style.equals(k.style)
            && this.str.equals(k.str)
            && this.maxW == k.maxW
            && Objects.equals(this.language, k.language)
            && this.reloads == k.reloads) {
            return true;
         }

         return false;
      }

      @Override
      public int hashCode() {
         return 31 * (31 * this.str.hashCode() + this.maxW) + Long.hashCode(this.reloads);
      }
   }

   private static record Content(String key, boolean lyric, String text, String sub, float sung, float through) {
   }

   private static record Laid(LineLayout layout, FormattedCharSequence[] seqs) {
   }

   private static final class LineProbe {
      private String text = "";
      private Object font;
      private Object style;
      private Object language;
      private float scale;
      private double guiScale;
      private long reloads;

      void set(String text, Object font, Object style, float scale, Object language, double guiScale, long reloads) {
         this.text = text;
         this.font = font;
         this.style = style;
         this.scale = scale;
         this.language = language;
         this.guiScale = guiScale;
         this.reloads = reloads;
      }

      @Override
      public boolean equals(Object o) {
         if (o instanceof LineKey k
            && this.text.equals(k.text())
            && Objects.equals(this.font, k.font())
            && Objects.equals(this.style, k.style())
            && Float.compare(this.scale, k.scale()) == 0
            && Objects.equals(this.language, k.language())
            && Double.compare(this.guiScale, k.guiScale()) == 0
            && this.reloads == k.reloads()) {
            return true;
         }

         return false;
      }

      @Override
      public int hashCode() {
         return this.text.hashCode();
      }
   }

   private static record LineSource(int index, LyricLine line, boolean uppercase) {
   }

   private static record LineText(NowPlayingHud.LineSource source, String key, String text) {
   }

   static final class SidebarCache {
      private static final long MAX_AGE_NANOS = 1000000000L;
      private long signature;
      private long storedAt;
      private float[] box;
      private long pending;
      int measures;

      float[] lookup(Scoreboard scoreboard, Objective objective, Object font, int guiW, int guiH, long now) {
         long sig = signature(scoreboard, objective, font, guiW, guiH);
         this.pending = sig;
         return this.box != null && sig == this.signature && now - this.storedAt < 1000000000L ? this.box : null;
      }

      float[] store(float[] measured, long now) {
         this.box = measured;
         this.signature = this.pending;
         this.storedAt = now;
         this.measures++;
         return measured;
      }

      private static long mix(long h, int v) {
         return (h ^ (long)v) * -7046029254386353131L + (h >>> 29);
      }

      private static long signature(Scoreboard scoreboard, Objective objective, Object font, int guiW, int guiH) {
         long h = mix(mix(mix(1L, System.identityHashCode(objective)), System.identityHashCode(font)), guiW * 31 + guiH);
         h = mix(h, objective.getDisplayName().hashCode());
         h = mix(h, Objects.hashCode(objective.numberFormat()));
         long entries = 0L;
         int count = 0;

         for (PlayerScoreEntry entry : scoreboard.listPlayerScores(objective)) {
            if (!entry.isHidden()) {
               PlayerTeam team = scoreboard.getPlayersTeam(entry.owner());
               long e = mix(
                  mix(mix(mix(7L, entry.owner().hashCode()), entry.value()), Objects.hashCode(entry.display())), Objects.hashCode(entry.numberFormatOverride())
               );
               if (team != null) {
                  e = mix(mix(e, team.getPlayerPrefix().hashCode()), team.getPlayerSuffix().hashCode());
               }

               entries += e;
               count++;
            }
         }

         return mix(mix(h, count), (int)(entries ^ entries >>> 32));
      }
   }

   private static record Sizes(Style style, float textScale, Style clockStyle, float clockScale, String clock, float clockW, float statsW, TopBarLayout.Fit fit) {
   }

   private static record SongSource(String title, String artist, String source, LyricsService.State state, Object language, boolean demo) {
   }

   private static record TitleCut(String title, float used, @Nullable String sub) {
   }

   private static record TitleKey(Object font, Style style, String title, String sub, int limit, int floor, Object language, long reloads) {
   }

   private static final class TitleProbe {
      private Object font;
      private Object style;
      private Object language;
      private String title = "";
      private String sub = "";
      private int limit;
      private int floor;
      private long reloads;

      void set(Object font, Style style, String title, String sub, int limit, int floor, Object language, long reloads) {
         this.font = font;
         this.style = style;
         this.title = title;
         this.sub = sub;
         this.limit = limit;
         this.floor = floor;
         this.language = language;
         this.reloads = reloads;
      }

      @Override
      public boolean equals(Object o) {
         if (o instanceof NowPlayingHud.TitleKey k
            && Objects.equals(this.font, k.font())
            && Objects.equals(this.style, k.style())
            && this.title.equals(k.title())
            && this.sub.equals(k.sub())
            && this.limit == k.limit()
            && this.floor == k.floor()
            && Objects.equals(this.language, k.language())
            && this.reloads == k.reloads()) {
            return true;
         }

         return false;
      }

      @Override
      public int hashCode() {
         return this.title.hashCode();
      }
   }

   private static final class VisualKey {
      String text;
      Style style;
      Object language;

      VisualKey(String text, Style style, Object language) {
         this.text = text;
         this.style = style;
         this.language = language;
      }

      @Override
      public boolean equals(Object o) {
         if (o instanceof NowPlayingHud.VisualKey k && this.text.equals(k.text) && this.style.equals(k.style) && Objects.equals(this.language, k.language)) {
            return true;
         }

         return false;
      }

      @Override
      public int hashCode() {
         return this.text.hashCode();
      }
   }
}
