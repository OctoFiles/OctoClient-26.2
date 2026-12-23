package dev.beli.skylyrics.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.beli.skylyrics.SkyLyricsClient;
import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.beli.skylyrics.dev.DevTestHook;
import dev.beli.skylyrics.gui.ToastTime;
import java.lang.Character.UnicodeScript;
import java.text.Bidi;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.function.DoublePredicate;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

final class WorldWords {
   private static final float DEG = (float) (Math.PI / 180.0);
   private static final float NEAR = 6.5F;
   private static final float FAR = 15.0F;
   private static final float CLOSEST = 3.0F;
   private static final int LIFT_STEPS = 8;
   private static final float LIFT = 12.0F;
   private static final float SPREAD_X = 19.0F;
   private static final float SPREAD_Y = 11.0F;
   static final int SLOTS = 12;
   private static final int RECENT = 2;
   private static final float WOBBLE_X = 3.5F;
   private static final float WOBBLE_Y = 3.0F;
   private static final int TRIES = 24;
   private static final int CLEAR_TRIES = 6;
   static final float KNOCK_TIME = 2.2F;
   static final float KNOCK_PEAK = 0.3F;
   static final float KNOCK_DISTANCE = 0.12F;
   static final float KNOCK_SPIN = 50.0F;
   static final float KNOCK_DAMP = 3.0F;
   static final float KNOCK_RATE = 18.0F;
   static final float KNOCK_SQUASH = 0.25F;
   static final float KNOCK_FLASH = 6.0F;
   static final float KNOCK_MARGIN = 1.0F;
   private static final double PLAYER_RANGE = 64.0;
   private static final float PLAYER_MARGIN = 0.6F;
   private static final float CLEAR_PAD = 0.4F;
   private static final float LOOK_AHEAD = 1.5F;
   private static final float REACH = 0.6F;
   private static final float PAD_X = 2.0F;
   private static final float PAD_Y = 1.7F;
   private static final float TURN_MIN = 10.0F;
   private static final float TURN_MAX = 30.0F;
   private static final float NOD = 7.0F;
   private static final float LEAN = 4.0F;
   private static final float SIZE = 0.06F;
   private static final float SIZE_SHORT = 0.85F;
   private static final float SIZE_LONG = 1.2F;
   private static final int SHORT_LETTERS = 3;
   private static final int LONG_LETTERS = 6;
   private static final float SIZE_JITTER = 0.1F;
   static final float BIG = 1.45F;
   static final int MAX_CARDS = 7;
   private static final float CUT = 0.3F;
   private static final float CUT_OWN = 0.1F;
   static final int CATCH_UP = 2;
   static final float FADE = 1.2F;
   private static final float PALE_TIME = 0.24F;
   private static final float PALE = 0.55F;
   private static final int PALE_RGB = 16052991;
   private static final float SETTLED = 0.82F;
   private static final float SETTLE_TIME = 0.35F;
   private static final float SETTLED_ALPHA = 0.7F;
   private static final float FADE_IN = 0.14F;
   private static final float TYPE = 0.23F;
   static final float POP = 0.22F;
   static final float POP_TIME = 0.24F;
   static final float SLIDE = 4.0F;
   static final float SLIDE_TIME = 0.22F;
   static final float FLASH = 0.55F;
   static final float FLASH_TIME = 0.7F;
   static final float DROP = 7.0F;
   static final float DROP_TIME = 0.42F;
   static final float ZOOM_FROM = 0.15F;
   static final float ZOOM_TIME = 0.34F;
   static final float SOFT_FADE = 0.5F;
   private static final float TYPE_STEP = 0.05F;
   private static final float TYPE_FADE = 0.12F;
   private static final float BACK = 1.70158F;
   private static final float RISE = 0.25F;
   private static final float RISE_MAX = 1.0F;
   private static final float LEAVE = 0.15F;
   static final float LEAVE_RISE = 1.2F;
   static final float BLOW = 48.0F;
   static final float BLOW_TIP = 14.0F;
   private static final float FALL_TIME = 1.6F;
   private static final float FALL_PULL = 3.0F;
   private static final float FALL_SPIN = 40.0F;
   private static final float SWAY_LEAN = 1.6F;
   private static final float SWAY_BOB = 0.05F;
   private static final float SWAY_TIME = 5.5F;
   private static final float CULL = 0.3F;
   private static final float HALF_HEIGHT = 6.0F;
   private static final float EDGE = 3.0F;
   private static final float GONE_DISTANCE = 48.0F;
   private static final float GLIDE_JUMP = 16.0F;
   private static final float GLIDE_SPEED = 100.0F;
   private static final float FAST_SPEED = 30.0F;
   private static final int FAST_FRAMES = 3;
   private static final float SWING_PITCH = 80.0F;
   private static final float SHADOW_X = 0.7F;
   private static final float SHADOW_Y = 0.9F;
   private static final float SHADOW_NIGHT = 0.55F;
   private static final float SHADOW_DAY = 0.85F;
   private static final int SHADOW_RGB = 328716;
   private static final float OUTLINE = 0.5F;
   private static final float OUTLINE_DAY = 0.7F;
   private static final int GLOW_COPIES = 3;
   private static final int GLOW_LIGHT = 2;
   private static final float GLOW_RADIUS = 1.1F;
   private static final float GLOW_ALPHA = 0.4F;
   private static final float GLOW_SUNG = 1.3F;
   private static final float GLOW_LIT = 0.8F;
   static final float GLOW_OUT = 0.6F;
   private static final float HALO_DAY = 0.75F;
   static final float NEON = 1.7F;
   private static final float SHADOW_Z = -0.5F;
   private static final float GLOW_Z = 0.1F;
   private static final float FACE_Z = 0.3F;
   private static final float CAP_MIDDLE = 3.8F;
   static final int SHORT_WORD = 3;
   static final int CJK_PIECE = 3;
   private static final float[][] SPOTS = slots();
   private static final float LINE_SPREAD = 1.25F;
   private static final float ROW_FILL = 0.85F;
   private static final float ROW_GROW = 1.8F;
   private static final float SENTENCE_NEAR = 8.0F;
   private static final float SENTENCE_FAR = 12.0F;
   private static final float SENTENCE_SHIFT_X = 6.0F;
   private static final float SENTENCE_SHIFT_Y = 5.0F;
   private static final float SENTENCE_TURN = 15.0F;
   private static final float SENTENCE_DEPTH = 0.03F;
   private static final float SENTENCE_INDENT = 2.5F;
   private static final float SENTENCE_BOB = 0.7F;
   static final float SENTENCE_STEP = 0.45F;
   static final float SENTENCE_WOBBLE = 1.5F;
   static final float SENTENCE_NOD = 0.25F;
   static final float SENTENCE_LEAN = 1.25F;
   static final float TIP_DROP = 1.2F;
   private static final float SENTENCE_SLOPE_MIN = 1.5F;
   private static final float SENTENCE_SLOPE_MAX = 5.0F;
   private static final float SENTENCE_BEND_MIN = 0.8F;
   private static final float SENTENCE_BEND_MAX = 2.2F;
   private static final float SENTENCE_ARCH = 0.7F;
   static final float TITLE_SIZE = 1.7F;
   static final float TITLE_HOLD = 4.0F;
   static final float TITLE_LIFT = 9.0F;
   static final float TITLE_DISTANCE = 13.0F;
   static final float ARTIST_SIZE = 0.55F;
   static final float ARTIST_DROP = 4.2F;
   static final int TITLE_MAX = 32;
   static final float TITLE_MAX_DEGREES = 45.0F;
   private static final int SHADOW = 0;
   private static final int HALO = 1;
   private static final int FACE = 2;
   @Nullable
   private Style shadowBase;
   @Nullable
   private Style shadowStyle;
   private final List<WorldWords.Card> cards = new ArrayList<>();
   private double notices = 1.0;
   private long flashAt = -4611686018427387904L;
   private static final Quaternionf TURN = new Quaternionf();
   private static final Vector3f CENTRE = new Vector3f();
   private final int[] recent = new int[]{-1, -1};
   private int line = Integer.MIN_VALUE;
   private int spawned;
   private boolean flow;
   private boolean hold = true;
   private SkyLyricsConfig.WorldArrival arrival = SkyLyricsConfig.WorldArrival.POP;
   private SkyLyricsConfig.WorldLeave leave = SkyLyricsConfig.WorldLeave.SHRINK;
   private boolean soft;
   private boolean big = true;
   private int bigPiece = -1;
   private boolean nudge = true;
   private boolean avoidPlayers = true;
   private boolean knock = true;
   private boolean swung;
   private boolean clearMiddle = true;
   private long lastNudge;
   @Nullable
   private Vec3 lastEye;
   private float lastYaw;
   private float lastPitch;
   private long lastGlide;
   private int fastRun;
   private boolean gliding;
   private boolean travel = true;
   private float seenLow = 50.0F;
   private float seenHalf = 35.0F;
   private float seenSide = Float.POSITIVE_INFINITY;
   @Nullable
   private WorldWords.Sentence sentence;
   @Nullable
   private WorldWords.Sentence last;
   private final List<WorldWords.Sentence> earlier = new ArrayList<>();
   private int maxCards = 7;
   private int glowRgb = -1;
   private int toneRgb = -1;
   private float fade = 1.2F;
   private float away = 1.0F;
   private float tilt = 1.0F;
   private float curve = 1.0F;
   private float rise = 1.0F;
   @Nullable
   private String lineRaw;
   @Nullable
   private String lineText;
   private boolean capitals;
   private List<int[]> lineChunks = List.of();
   private float lineWidth;
   private float wordScale = 1.0F;
   private boolean lineRtl;
   private int[] lineRuns = new int[0];
   private float[] lineHalf = new float[0];
   private LyricsRenderer.Display[] lineDisplay = new LyricsRenderer.Display[0];
   private float[][] lineAt = new float[0][];
   private int placing = -1;
   private long rng = System.nanoTime();
   private static final boolean HOOK = hookOn();
   static final int RUN_NONE = 0;
   static final int RUN_FIRST = 1;
   static final int RUN_MIDDLE = 2;
   static final int RUN_LAST = 3;
   private static final float MELT_SPREAD = 0.55F;
   private static final float MELT_TIME = 0.25F;
   static final float MAX_CARD_DEGREES = 30.0F;
   static final int BIG_MAX_LETTERS = 14;
   private static final List<Player> inSight = new ArrayList<>();
   private static long sightTick = Long.MIN_VALUE;
   @Nullable
   private static ClientLevel sightLevel;
   @Nullable
   private Style measured;
   private long measuredAt = Long.MIN_VALUE;
   @Nullable
   static ToDoubleFunction<String> measureHook;
   @Nullable
   static Predicate<Vec3> buriedHook;
   private static final int WHOLE_PREFIXES = 400;
   static final float SCATTER_UP = -75.0F;
   static final float SCATTER_DOWN = 45.0F;
   static final float SCATTER_DOWN_MAX = 70.0F;
   static final float VIEW_HALF = 40.0F;
   static final float SIDE_MARGIN = 2.0F;
   static final float MIN_SIDE = 8.0F;
   static final float VIEW_UP = 24.0F;
   static final float ROW_MARGIN = 2.0F;
   static final float HOTBAR_SHARE = 0.12F;
   private static final float VERSE_REACH = 9.0F;
   private static final float SIDE_YAW = 30.0F;
   private static final float OVER_MIDDLE = 0.5F;
   private static final float MIDDLE_W = 15.0F;
   private static final float MIDDLE_H = 11.0F;
   private static final float MIDDLE_DROP = 2.0F;
   private static final float MIDDLE_ALPHA = 0.12F;
   private static final float MIDDLE_SOFT = 0.35F;
   private static final float BURY_STEP = 0.5F;
   private static final float OVERLAP = 0.6F;
   private final List<float[]> nudgeSeen = new ArrayList<>();
   private final List<WorldWords.Card> nudgeOrder = new ArrayList<>();
   private static final long BLOCKED_NS = 500000000L;
   private static final float[] NO_PUSH = new float[]{0.0F, 0.0F};
   static final float SLIDE_ROOM = 0.6F;
   static final float SLIDE_SPEED = 6.0F;

   void seed(long seed) {
      this.rng = seed;
   }

   void fall(long now) {
      for (WorldWords.Card c : this.cards) {
         if (c.fellAt < 0L) {
            c.fellAt = now;
         }
      }
   }

   private static boolean hookOn() {
      try {
         return DevTestHook.enabled();
      } catch (LinkageError | RuntimeException var1) {
         return false;
      }
   }

   static boolean startsOverInsteadOfLift(boolean flow, @Nullable WorldWords.Sentence s, boolean nowhereClear) {
      return flow && nowhereClear && s != null && s.pieces > 1 && s.rows >= 2 && !s.startedBuried;
   }

   private static void startsOver(Supplier<String> why) {
      if (HOOK) {
         SkyLyricsClient.LOG.info("Test hook: world line starts over ({})", why.get());
      }
   }

   List<WorldWords.Sentence> earlierSentences() {
      return this.earlier;
   }

   void clear() {
      this.cards.clear();
      this.swung = false;
      this.newLyrics();
   }

   void rewind(long now) {
      this.letGo(now);
      this.spawned = 0;
      startsOver(() -> "other: rewind (the song jumped back)");
      this.sentence = null;
      this.last = null;
      this.earlier.clear();
      this.recent[0] = this.recent[1] = -1;
   }

