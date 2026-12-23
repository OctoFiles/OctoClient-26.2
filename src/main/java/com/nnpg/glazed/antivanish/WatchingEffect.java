package com.nnpg.glazed.antivanish;

import com.nnpg.glazed.modules.main.AdminHud;
import java.util.UUID;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

public final class WatchingEffect {
   private static final WatchingEffect INSTANCE = new WatchingEffect();
   private static final float FLASH_SECONDS = 1.0F;
   private static final float FLASH_RAMP = 0.15F;
   private static final float FLASH_PEAK = 0.55F;
   private static final float POP_SECONDS = 0.28F;
   private static final float HOLD_UNTIL = 4.0F;
   private static final float END_SECONDS = 4.5F;
   private static final int BEAT_TICKS = 24;
   private static final int GONE_TICKS = 60;
   private static final float PULSE_BASE = 0.05F;
   private static final float PULSE_THUMP = 0.13F;
   private static final int FACE = 40;
   private static final int GAP = 12;
   private static final int PAD = 12;
   private static final float TEXT_SCALE = 1.5F;
   private UUID watcher;
   private String watcherName = "";
   private String title = "";
   private FaceSkins.Skin skin;
   private long startNanos;
   private boolean active;
   private boolean looping;
   private int beatTicks;
   private int absentTicks;
   private long lastBeatNanos;
   private long lastFrameNanos;
   private float level;
   private long scheduledAtNanos;
   private UUID scheduledId;
   private String scheduledName;
   private Runnable scheduledAction;
   private boolean scheduled;

   private WatchingEffect() {
   }

   public static WatchingEffect get() {
      return INSTANCE;
   }

   public void schedule(UUID id, String name, double seconds, Runnable action) {
      if (name != null && !name.isBlank()) {
         FaceSkins.preload(name);
         this.scheduledId = id;
         this.scheduledName = name.trim();
         this.scheduledAction = action;
         this.scheduledAtNanos = System.nanoTime() + (long)(Math.max(0.0, seconds) * 1.0E9);
         this.scheduled = true;
      }
   }

