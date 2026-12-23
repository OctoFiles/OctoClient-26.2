package dev.octoclient.ui;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.render.Particles;
import dev.octoclient.module.setting.BooleanSetting;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class ParticleSelectorScreen extends Screen {
   private static final int ROW_HEIGHT = 20;
   private static final int LIST_TOP = 78;
   private static final int VISIBLE_ROWS = 19;
   private final Screen parent;
   private final Particles module;
   private final List<Entry<String, BooleanSetting>> entries;
   private String search = "";
   private int scroll;

   public ParticleSelectorScreen(Screen parent, Particles module) {
      super(Component.literal("Particle Filters"));
      this.parent = parent;
      this.module = module;
      this.entries = new ArrayList<>(module.particleSettings().entrySet());
      this.entries.sort(Comparator.comparing(Entry::getKey));
   }

   private List<Entry<String, BooleanSetting>> filtered() {
      String query = this.search.toLowerCase(Locale.ROOT);
      return this.entries
         .stream()
         .filter(entry -> entry.getKey().toLowerCase(Locale.ROOT).contains(query) || entry.getValue().getName().toLowerCase(Locale.ROOT).contains(query))
         .toList();
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      super.extractRenderState(graphics, mouseX, mouseY, partialTick);
      graphics.fill(0, 0, this.width, this.height, -267382768);
      graphics.centeredText(this.font, "Individual Particle Filters", this.width / 2, 18, -1);
      graphics.centeredText(this.font, "Type to search  |  Click a row to suppress that particle", this.width / 2, 34, -4670520);
      int left = Math.max(24, this.width / 2 - 190);
      int right = Math.min(this.width - 24, this.width / 2 + 190);
      int searchRight = right - 126;
      int allOnLeft = right - 120;
      int allOffLeft = right - 60;
      graphics.fill(left, 48, searchRight, 68, -14145486);
      graphics.outline(left, 48, searchRight - left, 20, -9604736);
      graphics.text(this.font, this.search.isEmpty() ? "Search particle types..." : this.search, left + 8, 54, this.search.isEmpty() ? -8025963 : -1, false);
      graphics.fill(allOnLeft, 48, allOnLeft + 55, 68, -13544899);
      graphics.outline(allOnLeft, 48, 55, 20, -9604736);
      graphics.centeredText(this.font, "All On", allOnLeft + 27, 54, -2558753);
      graphics.fill(allOffLeft, 48, right, 68, -11456715);
      graphics.outline(allOffLeft, 48, 60, 20, -9604736);
      graphics.centeredText(this.font, "All Off", allOffLeft + 30, 54, -10020);
      List<Entry<String, BooleanSetting>> visible = this.filtered();
      int total = visible.size();
      this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, total - 19)));
      int count = Math.min(19, total - this.scroll);

      for (int i = 0; i < count; i++) {
         Entry<String, BooleanSetting> entry = visible.get(this.scroll + i);
         int y = 78 + i * 20;
         boolean hovered = mouseX >= left && mouseX <= right && mouseY >= y && mouseY < y + 20;
         if (hovered) {
            graphics.fill(left, y, right, y + 20, 1716146288);
         }

         String label = entry.getKey().replace(':', ' ').replace('_', ' ');
         graphics.text(this.font, label, left + 8, y + 5, -1907478, false);
         int toggleColor = entry.getValue().isEnabled() ? -38037 : -10721670;
         graphics.fill(right - 25, y + 4, right - 9, y + 16, toggleColor);
         graphics.outline(right - 25, y + 4, 16, 12, -4736316);
         graphics.text(this.font, entry.getValue().isEnabled() ? "ON" : "OFF", right - 53, y + 5, entry.getValue().isEnabled() ? -24416 : -5723211, false);
      }

      graphics.centeredText(
         this.font,
         (total == 0 ? "No particle types match" : this.scroll + 1 + "-" + (this.scroll + count) + " of " + total) + "    |    Click outside / Esc to return",
         this.width / 2,
         this.height - 18,
         -4670520
      );
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() != 0) {
         return super.mouseClicked(event, doubleClick);
      } else {
         int left = Math.max(24, this.width / 2 - 190);
         int right = Math.min(this.width - 24, this.width / 2 + 190);
         int allOnLeft = right - 120;
         int allOffLeft = right - 60;
         if (event.y() >= 48.0 && event.y() < 68.0) {
            if (event.x() >= (double)allOnLeft && event.x() < (double)(allOnLeft + 55)) {
               this.module.particleSettings().values().forEach(setting -> setting.setValue(Boolean.valueOf(true)));
               ConfigManager.save();
            } else if (event.x() >= (double)allOffLeft && event.x() <= (double)right) {
               this.module.particleSettings().values().forEach(setting -> setting.setValue(Boolean.valueOf(false)));
               ConfigManager.save();
            } else if (event.x() < (double)left || event.x() > (double)right) {
               this.onClose();
            }

            return true;
         } else {
            int row = ((int)event.y() - 78) / 20 + this.scroll;
            List<Entry<String, BooleanSetting>> visible = this.filtered();
            if (event.y() >= 78.0 && row >= this.scroll && row < Math.min(visible.size(), this.scroll + 19)) {
               visible.get(row).getValue().toggle();
               ConfigManager.save();
               return true;
            } else {
               this.onClose();
               return true;
            }
         }
      }
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      int max = Math.max(0, this.filtered().size() - 19);
      this.scroll = Math.max(0, Math.min(max, this.scroll - (int)Math.signum(scrollY) * 3));
      return true;
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      if (event.key() == 256) {
         this.onClose();
         return true;
      } else if (event.key() == 259 && !this.search.isEmpty()) {
         this.search = this.search.substring(0, this.search.length() - 1);
         this.scroll = 0;
         return true;
      } else {
         return super.keyPressed(event);
      }
   }

   @Override
   public boolean charTyped(CharacterEvent event) {
      String value = event.codepointAsString();
      if (value != null && !value.isBlank() && this.search.length() < 48) {
         this.search = this.search + value;
         this.scroll = 0;
         return true;
      } else {
         return super.charTyped(event);
      }
   }

   @Override
   public void onClose() {
      Minecraft.getInstance().setScreenAndShow(this.parent);
   }
}
