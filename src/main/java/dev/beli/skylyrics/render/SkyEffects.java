package dev.beli.skylyrics.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.beli.skylyrics.lyrics.LyricLine;
import dev.beli.skylyrics.lyrics.Lyrics;
import dev.beli.skylyrics.lyrics.LyricsService;
import dev.beli.skylyrics.media.MediaTracker;
import dev.beli.skylyrics.media.Snapshot;
import dev.beli.skylyrics.media.Track;
import dev.beli.skylyrics.util.Guard;
import java.util.Objects;
import java.util.Random;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.dimension.DimensionType.Skybox;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;

public final class SkyEffects {
   private static final float FADE_SECONDS = 1.5F;
   static final float NIGHT_STARS = 0.5F;
   private static final int TEAL = 3997620;
   private static final int VIOLET = 8015103;
   private static final int DEEP_BLUE = 2775272;
   private static final int MAGENTA = 13782271;
   private static final int RIBBONS = 3;
   static final float SPARKLE_FRONT = 0.78F;
   static final float METEOR_FRONT = 0.76F;
   private static final int SEGMENTS = 80;
   private static final int BLOBS = 7;
   private static final int SLICES = 24;
   private static final int DOTS = 60;
   private static final int SPARKLES = 26;
   private static final int METEORS = 3;
   static final float METEOR_RATE = 0.06666667F;
   private static final float DEG = (float) (Math.PI / 180.0);
   private static final float FULL_STRENGTH = 0.7F;
   static final int SKY_ORDER = -2;
   static final int PAINTED_ORDER = -3;
   static final int FRONT_ORDER = -1;
   static final float FOLLOW_YAW = 90.0F;
   private static final float CONSTELLATION_LAYER = 0.87F;
   private final LyricsRenderer lyrics;
   private final LyricsService service;
   private final AlbumArt art;
   private final MediaTracker tracker;
   private static final String GUARD = "sky effects";
   private final SkyEffects.SkyLayer drawer = this::draw;
   private final SkyEffects.SkyLayer painter = this::drawPainted;
   private final SkyEffects.SkyLayer discDrawer = this::drawEclipseDisc;
   private final SkyEffects.SkyLayer frontDrawer = this::drawFrontFresh;
   private final Random random = new Random();
   private float presence;
   private double clock;
   private long last;
   private final float[] qx = new float[4];
   private final float[] qy = new float[4];
   private final float[] qz = new float[4];
   private final int[] qc = new int[4];
   private int corner;
   private SkyLyricsConfig.SkyEffect effect;
   private boolean starPatterns;
   private float patternShow = Float.NaN;
   private float bx;
   private float by;
   private float bz;
   private float rx;
   private float rz;
   private float ux;
   private float uy;
   private float uz;
   private boolean aurora;
   private boolean nebula;
   private boolean sparkles;
   private float sparkleShow;
   private float sparkleSpread;
   private float skyStars = Float.NaN;
   private float radius;
   private float far;
   private float fade;
   static final float BEAT_REST = 0.75F;
   static final float REST_SECONDS = 1.0F;
   private float beatRest = Float.NaN;
   private float amount;
   private float baseYaw;
   private float pixel;
   private final SkyView view = new SkyView();
   private long viewFrame = -1L;
   private int tint;
   private final SynthwaveSky synthwave = new SynthwaveSky();
   private final MoonlitSky moonlit = new MoonlitSky();
   private final EclipseSky eclipse = new EclipseSky();
   private final GalaxySky galaxy = new GalaxySky();
   private final CometSky comet = new CometSky();
   private final Constellations constellations = new Constellations();
   private final SkyEffects.Target light = new SkyEffects.Target(false);
   private final SkyEffects.Target paint = new SkyEffects.Target(true);
   private float cloudAlpha;
   private int auroraLow;
   private int auroraHigh;
   private int starColor;
   private int meteorColor;
   private final int[] clouds = new int[3];
   private float albumR = -1.0F;
   private float albumG;
   private float albumB;
   private float follow;
   private float albumShare = Float.NaN;
   private float followShare = Float.NaN;
   private float anchorYaw = Float.NaN;
   private float anchorPitch;
   private boolean following;
   private final float[] meteorYaw = new float[3];
   private final float[] meteorElev = new float[3];
   private final float[] meteorAngle = new float[3];
   private final float[] meteorSpeed = new float[3];
   private final float[] meteorLength = new float[3];
   private final float[] meteorAge = new float[3];
   private final float[] meteorLife = new float[3];
   private int meteorsAlive;
   private boolean skyUp;
   static final boolean STARS_DIM_WITH_RAIN = true;
   static final float PAINTED_NEAREST = 0.85F;
   static final SkyLyricsConfig.SkyEffect[] RANDOM_SKIES = new SkyLyricsConfig.SkyEffect[]{
      SkyLyricsConfig.SkyEffect.AURORA,
      SkyLyricsConfig.SkyEffect.NEBULA,
      SkyLyricsConfig.SkyEffect.BOTH,
      SkyLyricsConfig.SkyEffect.SYNTHWAVE,
      SkyLyricsConfig.SkyEffect.ECLIPSE,
      SkyLyricsConfig.SkyEffect.MOONLIGHT,
      SkyLyricsConfig.SkyEffect.GALAXY,
      SkyLyricsConfig.SkyEffect.COMET
   };
   private static final int[] FRONT = new int[]{0, 1, 2, 0, 2, 3};
   private static final int[] BACK = new int[]{3, 2, 1, 3, 1, 0};
   static final float BLOB_WOBBLE_MAX = 1.35F;
   static final float DOT_REACH = 0.02F;
   private static final StarMemo STARS = new StarMemo();

   public void onJoinWorld() {
      this.resetAnchor();
      this.resetShow();
   }

   void resetShow() {
      this.presence = 0.0F;
      this.skyStars = Float.NaN;
      this.beatRest = Float.NaN;
      this.patternShow = Float.NaN;
      this.sparkleShow = 0.0F;
      this.meteorsAlive = 0;
      this.skyUp = false;
      this.last = 0L;
      this.corner = 0;
   }

   void hideSky() {
      this.skyUp = false;
      this.beatRest = Float.NaN;
      this.patternShow = Float.NaN;
      this.albumShare = Float.NaN;
      this.followShare = Float.NaN;
      this.albumR = -1.0F;
      this.sparkleShow = 0.0F;
      this.meteorsAlive = 0;

      for (int i = 0; i < 3; i++) {
         this.meteorAge[i] = this.meteorLife[i];
      }
   }

