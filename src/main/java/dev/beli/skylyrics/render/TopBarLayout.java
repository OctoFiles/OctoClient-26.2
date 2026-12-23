package dev.beli.skylyrics.render;

import org.jspecify.annotations.Nullable;

final class TopBarLayout {
   static final float PILL_W = 270.0F;
   static final float PILL_H = 19.333334F;
   static final float MIN_PILL = 150.0F;
   static final float EDGE = 4.0F;
   static final float CLOCK_GAP = 11.0F;
   static final float STATS_GAP = 10.0F;
   static final float ART = 12.0F;
   static final float ART_INSET = 5.6666665F;
   static final float TEXT_GAP = 5.6666665F;
   static final float SPIN_TURNS = 0.15F;
   static final float SPIN_EASE = 2.5F;
   static final float SPIN_HOLE = 0.16F;
   static final float BAR_W = 2.0F;
   static final float BAR_GAP = 1.0F;
   static final int BARS = 4;
   static final float EQ_W = 11.0F;
   static final float EQ_INSET = 9.0F;
   static final float EQ_ROOM = 4.3333335F;
   static final float HL_PAD = 3.3333333F;
   static final float HL_CLEAR = 0.8F;
   static final float WORD_EXTRA = 0.6F;
   static final float BOTTOM_UP = 64.0F;
   static final float NO_HEALTH_DROP = 14.0F;
   static final float ACTION_UP = 72.0F;
   static final float ACTION_GAP = 3.0F;
   static final float HEALTH_GAP = 4.0F;
   static final float HEALTH_UP_MAX = 120.0F;
   static final float DEMO_DROP = 15.0F;
   static final float DEMO_TIMER_BOTTOM = 16.0F;
   static final float DODGE_GAP = 3.0F;
   static final int SIDEBAR_MAX = 15;
   static final float SUBTITLE_MIN_W = 60.0F;
   static final float PAUSE_TITLE_BOTTOM = 19.0F;
   static final float PAUSE_GAP = 3.0F;
   static final float CHAT_INPUT_TOP = 14.0F;
   static final float EFFECT_W = 25.0F;
   static final float MAX_STEP_S = 0.1F;
   static final long OFF_SCREEN_SLACK_NS = 50000000L;
   static final long MAX_LENGTH_MS = 86400000L;

   private TopBarLayout() {
   }

   static float bottomTop(int guiHeight) {
      return bottomTop(guiHeight, true);
   }

   static float bottomTop(int guiHeight, boolean healthRows) {
      return bottomTop(guiHeight, healthRows, 0.0F, false);
   }

   static float bottomTop(int guiHeight, boolean healthRows, float healthTopUp, boolean actionBar) {
      return Math.max(0.0F, (float)guiHeight - bottomUp(healthRows, healthTopUp, actionBar) - 19.333334F);
   }

   static float bottomUp(boolean healthRows, float healthTopUp, boolean actionBar) {
      float up = healthRows ? Math.max(64.0F, healthTopUp + 4.0F) : 50.0F;
      return actionBar ? Math.max(up, 75.0F) : up;
   }

   private static int spacingRows(float maxHealth, float absorption) {
      double rows = Math.ceil(((double)maxHealth + Math.ceil((double)absorption)) / 20.0);
      return rows >= 1000.0 ? 1000 : Math.max(1, (int)rows);
   }

   static int heartRows(float maxHealth, float absorption) {
      return Math.max(spacingRows(maxHealth, absorption), drawnRows(maxHealth, absorption));
   }

   private static int drawnRows(float maxHealth, float absorption) {
      double hearts = Math.ceil((double)maxHealth / 2.0) + Math.ceil(Math.ceil((double)absorption) / 2.0);
      double rows = Math.ceil(hearts / 10.0);
      return rows >= 1000.0 ? 1000 : Math.max(1, (int)rows);
   }

   static int rowSpacing(int rows) {
      return Math.max(10 - (rows - 2), 3);
   }

   static float healthTopUp(float maxHealth, float absorption, int armour) {
      int spaced = spacingRows(maxHealth, absorption);
      int space = rowSpacing(spaced);
      float hearts = 39.0F + (float)(drawnRows(maxHealth, absorption) - 1) * (float)space;
      float up = armour > 0 ? Math.max(hearts, 39.0F + (float)(spaced - 1) * (float)space + 10.0F) : hearts;
      return Math.min(up, 120.0F);
   }

   static float[] barBox(float guiWidth, float size, float pill, float clockW, boolean clock, float statsW, boolean stats, float top) {
      float mid = guiWidth / 2.0F;
      float left = mid - pill / 2.0F - (clock ? 11.0F + clockW : 0.0F);
      float right = mid + pill / 2.0F + (stats ? 10.0F + statsW : 0.0F);
      float bottom = top + 19.333334F;
      return new float[]{mid + (left - mid) * size, bottom - 19.333334F * size, mid + (right - mid) * size, bottom};
   }

