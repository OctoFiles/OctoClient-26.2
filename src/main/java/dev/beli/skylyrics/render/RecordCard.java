package dev.beli.skylyrics.render;

import dev.beli.skylyrics.SkyLyricsClient;
import dev.beli.skylyrics.Tr;
import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.beli.skylyrics.gui.ClipBox;
import dev.beli.skylyrics.media.MediaTracker;
import dev.beli.skylyrics.media.Snapshot;
import dev.beli.skylyrics.media.Track;
import dev.beli.skylyrics.mixin.ChatComponentAccessor;
import dev.beli.skylyrics.mixin.ToastsAccessor;
import dev.beli.skylyrics.util.Guard;
import java.util.BitSet;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Style;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.ChatVisiblity;
import org.jspecify.annotations.Nullable;

public final class RecordCard {
   static final float W = 156.0F;
   static final float H = 46.0F;
   static final float LYRIC_H = 13.0F;
   static final float SIDE_H = 9.0F;
   static final float SIDE_SCALE = 0.8F;
   static final float TIME_SCALE = 0.85F;
   private static final Style TITLE_SMOOTH = Style.EMPTY.withFont(LyricsFont.BOLD);
   private static final Style TITLE_PIXEL = Style.EMPTY.withBold(true);
   static final float MARGIN = 6.0F;
   static final float HOTBAR_HALF = 91.0F;
   static final float OFFHAND_REACH = 120.0F;
   static final float INDICATOR_REACH = 115.0F;
   static final float HOTBAR_UP = 52.0F;
   static final float NAME_UP = 60.0F;
   static final float NAME_UP_SAFE = 46.0F;
   static final float NAME_GAP = 2.0F;
   static final float ARMOUR_GAP = 3.0F;
   static final float BAR_GAP = 3.0F;
   static final int GOOD_ROW = 25;
   static final int BAD_ROW = 51;
   private static final float DISC = 38.0F;
   private static final float PAD = 4.0F;
   private static final float TURNS_PER_SECOND = 0.5555556F;
   private static final float TEXT_SCALE = 0.75F;
   static final int FILL = 1578275;
   static final int FILL_ALPHA = 235;
   private static final int BORDER = 4933221;
   private static final int VINYL = 920850;
   private static final int GROOVE = 2368044;
   private static final int TITLE = 16578815;
   static final int SUB = 9209758;
   static final int SIDE_ALPHA = 230;
   private static final int NO_ART = 3812956;
   private final MediaTracker tracker;
   private final AlbumArt art;
   private final NowPlayingHud hud;
   private float alpha;
   private String lyric = "";
   private final LangText unknownSong = new LangText(() -> Tr.t("Unknown song"));
   private float lyricIn;
   @Nullable
   private String above;
   @Nullable
   private String below;
   private float through;
   @Nullable
   private Snapshot shown;
   private boolean coverShown;
   private int accentShown;
   private float spin;
   private float spinSpeed;
   private long lastFrame;
   private float cardY = Float.NaN;
   private static final int SNOW_BEHIND = Contrast.over(-350743261, 16777215);
   private static final float SLIDE_FROM = 0.15F;
   private static final float SLIDE_TO = 0.75F;
   private static final float LYRIC_FADE_IN = 4.0F;
   static final String REST = "♪";
   private static final float[] GROOVES = new float[]{0.92F, 0.8F, 0.68F};
   static final float F3_REACH = 320.0F;
   static final int TOAST_SLOT = 32;
   static final int MUSIC_TOAST_HEIGHT = 30;
   static final float ACTION_HALF = 90.0F;
   static final float ACTION_LIFT = 75.0F;
   private static final int[] NO_EFFECTS = new int[]{0, 0};
   private long timesPlayedSec = -1L;
   private long timesLengthSec = -1L;
   private String[] timesShown = new String[0];

   public RecordCard(MediaTracker tracker, AlbumArt art, NowPlayingHud hud) {
      this.tracker = tracker;
      this.art = art;
      this.hud = hud;
   }

   public void render(GuiGraphicsExtractor g, DeltaTracker delta) {
      Guard.run("record card", () -> this.draw(g, delta));
   }