   void beginFrame() {
      this.corner = 0;
   }

   void resetAnchor() {
      this.anchorYaw = Float.NaN;
      this.following = false;
   }

   boolean anchorNeedsInit() {
      return FollowAnchor.needsInit(this.anchorYaw, this.anchorPitch);
   }

   public SkyEffects(LyricsRenderer lyrics, LyricsService service, AlbumArt art, MediaTracker tracker) {
      this.lyrics = lyrics;
      this.service = service;
      this.art = art;
      this.tracker = tracker;
   }

   static float beat(float since, boolean syncedShown) {
      return beatAt(since, restTarget(since, syncedShown));
   }

   static float restTarget(float since, boolean syncedShown) {
      return !Float.isNaN(since) && syncedShown ? 0.75F : 1.0F;
   }

   static float easeRest(float rest, float target, float dt) {
      if (!Float.isFinite(rest)) {
         return target;
      } else {
         float step = dt * 0.25F / 1.0F;
         return rest < target ? Math.min(target, rest + step) : Math.max(target, rest - step);
      }
   }

   static float beatAt(float since, float rest) {
      return rest + (1.0F - rest) * LyricsRenderer.pulse(since);
   }

   static float easeStars(float current, float target, float dt) {
      if (!Float.isFinite(current)) {
         return target;
      } else {
         float step = dt * 2.0F * 0.5F;
         return current < target ? Math.min(target, current + step) : Math.max(target, current - step);
      }
   }

   static float patternsStep(float show, boolean on, float dt) {
      return fadeStep(show, on, dt);
   }

   static float fadeStep(float show, boolean on, float dt) {
      return Float.isNaN(show) ? (on ? 1.0F : 0.0F) : step(show, on, dt);
   }

   static boolean skyGone(float presence, boolean wanted, boolean open) {
      return presence <= 0.0F || !open;
   }

   static boolean sparklesStarting(float before, float after) {
      return before <= 0.0F && after > 0.0F;
   }

   static float visibility(float starBrightness, float rainLevel, float strength) {
      return visibility(starBrightness, rainLevel, strength, false);
   }

   static float visibility(float starBrightness, float rainLevel, float strength, boolean rainInStars) {
      return clamp01(starBrightness / 0.5F) * (rainInStars ? 1.0F : 1.0F - clamp01(rainLevel)) * clamp01(strength);
   }

   static float starVisibility(float starBrightness, float rainLevel, float strength) {
      return visibility(starBrightness, rainLevel, strength, true);
   }

   private static boolean bossFog(Minecraft mc) {
      return mc.gui.hud.getBossOverlay().shouldCreateWorldFog();
   }

   static boolean presenceTarget(boolean wanted, boolean swapping, boolean open) {
      return wanted && !swapping && open;
   }

   private static boolean skyBlocked(Minecraft mc) {
      if (mc.getCameraEntity() instanceof LivingEntity living && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) {
         return true;
      }

      return false;
   }

   static float presenceStep(float presence, boolean on, boolean open, float dt) {
      return open ? step(presence, on, dt) : 0.0F;
   }

   static float step(float presence, boolean on, float dt) {
      float next = presence + (on ? dt : -dt) / 1.5F;
      return clamp01(next);
   }

   static float smooth(float x) {
      float t = clamp01(x);
      return t * t * (3.0F - 2.0F * t);
   }

   static float radius(int renderDistanceChunks) {
      return Math.min((float)(renderDistanceChunks * 16) * 0.45F, 110.0F);
   }

   static float farRadius(int renderDistanceChunks) {
      float blocks = (float)(renderDistanceChunks * 16);
      float fogStart = blocks - Mth.clamp(blocks / 10.0F, 4.0F, 64.0F);
      return fogStart * 0.9F;
   }

   static float paintedNearest(int renderDistanceChunks) {
      return farRadius(renderDistanceChunks) * 0.85F;
   }

   static SkyLyricsConfig.SkyEffect pick(SkyLyricsConfig.SkyEffect chosen, Track track) {
      if (chosen != SkyLyricsConfig.SkyEffect.RANDOM) {
         return chosen;
      } else {
         int seed = track == null ? 0 : Objects.hash(track.title(), track.artist());
         return RANDOM_SKIES[Math.floorMod(seed * -1640531527, RANDOM_SKIES.length)];
      }
   }

   static boolean waitsForFade(SkyLyricsConfig.SkyEffect shown, SkyLyricsConfig.SkyEffect next, float presence) {
      return shown != null && next != shown && presence > 0.0F;
   }

   static float baseYaw(SkyLyricsConfig.Direction direction) {
      return direction == SkyLyricsConfig.Direction.FOLLOW ? 90.0F : direction.yaw;
   }

   static float endFade(float u) {
      return smooth(u / 0.18F) * smooth((1.0F - u) / 0.18F);
   }

   static int mix(int a, int b, float t) {
      float k = clamp01(t);
      int r = Math.round((float)(a >> 16 & 0xFF) * (1.0F - k) + (float)(b >> 16 & 0xFF) * k);
      int g = Math.round((float)(a >> 8 & 0xFF) * (1.0F - k) + (float)(b >> 8 & 0xFF) * k);
      int bl = Math.round((float)(a & 0xFF) * (1.0F - k) + (float)(b & 0xFF) * k);
      return r << 16 | g << 8 | bl;
   }

   static float meteorRate(float lineSeconds) {
      return lineSeconds <= 0.0F ? 0.06666667F : 0.06666667F * (1.0F + 2.0F * clamp01((5.0F - lineSeconds) / 3.0F));
   }

   static float glint(float wave) {
      float w = 0.5F + 0.5F * wave;
      return w * w * w;
   }

   static float meteorEnvelope(float age, float life) {
      return smooth(age / 0.12F) * smooth((life - age) / 0.35F);
   }

   private static float clamp01(float v) {
      return v < 0.0F ? 0.0F : Math.min(v, 1.0F);
   }

   private static int argb(int rgb, float alpha) {
      return Math.round(clamp01(alpha) * 255.0F) << 24 | rgb;
   }