   static float[] topBarBox(float guiWidth, float size, float pill, float clockW, boolean clock, float statsW, boolean stats, float top) {
      float[] b = barBox(guiWidth, size, pill, clockW, clock, statsW, stats, top);
      return new float[]{b[0], top, b[2], top + 19.333334F * size};
   }

   static float pivotY(boolean atBottom, float top) {
      return atBottom ? top + 19.333334F : top;
   }

   static int[] scaledClip(float left, float top, float right, float bottom, float size, float guiWidth, float pivotY) {
      float dx = (1.0F - size) * guiWidth / 2.0F;
      float dy = (1.0F - size) * pivotY;
      float x1 = dx + size * left;
      float y1 = dy + size * top;
      float x2 = dx + size * right;
      float y2 = dy + size * bottom;
      int l = (int)Math.floor((double)x1);
      int t = (int)Math.floor((double)y1);
      return new int[]{l, t, l + (int)Math.floor((double)(x2 - x1)), t + (int)Math.floor((double)(y2 - y1))};
   }

   static float effectsClear(float guiWidth, float barRight, int good, int bad, int goodRow, int badRow) {
      float clear = 0.0F;
      if (good > 0 && barRight > guiWidth - 25.0F * (float)good - 4.0F) {
         clear = (float)(goodRow + 2);
      }

      if (bad > 0 && barRight > guiWidth - 25.0F * (float)bad - 4.0F) {
         clear = (float)(badRow + 2);
      }

      return clear;
   }

   static float demoTimerLeft(float guiWidth, float timerW) {
      return guiWidth - timerW - 10.0F;
   }

   static float demoClear(boolean demo, float guiWidth, float timerW, float rightEdge) {
      return demo && rightEdge > demoTimerLeft(guiWidth, timerW) ? 16.0F : 0.0F;
   }

   static float pauseClear(boolean menuLessPause) {
      return menuLessPause ? 22.0F : 0.0F;
   }

   static int effectRow(int row, boolean demo) {
      return demo ? row + 15 : row;
   }

   static int sidebarWidth(int titleW, int colonW, int[] nameW, int[] scoreW) {
      int w = titleW;

      for (int i = 0; i < nameW.length; i++) {
         w = Math.max(w, nameW[i] + (scoreW[i] > 0 ? colonW + scoreW[i] : 0));
      }

      return w;
   }

   static float[] sidebarBox(int guiWidth, int guiHeight, int entries, int widest) {
      int m = Math.min(15, Math.max(0, entries));
      int bottom = guiHeight / 2 + m * 9 / 3;
      return new float[]{(float)(guiWidth - widest - 5), (float)(bottom - m * 9 - 10), (float)(guiWidth - 1), (float)bottom};
   }

   static float[] subtitleBox(int guiWidth, int guiHeight, int count, int widest, int margin) {
      if (count <= 0) {
         return null;
      } else {
         int half = (widest + margin) / 2;
         return new float[]{(float)(guiWidth - 2 * half - 3), (float)(guiHeight - 40 - 10 * (count - 1)), (float)(guiWidth - 1), (float)(guiHeight - 30)};
      }
   }

   static float[] subtitleBoxGuess(int guiWidth, int guiHeight) {
      return subtitleBox(guiWidth, guiHeight, 1, 0, 60);
   }

   static float aboveChatInput(boolean chatOpen, float y, float h, int guiHeight) {
      return chatOpen ? Math.min(y, (float)guiHeight - 14.0F - 2.0F - h) : y;
   }

   static float chatBoxH(int lines, int linesPerPage, int lineH, double scale) {
      return (float)(Math.max(0, Math.min(lines, linesPerPage)) * lineH) * (float)scale;
   }

   static boolean chatBoxCovers(boolean chatOpen, boolean chatHidden, int guiHeight, float chatW, float chatH, float x, float y, float w, float h) {
      return chatOpen && !chatHidden && chatH > 0.0F && chatCovers(guiHeight, chatW, chatH, x, y, w, h);
   }

   static boolean overlaps(float[] box, float x, float y, float w, float h) {
      return box != null && x < box[2] && x + w > box[0] && y < box[3] && y + h > box[1];
   }

   static float dodgeY(float x, float y, float w, float h, float minTop, float maxBottom, float[]... boxes) {
      float cur = y;

      for (int pass = 0; pass <= boxes.length; pass++) {
         boolean moved = false;

         for (float[] box : boxes) {
            if (overlaps(box, x, cur, w, h)) {
               float up = box[1] - 3.0F - h;
               float down = box[3] + 3.0F;
               boolean upOk = up >= minTop;
               boolean downOk = down + h <= maxBottom;
               if (!upOk && !downOk) {
                  return Float.NaN;
               }

               cur = !upOk || downOk && !(cur - up <= down - cur) ? down : up;
               moved = true;
            }
         }

         if (!moved) {
            return cur;
         }
      }

      return Float.NaN;
   }