   void newLyrics() {
      startsOver(() -> "other: newLyrics (new lyrics, a style or font change, a world change)");
      this.cards.removeIf(c -> !c.title);
      this.line = Integer.MIN_VALUE;
      this.spawned = 0;
      this.lineRaw = null;
      this.lineText = null;
      this.sentence = null;
      this.last = null;
      this.earlier.clear();
      this.recent[0] = this.recent[1] = -1;
   }

   static List<TopBarWords.Piece> pieces(String text, List<int[]> chunks) {
      int[] cps = text.codePoints().toArray();
      List<TopBarWords.Piece> out = new ArrayList<>(chunks.size());

      for (int k = 0; k < chunks.size(); k++) {
         int[] c = chunks.get(k);
         out.add(new TopBarWords.Piece(new String(cps, c[0], c[1] - c[0]), k == 0 || chunks.get(k - 1)[1] != c[0]));
      }

      return out;
   }

   static int[] runs(List<TopBarWords.Piece> pieces, boolean rtl) {
      int n = pieces.size();
      int[] out = new int[n];
      if (n < 2) {
         return out;
      } else {
         int[] rank = TopBarWords.visualRanks(pieces);

         for (int i = 0; i < n; i++) {
            rank[i] = rtl ? n - 1 - rank[i] : rank[i];
         }

         int i = 0;

         while (i + 1 < n) {
            int j = i;

            while (j + 1 < n && rank[j + 1] == rank[j] - 1) {
               j++;
            }

            if (j > i) {
               out[i] = 1;

               for (int k = i + 1; k < j; k++) {
                  out[k] = 2;
               }

               out[j] = 3;
               i = j + 1;
            } else {
               i++;
            }
         }

         return out;
      }
   }

   private float nominalHalf(String text, List<int[]> chunks, int k, Font font, Style style) {
      int[] c = chunks.get(k);
      LyricsRenderer.Display d = LyricsRenderer.Display.of(new String(text.codePoints().toArray(), c[0], c[1] - c[0]), this.lineRtl);
      float[] at = widths(d, font, style);
      this.lineDisplay[k] = d;
      this.lineAt[k] = at;
      int letters = 0;

      for (int cp : d.cps()) {
         if (Character.isLetterOrDigit(cp)) {
            letters++;
         }
      }

      float size = 0.06F * sizeFor(letters, 0.5F) * (this.big && this.bigPiece == k ? 1.45F : 1.0F);
      return at[at.length - 1] * size / 2.0F;
   }

   static List<int[]> chunks(String text) {
      int[] cps = text.codePoints().toArray();
      List<int[]> words = new ArrayList<>();
      int i = 0;

      while (i < cps.length) {
         if (cps[i] == 32) {
            i++;
         } else {
            int start = i;

            boolean cjk;
            for (cjk = false; i < cps.length && cps[i] != 32; i++) {
               cjk |= cjk(cps[i]);
            }

            if (cjk) {
               for (int[] piece : cjkPieces(cps, start, i)) {
                  words.add(new int[]{piece[0], piece[1], 1});
               }
            } else {
               words.add(new int[]{start, i, 0});
            }
         }
      }

      List<int[]> out = new ArrayList<>();

      for (int w = 0; w < words.size(); w++) {
         int[] word = words.get(w);
         if (w + 1 < words.size() && word[2] == 0 && words.get(w + 1)[2] == 0 && letters(cps, word) <= 3) {
            int[] var10001 = new int[]{word[0], 0};
            var10001[1] = words.get(++w)[1];
            out.add(var10001);
         } else {
            out.add(new int[]{word[0], word[1]});
         }
      }

      return out;
   }

   static boolean cjk(int cp) {
      UnicodeScript script = UnicodeScript.of(cp);
      return script == UnicodeScript.HAN || script == UnicodeScript.HIRAGANA || script == UnicodeScript.KATAKANA;
   }

   private static List<int[]> cjkPieces(int[] cps, int start, int end) {
      List<int[]> units = cjkUnits(cps, start, end);
      int count = (units.size() + 3 - 1) / 3;
      List<int[]> pieces = new ArrayList<>(count);

      for (int k = 0; k < count; k++) {
         int from = k * units.size() / count;
         int to = (k + 1) * units.size() / count;
         pieces.add(new int[]{units.get(from)[0], units.get(to - 1)[1]});
      }

      return pieces;
   }

   static List<int[]> cjkUnits(int[] cps, int start, int end) {
      List<int[]> units = new ArrayList<>();
      int open = -1;
      boolean lastCjk = false;

      for (int i = start; i < end; i++) {
         int cp = cps[i];
         if (Character.getType(cp) == 21) {
            open = open < 0 ? i : open;
         } else {
            boolean mark = !Character.isLetterOrDigit(cp) || cp == 12540 || cp == 12293 || cp >= 12445 && cp <= 12446 || cp >= 12541 && cp <= 12542;
            if (open >= 0 || units.isEmpty() || !mark && (lastCjk || cjk(cp))) {
               if (mark && units.isEmpty()) {
                  open = open < 0 ? i : open;
                  continue;
               }

               units.add(new int[]{open < 0 ? i : open, i + 1});
               open = -1;
            } else {
               units.get(units.size() - 1)[1] = i + 1;
            }

            if (!mark) {
               lastCjk = cjk(cp);
            }
         }
      }

      if (open >= 0) {
         if (units.isEmpty()) {
            units.add(new int[]{open, end});
         } else {
            units.get(units.size() - 1)[1] = end;
         }
      }

      return units;
   }

   private static int letters(int[] cps, int[] word) {
      int n = 0;

      for (int i = word[0]; i < word[1]; i++) {
         if (Character.isLetterOrDigit(cps[i])) {
            n++;
         }
      }

      return n;
   }

   static float goneAlpha(float seconds) {
      return goneAlpha(seconds, 1.2F);
   }

   static float goneAlpha(float seconds, float fade) {
      float t = Mth.clamp(seconds / fade, 0.0F, 1.0F);
      return 1.0F - t * t * (3.0F - 2.0F * t);
   }

   static float leaveSize(float seconds, float fade) {
      return 1.0F - 0.15F * Mth.clamp(seconds / fade, 0.0F, 1.0F);
   }

   static float leaveUp(SkyLyricsConfig.WorldLeave leave, float seconds, float fade) {
      float t = Mth.clamp(seconds / fade, 0.0F, 1.0F);

      return switch (leave) {
         case FLOAT -> 1.2F * t;
         case SINK -> -1.2F * t;
         case BLOW -> 0.3F * t * t;
         case SHRINK, DISSOLVE -> 0.0F;
      };
   }

   static float letterLeft(long seed, int letter, float t) {
      long h = seed * -7046029254386353131L + (long)(letter + 1) * -4658895280553007687L;
      h = (h ^ h >>> 31) * -7723592293110705685L;
      h ^= h >>> 29;
      float start = (float)(h >>> 40) / 1.6777216E7F * 0.55F;
      float u = Mth.clamp((t - start) / 0.25F, 0.0F, 1.0F);
      return 1.0F - u * u * (3.0F - 2.0F * u);
   }