   private void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
      Minecraft mc = Minecraft.getInstance();
      SkyLyricsConfig cfg = SkyLyricsConfig.get();
      long now = System.nanoTime();
      long gap = this.lastFrame == 0L ? 0L : now - this.lastFrame;
      float dt = TopBarLayout.frameStep(gap);
      this.lastFrame = now;
      Snapshot reading = this.tracker.snapshot();
      Track track = reading.track();
      boolean want = cfg.enabled
         && cfg.recordCard
         && !track.equals(Track.NONE)
         && !mc.gui.hud.isHidden()
         && !Visibility.hidden(mc, cfg)
         && !Visibility.hiddenByChoice(mc, cfg, this.tracker.playing())
         && (!topCorner(cfg.cardCorner) || !NowPlayingHud.f3Open(mc))
         && (!topCorner(cfg.cardCorner) || !NowPlayingHud.tabListUp(mc));
      int lines = lines(cfg.cardLines, g.guiHeight());
      float h = height(cfg.cardLyrics, lines);
      float[] at = null;
      if (want) {
         at = place(mc, cfg.cardCorner, g.guiWidth(), g.guiHeight(), h);
         want = at != null;
         if (want
            && NowPlayingHud.f3Open(mc)
            && f3Covers(
               cfg.cardCorner,
               new float[]{at[0], at[1], at[0] + 156.0F, at[1] + h},
               true,
               DebugText.recent(now),
               DebugCharts.shown(mc, g.guiWidth(), g.guiHeight())
            )) {
            want = false;
            at = null;
         }

         if (want && pinnedCovers(cfg.cardCorner, new float[]{at[0], at[1], at[0] + 156.0F, at[1] + h}, NowPlayingHud.pinnedLines(mc, now), g.guiHeight())) {
            want = false;
            at = null;
         }
      }

