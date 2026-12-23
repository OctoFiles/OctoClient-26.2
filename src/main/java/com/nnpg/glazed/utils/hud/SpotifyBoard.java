package com.nnpg.glazed.utils.hud;

import java.util.Random;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.settings.Setting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class SpotifyBoard {
   private static final int PAD = 8;
   private static final int ART = 44;
   private static final int EQ_HEIGHT = 22;
   private static final int RADIUS = 10;
   private static final int EQ_MAX = 128;
   private static final int BACKGROUND = -267777522;
   private static final int BORDER = 452984831;
   private static final int ART_PLACEHOLDER = 856953876;
   private static final int GREEN = -14756000;
   private static final int TITLE = -723206;
   private static final int ARTIST = -7629401;
   private static final int TIME = -8484709;
   private static final int TRACK = 553648127;
   private final float[] barHeights = new float[128];
   private final float[] barPhase = new float[128];
   private final float[] barJitter = new float[128];
   private final Random random = new Random();
   private boolean dragging;
   private double grabX;
   private double grabY;
   private float scrollX;
   private long scrollNanos;
   private String lastTitle = "";

   public SpotifyBoard() {
      for (int i = 0; i < 128; i++) {
         this.barHeights[i] = 2.0F;
         this.barPhase[i] = this.random.nextFloat() * (float) (Math.PI * 2);
         this.barJitter[i] = 0.7F + this.random.nextFloat() * 0.6F;
      }
   }

   public void reset() {
      this.dragging = false;
      this.scrollX = 0.0F;
      this.lastTitle = "";
   }

   public static int height() {
      return 107;
   }

   public void drag(Setting<Integer> hudX, Setting<Integer> hudY, Setting<Integer> width, Setting<Integer> size) {
      if (MeteorClient.mc.getWindow() != null && MeteorClient.mc.gui.screen() instanceof ChatScreen) {
         float scale = (float)size.get().intValue() / 100.0F;
         int screenWidth = MeteorClient.mc.getWindow().getGuiScaledWidth();
         int screenHeight = MeteorClient.mc.getWindow().getGuiScaledHeight();
         int panelWidth = px(width.get(), scale);
         int panelHeight = px(height(), scale);
         int x = resolveX(hudX, screenWidth, panelWidth);
         int y = resolveY(hudY, screenHeight, panelHeight);
         double mouseX = MeteorClient.mc.mouseHandler.xpos() * (double)screenWidth / (double)MeteorClient.mc.getWindow().getScreenWidth();
         double mouseY = MeteorClient.mc.mouseHandler.ypos() * (double)screenHeight / (double)MeteorClient.mc.getWindow().getScreenHeight();
         boolean down = GLFW.glfwGetMouseButton(MeteorClient.mc.getWindow().handle(), 0) == 1;
         if (!down) {
            this.dragging = false;
         } else {
            if (!this.dragging) {
               boolean inside = mouseX >= (double)x && mouseX <= (double)(x + panelWidth) && mouseY >= (double)y && mouseY <= (double)(y + panelHeight);
               if (!inside) {
                  return;
               }

               this.dragging = true;
               this.grabX = mouseX - (double)x;
               this.grabY = mouseY - (double)y;
            }

            hudX.set(Math.max(0, Math.min(screenWidth - panelWidth, (int)(mouseX - this.grabX))));
            hudY.set(Math.max(0, Math.min(screenHeight - panelHeight, (int)(mouseY - this.grabY))));
         }
      } else {
         this.dragging = false;
      }
   }

   public void render(
      GuiGraphicsExtractor context,
      SpotifyBoard.Track track,
      Identifier art,
      Setting<Integer> hudX,
      Setting<Integer> hudY,
      Setting<Integer> widthSetting,
      Setting<Integer> size,
      boolean showArt,
      boolean showProgress,
      boolean showEqualizer,
      double sensitivity
   ) {
      if (MeteorClient.mc.getWindow() != null) {
         float scale = (float)size.get().intValue() / 100.0F;
         int width = px(widthSetting.get(), scale);
         int height = px(height(), scale);
         int x = resolveX(hudX, MeteorClient.mc.getWindow().getGuiScaledWidth(), width);
         int y = resolveY(hudY, MeteorClient.mc.getWindow().getGuiScaledHeight(), height);
         int pad = px(8, scale);
         int artSize = px(44, scale);
         int radius = Math.max(3, px(10, scale));
         RoundRect.draw(context, x, y, width, height, radius, -267777522);
         RoundRect.stroke(context, x, y, width, height, radius, 452984831);
         int artX = x + pad;
         int artY = y + pad;
         RoundRect.draw(context, artX, artY, artSize, artSize, Math.max(2, px(6, scale)), 856953876);
         if (showArt && art != null) {
            context.blit(RenderPipelines.GUI_TEXTURED, art, artX, artY, 0.0F, 0.0F, artSize, artSize, artSize, artSize);
         }

         int infoX = artX + artSize + px(10, scale);
         int infoWidth = Math.max(1, x + width - pad - infoX);
         this.text(context, "NOW PLAYING", infoX, artY + px(1, scale), -14756000, scale * 0.85F);
         String title = track.title();
         String artist = track.artist();
         if (!title.equals(this.lastTitle)) {
            this.lastTitle = title;
            this.scrollX = 0.0F;
         }

         this.drawTitle(context, title, infoX, artY + px(17, scale), infoWidth, scale);
         if (!artist.isEmpty()) {
            this.text(context, this.clip(artist, infoWidth, scale * 0.9F), infoX, artY + px(30, scale), -7629401, scale * 0.9F);
         }

         int eqTop = y + pad + artSize + px(8, scale);
         int eqHeight = px(22, scale);
         int eqBottom = eqTop + eqHeight;
         int innerWidth = width - pad * 2;
         if (showEqualizer) {
            this.drawEqualizer(context, x + pad, eqBottom, innerWidth, eqHeight, track, sensitivity, scale);
         }

         if (showProgress) {
            this.drawProgress(context, x, eqBottom + px(9, scale), width, pad, track, scale);
         }
      }
   }

   private void drawTitle(GuiGraphicsExtractor context, String title, int x, int y, int maxWidth, float scale) {
      if (!title.isEmpty()) {
         int titleWidth = (int)((float)MeteorClient.mc.font.width(title) * scale);
         if (titleWidth <= maxWidth) {
            this.scrollX = 0.0F;
            this.text(context, title, x, y, -723206, scale);
         } else {
            long now = System.nanoTime();
            float delta = this.scrollNanos == 0L ? 0.0F : Math.min(0.1F, (float)(now - this.scrollNanos) / 1.0E9F);
            this.scrollNanos = now;
            this.scrollX += 28.0F * delta * scale;
            if (this.scrollX > (float)(titleWidth + px(24, scale))) {
               this.scrollX = 0.0F;
            }

            context.enableScissor(x, y - px(2, scale), x + maxWidth, y + px(12, scale));
            this.text(context, title, x - (int)this.scrollX, y, -723206, scale);
            this.text(context, title, x - (int)this.scrollX + titleWidth + px(24, scale), y, -723206, scale);
            context.disableScissor();
         }
      }
   }

   private void drawEqualizer(
      GuiGraphicsExtractor context, int x, int bottom, int innerWidth, int maxHeight, SpotifyBoard.Track track, double sensitivity, float scale
   ) {
      int gap = Math.max(1, px(2, scale));
      int barWidth = Math.max(1, px(3, scale));
      int unit = barWidth + gap;
      int count = Math.max(1, Math.min(128, innerWidth / unit));
      int used = count * unit - gap;
      int startX = x + (innerWidth - used) / 2;
      this.tick(track.playing(), count, track.musicMs(), maxHeight, sensitivity);

      for (int i = 0; i < count; i++) {
         int barHeight = Math.max(1, Math.min(maxHeight, (int)this.barHeights[i]));
         context.fill(startX + i * unit, bottom - barHeight, startX + i * unit + barWidth, bottom, -14756000);
      }
   }

   private void drawProgress(GuiGraphicsExtractor context, int x, int rowY, int width, int pad, SpotifyBoard.Track track, float scale) {
      String elapsed = format(track.positionSeconds());
      String total = track.durationSeconds() > 0 ? format(track.durationSeconds()) : "0:00";
      int elapsedWidth = (int)((float)MeteorClient.mc.font.width(elapsed) * scale * 0.85F);
      int totalWidth = (int)((float)MeteorClient.mc.font.width(total) * scale * 0.85F);
      this.text(context, elapsed, x + pad, rowY, -8484709, scale * 0.85F);
      this.text(context, total, x + width - pad - totalWidth, rowY, -8484709, scale * 0.85F);
      int trackX = x + pad + elapsedWidth + px(8, scale);
      int trackEnd = x + width - pad - totalWidth - px(8, scale);
      int trackWidth = trackEnd - trackX;
      int barY = rowY - px(2, scale);
      int barHeight = Math.max(1, px(3, scale));
      if (trackWidth > px(10, scale)) {
         RoundRect.draw(context, trackX, barY, trackWidth, barHeight, barHeight / 2, 553648127);
         if (track.durationSeconds() > 0) {
            float percent = Math.min(1.0F, (float)track.positionSeconds() / (float)track.durationSeconds());
            int filled = Math.max(barHeight, (int)((float)trackWidth * percent));
            RoundRect.draw(context, trackX, barY, filled, barHeight, barHeight / 2, -14756000);
         }
      }
   }

   private void tick(boolean playing, int count, long musicMs, int maxPixels, double sensitivity) {
      if (!playing) {
         for (int i = 0; i < count; i++) {
            this.barHeights[i] = this.barHeights[i] + (2.0F - this.barHeights[i]) * 0.2F;
         }
      } else {
         double beatMs = 480.0;
         double halfMs = beatMs / 2.0;
         double beatPhase = (double)(musicMs % (long)beatMs) / beatMs;
         double halfPhase = (double)(musicMs % (long)halfMs) / halfMs;
         float kick = (float)Math.exp(-3.4 * beatPhase);
         float hat = (float)(Math.exp(-6.0 * halfPhase) * 0.55);
         float seconds = (float)musicMs / 1000.0F;
         int denominator = Math.max(1, count - 1);

         for (int i = 0; i < count; i++) {
            float centre = 1.0F - Math.abs((float)i / (float)denominator * 2.0F - 1.0F);
            float frequency = (6.0F + (1.0F - centre) * 16.0F) * this.barJitter[i];
            float oscillation = (float)(Math.sin((double)(seconds * frequency + this.barPhase[i])) * 0.5 + 0.5);
            float energy = centre * kick + (1.0F - centre) * hat + oscillation * (0.3F + 0.45F * (1.0F - centre));
            float target = 2.0F + Math.min(1.4F, energy) * (float)sensitivity * (float)(maxPixels - 2);
            this.barHeights[i] = this.barHeights[i] + (target - this.barHeights[i]) * 0.35F;
         }
      }
   }

   private String clip(String value, int maxWidth, float scale) {
      if ((float)MeteorClient.mc.font.width(value) * scale <= (float)maxWidth) {
         return value;
      } else {
         String out = value;

         while (!out.isEmpty() && (float)MeteorClient.mc.font.width(out + "...") * scale > (float)maxWidth) {
            out = out.substring(0, out.length() - 1);
         }

         return out + "...";
      }
   }

   private void text(GuiGraphicsExtractor context, String value, int x, int y, int argb, float scale) {
      if (value != null && !value.isEmpty()) {
         if (scale == 1.0F) {
            context.text(MeteorClient.mc.font, value, x, y, argb, true);
         } else {
            context.pose().pushMatrix();
            context.pose().translate((float)x, (float)y);
            context.pose().scale(scale, scale);
            context.text(MeteorClient.mc.font, value, 0, 0, argb, true);
            context.pose().popMatrix();
         }
      }
   }

   private static String format(int seconds) {
      if (seconds < 0) {
         seconds = 0;
      }

      return String.format("%d:%02d", seconds / 60, seconds % 60);
   }

   private static int px(int value, float scale) {
      return Math.max(1, Math.round((float)value * scale));
   }

   private static int resolveX(Setting<Integer> hudX, int screenWidth, int panelWidth) {
      int value = hudX.get();
      return value < 0 ? Math.max(0, screenWidth - panelWidth - 4) : Math.max(0, Math.min(screenWidth - panelWidth, value));
   }

   private static int resolveY(Setting<Integer> hudY, int screenHeight, int panelHeight) {
      int value = hudY.get();
      return value < 0 ? 4 : Math.max(0, Math.min(screenHeight - panelHeight, value));
   }

   public static record Track(String title, String artist, int positionSeconds, int durationSeconds, boolean playing, long musicMs) {
      public static SpotifyBoard.Track idle() {
         return new SpotifyBoard.Track("Not Playing", "Open Spotify", 0, 0, false, 0L);
      }
   }
}
