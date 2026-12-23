package dev.octoclient.mixin;

import dev.octoclient.util.Draw;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

final class TitleScreenMixin$SaturnCloseButton extends Button {
   private TitleScreenMixin$SaturnCloseButton(int x, int y, Runnable onPress) {
      super(x, y, 32, 32, Component.empty(), b -> onPress.run(), DEFAULT_NARRATION);
   }

   @Override
   protected void extractContents(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
      if (TitleScreenMixin.ACTIVE.contains(this)) {
         boolean hovered = this.isHoveredOrFocused();
         Draw.roundedRect(gfx, this.getX(), this.getY(), this.getWidth(), this.getHeight(), 10, hovered ? 738197503 : 352321535);
         Draw.roundedOutline(gfx, this.getX(), this.getY(), this.getWidth(), this.getHeight(), 10, hovered ? 1174405119 : 620756991);
         int color = hovered ? -1 : -1182984;
         int inset = 10;
         int span = this.getWidth() - inset * 2;

         for (int i = 0; i < span; i++) {
            gfx.fill(this.getX() + inset + i, this.getY() + inset + i, this.getX() + inset + i + 2, this.getY() + inset + i + 2, color);
            gfx.fill(this.getX() + inset + span - i - 2, this.getY() + inset + i, this.getX() + inset + span - i, this.getY() + inset + i + 2, color);
         }
      }
   }
}