      this.alpha = TopBarLayout.fade(this.alpha, want, gap, NowPlayingHud.gameFrameNs(delta));
      if (this.alpha <= 0.01F) {
         this.cardY = Float.NaN;
         this.shown = null;
      } else {
         this.art.upload();
         reading = this.frameSong(want, reading);
         track = reading.track();
         if (at == null) {
            at = corner(mc, cfg.cardCorner, g.guiWidth(), g.guiHeight(), topRightBottom(mc), h);
            at[1] = Float.isNaN(this.cardY) ? at[1] : this.cardY;
         }

         this.cardY = ease(this.cardY, at[1], dt);
         float x = at[0];
         float y = this.cardY;
         float s = (float)mc.getWindow().getGuiScale();
         this.spinSpeed = TopBarLayout.spinSpeed(this.spinSpeed, this.tracker.playing(), dt);
         this.spin = TopBarLayout.spinStep(this.spin, this.spinSpeed, 0.5555556F, dt, Calm.motion());
         g.pose().pushMatrix();

         try {
            g.pose().scale(1.0F / s, 1.0F / s);
            float px = (float)Math.round(x * s);
            float py = (float)Math.round(y * s);
            float pw = (float)Math.round(156.0F * s);
            float ph = (float)Math.round(h * s);
            float b = (float)Math.max(1, Math.round(s / 2.0F));
            float r = (float)Math.round(8.0F * s);
            NowPlayingHud.roundRect(g, px, py, pw, ph, r, ARGB.color(Math.round(this.alpha * 255.0F), 4933221));
            NowPlayingHud.roundRect(
               g, px + b, py + b, pw - 2.0F * b, ph - 2.0F * b, r - b, ARGB.color(Math.round(this.alpha * 235.0F * cfg.barBackground), 1578275)
            );
            this.drawRecord(g, px + (float)Math.round(4.0F * s), py + (float)Math.round(4.0F * s), (float)Math.round(38.0F * s));
         } finally {
            g.pose().popMatrix();
         }

         Font font = mc.font;
         LyricsFont.checkFonts(font);
         Style var43 = LyricsFont.base(cfg);
         Style bold = cfg.smoothFont ? TITLE_SMOOTH : TITLE_PIXEL;
         float scale = cfg.smoothFont ? 0.75F : 1.0F;
         float tx = x + 4.0F + 38.0F + 6.0F;
         float room = (x + 156.0F - 4.0F - 2.0F - tx) / scale;
         String title = track.title().isEmpty() ? this.unknownSong.get() : track.title();
         String sub = track.artist().isEmpty() ? this.tracker.sourceName() : track.artist();
         text(g, font, bold, NowPlayingHud.clip(font, bold, title, room), tx, y + 11.0F, scale, this.fade(16578815));
         if (!sub.isEmpty()) {
            text(g, font, var43, NowPlayingHud.clip(font, var43, sub, room), tx, y + 21.0F, scale, this.fade(9209758));
         }

         long played = this.tracker.positionMs(reading);
         long length = track.lengthMs();
         float done = TopBarLayout.progress(played, length);
         float lineW = x + 156.0F - 4.0F - 2.0F - tx;
         float lineY = y + 31.0F;
         int accent = this.accentShown;
         if (done >= 0.0F) {
            NowPlayingHud.roundRectGui(g, tx, lineY, lineW, 2.0F, 1.0F, ARGB.color(Math.round(this.alpha * 60.0F), 16777215));
            NowPlayingHud.roundRectGui(g, tx, lineY, Math.max(2.0F, lineW * done), 2.0F, 1.0F, ARGB.color(Math.round(this.alpha * 255.0F), accent));
            float small = smallSize(cfg.smoothFont, scale * 0.85F, s);
            text(g, font, var43, this.timesShown(played, length)[0], tx, lineY + 7.0F, small, this.fade(9209758));
            String left = this.timeLeftShown(played, length);
            float leftW = LyricsFont.cachedWidth(font, var43, left) * small;
            text(g, font, var43, left, tx + lineW - leftW, lineY + 7.0F, small, this.fade(9209758));
         }

         if (cfg.cardLyrics) {
            this.drawLyric(g, font, var43, cfg, x, y + 46.0F, scale, dt, lines, want);
         }
      }
   }

   Snapshot frameSong(boolean showing, Snapshot reading) {
      boolean kept = !showing && this.shown != null;
      this.shown = TopBarLayout.keptWhileFading(showing, this.shown, reading);
      if (!kept) {
         this.coverShown = this.art.hasTexture();
         this.accentShown = this.art.color();
      }

      return this.shown;
   }

   private void drawLyric(
      GuiGraphicsExtractor g, Font font, Style style, SkyLyricsConfig cfg, float x, float top, float scale, float dt, int lines, boolean showing
   ) {
      if (showing) {
         this.follow(cfg);
      }

      this.lyricIn = Math.min(1.0F, this.lyricIn + dt * 4.0F);
      float rowTop = top + currentRowTop(lines);
      float midY = rowTop + 6.5F - 2.0F;
      float left = x + 4.0F + 2.0F;
      float room = 144.0F;
      NowPlayingHud.roundRectGui(g, left, top - 2.0F, room, 1.0F, 0.0F, ARGB.color(Math.round(this.alpha * 40.0F), 16777215));
      float a = this.alpha * this.lyricIn;
      if (lines >= 3) {
         float side = smallSize(cfg.smoothFont, scale * 0.8F, (float)Minecraft.getInstance().getWindow().getGuiScale());
         this.dimLine(g, font, style, this.above, x, top + 4.5F - 1.5F, side, left, room, a);
         this.dimLine(g, font, style, this.below, x, rowTop + 13.0F + 4.5F - 1.5F, side, left, room, a);
      }

      if (this.lyric.isEmpty()) {
         float note = restSize(cfg.smoothFont, (float)Minecraft.getInstance().getWindow().getGuiScale());
         float noteW = LyricsFont.cachedWidth(font, style, "♪") * note;
         text(g, font, style, "♪", x + (156.0F - noteW) / 2.0F, midY, note, ARGB.color(Math.max(4, Math.round(a * 160.0F)), 9209758));
      } else {
         float lineW = LyricsFont.cachedWidth(font, style, this.lyric) * scale;
         int color = ARGB.color(Math.max(4, Math.round(a * 255.0F)), lyricColor(SkyLyricsClient.get().renderer().color()));
         if (lineW <= room) {
            text(g, font, style, this.lyric, x + (156.0F - lineW) / 2.0F, midY, scale, color);
         } else {
            float shift = lyricShift(lineW, room, this.through);
            float start = NowPlayingHud.isRtl(this.lyric) ? left - (lineW - room) + shift : left - shift;
            if (ClipBox.open(g, Math.round(left), Math.round(rowTop), Math.round(left + room), Math.round(rowTop + 13.0F))) {
               try {
                  text(g, font, style, this.lyric, start, midY, scale, color);
               } finally {
                  g.disableScissor();
               }
            }
         }
      }
   }

   void follow(SkyLyricsConfig cfg) {
      String now = this.hud.singingNow(cfg);
      String want = now == null ? "" : now;
      if (!want.equals(this.lyric)) {
         this.lyric = want;
         this.lyricIn = 0.0F;
      }

      this.above = this.hud.singingNeighbour(cfg, -1);
      this.below = this.hud.singingNeighbour(cfg, 1);
      this.through = this.hud.singingThrough(cfg);
   }

   static int lyricColor(int rgb) {
      return Contrast.lighten(rgb, SNOW_BEHIND, 3.0);
   }

   private void dimLine(GuiGraphicsExtractor g, Font font, Style style, String line, float x, float midY, float scale, float left, float room, float a) {
      if (line != null && !line.isEmpty()) {
         String cut = NowPlayingHud.clip(font, style, line, room / scale);
         float w = LyricsFont.cachedWidth(font, style, cut) * scale;
         text(g, font, style, cut, x + (156.0F - w) / 2.0F, midY, scale, ARGB.color(Math.max(4, Math.round(a * 230.0F)), 9209758));
      }
   }

   static float lyricShift(float lineW, float room, float through) {
      float most = Math.max(0.0F, lineW - room);
      float t = Mth.clamp((through - 0.15F) / 0.6F, 0.0F, 1.0F);
      return most * t * t * (3.0F - 2.0F * t);
   }

   static float restSize(boolean smooth, float guiScale) {
      return smallSize(false, smooth ? 0.75F : 1.0F, guiScale);
   }

   static float height(boolean lyrics) {
      return height(lyrics, 1);
   }

   static float height(boolean lyrics, int lines) {
      return lyrics ? 46.0F + stripHeight(lines) : 46.0F;
   }

   static float stripHeight(int lines) {
      return lines >= 3 ? 31.0F : 13.0F;
   }

   static float currentRowTop(int lines) {
      return lines >= 3 ? 9.0F : 0.0F;
   }

   static int lines(int wanted, int guiH) {
      return wanted >= 3 && height(true, 3) + 12.0F <= (float)guiH ? 3 : 1;
   }

   private void drawRecord(GuiGraphicsExtractor g, float x, float y, float d) {
      float cx = x + d / 2.0F;
      float cy = y + d / 2.0F;
      this.disc(g, cx, cy, d, 920850, 1.0F);

      for (float ring : GROOVES) {
         this.disc(g, cx, cy, d * ring, 2368044, 0.9F);
         this.disc(g, cx, cy, d * ring - Math.max(2.0F, d / 40.0F), 920850, 1.0F);
      }

      float label = (float)Math.round(d * 0.5F);
      if (this.coverShown) {
         g.pose().pushMatrix();

         try {
            g.pose().translate(cx, cy);
            g.pose().rotate(this.spin);
            g.pose().translate(-cx, -cy);
            int lx = Math.round(cx - label / 2.0F);
            int ly = Math.round(cy - label / 2.0F);
            int lp = Math.round(label);
            g.blit(RenderPipelines.GUI_TEXTURED, AlbumArt.TEXTURE, lx, ly, 0.0F, 0.0F, lp, lp, 64, 64, 64, 64, ARGB.white(this.alpha));
         } finally {
            g.pose().popMatrix();
         }
      } else {
         this.disc(g, cx, cy, label, 3812956, 1.0F);
         float dot = Math.max(2.0F, label / 7.0F);
         float mx = cx + Mth.cos((double)this.spin) * label / 4.0F;
         float my = cy + Mth.sin((double)this.spin) * label / 4.0F;
         this.disc(g, mx, my, dot, 16777215, 0.7F);
      }

      float shine = d * 0.82F;
      this.disc(g, cx - d * 0.04F, cy - d * 0.04F, shine, 16777215, 0.05F);
      float hole = (float)Math.max(3, Math.round(d * 0.08F));
      this.disc(g, cx, cy, hole + 2.0F, 16777215, 0.55F);
      this.disc(g, cx, cy, hole, 1578275, 1.0F);
   }

   private void disc(GuiGraphicsExtractor g, float cx, float cy, float d, int rgb, float a) {
      if (!(a <= 0.0F)) {
         NowPlayingHud.roundRect(g, cx - d / 2.0F, cy - d / 2.0F, d, d, d / 2.0F, ARGB.color(Math.round(this.alpha * a * 255.0F), rgb));
      }
   }

   private int fade(int rgb) {
      return ARGB.color(Math.max(4, Math.round(this.alpha * 255.0F)), rgb);
   }

   private static void text(GuiGraphicsExtractor g, Font font, Style style, String text, float x, float midY, float scale, int color) {
      g.pose().pushMatrix();

      try {
         g.pose().translate(x, midY);
         g.pose().scale(scale, scale);
         g.text(font, NowPlayingHud.visual(text, style), 0, -4, color, false);
      } finally {
         g.pose().popMatrix();
      }
   }

   static float smallSize(boolean smooth, float wanted, float guiScale) {
      return !smooth && !(guiScale <= 0.0F) ? (float)Math.max(1, Math.round(wanted * guiScale)) / guiScale : wanted;
   }

   static boolean topCorner(SkyLyricsConfig.CardCorner corner) {
      return corner == SkyLyricsConfig.CardCorner.TOP_LEFT || corner == SkyLyricsConfig.CardCorner.TOP_RIGHT;
   }

   static boolean f3Covers(SkyLyricsConfig.CardCorner corner, float top, boolean f3Open) {
      return f3Open && (topCorner(corner) || corner == SkyLyricsConfig.CardCorner.BOTTOM_LEFT && top < 320.0F);
   }

   static boolean f3Covers(SkyLyricsConfig.CardCorner corner, float[] box, boolean f3Open, @Nullable float[][] f3Lines) {
      return f3Covers(corner, box, f3Open, f3Lines, new float[0][]);
   }

   static boolean f3Covers(SkyLyricsConfig.CardCorner corner, float[] box, boolean f3Open, @Nullable float[][] f3Lines, float[][] f3Charts) {
      if (f3Open && !topCorner(corner) && DebugText.covers(box, f3Charts)) {
         return true;
      } else {
         return f3Open && !topCorner(corner) && f3Lines != null ? DebugText.covers(box, f3Lines) : f3Covers(corner, box[1], f3Open);
      }
   }

   static float pinnedClear(SkyLyricsConfig.CardCorner corner, int guiW, float[][] pinned) {
      if (!topCorner(corner)) {
         return 0.0F;
      } else {
         float x = corner == SkyLyricsConfig.CardCorner.TOP_LEFT ? 6.0F : (float)guiW - 6.0F - 156.0F;
         return DebugText.clearBelow(pinned, x, x + 156.0F);
      }
   }

   static boolean pinnedCovers(SkyLyricsConfig.CardCorner corner, float[] box, float[][] pinned, int guiH) {
      return DebugText.covers(box, pinned) || topCorner(corner) && DebugText.clearBelow(pinned, box[0], box[2]) > (float)guiH / 3.0F;
   }

   static int[] effectCounts(Minecraft mc) {
      int good = 0;
      int bad = 0;
      if (mc.player != null) {
         for (MobEffectInstance effect : mc.player.getActiveEffects()) {
            if (effect.showIcon()) {
               if (effect.getEffect().value().isBeneficial()) {
                  good++;
               } else {
                  bad++;
               }
            }
         }
      }

      return new int[]{good, bad};
   }

   static int effectsBottom(Minecraft mc) {
      if (mc.player == null) {
         return 0;
      } else {
         int bottom = 0;

         for (MobEffectInstance effect : mc.player.getActiveEffects()) {
            if (effect.showIcon()) {
               bottom = Math.max(bottom, TopBarLayout.effectRow(effect.getEffect().value().isBeneficial() ? 25 : 51, mc.isDemo()));
            }
         }

         return bottom;
      }
   }

   static int topRightBottom(int effects, int toastSlots) {
      return Math.max(effects, Math.max(0, toastSlots) * 32);
   }

   static float musicClear(SkyLyricsConfig.CardCorner corner, int musicToast) {
      return corner == SkyLyricsConfig.CardCorner.TOP_LEFT && musicToast > 0 ? (float)(musicToast + 2) : 0.0F;
   }

   private static int musicToastHeight() {
      try {
         return musicToastShowing() ? 30 : 0;
      } catch (LinkageError | RuntimeException var1) {
         return 0;
      }
   }

   private static boolean musicToastShowing() {
      return MusicToastState.showing();
   }

   static int topRightBottom(Minecraft mc) {
      return topRightBottom(effectsBottom(mc), toastSlots(mc));
   }

   private static int toastSlots(Minecraft mc) {
      try {
         return toastSlotsTaken(mc);
      } catch (LinkageError | RuntimeException var2) {
         return 0;
      }
   }

   private static int toastSlotsTaken(Minecraft mc) {
      BitSet taken = ((ToastsAccessor)mc.gui.toastManager()).skylyrics$getOccupiedSlots();
      return taken.length();
   }

   static float effectsClear(SkyLyricsConfig.CardCorner corner, int guiW, int good, int bad, boolean demo) {
      return corner != SkyLyricsConfig.CardCorner.TOP_LEFT
         ? 0.0F
         : TopBarLayout.effectsClear((float)guiW, 162.0F, good, bad, TopBarLayout.effectRow(25, demo), TopBarLayout.effectRow(51, demo));
   }

   static float[] corner(SkyLyricsConfig.CardCorner corner, int guiW, int guiH) {
      return corner(corner, guiW, guiH, 0);
   }

   static float[] corner(SkyLyricsConfig.CardCorner corner, int guiW, int guiH, int effects) {
      return corner(corner, guiW, guiH, effects, 46.0F);
   }

   static float[] corner(SkyLyricsConfig.CardCorner corner, int guiW, int guiH, int effects, float h) {
      return corner(corner, guiW, guiH, effects, h, true, false);
   }

   static float sideReach(boolean leftSide, boolean rightHanded, boolean indicator) {
      boolean offHandSide = leftSide == rightHanded;
      if (offHandSide) {
         return 120.0F;
      } else {
         return indicator ? 115.0F : 91.0F;
      }
   }

   static float[] corner(SkyLyricsConfig.CardCorner corner, int guiW, int guiH, int effects, float h, boolean rightHanded, boolean indicator) {
      return corner(corner, guiW, guiH, effects, h, rightHanded, indicator, 0.0F);
   }

   static float bossClear(SkyLyricsConfig.CardCorner corner, int guiW, int guiH, int bossBars) {
      if (bossBars > 0 && corner != SkyLyricsConfig.CardCorner.BOTTOM_LEFT && corner != SkyLyricsConfig.CardCorner.BOTTOM_RIGHT) {
         boolean reaches = corner == SkyLyricsConfig.CardCorner.TOP_LEFT
            ? 162.0F > (float)guiW / 2.0F - 91.0F
            : (float)guiW - 6.0F - 156.0F < (float)guiW / 2.0F + 91.0F;
         return reaches ? NowPlayingHud.topBelowBossBars(bossBars, guiH) : 0.0F;
      } else {
         return 0.0F;
      }
   }

   static float[] corner(SkyLyricsConfig.CardCorner corner, int guiW, int guiH, int effects, float h, boolean rightHanded, boolean indicator, float bossClear) {
      return corner(corner, guiW, guiH, effects, h, rightHanded, indicator, bossClear, 52.0F, null);
   }

   static float liftUp(boolean canHurt, float healthTopUp) {
      return !canHurt ? Math.max(52.0F, 48.0F) : Math.max(Math.max(52.0F, 62.0F), healthTopUp + 3.0F);
   }

   static float aboveBar(float[] bar, float x, float bottom, float h) {
      if (bar != null && !(x + 156.0F <= bar[0]) && !(x >= bar[2]) && !(bottom + h <= bar[1] - 3.0F) && !(bottom >= bar[3])) {
         float up = bar[1] - 3.0F - h;
         return up >= 0.0F ? up : bottom;
      } else {
         return bottom;
      }
   }

   static float[] corner(
      SkyLyricsConfig.CardCorner corner,
      int guiW,
      int guiH,
      int effects,
      float h,
      boolean rightHanded,
      boolean indicator,
      float bossClear,
      float liftUp,
      float[] bar
   ) {
      return corner(corner, guiW, guiH, effects, h, rightHanded, indicator, bossClear, liftUp, bar, false);
   }

   static float ease(float current, float target, float dt) {
      if (Float.isNaN(current)) {
         return target;
      } else {
         float next = current + (target - current) * (1.0F - (float)Math.exp((double)(-dt * 12.0F)));
         return Math.abs(target - next) < 0.05F ? target : next;
      }
   }

   static float[] corner(
      SkyLyricsConfig.CardCorner corner,
      int guiW,
      int guiH,
      int effects,
      float h,
      boolean rightHanded,
      boolean indicator,
      float bossClear,
      float liftUp,
      float[] bar,
      boolean actionBar
   ) {
      return corner(corner, guiW, guiH, effects, h, rightHanded, indicator, bossClear, liftUp, bar, actionBar, null);
   }

   static float belowTopBar(float[] topBar, float x, float top) {
      return topBar != null && !(x + 156.0F <= topBar[0]) && !(x >= topBar[2]) ? Math.max(top, topBar[3] + 3.0F) : top;
   }

   static float[] corner(
      SkyLyricsConfig.CardCorner corner,
      int guiW,
      int guiH,
      int effects,
      float h,
      boolean rightHanded,
      boolean indicator,
      float bossClear,
      float liftUp,
      float[] bar,
      boolean actionBar,
      float[] topBar
   ) {
      float left = 6.0F;
      float right = (float)guiW - 6.0F - 156.0F;
      float top = 6.0F;
      float bottom = (float)guiH - 6.0F - h;
      if (corner == SkyLyricsConfig.CardCorner.TOP_RIGHT && effects > 0) {
         top = (float)(effects + 2);
      }

      top = Math.max(top, bossClear);
      if (corner == SkyLyricsConfig.CardCorner.TOP_LEFT || corner == SkyLyricsConfig.CardCorner.TOP_RIGHT) {
         top = belowTopBar(topBar, corner == SkyLyricsConfig.CardCorner.TOP_LEFT ? left : right, top);
      }

      boolean onLeft = corner == SkyLyricsConfig.CardCorner.BOTTOM_LEFT;
      float reach = sideReach(onLeft, rightHanded, indicator);
      if (onLeft ? left + 156.0F > (float)guiW / 2.0F - reach : right < (float)guiW / 2.0F + reach) {
         boolean overText = onLeft ? left + 156.0F > (float)guiW / 2.0F - 90.0F : right < (float)guiW / 2.0F + 90.0F;
         bottom = (float)guiH - (actionBar && overText ? Math.max(liftUp, 75.0F) : liftUp) - h;
      }

      bottom = aboveBar(bar, onLeft ? left : right, bottom, h);
      top = onScreen(top, guiH, h);
      bottom = onScreen(bottom, guiH, h);

      return switch (corner) {
         case BOTTOM_LEFT -> new float[]{left, bottom};
         case TOP_LEFT -> new float[]{left, top};
         case TOP_RIGHT -> new float[]{right, top};
         case BOTTOM_RIGHT -> new float[]{right, bottom};
      };
   }

   private static float onScreen(float y, int guiH, float h) {
      return Math.max(0.0F, Math.min(y, (float)guiH - h));
   }

   private static float[] place(Minecraft mc, SkyLyricsConfig.CardCorner corner, int guiW, int guiH, float h) {
      int effects = topRightBottom(mc);
      boolean chatOpen = NowPlayingHud.chatOpen(mc);
      double scale = mc.options.chatScale().get();
      float chatW = (float)((double)ChatComponent.getWidth(mc.options.chatWidth().get()) * scale);
      float chatH = chatOpen ? chatBoxH(mc, scale) : 0.0F;
      boolean chatHidden = mc.options.chatVisibility().get() == ChatVisiblity.HIDDEN;
      boolean right = corner == SkyLyricsConfig.CardCorner.TOP_RIGHT || corner == SkyLyricsConfig.CardCorner.BOTTOM_RIGHT;
      float[] sidebar = right ? NowPlayingHud.sidebarBox(mc, guiW, guiH) : null;
      float[] subtitles = corner == SkyLyricsConfig.CardCorner.BOTTOM_RIGHT && mc.options.showSubtitles().get()
         ? NowPlayingHud.subtitleBox(mc, guiW, guiH)
         : null;
      return place(corner, guiH, h, c -> corner(mc, c, guiW, guiH, effects, h), chatOpen, chatHidden, chatW, chatH, sidebar, subtitles);
   }

   private static float chatBoxH(Minecraft mc, double scale) {
      ChatComponent chat = mc.gui.hud.getChat();
      ChatComponentAccessor lines = (ChatComponentAccessor)chat;
      int lineH = (int)(9.0 * (mc.options.chatLineSpacing().get() + 1.0));
      return TopBarLayout.chatBoxH(lines.skylyrics$getTrimmedMessages().size() - lines.skylyrics$getChatScrollbarPos(), chat.getLinesPerPage(), lineH, scale);
   }

   static float[] place(
      SkyLyricsConfig.CardCorner corner,
      int guiH,
      float h,
      Function<SkyLyricsConfig.CardCorner, float[]> cornerAt,
      boolean chatOpen,
      boolean chatHidden,
      float chatW,
      float chatH,
      float[] sidebar,
      float[] subtitles
   ) {
      float[] at = placeClear(corner, guiH, h, cornerAt, chatOpen, sidebar, subtitles);
      return at != null && TopBarLayout.chatBoxCovers(chatOpen, chatHidden, guiH, chatW, chatH, at[0], at[1], 156.0F, h) ? null : at;
   }

   private static float[] placeClear(
      SkyLyricsConfig.CardCorner corner,
      int guiH,
      float h,
      Function<SkyLyricsConfig.CardCorner, float[]> cornerAt,
      boolean chatOpen,
      float[] sidebar,
      float[] subtitles
   ) {
      float[] at = cornerAt.apply(corner);
      if (corner == SkyLyricsConfig.CardCorner.BOTTOM_LEFT || corner == SkyLyricsConfig.CardCorner.BOTTOM_RIGHT) {
         at[1] = TopBarLayout.aboveChatInput(chatOpen, at[1], h, guiH);
      }

      if (corner != SkyLyricsConfig.CardCorner.BOTTOM_LEFT && corner != SkyLyricsConfig.CardCorner.TOP_LEFT && (sidebar != null || subtitles != null)) {
         float minTop = corner == SkyLyricsConfig.CardCorner.TOP_RIGHT ? at[1] : cornerAt.apply(SkyLyricsConfig.CardCorner.TOP_RIGHT)[1];
         float lowest = corner == SkyLyricsConfig.CardCorner.BOTTOM_RIGHT
            ? at[1]
            : TopBarLayout.aboveChatInput(chatOpen, cornerAt.apply(SkyLyricsConfig.CardCorner.BOTTOM_RIGHT)[1], h, guiH);
         float y = TopBarLayout.dodgeY(at[0], at[1], 156.0F, h, minTop, lowest + h, sidebar, subtitles);
         return Float.isNaN(y) ? null : new float[]{at[0], y};
      } else {
         return at;
      }
   }

   private static float[] corner(Minecraft mc, SkyLyricsConfig.CardCorner corner, int guiW, int guiH, int effects, float h) {
      boolean rightHanded = mc.options.mainHand().get() == HumanoidArm.RIGHT;
      boolean indicator = mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR;
      int bars = NowPlayingHud.bossBarCount(mc);
      boolean canHurt = mc.gameMode == null || mc.gameMode.canHurtPlayer();
      float demo = TopBarLayout.demoClear(
         mc.isDemo(), (float)guiW, NowPlayingHud.demoTimerWidth(mc), corner == SkyLyricsConfig.CardCorner.TOP_LEFT ? 162.0F : (float)guiW - 6.0F
      );
      int[] counts = corner == SkyLyricsConfig.CardCorner.TOP_LEFT ? effectCounts(mc) : NO_EFFECTS;
      float icons = effectsClear(corner, guiW, counts[0], counts[1], mc.isDemo());
      float pinned = pinnedClear(corner, guiW, NowPlayingHud.pinnedLines(mc, System.nanoTime()));
      return corner(
         corner,
         guiW,
         guiH,
         effects,
         h,
         rightHanded,
         indicator,
         Math.max(
            Math.max(Math.max(Math.max(bossClear(corner, guiW, guiH, bars), topCorner(corner) ? demo : 0.0F), icons), pinned),
            musicClear(corner, musicToastHeight())
         ),
         liftUp(canHurt, NowPlayingHud.healthTopUp(mc)),
         NowPlayingHud.bottomBox(),
         NowPlayingHud.actionBarShowing(mc),
         NowPlayingHud.topBox()
      );
   }

   String timeLeftShown(long playedMs, long lengthMs) {
      return this.timesShown(playedMs, lengthMs)[2];
   }

   private String[] timesShown(long playedMs, long lengthMs) {
      long playedSec = Math.max(0L, playedMs) / 1000L;
      long lengthSec = Math.round((double)Math.max(0L, lengthMs) / 1000.0);
      if (playedSec != this.timesPlayedSec || lengthSec != this.timesLengthSec) {
         this.timesPlayedSec = playedSec;
         this.timesLengthSec = lengthSec;
         String[] made = times(playedMs, lengthMs);
         this.timesShown = new String[]{made[0], made[1], LyricsFont.ltr(made[1])};
      }

      return this.timesShown;
   }

   static String[] times(long playedMs, long lengthMs) {
      long length = Math.round((double)Math.max(0L, lengthMs) / 1000.0);
      long played = Math.min(Math.max(0L, playedMs) / 1000L, length);
      long left = length - played;
      return new String[]{clock(played * 1000L), (left > 0L ? "-" : "") + clock(left * 1000L)};
   }

   static String clock(long ms) {
      long sec = Math.max(0L, ms) / 1000L;
      long h = sec / 3600L;
      long m = sec / 60L % 60L;
      long s = sec % 60L;
      return h > 0L ? String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s) : String.format(Locale.ROOT, "%d:%02d", m, s);
   }
}
