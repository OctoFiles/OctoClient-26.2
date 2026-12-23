package dev.octoclient.module.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

public final class HudDrawContext {
   /** Dark halo behind HUD text so it stays readable on bright ground. */
   private static final int OUTLINE = 0xB4000000;
   public GuiGraphicsExtractor gfx;
   public Minecraft mc;
   public float tickDelta;
   public int screenWidth;
   public int screenHeight;

   public HudDrawContext() {
   }

   public HudDrawContext(GuiGraphicsExtractor gfx, Minecraft mc, float tickDelta, int screenWidth, int screenHeight) {
      this.set(gfx, mc, tickDelta, screenWidth, screenHeight);
   }

   public HudDrawContext set(GuiGraphicsExtractor gfx, Minecraft mc, float tickDelta, int screenWidth, int screenHeight) {
      this.gfx = gfx;
      this.mc = mc;
      this.tickDelta = tickDelta;
      this.screenWidth = screenWidth;
      this.screenHeight = screenHeight;
      return this;
   }

   public Font font() {
      return this.mc.font;
   }

   public LocalPlayer player() {
      return this.mc.player;
   }

   public int drawText(String text, float x, float y, int argb) {
      return this.drawText(text, x, y, argb, true);
   }

   public int drawText(String text, float x, float y, int argb, boolean shadow) {
      if ((argb >>> 24) > 20) {
         Component outline = Component.literal(text);
         int ix = (int)x;
         int iy = (int)y;
         this.gfx.text(this.font(), outline, ix - 1, iy, OUTLINE, false);
         this.gfx.text(this.font(), outline, ix + 1, iy, OUTLINE, false);
         this.gfx.text(this.font(), outline, ix, iy - 1, OUTLINE, false);
         this.gfx.text(this.font(), outline, ix, iy + 1, OUTLINE, false);
      }

      this.gfx.text(this.font(), Component.literal(text), (int)x, (int)y, argb, shadow);
      return this.font().width(text);
   }

   public void drawTextScaled(String text, float x, float y, int argb, float scale, boolean shadow) {
      if (!(scale <= 0.01F)) {
         Matrix3x2fStack pose = this.gfx.pose();
         pose.pushMatrix();
         pose.translate(x, y);
         pose.scale(scale, scale);
         if ((argb >>> 24) > 20) {
            Component outline = Component.literal(text);
            this.gfx.text(this.font(), outline, 1, 0, OUTLINE, false);
            this.gfx.text(this.font(), outline, -1, 0, OUTLINE, false);
            this.gfx.text(this.font(), outline, 0, 1, OUTLINE, false);
            this.gfx.text(this.font(), outline, 0, -1, OUTLINE, false);
         }

         this.gfx.text(this.font(), Component.literal(text), 0, 0, argb, shadow);
         pose.popMatrix();
      }
   }

   public void drawText(Component text, float x, float y, int argb, boolean shadow) {
      this.gfx.text(this.font(), text, (int)x, (int)y, argb, shadow);
   }

   public int textWidth(String text) {
      return this.font().width(text);
   }

   public int textHeight() {
      return 9;
   }

   public void fill(float x1, float y1, float x2, float y2, int argb) {
      this.gfx.fill((int)x1, (int)y1, (int)x2, (int)y2, argb);
   }

   public void outline(float x1, float y1, float x2, float y2, int argb) {
      this.gfx.outline((int)x1, (int)y1, (int)(x2 - x1), (int)(y2 - y1), argb);
   }

   public void fillGradient(float x1, float y1, float x2, float y2, int fromArgb, int toArgb) {
      this.gfx.fillGradient((int)x1, (int)y1, (int)x2, (int)y2, fromArgb, toArgb);
   }

   public void enableScissor(float x1, float y1, float x2, float y2) {
      this.gfx.enableScissor((int)x1, (int)y1, (int)x2, (int)y2);
   }

   public void disableScissor() {
      this.gfx.disableScissor();
   }

   public void drawItem(ItemStack stack, float x, float y) {
      if (!stack.isEmpty()) {
         this.gfx.item(stack, (int)x, (int)y);
      }
   }

   public void drawItemDecorations(ItemStack stack, float x, float y) {
      if (!stack.isEmpty()) {
         this.gfx.itemDecorations(this.font(), stack, (int)x, (int)y);
      }
   }

   public ItemStack getArmor(EquipmentSlot slot) {
      LocalPlayer player = this.mc.player;
      return player == null ? ItemStack.EMPTY : player.getItemBySlot(slot);
   }

   public ItemStack getOffhand() {
      LocalPlayer player = this.mc.player;
      return player == null ? ItemStack.EMPTY : player.getOffhandItem();
   }

   public ItemStack getMainHand() {
      LocalPlayer player = this.mc.player;
      return player == null ? ItemStack.EMPTY : player.getMainHandItem();
   }

   public void drawEffectIcon(Holder<MobEffect> effect, float x, float y, float size) {
      this.gfx.blitSprite(RenderPipelines.GUI_TEXTURED, Hud.getMobEffectSprite(effect), (int)x, (int)y, (int)size, (int)size);
   }
}