   public void play(UUID id, String name, int others) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && name != null && !name.isBlank()) {
         this.watcher = id;
         this.watcherName = name;
         this.title = others > 0 ? name + " +" + others : name;
         this.skin = FaceSkins.get(id, name);
         this.startNanos = System.nanoTime();
         this.lastBeatNanos = this.startNanos;
         this.lastFrameNanos = this.startNanos;
         this.beatTicks = 0;
         this.absentTicks = 0;
         this.level = 0.0F;
         this.looping = true;
         this.active = true;
      }
   }

   public void cancel() {
      this.scheduled = false;
      this.scheduledAction = null;
      this.active = false;
      this.looping = false;
   }

   public boolean isBusy() {
      return this.active || this.scheduled;
   }

   public long remainingScheduledMs() {
      return this.scheduled ? Math.max(0L, (this.scheduledAtNanos - System.nanoTime()) / 1000000L) : 0L;
   }

   @EventHandler
   private void onTick(TickEvent.Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.player != null) {
         if (this.scheduled && System.nanoTime() >= this.scheduledAtNanos) {
            this.scheduled = false;
            Runnable action = this.scheduledAction;
            this.scheduledAction = null;
            this.play(this.scheduledId, this.scheduledName, 0);
            if (action != null) {
               action.run();
            }
         }

         if (this.active) {
            if (this.looping) {
               if (this.present()) {
                  this.absentTicks = 0;
               } else if (++this.absentTicks > 60) {
                  this.looping = false;
               }

               if (this.looping && ++this.beatTicks >= 24) {
                  this.beatTicks = 0;
                  this.lastBeatNanos = System.nanoTime();
                  beat(mc);
               }
            }

            if (!this.looping && this.level <= 0.01F && this.elapsed() >= 4.5F) {
               this.active = false;
            }
         }
      } else {
         this.scheduled = false;
         this.scheduledAction = null;
         this.active = false;
         this.looping = false;
      }
   }

   private boolean present() {
      return AdminHud.isPresent(this.watcher, this.watcherName) || AntiVanish.isWatching(this.watcherName);
   }

   private static void beat(Minecraft mc) {
      if (mc.getSoundManager() != null) {
         mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WARDEN_HEARTBEAT, 0.85F, 0.9F));
      }
   }

   @EventHandler
   private void onRender2D(Render2DEvent event) {
      Minecraft mc = Minecraft.getInstance();
      if (this.active && mc.level != null) {
         float seconds = this.elapsed();
         long now = System.nanoTime();
         float dt = Math.min(0.1F, (float)(now - this.lastFrameNanos) / 1.0E9F);
         this.lastFrameNanos = now;
         this.level = this.looping ? Math.min(1.0F, this.level + dt * 3.0F) : Math.max(0.0F, this.level - dt * 2.0F);
         if (this.skin == null || this.skin.pending()) {
            this.skin = FaceSkins.get(this.watcher, this.watcherName);
         }

         GuiGraphicsExtractor g = event.graphics;
         int w = g.guiWidth();
         int h = g.guiHeight();
         if (seconds < 1.0F) {
            this.drawFlash(g, w, h, seconds);
         } else if (this.level > 0.0F) {
            this.drawPulse(g, w, h, now);
         }

         if (seconds >= 1.0F && seconds < 4.5F) {
            this.drawCard(g, mc, w, h, seconds - 1.0F);
         }
      }
   }

   private void drawFlash(GuiGraphicsExtractor g, int w, int h, float seconds) {
      float level = seconds < 0.15F ? seconds / 0.15F : 1.0F - (seconds - 0.15F) / 0.85F;
      int alpha = Math.round(clamp(level) * 0.55F * 255.0F);
      g.fill(0, 0, w, h, alpha << 24 | 13107200);
   }

   private void drawPulse(GuiGraphicsExtractor g, int w, int h, long now) {
      float phase = (float)(now - this.lastBeatNanos) / 1.2E9F;
      float thump = Math.max(0.0F, 1.0F - phase * 2.5F);
      float alpha = (0.05F + 0.13F * thump * thump) * this.level;
      g.fill(0, 0, w, h, Math.round(clamp(alpha) * 255.0F) << 24 | 13107200);
   }

   private void drawCard(GuiGraphicsExtractor g, Minecraft mc, int w, int h, float seconds) {
      float fadeOut = 3.5F - seconds < 0.5F ? (3.5F - seconds) / 0.5F : 1.0F;
      float alpha = clamp(Math.min(fadeOut, seconds / 0.08F));
      float pop = seconds < 0.28F ? easeOutBack(seconds / 0.28F) : 1.0F;
      String text = this.title + " staff is watching you";
      int textW = Math.round((float)mc.font.width(text) * 1.5F);
      int textH = Math.round(9.0F * 1.5F);
      int cardW = 64 + textW + 12;
      int cardH = 64;
      float cx = (float)w / 2.0F;
      float cy = (float)h * 0.22F + (float)cardH / 2.0F;
      g.pose().pushMatrix();
      g.pose().translate(cx, cy);
      g.pose().scale(pop, pop);
      g.pose().translate((float)(-cardW) / 2.0F, (float)(-cardH) / 2.0F);
      int bg = Math.round(alpha * 215.0F) << 24;
      SmoothRoundRect.draw(g, 0, 0, cardW, cardH, 12, bg | 1705221);
      this.drawFace(g, 12, 12, alpha);
      int textY = 12 + (40 - textH) / 2;
      g.pose().pushMatrix();
      g.pose().translate(64.0F, (float)textY);
      g.pose().scale(1.5F, 1.5F);
      g.text(mc.font, text, 0, 0, Math.round(alpha * 255.0F) << 24 | 16733525, true);
      g.pose().popMatrix();
      g.pose().popMatrix();
   }

   private void drawFace(GuiGraphicsExtractor g, int x, int y, float alpha) {
      int color = Math.round(alpha * 255.0F) << 24 | 16777215;
      if (this.skin != null && this.skin.texture() != null) {
         g.blit(RenderPipelines.GUI_TEXTURED, this.skin.texture(), x, y, 8.0F, 8.0F, 40, 40, 8, 8, this.skin.width(), this.skin.height(), color);
         g.blit(RenderPipelines.GUI_TEXTURED, this.skin.texture(), x, y, 40.0F, 8.0F, 40, 40, 8, 8, this.skin.width(), this.skin.height(), color);
      } else {
         g.fill(x, y, x + 40, y + 40, Math.round(alpha * 255.0F) << 24 | 5592405);
      }
   }

   private float elapsed() {
      return (float)(System.nanoTime() - this.startNanos) / 1.0E9F;
   }

   private static float clamp(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   private static float easeOutBack(float t) {
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      float u = t - 1.0F;
      return 1.0F + c3 * u * u * u + c1 * u * u;
   }
}
