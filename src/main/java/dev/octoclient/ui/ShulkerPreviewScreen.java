package dev.octoclient.ui;

import dev.octoclient.util.Draw;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;

public class ShulkerPreviewScreen extends Screen {
   private static final int PANEL_W = 176;
   private static final int PANEL_H = 82;
   private final ItemStack shulker;
   private final Screen parent;
   private final List<ItemStack> items = new ArrayList<>(27);
   private int panelX;
   private int panelY;

   public ShulkerPreviewScreen(ItemStack shulker, Screen parent) {
      super(Component.literal("Shulker Preview"));
      this.shulker = shulker;
      this.parent = parent;
      ItemContainerContents contents = shulker.get(DataComponents.CONTAINER);
      NonNullList<ItemStack> slots = NonNullList.withSize(27, ItemStack.EMPTY);
      if (contents != null) {
         contents.copyInto(slots);
      }

      this.items.addAll(slots);
   }

   public static boolean isShulker(ItemStack stack) {
      return !stack.isEmpty() && stack.getItem() instanceof BlockItem block && block.getBlock() instanceof ShulkerBoxBlock;
   }

   @Override
   protected void init() {
      this.panelX = (this.width - 176) / 2;
      this.panelY = (this.height - 82) / 2;
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
      gfx.fill(0, 0, this.width, this.height, 1073741824);
      Draw.roundedRect(gfx, this.panelX - 1, this.panelY - 1, 178, 84, 7, -14013132);
      Draw.roundedRect(gfx, this.panelX, this.panelY, 176, 82, 6, -99281124);
      Draw.roundedOutline(gfx, this.panelX, this.panelY, 176, 82, 6, -12960443);
      gfx.fill(this.panelX + 1, this.panelY + 1, this.panelX + 176 - 1, this.panelY + 2, -11564041);
      gfx.text(this.font, this.shulker.getHoverName(), this.panelX + 8, this.panelY + 6, -854792, true);
      int gridX = this.panelX + 8;
      int gridY = this.panelY + 18;
      gfx.fill(gridX, gridY, gridX + 162, gridY + 54 - 2, 1712328982);
      int hovered = -1;

      for (int i = 0; i < this.items.size(); i++) {
         ItemStack item = this.items.get(i);
         int x = gridX + i % 9 * 18 + 1;
         int y = gridY + i / 9 * 18 + 1;
         if (!item.isEmpty()) {
            gfx.item(item, x, y);
            gfx.itemDecorations(this.font, item, x, y);
            if (mouseX >= x - 1 && mouseX < x + 17 && mouseY >= y - 1 && mouseY < y + 17) {
               hovered = i;
            }
         }
      }

      if (hovered >= 0) {
         gfx.fill(gridX + hovered % 9 * 18, gridY + hovered / 9 * 18, gridX + hovered % 9 * 18 + 18, gridY + hovered / 9 * 18 + 18, 872415231);
         ItemStack item = this.items.get(hovered);
         if (!item.isEmpty()) {
            gfx.setTooltipForNextFrame(this.font, item, mouseX, mouseY);
         }
      }
   }

   @Override
   public void onClose() {
      if (this.minecraft != null) {
         this.minecraft.setScreenAndShow(this.parent);
      }
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