   public void render(LevelRenderContext context) {
      Guard.run("sky effects", () -> {
         Pose mark = context.poseStack().last();

         try {
            this.draw(context);
         } catch (Throwable var4) {
            LyricsRenderer.unwindTo(context.poseStack(), mark);
            throw var4;
         }
      });
   }

   private void draw(LevelRenderContext context) {
      Minecraft mc = Minecraft.getInstance();
      SkyLyricsConfig cfg = SkyLyricsConfig.get();
      long now = System.nanoTime();
      float dt = this.last == 0L ? 0.0F : Math.min(0.1F, (float)(now - this.last) / 1.0E9F);
      this.last = now;
      this.lyrics.backdrop(0.0F);
      SkyTint.painted(0, 0.0F);
      boolean wanted = cfg.sky != SkyLyricsConfig.SkyEffect.OFF || cfg.constellations || cfg.shootingStars || cfg.twinkle;
      SkyLyricsConfig.SkyEffect next = pick(cfg.sky, this.tracker.track());
      boolean swapping = waitsForFade(this.effect, next, this.presence);
      ClientLevel level = mc.level;
      Camera camera = mc.gameRenderer.mainCamera();
      boolean open = level != null && overworldSky(level) && camera.getFluidInCamera() == FogType.NONE && !skyBlocked(mc) && !bossFog(mc);
      boolean on = presenceTarget(wanted && cfg.enabled && this.tracker.playing() && !Visibility.hidden(mc, cfg), swapping, open);
      this.presence = presenceStep(this.presence, on, open, dt);
      if (!swapping || this.presence <= 0.0F) {
         this.effect = next;
      }

      if (skyGone(this.presence, wanted, open)) {
         this.skyStars = Float.NaN;
         this.hideSky();
      } else {
         float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
         this.skyStars = easeStars(this.skyStars, starBrightness(level, camera, partial), dt);
         boolean syncedShown = cfg.skyPulse && this.lyrics.visible() && this.syncedLyricsShown();
         float since = cfg.skyPulse ? this.lyrics.secondsSinceLineChange() : Float.NaN;
         this.beatRest = easeRest(this.beatRest, restTarget(since, syncedShown), dt);
         this.fade = starVisibility(this.skyStars, level.getRainLevel(partial), cfg.skyStrength) * smooth(this.presence) * beatAt(since, this.beatRest);
         if (this.fade < 0.01F) {
            this.hideSky();
         } else {
            this.clock = this.clock + (double)(dt * cfg.skySpeed.factor);
            this.patternShow = patternsStep(this.patternShow, cfg.constellations, dt);
            this.starPatterns = this.patternShow > 0.0F;
            this.radius = radius(mc.options.getEffectiveRenderDistance());
            this.far = farRadius(mc.options.getEffectiveRenderDistance());
            this.amount = clamp01(this.fade / 0.7F);
            this.lyrics.backdrop(this.painted() ? this.amount : 0.0F);
            if (this.painted()) {
               SkyTint.painted(this.effect == SkyLyricsConfig.SkyEffect.MOONLIGHT ? MoonlitSky.skyColor(20.0F) : SynthwaveSky.skyColor(20.0F), this.amount);
            }

            this.baseYaw = baseYaw(cfg.direction);
            this.pixel = pixelAngle(ScreenLayer.tanHalfV(), (double)mc.options.fov().get().intValue(), mc.getWindow().getHeight());
            this.tint = this.lyrics.color();
            this.radius = radius(mc.options.getEffectiveRenderDistance());
            this.aurora = this.effect == SkyLyricsConfig.SkyEffect.AURORA || this.effect == SkyLyricsConfig.SkyEffect.BOTH;
            this.nebula = this.effect == SkyLyricsConfig.SkyEffect.NEBULA || this.effect == SkyLyricsConfig.SkyEffect.BOTH;
            this.cloudAlpha = this.aurora ? 0.55F : 1.0F;
            float sparkleBefore = this.sparkleShow;
            this.sparkleShow = step(this.sparkleShow, cfg.twinkle && this.lyrics.visible(), dt);
            this.sparkles = this.sparkleShow > 0.0F;
            this.updateColors(cfg, dt);
            if (this.sparkles) {
               if (sparklesStarting(sparkleBefore, this.sparkleShow)) {
                  this.resetAnchor();
               }

               this.updateAnchor(cfg, camera, dt);
               this.sparkles = !this.anchorNeedsInit();
            }

            if (this.sparkles) {
               this.sparkleSpread = Mth.clamp(cfg.size, 0.6F, 1.6F)
                  * (FollowAnchor.floating(cfg.placement, cfg.layout, this.lyrics.instrumental()) ? 0.8F : 1.0F);
            }

            this.skyUp = true;
            this.updateMeteors(cfg, dt);
            if (this.effect != SkyLyricsConfig.SkyEffect.OFF || this.starPatterns || this.sparkles || this.meteorsAlive != 0) {
               OrderedSubmitNodeCollector sky = context.submitNodeCollector().order(-2);
               OrderedSubmitNodeCollector backdrop = context.submitNodeCollector().order(-3);
               OrderedSubmitNodeCollector front = context.submitNodeCollector().order(-1);
               PoseStack pose = context.poseStack();
               pose.pushPose();
               boolean shaders = ScreenLayer.shadersOn();
               if (this.painted()) {
                  backdrop.submitCustomGeometry(pose, PaintedSkyType.get(shaders), this.painter);
               }

               if (!this.painted() || this.sparkles || this.meteorsAlive > 0) {
                  sky.submitCustomGeometry(pose, lightType(shaders), this.drawer);
               }

               if (this.effect == SkyLyricsConfig.SkyEffect.ECLIPSE) {
                  sky.submitCustomGeometry(pose, discType(shaders), this.discDrawer);
                  if (this.sparkles || this.meteorsAlive > 0) {
                     front.submitCustomGeometry(pose, lightType(shaders), this.frontDrawer);
                  }
               }

               pose.popPose();
            }
         }
      }
   }

   static RenderType lightType(boolean shaders) {
      return AddedLightType.get(shaders);
   }

   static RenderType discType(boolean shaders) {
      return PaintedSkyType.get(shaders);
   }

   private boolean painted() {
      return this.effect == SkyLyricsConfig.SkyEffect.SYNTHWAVE || this.effect == SkyLyricsConfig.SkyEffect.MOONLIGHT;
   }

