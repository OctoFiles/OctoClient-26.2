package dev.beli.skylyrics.render;

import com.ibm.icu.lang.UCharacter;
import com.ibm.icu.text.ArabicShaping;
import com.ibm.icu.text.ArabicShapingException;
import com.mojang.blaze3d.platform.Monitor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import dev.beli.skylyrics.Tr;
import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.beli.skylyrics.gui.ToastTime;
import dev.beli.skylyrics.lyrics.LyricLine;
import dev.beli.skylyrics.lyrics.Lyrics;
import dev.beli.skylyrics.lyrics.LyricsService;
import dev.beli.skylyrics.media.MediaTracker;
import dev.beli.skylyrics.media.Snapshot;
import dev.beli.skylyrics.media.TitleCleaner;
import dev.beli.skylyrics.media.Track;
import dev.beli.skylyrics.util.Guard;
import dev.beli.skylyrics.util.TextCut;
import java.awt.Color;
import java.lang.Character.UnicodeBlock;
import java.lang.Character.UnicodeScript;
import java.text.Bidi;
import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import java.util.function.ToDoubleFunction;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;

public final class LyricsRenderer {
   private static final float DEG = (float) (Math.PI / 180.0);
   static final long ANIM_NS = 450000000L;
   static final float SLIDE_PART = 0.35F;
   public static final long LEAD_MS = 150L;
   private static final int GLOW_INNER = 6;
   private static final int GLOW_OUTER = 4;
   private static final int GLOW_LIGHT = 3;
   private static final long WORLD_LINGER_MS = 450L;
   static final long STALE_AFTER_MS = 1500L;
   static final long STALE_FADE_MS = 400L;
   static final int MIN_TEXT_ALPHA = 4;
   static final long SEEK_BACK_MS = 400L;
   static final long SEEK_BACK_UNASKED_MS = 1500L;
   static final long SEEK_WINDOW_NANOS = 3000000000L;
   private static final float ROW_H = 10.0F;
   private static final float MENU_ROWS = 36.0F;
   private static final float MENU_MAX_SCALE = 1.5F;
   private static final float MENU_MIN_SCALE = 0.55F;
   private static final float MENU_WRAP = 260.0F;
   private static final float SECONDARY = 0.7F;
   static final float GAP = 5.0F;
   private static final String DOTS = "♪  ♪  ♪";
   private static final float ARC_SIZE = 0.7F;
   static final long ARC_LEAVE_NS = 230000000L;
   private static final float ARC_LEAVE_RISE = 7.4F;
   private static final float ARC_APPEAR_RISE = 2.6F;
   private static final long ARC_WORD_FADE_MS = 300L;
   private static final long ARC_WORD_DELAY_MS = 100L;
   private static final long ARC_LEAVE_RAMP_MS = 80L;
   private static final long ARC_CURRENT_MS = 250L;
   private static final float CURRENT_WHITE = 0.3F;
   private static final float ARC_SIDE = 6.0F;
   private static final float ARC_ABOVE_MIN = 5.0F;
   private static final float ARC_ABOVE_MAX = 8.0F;
   private static final int SALT_SIDE = 101;
   private static final int SALT_UP = 102;
   static final float ARC_LOST_YAW = 35.0F;
   static final float ARC_LOST_PITCH = 25.0F;
   private static final long ARC_LOST_NS = 1000000000L;
   private static final long ARC_ARRIVE_NS = 300000000L;
   private static final float DEPTH_DOWN = 1.05F;
   private static final float DEPTH_UP = 0.5F;
   private static final float DEPTH_DARK_NIGHT = 0.66F;
   private static final float DEPTH_DARK_DAY = 0.45F;
   private static final float DEPTH_SATURATION = 1.55F;
   private static final float NEXT_ALPHA_MIN = 0.3F;
   private static final float NEXT_ALPHA_MAX = 0.6F;
   private static final float NEXT_SCALE = 0.75F;
   private static final float DEPTH_LIGHT = 1.035F;
   private static final float LAYER_STEP = 0.35F;
   private final MediaTracker tracker;
   private final LyricsService service;
   private final AlbumArt art;
   private long lastFrame;
   private final FrameBudget budget = new FrameBudget();
   private boolean wasReloading;
   private static final long GAP_FORGIVE_NS = 1000000000L;
   private boolean light;
   private float visibility;
   private float daylight;
   private float sunlight;
   private float backdrop;
   private boolean hasLyrics;
   private float anchorYaw = Float.NaN;
   private float anchorPitch;
   private boolean following;
   private float cr = -1.0F;
   private float cg;
   private float cb;
   private Lyrics shown = Lyrics.NONE;
   private Lyrics capsOf = Lyrics.NONE;
   private String[] capsFrom = new String[0];
   private String[] caps = new String[0];
   private long frozenTime;
   private final LineClock clock = new LineClock();
   private final Map<String, List<String>> wrapCache = new HashMap<>();
   private final Map<String, List<String>> romajiRowCache = new HashMap<>();
   private final Map<String, List<String>> arcRomajiRowCache = new HashMap<>();
   private final Map<String, LyricsRenderer.LineInfo> romajiInfoCache = new HashMap<>();
   private final Map<String, float[]> offsetCache = new HashMap<>();
   private final Map<String, float[]> offsetCacheRtl = new HashMap<>();
   private final Map<String, LyricsRenderer.LineInfo> infoCache = new HashMap<>();
   private final LyricsRenderer.ColorStyles colors = new LyricsRenderer.ColorStyles();
   private float[] scratchReveal = new float[64];
   private float[] scratchFlare = new float[64];
   private float[] scratchSpread = new float[65];
   private final LangText instrumentalText = new LangText(() -> Tr.t("♪  Instrumental  ♪"));
   private float wrapCacheWidth;
   private float arcFitRoom = Float.POSITIVE_INFINITY;
   private float arcViewTall = Float.POSITIVE_INFINITY;
   private double arcTanHalf = tanHalfWide(70.0, 16, 9);
   private double arcFov = 70.0;
   private Style wrapCacheStyle = Style.EMPTY;
   private float wrapCacheProbe;
   private long wrapCacheEpoch;
   @Nullable
   private LyricsRenderer.Pending pending;
   private final WorldWords worldWords = new WorldWords();
   private final SeekWatch worldSeek = new SeekWatch();
   private boolean wasDead;
   @Nullable
   private Object wordsLevel;
   @Nullable
   private Track announced;
   private final Map<String, List<LyricsRenderer.ArcSlot>> arcCache = new HashMap<>();
   private final Map<Integer, LyricsRenderer.ArcAnchor> arcAnchors = new HashMap<>();
   @Nullable
   private LyricsRenderer.ArcKey arcKey;
   private static final boolean LATE_SUBMITS_LOST = false;
   static final float FIT_SHARE = 0.85F;
   static final float MIN_WRAP = 60.0F;
   private static final long SCREEN_HZ_NS = 1000000000L;
   private float screenHz;
   private boolean screenHzRead;
   private long screenHzAt;
   private static final float MENU_PAD = 2.0F;
   static final long MENU_AWAY_NS = 500000000L;
   private long menuFrameAt;
   static final long FAST_LINE_MS = 1000L;
   static final long FLIP_SLACK_MS = 50L;
   static final long MIN_REVEAL_MS = 40L;
   static final float ARC_LOST_EDGE = 4.0F;
   static final float REACH_SLACK = 1.2F;
   static final float REACH_ROWS = 5.0F;
   static final float SKY_WRAP = 230.0F;
   static final float WORDS_BEAT = 0.06F;
   static final float WORDS_SLACK = 0.05F;
   static final long TYPE_NS = 28000000L;
   static final long INTRO_NOTES_MS = 2500L;
   static final float ROMAJI_SCALE = 0.6F;
   static final float ARC_ROMAJI_SCALE = 0.55F;
   static final float ROMAJI_ALPHA = 0.75F;
   private static final float ROMAJI_PAD = 1.5F;
   private static final float ARC_ROMAJI_PAD = 2.0F;
   private static final float ARC_HALF_ROW = 5.0F;
   private static final float ROMAJI_SWAP = 0.4F;
   private static final float WORD_STAGGER = 0.07F;
   private static final float WORD_FADE = 0.25F;
   static final float PULSE_RISE = 0.07F;
   private static final float PULSE_FALL = 0.65F;
   static final float GROW = 0.14F;
   private static final float GROW_RAMP = 1.5F;
   private static final float GLYPH_MIDDLE = 3.5F;
   private static final Map<String, int[]> RANKS = new LinkedHashMap<String, int[]>(64, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<String, int[]> eldest) {
         return this.size() > 64;
      }
   };
   private static final Map<String, int[][]> BOUNDS = new LinkedHashMap<String, int[][]>(64, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<String, int[][]> eldest) {
         return this.size() > 64;
      }
   };
   static final float BACKDROP = 0.8F;
   static final long RAINBOW_NS = 16000000000L;
   static final int NIGHT = 11772415;
   static final int TWILIGHT = 16756101;
   static final int DAY = 15923199;
   static final int[] LINE_COLORS = new int[]{16743129, 8054783, 12033279, 9240501, 16761963, 9419007};

   public static long songTime(long positionMs, SkyLyricsConfig cfg, Track track) {
      return positionMs + cfg.offsetFor(track) + 150L;
   }

   static void glowRing(LyricsRenderer.Canvas canvas, float x, float y, FormattedCharSequence haloSeq, float glow, float alpha, int halo, boolean light) {
      float strength = glow * alpha;
      int copies = glowCopies(1, strength, light);
      int glowByte = Math.round(strength * 1.28F / (float)copies * 255.0F);
      if (glowVisible(glowByte)) {
         for (int k = 0; k < copies; k++) {
            float ang = (float)k * (float) (Math.PI * 2) / (float)copies + (float) Math.PI / (float)copies;
            canvas.letters(x + Mth.cos((double)ang) * 0.85F, y + Mth.sin((double)ang) * 0.85F, haloSeq, false, glowByte << 24 | halo, 3);
         }
      }
   }

   static int glowCopies(int ring, float strength, boolean light) {
      if (light) {
         return ring == 1 ? 3 : 0;
      } else if (ring == 1) {
         return strength >= 0.4F ? 6 : 4;
      } else {
         return strength >= 0.3F ? 4 : 0;
      }
   }

   static boolean glowVisible(int alphaByte) {
      return alphaByte >= 4;
   }

   public void onLeaveWorld() {
      this.wordsLevel = null;
      this.announced = null;
      SkyEffects.forgetStars();
      WorldWords.forgetPlayers();
      Visibility.forget();
   }

   public void onJoinWorld() {
      this.announced = null;
      this.resetAnchor();
      this.arcAnchors.clear();
      Visibility.forget();
   }

   void resetAnchor() {
      this.anchorYaw = Float.NaN;
      this.following = false;
   }

   boolean anchorNeedsInit() {
      return FollowAnchor.needsInit(this.anchorYaw, this.anchorPitch);
   }

   public void swing() {
      this.worldWords.swing();
   }

   public LyricsRenderer(MediaTracker tracker, LyricsService service, AlbumArt art) {
      this.tracker = tracker;
      this.service = service;
      this.art = art;
   }

   public boolean lightEffects() {
      return this.light;
   }

   public float fps() {
      return this.budget.fps();
   }

   public boolean visible() {
      return this.visibility > 0.01F;
   }

   boolean wordsTravel() {
      return this.worldWords.carrying();
   }

   public boolean instrumental() {
      return this.shown.instrumental();
   }

   public void renderEarly(LevelRenderContext context) {
      if (ScreenLayer.shadersOn()) {
         this.guardedRender(context);
      }
   }

   public void renderLate(LevelRenderContext context) {
      if (!ScreenLayer.shadersOn()) {
         this.guardedRender(context);
      }
   }

   private void guardedRender(LevelRenderContext context) {
      Guard.run("lyrics in the world", () -> {
         Pose mark = context.poseStack().last();

         try {
            this.render(context);
         } catch (Throwable var4) {
            unwindTo(context.poseStack(), mark);
            throw var4;
         }
      });
   }

   static void unwindTo(PoseStack pose, Pose mark) {
      while (pose.last() != mark && !pose.isEmpty()) {
         pose.popPose();
      }
   }

   private void render(LevelRenderContext context) {
      this.pending = null;
      Minecraft mc = Minecraft.getInstance();
      SkyLyricsConfig cfg = SkyLyricsConfig.get();
      Camera camera = mc.gameRenderer.mainCamera();
      long now = System.nanoTime();
      float dt = this.step(mc, cfg, now);
      long time = this.takeLyrics(cfg);
      boolean want = cfg.enabled
         && this.hasLyrics
         && (!cfg.hideWithF1 || !mc.gui.hud.isHidden())
         && !Visibility.hiddenByChoice(mc, cfg, this.tracker.playing())
         && !Visibility.hidden(mc, cfg);
      this.visibility = approach(this.visibility, want ? 1.0F : 0.0F, dt * 3.0F);
      this.updateColor(cfg, dt, now, this.shown.indexAt(time));
      this.updateDaylight(mc, camera, dt);
      this.updateAnchor(cfg, camera, dt);
      this.clock.frame(this.visibility > 0.01F && !this.shown.isEmpty(), this.shown.instrumental(), this.shown.indexAt(time), now, 450000000L);
      if (this.visibility <= 0.01F && !this.shown.isEmpty() && !this.shown.instrumental()) {
         this.clock.follow(this.shown.indexAt(time), now, 450000000L);
      }

      if (cfg.layout != SkyLyricsConfig.Layout.ARC) {
         this.arcAnchors.clear();
      }

      if (cfg.layout == SkyLyricsConfig.Layout.WORLD && !this.shown.instrumental()) {
         this.renderWorldWords(context, mc, cfg, camera, time, now);
      } else {
         this.worldWords.clear();
         this.worldSeek.reset();
         if (!(this.visibility <= 0.01F) && (!this.shown.isEmpty() || this.shown.instrumental())) {
            boolean sky = cfg.placement == SkyLyricsConfig.Placement.SKY;
            float angular = rowAngle(sky, cfg.size);
            float wrapWidth = sky ? 230.0F : 190.0F;
            double tanHalf = tanHalfWide((double)mc.options.fov().get().intValue(), mc.getWindow().getWidth(), mc.getWindow().getHeight());
            boolean arcRows = cfg.layout == SkyLyricsConfig.Layout.ARC && !this.shown.instrumental();
            float linesView = Float.POSITIVE_INFINITY;
            if (!arcRows) {
               wrapWidth = rowWidth(wrapWidth, angular, tanHalf);
               float above = FollowAnchor.floating(cfg.placement, cfg.layout, this.shown.instrumental()) ? FollowAnchor.floatingPitch(0.0F, cfg.height) : 0.0F;
               linesView = linesView(sky, cfg.size, (double)mc.options.fov().get().intValue(), above);
            } else {
               float room = arcRoom(sky, cfg.size, tanHalf);
               if (room != this.arcFitRoom) {
                  this.arcFitRoom = room;
                  this.arcCache.clear();
                  this.arcRomajiRowCache.clear();
               }

               this.arcViewTall = arcView(sky, cfg.size, (double)mc.options.fov().get().intValue());
               this.arcTanHalf = tanHalf;
               this.arcFov = (double)mc.options.fov().get().intValue();
            }

            float distance = sky
               ? skyDistance(
                  cfg.distance,
                  mc.options.getEffectiveRenderDistance(),
                  skyReach(arcRows, cfg.size, (double)mc.options.fov().get().intValue(), mc.getWindow().getWidth(), mc.getWindow().getHeight())
               )
               : floatingDistance(cfg.distance);
            float scale = distance * (float)Math.tan((double)(angular * (float) (Math.PI / 180.0))) / 10.0F;
            this.wrapAt(mc, cfg, wrapWidth);
            List<LyricsRenderer.Spot> spots = new ArrayList<>();
            if (cfg.layout == SkyLyricsConfig.Layout.ARC && !this.shown.instrumental()) {
               for (LyricsRenderer.ArcShot shot : this.arcShots(cfg, camera, time, now)) {
                  LyricsRenderer.ArcAnchor at = this.arcAnchors.get(shot.index());
                  spots.add(spot(at.yaw, at.pitch, distance, shot));
               }
            } else {
               spots.add(spot(this.anchorYaw, this.anchorPitch, distance, null));
            }

            if (this.visibility > 0.5F) {
               for (LyricsRenderer.Spot spot : spots) {
                  LyricsInView.check(spot.offset(), 0.3F * wrapWidth * scale, 15.0F * scale);
               }
            }

            if (ScreenLayer.active(cfg) && ScreenLayer.ready()) {
               this.pending = new LyricsRenderer.Pending(spots, scale, wrapWidth, linesView, time, now);
            } else {
               PoseStack pose = context.poseStack();
               DisplayMode mode = cfg.seeThroughBlocks ? DisplayMode.SEE_THROUGH : DisplayMode.NORMAL;
               LyricsRenderer.Draw draw = new LyricsRenderer.Draw(
                  new LyricsRenderer.WorldCanvas(context.submitNodeCollector(), pose, mode), mc.font, cfg, this.rgb(), wrapWidth, linesView
               );

               for (LyricsRenderer.Spot spot : spots) {
                  if (LyricsInView.worthDrawing(spot.offset(), 1.2F * wrapWidth * scale, 50.0F * scale)) {
                     pose.pushPose();
                     pose.translate(spot.offset().x, spot.offset().y, spot.offset().z);
                     pose.mulPose(spot.orientation());
                     pose.scale(scale, -scale, scale);
                     this.drawSpot(draw, spot, cfg, time, now);
                     pose.popPose();
                  }
               }
            }
         }
      }
   }

   static float rowAngle(boolean sky, float size) {
      return (sky ? 3.4F : 2.6F) * size;
   }

   static float rowWidth(float usual, float angle, double tanHalfWide) {
      double fits = 1.7F * tanHalfWide * 10.0 / Math.tan((double)(angle * (float) (Math.PI / 180.0)));
      return Double.isNaN(fits) ? usual : (float)Math.max(60.0, Math.min((double)usual, fits));
   }

   static float arcRoom(boolean sky, float size, double tanHalfWide) {
      double side = Math.atan(tanHalfWide) - 0.10471976F;
      double unit = 0.7F * Math.tan((double)(rowAngle(sky, size) * (float) (Math.PI / 180.0))) / 10.0;
      double room = 0.85F * Math.tan(Math.max(0.0, side)) / unit;
      return Double.isNaN(room) ? Float.POSITIVE_INFINITY : (float)room;
   }

   static float arcView(boolean sky, float size, double fovDeg) {
      double unit = 0.7F * Math.tan((double)(rowAngle(sky, size) * (float) (Math.PI / 180.0))) / 10.0;
      double view = 1.7F * Math.tan(Math.max(0.0, fovDeg / 2.0 - 8.0) * (float) (Math.PI / 180.0)) / unit;
      return Double.isNaN(view) ? Float.POSITIVE_INFINITY : (float)view;
   }

   static double tanHalfWide(double fovDeg, int width, int height) {
      double aspect = width > 0 && height > 0 ? (double)width / (double)height : 1.7777777777777777;
      return Math.tan(fovDeg * (float) (Math.PI / 180.0) / 2.0) * aspect;
   }

   private float step(Minecraft mc, SkyLyricsConfig cfg, long now) {
      long gap = this.lastFrame == 0L ? 0L : now - this.lastFrame;
      float dt = Math.min(0.1F, (float)gap / 1.0E9F);
      this.lastFrame = now;
      boolean reloading = loadingScreenUp(mc);
      if (reloading || this.wasReloading) {
         LyricsFont.fontsReloaded();
      }

      if (reloading || this.wasReloading || gap > 1000000000L || ScreenLayer.takeShaderFlip()) {
         this.budget.forgive();
      }

      this.wasReloading = reloading;
      boolean vsync = mc.options.enableVsync().get();
      if (vsync && (!this.screenHzRead || now - this.screenHzAt > 1000000000L)) {
         this.screenHz = screenHz(mc);
         this.screenHzRead = true;
         this.screenHzAt = now;
      }

      this.budget.update(dt, FrameBudget.target(mc.getFramerateLimitTracker().getFramerateLimit(), vsync, this.screenHz));
      this.light = cfg.effects == SkyLyricsConfig.Effects.LIGHT || cfg.effects == SkyLyricsConfig.Effects.AUTO && this.budget.light();
      return dt;
   }

   private static float screenHz(Minecraft mc) {
      try {
         Monitor monitor = mc.getWindow().findBestMonitor();
         if (monitor == null) {
            return 0.0F;
         } else {
            long handle = monitor.monitor();
            GLFWVidMode mode = handle == 0L ? null : GLFW.glfwGetVideoMode(handle);
            return mode == null ? 0.0F : (float)mode.refreshRate();
         }
      } catch (LinkageError | RuntimeException var5) {
         return 0.0F;
      }
   }

   private static boolean loadingScreenUp(Minecraft mc) {
      return mc.gui.overlay() != null;
   }

   public static Lyrics shownKind(Lyrics lyrics, SkyLyricsConfig cfg) {
      return !cfg.showPlainLyrics && !lyrics.synced() && !lyrics.instrumental() ? Lyrics.NONE : lyrics;
   }

   long takeLyrics(SkyLyricsConfig cfg) {
      Snapshot now = this.tracker.snapshot();
      Track playing = now.track();
      LyricsService.Snapshot snap = this.service.snapshot();
      Track loaded = snap.track();
      Lyrics current = shownKind(loaded.title().equals(playing.title()) && loaded.artist().equals(playing.artist()) ? snap.lyrics() : Lyrics.NONE, cfg);
      long time = songTime(this.tracker.positionMs(now), cfg, playing);
      this.hasLyrics = !current.isEmpty() || current.instrumental();
      if (this.hasLyrics) {
         if (current != this.shown) {
            this.shown = current;
            this.clock.reset();
            this.wrapCache.clear();
            this.romajiRowCache.clear();
            this.arcRomajiRowCache.clear();
            this.romajiInfoCache.clear();
            this.offsetCache.clear();
            this.offsetCacheRtl.clear();
            this.infoCache.clear();
            this.arcCache.clear();
            this.arcAnchors.clear();
            this.worldWords.newLyrics();
         }

         this.frozenTime = time;
      } else {
         time = this.frozenTime;
      }

      return time;
   }

   private void wrapAt(Minecraft mc, SkyLyricsConfig cfg, float wrapWidth) {
      Style wrapStyle = LyricsFont.sky(cfg);
      LyricsFont.checkFonts(mc.font);
      float probe = LyricsFont.cachedWidth(mc.font, wrapStyle, "Mw0♪漢א ع");
      long epoch = LyricsFont.reloadCount();
      if (wrapWidth != this.wrapCacheWidth || !wrapStyle.equals(this.wrapCacheStyle) || probe != this.wrapCacheProbe || epoch != this.wrapCacheEpoch) {
         this.wrapCacheProbe = probe;
         this.wrapCacheEpoch = epoch;
         this.wrapCache.clear();
         this.romajiRowCache.clear();
         this.arcRomajiRowCache.clear();
         this.romajiInfoCache.clear();
         this.offsetCache.clear();
         this.offsetCacheRtl.clear();
         this.infoCache.clear();
         this.arcCache.clear();
         this.wrapCacheWidth = wrapWidth;
         this.wrapCacheStyle = wrapStyle;
      }
   }

   public void renderMenu(GuiGraphicsExtractor g, float top, float bottom, float maxWidth) {
      Guard.run("lyrics on the title screen", () -> this.drawMenu(g, top, bottom, maxWidth));
   }

   static float menuScale(float height, float maxWidth, float size) {
      return menuScale(height, maxWidth, size, 36.0F);
   }

   static float menuScale(float height, float maxWidth, float size, float units) {
      return Math.min(Math.min(height / Math.max(units, 36.0F), 1.5F * size), maxWidth / 260.0F);
   }

   private float[] menuFit(LyricsRenderer.Draw draw, SkyLyricsConfig cfg, int index) {
      float above = 0.0F;
      float below = 0.0F;

      for (int i = index - 1; i <= index + 1; i++) {
         if (hasSlot(this.shown, i) && (i == index || (i < index ? cfg.showPrevious : cfg.showNext))) {
            float scale = i == index ? 1.0F : 0.7F;
            String text = i >= 0 && !this.shown.get(i).isBreak() ? this.menuText(cfg, i) : "♪  ♪  ♪";
            float height = (float)draw.rows(text).size() * 10.0F * scale;
            if (i < index) {
               above += height + 5.0F;
            } else if (i > index) {
               below += 5.0F + height;
            } else {
               above += height / 2.0F;
               below += height / 2.0F;
               if (i >= 0 && romajiShown(cfg, this.shown.get(i))) {
                  below += romajiExtra(draw.romajiRows(this.shown.get(i).latin()).size(), 1.0F, 1.0F);
               }
            }
         }
      }

      return new float[]{above, below};
   }

   private String menuText(SkyLyricsConfig cfg, int i) {
      return cfg.uppercase ? this.capitals(i, this.shown.get(i).text()) : this.shown.get(i).text();
   }

   static float menuFade(float visibility, boolean want, float dt, long sinceNs) {
      return sinceNs >= 0L && sinceNs <= 500000000L ? approach(visibility, want ? 1.0F : 0.0F, dt * 3.0F) : 0.0F;
   }

   private void drawMenu(GuiGraphicsExtractor g, float top, float bottom, float maxWidth) {
      Minecraft mc = Minecraft.getInstance();
      SkyLyricsConfig cfg = SkyLyricsConfig.get();
      long now = System.nanoTime();
      float dt = this.step(mc, cfg, now);
      long time = this.takeLyrics(cfg);
      boolean want = cfg.enabled && cfg.titleScreenLyrics && this.hasLyrics && (!cfg.hideWhenPaused || this.tracker.playing());
      this.visibility = menuFade(this.visibility, want, dt, now - this.menuFrameAt);
      this.menuFrameAt = now;
      this.updateColor(cfg, dt, now, this.shown.indexAt(time));
      this.daylight = approach(this.daylight, 1.0F, dt * 2.0F);
      if (!(this.visibility <= 0.01F) && (!this.shown.isEmpty() || this.shown.instrumental()) && !(menuScale(bottom - top, maxWidth, cfg.size) < 0.55F)) {
         this.wrapAt(mc, cfg, 260.0F);
         LyricsRenderer.Draw draw = new LyricsRenderer.Draw(
            new LyricsRenderer.ScreenCanvas(g, mc.font), mc.font, cfg, this.rgb(), 260.0F, Float.POSITIVE_INFINITY
         );
         float scale = menuScale(bottom - top, maxWidth, cfg.size);
         float shift = 0.0F;
         if (!this.shown.instrumental()) {
            float[] fit = this.menuFit(draw, cfg, this.shown.indexAt(time));
            scale = menuScale(bottom - top, maxWidth, cfg.size, fit[0] + fit[1] + 2.0F);
            shift = (fit[1] - fit[0]) / 2.0F;
         }

         if (!(scale < 0.55F)) {
            g.pose().pushMatrix();

            try {
               g.pose().translate((float)g.guiWidth() / 2.0F, (top + bottom) / 2.0F - shift * scale);
               g.pose().scale(scale, scale);
               this.drawContent(draw, cfg, time, now);
            } finally {
               draw.canvas.unwind();
               g.pose().popMatrix();
            }
         }
      }
   }

   private static LyricsRenderer.Spot spot(float yaw, float pitch, float distance, @Nullable LyricsRenderer.ArcShot arc) {
      Quaternionf orientation = new Quaternionf().rotationYXZ((float) Math.PI - yaw * (float) (Math.PI / 180.0), -pitch * (float) (Math.PI / 180.0), 0.0F);
      return new LyricsRenderer.Spot(new Vector3f(0.0F, 0.0F, -1.0F).rotate(orientation).mul(distance), orientation, arc);
   }

   private void drawSpot(LyricsRenderer.Draw draw, LyricsRenderer.Spot spot, SkyLyricsConfig cfg, long time, long now) {
      LyricsRenderer.ArcShot arc = spot.arc();
      if (arc != null) {
         draw.arcLine(arc, time, now);
      } else {
         this.drawContent(draw, cfg, time, now);
      }
   }

   static String shownTitle(String title) {
      String clean = TitleCleaner.forSearch(title);
      return clean.isEmpty() ? title : clean;
   }

   private void renderWorldWords(LevelRenderContext context, Minecraft mc, SkyLyricsConfig cfg, Camera camera, long time, long now) {
      int index = this.shown.indexAt(time);
      String text = null;
      float sungChars = 0.0F;
      boolean over = false;
      if (this.sungLine(index)) {
         LyricLine line = this.shown.get(index);
         text = line.text();
         int total = text.codePointCount(0, text.length());
         sungChars = sungChars(this.shown, index, time, total);
         over = lineOver(this.shown, index, time);
      }

      Style style = LyricsFont.world(cfg);
      this.worldWords.glowColour(cfg.glowPick ? cfg.glowColor : -1);
      this.worldWords.tone(cfg.twoTone ? cfg.toneColor : -1);
      this.worldWords.nudge(cfg.worldNudge);
      this.worldWords.arrival(cfg.worldArrival);
      this.worldWords.leave(cfg.worldLeave);
      this.worldWords.soft(cfg.worldSoft);
      this.worldWords.big(cfg.worldBig);
      this.worldWords.players(cfg.worldAvoidPlayers, cfg.worldKnock);
      this.worldWords.clearMiddle(cfg.worldClearMiddle);
      this.worldWords.curve(cfg.worldCurve);
      this.worldWords
         .tune(cfg.worldWords, cfg.worldFade, cfg.worldDistance, cfg.worldTilt, cfg.worldRise, cfg.worldFlow, cfg.worldHold, cfg.uppercase, cfg.size);
      this.worldWords.travel(cfg.worldGlide);
      this.worldWords.notices(ToastTime.multiplier());
      this.worldWords
         .glide(
            camera.position(),
            camera.yRot(),
            camera.xRot(),
            mc.player != null && (mc.player.isFallFlying() || mc.player.isAutoSpinAttack() || mc.player.isPassenger() || mc.player.getAbilities().flying),
            now
         );
      if (mc.level != this.wordsLevel) {
         this.wordsLevel = mc.level;
         this.worldWords.clear();
      }

      boolean dead = cfg.worldDeath && mc.player != null && mc.player.isDeadOrDying();
      if (dead) {
         this.worldWords.fall(now);
      } else if (this.wasDead) {
         this.worldWords.clear();
      }

      this.wasDead = dead;
      float[] lock = ViewLock.update(cfg, camera.yRot(), camera.xRot());
      float fixedYaw = lock != null ? lock[0] : cfg.direction.yaw;
      float fixedPitch = lock != null ? lock[1] : Float.NaN;
      Snapshot song = this.tracker.snapshot();
      Track track = song.track();
      float alpha = this.visibility * cfg.opacity;
      if (!dead && !track.isNone() && !sameSong(track, this.announced) && titleCanShow(this.hasLyrics, alpha)) {
         this.announced = track;
         if (cfg.worldTitle) {
            this.worldWords.announce(shownTitle(track.title()), TitleCleaner.shownArtist(track.artist()), fixedYaw, fixedPitch, camera, mc.font, style, now);
         }
      }

      long position = this.tracker.positionMs(song);
      if (this.worldSeek.step(position, this.tracker.seekRequestedNanos(), System.nanoTime())) {
         this.worldWords.rewind(now);
      }

      if (!dead) {
         this.worldWords.update(index, text, sungChars, over, fixedYaw, fixedPitch, camera, mc.level, mc.font, style, now);
      }

      if (alpha <= 0.01F) {
         this.worldWords.dropSwing();
      } else {
         DisplayMode mode = cfg.seeThroughBlocks ? DisplayMode.SEE_THROUGH : DisplayMode.NORMAL;
         int wordsRgb = cfg.worldTint ? SkyTint.tint(this.rgb(), SkyTint.sky(), 0.6F) : this.rgb();
         this.worldWords
            .render(
               context.poseStack(), context.submitNodeCollector(), camera, mode, style, wordsRgb, alpha, cfg.glow, this.daylight, cfg.size, this.light, now
            );
      }
   }

   static boolean titleCanShow(boolean hasLyrics, float alpha) {
      return hasLyrics && alpha > 0.01F && !ViewLock.joining();
   }

   static boolean sameSong(Track track, @Nullable Track announced) {
      return track == announced || announced != null && track.title().equals(announced.title()) && track.artist().equals(announced.artist());
   }

   private long lineEnd(int index) {
      return this.shown.lineEnd(index);
   }

   private List<LyricsRenderer.ArcShot> arcShots(SkyLyricsConfig cfg, Camera camera, long time, long now) {
      int index = this.shown.indexAt(time);
      this.noteIndex(index, now);
      List<LyricsRenderer.ArcShot> shots = new ArrayList<>(2);
      float leave = changeProgress(now - this.clock.changedAt(), untilNextMs(this.shown, index, time), 230000000L);
      int previous = this.clock.previous();
      if (previous != index && leave < 1.0F && this.sungLine(previous)) {
         shots.add(new LyricsRenderer.ArcShot(previous, leave, arrival(this.arcAnchor(cfg, camera, previous, now, false), now)));
      }

      if (this.sungLine(index)) {
         shots.add(new LyricsRenderer.ArcShot(index, -1.0F, arrival(this.arcAnchor(cfg, camera, index, now, true), now)));
      }

      this.arcAnchors.keySet().removeIf(i -> i != index && i != previous);
      return shots;
   }

   static float sungChars(Lyrics lyrics, int index, long time, int total) {
      long start = lyrics.get(index).timeMs();
      long end = lyrics.sungEnd(index);
      long last = Math.min(end, lyrics.lineEnd(index) - 150L - 50L);
      long first = start - (long)(150.0F * Mth.clamp(1.0F - (float)(end - start) / 1000.0F, 0.0F, 1.0F));
      return progress(time - 150L, first, Math.max(last, first + 40L)) * (float)total;
   }

   static float leaveReveal(float reveal, float leave) {
      return Math.max(reveal, Mth.clamp(leave * 230.0F / 80.0F, 0.0F, 1.0F));
   }

   static boolean lineOver(Lyrics lyrics, int index, long time) {
      return time - 150L > lyrics.lineEnd(index) + 450L;
   }

   static boolean seekRecent(long seekAt, long nowNanos) {
      return seekAt != 0L && nowNanos - seekAt < 3000000000L;
   }

   static boolean jumpedBack(long previousMs, long timeMs, boolean seekedRecently) {
      long limit = seekedRecently ? 400L : 1500L;
      return previousMs != Long.MIN_VALUE && previousMs - timeMs > limit;
   }

   private boolean sungLine(int index) {
      return index >= 0 && index < this.shown.lines().size() && !this.shown.get(index).isBreak();
   }

   private static float arrival(LyricsRenderer.ArcAnchor anchor, long now) {
      return Mth.clamp((float)(now - anchor.placed) / 3.0E8F, 0.0F, 1.0F);
   }

   private LyricsRenderer.ArcAnchor arcAnchor(SkyLyricsConfig cfg, Camera camera, int index, long now, boolean follow) {
      float[] lock = ViewLock.update(cfg, camera.yRot(), camera.xRot());
      boolean fixed = lock != null || cfg.placement == SkyLyricsConfig.Placement.SKY && cfg.direction != SkyLyricsConfig.Direction.FOLLOW;
      LyricsRenderer.ArcKey key = LyricsRenderer.ArcKey.of(cfg.placement, cfg.direction, cfg.height, lock);
      if (!key.equals(this.arcKey)) {
         this.arcKey = key;

         for (LyricsRenderer.ArcAnchor each : this.arcAnchors.values()) {
            if (fixed || each.fixed) {
               aim(each, cfg, camera, lock, fixed);
               each.lostSince = -1L;
            }
         }
      }

      LyricsRenderer.ArcAnchor anchor = this.arcAnchors.get(index);
      if (anchor != null && !fixed && follow) {
         if (arcLost(anchor.yaw - camera.yRot(), anchor.pitch - camera.xRot(), this.arcTanHalf, this.arcFov)) {
            if (anchor.lostSince < 0L) {
               anchor.lostSince = now;
            } else if (now - anchor.lostSince > 1000000000L) {
               anchor = null;
            }
         } else {
            anchor.lostSince = -1L;
         }
      }

      if (anchor == null) {
         long seed = ArcLayout.seed(index, this.shown.get(index).text());
         anchor = new LyricsRenderer.ArcAnchor();
         anchor.placed = now;
         anchor.side = (ArcLayout.unit(seed, 0, 101) * 2.0F - 1.0F) * 6.0F;
         anchor.up = 5.0F + ArcLayout.unit(seed, 0, 102) * 3.0F;
         aim(anchor, cfg, camera, lock, fixed);
         this.arcAnchors.put(index, anchor);
      }

      if (lock == null && follow && cfg.placement == SkyLyricsConfig.Placement.SKY && cfg.direction == SkyLyricsConfig.Direction.FOLLOW && !cfg.lazyFollow) {
         anchor.yaw = camera.yRot() + anchor.side;
      }

      return anchor;
   }

   static boolean arcLost(float yawGap, float pitchGap, double tanHalfWide, double fovDeg) {
      return Math.abs(Mth.wrapDegrees(yawGap)) > arcLostYaw(tanHalfWide) || Math.abs(pitchGap) > arcLostPitch(fovDeg);
   }

   static float arcLostYaw(double tanHalfWide) {
      double half = Math.toDegrees(Math.atan(tanHalfWide));
      return Double.isNaN(half) ? 35.0F : (float)Math.max(10.0, Math.min(35.0, half - 4.0));
   }

   static float arcLostPitch(double fovDeg) {
      return Double.isNaN(fovDeg) ? 25.0F : (float)Math.max(12.0, Math.min(25.0, fovDeg / 2.0 - 4.0));
   }

   private static void aim(LyricsRenderer.ArcAnchor anchor, SkyLyricsConfig cfg, Camera camera, float[] lock, boolean fixed) {
      anchor.fixed = fixed;
      if (fixed) {
         float[] at = ViewLock.target(lock, cfg.direction, camera.yRot(), cfg.height);
         anchor.yaw = at[0] + anchor.side;
         anchor.pitch = at[1] - (anchor.up - 6.5F);
      } else {
         anchor.yaw = camera.yRot() + anchor.side;
         anchor.pitch = camera.xRot() - anchor.up;
      }
   }

   static float followPitch(boolean floating, float camPitch, float height) {
      return floating ? FollowAnchor.floatingPitch(camPitch, height) : -height;
   }

   static float halfWide(boolean arc, float wrapWidth, float angular, double tanHalfWide) {
      double stacked = (double)(wrapWidth / 2.0F) * Math.tan((double)(angular * (float) (Math.PI / 180.0))) / 10.0;
      double arcLine = 0.85F * Math.tan(Math.max(0.0, Math.atan(tanHalfWide) - 0.10471976F));
      double w = arc ? Math.min(arcLine, 0.85F * tanHalfWide) : stacked;
      return Double.isFinite(w) ? (float)w : 3.4F;
   }

   static float reach(float halfWide, float angular) {
      double w = (double)(1.2F * halfWide);
      double h = 5.0 * Math.tan((double)(angular * (float) (Math.PI / 180.0)));
      return (float)Math.sqrt(1.0 + w * w + h * h);
   }

   public static float skyDistance(float distance, int renderDistanceChunks, float reach) {
      float wanted = Math.max(8.0F, Math.min(distance, (float)(renderDistanceChunks * 16) * 0.8F));
      return Math.min(wanted, SkyEffects.paintedNearest(renderDistanceChunks) / reach);
   }

   public static float skyReach(boolean arc, float size, double fovDeg, int width, int height) {
      float angular = rowAngle(true, size);
      double tanHalf = tanHalfWide(fovDeg, width, height);
      float wrapWidth = arc ? 230.0F : rowWidth(230.0F, angular, tanHalf);
      return reach(halfWide(arc, wrapWidth, angular, tanHalf), angular);
   }

   public static float floatingDistance(float distance) {
      float d = Mth.clamp(distance, 8.0F, 160.0F);
      return d <= 64.0F ? Mth.lerp((d - 8.0F) / 56.0F, 4.0F, 10.666667F) : Mth.lerp((d - 64.0F) / 96.0F, 10.666667F, 16.0F);
   }

   static float staleFade(Lyrics lyrics, int index, long time) {
      return lyrics.synced() && index >= 0 && index < lyrics.lines().size() && !lyrics.get(index).isBreak() ? overFade(lyrics, index, time) : 1.0F;
   }

   private static float overFade(Lyrics lyrics, int index, long time) {
      long late = time - (lyrics.lineEnd(index) + 1500L);
      return late <= 0L ? 1.0F : Mth.clamp(1.0F - (float)late / 400.0F, 0.0F, 1.0F);
   }

   static float slotFade(Lyrics lyrics, int center, int i, long time) {
      if (lyrics.synced() && center >= 0 && center == lyrics.lines().size() - 1) {
         return overFade(lyrics, center, time);
      } else {
         return i == center ? staleFade(lyrics, i, time) : 1.0F;
      }
   }

   public void renderHud(GuiGraphicsExtractor g, DeltaTracker delta) {
      Guard.run("lyrics on the HUD", () -> this.drawHud(g, delta));
   }

   private void drawHud(GuiGraphicsExtractor g, DeltaTracker delta) {
      LyricsRenderer.Pending frame = this.pending;
      this.pending = null;
      if (frame != null) {
         Minecraft mc = Minecraft.getInstance();
         SkyLyricsConfig cfg = SkyLyricsConfig.get();
         LyricsRenderer.Draw draw = new LyricsRenderer.Draw(
            new LyricsRenderer.ScreenCanvas(g, mc.font), mc.font, cfg, this.rgb(), frame.wrapWidth(), frame.view()
         );

         for (LyricsRenderer.Spot spot : frame.spots()) {
            Vector3f at = ScreenLayer.project(spot.offset(), g.guiWidth(), g.guiHeight());
            if (at != null && LyricsInView.worthDrawing(spot.offset(), 1.2F * frame.wrapWidth() * frame.scale(), 50.0F * frame.scale())) {
               float size = frame.scale() * at.z;
               g.pose().pushMatrix();

               try {
                  g.pose().translate(at.x, at.y);
                  g.pose().scale(size, size);
                  this.drawSpot(draw, spot, cfg, frame.time(), frame.now());
               } finally {
                  draw.canvas.unwind();
                  g.pose().popMatrix();
               }
            }
         }
      }
   }

   private void drawContent(LyricsRenderer.Draw draw, SkyLyricsConfig cfg, long time, long now) {
      if (this.shown.instrumental()) {
         draw.line(this.instrumentalText.get(), 0.0F, 1.0F, this.visibility, 0.6F, 1.0F, -1, Float.NaN, Float.NaN);
      } else {
         this.drawLines(draw, cfg, time, now);
      }
   }

   private void noteIndex(int index, long now) {
      this.clock.note(index, now, 450000000L);
   }

   private void drawLines(LyricsRenderer.Draw draw, SkyLyricsConfig cfg, long time, long now) {
      int index = this.shown.indexAt(time);
      this.noteIndex(index, now);
      float p = changeProgress(now - this.clock.changedAt(), untilNextMs(this.shown, index, time), 450000000L);
      boolean stepForward = index == this.clock.previous() + 1;
      float romajiOut = romajiChange(cfg.animation, stepForward, true, p);
      float romajiIn = romajiChange(cfg.animation, stepForward, false, p);
      switch (cfg.animation) {
         case RISE:
            if (stepForward) {
               this.arrangement(draw, cfg, index, time, riseShift(p), this.visibility, 1.0F, now);
            } else {
               this.crossfade(draw, cfg, index, time, p, now, romajiOut, romajiIn);
            }
            break;
         case FADE:
            this.crossfade(draw, cfg, index, time, p, now, romajiOut, romajiIn);
            break;
         case POP:
            if (p < 1.0F && this.clock.previous() != Integer.MIN_VALUE) {
               this.arrangement(draw, cfg, this.clock.previous(), time, 0.0F, this.visibility * Math.max(0.0F, 1.0F - p * 2.5F), 1.0F, now, romajiOut);
            }

            float pop = Calm.around(0.8F + 0.2F * easeOutBack(p), 1.0F, Calm.motion());
            this.arrangement(draw, cfg, index, time, 0.0F, this.visibility * Math.min(1.0F, p * 2.0F), pop, now, romajiIn);
            break;
         case TYPEWRITER:
            this.arrangement(draw, cfg, index, time, 0.0F, this.visibility, 1.0F, now);
            break;
         case SLIDE:
            float side = (float)(index >= this.clock.previous() ? 1 : -1) * draw.wrapWidth;
            if (p < 1.0F && this.clock.previous() != Integer.MIN_VALUE) {
               this.slid(draw, cfg, this.clock.previous(), time, -side * slideOut(p), this.visibility * (1.0F - easeInOut(p)), now);
            }

            this.slid(draw, cfg, index, time, side * slideIn(p), this.visibility * Math.min(1.0F, p * 1.5F), now);
            break;
         case WORDS:
            if (p < 1.0F && this.clock.previous() != Integer.MIN_VALUE) {
               this.arrangement(
                  draw, cfg, this.clock.previous(), time, 0.0F, this.visibility * (1.0F - easeInOut(Math.min(1.0F, p * 1.6F))), 1.0F, now, romajiOut
               );
            }

            this.arrangement(draw, cfg, index, time, 0.0F, this.visibility, 1.0F, now, romajiIn);
      }
   }

   static long untilNextMs(Lyrics lyrics, int index, long time) {
      LyricLine next = lyrics.get(index + 1);
      return next == null ? Long.MAX_VALUE : Math.max(0L, next.timeMs() - time);
   }

   static float changeProgress(long sinceNs, long untilNextMs, long animNs) {
      long since = Math.max(0L, sinceNs);
      long length = animNs;
      if (untilNextMs < animNs / 1000000L) {
         length = Math.max(1L, Math.min(animNs, untilNextMs * 1000000L + since));
      }

      return Mth.clamp((float)since / (float)length, 0.0F, 1.0F);
   }

   static float riseShift(float p) {
      return 1.0F - easeInOut(Mth.clamp(p, 0.0F, 1.0F));
   }

   static float wordStagger(int words) {
      return Math.min(0.07F, 0.7F / (float)Math.max(1, words));
   }

   static float wordsReveal(int words) {
      return 0.06F + wordStagger(words) * (float)Math.max(0, words - 1) + 0.25F;
   }

   static float wordsClock(float since, int words, float lineSeconds) {
      return paced(since, wordsReveal(words), lineSeconds) - 0.06F;
   }

   static float paced(float since, float reveal, float lineSeconds) {
      if (!Float.isFinite(lineSeconds)) {
         return since;
      } else {
         float room = Math.max(lineSeconds * 0.5F, lineSeconds - 0.05F);
         return since * Math.max(1.0F, reveal / Math.max(0.001F, room));
      }
   }

   static float arcReveal(int words) {
      return 0.07F * (float)Math.max(0, words - 1) + 0.3F;
   }

   static float arcUntimedShown(float since, int word) {
      return Mth.clamp((since - (float)word * 0.07F) * 1000.0F / 300.0F, 0.0F, 1.0F);
   }

   static float wordShown(float wordsT, int word, int words) {
      return Mth.clamp((wordsT - (float)word * wordStagger(words)) / 0.25F, 0.0F, 1.0F);
   }

   private void slid(LyricsRenderer.Draw draw, SkyLyricsConfig cfg, int center, long time, float x, float alpha, long now) {
      draw.canvas.push(x, 0.0F, 1.0F, 0.0F);
      this.arrangement(draw, cfg, center, time, 0.0F, alpha, 1.0F, now);
      draw.canvas.pop();
   }

   static float slideIn(float p) {
      return 0.35F * (1.0F - easeOutCubic(Mth.clamp(p, 0.0F, 1.0F)));
   }

   static float slideOut(float p) {
      return 0.35F * easeInOut(Mth.clamp(p, 0.0F, 1.0F));
   }

   private void crossfade(LyricsRenderer.Draw draw, SkyLyricsConfig cfg, int index, long time, float p, long now, float romajiOut, float romajiIn) {
      float e = easeInOut(p);
      if (p < 1.0F && this.clock.previous() != Integer.MIN_VALUE) {
         this.arrangement(draw, cfg, this.clock.previous(), time, 0.0F, this.visibility * (1.0F - e), 1.0F, now, romajiOut);
      }

      this.arrangement(draw, cfg, index, time, 0.0F, this.visibility * e, 1.0F, now, romajiIn);
   }

   private void arrangement(LyricsRenderer.Draw draw, SkyLyricsConfig cfg, int center, long time, float shift, float alpha, float popScale, long now) {
      this.arrangement(draw, cfg, center, time, shift, alpha, popScale, now, 1.0F);
   }

   private void arrangement(
      LyricsRenderer.Draw draw, SkyLyricsConfig cfg, int center, long time, float shift, float alpha, float popScale, long now, float romajiShare
   ) {
      if (!(alpha <= 0.01F)) {
         record Item(
            String text, float r, float scale, float alpha, float highlight, float sung, float through, int maxChars, float wordsT, float flareT, String romaji
         ) {
         }

         List<Item> items = new ArrayList<>();

         for (int i = center - 2; i <= center + 2; i++) {
            float r = (float)(i - center) + shift;
            if (!(r <= -2.0F) && !(r >= 2.0F)) {
               float a = slotAlpha(cfg, r);
               if (!(a <= 0.01F) && hasSlot(this.shown, i)) {
                  String romaji = "";
                  float through = i < center ? 1.0F : 0.0F;
                  String text;
                  float sung;
                  if (i < 0) {
                     long first = this.shown.get(0).timeMs();
                     text = "♪  ♪  ♪";
                     sung = Mth.clamp((float)time / (float)Math.max(1L, first), 0.0F, 1.0F);
                     if (!introNotes(first)) {
                        a = 0.0F;
                     }
                  } else {
                     LyricLine line = this.shown.get(i);
                     if (line.isBreak()) {
                        text = "♪  ♪  ♪";
                        long end = this.shown.endOf(i, line.timeMs() + 4000L);
                        sung = Mth.clamp((float)(time - line.timeMs()) / (float)Math.max(1L, end - line.timeMs()), 0.0F, 1.0F);
                     } else {
                        text = cfg.uppercase ? this.capitals(i, line.text()) : line.text();
                        if (romajiShown(cfg, line)) {
                           romaji = line.latin();
                        }

                        if (i < center || i == center && (!cfg.karaoke || !this.shown.synced())) {
                           sung = i != center && i >= center ? 0.0F : 1.0F;
                        } else if (i == center) {
                           sung = progress(time, line.timeMs(), this.shown.sungEnd(i));
                        } else {
                           sung = 0.0F;
                        }

                        if (i == center) {
                           through = Mth.clamp(progress(time, line.timeMs(), this.shown.sungEnd(i)), 0.0F, 1.0F);
                        }
                     }
                  }

                  float highlight = Mth.clamp(1.0F - Math.abs(r), 0.0F, 1.0F);
                  float scale = Mth.lerp(highlight, 0.7F, 1.0F) * (i == center ? popScale : 1.0F);
                  int maxChars = -1;
                  if (cfg.animation == SkyLyricsConfig.Animation.TYPEWRITER && i == center && this.clock.last() == center) {
                     float singing = i >= 0 && !this.shown.get(i).isBreak() && this.shown.synced()
                        ? progress(time, this.shown.get(i).timeMs(), this.shown.sungEnd(i))
                        : 0.0F;
                     maxChars = typedChars(now - this.clock.changedAt(), singing, text.codePointCount(0, text.length()));
                  }

                  float wordsT = Float.NaN;
                  float flareT = Float.NaN;
                  if (i == center && this.clock.last() == center && this.clock.previous() != Integer.MIN_VALUE) {
                     long sinceNs = now - this.clock.changedAt();
                     float since = (float)sinceNs / 1.0E9F;
                     float lineSeconds = Float.POSITIVE_INFINITY;
                     int words = 0;
                     if (cfg.animation == SkyLyricsConfig.Animation.WORDS) {
                        long until = untilNextMs(this.shown, i, time);
                        lineSeconds = until == Long.MAX_VALUE ? Float.POSITIVE_INFINITY : (float)until / 1000.0F + since;
                        words = draw.info(text, draw.rows(text)).words;
                        wordsT = wordsClock(since, words, lineSeconds);
                     }

                     if (cfg.pulse) {
                        float flash = Calm.flashSince(Calm.hideFlashes(), this.clock.flashSince(now));
                        flareT = cfg.animation == SkyLyricsConfig.Animation.WORDS ? wordsClock(flash, words, lineSeconds) : flash;
                     }
                  }

                  float stale = slotFade(this.shown, center, i, time);
                  items.add(new Item(text, r, scale, a * alpha * stale, highlight, sung, through, maxChars, wordsT, flareT, highlight > 0.02F ? romaji : ""));
               }
            }
         }

         if (!items.isEmpty()) {
            float[] rs = new float[items.size()];
            float[] heights = new float[items.size()];
            float[] leans = new float[items.size()];
            float[] extras = new float[items.size()];
            List<List<String>> romajiRows = null;

            for (int k = 0; k < items.size(); k++) {
               Item it = items.get(k);
               rs[k] = it.r;
               List<String> rows = draw.rows(it.text);
               heights[k] = (float)rows.size() * 10.0F * it.scale;
               if (heights[k] > draw.view) {
                  LyricsRenderer.LineInfo info = draw.info(it.text, rows);
                  leans[k] = linesLean(info.starts, info.total, it.through, 10.0F * it.scale, draw.view);
               } else if (!it.romaji.isEmpty()) {
                  List<String> rr = draw.romajiRows(it.romaji);
                  float extra = romajiExtra(rr.size(), it.scale, it.highlight);
                  if (extra > 0.0F && heights[k] + extra <= draw.view) {
                     if (romajiRows == null) {
                        romajiRows = new ArrayList<>(Collections.nCopies(items.size(), List.of()));
                     }

                     romajiRows.set(k, rr);
                     extras[k] = extra;
                     heights[k] += extra;
                     leans[k] = -extra / 2.0F;
                  }
               }
            }

            float[] ys = stack(rs, heights, leans);

            for (int kx = 0; kx < items.size(); kx++) {
               Item it = items.get(kx);
               draw.line(it.text, ys[kx] - extras[kx] / 2.0F, it.scale, it.alpha, it.highlight, it.sung, it.maxChars, it.wordsT, it.flareT);
               if (extras[kx] > 0.0F && romajiRows != null) {
                  List<String> rr = romajiRows.get(kx);
                  float scalex = it.scale * 0.6F * Math.min(1.0F, it.highlight);
                  float height = (float)rr.size() * 10.0F * scalex;
                  draw.line(
                     it.romaji,
                     rr,
                     romajiCentre(ys[kx], heights[kx], height),
                     scalex,
                     it.alpha * 0.75F * Math.min(1.0F, it.highlight) * romajiShare,
                     it.highlight,
                     it.sung,
                     -1,
                     Float.NaN,
                     Float.NaN
                  );
               }
            }
         }
      }
   }

   static int typedChars(long sinceNs, float singing, int total) {
      int typed = (int)Math.min(2147483647L, Math.max(0L, sinceNs) / 28000000L);
      return Math.max(typed, (int)Math.ceil((double)(Mth.clamp(singing, 0.0F, 1.0F) * (float)total)));
   }

   static boolean introNotes(long firstMs) {
      return firstMs >= 2500L;
   }

   static boolean romajiShown(SkyLyricsConfig cfg, LyricLine line) {
      return cfg.showRomaji && cfg.layout != SkyLyricsConfig.Layout.WORLD && !line.isBreak() && !line.latin().isEmpty();
   }

   static float romajiExtra(int rows, float scale, float share) {
      if (rows > 0 && share > 0.0F) {
         float s = Math.min(1.0F, share);
         return ((float)rows * 10.0F * 0.6F + 1.5F) * scale * s;
      } else {
         return 0.0F;
      }
   }

   static boolean changeOverlaps(SkyLyricsConfig.Animation animation, boolean stepForward) {
      return switch (animation) {
         case RISE -> !stepForward;
         case FADE, POP, WORDS -> true;
         case TYPEWRITER, SLIDE -> false;
      };
   }

   static float romajiChange(SkyLyricsConfig.Animation animation, boolean stepForward, boolean leaving, float p) {
      if (!changeOverlaps(animation, stepForward)) {
         return 1.0F;
      } else {
         return leaving ? Mth.clamp(1.0F - p / 0.4F, 0.0F, 1.0F) : Mth.clamp((p - 0.4F) / 0.4F, 0.0F, 1.0F);
      }
   }

   static float romajiCentre(float boxCentre, float boxHeight, float height) {
      return boxCentre + boxHeight / 2.0F - height / 2.0F;
   }

   static float arcRomajiCentre(List<ArcLayout.Group> groups, float[] widths, float space, int rows) {
      float bottom = -Float.MAX_VALUE;

      for (ArcLayout.Group g : groups) {
         float half = ArcLayout.width(widths, g.from(), g.to(), space) * g.scale() / 2.0F;
         bottom = Math.max(bottom, g.y() + 5.0F * g.scale() + half * Math.abs(Mth.sin((double)(g.angle() * (float) (Math.PI / 180.0)))));
      }

      return bottom + 2.0F + (float)rows * 10.0F * 0.55F / 2.0F;
   }

   static boolean hasSlot(Lyrics lyrics, int i) {
      return i >= 0 ? i < lyrics.lines().size() : i == -1 && !lyrics.isEmpty();
   }

   static float[] stack(float[] r, float[] heights) {
      return stack(r, heights, new float[r.length]);
   }

   static float[] stack(float[] r, float[] heights, float[] lean) {
      int n = r.length;
      float[] centers = new float[n];
      float y = 0.0F;

      for (int k = 0; k < n; k++) {
         centers[k] = y + heights[k] / 2.0F;
         y += heights[k] + 5.0F;
      }

      float look0 = centers[0] + lean[0];
      float focus = look0 - r[0] * (n > 1 ? centers[1] + lean[1] - look0 : 0.0F);

      for (int k = 0; k + 1 < n; k++) {
         float r0 = r[k];
         float r1 = r[k + 1];
         float at0 = centers[k] + lean[k];
         float at1 = centers[k + 1] + lean[k + 1];
         if (r0 <= 0.0F && r1 >= 0.0F) {
            focus = Mth.lerp(-r0 / (r1 - r0), at0, at1);
            break;
         }

         if (k + 2 == n) {
            focus = at1 - r1 * (at1 - at0);
         }
      }

      for (int k = 0; k < n; k++) {
         centers[k] -= focus;
      }

      return centers;
   }

   static float linesLean(int[] starts, int total, float through, float rowH, float view) {
      int rows = starts.length;
      float height = (float)rows * rowH;
      if (rows != 0 && height > view && view >= rowH) {
         float sung = Mth.clamp(through, 0.0F, 1.0F) * (float)total;
         int row = 0;

         while (row + 1 < rows && (float)starts[row + 1] <= sung) {
            row++;
         }

         int end = row + 1 < rows ? starts[row + 1] : total;
         float into = Mth.clamp((sung - (float)starts[row]) / (float)Math.max(1, end - starts[row]), 0.0F, 1.0F);
         float most = (height - view) / 2.0F;
         return Mth.clamp(((float)row + into + 0.5F) * rowH - height / 2.0F, -most, most);
      } else {
         return 0.0F;
      }
   }

   static float linesView(boolean sky, float size, double fovDeg, float above) {
      double unit = Math.tan((double)(rowAngle(sky, size) * (float) (Math.PI / 180.0))) / 10.0;
      double view = 1.7F * Math.tan(Math.max(0.0, fovDeg / 2.0 - (double)Math.abs(above)) * (float) (Math.PI / 180.0)) / unit;
      return Double.isNaN(view) ? Float.POSITIVE_INFINITY : (float)view;
   }

   static float slotAlpha(SkyLyricsConfig cfg, float r) {
      float prev = cfg.showPrevious ? 0.5F : 0.0F;
      float next = cfg.showNext ? 0.42F : 0.0F;
      if (r <= -1.0F) {
         return prev * (2.0F + r);
      } else if (r < 0.0F) {
         return Mth.lerp(r + 1.0F, prev, 1.0F);
      } else {
         return r <= 1.0F ? Mth.lerp(r, 1.0F, next) : next * (2.0F - r);
      }
   }

   private String capitals(int index, String raw) {
      if (this.capsOf != this.shown) {
         this.capsOf = this.shown;
         int n = this.shown.lines().size();
         this.capsFrom = new String[n];
         this.caps = new String[n];
      }

      if (index >= 0 && index < this.caps.length) {
         if (this.capsFrom[index] != raw) {
            this.capsFrom[index] = raw;
            this.caps[index] = WorldWords.capitals(raw);
         }

         return this.caps[index];
      } else {
         return WorldWords.capitals(raw);
      }
   }

   static int[] rowStarts(String text, List<String> rows) {
      int[] cps = text.codePoints().toArray();
      int[] starts = new int[rows.size()];
      int at = 0;

      for (int r = 0; r < starts.length; r++) {
         while (at < cps.length && cps[at] == 32) {
            at++;
         }

         starts[r] = at;
         int[] row = rows.get(r).codePoints().toArray();

         for (int i = 0; i < row.length; i++) {
            at++;
            if (row[i] == 32 && (i + 1 == row.length || row[i + 1] != 32)) {
               while (at < cps.length && cps[at] == 32) {
                  at++;
               }
            }
         }
      }

      return starts;
   }

   static float fillOf(float sungChars, int rowStart, int group) {
      return Mth.clamp(sungChars - (float)(rowStart + group), 0.0F, 1.0F);
   }

   static float progress(long time, long start, long end) {
      return Mth.clamp((float)(time - start) / (float)Math.max(1L, end - start), 0.0F, 2.0F);
   }

   static float wordGrowth(float sungChars, float start, float end, float highlight) {
      float in = smooth((sungChars - start) / 1.5F);
      float out = smooth((end + 1.5F - sungChars) / 1.5F);
      return 1.0F + 0.14F * in * out * highlight;
   }

   private static float smooth(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   static float pulse(float t) {
      if (Float.isNaN(t) || t < 0.0F || t >= 0.71999997F) {
         return 0.0F;
      } else if (t < 0.07F) {
         return t / 0.07F;
      } else {
         float k = 1.0F - (t - 0.07F) / 0.65F;
         return k * k;
      }
   }

   private static int[] wordRanks(String row) {
      return RANKS.computeIfAbsent(row, LyricsRenderer::computeWordRanks);
   }

   static int[] computeWordRanks(String row) {
      int[] cps = row.codePoints().toArray();
      int[] rank = new int[cps.length];
      int w = -1;
      int i = 0;

      while (i < cps.length) {
         if (cps[i] == 32) {
            rank[i++] = Math.max(0, w);
         } else {
            int start = i;

            boolean cjk;
            for (cjk = false; i < cps.length && cps[i] != 32; i++) {
               cjk |= WorldWords.cjk(cps[i]);
            }

            if (!cjk) {
               Arrays.fill(rank, start, i, ++w);
            } else {
               int at = start;

               for (int[] unit : WorldWords.cjkUnits(cps, start, i)) {
                  Arrays.fill(rank, at, unit[1], ++w);
                  at = unit[1];
               }

               Arrays.fill(rank, at, i, w);
            }
         }
      }

      return rank;
   }

   private static int[][] wordBounds(String row) {
      return BOUNDS.computeIfAbsent(row, r -> {
         int[] rank = wordRanks(r);
         int[] cps = r.codePoints().toArray();
         int words = wordCount(r);
         int[] first = new int[words];
         int[] last = new int[words];
         Arrays.fill(first, Integer.MAX_VALUE);

         for (int i = 0; i < cps.length; i++) {
            if (cps[i] != 32) {
               first[rank[i]] = Math.min(first[rank[i]], i);
               last[rank[i]] = Math.max(last[rank[i]], i);
            }
         }

         return new int[][]{first, last};
      });
   }

   static int wordCount(String row) {
      int[] rank = wordRanks(row);
      boolean any = false;

      for (int i = 0; i < row.length() && !any; i++) {
         any = row.charAt(i) != ' ';
      }

      return any ? rank[rank.length - 1] + 1 : 0;
   }

   static boolean endsWithPause(String word) {
      int end = word.length();

      while (end > 0 && LyricsRenderer.Display.directionMark(word.charAt(end - 1))) {
         end--;
      }

      return end > 0 && ",.;:!?…،؟。、，！？".indexOf(word.charAt(end - 1)) >= 0;
   }

   static LyricsRenderer.ArcWords arcWords(String text) {
      List<String> words = new ArrayList<>();
      List<Integer> first = new ArrayList<>();
      List<Boolean> tight = new ArrayList<>();
      int[] cps = text.codePoints().toArray();
      int i = 0;

      while (i < cps.length) {
         if (cps[i] == 32) {
            i++;
         } else {
            int start = i;

            while (i < cps.length && cps[i] != 32) {
               i++;
            }

            boolean cjk = false;

            for (int k = start; k < i && !cjk; k++) {
               cjk = WorldWords.cjk(cps[k]);
            }

            if (!cjk) {
               words.add(new String(cps, start, i - start));
               first.add(start);
               tight.add(false);
            } else {
               List<int[]> units = WorldWords.cjkUnits(cps, start, i);

               for (int u = 0; u < units.size(); u++) {
                  int[] unit = units.get(u);
                  words.add(new String(cps, unit[0], unit[1] - unit[0]));
                  first.add(unit[0]);
                  tight.add(u + 1 < units.size());
               }
            }
         }
      }

      boolean[] tightArr = new boolean[tight.size()];

      for (int k = 0; k < tightArr.length; k++) {
         tightArr[k] = tight.get(k);
      }

      return new LyricsRenderer.ArcWords(words, first.stream().mapToInt(Integer::intValue).toArray(), tightArr);
   }

   static List<String> wrap(Font font, Style style, String text, float maxWidth) {
      return wrap(font.getSplitter(), style, text, maxWidth);
   }

   static List<String> wrap(StringSplitter splitter, Style style, String text, float maxWidth) {
      boolean rtl = WorldWords.rightToLeft(text);
      return wrap(s -> (double)LyricsFont.width(splitter, style, LyricsRenderer.Display.shown(s, rtl)), text, maxWidth);
   }

   static List<String> wrap(ToDoubleFunction<String> width, String text, float maxWidth) {
      List<String> rows = new ArrayList<>();
      if (width.applyAsDouble(text) <= (double)maxWidth) {
         rows.add(text);
         return rows;
      } else {
         int rowsNeeded = (int)Math.ceil(width.applyAsDouble(text) / (double)maxWidth);
         float target = (float)Math.min((double)maxWidth, width.applyAsDouble(text) / (double)rowsNeeded + 12.0);
         StringBuilder row = new StringBuilder();

         for (String word : text.split(" ")) {
            if (!word.isEmpty()) {
               List<String> pieces = fitPieces(width, breakPoints(word), maxWidth);

               for (int p = 0; p < pieces.size(); p++) {
                  String piece = pieces.get(p);
                  String candidate = row.isEmpty() ? piece : row + (p == 0 ? " " : "") + piece;
                  if (!row.isEmpty() && width.applyAsDouble(candidate) > (double)target) {
                     rows.add(row.toString());
                     row.setLength(0);
                     row.append(piece);
                  } else {
                     row.setLength(0);
                     row.append(candidate);
                  }
               }
            }
         }

         if (!row.isEmpty()) {
            rows.add(row.toString());
         }

         return rows;
      }
   }

   private static List<String> fitPieces(ToDoubleFunction<String> width, List<String> pieces, float maxWidth) {
      List<String> out = new ArrayList<>();

      for (String piece : pieces) {
         boolean thai = piece.codePoints().anyMatch(cp -> UnicodeScript.of(cp) == UnicodeScript.THAI);
         if (!thai && width.applyAsDouble(piece) <= (double)maxWidth) {
            out.add(piece);
         } else {
            for (String part : lineBreaks(piece)) {
               String rest = part;

               while (width.applyAsDouble(rest) > (double)maxWidth && rest.length() > 1) {
                  String head = TextCut.prefix(rest, s -> width.applyAsDouble(s) <= (double)maxWidth);
                  if (head.isEmpty()) {
                     head = firstCharacter(rest);
                  }

                  out.add(head);
                  rest = rest.substring(head.length());
               }

               if (!rest.isEmpty()) {
                  out.add(rest);
               }
            }
         }
      }

      return out;
   }

   private static String firstCharacter(String text) {
      return TextCut.head(text);
   }

   static List<String> lineBreaks(String word) {
      List<String> out = new ArrayList<>();
      BreakIterator it = BreakIterator.getLineInstance(Locale.ROOT);
      it.setText(word);
      int from = 0;

      for (int to = it.next(); to != -1; to = it.next()) {
         out.add(word.substring(from, to));
         from = to;
      }

      return out;
   }

   static List<String> breakPoints(String word) {
      int[] cps = word.codePoints().toArray();
      if (Arrays.stream(cps).noneMatch(WorldWords::cjk)) {
         return List.of(word);
      } else {
         List<String> pieces = new ArrayList<>();

         for (int[] unit : WorldWords.cjkUnits(cps, 0, cps.length)) {
            pieces.add(new String(cps, unit[0], unit[1] - unit[0]));
         }

         return pieces;
      }
   }

   private void updateDaylight(Minecraft mc, Camera camera, float dt) {
      ClientLevel level = mc.level;
      float target = 0.0F;
      float sun = 0.0F;
      if (level != null && SkyEffects.overworldSky(level)) {
         float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
         float height = SkyEffects.sunHeight(level, camera, partial);
         if (camera.getFluidInCamera() == FogType.NONE) {
            target = daylight(height, level.getRainLevel(partial));
         }

         sun = sunUp(height);
      }

      this.sunlight = approach(this.sunlight, sun, dt * 2.0F);
      this.daylight = approach(this.daylight, Math.max(target, 0.8F * this.backdrop), dt * 2.0F);
   }

   public void backdrop(float strength) {
      this.backdrop = Mth.clamp(strength, 0.0F, 1.0F);
   }

   static float sunUp(float sunHeight) {
      float s = Mth.clamp(2.0F * sunHeight + 0.25F, 0.0F, 1.0F);
      return 1.0F - (1.0F - s) * (1.0F - s);
   }

   static float daylight(float sunHeight, float rainLevel) {
      return sunUp(sunHeight) * (1.0F - 0.5F * Mth.clamp(rainLevel, 0.0F, 1.0F));
   }

   private void updateColor(SkyLyricsConfig cfg, float dt, long now, int line) {
      int target = switch (cfg.colorMode) {
         case ALBUM -> this.art.color();
         case FIXED -> cfg.color;
         case RAINBOW -> Color.HSBtoRGB(SkyClock.cycle(now, 16000000000L), 0.55F, 1.0F) & 16777215;
         case TIME -> timeOfDay(this.sunlight);
         case EACH_LINE -> lineColor(line);
      };
      float tr = (float)(target >> 16 & 0xFF) / 255.0F;
      float tg = (float)(target >> 8 & 0xFF) / 255.0F;
      float tb = (float)(target & 0xFF) / 255.0F;
      if (!(this.cr < 0.0F) && cfg.colorMode != SkyLyricsConfig.ColorMode.RAINBOW) {
         float k = 1.0F - (float)Math.exp((double)(-dt * 2.5F));
         this.cr = this.cr + (tr - this.cr) * k;
         this.cg = this.cg + (tg - this.cg) * k;
         this.cb = this.cb + (tb - this.cb) * k;
      } else {
         this.cr = tr;
         this.cg = tg;
         this.cb = tb;
      }
   }

   static int lineColor(int index) {
      return LINE_COLORS[Math.floorMod(Math.max(index, 0), LINE_COLORS.length)];
   }

   static int timeOfDay(float day) {
      day = Mth.clamp(day, 0.0F, 1.0F);
      return day < 0.5F ? mix(11772415, 16756101, day * 2.0F) : mix(16756101, 15923199, day * 2.0F - 1.0F);
   }

   private int rgb() {
      return Math.round(this.cr * 255.0F) << 16 | Math.round(this.cg * 255.0F) << 8 | Math.round(this.cb * 255.0F);
   }

   public int color() {
      return this.rgb();
   }

   public float secondsSinceLineChange() {
      return Calm.flashSince(Calm.hideFlashes(), this.clock.flashSince(System.nanoTime()));
   }

   public float secondsSinceFlashStart() {
      return this.clock.flashSince(System.nanoTime());
   }

   private void updateAnchor(SkyLyricsConfig cfg, Camera camera, float dt) {
      float camYaw = camera.yRot();
      float camPitch = camera.xRot();
      if (Float.isFinite(camYaw) && Float.isFinite(camPitch)) {
         if (FollowAnchor.needsInit(this.anchorYaw, this.anchorPitch)) {
            this.anchorYaw = camYaw;
            this.anchorPitch = -cfg.height;
         }

         float[] lock = ViewLock.update(cfg, camYaw, camPitch);
         float targetYaw;
         float targetPitch;
         float speed;
         if (FollowAnchor.floating(cfg.placement, cfg.layout, this.shown.instrumental()) && lock == null) {
            targetYaw = camYaw;
            targetPitch = followPitch(true, camPitch, cfg.height);
            speed = 5.0F;
         } else if (lock != null) {
            float[] at = ViewLock.target(lock, cfg.direction, camYaw, cfg.height);
            targetYaw = at[0];
            targetPitch = at[1];
            speed = 3.0F;
         } else if (cfg.direction == SkyLyricsConfig.Direction.FOLLOW) {
            boolean lazy = FollowAnchor.lazy(cfg.lazyFollow, cfg.layout, this.shown.instrumental());
            this.following = FollowAnchor.following(this.following, lazy, camYaw - this.anchorYaw);
            targetYaw = this.following ? camYaw : this.anchorYaw;
            targetPitch = -cfg.height;
            speed = FollowAnchor.speed(lazy);
         } else {
            targetYaw = cfg.direction.yaw;
            targetPitch = -cfg.height;
            speed = 3.0F;
         }

         float k = dt != 0.0F && !Float.isInfinite(speed) ? 1.0F - (float)Math.exp((double)(-dt * speed)) : 1.0F;
         this.anchorYaw = this.anchorYaw + Mth.wrapDegrees(targetYaw - this.anchorYaw) * k;
         this.anchorPitch = this.anchorPitch + (targetPitch - this.anchorPitch) * k;
      }
   }

   private static float approach(float value, float target, float step) {
      return value < target ? Math.min(target, value + step) : Math.max(target, value - step);
   }

   static float easeInOut(float t) {
      return t < 0.5F ? 4.0F * t * t * t : 1.0F - (float)Math.pow((double)(-2.0F * t + 2.0F), 3.0) / 2.0F;
   }

   private static float easeOutCubic(float t) {
      float u = 1.0F - t;
      return 1.0F - u * u * u;
   }

   static int depthDark(int face, float day) {
      float[] hsb = Color.RGBtoHSB(face >> 16 & 0xFF, face >> 8 & 0xFF, face & 0xFF, null);
      float b = hsb[2] * Mth.lerp(Mth.clamp(day, 0.0F, 1.0F), 0.66F, 0.45F);
      return Color.HSBtoRGB(hsb[0], Math.min(1.0F, hsb[1] * 1.55F), b) & 16777215;
   }

   static int depthLight(int face) {
      int r = Math.min(255, Math.round((float)(face >> 16 & 0xFF) * 1.035F));
      int g = Math.min(255, Math.round((float)(face >> 8 & 0xFF) * 1.035F));
      int b = Math.min(255, Math.round((float)(face & 0xFF) * 1.035F));
      return r << 16 | g << 8 | b;
   }

   private static float easeOutBack(float t) {
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      return 1.0F + c3 * (float)Math.pow((double)(t - 1.0F), 3.0) + c1 * (float)Math.pow((double)(t - 1.0F), 2.0);
   }

   private static int glowOf(int words) {
      SkyLyricsConfig cfg = SkyLyricsConfig.get();
      return cfg.glowPick ? cfg.glowColor : WorldWords.neon(words);
   }

   static int mix(int a, int b, float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      int r = Math.round(Mth.lerp(t, (float)(a >> 16 & 0xFF), (float)(b >> 16 & 0xFF)));
      int g = Math.round(Mth.lerp(t, (float)(a >> 8 & 0xFF), (float)(b >> 8 & 0xFF)));
      int bl = Math.round(Mth.lerp(t, (float)(a & 0xFF), (float)(b & 0xFF)));
      return r << 16 | g << 8 | bl;
   }

   private static final class ArcAnchor {
      float yaw;
      float pitch;
      float side;
      float up;
      boolean fixed;
      long placed;
      long lostSince = -1L;
   }

   static record ArcKey(SkyLyricsConfig.Placement placement, SkyLyricsConfig.Direction direction, float height, float lockYaw, float lockPitch) {
      static LyricsRenderer.ArcKey of(SkyLyricsConfig.Placement placement, SkyLyricsConfig.Direction direction, float height, float[] lock) {
         return new LyricsRenderer.ArcKey(placement, direction, height, lock == null ? Float.NaN : lock[0], lock == null ? Float.NaN : lock[1]);
      }
   }

   private static record ArcShot(int index, float leave, float arrive) {
   }

   private static record ArcSlot(int index, LyricsRenderer.ArcText arc) {
   }

   private static record ArcText(String[] words, float[] widths, int[] firstChar, int total, List<ArcLayout.Group> groups, boolean rtl, float space) {
   }

   static record ArcWords(List<String> words, int[] first, boolean[] tight) {
   }

   interface Canvas {
      void push(float var1, float var2, float var3, float var4);

      void pop();

      default void unwind() {
      }

      void letters(float var1, float var2, FormattedCharSequence var3, boolean var4, int var5, int var6);
   }

   static final class ColorStyles {
      private static final int SIZE = 16;
      private Style base;
      private final int[] rgbs = new int[16];
      private final Style[] styles = new Style[16];
      private int count;
      private int next;

      Style of(Style base, int rgb) {
         if (base != this.base) {
            this.base = base;
            this.count = 0;
            this.next = 0;
         }

         for (int i = 0; i < this.count; i++) {
            if (this.rgbs[i] == rgb) {
               return this.styles[i];
            }
         }

         Style made = base.withColor(rgb);
         int at;
         if (this.count < 16) {
            at = this.count++;
         } else {
            at = this.next;
            this.next = (this.next + 1) % 16;
         }

         this.rgbs[at] = rgb;
         this.styles[at] = made;
         return made;
      }
   }

   static record Display(int[] cps, int[] logical, int[] group) {
      private static final Map<String, LyricsRenderer.Display> CACHE = new LinkedHashMap<String, LyricsRenderer.Display>(256, 0.75F, true) {
         @Override
         protected boolean removeEldestEntry(Entry<String, LyricsRenderer.Display> eldest) {
            return this.size() > 256;
         }
      };
      private static final Map<String, LyricsRenderer.Display> CACHE_RTL = lru();
      private static final Map<String, LyricsRenderer.Display> CACHE_LTR = lru();

      static LyricsRenderer.Display of(String row) {
         LyricsRenderer.Display hit = CACHE.get(row);
         if (hit == null) {
            hit = compute(row, null);
            CACHE.put(row, hit);
         }

         return hit;
      }

      static LyricsRenderer.Display of(String row, boolean rtl) {
         Map<String, LyricsRenderer.Display> cache = rtl ? CACHE_RTL : CACHE_LTR;
         LyricsRenderer.Display hit = cache.get(row);
         if (hit == null) {
            hit = compute(row, rtl);
            cache.put(row, hit);
         }

         return hit;
      }

      static String shown(String row, boolean rtl) {
         int[] cps = compute(row, rtl).cps;
         return new String(cps, 0, cps.length);
      }

      private static Map<String, LyricsRenderer.Display> lru() {
         return new LinkedHashMap<String, LyricsRenderer.Display>(256, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(Entry<String, LyricsRenderer.Display> eldest) {
               return this.size() > 256;
            }
         };
      }

      private static LyricsRenderer.Display compute(String row, @Nullable Boolean rightBase) {
         int[] cps = row.codePoints().toArray();
         int n = cps.length;
         int[] logical = new int[n];
         int i = 0;

         while (i < n) {
            logical[i] = i++;
         }

         int[] cluster = TextCut.clusterStarts(row);
         if (!Bidi.requiresBidi(row.toCharArray(), 0, row.length())) {
            return dropMarks(new LyricsRenderer.Display(cps, logical, cluster));
         } else {
            int[] charToCp = new int[row.length() + 1];
            int off = 0;

            for (int ix = 0; off < row.length(); ix++) {
               int len = Character.charCount(row.codePointAt(off));

               for (int k = 0; k < len; k++) {
                  charToCp[off + k] = ix;
               }

               off += len;
            }

            charToCp[row.length()] = n;
            int[] shaped = joinArabic(row).codePoints().toArray();
            Bidi bidi = new Bidi(row, rightBase == null ? -2 : (rightBase ? 1 : 0));
            int runs = bidi.getRunCount();
            byte[] levels = new byte[runs];
            Integer[] order = new Integer[runs];

            for (int ix = 0; ix < runs; ix++) {
               levels[ix] = (byte)bidi.getRunLevel(ix);
               order[ix] = ix;
            }

            Bidi.reorderVisually(levels, 0, order, 0, runs);
            int[] outCps = new int[n];
            int[] outLogical = new int[n];
            int v = 0;
            Integer[] outGroup = order;
            int k = order.length;

            for (int var17 = 0; var17 < k; var17++) {
               int run = outGroup[var17];
               int from = charToCp[bidi.getRunStart(run)];
               int to = charToCp[bidi.getRunLimit(run)];
               boolean rtl = (bidi.getRunLevel(run) & 1) == 1;

               for (int ix : runOrder(cluster, from, to, rtl)) {
                  if ((shaped[ix] != 32 || cps[ix] == 32) && !arabicMark(cps[ix]) && !directionMark(cps[ix])) {
                     outCps[v] = rtl ? mirror(shaped[ix]) : shaped[ix];
                     outLogical[v++] = ix;
                  }
               }
            }

            int[] outGroupx = new int[v];

            for (int kx = 0; kx < v; kx++) {
               outGroupx[kx] = cluster[outLogical[kx]];
            }

            return new LyricsRenderer.Display(Arrays.copyOf(outCps, v), Arrays.copyOf(outLogical, v), outGroupx);
         }
      }

      private static int[] runOrder(int[] cluster, int from, int to, boolean rtl) {
         int[] order = new int[to - from];
         int k = 0;
         if (!rtl) {
            int i = from;

            while (i < to) {
               order[k++] = i++;
            }

            return order;
         } else {
            int end = to;

            while (end > from) {
               int start = Math.max(from, cluster[end - 1]);
               int i = start;

               while (i < end) {
                  order[k++] = i++;
               }

               end = start;
            }

            return order;
         }
      }

      static String joinArabic(String row) {
         try {
            return new ArabicShaping(9).shape(row);
         } catch (ArabicShapingException var2) {
            return row;
         }
      }

      static boolean directionMark(int cp) {
         return cp == 8206 || cp == 8207 || cp == 1564 || cp >= 8234 && cp <= 8238 || cp >= 8294 && cp <= 8297;
      }

      private static LyricsRenderer.Display dropMarks(LyricsRenderer.Display d) {
         int[] cps = d.cps();
         int v = 0;

         for (int cp : cps) {
            if (!directionMark(cp)) {
               v++;
            }
         }

         if (v == cps.length) {
            return d;
         } else {
            int[] outCps = new int[v];
            int[] outLogical = new int[v];
            v = 0;

            for (int i = 0; i < cps.length; i++) {
               if (!directionMark(cps[i])) {
                  outCps[v] = cps[i];
                  outLogical[v++] = d.logical()[i];
               }
            }

            int[] outGroup = new int[outCps.length];
            v = 0;

            for (int ix = 0; ix < cps.length; ix++) {
               if (!directionMark(cps[ix])) {
                  outGroup[v++] = d.group()[ix];
               }
            }

            return new LyricsRenderer.Display(outCps, outLogical, outGroup);
         }
      }

      static boolean arabicMark(int cp) {
         return Character.getType(cp) == 6 && UnicodeBlock.of(cp) == UnicodeBlock.ARABIC;
      }

      private static int mirror(int cp) {
         return UCharacter.getMirror(cp);
      }
   }

   private final class Draw {
      final LyricsRenderer.Canvas canvas;
      final Font font;
      final SkyLyricsConfig cfg;
      final int color;
      final float wrapWidth;
      final float view;
      final Style base;

      Draw(LyricsRenderer.Canvas canvas, Font font, SkyLyricsConfig cfg, int color, float wrapWidth, float view) {
         Objects.requireNonNull(LyricsRenderer.this);
         super();
         this.canvas = canvas;
         this.font = font;
         this.cfg = cfg;
         this.color = color;
         this.wrapWidth = wrapWidth;
         this.view = view;
         this.base = LyricsFont.sky(cfg);
      }

      List<String> rows(String text) {
         List<String> rows = LyricsRenderer.this.wrapCache.get(text);
         if (rows == null) {
            rows = LyricsRenderer.wrap(this.font, this.base, text, this.wrapWidth);
            LyricsRenderer.this.wrapCache.put(text, rows);
         }

         return rows;
      }

      List<String> romajiRows(String text) {
         List<String> rows = LyricsRenderer.this.romajiRowCache.get(text);
         if (rows == null) {
            rows = LyricsRenderer.wrap(this.font, this.base, text, this.wrapWidth / 0.6F);
            LyricsRenderer.this.romajiRowCache.put(text, rows);
         }

         return rows;
      }

      float[] offsets(String row, LyricsRenderer.Display d, boolean rtl) {
         Map<String, float[]> cache = rtl ? LyricsRenderer.this.offsetCacheRtl : LyricsRenderer.this.offsetCache;
         float[] at = cache.get(row);
         if (at == null) {
            at = new float[d.cps.length + 1];

            for (int v = 1; v <= d.cps.length; v++) {
               at[v] = LyricsFont.width(this.font, this.base, new String(d.cps, 0, v));
            }

            cache.put(row, at);
         }

         return at;
      }

      LyricsRenderer.LineInfo info(String text, List<String> rows) {
         LyricsRenderer.LineInfo info = LyricsRenderer.this.infoCache.get(text);
         if (info == null) {
            info = LyricsRenderer.LineInfo.of(text, rows);
            LyricsRenderer.this.infoCache.put(text, info);
         }

         return info;
      }

      LyricsRenderer.LineInfo romajiInfo(String text, List<String> rows) {
         LyricsRenderer.LineInfo info = LyricsRenderer.this.romajiInfoCache.get(text);
         if (info == null) {
            info = LyricsRenderer.LineInfo.of(text, rows);
            LyricsRenderer.this.romajiInfoCache.put(text, info);
         }

         return info;
      }

      @Nullable
      float[] growth(String row, LyricsRenderer.Display d, int charIndex, float sungChars, float highlight) {
         int n = d.cps.length;
         int[] rank = LyricsRenderer.wordRanks(row);
         int[][] bounds = LyricsRenderer.wordBounds(row);
         int[] first = bounds[0];
         int[] last = bounds[1];
         int words = first.length;
         if (words == 0) {
            return null;
         } else {
            float[] byWord = new float[words];
            boolean any = false;

            for (int w = 0; w < words; w++) {
               float start = (float)(charIndex + first[w]);
               float end = (float)(charIndex + last[w] + 1);
               byWord[w] = LyricsRenderer.wordGrowth(sungChars, start, end, highlight);
               any |= byWord[w] > 1.001F;
            }

            if (!any) {
               return null;
            } else {
               float[] grow = new float[n];

               for (int v = 0; v < n; v++) {
                  grow[v] = d.cps[v] == 32 ? 1.0F : byWord[rank[d.logical[v]]];
               }

               return grow;
            }
         }
      }

      static String drawn(String word, boolean rtl) {
         int[] cps = LyricsRenderer.Display.of(word, rtl).cps();
         return new String(cps, 0, cps.length);
      }

      LyricsRenderer.ArcText arcText(int index, String text) {
         LyricsRenderer.ArcWords split = LyricsRenderer.arcWords(text);
         List<String> words = split.words();
         int[] cps = text.codePoints().toArray();
         int n = words.size();
         float[] widths = new float[n];
         boolean[] pause = new boolean[n];
         int[] firstChar = new int[n];
         boolean rtl = WorldWords.rightToLeft(text);
         List<TopBarWords.Piece> pieces = new ArrayList<>(n);

         for (int w = 0; w < n; w++) {
            String word = words.get(w);
            widths[w] = LyricsFont.width(this.font, this.base, drawn(word, rtl));
            pause[w] = LyricsRenderer.endsWithPause(word);
            firstChar[w] = split.first()[w];
            pieces.add(new TopBarWords.Piece(word, w == 0 || split.tight() == null || !split.tight()[w - 1]));
         }

         float space = LyricsFont.width(this.font, this.base, " ");
         List<ArcLayout.Group> groups = ArcLayout.fit(
            widths, pause, split.tight(), space, ArcLayout.seed(index, text), TopBarWords.visualRanks(pieces), LyricsRenderer.this.arcFitRoom
         );
         return new LyricsRenderer.ArcText(words.toArray(String[]::new), widths, firstChar, Math.max(1, cps.length), groups, rtl, space);
      }

      void arcLine(LyricsRenderer.ArcShot shot, long time, long now) {
         int index = shot.index();
         LyricLine line = LyricsRenderer.this.shown.get(index);
         String text = this.cfg.uppercase ? LyricsRenderer.this.capitals(index, line.text()) : line.text();
         List<LyricsRenderer.ArcSlot> slots = LyricsRenderer.this.arcCache.computeIfAbsent(text, k -> new ArrayList<>(1));
         LyricsRenderer.ArcText arc = null;

         for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i).index() == index) {
               arc = slots.get(i).arc();
               break;
            }
         }

         if (arc == null) {
            arc = this.arcText(index, text);
            slots.add(new LyricsRenderer.ArcSlot(index, arc));
         }

         boolean leaving = shot.leave() >= 0.0F;
         float leave = leaving ? shot.leave() : 0.0F;
         float alpha = LyricsRenderer.this.visibility
            * this.cfg.opacity
            * (1.0F - leave)
            * shot.arrive()
            * (leaving ? 1.0F : LyricsRenderer.staleFade(LyricsRenderer.this.shown, index, time));
         if (!(alpha <= 0.01F)) {
            boolean timed = this.cfg.karaoke && LyricsRenderer.this.shown.synced();
            long start = line.timeMs();
            long end = LyricsRenderer.this.shown.sungEnd(index);
            long sungAt = time - 150L - 100L;
            float since = (float)(now - LyricsRenderer.this.clock.changedAt()) / 1.0E9F;
            int dark = LyricsRenderer.depthDark(this.color, LyricsRenderer.this.daylight);
            int light = LyricsRenderer.depthLight(this.color);
            int words = arc.words().length;
            if (!leaving && !timed) {
               long until = LyricsRenderer.untilNextMs(LyricsRenderer.this.shown, index, time);
               since = LyricsRenderer.paced(
                  since, LyricsRenderer.arcReveal(words), until == Long.MAX_VALUE ? Float.POSITIVE_INFINITY : (float)until / 1000.0F + since
               );
            }

            boolean rtl = arc.rtl();
            int nextWord = -1;
            if (!leaving && timed) {
               for (int w = 0; w < words; w++) {
                  if (wordAt(arc, w, start, end) > sungAt) {
                     nextWord = w;
                     break;
                  }
               }
            }

            float angular = (this.cfg.placement == SkyLyricsConfig.Placement.SKY ? 3.4F : 2.6F) * this.cfg.size;
            float reach = ArcLayout.reach(0.7F * (float)Math.tan((double)(angular * (float) (Math.PI / 180.0))) / 10.0F);
            this.canvas.push(0.0F, -7.4F * LyricsRenderer.easeOutCubic(leave), 0.7F, 0.0F);
            float sungWord = 0.0F;
            if (leaving) {
               sungWord = (float)(words - 1);
            } else if (timed) {
               int wx = 0;
               int ix = 0;

               while (ix < words && wordAt(arc, ix, start, end) <= sungAt) {
                  wx = ix++;
               }

               long at = wordAt(arc, wx, start, end);
               long next = wx + 1 < words ? wordAt(arc, wx + 1, start, end) : end;
               sungWord = (float)wx + Mth.clamp((float)(sungAt - at) / (float)Math.max(1L, next - at), 0.0F, 1.0F);
            } else {
               sungWord = Math.min((float)(words - 1), since / 0.07F);
            }

            float focus = ArcLayout.focus(arc.groups(), sungWord, LyricsRenderer.this.arcViewTall);

            for (ArcLayout.Group g : arc.groups()) {
               if (ArcLayout.worthDrawing(g, reach, focus)) {
                  this.canvas.push(g.x(), g.y() - focus, g.scale(), g.angle());

                  for (int wx = g.from(); wx < g.to(); wx++) {
                     float e = 1.0F;
                     float current = 0.0F;
                     float ahead = 0.0F;
                     if (leaving && timed) {
                        e = LyricsRenderer.leaveReveal(Mth.clamp((float)(sungAt - wordAt(arc, wx, start, end)) / 300.0F, 0.0F, 1.0F), leave);
                     } else if (!leaving && timed) {
                        long at = wordAt(arc, wx, start, end);
                        long next = wx + 1 < words ? wordAt(arc, wx + 1, start, end) : end;
                        e = Mth.clamp((float)(sungAt - at) / 300.0F, 0.0F, 1.0F);
                        if (sungAt >= at) {
                           current = Mth.clamp((float)(next - sungAt) / 250.0F, 0.0F, 1.0F);
                        }
                     } else if (!leaving) {
                        e = LyricsRenderer.arcUntimedShown(since, wx);
                     }

                     if (wx == nextWord) {
                        long before = wx > 0 ? wordAt(arc, wx - 1, start, end) : start;
                        long at = wordAt(arc, wx, start, end);
                        ahead = Mth.lerp(Mth.clamp((float)(sungAt - before) / (float)Math.max(1L, at - before), 0.0F, 1.0F), 0.3F, 0.6F);
                     }

                     e = LyricsRenderer.easeOutCubic(e);
                     if (!(e <= 0.004F) || !(ahead <= 0.0F)) {
                        float cx = g.wordX()[wx - g.from()];
                        float y = -3.5F + (1.0F - e) * 2.6F;
                        float size = ahead > 0.0F ? Mth.lerp(e, 0.75F, 1.0F) : 1.0F;
                        this.canvas.push(cx, 0.0F, size, 0.0F);
                        int count = arc.words().length;
                        this.word(
                           arc.words()[wx],
                           rtl,
                           -arc.widths()[wx] / 2.0F,
                           y,
                           alpha * Math.max(ahead, e),
                           LyricsRenderer.mix(this.toned(count < 2 ? 0.0F : (float)wx / (float)(count - 1)), 16777215, 0.3F * current),
                           dark,
                           light,
                           g.angle(),
                           e > 0.004F
                        );
                        this.canvas.pop();
                     }
                  }

                  this.canvas.pop();
               }
            }

            if (focus == 0.0F && LyricsRenderer.romajiShown(this.cfg, line) && !arc.groups().isEmpty()) {
               float in = leaving ? 1.0F : (timed ? Mth.clamp((float)(sungAt - start) / 300.0F, 0.0F, 1.0F) : LyricsRenderer.arcUntimedShown(since, 0));
               this.arcRomaji(line.latin(), arc, alpha * 0.75F * LyricsRenderer.easeOutCubic(in), dark, light);
            }

            this.canvas.pop();
         }
      }

      private List<String> arcRomajiRows(String text) {
         List<String> rows = LyricsRenderer.this.arcRomajiRowCache.get(text);
         if (rows == null) {
            float room = Math.min(2.0F * LyricsRenderer.this.arcFitRoom * 0.9F, 208.0F);
            rows = LyricsRenderer.wrap(this.font, this.base, text, room / 0.55F);
            LyricsRenderer.this.arcRomajiRowCache.put(text, rows);
         }

         return rows;
      }

      private void arcRomaji(String text, LyricsRenderer.ArcText arc, float alpha, int dark, int light) {
         if (!(alpha <= 0.01F)) {
            List<String> rows = this.arcRomajiRows(text);
            if (!rows.isEmpty()) {
               this.canvas.push(0.0F, LyricsRenderer.arcRomajiCentre(arc.groups(), arc.widths(), arc.space(), rows.size()), 0.55F, 0.0F);
               int face = this.toned(0.5F);

               for (int r = 0; r < rows.size(); r++) {
                  String row = rows.get(r);
                  float width = LyricsFont.width(this.font, this.base, drawn(row, false));
                  this.word(row, false, -width / 2.0F, ((float)r - (float)(rows.size() - 1) / 2.0F) * 10.0F - 3.5F, alpha, face, dark, light, 0.0F, false);
               }

               this.canvas.pop();
            }
         }
      }

      private int toned(float along) {
         return WorldWords.toned(this.color, this.cfg.twoTone ? this.cfg.toneColor : -1, along);
      }

      private void word(String word, boolean rtl, float x, float y, float alpha, int face, int dark, int light, float angle, boolean withDepth) {
         LyricsRenderer.Display d = LyricsRenderer.Display.of(word, rtl);
         int argb = Math.max(4, Math.round(alpha * 255.0F)) << 24 | 16777215;
         if (this.cfg.glow > 0.01F) {
            int halo = LyricsRenderer.mix(LyricsRenderer.glowOf(face), 0, 0.75F * LyricsRenderer.this.daylight);
            LyricsRenderer.glowRing(this.canvas, x, y, this.colored(d, halo), this.cfg.glow, alpha, halo, LyricsRenderer.this.light);
         }

         if (this.cfg.depth && withDepth) {
            float sin = Mth.sin((double)(angle * (float) (Math.PI / 180.0)));
            float cos = Mth.cos((double)(angle * (float) (Math.PI / 180.0)));
            this.canvas.letters(x + sin * 1.05F, y + cos * 1.05F, this.colored(d, dark), false, argb, 2);
            this.canvas.letters(x - sin * 0.5F, y - cos * 0.5F, this.colored(d, light), false, argb, 1);
         }

         this.canvas.letters(x, y, this.colored(d, face), this.cfg.shadow && !this.cfg.depth, argb, 0);
      }

      private static long wordAt(LyricsRenderer.ArcText arc, int w, long start, long end) {
         return start + (end - start) * (long)arc.firstChar()[w] / (long)arc.total();
      }

      private FormattedCharSequence colored(LyricsRenderer.Display d, int rgb) {
         Style style = LyricsRenderer.this.colors.of(this.base, rgb);
         return sink -> {
            for (int v = 0; v < d.cps.length; v++) {
               if (!sink.accept(v, style, d.cps[v])) {
                  return false;
               }
            }

            return true;
         };
      }

      void line(String text, float y, float scale, float alpha, float highlight, float sung, int maxChars, float wordsT, float flareT) {
         this.line(text, null, y, scale, alpha, highlight, sung, maxChars, wordsT, flareT);
      }

      void line(
         String text, @Nullable List<String> given, float y, float scale, float alpha, float highlight, float sung, int maxChars, float wordsT, float flareT
      ) {
         alpha *= this.cfg.opacity;
         if (!(alpha <= 0.01F)) {
            List<String> rows = given != null ? given : this.rows(text);
            if (!rows.isEmpty()) {
               LyricsRenderer.LineInfo info = given != null ? this.romajiInfo(text, rows) : this.info(text, rows);
               int[] starts = info.starts;
               int total = info.total;
               int words = info.words;
               float sungChars = sung * (float)total;
               float stagger = LyricsRenderer.wordStagger(words);
               float day = LyricsRenderer.this.daylight;
               int bright = LyricsRenderer.mix(this.color, 16777215, 0.55F - 0.08F * day);
               int dim = LyricsRenderer.mix(this.color, 0, 0.45F - 0.4F * day);
               int secondary = LyricsRenderer.mix(this.color, 16777215, 0.25F - 0.25F * day);
               int halo = LyricsRenderer.mix(LyricsRenderer.glowOf(this.color), 0, 0.75F * day);
               int tone = this.cfg.twoTone ? this.cfg.toneColor : -1;
               int brightTo = tone < 0 ? bright : LyricsRenderer.mix(tone, 16777215, 0.55F - 0.08F * day);
               int dimTo = tone < 0 ? dim : LyricsRenderer.mix(tone, 0, 0.45F - 0.4F * day);
               int secondaryTo = tone < 0 ? secondary : LyricsRenderer.mix(tone, 16777215, 0.25F - 0.25F * day);
               int haloTo = tone < 0 ? halo : LyricsRenderer.mix(LyricsRenderer.glowOf(tone), 0, 0.75F * day);
               int letters = total;
               float haloWeight = 1.0F + 0.9F * day;
               boolean byWord = !Float.isNaN(wordsT);
               boolean growing = this.cfg.growWord && this.cfg.karaoke && LyricsRenderer.this.shown.synced() && highlight > 0.01F && sung > 0.0F;
               this.canvas.push(0.0F, y, scale, 0.0F);
               float top = (float)(-rows.size()) * 10.0F / 2.0F;
               boolean rtl = info.rtl;
               int wordIndex = 0;

               for (int r = 0; r < rows.size(); r++) {
                  String row = rows.get(r);
                  int charIndex = starts[r];
                  LyricsRenderer.Display d = LyricsRenderer.Display.of(row, rtl);
                  int n = d.cps.length;
                  if (LyricsRenderer.this.scratchReveal.length < n) {
                     LyricsRenderer.this.scratchReveal = new float[n * 2];
                     LyricsRenderer.this.scratchFlare = new float[n * 2];
                  }

                  float[] reveal = LyricsRenderer.this.scratchReveal;
                  float[] flare = LyricsRenderer.this.scratchFlare;
                  int[] rank = LyricsRenderer.wordRanks(row);

                  for (int v = 0; v < n; v++) {
                     int ci = charIndex + d.group[v];
                     int word = wordIndex + rank[d.logical[v]];
                     float wordStart = byWord ? (float)word * stagger : 0.0F;
                     float f = 1.0F;
                     if (maxChars >= 0 && ci >= maxChars) {
                        f = 0.0F;
                     } else if (byWord) {
                        f = LyricsRenderer.wordShown(wordsT, word, words);
                     }

                     reveal[v] = f;
                     flare[v] = Float.isNaN(flareT) ? 0.0F : LyricsRenderer.pulse(flareT - wordStart - (byWord ? 0.15F : 0.0F)) * highlight;
                  }

                  float[] at = this.offsets(row, d, rtl);
                  float[] grow = growing ? this.growth(row, d, charIndex, sungChars, highlight) : null;
                  if (grow != null) {
                     if (LyricsRenderer.this.scratchSpread.length < n + 1) {
                        LyricsRenderer.this.scratchSpread = new float[n * 2 + 1];
                     }

                     float[] spread = LyricsRenderer.this.scratchSpread;
                     spread[0] = 0.0F;

                     for (int v = 0; v < n; v++) {
                        spread[v + 1] = spread[v] + (at[v + 1] - at[v]) * grow[v];
                     }

                     at = spread;
                  }

                  float x = -at[n] / 2.0F;
                  float ry = top + (float)r * 10.0F + 1.0F;
                  int from = 0;

                  while (from < n) {
                     int to = from + 1;

                     while (to < n && (reveal[to] == reveal[from] && flare[to] == flare[from] && (grow == null || grow[to] == grow[from]) || d.cps[to] == 32)) {
                        to++;
                     }

                     float f = reveal[from];
                     if (f > 0.004F) {
                        float sx = x + at[from];
                        float e = 1.0F - (1.0F - f) * (1.0F - f);
                        float sy = ry + (byWord ? (1.0F - e) * 3.0F : 0.0F);
                        float size = grow == null ? 1.0F : grow[from];
                        if (size != 1.0F) {
                           float cy = ry + 3.5F;
                           this.canvas.push(sx, cy, size, 0.0F);
                           sx = 0.0F;
                           sy -= cy;
                        }

                        float fl = flare[from];
                        int a0 = from;
                        int a1 = to;
                        LyricsRenderer.LastStyle last = new LyricsRenderer.LastStyle();
                        FormattedCharSequence seq = sink -> {
                           for (int v = a0; v < a1; v++) {
                              float fill = LyricsRenderer.fillOf(sungChars, charIndex, d.group[v]);
                              Style st;
                              if (tone < 0 && last.style != null && fill == last.fill) {
                                 st = last.style;
                              } else {
                                 int c = LyricsRenderer.mix(
                                    LyricsRenderer.mix(secondary, LyricsRenderer.mix(dim, bright, fill), highlight), 16777215, 0.35F * fl
                                 );
                                 if (tone >= 0) {
                                    float t = letters < 2 ? 0.0F : (float)(charIndex + d.group[v]) / (float)(letters - 1);
                                    int shade = LyricsRenderer.mix(
                                       LyricsRenderer.mix(secondaryTo, LyricsRenderer.mix(dimTo, brightTo, fill), highlight), 16777215, 0.35F * fl
                                    );
                                    c = LyricsRenderer.mix(c, shade, t);
                                 }

                                 if (last.style == null || c != last.color) {
                                    last.style = LyricsRenderer.this.colors.of(this.base, c);
                                    last.color = c;
                                 }

                                 last.fill = fill;
                                 st = last.style;
                              }

                              if (!sink.accept(v, st, d.cps[v])) {
                                 return false;
                              }
                           }

                           return true;
                        };
                        float ga = (this.cfg.glow + 0.9F * fl) * alpha * Mth.lerp(day, 0.25F + 0.75F * highlight, 0.7F + 0.3F * highlight) * f * haloWeight;
                        if (ga > 0.02F) {
                           FormattedCharSequence glowSeq = sink -> {
                              for (int v = a0; v < a1; v++) {
                                 Style glowStyle = tone < 0
                                    ? this.base
                                    : LyricsRenderer.this.colors
                                       .of(
                                          this.base,
                                          LyricsRenderer.mix(halo, haloTo, letters < 2 ? 0.0F : (float)(charIndex + d.group[v]) / (float)(letters - 1))
                                       );
                                 if (!sink.accept(v, glowStyle, d.cps[v])) {
                                    return false;
                                 }
                              }

                              return true;
                           };

                           for (int ring = 1; ring <= 2; ring++) {
                              int copies = LyricsRenderer.glowCopies(ring, ga, LyricsRenderer.this.light);
                              if (copies != 0) {
                                 float radius = (float)ring * 0.85F * (1.0F + 0.7F * fl);
                                 int alphaByte = Math.min(255, Math.round(ga * (ring == 1 ? 1.28F : 0.64F) / (float)copies * 255.0F));
                                 if (LyricsRenderer.glowVisible(alphaByte)) {
                                    int glowColor = alphaByte << 24 | halo;
                                    float offset = ring == 1 ? (float) Math.PI / (float)copies : (float) (Math.PI / 4);

                                    for (int k = 0; k < copies; k++) {
                                       float ang = (float)k * (float) (Math.PI * 2) / (float)copies + offset;
                                       this.canvas
                                          .letters(sx + Mth.cos((double)ang) * radius, sy + Mth.sin((double)ang) * radius, glowSeq, false, glowColor, 1);
                                    }
                                 }
                              }
                           }
                        }

                        this.canvas.letters(sx, sy, seq, this.cfg.shadow, Math.max(4, Math.round(alpha * f * 255.0F)) << 24 | 16777215, 0);
                        if (size != 1.0F) {
                           this.canvas.pop();
                        }
                     }

                     from = to;
                  }

                  wordIndex += info.rowWords[r];
               }

               this.canvas.pop();
            }
         }
      }
   }

   private static final class LastStyle {
      @Nullable
      Style style;
      int color;
      float fill = Float.NaN;
   }

   static final class LineInfo {
      final int[] starts;
      final int total;
      final int words;
      final int[] rowWords;
      final boolean rtl;

      private LineInfo(int[] starts, int total, int words, int[] rowWords, boolean rtl) {
         this.starts = starts;
         this.total = total;
         this.words = words;
         this.rowWords = rowWords;
         this.rtl = rtl;
      }

      static LyricsRenderer.LineInfo of(String text, List<String> rows) {
         int[] starts = LyricsRenderer.rowStarts(text, rows);
         int last = rows.size() - 1;
         int total = last < 0 ? 0 : starts[last] + rows.get(last).codePointCount(0, rows.get(last).length());
         int[] rowWords = new int[rows.size()];
         int words = 0;

         for (int r = 0; r < rowWords.length; r++) {
            rowWords[r] = LyricsRenderer.wordCount(rows.get(r));
            words += rowWords[r];
         }

         return new LyricsRenderer.LineInfo(starts, total, words, rowWords, WorldWords.rightToLeft(text));
      }
   }

   private static record Pending(List<LyricsRenderer.Spot> spots, float scale, float wrapWidth, float view, long time, long now) {
   }

   private static record ScreenCanvas(GuiGraphicsExtractor g, Font font, int[] depth) implements LyricsRenderer.Canvas {
      ScreenCanvas(GuiGraphicsExtractor g, Font font) {
         this(g, font, new int[1]);
      }

      @Override
      public void unwind() {
         while (this.depth[0] > 0) {
            this.depth[0]--;
            this.g.pose().popMatrix();
         }
      }

      @Override
      public void push(float x, float y, float scale, float angle) {
         this.depth[0]++;
         this.g.pose().pushMatrix();
         this.g.pose().translate(x, y);
         if (angle != 0.0F) {
            this.g.pose().rotate(angle * (float) (Math.PI / 180.0));
         }

         this.g.pose().scale(scale, scale);
      }

      @Override
      public void pop() {
         this.depth[0]--;
         this.g.pose().popMatrix();
      }

      @Override
      public void letters(float x, float y, FormattedCharSequence seq, boolean shadow, int argb, int behind) {
         this.g.pose().pushMatrix();

         try {
            this.g.pose().translate(x, y);
            this.g.text(this.font, seq, 0, 0, argb, shadow);
         } finally {
            this.g.pose().popMatrix();
         }
      }
   }

   private static record Spot(Vector3f offset, Quaternionf orientation, @Nullable LyricsRenderer.ArcShot arc) {
   }

   private static record WorldCanvas(SubmitNodeCollector out, PoseStack pose, DisplayMode mode) implements LyricsRenderer.Canvas {
      @Override
      public void push(float x, float y, float scale, float angle) {
         this.pose.pushPose();
         this.pose.translate(x, y, 0.0F);
         if (angle != 0.0F) {
            this.pose.mulPose(new Quaternionf().rotationZ(angle * (float) (Math.PI / 180.0)));
         }

         this.pose.scale(scale, scale, scale);
      }

      @Override
      public void pop() {
         this.pose.popPose();
      }

      @Override
      public void letters(float x, float y, FormattedCharSequence seq, boolean shadow, int argb, int behind) {
         if (behind > 0) {
            this.pose.pushPose();
            this.pose.translate(0.0F, 0.0F, -0.35F * (float)behind);
         }

         this.out.submitText(this.pose, x, y, seq, shadow, this.mode, 15728880, argb, 0, 0);
         if (behind > 0) {
            this.pose.popPose();
         }
      }
   }
}