   static float typedIn(int letter, float seconds) {
      float t = Mth.clamp((seconds - (float)letter * 0.05F) / 0.12F, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   static float blowAside(SkyLyricsConfig.WorldLeave leave, float seconds, float fade) {
      float t = Mth.clamp(seconds / fade, 0.0F, 1.0F);
      return leave == SkyLyricsConfig.WorldLeave.BLOW ? 48.0F * t * t : 0.0F;
   }

   static float blownBack(SkyLyricsConfig.WorldLeave leave, float seconds, float fade, boolean rtl) {
      return (float)(rtl ? 1 : -1) * blowAside(leave, seconds, fade);
   }

   static float leaveUp(SkyLyricsConfig.WorldLeave leave, float seconds, float fade, float still) {
      return leaveUp(leave, seconds, fade) * still;
   }

   static float blownBack(SkyLyricsConfig.WorldLeave leave, float seconds, float fade, boolean rtl, float still) {
      return blownBack(leave, seconds, fade, rtl) * still;
   }

   static float leaveSize(float seconds, float fade, float still) {
      return Calm.around(leaveSize(seconds, fade), 1.0F, still);
   }

   static float fallDrop(float seconds, float still) {
      return fallDrop(seconds) * still;
   }

   static float slideIn(float seconds, float still) {
      return slideIn(seconds) * still;
   }

   static float glideEase(float dt, float still) {
      return Calm.around(1.0F - (float)Math.exp((double)(-6.0F * dt)), 1.0F, still);
   }

   private float leftUp(WorldWords.Card c, long now, float ahead) {
      return c.goneAt < 0L ? 0.0F : leaveUp(this.leave, (float)(now - c.goneAt) / 1.0E9F + ahead, this.fade, Calm.motion());
   }

   static float cutAlpha(float seconds) {
      return cutAlpha(seconds, 0.3F);
   }

   static float cutAlpha(float seconds, float length) {
      return 1.0F - Mth.clamp(seconds / length, 0.0F, 1.0F);
   }

   static float sizeFor(int letters, float roll) {
      float t = Mth.clamp((float)(letters - 3) / 6.0F, 0.0F, 1.0F);
      return Mth.lerp(t, 0.85F, 1.2F) * (1.0F + (roll * 2.0F - 1.0F) * 0.1F);
   }

   static float fitSize(float size, float width, float distance, float maxDegrees) {
      float most = 2.0F * distance * (float)Math.tan(Math.toRadians((double)(maxDegrees / 2.0F)));
      return !(width <= most) && !(width <= 0.0F) ? size * most / width : size;
   }

   static float fitted(float size, float[] at, float wordScale, float distance) {
      return fitSize(size, at[at.length - 1] * size * wordScale, distance, 30.0F);
   }

   static int bigPiece(String text, List<int[]> chunks, float roll) {
      if (chunks.size() < 3) {
         return -1;
      } else {
         int[] cps = text.codePoints().toArray();
         List<Integer> fits = new ArrayList<>();

         for (int i = 1; i < chunks.size(); i++) {
            int letters = 0;

            for (int c = chunks.get(i)[0]; c < ((int[])chunks.get(i))[1]; c++) {
               if (Character.isLetterOrDigit(cps[c])) {
                  letters++;
               }
            }

            if (letters >= 3 && letters <= 14) {
               fits.add(i);
            }
         }

         return fits.isEmpty() ? -1 : fits.get(Math.min((int)(roll * (float)fits.size()), fits.size() - 1));
      }
   }

   void glowColour(int rgb) {
      this.glowRgb = rgb;
   }

   void tone(int rgb) {
      this.toneRgb = rgb;
   }

   static int toned(int rgb, int tone, float along) {
      return tone < 0 ? rgb : mix(rgb, tone, Mth.clamp(along, 0.0F, 1.0F));
   }

   void arrival(SkyLyricsConfig.WorldArrival arrival) {
      this.arrival = arrival == null ? SkyLyricsConfig.WorldArrival.POP : arrival;
   }

   void leave(SkyLyricsConfig.WorldLeave leave) {
      this.leave = leave == null ? SkyLyricsConfig.WorldLeave.SHRINK : leave;
   }

   void soft(boolean soft) {
      this.soft = soft;
   }

   void big(boolean on) {
      this.big = on;
   }

   void nudge(boolean on) {
      this.nudge = on;
   }

   void curve(float amount) {
      this.curve = Mth.clamp(amount, 0.0F, 2.0F);
   }

   void clearMiddle(boolean on) {
      this.clearMiddle = on;
   }

   void players(boolean avoid, boolean knock) {
      this.avoidPlayers = avoid;
      this.knock = knock;
   }

   void swing() {
      this.swung = this.knock;
   }

   void dropSwing() {
      this.swung = false;
   }

   static void forgetPlayers() {
      inSight.clear();
      sightLevel = null;
   }

   private static List<float[]> players(@Nullable ClientLevel level, Vec3 eye) {
      List<float[]> spots = new ArrayList<>();
      Player me = Minecraft.getInstance().player;
      if (level != null && me != null) {
         if (level.getGameTime() != sightTick || level != sightLevel) {
            sightTick = level.getGameTime();
            sightLevel = level;
            inSight.clear();

            for (Player p : level.players()) {
               if (p != me && !p.isSpectator() && !p.isInvisibleTo(me) && p.distanceToSqr(me) < 4096.0 && me.hasLineOfSight(p)) {
                  inSight.add(p);
               }
            }
         }

         for (Player px : inSight) {
            if (!px.isRemoved()) {
               Vec3 to = px.position().add(0.0, (double)(px.getBbHeight() / 2.0F), 0.0).subtract(eye);
               double far = to.length();
               if (far > 1.0 && far < 64.0) {
                  spots.add(new float[]{yawOf(to), pitchOf(to), halfAngle(px.getBbWidth() / 2.0F + 0.6F, far), halfAngle(px.getBbHeight() / 2.0F + 0.6F, far)});
               }
            }
         }

         return spots;
      } else {
         forgetPlayers();
         return spots;
      }
   }

   void tune(int maxCards, float fade, float away, float tilt, float rise, boolean flow, boolean hold, boolean capitals, float scale) {
      this.wordScale = Mth.clamp(scale, 0.25F, 4.0F);
      this.away = Mth.clamp(away, 0.5F, 2.0F);
      this.tilt = Mth.clamp(tilt, 0.0F, 2.0F);
      this.rise = Mth.clamp(rise, 0.0F, 2.0F);
      this.hold = hold;
      this.capitals = capitals;
      this.maxCards = Math.max(1, maxCards);
      this.fade = Math.max(0.1F, fade);
      if (flow != this.flow) {
         startsOver(() -> "other: the Flow setting changed");
         this.sentence = null;
         this.last = null;
         this.earlier.clear();
      }

      this.flow = flow;
   }

   static String capitals(String text) {
      return new String(text.codePoints().map(Character::toUpperCase).toArray(), 0, text.codePointCount(0, text.length()));
   }

   static boolean rightToLeft(String text) {
      return Bidi.requiresBidi(text.toCharArray(), 0, text.length()) && !new Bidi(text, -2).baseIsLeftToRight();
   }

   static float flash(float seconds) {
      float t = Mth.clamp(seconds / 0.7F, 0.0F, 1.0F);
      return 0.55F * (1.0F - t) * (1.0F - t);
   }

   static float landingFlash(boolean flashes, float seconds) {
      return flashes ? flash(seconds) : 0.0F;
   }

   static float hitFlash(long flashAt, long now) {
      return flashAt < 0L ? 0.0F : (float)Math.exp((double)(-6.0F * (float)(now - flashAt) / 1.0E9F));
   }

   void land(WorldWords.Card card, long now) {
      card.flashes = this.flashStarts(now);
      this.cards.add(card);
   }

   boolean flashStarts(long now) {
      if (now != this.flashAt && !Calm.flashDue(this.flashAt, now)) {
         return false;
      } else {
         this.flashAt = now;
         return true;
      }
   }

   static float slideIn(float seconds) {
      float t = Mth.clamp(seconds / 0.22F, 0.0F, 1.0F);
      return 4.0F * (1.0F - t) * (1.0F - t) * (1.0F - t);
   }

   static float back(float t) {
      float u = Mth.clamp(t, 0.0F, 1.0F) - 1.0F;
      return 1.0F + 2.70158F * u * u * u + 1.70158F * u * u;
   }

   static float dropIn(float seconds) {
      return 7.0F * (1.0F - back(seconds / 0.42F));
   }

   static float zoomIn(float seconds) {
      return 0.15F + 0.85F * back(seconds / 0.34F);
   }

   static float pop(float seconds) {
      float t = Mth.clamp(seconds / 0.24F, 0.0F, 1.0F);
      float settle = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
      return 1.0F + 0.22F * (1.0F - settle);
   }

   static float[][] slots() {
      float golden = (float) Math.PI * (3.0F - Mth.sqrt(5.0F));
      float[][] s = new float[12][];

      for (int i = 0; i < 12; i++) {
         float r = Mth.sqrt(((float)i + 0.5F) / 12.0F);
         s[i] = new float[]{Mth.cos((double)((float)i * golden)) * r * 19.0F, Mth.sin((double)((float)i * golden)) * r * 11.0F};
      }

      return s;
   }

   boolean restyled(Style style) {
      boolean changed = this.measured != null && !this.measured.equals(style);
      this.measured = style;
      if (changed) {
         this.newLyrics();
      }

      return changed;
   }

   private void measureLine(Font font, Style style) {
      this.lineHalf = new float[this.lineChunks.size()];
      this.lineDisplay = new LyricsRenderer.Display[this.lineChunks.size()];
      this.lineAt = new float[this.lineChunks.size()][];

      for (int k = 0; k < this.lineHalf.length; k++) {
         if (this.lineRuns[k] != 0) {
            this.lineHalf[k] = this.nominalHalf(this.lineText, this.lineChunks, k, font, style);
         }
      }
   }

   void update(
      int index,
      @Nullable String text,
      float sungChars,
      boolean over,
      float fixedYaw,
      float fixedPitch,
      Camera camera,
      @Nullable ClientLevel level,
      Font font,
      Style style,
      long now
   ) {
      boolean fresh = false;
      this.restyled(style);
      long epoch = LyricsFont.reloadCount();
      if (index != this.line || text != null && !text.equals(this.lineRaw)) {
         fresh = true;
         this.line = index;
         this.lineRaw = text;
         this.lineText = text != null && this.capitals ? capitals(text) : text;
         this.lineChunks = this.lineText == null ? List.of() : chunks(this.lineText);
         this.bigPiece = this.lineText == null ? -1 : bigPiece(this.lineText, this.lineChunks, this.next());
         this.lineWidth = Float.NaN;
         this.lineRtl = this.lineText != null && rightToLeft(this.lineText);
         this.lineRuns = this.lineText == null ? new int[0] : runs(pieces(this.lineText, this.lineChunks), this.lineRtl);
         this.measureLine(font, style);
         this.measuredAt = epoch;
         this.spawned = 0;
         startsOver(() -> "other: a new lyric line");
         this.last = this.sentence;
         this.sentence = null;
         this.earlier.clear();
         if (this.hold) {
            this.letGo(now);
         }
      } else if (epoch != this.measuredAt) {
         this.lineWidth = Float.NaN;
         this.measureLine(font, style);
         this.measuredAt = epoch;
      }

      int due = 0;

      while (due < this.lineChunks.size() && (float)((int[])this.lineChunks.get(due))[0] <= sungChars) {
         due++;
      }

      for (this.spawned = skipTo(this.spawned, due, fresh, over); this.spawned < due; this.spawned++) {
         if (!this.hold) {
            this.letGo(now);
         }

         this.spawn(
            this.lineChunks.get(this.spawned), centre(fixedYaw, fixedPitch, camera.yRot(), camera.xRot(), this.gliding), camera, level, font, style, now
         );
      }

      if (this.lineText == null || over) {
         this.letGo(now);
      }

      this.expire(camera.position(), now);
   }

   void notices(double multiplier) {
      this.notices = multiplier;
   }

   static long titleHoldNs(double notices) {
      return (long)((double)ToastTime.shownFor(4.0F, notices) * 1.0E9);
   }

   void expire(Vec3 eye, long now) {
      for (WorldWords.Card c : this.cards) {
         if (c.title && c.goneAt < 0L && now - c.born > titleHoldNs(this.notices) || c.goneAt < 0L && c.pos.distanceTo(eye) > 48.0) {
            c.goneAt = now;
         }
      }

      Iterator<WorldWords.Card> it = this.cards.iterator();

      while (it.hasNext()) {
         WorldWords.Card cx = it.next();
         if (cx.goneAt >= 0L && (float)(now - cx.goneAt) > this.fade * 1.0E9F || cx.cutAt >= 0L && (float)(now - cx.cutAt) > cx.cutFor * 1.0E9F) {
            it.remove();
         }
      }
   }

   static int skipTo(int spawned, int due, boolean fresh, boolean over) {
      if (fresh && over) {
         return Math.max(spawned, due);
      } else {
         return due - spawned > 2 ? due - 2 : spawned;
      }
   }

   boolean carrying() {
      return this.gliding;
   }

   void travel(boolean on) {
      this.travel = on;
   }

   void glide(Vec3 eye, float yaw, float pitch, boolean flying, long now) {
      float seconds = (float)(now - this.lastGlide) / 1.0E9F;
      if (teleported(this.lastEye, eye, seconds) && (this.sentence != null || this.last != null)) {
         startsOver(() -> "jumped: the eye moved " + Math.round(this.lastEye.distanceTo(eye)) + " blocks in a frame");
         this.sentence = null;
         this.last = null;
      }

      this.fastRun = fastRun(this.fastRun, this.lastEye, eye, seconds);
      boolean gliding = this.travel && travelling(flying, this.fastRun);
      Vec3 moved = carry(this.lastEye, eye, gliding, seconds);
      this.lastGlide = now;
      this.gliding = gliding;
      float turn = Mth.wrapDegrees(yaw - this.lastYaw);
      float tilt = pitch - this.lastPitch;
      this.lastEye = eye;
      this.lastYaw = yaw;
      this.lastPitch = pitch;
      if (moved == Vec3.ZERO) {
         for (WorldWords.Card c : this.cards) {
            c.clip = clipKept(c.clip, moved);
         }

         if (this.sentence != null) {
            this.sentence.clip = clipKept(this.sentence.clip, moved);
         }

         if (this.last != null) {
            this.last.clip = clipKept(this.last.clip, moved);
         }
      } else {
         for (WorldWords.Card c : this.cards) {
            Vec3 offset = c.pos.add(moved).subtract(eye);
            c.pos = eye.add(swing(offset, turn, tilt, c.clip));
            c.clip = clipAfter(offset, c.clip, tilt);
            c.face += turn;
            c.slide = turned(c.slide, turn);
            c.slid = turned(c.slid, turn);
            c.knock = turned(c.knock, turn);
         }

         if (this.sentence != null) {
            this.sentence.swing(turn, tilt);
         }

         if (this.last != null) {
            this.last.swing(turn, tilt);
         }
      }
   }

   static Vec3 turned(Vec3 offset, float turn) {
      return turn != 0.0F && offset != Vec3.ZERO ? offset.yRot(-turn * (float) (Math.PI / 180.0)) : offset;
   }

   static float clipKept(float clip, Vec3 moved) {
      return moved == Vec3.ZERO ? 0.0F : clip;
   }

   static Vec3 swing(Vec3 offset, float turn, float tilt) {
      return swing(offset, turn, tilt, 0.0F);
   }

   static Vec3 swing(Vec3 offset, float turn, float tilt, float clip) {
      double far = offset.length();
      return !(far < 0.001) && (turn != 0.0F || tilt != 0.0F) ? direction(yawOf(offset) + turn, shownPitch(pitchOf(offset), clip, tilt)).scale(far) : offset;
   }

   static float shownPitch(float pitch, float clip, float tilt) {
      return Mth.clamp(pitch + clip + tilt, -80.0F, 80.0F);
   }

   static float clipAfter(Vec3 offset, float clip, float tilt) {
      if (offset.length() < 0.001) {
         return clip;
      } else {
         float pitch = pitchOf(offset);
         return pitch + clip + tilt - shownPitch(pitch, clip, tilt);
      }
   }

   static boolean travelling(boolean gliding, int fastRun) {
      return gliding || fastRun >= 3;
   }

   static int fastRun(int run, @Nullable Vec3 last, Vec3 eye, float seconds) {
      if (last != null && !(seconds <= 0.0F)) {
         float jump = Math.max(16.0F, 100.0F * Mth.clamp(seconds, 0.0F, 1.0F));
         double d2 = last.distanceToSqr(eye);
         double fast = 30.0 * (double)seconds;
         if (!Double.isFinite(d2)) {
            return 0;
         } else {
            return !(d2 > (double)(jump * jump)) && !(d2 <= fast * fast) ? run + 1 : 0;
         }
      } else {
         return 0;
      }
   }

   static boolean teleported(@Nullable Vec3 last, Vec3 eye, float seconds) {
      if (last == null) {
         return false;
      } else {
         float jump = Math.max(16.0F, 100.0F * Mth.clamp(seconds, 0.0F, 1.0F));
         double d2 = last.distanceToSqr(eye);
         return Double.isFinite(d2) && d2 > (double)jump * (double)jump;
      }
   }

   static Vec3 carry(@Nullable Vec3 last, Vec3 eye, boolean gliding, float seconds) {
      float jump = Math.max(16.0F, 100.0F * Mth.clamp(seconds, 0.0F, 1.0F));
      double d2 = last == null ? 0.0 : last.distanceToSqr(eye);
      return gliding && last != null && Double.isFinite(d2) && !(d2 > (double)(jump * jump)) ? eye.subtract(last) : Vec3.ZERO;
   }

   static float settled(float since) {
      return settle(since, 0.82F);
   }

   static float settledAlpha(float since) {
      return settle(since, 0.7F);
   }

   private static float settle(float since, float to) {
      if (since <= 0.0F) {
         return 1.0F;
      } else {
         float t = Mth.clamp(since / 0.35F, 0.0F, 1.0F);
         return 1.0F - (1.0F - to) * t * t * (3.0F - 2.0F * t);
      }
   }

   static int paled(int rgb, float gone) {
      return mix(rgb, 16052991, 0.55F * Mth.clamp(gone / 0.24F, 0.0F, 1.0F));
   }

   private static int keptColour(WorldWords.Card c, int rgb) {
      if (c.goneRgb < 0) {
         c.goneRgb = rgb;
      }

      return c.goneRgb;
   }

   private void letGo(long now) {
      for (WorldWords.Card c : this.cards) {
         if (c.goneAt < 0L && !c.title) {
            c.goneAt = now;
         }
      }
   }

   void announce(String title, String artist, float fixedYaw, float fixedPitch, Camera camera, Font font, Style style, long now) {
      this.cards.removeIf(c -> c.title);
      String text = titleText(title, this.capitals);
      if (!text.isEmpty()) {
         float[] centre = centre(fixedYaw, fixedPitch, camera.yRot(), camera.xRot(), this.gliding);
         float pitch = Mth.clamp(centre[1] - 12.0F - 9.0F, -75.0F, 60.0F);
         this.addTitle(text, centre[0], pitch, 1.7F, camera, font, style, now);
         String by = titleText(artist, this.capitals);
         if (!by.isEmpty()) {
            this.addTitle(by, centre[0], pitch + 4.2F, 0.93500006F, camera, font, style, now);
         }
      }
   }

   private void addTitle(String text, float yaw, float pitch, float size, Camera camera, Font font, Style style, long now) {
      LyricsRenderer.Display d = LyricsRenderer.Display.of(text);
      Vec3 dir = direction(yaw, pitch);
      float[] at = widths(d, font, style);
      float distance = 13.0F * this.away;
      WorldWords.Card c = new WorldWords.Card(
         d,
         at,
         camera.position().add(dir.scale((double)distance)),
         yaw,
         0.0F,
         0.0F,
         fitTitle(0.06F * size * this.away, at[at.length - 1], this.wordScale, distance),
         now
      );
      c.title = true;
      this.land(c, now);
   }

   static float fitTitle(float cardSize, float textWidth, float wordScale, float distance) {
      return fitSize(cardSize, textWidth * cardSize * wordScale, distance, 45.0F);
   }

   static String titleText(String title, boolean capitals) {
      String text = title.strip().replaceAll("\\s+", " ");
      if (text.codePointCount(0, text.length()) > 32) {
         text = text.substring(0, text.offsetByCodePoints(0, 31)).stripTrailing() + "…";
      }

      return capitals ? capitals(text) : text;
   }

   private static float[] widths(LyricsRenderer.Display d, Font font, Style style) {
      return prefixWidths(d.cps(), measurer(font, style));
   }

   private static ToDoubleFunction<String> measurer(Font font, Style style) {
      ToDoubleFunction<String> hook = measureHook;
      return hook != null ? hook : text -> (double)LyricsFont.width(font, style, text);
   }

   static float wholeWidth(int[] cps, ToDoubleFunction<String> measure) {
      if (cps.length == 0) {
         return 0.0F;
      } else if (cps.length <= 400) {
         return (float)measure.applyAsDouble(new String(cps, 0, cps.length));
      } else {
         float at = 0.0F;

         for (int v = 0; v < cps.length; v++) {
            at += (float)measure.applyAsDouble(new String(cps, v, 1));
         }

         return at;
      }
   }

   static float[] prefixWidths(int[] cps, ToDoubleFunction<String> measure) {
      float[] at = new float[cps.length + 1];

      for (int v = 1; v <= cps.length; v++) {
         at[v] = cps.length <= 400 ? (float)measure.applyAsDouble(new String(cps, 0, v)) : at[v - 1] + (float)measure.applyAsDouble(new String(cps, v - 1, 1));
      }

      return at;
   }

   static float[] centre(float fixedYaw, float yaw, float pitch, boolean gliding) {
      return centre(fixedYaw, Float.NaN, yaw, pitch, gliding);
   }

   static float[] centre(float fixedYaw, float fixedPitch, float yaw, float pitch, boolean gliding) {
      return !gliding && !Float.isNaN(fixedYaw) ? new float[]{fixedYaw, Float.isNaN(fixedPitch) ? 0.0F : fixedPitch} : new float[]{yaw, pitch};
   }

   private void spawn(int[] chunk, float[] centre, Camera camera, @Nullable ClientLevel level, Font font, Style style, long now) {
      String piece = new String(this.lineText.codePoints().toArray(), chunk[0], chunk[1] - chunk[0]);
      int slot = this.lineChunks.indexOf(chunk);
      LyricsRenderer.Display d;
      float[] at;
      if (slot >= 0 && slot < this.lineAt.length && this.lineAt[slot] != null) {
         d = this.lineDisplay[slot];
         at = this.lineAt[slot];
      } else {
         d = LyricsRenderer.Display.of(piece, this.lineRtl);
         at = widths(d, font, style);
      }

      if (this.flow && Float.isNaN(this.lineWidth)) {
         this.lineWidth = this.lineText == null ? 0.0F : wholeWidth(LyricsRenderer.Display.of(this.lineText).cps(), measurer(font, style));
      }

      int letters = 0;

      for (int cp : d.cps()) {
         if (Character.isLetterOrDigit(cp)) {
            letters++;
         }
      }

      float roll = this.next();
      if (this.flow && slot >= 0 && slot < this.lineRuns.length && this.lineRuns[slot] != 0) {
         roll = 0.5F;
      }

      float size = 0.06F * sizeFor(letters, roll) * (this.big && this.bigPiece >= 0 && slot == this.bigPiece ? 1.45F : 1.0F);
      Vec3 eye = camera.position();
      List<float[]> taken = new ArrayList<>(this.cards.size());
      List<WorldWords.Card> under = new ArrayList<>(this.cards.size());
      List<float[]> shown = new ArrayList<>(this.cards.size());
      List<float[]> lit = new ArrayList<>(this.cards.size());

      for (WorldWords.Card c : this.cards) {
         Vec3 to = c.pos.subtract(eye);
         if (to.length() > 0.001 && c.cutAt < 0L) {
            float[] print = footprint(
               to,
               riseAfter((float)(now - c.born) / 1.0E9F + 1.5F, this.rise) * c.lift + this.leftUp(c, now, 1.5F),
               c.at[c.at.length - 1] * c.size * this.wordScale / 2.0F,
               5.0F * c.size * this.wordScale
            );
            under.add(c);
            shown.add(print);
            if (c.of == null || c.of != this.sentence) {
               if (c.goneAt < 0L || goneAlpha((float)(now - c.goneAt) / 1.0E9F, this.fade) > 0.3F) {
                  taken.add(print);
               }

               if (c.goneAt < 0L) {
                  lit.add(print);
               }
            }
         }
      }

      List<float[]> avoid = new ArrayList<>(taken);
      List<float[]> firm = lit;
      if (this.avoidPlayers) {
         List<float[]> others = players(level, eye);
         avoid.addAll(others);
         lit.addAll(others);
      }

      if (this.clearMiddle) {
         float[] middle = new float[]{centre[0], centre[1] + 2.0F, 15.0F, 11.0F};
         avoid.add(middle);
         lit.add(middle);
      }

      this.placing = this.lineChunks.indexOf(chunk);
      WorldWords.Sentence before = this.sentence;
      float base = size;
      this.seenHalf = halfView(ScreenLayer.tanHalfV(), sliderFov());
      this.seenLow = lowestSeen(centre[1], this.seenHalf);
      this.seenSide = sideView(ScreenLayer.tanHalfH());
      boolean again = false;

      float[] spot;
      float shrink;
      Vec3 pos;
      float w;
      float h;
      while (true) {
         spot = this.flow ? this.follow(centre, at, base, avoid, firm, now) : this.scatter(centre, at, base, avoid);
         Vec3 dir = direction(spot[0], spot[1]);
         float meant = spot[2] * this.away;
         size = fitSize(base, at[at.length - 1] * base * this.away * this.wordScale, meant, 30.0F);
         w = at[at.length - 1] * size * this.away * this.wordScale / 2.0F;
         h = 5.0F * size * this.away * this.wordScale;
         float distance = clearReach(3.0F, meant, 1.0F, out -> buried(level, eye.add(dir.scale(out)), dir, w * (float)out / meant, h * (float)out / meant));
         shrink = distance / meant;
         pos = eye.add(dir.scale((double)distance));
         if (!buried(level, pos, dir, w * shrink, h * shrink)) {
            break;
         }

         if (this.sentence != null && (this.sentence != before || this.sentence.pieces <= 1)) {
            this.sentence.startedBuried = true;
         }

         if (again || !startsOverInsteadOfLift(this.flow, this.sentence, true)) {
            Vec3 there = eye.add(dir.scale((double)meant));
            float highest = liftLimit(this.flow, centre[1], this.seenHalf);
            float lowest = centre[1] + this.seenHalf - 2.0F;
            List<float[]> words = null;
            Vec3 roomy = null;
            Vec3 offView = null;

            for (int step = 1; step <= 16; step++) {
               int up = step <= 8 ? step : 8 - step;
               Vec3 lifted = there.add(0.0, (double)up, 0.0);
               Vec3 to = lifted.subtract(eye);
               if (up > 0 && floatedTop(to, h, this.flow ? 1.0F * this.rise : 0.0F) < highest) {
                  step = 8;
               } else if (up < 0 && pitchOf(to) > lowest) {
                  if (offView == null && !buried(level, lifted, dir, w, h) && inSight(level, eye, lifted, dir)) {
                     offView = lifted;
                  }
               } else if (!buried(level, lifted, dir, w, h) && inSight(level, eye, lifted, dir)) {
                  if (words == null) {
                     words = wordsUp(firm, under, shown, this.sentence);
                  }

                  if (crowding(yawOf(to), pitchOf(to), halfAngle(w, Math.sqrt(to.x * to.x + to.z * to.z)), halfAngle(h, to.length()), words) == 0.0F) {
                     pos = lifted;
                     shrink = 1.0F;
                     break;
                  }

                  if (roomy == null) {
                     roomy = lifted;
                  }
               }
            }

            if (roomy != null && buried(level, pos, dir, w * shrink, h * shrink)) {
               pos = roomy;
               shrink = 1.0F;
               break;
            }

            if (offView != null && pos.y > eye.y && buried(level, pos, dir, w * shrink, h * shrink)) {
               pos = offView;
               shrink = 1.0F;
            }
            break;
         }

         startsOver(() -> "buried: pieces " + this.sentence.pieces + " top " + this.sentence.top + " rows " + this.sentence.rows);
         WorldWords.Sentence cut = this.sentence;
         clearLine(this.cards, cut, this.earlier, now);
         if (!this.earlier.contains(cut)) {
            this.earlier.add(cut);
         }

         this.sentence = null;
         this.last = null;
         again = true;
      }

      float[] mine = footprint(pos.subtract(eye), 0.0F, w * shrink, h * shrink);
      if (before != null && this.sentence != before && !this.earlier.contains(before)) {
         this.earlier.add(before);
      }

      cutUnder(under, shown, mine, this.sentence, this.earlier, now);
      float turn = this.tilt
         * (
            this.flow && this.sentence != null
               ? this.sentence.turn + (this.next() * 2.0F - 1.0F) * 1.5F
               : Mth.lerp(this.next(), 10.0F, 30.0F) * (float)(this.next() < 0.5F ? -1 : 1)
         );
      float nod = this.tilt * (this.next() * 2.0F - 1.0F) * 7.0F * (this.flow ? 0.25F : 1.0F);
      w = this.tilt * (this.next() * 2.0F - 1.0F) * (this.flow ? tipFor(at[at.length - 1] / 2.0F) : 4.0F);
      if (this.flow && this.sentence != null) {
         w += spot[3];
      }

      WorldWords.Card card = new WorldWords.Card(d, at, pos, spot[0] + turn, nod, w, size * this.away * shrink, now);
      card.rtl = this.flow && this.lineRtl;
      card.of = this.flow ? this.sentence : null;
      card.lift = shrink;
      int nth = this.lineChunks.indexOf(chunk);
      card.along = nth >= 0 && this.lineChunks.size() >= 2 ? (float)nth / (float)(this.lineChunks.size() - 1) : 0.0F;
      this.land(card, now);
      int kept = 0;

      for (int k = this.cards.size() - 1; k >= 0; k--) {
         WorldWords.Card cx = this.cards.get(k);
         if (cx.cutAt < 0L && !cx.title && (!this.flow || !this.hold)) {
            if (++kept > this.maxCards) {
               if (cx.goneAt < 0L) {
                  cx.goneAt = now;
               } else {
                  cx.cutAt = now;
               }
            }
         }
      }
   }

   static void clearLine(List<WorldWords.Card> cards, @Nullable WorldWords.Sentence leaving, List<WorldWords.Sentence> earlier, long now) {
      for (WorldWords.Card c : cards) {
         if (!c.title && c.of != null && c.cutAt < 0L && (c.of == leaving || earlier.contains(c.of))) {
            c.cutAt = now;
            c.cutFor = 0.1F;
         }
      }
   }

   private static void cutUnder(
      List<WorldWords.Card> under, List<float[]> shown, float[] mine, @Nullable WorldWords.Sentence current, List<WorldWords.Sentence> earlier, long now
   ) {
      for (int k = 0; k < shown.size(); k++) {
         float[] o = shown.get(k);
         WorldWords.Card c = under.get(k);
         if (!c.title && (c.of == null || c.of != current)) {
            boolean own = c.of != null && earlier.contains(c.of);
            float most = c.goneAt < 0L && !own ? 0.6F : 1.0F;
            if (Math.abs(Mth.wrapDegrees(mine[0] - o[0])) < (mine[2] + o[2]) * most && Math.abs(mine[1] - o[1]) < (mine[3] + o[3]) * most) {
               c.cutAt = now;
               if (own) {
                  c.cutFor = 0.1F;
               }
            }
         }
      }
   }

   private float[] scatter(float[] centre, float[] at, float size, List<float[]> taken) {
      float bestYaw = 0.0F;
      float bestPitch = 0.0F;
      float bestDistance = 6.5F;
      float bestCost = Float.MAX_VALUE;
      int bestSlot = -1;

      for (int t = 0; t < 24 && bestCost > 0.0F; t++) {
         int slot = (int)(this.next() * 12.0F);
         if (slot != this.recent[0] && slot != this.recent[1]) {
            float out = 1.0F + 0.6F * (float)t / 23.0F;
            float yaw = centre[0] - SPOTS[slot][0] * out + (this.next() * 2.0F - 1.0F) * 3.5F;
            float pitch = Mth.clamp(centre[1] - 12.0F - SPOTS[slot][1] * out + (this.next() * 2.0F - 1.0F) * 3.0F, -75.0F, scatterDown(centre[1]));
            float distance = Mth.lerp(this.next(), 6.5F, 15.0F);
            float fit = fitted(size, at, this.wordScale, distance);
            float halfW = halfAngle(at[at.length - 1] * fit * this.wordScale / 2.0F, (double)(distance * Mth.cos((double)(pitch * (float) (Math.PI / 180.0)))))
               + 2.0F;
            float halfH = halfAngle(5.0F * fit * this.wordScale, (double)distance) + 1.7F;
            yaw = inSide(yaw, centre[0], halfW - 2.0F, this.seenSide);
            float cost = 0.0F;

            for (float[] o : taken) {
               float w = halfW + o[2] - Math.abs(Mth.wrapDegrees(yaw - o[0]));
               float h = halfH + o[3] - Math.abs(pitch - o[1]);
               if (w > 0.0F && h > 0.0F) {
                  cost += w * h;
               }
            }

            if (cost < bestCost) {
               bestCost = cost;
               bestSlot = slot;
               bestYaw = yaw;
               bestPitch = pitch;
               bestDistance = distance;
            }
         }
      }

      if (bestSlot < 0) {
         bestYaw = centre[0];
         bestPitch = centre[1] - 12.0F;
      }

      this.recent[1] = this.recent[0];
      this.recent[0] = bestSlot;
      return new float[]{bestYaw, bestPitch, bestDistance};
   }

   static float scatterDown(float view) {
      return Mth.clamp(view, 45.0F, 70.0F);
   }

   private float[] follow(float[] centre, float[] at, float size, List<float[]> taken, List<float[]> firm, long now) {
      return this.follow(centre, at, size, taken, firm, now, false);
   }

   private float[] follow(float[] centre, float[] at, float size, List<float[]> taken, List<float[]> firm, long now, boolean again) {
      float aside = this.clearMiddle ? 36.0F : 0.0F;
      if (this.sentence != null && (this.sentence.lost(centre[0], centre[1] - 12.0F, aside) || this.sentence.full(this.seenLow))) {
         startsOver(
            () -> this.sentence.full(this.seenLow)
                  ? "full: top " + this.sentence.top + " rows " + this.sentence.rows
                  : "lost: view " + centre[0] + "/" + centre[1] + " line " + this.sentence.left + "+" + this.sentence.width + " home " + this.sentence.home
         );
         clearLine(this.cards, this.sentence, this.earlier, now);
         this.sentence = null;
         this.last = null;
      }

      if (this.sentence == null) {
         boolean verse = this.last != null && this.last.rtl == this.lineRtl && !this.last.lost(centre[0], centre[1] - 12.0F, aside);
         float distance = verse ? this.last.distance : Mth.lerp(this.next(), 8.0F, 12.0F);
         float bestCost = Float.MAX_VALUE;
         float wide = (float)Math.toDegrees((double)(this.lineWidth * 0.06F * this.wordScale * 1.25F / distance));
         float room = rowSide(this.seenSide);
         float width = Math.min(34.0F * Mth.clamp(this.wordScale, 1.0F, 1.8F), 2.0F * room);
         int rows = Math.max(1, Mth.ceil(wide / (width * 0.85F)));
         float row = 2.0F * halfAngle(0.35999998F * (this.big && this.bigPiece >= 0 ? 1.45F : 1.0F) * this.wordScale, (double)distance) + 0.4F;
         float reach = centre[1] - 12.0F + 9.0F;
         if (verse && this.clearMiddle && Math.abs(Mth.wrapDegrees(this.last.left + this.last.width / 2.0F - centre[0])) < this.last.width / 2.0F + 15.0F) {
            reach = Math.min(reach, centre[1] + 2.0F - 11.0F - 1.7F);
         }

         if (verse && this.last.low + (float)rows * row <= reach) {
            bestCost = 0.0F;
            this.sentence = this.last.under();
         }

         float halfW = Math.min(wide, width) / 2.0F;
         float halfH = (float)rows * row / 2.0F + 1.7F;
         float below = (float)(rows - 2) * row / 2.0F;

         for (int t = 0; t < 24 && bestCost > 0.0F; t++) {
            float roll = this.next();
            float side = this.clearMiddle && !(roll < 0.5F) ? (roll < 0.75F ? -30.0F : 30.0F) : 0.0F;
            float left = onScreen(centre[0] + side - width / 2.0F + (this.next() * 2.0F - 1.0F) * 6.0F, width, centre[0], room);
            float top = centre[1] - 12.0F + (this.next() * 2.0F - 1.0F) * 5.0F;
            if (this.clearMiddle && side == 0.0F) {
               top = Math.min(top, centre[1] + 2.0F - 11.0F - 1.7F - (float)rows * row);
            }

            float turn = Mth.lerp(this.next(), 0.0F, 15.0F) * (float)(this.next() < 0.5F ? -1 : 1);
            float slope = this.tilt * this.curve * Mth.lerp(this.next(), 1.5F, 5.0F) * (float)(this.next() < 0.5F ? -1 : 1);
            float bend = this.tilt * this.curve * Mth.lerp(this.next(), 0.8F, 2.2F) * (float)(this.next() < 0.7F ? 1 : -1);
            float drift = (float)Math.toDegrees(Math.atan((double)(1.0F * this.rise / distance)));
            top = Mth.clamp(Math.max(top, belowTop(centre[1], width, slope, bend, row, drift)), -70.0F, WorldWords.Sentence.startDown(centre[1]));
            float cost = 0.0F;

            for (float[] o : taken) {
               float w = halfW + o[2] - Math.abs(Mth.wrapDegrees(left + halfW - o[0]));
               float h = halfH + o[3] - Math.abs(top + below - o[1]);
               if (w > 0.0F && h > 0.0F) {
                  cost += w * h;
               }
            }

            if (cost < bestCost) {
               bestCost = cost;
               this.sentence = new WorldWords.Sentence(left, top, distance, turn, slope, this.lineRtl, bend);
            }
         }

         this.sentence.width = width;
         this.sentence.rest = wide;
      }

      int run = this.placing >= 0 && this.placing < this.lineRuns.length ? this.lineRuns[this.placing] : 0;
      float depth = (this.next() * 2.0F - 1.0F) * 0.03F;
      float distancex = this.sentence.distance * (1.0F + (run == 0 ? depth : 0.0F));
      size = fitted(size, at, this.wordScale, distancex);
      float halfW = halfAngle(at[at.length - 1] * size * this.wordScale / 2.0F, (double)distancex);
      float halfH = halfAngle(5.0F * size * this.wordScale, (double)distancex);
      openRun(this.sentence, this.lineRuns, this.lineHalf, this.placing, this.wordScale, halfH);
      float[] mark = this.sentence.mark();
      int rowsBefore = this.sentence.rows;
      float[] at2 = placeClear(this.sentence, halfW, halfH, this.next() * 2.5F, step(this.sentence.pieces, this.next()), firm);
      if (!again && this.sentence.rows > rowsBefore && !rowFitsToItsEnd(this.sentence, at2[1] + halfH, centre, this.seenHalf)) {
         startsOver(() -> "below: top " + this.sentence.top + " rows " + this.sentence.rows);
         this.sentence.back(mark);
         clearLine(this.cards, this.sentence, this.earlier, now);
         this.sentence = null;
         this.last = null;
         return this.follow(centre, at, size, taken, firm, now, true);
      } else {
         closeRun(this.sentence, run);
         return new float[]{at2[0], at2[1], distancex, at2[2]};
      }
   }

   static void openRun(WorldWords.Sentence sentence, int[] runs, float[] half, int placing, float wordScale, float halfH) {
      int run = placing >= 0 && placing < runs.length ? runs[placing] : 0;
      if (run == 0) {
         sentence.forward();
      } else if (run == 1 || sentence.run <= 0.0F) {
         float[] halves = new float[runs.length - placing];
         int count = 0;
         float span = -0.7F * halfH;
         float below = (Float.isInfinite(sentence.low) ? sentence.top : sentence.low) + 0.4F + 2.0F * halfH + 0.7F;
         float right = sentence.left + sentence.width;
         float pitch = Math.max(
            Math.abs(sentence.widest(sentence.left, right, sentence.top, halfH, sentence.top)),
            Math.abs(sentence.widest(sentence.left, right, below, halfH, below))
         );

         for (int k = placing; k < runs.length; k++) {
            float h = halfAngle(half[k] * wordScale, (double)sentence.distance);
            span += 2.0F * WorldWords.Sentence.yawHalf(h, pitch) + 0.7F * halfH;
            if (count > 0 && span > sentence.width - 2.5F) {
               break;
            }

            halves[count++] = h;
            if (runs[k] == 3) {
               break;
            }
         }

         sentence.reverse(Arrays.copyOf(halves, count), (float)(count - 1) * 0.7F * halfH);
      }
   }

   static void closeRun(WorldWords.Sentence sentence, int run) {
      if (run == 3 || run != 0 && --sentence.runLeft <= 0) {
         sentence.forward();
      }
   }

   static float sideView(float tanHalfH) {
      return tanHalfH > 0.0F && !Float.isInfinite(tanHalfH) ? (float)Math.toDegrees(Math.atan((double)tanHalfH)) - 2.0F : Float.POSITIVE_INFINITY;
   }

   static float rowSide(float side) {
      return Math.max(8.0F, Math.min(40.0F, side));
   }

   static float inSide(float yaw, float centre, float halfW, float side) {
      float off = Mth.wrapDegrees(yaw - centre);
      float most = side - halfW;
      return Math.abs(off) <= most ? yaw : centre + (most <= 0.0F ? 0.0F : Math.copySign(most, off));
   }

   static float belowTop(float pitch, float width, float slope, float bend, float row, float drift) {
      float up = Math.max(0.0F, width * (float)Math.tan((double)(slope * (float) (Math.PI / 180.0)))) + Math.max(0.0F, bend);
      return pitch - 24.0F + up + row + drift;
   }

   static float liftLimit(boolean flow, float view, float halfView) {
      float top = view - halfView + 2.0F;
      return flow ? Math.max(top, view - 24.0F) : top;
   }

   static float floatedTop(Vec3 to, float halfHeight, float risen) {
      return Math.min(pitchOf(to), pitchOf(to.add(0.0, (double)risen, 0.0))) - halfAngle(halfHeight, to.length());
   }

   private static List<float[]> wordsUp(List<float[]> firm, List<WorldWords.Card> under, List<float[]> shown, @Nullable WorldWords.Sentence current) {
      List<float[]> words = new ArrayList<>(firm);

      for (int k = 0; k < under.size(); k++) {
         WorldWords.Card c = under.get(k);
         if (current != null && c.of == current && c.goneAt < 0L) {
            words.add(shown.get(k));
         }
      }

      return words;
   }

   private static double sliderFov() {
      Minecraft mc = Minecraft.getInstance();
      return mc == null ? 70.0 : (double)mc.options.fov().get().intValue();
   }

   static float halfView(float tanHalfV, double sliderFovDeg) {
      double tan = tanHalfV > 0.0F && !Float.isInfinite(tanHalfV) ? (double)tanHalfV : Math.tan(sliderFovDeg * (float) (Math.PI / 180.0) / 2.0);
      return (float)Math.toDegrees(Math.atan(tan));
   }

   static float lowestSeen(float pitch, float halfView) {
      return Math.min(WorldWords.Sentence.rowLimit(pitch), pitch + halfView - 2.0F);
   }

   static boolean rowFits(float reach, float yawOff, float view, float halfView) {
      float down = reach - view;
      if (down <= 0.0F) {
         return true;
      } else {
         float cos = (float)Math.cos((double)(Mth.clamp(Math.abs(yawOff), 0.0F, 89.0F) * (float) (Math.PI / 180.0)));
         return down < 89.0F
            && Math.tan((double)(down * (float) (Math.PI / 180.0))) / (double)cos <= Math.tan((double)(halfView * (float) (Math.PI / 180.0))) * 0.88F;
      }
   }

   static boolean rowFitsToItsEnd(WorldWords.Sentence line, float foot, float[] centre, float halfView) {
      float wide = Math.max(Math.abs(Mth.wrapDegrees(line.left - centre[0])), Math.abs(Mth.wrapDegrees(line.left + line.width - centre[0])));
      float drop = line.width * Math.max(0.0F, -((float)Math.tan((double)(line.slope * (float) (Math.PI / 180.0))))) + Math.max(0.0F, -line.bend) + 0.7F;
      return rowFits(foot + drop, wide, centre[1], halfView);
   }

   static float onScreen(float left, float width, float centre) {
      return onScreen(left, width, centre, 40.0F);
   }

   static float onScreen(float left, float width, float centre, float side) {
      return Mth.clamp(left, centre - side, centre + side - Math.min(width, 2.0F * side));
   }

   static float clearReach(float from, float to, float step, DoublePredicate blocked) {
      float d = from;

      while (d < to) {
         float next = Math.min(d + step, to);
         if (blocked.test((double)next)) {
            return d;
         }

         d = next;
      }

      return Math.max(from, to);
   }

   static boolean inSight(@Nullable ClientLevel level, Vec3 eye, Vec3 to, Vec3 dir) {
      Vec3 way = to.subtract(eye);
      float length = (float)way.length();
      if (!(length > 1.0F)) {
         return true;
      } else {
         Vec3 unit = way.scale(1.0 / (double)length);
         return clearReach(1.0F, length, 1.0F, out -> buried(level, eye.add(unit.scale(out)), dir, 0.0F, 0.0F)) >= length;
      }
   }

   static boolean buried(@Nullable ClientLevel level, Vec3 pos, Vec3 dir, float halfW, float halfH) {
      Predicate<Vec3> hook = buriedHook;
      if (hook != null) {
         return hook.test(pos);
      } else if (level == null) {
         return false;
      } else {
         double flat = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
         Vec3 right = flat < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(-dir.z / flat, 0.0, dir.x / flat);
         halfH += 0.25F;
         int across = Math.max(1, Mth.ceil(halfW / 0.5F));
         int down = Math.max(1, Mth.ceil(halfH / 0.5F));

         for (int i = -across; i <= across; i++) {
            for (int j = -down; j <= down; j++) {
               BlockPos at = BlockPos.containing(
                  pos.add(right.scale((double)((float)i * halfW / (float)across))).add(0.0, (double)((float)j * halfH / (float)down), 0.0)
               );
               if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   static float step(int piece, float roll) {
      return (float)(piece % 2 == 0 ? -1 : 1) * Mth.lerp(roll, 0.45F, 1.0F) * 0.7F;
   }

   static float[] placeClear(WorldWords.Sentence line, float halfW, float halfH, float indent, float bob, List<float[]> taken) {
      if (line.run > 0.0F && !Float.isNaN(line.runAt)) {
         return line.place(halfW, halfH, indent, bob);
      } else {
         float[] mark = line.mark();
         int rows = line.rows;
         int best = 0;
         float least = Float.MAX_VALUE;

         for (int t = 0; t < 6; t++) {
            float[] at = tryPlace(line, halfW, halfH, indent, bob);
            if (line.rows - rows > 1) {
               break;
            }

            float crowd = line.run > 0.0F
               ? crowding(line.roomMiddle(), (line.runHigh + line.runLow) / 2.0F, line.run / 2.0F, halfH + (line.runLow - line.runHigh) / 2.0F, taken)
               : crowding(at[0], at[1], halfW, halfH, taken);
            if (crowd == 0.0F) {
               return at;
            }

            if (crowd < least) {
               least = crowd;
               best = t;
            }
         }

         line.back(mark);
         float[] atx = null;

         for (int t = 0; t <= best; t++) {
            atx = tryPlace(line, halfW, halfH, indent, bob);
         }

         return atx;
      }
   }

   private static float[] tryPlace(WorldWords.Sentence line, float halfW, float halfH, float indent, float bob) {
      if (line.run > 0.0F) {
         line.runAt = Float.NaN;
      }

      return line.place(halfW, halfH, indent, bob);
   }

   static boolean clear(float yaw, float pitch, float halfW, float halfH, List<float[]> taken) {
      return crowding(yaw, pitch, halfW, halfH, taken) == 0.0F;
   }

   static float crowding(float yaw, float pitch, float halfW, float halfH, List<float[]> taken) {
      float crowd = 0.0F;

      for (float[] o : taken) {
         float padW = o[2] + 0.4F;
         float padH = o[3] + 0.4F;
         float w = Math.min(halfW + padW - Math.abs(Mth.wrapDegrees(yaw - o[0])), 2.0F * Math.min(halfW, padW));
         float h = Math.min(halfH + padH - Math.abs(pitch - o[1]), 2.0F * Math.min(halfH, padH));
         if (w > 0.0F && h > 0.0F) {
            crowd += w * h;
         }
      }

      return crowd;
   }

   static float middleFade(Vector3f to, float halfW, float halfH, float yaw, float pitch) {
      Vec3 v = new Vec3((double)to.x, (double)to.y, (double)to.z);
      double far = v.length();
      double flat = Math.sqrt(v.x * v.x + v.z * v.z);
      if (far < 0.001) {
         return 1.0F;
      } else {
         float x = (Math.abs(Mth.wrapDegrees(yawOf(v) - yaw)) - halfAngle(halfW, flat)) / 15.0F;
         float y = (Math.abs(pitchOf(v) - pitch - 2.0F) - halfAngle(halfH, far)) / 11.0F;
         float out = Mth.clamp((Math.max(x, y) - 0.35F) / 0.65F, 0.0F, 1.0F);
         return Mth.lerp(out * out * (3.0F - 2.0F * out), 0.12F, 1.0F);
      }
   }

   static Vec3 direction(float yaw, float pitch) {
      return new Vec3(
         (double)(-Mth.sin((double)(yaw * (float) (Math.PI / 180.0))) * Mth.cos((double)(pitch * (float) (Math.PI / 180.0)))),
         (double)(-Mth.sin((double)(pitch * (float) (Math.PI / 180.0)))),
         (double)(Mth.cos((double)(yaw * (float) (Math.PI / 180.0))) * Mth.cos((double)(pitch * (float) (Math.PI / 180.0))))
      );
   }

   private static float yawOf(Vec3 v) {
      return (float)Math.toDegrees(Math.atan2(-v.x, v.z));
   }

   private static float pitchOf(Vec3 v) {
      return (float)(-Math.toDegrees(Math.asin(Mth.clamp(v.y / v.length(), -1.0, 1.0))));
   }

   static float tipFor(float halfWidth) {
      float most = 5.0F;
      return halfWidth <= 1.2F ? most : Math.min(most, (float)Math.toDegrees(Math.asin((double)(1.2F / halfWidth))));
   }

   static float[] footprint(Vec3 to, float risen, float halfWidth, float halfHeight) {
      Vec3 now = to.add(0.0, (double)risen, 0.0);
      float from = pitchOf(to);
      float at = pitchOf(now);
      double far = to.length();
      double flat = Math.sqrt(to.x * to.x + to.z * to.z);
      return new float[]{yawOf(to), (from + at) / 2.0F, halfAngle(halfWidth, flat), halfAngle(halfHeight, far) + Math.abs(from - at) / 2.0F};
   }

   private void separate(Vec3 eye, long now) {
      float dt = this.lastNudge == 0L ? 0.0F : Mth.clamp((float)(now - this.lastNudge) / 1.0E9F, 0.0F, 0.1F);
      this.lastNudge = now;
      Minecraft mc = Minecraft.getInstance();
      ClientLevel level = mc == null ? null : mc.level;
      List<float[]> people = this.avoidPlayers ? players(level, eye) : List.of();
      List<float[]> seen = this.nudgeSeen;
      seen.clear();
      List<WorldWords.Card> order = this.nudgeOrder;
      order.clear();

      for (WorldWords.Card c : this.cards) {
         if (c.goneAt < 0L) {
            order.add(c);
         }
      }

      for (WorldWords.Card cx : this.cards) {
         if (cx.goneAt >= 0L) {
            order.add(cx);
         }
      }

      for (WorldWords.Card cxx : order) {
         if (cxx.fellAt < 0L && cxx.cutAt < 0L && (cxx.goneAt < 0L || !(goneAlpha((float)(now - cxx.goneAt) / 1.0E9F, this.fade) < 0.1F))) {
            Vec3 to = cxx.pos.add(cxx.slide).subtract(eye);
            if (!(to.length() < 0.001)) {
               float halfW = cxx.display.cps().length == 0 ? 0.0F : cxx.at[cxx.at.length - 1] * cxx.size * this.wordScale / 2.0F;
               float[] mine = footprint(
                  to, riseAfter((float)(now - cxx.born) / 1.0E9F, this.rise) * cxx.lift + this.leftUp(cxx, now, 0.0F), halfW, 5.0F * cxx.size * this.wordScale
               );

               for (float[] o : join(people, this.nudge ? seen : List.of())) {
                  float[] move = push(o, mine);
                  if (move[0] != 0.0F || move[1] != 0.0F) {
                     double far = to.length();
                     double flat = Math.sqrt(to.x * to.x + to.z * to.z);
                     Vec3 side = sideStep(to, move[0]);
                     Vec3 up = new Vec3(0.0, far * Math.tan((double)(-move[1] * (float) (Math.PI / 180.0))), 0.0);
                     Vec3 dir = to.normalize();
                     Vec3 here = cxx.pos.add(cxx.slide);
                     if (!stillBlocked(cxx.blockedAt, cxx.blockedPos, cxx.blockedEye, now, here, eye)) {
                        float halfBlocks = cxx.at[cxx.at.length - 1] * cxx.size * this.wordScale / 2.0F;
                        float tall = 5.0F * cxx.size * this.wordScale;
                        if (buried(level, cxx.pos.add(cxx.slide).add(side).add(up), dir, halfBlocks, tall)) {
                           up = new Vec3(0.0, Math.abs(up.y) + Math.abs(far * Math.tan((double)(move[0] * (float) (Math.PI / 180.0)))), 0.0);
                           side = Vec3.ZERO;
                           if (buried(level, cxx.pos.add(cxx.slide).add(up), dir, halfBlocks, tall)) {
                              cxx.blockedAt = now;
                              cxx.blockedPos = here;
                              cxx.blockedEye = eye;
                              continue;
                           }

                           move[0] = 0.0F;
                           move[1] = -halfAngle((float)up.y, far);
                        }

                        cxx.slide = cxx.slide.add(side).add(up);
                        mine[0] += move[0];
                        mine[1] += move[1];
                     }
                  }
               }

               seen.add(mine);
            }
         }
      }

      float ease = glideEase(dt, Calm.motion());

      for (WorldWords.Card cxxx : this.cards) {
         if (!cxxx.slid.equals(cxxx.slide)) {
            cxxx.slid = cxxx.slid.add(cxxx.slide.subtract(cxxx.slid).scale((double)ease));
         }
      }
   }

   static boolean stillBlocked(long blockedAt, Vec3 blockedPos, Vec3 blockedEye, long now, Vec3 pos, Vec3 eye) {
      return blockedAt >= 0L && now - blockedAt < 500000000L && pos.distanceToSqr(blockedPos) < 1.0 && eye.distanceToSqr(blockedEye) < 1.0;
   }

   private void knockAt(Vec3 eye, Vec3 look, long now) {
      float yaw = yawOf(look);
      float pitch = pitchOf(look);
      WorldWords.Card best = null;
      double bestFar = Double.MAX_VALUE;

      for (WorldWords.Card c : this.cards) {
         if (c.fellAt < 0L && c.cutAt < 0L && (c.goneAt < 0L || !(goneAlpha((float)(now - c.goneAt) / 1.0E9F, this.fade) < 0.2F))) {
            Vec3 to = c.pos
               .add(c.slid)
               .add(0.0, (double)(riseAfter((float)(now - c.born) / 1.0E9F, this.rise) * c.lift + this.leftUp(c, now, 0.0F)), 0.0)
               .subtract(eye);
            float halfW = c.display.cps().length == 0 ? 0.0F : c.at[c.at.length - 1] * c.size * this.wordScale / 2.0F;
            float[] box = footprint(to, 0.0F, halfW + 1.0F, 5.0F * c.size * this.wordScale + 1.0F);
            if (Math.abs(Mth.wrapDegrees(yaw - box[0])) < box[2] && Math.abs(pitch - box[1]) < box[3] && to.length() < bestFar) {
               best = c;
               bestFar = to.length();
            }
         }
      }

      if (best != null) {
         best.hitAt = now;
         if (this.flashStarts(now)) {
            best.hitFlashAt = now;
         }

         Vec3 to = best.pos.add(best.slid).subtract(eye);
         Vec3 away = to.normalize();
         Vec3 side = new Vec3(-away.z, 0.0, away.x).normalize();
         best.knock = away.scale(0.3)
            .add(side.scale((double)((float)(this.next() < 0.5F ? -1 : 1) * Mth.lerp(this.next(), 0.5F, 0.9F))))
            .add(0.0, 0.7, 0.0)
            .scale(Math.max(2.5, to.length() * 0.12F));
         best.spin = (float)(this.next() < 0.5F ? -1 : 1) * Mth.lerp(this.next(), 30.000002F, 50.0F);
      }
   }

   static float knockOut(float seconds) {
      if (!(seconds <= 0.0F) && !(seconds >= 2.2F)) {
         float t = seconds / 0.3F;
         return t * (float)Math.exp((double)(1.0F - t));
      } else {
         return 0.0F;
      }
   }

   static float knockWobble(float seconds) {
      return !(seconds <= 0.0F) && !(seconds >= 2.2F) ? (float)(Math.exp((double)(-3.0F * seconds)) * Math.sin((double)(18.0F * seconds))) : 0.0F;
   }

   private static List<float[]> join(List<float[]> a, List<float[]> b) {
      if (a.isEmpty()) {
         return b;
      } else {
         List<float[]> both = new ArrayList<>(a);
         both.addAll(b);
         return both;
      }
   }

   static Vec3 sideStep(Vec3 to, float yawDeg) {
      double flat = Math.sqrt(to.x * to.x + to.z * to.z);
      return flat < 1.0E-6 ? Vec3.ZERO : new Vec3(-to.z, 0.0, to.x).normalize().scale(flat * Math.tan((double)(yawDeg * (float) (Math.PI / 180.0))));
   }

   static float[] push(float[] a, float[] b) {
      float dx = Mth.wrapDegrees(b[0] - a[0]);
      float dy = b[1] - a[1];
      float w = a[2] + b[2] - Math.abs(dx);
      float h = a[3] + b[3] - Math.abs(dy);
      if (w <= 0.0F || h <= 0.0F) {
         return NO_PUSH;
      } else {
         return h <= w ? new float[]{0.0F, (float)(dy < 0.0F ? -1 : 1) * (h + 0.6F)} : new float[]{(float)(dx < 0.0F ? -1 : 1) * (w + 0.6F), 0.0F};
      }
   }

   static float halfAngle(float half, double distance) {
      return (float)Math.toDegrees(Math.atan2((double)half, distance));
   }

   static int shownLetters(int[] logical, boolean instant, float age) {
      int letters = 0;

      for (int l : logical) {
         letters = Math.max(letters, l + 1);
      }

      return instant ? letters : Mth.ceil((float)letters * Math.min(1.0F, age / 0.23F));
   }

   private float next() {
      this.rng = this.rng * 6364136223846793005L + 1442695040888963407L;
      return (float)(this.rng >>> 40) / 1.6777216E7F;
   }

   void render(
      PoseStack pose,
      SubmitNodeCollector out,
      Camera camera,
      DisplayMode mode,
      Style style,
      int rgb,
      float alpha,
      float glow,
      float day,
      float scale,
      boolean light,
      long now
   ) {
      int copies = light ? 2 : 3;
      if (this.shadowStyle == null || style != this.shadowBase) {
         this.shadowBase = style;
         this.shadowStyle = style.withColor(328716);
      }

      Style shadowStyle = this.shadowStyle;
      Vec3 eye = camera.position();
      if (this.nudge || this.avoidPlayers) {
         this.separate(eye, now);
      }

      Vec3 look = direction(camera.yRot(), camera.xRot());
      if (this.swung) {
         this.swung = false;
         this.knockAt(eye, look, now);
      }

      float still = Calm.motion();
      boolean noFlash = Calm.hideFlashes();
      WorldWords.Card sung = null;

      for (WorldWords.Card c : this.cards) {
         if (c.goneAt < 0L && c.cutAt < 0L && !c.title) {
            sung = c;
         }
      }

      for (int i = 0; i < this.cards.size(); i++) {
         WorldWords.Card cx = this.cards.get(i);
         float age = (float)(now - cx.born) / 1.0E9F;
         float gone = cx.goneAt < 0L ? 0.0F : (float)(now - cx.goneAt) / 1.0E9F;
         boolean popping = this.arrival == SkyLyricsConfig.WorldArrival.POP;
         float fadeIn = this.arrival == SkyLyricsConfig.WorldArrival.FADE ? 0.5F : 0.14F;
         boolean melting = cx.goneAt >= 0L && this.leave == SkyLyricsConfig.WorldLeave.DISSOLVE;
         float wane = cx.goneAt >= 0L && !melting ? goneAlpha(gone, this.fade) : 1.0F;
         float melt = melting ? Mth.clamp(gone / this.fade, 0.0F, 1.0F) : -1.0F;
         float a = alpha * Mth.clamp(age / fadeIn, 0.0F, 1.0F) * wane * (cx.cutAt < 0L ? 1.0F : cutAlpha((float)(now - cx.cutAt) / 1.0E9F, cx.cutFor));
         float fell = cx.fellAt < 0L ? 0.0F : (float)(now - cx.fellAt) / 1.0E9F;
         if (cx.fellAt >= 0L) {
            a *= goneAlpha(fell, 1.6F);
         }

         if (!(a < 0.03F)) {
            float x = (float)(cx.pos.x + cx.slid.x - eye.x);
            float z = (float)(cx.pos.z + cx.slid.z - eye.z);
            float sway = swayAngle(age, cx.born);
            float rocking = this.tilt * still;
            float flashing = Calm.flash(noFlash, 1.0F);
            float y = (float)(cx.pos.y + cx.slid.y - eye.y)
               + riseAfter(age, this.rise) * cx.lift
               + this.leftUp(cx, now, 0.0F)
               + rocking * 0.05F * Mth.sin((double)sway)
               - fallDrop(fell, still);
            float hit = cx.hitAt < 0L ? -1.0F : (float)(now - cx.hitAt) / 1.0E9F;
            float spin = 0.0F;
            float squash = 1.0F;
            float shove = knockOut(hit) * still;
            if (shove > 0.0F) {
               x += (float)cx.knock.x * shove;
               y += (float)cx.knock.y * shove;
               z += (float)cx.knock.z * shove;
               spin = cx.spin * knockWobble(hit) * still;
               squash = 1.0F + 0.25F * knockWobble(hit * 1.6F) * still;
            }

            int n = cx.display.cps().length;
            float enter = Calm.around(this.arrival == SkyLyricsConfig.WorldArrival.ZOOM ? zoomIn(age) : (popping && !this.flow ? pop(age) : 1.0F), 1.0F, still);
            float replaced = i + 1 < this.cards.size() ? (float)(now - this.cards.get(i + 1).born) / 1.0E9F : -1.0F;
            float since = cx != sung && !cx.title ? (replaced >= 0.0F ? replaced : (cx.goneAt >= 0L ? gone : -1.0F)) : -1.0F;
            float grow = cx.size
               * scale
               * enter
               * settled(since)
               * (cx.goneAt >= 0L && this.leave == SkyLyricsConfig.WorldLeave.SHRINK ? leaveSize(gone, this.fade, still) : 1.0F)
               * squash;
            a *= settledAlpha(since);
            Vector3f centre = CENTRE.set(x, y, z);
            float blown = blownBack(this.leave, gone, this.fade, cx.rtl, still);
            if (showing(centre, cx.at[n] * grow / 2.0F, grow, look, blown)) {
               if (this.clearMiddle) {
                  a *= middleFade(centre, cx.at[n] * grow / 2.0F, 5.0F * grow, camera.yRot(), camera.xRot());
                  if (a < 0.03F) {
                     continue;
                  }
               }

               if (cx.goneAt < 0L) {
                  LyricsInView.check(centre, cx.at[n] * grow / 2.0F, 5.0F * grow);
               }

               float face = seenFromBehind(x, z, cx.face) ? cx.face + 180.0F : cx.face;
               int shown = shownLetters(cx.display.logical(), this.flow || !popping, age);
               float typed = this.arrival == SkyLyricsConfig.WorldArrival.TYPE ? age : -1.0F;
               int own = cx.title ? rgb : toned(rgb, this.toneRgb, cx.along);
               int colour = cx.goneAt < 0L ? mix(own, 16777215, landingFlash(cx.flashes, age) * flashing) : paled(keptColour(cx, own), gone);
               if (shove > 0.0F) {
                  colour = mix(colour, 16777215, hitFlash(cx.hitFlashAt, now) * flashing);
               }

               pose.pushPose();
               pose.translate(x, y, z);
               pose.mulPose(
                  TURN.rotationY((float) Math.PI - face * (float) (Math.PI / 180.0))
                     .rotateX(cx.nod * (float) (Math.PI / 180.0))
                     .rotateZ(
                        (
                              cx.lean
                                 + rocking * 1.6F * Mth.cos((double)sway)
                                 + ((cx.born & 1L) == 0L ? 40.0F : -40.0F) * still * fell
                                 + spin
                                 - 14.0F * blown / 48.0F
                           )
                           * (float) (Math.PI / 180.0)
                     )
               );
               pose.scale(grow, -grow, grow);
               float x0 = -cx.at[n] / 2.0F - (this.flow && popping ? (float)(cx.rtl ? -1 : 1) * slideIn(age, still) : 0.0F) + blown;
               float y0 = -3.8F - (this.arrival == SkyLyricsConfig.WorldArrival.DROP ? dropIn(age) * still : 0.0F);
               if (!this.soft) {
                  float shade = a * shadowOpacity(day) * wane;
                  draw(pose, out, cx, shown, melt, typed, 0, shadowStyle, shade, x0 + 0.7F, y0 + 0.9F, -0.5F, mode);
                  float edge = a * edgeOpacity(day) * wane;
                  int k = 0;

                  for (int n4 = outlineCopies(light, edge); k < n4; k++) {
                     draw(pose, out, cx, shown, melt, typed, 0, shadowStyle, edge, x0 + (k < 2 ? -0.5F : 0.5F), y0 + (k % 2 == 0 ? -0.5F : 0.5F), -0.5F, mode);
                  }
               }

               float ring = a
                  * Mth.clamp(age / fadeIn, 0.0F, 1.0F)
                  * 0.4F
                  * glow
                  * glowFor(cx == sung || cx.title, cx.goneAt < 0L ? -1.0F : gone, replaced, light)
                  / 2.0F
                  * 3.0F
                  / (float)copies;
               int halo = mix(this.glowRgb < 0 ? neon(colour) : this.glowRgb, 0, 0.75F * day);
               Style haloStyle = copies > 0 && ring * 255.0F >= 4.0F ? cx.haloStyle(style, halo) : null;

               for (int k = 0; k < copies && ring * 255.0F >= 4.0F; k++) {
                  float turn = (float)k * (float) (Math.PI * 2) / (float)copies + 0.5F;
                  draw(pose, out, cx, shown, melt, typed, 1, haloStyle, ring, x0 + Mth.cos((double)turn) * 1.1F, y0 + Mth.sin((double)turn) * 1.1F, 0.1F, mode);
               }

               draw(pose, out, cx, shown, melt, typed, 2, cx.faceStyle(style, colour), a, x0, y0, 0.3F, mode);
               pose.popPose();
            }
         }
      }
   }

   static boolean showing(Vector3f centre, float halfW, float grow, Vec3 look) {
      return showing(centre, halfW, grow, look, 0.0F);
   }

   static float cullRadius(float halfW, float grow, float blown) {
      float halfH = 6.0F * grow;
      return Mth.sqrt(halfW * halfW + halfH * halfH) + 3.0F * grow + Math.abs(blown) * grow;
   }

   static boolean showing(Vector3f centre, float halfW, float grow, Vec3 look, float blown) {
      if (ScreenLayer.ready()) {
         return ScreenLayer.ballInView(centre, cullRadius(halfW, grow, blown));
      } else {
         float far = centre.length();
         return far < 0.001F || ((double)centre.x * look.x + (double)centre.y * look.y + (double)centre.z * look.z) / (double)far >= 0.3F;
      }
   }

   static int outlineCopies(boolean light, float edge) {
      return !light && edge * 255.0F >= 4.0F ? 4 : 0;
   }

   static float glowFor(boolean sung, float gone) {
      if (gone < 0.0F) {
         return sung ? 1.3F : 0.8F;
      } else {
         return 0.8F * (1.0F - Mth.clamp(gone / 0.6F, 0.0F, 1.0F));
      }
   }

   static float glowFor(boolean sung, float gone, float replaced, boolean light) {
      float g = glowFor(sung, gone);
      if (light && !sung && replaced >= 0.0F) {
         g = Math.min(g, 0.8F * (1.0F - Mth.clamp(replaced / 0.6F, 0.0F, 1.0F)));
      }

      return g;
   }

   static float swayAngle(float age, long born) {
      return age * ((float) Math.PI * 4.0F / 11.0F) + (float)(born >>> 16 & 1023L) * 0.0061359233F;
   }

   static float fallDrop(float seconds) {
      return 3.0F * seconds * seconds / 2.0F;
   }

   static float riseAfter(float age, float rise) {
      return Math.min(age * 0.25F, 1.0F) * rise;
   }

   static float edgeOpacity(float day) {
      return 0.7F * Mth.clamp((day - 0.2F) / 0.8F, 0.0F, 1.0F);
   }

   static float shadowOpacity(float day) {
      return Mth.lerp(Mth.clamp(day, 0.0F, 1.0F), 0.55F, 0.85F);
   }

   static boolean seenFromBehind(float x, float z, float face) {
      return -x * Mth.sin((double)(face * (float) (Math.PI / 180.0))) + z * Mth.cos((double)(face * (float) (Math.PI / 180.0))) < 0.0F;
   }

   private static void draw(
      PoseStack pose,
      SubmitNodeCollector out,
      WorldWords.Card c,
      int shown,
      float melt,
      float typed,
      int kind,
      Style coloured,
      float alpha,
      float x0,
      float y0,
      float z,
      DisplayMode mode
   ) {
      int alphaByte = Math.round(alpha * 255.0F);
      if (alphaByte >= 4) {
         LyricsRenderer.Display d = c.display;
         int n = d.cps().length;
         pose.pushPose();
         pose.translate(0.0F, 0.0F, z);
         int from = 0;

         while (from < n) {
            int each = letterByte(c, from, melt, typed, alpha, alphaByte);
            if (d.group()[from] < shown && each >= 4) {
               int to = from + 1;

               while (to < n && d.group()[to] < shown && letterByte(c, to, melt, typed, alpha, alphaByte) == each) {
                  to++;
               }

               FormattedCharSequence seq = c.run(kind, from, to, coloured);
               out.submitText(pose, x0 + c.at[from], y0, seq, false, mode, 15728880, each << 24 | 16777215, 0, 0);
               from = to;
            } else {
               from++;
            }
         }

         pose.popPose();
      }
   }

   private static int letterByte(WorldWords.Card c, int v, float melt, float typed, float alpha, int alphaByte) {
      if (melt < 0.0F && typed < 0.0F) {
         return alphaByte;
      } else {
         int letter = c.display.group()[v];
         float left = melt < 0.0F ? 1.0F : letterLeft(c.born, letter, melt);
         float in = typed < 0.0F ? 1.0F : typedIn(letter, typed);
         return Math.round(alpha * left * in * 255.0F);
      }
   }

   static int neon(int rgb) {
      int r = rgb >> 16 & 0xFF;
      int g = rgb >> 8 & 0xFF;
      int b = rgb & 0xFF;
      int top = Math.max(r, Math.max(g, b));
      return richer(r, top) << 16 | richer(g, top) << 8 | richer(b, top);
   }

   private static int richer(int channel, int top) {
      return Math.max(0, Math.round((float)top - (float)(top - channel) * 1.7F));
   }

   private static int mix(int from, int to, float t) {
      int r = Math.round(Mth.lerp(t, (float)(from >> 16 & 0xFF), (float)(to >> 16 & 0xFF)));
      int g = Math.round(Mth.lerp(t, (float)(from >> 8 & 0xFF), (float)(to >> 8 & 0xFF)));
      int b = Math.round(Mth.lerp(t, (float)(from & 0xFF), (float)(to & 0xFF)));
      return r << 16 | g << 8 | b;
   }

   private static final class Card {
      final LyricsRenderer.Display display;
      final float[] at;
      Vec3 pos;
      long blockedAt = -1L;
      Vec3 blockedPos = Vec3.ZERO;
      Vec3 blockedEye = Vec3.ZERO;
      final float nod;
      final float lean;
      final float size;
      float face;
      float clip;
      final long born;
      long goneAt = -1L;
      int goneRgb = -1;
      long cutAt = -1L;
      float cutFor = 0.3F;
      boolean title;
      long fellAt = -1L;
      @Nullable
      WorldWords.Sentence of;
      float lift = 1.0F;
      boolean rtl;
      Vec3 slide = Vec3.ZERO;
      Vec3 slid = Vec3.ZERO;
      long hitAt = -1L;
      long hitFlashAt = -1L;
      boolean flashes = true;
      Vec3 knock = Vec3.ZERO;
      float spin;
      float along;
      @Nullable
      private Style faceBase;
      @Nullable
      private Style faceStyle;
      @Nullable
      private Style haloBase;
      @Nullable
      private Style haloStyle;
      private int faceRgb;
      private int haloRgb;
      private final WorldWords.Run[] runs = new WorldWords.Run[3];

      Style faceStyle(Style base, int rgb) {
         if (this.faceStyle == null || base != this.faceBase || rgb != this.faceRgb) {
            this.faceBase = base;
            this.faceRgb = rgb;
            this.faceStyle = base.withColor(rgb);
         }

         return this.faceStyle;
      }

      Style haloStyle(Style base, int rgb) {
         if (this.haloStyle == null || base != this.haloBase || rgb != this.haloRgb) {
            this.haloBase = base;
            this.haloRgb = rgb;
            this.haloStyle = base.withColor(rgb);
         }

         return this.haloStyle;
      }

      WorldWords.Run run(int kind, int from, int to, Style style) {
         if (from == 0 && to == this.display.cps().length) {
            WorldWords.Run kept = this.runs[kind];
            if (kept == null || kept.style() != style) {
               this.runs[kind] = kept = new WorldWords.Run(this.display, from, to, style);
            }

            return kept;
         } else {
            return new WorldWords.Run(this.display, from, to, style);
         }
      }

      Card(LyricsRenderer.Display display, float[] at, Vec3 pos, float face, float nod, float lean, float size, long born) {
         this.display = display;
         this.at = at;
         this.pos = pos;
         this.face = face;
         this.nod = nod;
         this.lean = lean;
         this.size = size;
         this.born = born;
      }
   }

   private static record Run(LyricsRenderer.Display d, int from, int to, Style style) implements FormattedCharSequence {
      @Override
      public boolean accept(FormattedCharSink sink) {
         for (int v = this.from; v < this.to; v++) {
            if (!sink.accept(v, this.style, this.d.cps()[v])) {
               return false;
            }
         }

         return true;
      }
   }

   static final class Sentence {
      static final float WIDTH = 34.0F;
      float width = 34.0F;
      static final float GAP = 0.7F;
      static final float ROW_GAP = 0.4F;
      static final float YAW_PITCH = 50.0F;
      static final float VERSE_GAP = 0.6F;
      static final float LINE_LEAN = 0.3F;
      static final float CURVE_LEAN = 4.0F;
      final float distance;
      final float turn;
      final float slope;
      final float bend;
      final boolean rtl;
      float left;
      float top;
      float cursor;
      float home;
      float above = Float.NEGATIVE_INFINITY;
      float low = Float.NEGATIVE_INFINITY;
      float rest = Float.POSITIVE_INFINITY;
      float run;
      float runAt = Float.NaN;
      float[] runHalves = new float[0];
      float runGap;
      float runPitch;
      float runHigh;
      float runLow;
      int runLeft;
      boolean newRow;
      int rows;
      int pieces;
      boolean startedBuried;
      static final float START_UP = -70.0F;
      static final float START_DOWN = 40.0F;
      static final float ROW_LIMIT = 50.0F;
      static final float DOWN_LEAD = 15.0F;
      static final float START_DOWN_MAX = 65.0F;
      static final float LIMIT_LEAD = 5.0F;
      static final float ROW_CAP = 80.0F;
      static final float LOST_YAW = 22.0F;
      static final float LOST_PITCH = 30.0F;
      float clip;

      Sentence(float left, float top, float distance, float turn) {
         this(left, top, distance, turn, 0.0F, false);
      }

      Sentence(float left, float top, float distance, float turn, float slope) {
         this(left, top, distance, turn, slope, false);
      }

      Sentence(float left, float top, float distance, float turn, float slope, boolean rtl) {
         this(left, top, distance, turn, slope, rtl, 0.0F);
      }

      Sentence(float left, float top, float distance, float turn, float slope, boolean rtl, float bend) {
         this.bend = bend;
         this.rtl = rtl;
         this.slope = slope;
         this.left = left;
         this.top = top;
         this.home = top;
         this.cursor = left;
         this.distance = distance;
         this.turn = turn;
      }

      float[] place(float halfW, float halfH, float indent, float bob) {
         boolean first = this.run > 0.0F && Float.isNaN(this.runAt);
         float steepNow = (float)Math.tan((double)(this.slope * (float) (Math.PI / 180.0)));
         float alongNow = Mth.clamp((this.cursor - this.left) / this.width, 0.0F, 1.0F);
         boolean inRun = this.run > 0.0F && !first;
         float pitchNow = inRun ? this.runPitch : this.top + bob - (this.cursor - this.left) * steepNow - this.bend * 4.0F * alongNow * (1.0F - alongNow);
         float wy = yawHalf(halfW, pitchNow);
         if (this.rtl && !inRun) {
            for (int k = 0; k < 3; k++) {
               float x = 2.0F * this.left + this.width - (this.cursor + 0.7F * halfH + wy);
               float a = Mth.clamp((x - this.left) / this.width, 0.0F, 1.0F);
               pitchNow = this.top + bob - (x - this.left) * steepNow - this.bend * 4.0F * a * (1.0F - a);
               wy = yawHalf(halfW, pitchNow);
            }
         }

         if (first) {
            this.runPitch = pitchNow;

            for (int k = 0; k < 2; k++) {
               this.runPitch = this.widest(
                  this.cursor + 0.7F * halfH, this.cursor + 0.7F * halfH + this.runWidth(this.runPitch), this.top + bob, halfH, this.runPitch
               );
            }

            this.run = this.runWidth(this.runPitch);
         }

         float whole = first ? this.run / 2.0F : wy;
         float yaw = this.cursor + 0.7F * halfH + whole;
         boolean wrap = !inRun && (this.newRow || this.cursor > this.left && yaw + whole > this.left + this.width);
         if (wrap) {
            float pitchWrap = this.low + 0.4F + 2.0F * halfH + bob;
            wy = yawHalf(halfW, pitchWrap);
            if (first) {
               this.runPitch = this.widest(this.left, this.left + this.width, pitchWrap, halfH, pitchWrap);
               this.run = this.runWidth(this.runPitch);
            }

            whole = first ? this.run / 2.0F : wy;
            this.newRow = false;
            this.rows++;
            float centre = (this.cursor - this.left - Math.max(this.rest, 2.0F * whole)) / 2.0F;
            float room = this.width - 2.0F * whole;
            yaw = this.left + (room < 0.0F ? room / 2.0F : Math.min(Math.max(indent, centre), room)) + whole;
         }

         if (this.run <= 0.0F || first) {
            this.rest = this.rest - (yaw + whole - this.cursor);
            this.cursor = yaw + whole;
         }

         if (this.run > 0.0F) {
            if (first) {
               this.runAt = this.cursor;
            }

            yaw = this.runAt - wy;
            this.runAt = yaw - wy - (this.runHalves.length > 1 ? this.runGap / (float)(this.runHalves.length - 1) : 0.7F * halfH);
         }

         if (this.rtl) {
            yaw = 2.0F * this.left + this.width - yaw;
         }

         float along = Mth.clamp((yaw - this.left) / this.width, 0.0F, 1.0F);
         float steep = (float)Math.tan((double)(this.slope * (float) (Math.PI / 180.0)));
         float rise = (yaw - this.left) * steep + this.bend * 4.0F * along * (1.0F - along);
         float climb = steep + this.bend * 4.0F * (1.0F - 2.0F * along) / this.width;
         float lean = Mth.clamp(0.3F * (float)Math.toDegrees(Math.atan((double)climb)), -4.0F, 4.0F);
         float reach = halfH
            + halfW * Math.abs(climb - (float)Math.tan((double)(lean * (float) (Math.PI / 180.0))))
            + 4.0F * Math.abs(this.bend) * halfW * halfW / (this.width * this.width);
         if (wrap) {
            this.above = this.low;
            this.top = this.low + 0.4F + halfH + reach;
         }

         float middle = Math.max(this.top - halfH + bob, this.above + 0.4F + reach);
         if (first) {
            this.runHigh = Math.max(this.top - halfH - 0.7F, this.above + 0.4F + reach) - rise;
            this.runLow = Math.max(this.top - halfH + 0.7F, this.above + 0.4F + reach) - rise;
         }

         this.low = Math.max(this.low, middle + reach);
         this.pieces++;
         return new float[]{yaw, middle - rise, lean};
      }

      static float yawHalf(float halfW, float pitch) {
         float p = Math.min(Math.abs(pitch), 50.0F) * (float) (Math.PI / 180.0);
         return (float)Math.toDegrees(Math.atan(Math.tan((double)(halfW * (float) (Math.PI / 180.0))) / Math.cos((double)p)));
      }

      float[] mark() {
         return new float[]{
            this.top, this.cursor, this.above, this.low, this.rest, this.newRow ? 1.0F : 0.0F, (float)this.rows, (float)this.pieces, this.run, this.runAt
         };
      }

      void reverse(float[] halves, float gap) {
         this.runHalves = halves;
         this.runGap = gap;
         this.runLeft = halves.length;
         this.run = this.runWidth(0.0F);
         this.runAt = Float.NaN;
      }

      float roomMiddle() {
         float middle = this.cursor - this.run / 2.0F;
         return this.rtl ? 2.0F * this.left + this.width - middle : middle;
      }

      float widest(float from, float to, float foot, float halfH, float pitch) {
         float steep = (float)Math.tan((double)(this.slope * (float) (Math.PI / 180.0)));

         for (int k = 0; k <= 8; k++) {
            float x = Mth.lerp((float)k / 8.0F, from, to);
            float yaw = this.rtl ? 2.0F * this.left + this.width - x : x;
            float along = Mth.clamp((yaw - this.left) / this.width, 0.0F, 1.0F);
            float rise = (yaw - this.left) * steep + this.bend * 4.0F * along * (1.0F - along);
            float low = foot - rise;
            float high = foot - halfH - rise;
            if (Math.abs(low) > Math.abs(pitch)) {
               pitch = low;
            }

            if (Math.abs(high) > Math.abs(pitch)) {
               pitch = high;
            }
         }

         return pitch;
      }

      private float runWidth(float pitch) {
         float span = this.runGap;

         for (float h : this.runHalves) {
            span += 2.0F * yawHalf(h, pitch);
         }

         return span;
      }

      void forward() {
         this.run = 0.0F;
         this.runAt = Float.NaN;
      }

      void back(float[] mark) {
         this.top = mark[0];
         this.cursor = mark[1];
         this.above = mark[2];
         this.low = mark[3];
         this.rest = mark[4];
         this.newRow = mark[5] != 0.0F;
         this.rows = (int)mark[6];
         this.pieces = (int)mark[7];
         this.run = mark[8];
         this.runAt = mark[9];
      }

      WorldWords.Sentence under() {
         WorldWords.Sentence next = new WorldWords.Sentence(this.left, this.top, this.distance, this.turn, this.slope, this.rtl, this.bend);
         next.width = this.width;
         next.home = this.home;
         next.cursor = this.cursor;
         next.above = this.above;
         next.low = this.low + 0.6F;
         next.newRow = true;
         return next;
      }

      boolean lost(float yaw, float pitch) {
         return this.lost(yaw, pitch, 0.0F);
      }

      boolean lost(float yaw, float pitch, float aside) {
         float off = Mth.wrapDegrees(yaw - (this.left + this.width / 2.0F));
         return Math.abs(off) > this.width / 2.0F + 22.0F + aside || Math.abs(Mth.clamp(pitch, -70.0F, startDown(pitch + 12.0F)) - this.home) > 30.0F;
      }

      static float startDown(float view) {
         return Mth.clamp(view - 15.0F, 40.0F, 65.0F);
      }

      static float rowLimit(float view) {
         return Mth.clamp(view - 5.0F, 50.0F, 80.0F);
      }

      boolean full() {
         return this.full(50.0F);
      }

      boolean full(float low) {
         return this.top > Math.max(50.0F, low) || this.rows > 0 && this.top > low;
      }

      void swing(float turn, float tilt) {
         this.left += turn;
         this.cursor += turn;
         this.runAt += turn;
         float shown = WorldWords.shownPitch(this.top, this.clip, tilt);
         float moved = shown - this.top;
         this.clip = this.top + this.clip + tilt - shown;
         this.top += moved;
         this.runPitch += moved;
         this.above += moved;
         this.low += moved;
         this.home += moved;
      }
   }
}