   private SkyView look() {
      long frame = ScreenLayer.frames();
      if (frame != this.viewFrame) {
         ScreenLayer.lookInto(this.view);
         this.viewFrame = frame;
      }

      return this.view;
   }

   private void drawPainted(Pose pose, VertexConsumer vc) {
      this.paint.begin(pose, vc);
      this.look();
      if (this.effect == SkyLyricsConfig.SkyEffect.MOONLIGHT) {
         this.moonlit.draw(this.paint, this.far, this.baseYaw, this.amount, this.clock, this.pixel, this.view);
      } else {
         this.synthwave.draw(this.paint, this.far, this.baseYaw, this.amount, this.clock, this.pixel, this.view);
      }

      if (this.starPatterns) {
         this.constellations
            .drawOver(
               this.paint,
               this.far * 0.87F,
               this.baseYaw,
               this.amount,
               smooth(this.patternShow),
               this.clock,
               this.pixel,
               this.view,
               this.effect == SkyLyricsConfig.SkyEffect.MOONLIGHT ? MoonlitSky.CONSTELLATIONS_BEHIND : SynthwaveSky.CONSTELLATIONS_BEHIND
            );
      }
   }

   private void drawEclipseDisc(Pose pose, VertexConsumer vc) {
      this.paint.begin(pose, vc);
      this.eclipse.drawDisc(this.paint, this.far, this.baseYaw, this.amount, this.look());
   }

   private void updateColors(SkyLyricsConfig cfg, float dt) {
      this.skyColours(cfg.skyColors, this.lyrics.color(), this.art.color(), dt);
      int teal = SkyPalette.recolor(3997620, 3997620, this.tint, this.follow);
      int violet = SkyPalette.recolor(8015103, 3997620, this.tint, this.follow);
      this.auroraLow = mix(mix(teal, this.tint, 0.3F), teal, 0.35F);
      this.auroraHigh = mix(mix(violet, this.tint, 0.5F), this.auroraLow, 0.2F);

      for (int k = 0; k < this.clouds.length; k++) {
         int base = k == 0 ? 8015103 : (k == 1 ? 2775272 : 13782271);
         this.clouds[k] = mix(SkyPalette.recolor(base, 8015103, this.tint, this.follow), this.tint, 0.4F);
      }

      this.starColor = mix(16777215, this.tint, 0.35F);
      this.meteorColor = mix(16777215, this.tint, 0.2F);
   }

   void skyColours(SkyLyricsConfig.SkyColors mode, int lyricsColor, int coverColor, float dt) {
      this.albumShare = fadeStep(this.albumShare, mode == SkyLyricsConfig.SkyColors.ALBUM, dt);
      this.followShare = fadeStep(this.followShare, mode != SkyLyricsConfig.SkyColors.CLASSIC, dt);
      this.tint = lyricsColor;
      if (this.albumShare > 0.0F) {
         float k = this.albumR < 0.0F ? 1.0F : 1.0F - (float)Math.exp((double)(-dt * 2.5F));
         this.albumR = Math.max(this.albumR, 0.0F) + ((float)(coverColor >> 16 & 0xFF) - Math.max(this.albumR, 0.0F)) * k;
         this.albumG = this.albumG + ((float)(coverColor >> 8 & 0xFF) - this.albumG) * k;
         this.albumB = this.albumB + ((float)(coverColor & 0xFF) - this.albumB) * k;
         this.tint = mix(lyricsColor, Math.round(this.albumR) << 16 | Math.round(this.albumG) << 8 | Math.round(this.albumB), smooth(this.albumShare));
      } else {
         this.albumR = -1.0F;
      }

      this.follow = smooth(this.followShare) * SkyPalette.follow(this.tint);
   }

   static float pixelAngle(float tanHalfV, double sliderFovDeg, int windowHeight) {
      float tan = tanHalfV > 0.0F && !Float.isInfinite(tanHalfV) ? tanHalfV : (float)Math.tan(sliderFovDeg * (float) (Math.PI / 180.0) / 2.0);
      return 2.0F * tan / (float)Math.max(1, windowHeight);
   }

   private void updateAnchor(SkyLyricsConfig cfg, Camera camera, float dt) {
      float camYaw = camera.yRot();
      if (Float.isFinite(camYaw) && Float.isFinite(camera.xRot())) {
         if (FollowAnchor.needsInit(this.anchorYaw, this.anchorPitch)) {
            this.anchorYaw = camYaw;
            this.anchorPitch = -cfg.height;
         }

         float targetPitch = -cfg.height;
         float[] lock = ViewLock.update(cfg, camYaw, camera.xRot());
         float targetYaw;
         float speed;
         if (cfg.layout == SkyLyricsConfig.Layout.WORLD && !this.lyrics.instrumental() && this.lyrics.wordsTravel()) {
            targetYaw = camYaw;
            speed = 3.0F;
         } else if (lock != null) {
            targetYaw = lock[0];
            targetPitch = lock[1];
            speed = 3.0F;
         } else if (FollowAnchor.floating(cfg.placement, cfg.layout, this.lyrics.instrumental())) {
            targetYaw = camYaw;
            targetPitch = FollowAnchor.floatingPitch(camera.xRot(), cfg.height);
            speed = 5.0F;
         } else if (cfg.direction == SkyLyricsConfig.Direction.FOLLOW) {
            boolean lazy = FollowAnchor.lazy(cfg.lazyFollow, cfg.layout, this.lyrics.instrumental());
            this.following = FollowAnchor.following(this.following, lazy, camYaw - this.anchorYaw);
            targetYaw = this.following ? camYaw : this.anchorYaw;
            speed = FollowAnchor.speed(lazy);
         } else {
            targetYaw = cfg.direction.yaw;
            speed = 3.0F;
         }

         float k = dt != 0.0F && !Float.isInfinite(speed) ? 1.0F - (float)Math.exp((double)(-dt * speed)) : 1.0F;
         this.anchorYaw = this.anchorYaw + Mth.wrapDegrees(targetYaw - this.anchorYaw) * k;
         this.anchorPitch = this.anchorPitch + (targetPitch - this.anchorPitch) * k;
      }
   }

