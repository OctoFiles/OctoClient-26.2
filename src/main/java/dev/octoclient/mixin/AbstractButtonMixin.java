package dev.octoclient.mixin;

import dev.octoclient.module.settings.ClientSettings;
import dev.octoclient.util.Draw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({AbstractButton.class})
public abstract class AbstractButtonMixin {
   @Unique
   private float octoclient$hover;
   @Unique
   private long octoclient$lastFrameNanos;

   @Inject(
      method = {"extractDefaultSprite"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void octoclient$renderGlassButton(GuiGraphicsExtractor gfx, CallbackInfo ci) {
      AbstractWidget widget = (AbstractWidget)(Object)this;

      long now = System.nanoTime();
      float delta = this.octoclient$lastFrameNanos == 0L ? 0.016666668F : Math.min(0.05F, (float)(now - this.octoclient$lastFrameNanos) / 1.0E9F);
      this.octoclient$lastFrameNanos = now;
      float target = widget.isActive() && widget.isHoveredOrFocused() ? 1.0F : 0.0F;
      this.octoclient$hover = this.octoclient$hover + (target - this.octoclient$hover) * (1.0F - (float)Math.exp((double)(-18.0F * delta)));
      float opacity = widget.isActive() ? 0.94F : 0.55F;
      int radius = Math.min(Math.max(9, ClientSettings.buttonRadius()), widget.getHeight() / 2);
      int tint = this.octoclient$hover > 0.5F ? 0x00A8B8CC : 0x009298A8;
      Draw.glassPanel(
         gfx,
         widget.getX(),
         widget.getY(),
         widget.getWidth(),
         widget.getHeight(),
         radius,
         tint,
         opacity
      );
      Draw.roundedOutline(
         gfx,
         widget.getX(),
         widget.getY(),
         widget.getWidth(),
         widget.getHeight(),
         radius,
         widget.isActive() ? 0x66FFFFFF : 0x33FFFFFF
      );
      ci.cancel();
   }
}
