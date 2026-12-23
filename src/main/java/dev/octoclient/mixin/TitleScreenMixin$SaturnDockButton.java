package dev.octoclient.mixin;

import dev.octoclient.util.Draw;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

final class TitleScreenMixin$SaturnDockButton extends Button {
   private final Identifier icon;

   private TitleScreenMixin$SaturnDockButton(int x, int y, Identifier icon, Runnable onClick) {
      super(x, y, 30, 30, Component.empty(), b -> onClick.run(), DEFAULT_NARRATION);
      this.icon = icon;
   }

   @Override
   protected void extractContents(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
      if (TitleScreenMixin.ACTIVE.contains(this)) {
         boolean hovered = this.isHoveredOrFocused();
         if (hovered) {
            Draw.roundedRect(gfx, this.getX(), this.getY(), this.getWidth(), this.getHeight(), 10, 738197503);
         }

         int offset = (this.getWidth() - 15) / 2;
         TitleScreenMixin.octoclient$texture(gfx, this.icon, this.getX() + offset, this.getY() + offset, 15, 15);
      }
   }
}