   private void updateMeteors(SkyLyricsConfig cfg, float dt) {
      this.meteorsAlive = 0;
      int free = -1;

      for (int i = 0; i < 3; i++) {
         if (this.meteorAge[i] < this.meteorLife[i]) {
            this.meteorAge[i] = this.meteorAge[i] + dt;
         }

         if (this.meteorAge[i] < this.meteorLife[i]) {
            this.meteorsAlive++;
         } else {
            free = i;
         }
      }

      float busiest = 0.20000002F;
      if (free >= 0 && cfg.shootingStars && this.random.nextFloat() < busiest * dt && this.random.nextFloat() * busiest < meteorRate(this.lineSeconds(cfg))) {
         this.launch(free);
         this.meteorsAlive++;
      }
   }

   public String startMeteor(float yawDeg, float elevDeg) {
      if (!this.skyUp) {
         return "no meteor (the sky is not shown: off, daytime, indoors or no music)";
      } else if (!SkyLyricsConfig.get().shootingStars) {
         return "no meteor (shootingStars is off)";
      } else {
         this.launch(meteorSlot(this.meteorAge, this.meteorLife), meteorAimYaw(yawDeg), meteorAimElev(elevDeg));
         this.meteorsAlive++;
         return "meteor started";
      }
   }

   static int meteorSlot(float[] age, float[] life) {
      int oldest = 0;

      for (int i = 0; i < age.length; i++) {
         if (age[i] >= life[i]) {
            return i;
         }

         if (age[i] > age[oldest]) {
            oldest = i;
         }
      }

      return oldest;
   }

   static float meteorAimYaw(float playerYawDeg) {
      return Mth.wrapDegrees(playerYawDeg + 180.0F) * (float) (Math.PI / 180.0);
   }

   static float meteorAimElev(float elevDeg) {
      return Mth.clamp(elevDeg, 5.0F, 85.0F) * (float) (Math.PI / 180.0);
   }

   public static float meteorElevFor(float cameraPitchDeg) {
      return Mth.clamp(-cameraPitchDeg, 42.0F, 70.0F);
   }

   private boolean syncedLyricsShown() {
      Lyrics shown = this.service.snapshot().forSong(this.tracker.track()).lyrics();
      return shown != null && shown.synced() && !shown.isEmpty();
   }

   private float lineSeconds(SkyLyricsConfig cfg) {
      Snapshot now = this.tracker.snapshot();
      Track playing = now.track();
      Lyrics shown = this.service.snapshot().forSong(playing).lyrics();
      if (shown != null && shown.synced() && !shown.isEmpty()) {
         int index = shown.indexAt(LyricsRenderer.songTime(this.tracker.positionMs(now), cfg, playing));
         LyricLine line = shown.get(index);
         return line != null && !line.isBreak() ? (float)(shown.endOf(index, line.timeMs() + 5000L) - line.timeMs()) / 1000.0F : 0.0F;
      } else {
         return 0.0F;
      }
   }

   private void launch(int i) {
      float yaw = this.random.nextFloat() * (float) (Math.PI * 2);
      float elev = (42.0F + this.random.nextFloat() * 28.0F) * (float) (Math.PI / 180.0);
      this.launch(i, yaw, elev);
   }

   private void launch(int i, float yaw, float elev) {
      this.meteorYaw[i] = yaw;
      this.meteorElev[i] = elev;
      float slant = (0.12F + this.random.nextFloat() * 0.3F) * (float) Math.PI;
      this.meteorAngle[i] = this.random.nextBoolean() ? -slant : slant - (float) Math.PI;
      this.meteorSpeed[i] = (20.0F + this.random.nextFloat() * 10.0F) * (float) (Math.PI / 180.0);
      this.meteorLength[i] = (7.0F + this.random.nextFloat() * 5.0F) * (float) (Math.PI / 180.0);
      this.meteorLife[i] = 0.6F + this.random.nextFloat() * 0.5F;
      this.meteorAge[i] = 0.0F;
   }

   private void draw(Pose pose, VertexConsumer vc) {
      this.beginFrame();
      this.light.begin(pose, vc);
      this.look();
      if (this.effect == SkyLyricsConfig.SkyEffect.ECLIPSE) {
         this.eclipse.draw(this.light, this.far, this.baseYaw, this.amount, this.clock, this.view);
      }

      if (this.effect == SkyLyricsConfig.SkyEffect.GALAXY) {
         this.galaxy.draw(this.light, this.far, this.baseYaw, this.amount, this.clock, this.view);
      }

      if (this.effect == SkyLyricsConfig.SkyEffect.COMET) {
         this.comet.draw(this.light, this.far, this.baseYaw, this.amount, this.clock, this.view);
      }

      if (this.starPatterns && !this.painted()) {
         this.constellations.draw(this.light, this.far * 0.87F, this.baseYaw, this.amount * smooth(this.patternShow), this.clock, this.pixel, this.view);
      }

      if (this.nebula) {
         this.dots(pose, vc);
      }

      int cloud = this.nebula ? 0 : 7;
      int curtain = this.aurora ? 0 : 3;

      while (cloud < 7 || curtain < 3) {
         if (curtain >= 3 || cloud < 7 && !(ribbonFraction(curtain) >= blobFraction(cloud))) {
            this.blob(pose, vc, cloud++);
         } else {
            this.ribbon(pose, vc, curtain++);
         }
      }

      if (this.effect != SkyLyricsConfig.SkyEffect.ECLIPSE) {
         this.drawFront(pose, vc);
      }
   }

   private void drawFrontFresh(Pose pose, VertexConsumer vc) {
      this.beginFrame();
      this.drawFront(pose, vc);
   }

   private void drawFront(Pose pose, VertexConsumer vc) {
      if (this.sparkles) {
         this.sparkles(pose, vc);
      }

      if (this.meteorsAlive > 0) {
         this.meteors(pose, vc);
      }
   }

   private static void triangles(VertexConsumer vc, Pose pose, float[] x, float[] y, float[] z, int[] c, int[] order) {
      for (int k : order) {
         vc.addVertex(pose, x[k], y[k], z[k]).setColor(c[k]);
      }
   }

   private void vertex(VertexConsumer vc, Pose pose, float yaw, float elev, float r, int color) {
      float h = r * Mth.cos((double)elev);
      this.pointFront(vc, pose, h * Mth.sin((double)yaw), r * Mth.sin((double)elev), -h * Mth.cos((double)yaw), color);
   }

   static float ribbonFraction(int k) {
      return 1.0F - 0.07F * (float)k;
   }

   static float blobFraction(int k) {
      return 0.97F - 0.025F * (float)k;
   }

