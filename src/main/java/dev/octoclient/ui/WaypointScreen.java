package dev.octoclient.ui;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.hud.Waypoints;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class WaypointScreen extends Screen {
   private static final int ROW_HEIGHT = 22;
   private static final int LIST_TOP = 64;
   private final Screen parent;
   private final Waypoints module;
   private int scroll;

   public WaypointScreen(Screen parent, Waypoints module) {
      super(Component.literal("Waypoints"));
      this.parent = parent;
      this.module = module;
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      super.extractRenderState(graphics, mouseX, mouseY, partialTick);
      graphics.fill(0, 0, this.width, this.height, -267382768);
      graphics.centeredText(this.font, "Waypoints", this.width / 2, 18, -14249);
      graphics.centeredText(this.font, "Click a row to set a target; click Delete to remove it", this.width / 2, 36, -4670520);
      List<Waypoints.Entry> entries = this.module.entries();
      int left = Math.max(20, this.width / 2 - 230);
      int right = Math.min(this.width - 20, this.width / 2 + 230);
      int visibleRows = Math.max(1, (this.height - 64 - 28) / 22);
      this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, entries.size() - visibleRows)));
      int count = Math.min(visibleRows, entries.size() - this.scroll);
      Waypoints.Entry target = this.module.target();

      for (int i = 0; i < count; i++) {
         Waypoints.Entry entry = entries.get(this.scroll + i);
         int y = 64 + i * 22;
         boolean hovered = mouseX >= left && mouseX <= right && mouseY >= y && mouseY < y + 22;
         if (hovered || target != null && target.id() == entry.id()) {
            graphics.fill(left, y, right, y + 22, 1716146288);
         }

         String label = (entry.deathpoint() ? "[Death] " : "")
            + entry.name()
            + "  "
            + entry.world()
            + "  "
            + Math.round(entry.x())
            + ", "
            + Math.round(entry.y())
            + ", "
            + Math.round(entry.z());
         graphics.text(this.font, label, left + 8, y + 6, -1907478, false);
         graphics.text(this.font, "Delete", right - 46, y + 6, -30070, false);
      }

      String status = entries.isEmpty() ? "No waypoints match the world filter" : this.scroll + 1 + "-" + (this.scroll + count) + " of " + entries.size();
      graphics.centeredText(this.font, status + "  |  Esc to return", this.width / 2, this.height - 16, -4670520);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() != 0) {
         return super.mouseClicked(event, doubleClick);
      } else {
         List<Waypoints.Entry> entries = this.module.entries();
         int left = Math.max(20, this.width / 2 - 230);
         int right = Math.min(this.width - 20, this.width / 2 + 230);
         int visibleRows = Math.max(1, (this.height - 64 - 28) / 22);
         int row = ((int)event.y() - 64) / 22 + this.scroll;
         if (!(event.x() < (double)left)
            && !(event.x() > (double)right)
            && !(event.y() < 64.0)
            && row >= this.scroll
            && row < Math.min(entries.size(), this.scroll + visibleRows)) {
            Waypoints.Entry entry = entries.get(row);
            if (event.x() >= (double)(right - 60)) {
               this.module.remove(entry.id());
               this.scroll = Math.min(this.scroll, Math.max(0, this.module.entries().size() - visibleRows));
            } else {
               this.module.select(entry.id());
            }

            return true;
         } else {
            return true;
         }
      }
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      List<Waypoints.Entry> entries = this.module.entries();
      int visibleRows = Math.max(1, (this.height - 64 - 28) / 22);
      this.scroll = Math.max(0, Math.min(Math.max(0, entries.size() - visibleRows), this.scroll - (int)Math.signum(scrollY) * 3));
      return true;
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      if (event.key() == 256) {
         this.onClose();
         return true;
      } else {
         return super.keyPressed(event);
      }
   }

   @Override
   public void onClose() {
      ConfigManager.save();
      Minecraft.getInstance().setScreenAndShow(this.parent);
   }
}