   static boolean chatCovers(int guiHeight, float chatW, float chatH, float x, float y, float w, float h) {
      float[] box = new float[]{0.0F, (float)(guiHeight - 40) - chatH, chatW + 12.0F, (float)(guiHeight - 40)};
      return overlaps(box, x, y, w, h);
   }

   static float barRight(float guiWidth, float size, float pill, float statsW, boolean stats) {
      float mid = guiWidth / 2.0F;
      return mid + (pill / 2.0F + (stats ? 10.0F + statsW : 0.0F)) * size;
   }

   static TopBarLayout.Fit fit(float guiWidth, float size, float clockW, float statsW) {
      return fit(guiWidth / size, clockW, statsW);
   }

   static TopBarLayout.Fit fit(float guiWidth, float clockW, float statsW) {
      boolean clock = clockW > 0.0F;
      boolean stats = statsW > 0.0F;
      float pill = pill(guiWidth, clock ? clockW : 0.0F, stats ? statsW : 0.0F);
      if (pill < 150.0F && stats) {
         stats = false;
         pill = pill(guiWidth, clock ? clockW : 0.0F, 0.0F);
      }

      if (pill < 150.0F && clock) {
         clock = false;
         pill = pill(guiWidth, 0.0F, 0.0F);
      }

      return new TopBarLayout.Fit(Math.max(pill, Math.min(270.0F, 23.333332F)), clock, stats);
   }

   private static float pill(float guiWidth, float clockW, float statsW) {
      float left = clockW > 0.0F ? clockW + 11.0F : 0.0F;
      float right = statsW > 0.0F ? 10.0F + statsW : 0.0F;
      return Math.min(270.0F, guiWidth - 2.0F * (Math.max(left, right) + 4.0F));
   }

   static float highlightPad(float wordGap) {
      return Math.clamp(wordGap - 0.8F, 1.0F, 3.3333333F);
   }

   static float chrome() {
      return 51.0F;
   }

   static float pillFor(float textW, float widest) {
      return Math.min(widest, chrome() + Math.max(0.0F, textW));
   }

   static float textRoom(float pill) {
      return pill - chrome() + 3.3333333F;
   }

   static int textClipLeft(float x) {
      return (int)Math.floor((double)(x + 5.6666665F + 12.0F + 5.6666665F - 3.3333333F));
   }

   static int textClipRight(float x, float pill) {
      return (int)Math.ceil((double)(x + 5.6666665F + 12.0F + 5.6666665F + textRoom(pill)));
   }

   static int textClipRight(float x, float pill, int left, float size, float guiWidth) {
      float end = x + 5.6666665F + 12.0F + 5.6666665F + textRoom(pill);
      int right = textClipRight(x, pill);
      float dx = (1.0F - size) * guiWidth / 2.0F;
      float x1 = size * (float)left + dx;
      float want = size * end + dx;

      for (int i = 0; i < 4 && Math.floor((double)x1) + Math.floor((double)(size * (float)right + dx - x1)) < (double)want; i++) {
         right++;
      }

      return right;
   }

   static float lineShift(float total, float curLeft, float curRight, float room, float pad) {
      float most = Math.max(0.0F, Math.min(total + pad - room, curLeft));
      return Math.clamp(curRight + pad - room, 0.0F, most);
   }

   static int signalBars(int latencyMs) {
      if (latencyMs < 0) {
         return 0;
      } else if (latencyMs < 150) {
         return 4;
      } else if (latencyMs < 300) {
         return 3;
      } else {
         return latencyMs < 600 ? 2 : 1;
      }
   }

   static float spinSpeed(float speed, boolean turning, float dt) {
      float target = turning ? 1.0F : 0.0F;
      return speed + (target - speed) * Math.min(1.0F, dt * 2.5F);
   }

   static float spinStep(float spin, float speed, float turnsPerSecond, float dt, float motion) {
      return (spin + speed * turnsPerSecond * (float) (Math.PI * 2) * dt * motion) % (float) (Math.PI * 2);
   }

   static <T> T keptWhileFading(boolean showing, @Nullable T shown, T now) {
      return !showing && shown != null ? shown : now;
   }

   static float frameStep(long gapNs) {
      return Math.min(0.1F, (float)gapNs / 1.0E9F);
   }

   static float fade(float alpha, boolean want, long gapNs, long gameFrameNs) {
      if (!want && gapNs > gameFrameNs + 50000000L) {
         return 0.0F;
      } else {
         float dt = frameStep(gapNs);
         return want ? Math.min(1.0F, alpha + dt * 4.0F) : Math.max(0.0F, alpha - dt * 3.0F);
      }
   }

   static float progress(long positionMs, long lengthMs) {
      return lengthMs > 0L && lengthMs <= 86400000L ? Math.clamp((float)positionMs / (float)lengthMs, 0.0F, 1.0F) : -1.0F;
   }

   static record Fit(float pill, boolean clock, boolean stats) {
   }
}