   static float nearestLayer() {
      return Math.min(blobFraction(6), ribbonFraction(2));
   }

   static float ribbonYaw(double t, int k, float u) {
      float centre = (float)k * 2.1F + 0.6F + SkyClock.phase(t, k % 2 == 0 ? 0.004 : -0.004, 0.0);
      float span = (float)(100 + 20 * k) * (float) (Math.PI / 180.0);
      return centre + (u - 0.5F) * span + 0.07F * Mth.sin((double)SkyClock.phase(t, 0.05, (double)(u * 5.0F + (float)k)));
   }

   static float ribbonBase(double t, int k, float u) {
      float baseElev = (float)(27 + 9 * k) * (float) (Math.PI / 180.0);
      return baseElev + 0.06981317F * Mth.sin((double)SkyClock.phase(t, 0.07, (double)(u * 6.0F + (float)(k * 2))));
   }

   static float ribbonTop(double t, int k, float u, float base) {
      return base + (22.0F + 6.0F * Mth.sin((double)SkyClock.phase(t, 0.09, (double)(u * 9.0F + (float)k)))) * (float) (Math.PI / 180.0);
   }

   static boolean ribbonVisible(SkyView view, float yawA, float yawB, float lowElev, float highElev) {
      float lo = (float)Math.toDegrees((double)Math.min(yawA, yawB)) + 180.0F;
      float hi = (float)Math.toDegrees((double)Math.max(yawA, yawB)) + 180.0F;
      return view.yawVisible(lo, hi) && view.heightVisible((float)Math.toDegrees((double)lowElev), (float)Math.toDegrees((double)highElev));
   }

   static float blobYaw(double t, int k) {
      return (float)k * 0.9F + 0.3F + SkyClock.phase(t, 0.003, 0.0);
   }

   static float blobElev(double t, int k) {
      return (38.0F + 14.0F * Mth.sin((double)((float)k * 1.7F + 1.0F))) * (float) (Math.PI / 180.0)
         + 0.034906585F * Mth.sin((double)SkyClock.phase(t, 0.04, (double)k));
   }

   static boolean blobVisible(SkyView view, float dx, float dy, float dz, float size, float dist) {
      return view.capVisible(dx, dy, dz, (float)Math.atan((double)(size * 1.35F / dist)) * 1.02F);
   }

   static float dotYaw(int i) {
      return (float)i * 2.399963F;
   }

   static float dotElev(int i) {
      return (22.0F + 40.0F * (Mth.sin((double)((float)i * 12.9898F)) * 0.5F + 0.5F)) * (float) (Math.PI / 180.0);
   }

   static boolean dotVisible(SkyView view, float yaw, float elev) {
      float c = Mth.cos((double)elev);
      return view.capVisible(c * Mth.sin((double)yaw), Mth.sin((double)elev), -c * Mth.cos((double)yaw), 0.02F);
   }

   private void ribbon(Pose pose, VertexConsumer vc, int k) {
      double t = this.clock;
      float r = this.radius * ribbonFraction(k);
      int low = this.auroraLow;
      int high = this.auroraHigh;
      float peak = 0.85F * this.fade;
      float prevYaw = 0.0F;
      float prevBase = 0.0F;
      float prevTop = 0.0F;
      float prevB = 0.0F;

      for (int i = 0; i <= 80; i++) {
         float u = (float)i / 80.0F;
         float yaw = ribbonYaw(t, k, u);
         float base = ribbonBase(t, k, u);
         float top = ribbonTop(t, k, u, base);
         float ripple = 0.55F + 0.45F * Mth.sin((double)SkyClock.phase(t, 0.5, (double)(-u * 8.0F + (float)k * 1.7F)));
         float rays = 0.72F
            + 0.28F * Mth.sin((double)SkyClock.phase(t, 0.35, (double)(u * 70.0F + (float)k))) * Mth.sin((double)SkyClock.phase(t, -0.2, (double)(u * 23.0F)));
         float b = peak * ripple * rays * endFade(u);
         if (i > 0 && ribbonVisible(this.view, prevYaw, yaw, Math.min(prevBase, base), Math.max(prevTop, top))) {
            float mid0 = prevBase + (prevTop - prevBase) * 0.14F;
            float mid1 = base + (top - base) * 0.14F;
            int foot = argb(low, 0.0F);
            int lowC0 = argb(low, prevB);
            int lowC1 = argb(low, b);
            int topC = argb(high, 0.0F);
            this.vertex(vc, pose, prevYaw, prevBase, r, foot);
            this.vertex(vc, pose, yaw, base, r, foot);
            this.vertex(vc, pose, yaw, mid1, r, lowC1);
            this.vertex(vc, pose, prevYaw, mid0, r, lowC0);
            this.vertex(vc, pose, prevYaw, mid0, r, lowC0);
            this.vertex(vc, pose, yaw, mid1, r, lowC1);
            this.vertex(vc, pose, yaw, top, r, topC);
            this.vertex(vc, pose, prevYaw, prevTop, r, topC);
         }

         prevYaw = yaw;
         prevBase = base;
         prevTop = top;
         prevB = b;
      }
   }

