package dev.octoclient.mixin;

import dev.octoclient.module.render.ActionBar;
import dev.octoclient.module.render.Titles;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Hud.class})
public abstract class HudTextOverlayMixin {
   @Shadow
   private Component title;
   @Shadow
   private Component subtitle;
   @Shadow
   private int titleTime;
   @Shadow
   private int titleFadeInTime;
   @Shadow
   private int titleStayTime;
   @Shadow
   private int titleFadeOutTime;
   @Shadow
   private Component overlayMessageString;
   @Shadow
   private int overlayMessageTime;

   @Inject(
      method = {"extractTitle(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$customTitle(GuiGraphicsExtractor gfx, DeltaTracker deltaTracker, CallbackInfo ci) {
      Titles module = Titles.active();
      if (module != null && this.title != null && this.titleTime > 0) {
         float remaining = (float)this.titleTime - deltaTracker.getGameTimeDeltaPartialTick(false);
         int alpha = this.titleAlpha(module.animation(), remaining);
         if (alpha <= 0) {
            ci.cancel();
         } else {
            Minecraft client = Minecraft.getInstance();
            Font font = client.font;
            float scale = module.scale();
            float centerX = (float)gfx.guiWidth() / 2.0F;
            float y = (float)gfx.guiHeight() / 2.0F - 20.0F + (float)module.yOffset();
            if (module.animation().equals("Slide")) {
               y += 12.0F * (1.0F - (float)alpha / 255.0F);
            }

            gfx.nextStratum();
            gfx.pose().pushMatrix();
            gfx.pose().translate(centerX, y);
            gfx.pose().scale(scale, scale);
            Component renderedTitle = (Component)(module.customTitleEnabled() ? Component.literal(module.displayedTitle(this.title.getString())) : this.title);
            String renderedSubtitleText = module.displayedSubtitle(this.subtitle == null ? "" : this.subtitle.getString());
            Component renderedSubtitle = (Component)(module.customSubtitleEnabled()
               ? (renderedSubtitleText.isEmpty() ? null : Component.literal(renderedSubtitleText))
               : this.subtitle);
            gfx.text(font, renderedTitle, -font.width(renderedTitle) / 2, 0, 16777215 | alpha << 24, true);
            if (renderedSubtitle != null) {
               gfx.text(font, renderedSubtitle, -font.width(renderedSubtitle) / 2, 10, 16777215 | alpha << 24, true);
            }

            gfx.pose().popMatrix();
            ci.cancel();
         }
      }
   }

   @Inject(
      method = {"extractOverlayMessage(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$customActionBar(GuiGraphicsExtractor gfx, DeltaTracker deltaTracker, CallbackInfo ci) {
      ActionBar module = ActionBar.active();
      if (module != null && this.overlayMessageString != null && this.overlayMessageTime > 0) {
         int alpha = Mth.clamp(Math.round(((float)this.overlayMessageTime - deltaTracker.getGameTimeDeltaPartialTick(false)) * 255.0F / 20.0F), 0, 255);
         if (alpha <= 0) {
            ci.cancel();
         } else {
            Minecraft client = Minecraft.getInstance();
            Font font = client.font;
            int width = font.width(this.overlayMessageString);
            float scaleX = module.scaleX(width);
            float scaleY = module.scaleY(9);
            float centerX = (float)gfx.guiWidth() / 2.0F + (float)module.xOffset();
            float y = (float)gfx.guiHeight() - 68.0F + (float)module.yOffset();
            int color = module.textColor();
            int textAlpha = (color >>> 24) * alpha / 255 << 24;
            color = textAlpha | color & 16777215;
            gfx.nextStratum();
            gfx.pose().pushMatrix();
            gfx.pose().translate(centerX, y);
            gfx.pose().scale(scaleX, scaleY);
            gfx.text(font, this.overlayMessageString, -width / 2, 0, color, true);
            gfx.pose().popMatrix();
            ci.cancel();
         }
      }
   }

   private int titleAlpha(String animation, float remaining) {
      if (animation.equals("None")) {
         return 255;
      } else {
         int alpha = 255;
         if (this.titleTime > this.titleFadeOutTime + this.titleStayTime && this.titleFadeInTime > 0) {
            float elapsed = (float)(this.titleFadeInTime + this.titleStayTime + this.titleFadeOutTime) - remaining;
            alpha = Math.round(elapsed * 255.0F / (float)this.titleFadeInTime);
         } else if (this.titleTime <= this.titleFadeOutTime && this.titleFadeOutTime > 0) {
            alpha = Math.round(remaining * 255.0F / (float)this.titleFadeOutTime);
         }

         return Mth.clamp(alpha, 0, 255);
      }
   }
}