   private void blob(Pose pose, VertexConsumer vc, int k) {
      double t = this.clock;
      float yaw = blobYaw(t, k);
      float elev = blobElev(t, k);
      float dist = this.radius * blobFraction(k);
      float cosE = Mth.cos((double)elev);
      float dx = cosE * Mth.sin((double)yaw);
      float dy = Mth.sin((double)elev);
      float dz = -cosE * Mth.cos((double)yaw);
      float ux = -dz;
      float ul = Mth.sqrt(ux * ux + dx * dx);
      ux /= ul;
      float uz = dx / ul;
      float vx = dy * uz;
      float vy = dz * ux - dx * uz;
      float vz = -dy * ux;
      float cx = dx * dist;
      float cy = dy * dist;
      float cz = dz * dist;
      float size = dist * (0.36F + 0.08F * Mth.sin((double)((float)k * 1.9F))) * (1.0F + 0.06F * Mth.sin((double)SkyClock.phase(t, 0.12, (double)k)));
      if (blobVisible(this.view, dx, dy, dz, size, dist)) {
         int hue = this.clouds[k % 3];
         float alpha = 0.7F * this.fade * this.cloudAlpha * (0.8F + 0.2F * Mth.sin((double)SkyClock.phase(t, 0.15, (double)(k * 2))));
         int centreC = argb(mix(hue, 16777215, 0.15F), alpha);
         int midC = argb(mix(hue, 2775272, 0.3F), alpha * 0.45F);
         int edgeC = argb(hue, 0.0F);
         float ph = SkyClock.phase(t, 0.05, (double)k);
         float ph2 = SkyClock.phase(t, 0.065, (double)k * 1.3);
         float prevMx = 0.0F;
         float prevMy = 0.0F;
         float prevMz = 0.0F;
         float prevEx = 0.0F;
         float prevEy = 0.0F;
         float prevEz = 0.0F;

         for (int i = 0; i <= 24; i++) {
            float a = (float)i / 24.0F * (float) (Math.PI * 2);
            float wob = 1.0F
               + 0.2F * Mth.sin((double)(3.0F * a + ph))
               + 0.1F * Mth.sin((double)(5.0F * a - ph2 + (float)k))
               + 0.05F * Mth.sin((double)(9.0F * a + (float)k));
            float ca = Mth.cos((double)a);
            float sa = Mth.sin((double)a);
            float lx = ca * ux + sa * vx;
            float ly = sa * vy;
            float lz = ca * uz + sa * vz;
            float mx = cx + lx * size * 0.5F * wob;
            float my = cy + ly * size * 0.5F * wob;
            float mz = cz + lz * size * 0.5F * wob;
            float ex = cx + lx * size * wob;
            float ey = cy + ly * size * wob;
            float ez = cz + lz * size * wob;
            float toSphere = dist / Mth.sqrt(mx * mx + my * my + mz * mz);
            mx *= toSphere;
            my *= toSphere;
            mz *= toSphere;
            toSphere = dist / Mth.sqrt(ex * ex + ey * ey + ez * ez);
            ex *= toSphere;
            ey *= toSphere;
            ez *= toSphere;
            if (i > 0) {
               this.pointFront(vc, pose, cx, cy, cz, centreC);
               this.pointFront(vc, pose, cx, cy, cz, centreC);
               this.pointFront(vc, pose, mx, my, mz, midC);
               this.pointFront(vc, pose, prevMx, prevMy, prevMz, midC);
               this.pointFront(vc, pose, prevMx, prevMy, prevMz, midC);
               this.pointFront(vc, pose, mx, my, mz, midC);
               this.pointFront(vc, pose, ex, ey, ez, edgeC);
               this.pointFront(vc, pose, prevEx, prevEy, prevEz, edgeC);
            }

            prevMx = mx;
            prevMy = my;
            prevMz = mz;
            prevEx = ex;
            prevEy = ey;
            prevEz = ez;
         }
      }
   }

   private void dots(Pose pose, VertexConsumer vc) {
      double t = this.clock;
      int white = this.starColor;

      for (int i = 0; i < 60; i++) {
         float yaw = dotYaw(i);
         float elev = dotElev(i);
         if (dotVisible(this.view, yaw, elev)) {
            float tw = 0.5F + 0.5F * Mth.sin((double)SkyClock.phase(t, 0.6 + (double)(i % 5) * 0.15, (double)((float)i * 3.1F)));
            int c = argb(white, 0.55F * this.fade * tw);
            float s = 0.5F * this.radius / 100.0F;
            float h = this.radius * Mth.cos((double)elev);
            float x = h * Mth.sin((double)yaw);
            float y = this.radius * Mth.sin((double)elev);
            float z = -h * Mth.cos((double)yaw);
            float rx = Mth.cos((double)yaw) * s;
            float rz = Mth.sin((double)yaw) * s;
            this.pointFront(vc, pose, x - rx, y - s, z - rz, c);
            this.pointFront(vc, pose, x + rx, y - s, z + rz, c);
            this.pointFront(vc, pose, x + rx, y + s, z + rz, c);
            this.pointFront(vc, pose, x - rx, y + s, z - rz, c);
         }
      }
   }

   private static float sparkleRing(int i, float spread) {
      return (0.45F + 0.55F * Mth.sqrt(((float)i + 0.5F) / 26.0F)) * spread;
   }

   static float sparkleElev(int i, float centreElev, float spread) {
      return centreElev + Mth.sin((double)((float)i * 2.399963F)) * sparkleRing(i, spread) * 20.0F * (float) (Math.PI / 180.0);
   }

   static float sparkleYaw(int i, float centreYaw, float elev, float spread) {
      return centreYaw
         + Mth.cos((double)((float)i * 2.399963F)) * sparkleRing(i, spread) * 62.0F * (float) (Math.PI / 180.0) / Math.max(0.4F, Mth.cos((double)elev));
   }

   static boolean sparklesVisible(SkyView view, float centreYaw, float centreElev, float spread) {
      float c = Mth.cos((double)centreElev);
      return view.capVisible(
         c * Mth.sin((double)centreYaw), Mth.sin((double)centreElev), -c * Mth.cos((double)centreYaw), spread * 82.0F * (float) (Math.PI / 180.0) + 0.06F
      );
   }

   private void sparkles(Pose pose, VertexConsumer vc) {
      double t = this.clock;
      float r = this.radius * 0.92F;
      r = this.radius * 0.78F;
      float centreYaw = (this.anchorYaw + 180.0F) * (float) (Math.PI / 180.0);
      float centreElev = -this.anchorPitch * (float) (Math.PI / 180.0);
      int clear = argb(this.starColor, 0.0F);
      if (sparklesVisible(this.view, centreYaw, centreElev, this.sparkleSpread)) {
         for (int i = 0; i < 26; i++) {
            float tw = glint(Mth.sin((double)SkyClock.phase(t, 0.8 + (double)(i % 7) * 0.13, (double)((float)i * 2.7F))));
            float alpha = this.fade * smooth(this.sparkleShow) * tw;
            if (!(alpha < 0.01F)) {
               float elev = sparkleElev(i, centreElev, this.sparkleSpread);
               float yaw = sparkleYaw(i, centreYaw, elev, this.sparkleSpread);
               this.basis(yaw, elev, r);
               float s = r * 0.011F * (0.55F + 0.45F * tw) * (0.75F + 0.25F * Mth.sin((double)((float)i * 7.3F)));
               float arm = s * 2.4F;
               float thin = s * 0.22F;
               int c = argb(this.starColor, alpha);
               this.at(vc, pose, -arm, 0.0F, clear);
               this.at(vc, pose, 0.0F, thin, c);
               this.at(vc, pose, arm, 0.0F, clear);
               this.at(vc, pose, 0.0F, -thin, c);
               this.at(vc, pose, 0.0F, -arm, clear);
               this.at(vc, pose, thin, 0.0F, c);
               this.at(vc, pose, 0.0F, arm, clear);
               this.at(vc, pose, -thin, 0.0F, c);
               int core = argb(this.starColor, alpha * 0.6F);
               this.at(vc, pose, -thin * 2.5F, 0.0F, core);
               this.at(vc, pose, 0.0F, thin * 2.5F, core);
               this.at(vc, pose, thin * 2.5F, 0.0F, core);
               this.at(vc, pose, 0.0F, -thin * 2.5F, core);
            }
         }
      }
   }

   private void meteors(Pose pose, VertexConsumer vc) {
      float r = this.radius * 0.95F;
      r = this.radius * 0.76F;
      float w = r * 0.003F;
      int clear = argb(this.meteorColor, 0.0F);

      for (int i = 0; i < 3; i++) {
         float age = this.meteorAge[i];
         if (!(age >= this.meteorLife[i])) {
            float alpha = this.fade * meteorEnvelope(age, this.meteorLife[i]);
            float ca = Mth.cos((double)this.meteorAngle[i]);
            float sa = Mth.sin((double)this.meteorAngle[i]);
            float stretch = 1.0F / Math.max(0.3F, Mth.cos((double)this.meteorElev[i]));
            float head = age * this.meteorSpeed[i];
            float tail = Math.max(0.0F, head - this.meteorLength[i]);
            this.basis(this.meteorYaw[i] + ca * tail * stretch, this.meteorElev[i] + sa * tail, r);
            float tx = this.bx;
            float ty = this.by;
            float tz = this.bz;
            this.basis(this.meteorYaw[i] + ca * head * stretch, this.meteorElev[i] + sa * head, r);
            int c = argb(this.meteorColor, alpha);
            this.at(vc, pose, -sa * w, ca * w, c);
            this.at(vc, pose, ca * w * 2.5F, sa * w * 2.5F, c);
            this.at(vc, pose, sa * w, -ca * w, c);
            this.point(vc, pose, tx, ty, tz, clear);
         }
      }
   }

   private void basis(float yaw, float elev, float r) {
      float sy = Mth.sin((double)yaw);
      float cy = Mth.cos((double)yaw);
      float se = Mth.sin((double)elev);
      float ce = Mth.cos((double)elev);
      this.bx = r * ce * sy;
      this.by = r * se;
      this.bz = -r * ce * cy;
      this.rx = cy;
      this.rz = sy;
      this.ux = -se * sy;
      this.uy = ce;
      this.uz = se * cy;
   }

   private void at(VertexConsumer vc, Pose pose, float right, float up, int color) {
      this.point(vc, pose, this.bx + this.rx * right + this.ux * up, this.by + this.uy * up, this.bz + this.rz * right + this.uz * up, color);
   }

   private void point(VertexConsumer vc, Pose pose, float x, float y, float z, int color) {
      this.corner(x, y, z, color);
      if (this.corner >= 4) {
         this.corner = 0;
         triangles(vc, pose, this.qx, this.qy, this.qz, this.qc, FRONT);
         triangles(vc, pose, this.qx, this.qy, this.qz, this.qc, BACK);
      }
   }

   private void pointFront(VertexConsumer vc, Pose pose, float x, float y, float z, int color) {
      this.corner(x, y, z, color);
      if (this.corner >= 4) {
         this.corner = 0;
         triangles(vc, pose, this.qx, this.qy, this.qz, this.qc, FRONT);
      }
   }

   private void corner(float x, float y, float z, int color) {
      this.qx[this.corner] = x;
      this.qy[this.corner] = y;
      this.qz[this.corner] = z;
      this.qc[this.corner] = color;
      this.corner++;
   }

   static boolean overworldSky(ClientLevel level) {
      return level.dimensionType().skybox() == Skybox.OVERWORLD;
   }

   static float starBrightness(ClientLevel level, Camera camera, float partial) {
      Vec3 at = camera.position();
      long tick = level.getGameTime();
      long dayTime = level.getOverworldClockTime();
      return STARS.get(
         level, camera, tick, dayTime, partial, at.x, at.y, at.z, System.nanoTime() / 1000000L, () -> (double)readStarBrightness(level, camera, partial)
      );
   }

   static void forgetStars() {
      STARS.forget();
   }

   static float sunHeight(ClientLevel level, Camera camera, float partial) {
      return (float)Math.cos(Math.toRadians((double)camera.attributeProbe().getValue(EnvironmentAttributes.SUN_ANGLE, partial).floatValue()));
   }

   private static float readStarBrightness(ClientLevel level, Camera camera, float partial) {
      return camera.attributeProbe().getValue(EnvironmentAttributes.STAR_BRIGHTNESS, partial);
   }

   @FunctionalInterface
   interface SkyLayer extends CustomGeometryRenderer, BiConsumer<Pose, VertexConsumer> {
      @Override
      default void render(Pose pose, VertexConsumer vc) {
         Guard.run("sky effects", this, pose, vc);
      }
   }

   private static final class Target extends SkyCanvas {
      private final boolean lit;
      private final float[] tx = new float[4];
      private final float[] ty = new float[4];
      private final float[] tz = new float[4];
      private final int[] tc = new int[4];
      private int corner;
      private Pose pose;
      private VertexConsumer vc;

      Target(boolean lit) {
         this.lit = lit;
      }

      void begin(Pose pose, VertexConsumer vc) {
         this.corner = 0;
         this.reset();
         this.pose = pose;
         this.vc = vc;
      }

      @Override
      protected void put(float x, float y, float z, int argb) {
         if (this.lit) {
            this.vc.addVertex(this.pose, x, y, z).setColor(argb).setLight(15728880);
         } else {
            this.tx[this.corner] = x;
            this.ty[this.corner] = y;
            this.tz[this.corner] = z;
            this.tc[this.corner] = argb;
            if (++this.corner == 4) {
               this.corner = 0;
               SkyEffects.triangles(this.vc, this.pose, this.tx, this.ty, this.tz, this.tc, SkyEffects.FRONT);
            }
         }
      }
   }
}
