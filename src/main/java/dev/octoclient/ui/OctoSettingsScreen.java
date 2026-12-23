package dev.octoclient.ui;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.Setting;
import dev.octoclient.module.setting.TextSetting;
import dev.octoclient.module.settings.ClientSettings;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * Plain Java settings screen for the client settings.
 *
 * It lists every setting of the "Client Settings" module and lets the player
 * change it without the RightShift menu. Eight settings fit on one page.
 */
public final class OctoSettingsScreen extends Screen {
   private static final int PER_PAGE = 8;
   private static final int ROW_H = 26;
   private static final int ROW_W = 420;
   private static final int TOP = 58;
   private int page;

   public OctoSettingsScreen() {
      super(Component.literal("OctoClient Settings"));
   }

   private static List<Setting<?>> settings() {
      List<Setting<?>> all = new java.util.ArrayList<>();
      // Sky Lyrics is placed first-ish in the normal settings list so its own options are always easy to find.
      Module sky = ModuleManager.get().byName("Sky Lyrics").orElse(null);
      Module client = ModuleManager.get().byName("Client Settings").orElse(null);
      if (client != null) {
         try {
            all.addAll(client.getSettings());
         } catch (RuntimeException ignored) {
         }
      }
      if (sky != null) {
         try {
            all.addAll(sky.getSettings());
         } catch (RuntimeException ignored) {
         }
      }
      for (Module module : ModuleManager.get().getModules()) {
         if (module == client || module == sky) {
            continue;
         }
         try {
            all.addAll(module.getSettings());
         } catch (RuntimeException ignored) {
         }
      }
      return all;
   }

   private int pages() {
      int count = settings().size();
      return Math.max(1, (count + PER_PAGE - 1) / PER_PAGE);
   }

   @Override
   protected void init() {
      List<Setting<?>> all = settings();
      int left = this.width / 2 - ROW_W / 2;
      int right = left + ROW_W;
      int start = this.page * PER_PAGE;
      int end = Math.min(all.size(), start + PER_PAGE);

      for (int i = start; i < end; i++) {
         Setting<?> setting = all.get(i);
         int y = TOP + (i - start) * ROW_H;
         if (setting instanceof BooleanSetting flag) {
            this.addRenderableWidget(
               Button.builder(Component.literal(flag.isEnabled() ? "On" : "Off"), b -> {
                  flag.toggle();
                  ConfigManager.save();
                  this.rebuildWidgets();
               }).bounds(right - 92, y, 92, 20).build()
            );
         } else if (setting instanceof ModeSetting mode) {
            this.addRenderableWidget(
               Button.builder(Component.literal(mode.getValue()), b -> {
                  mode.cycle();
                  ConfigManager.save();
                  this.rebuildWidgets();
               }).bounds(right - 152, y, 152, 20).build()
            );
         } else if (setting instanceof NumberSetting number) {
            this.addRenderableWidget(
               Button.builder(Component.literal("-"), b -> {
                  number.setRaw(number.getSnapped() - number.getStep());
                  ConfigManager.save();
               }).bounds(right - 92, y, 20, 20).build()
            );
            this.addRenderableWidget(
               Button.builder(Component.literal("+"), b -> {
                  number.setRaw(number.getSnapped() + number.getStep());
                  ConfigManager.save();
               }).bounds(right - 20, y, 20, 20).build()
            );
         } else if (setting instanceof ColorSetting color) {
            this.addRenderableWidget(
               Button.builder(Component.literal("R"), b -> {
                  color.setRgba((color.getRed() + 32) % 256, color.getGreen(), color.getBlue(), color.getAlpha());
                  ConfigManager.save();
               }).bounds(right - 92, y, 20, 20).build()
            );
            this.addRenderableWidget(
               Button.builder(Component.literal("G"), b -> {
                  color.setRgba(color.getRed(), (color.getGreen() + 32) % 256, color.getBlue(), color.getAlpha());
                  ConfigManager.save();
               }).bounds(right - 68, y, 20, 20).build()
            );
            this.addRenderableWidget(
               Button.builder(Component.literal("B"), b -> {
                  color.setRgba(color.getRed(), color.getGreen(), (color.getBlue() + 32) % 256, color.getAlpha());
                  ConfigManager.save();
               }).bounds(right - 44, y, 20, 20).build()
            );
            this.addRenderableWidget(
               Button.builder(Component.literal("A"), b -> {
                  color.setRgba(color.getRed(), color.getGreen(), color.getBlue(), (color.getAlpha() + 32) % 256);
                  ConfigManager.save();
               }).bounds(right - 20, y, 20, 20).build()
            );
         } else if (setting instanceof ActionSetting action) {
            this.addRenderableWidget(
               Button.builder(Component.literal(action.getValue()), b -> {
                  action.activate();
                  ConfigManager.save();
                  this.rebuildWidgets();
               }).bounds(right - 152, y, 152, 20).build()
            );
         }
      }

      int bottom = this.height - 30;
      this.addRenderableWidget(
         Button.builder(Component.literal("<"), b -> {
            this.page = Math.max(0, this.page - 1);
            this.rebuildWidgets();
         }).bounds(left, bottom, 24, 20).build()
      );
      this.addRenderableWidget(
         Button.builder(Component.literal(">"), b -> {
            this.page = Math.min(this.pages() - 1, this.page + 1);
            this.rebuildWidgets();
         }).bounds(left + 28, bottom, 24, 20).build()
      );
      this.addRenderableWidget(
         Button.builder(Component.literal("Done"), b -> this.onClose()).bounds(right - 92, bottom, 92, 20).build()
      );
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float partialTick) {
      super.extractRenderState(gfx, mouseX, mouseY, partialTick);
      List<Setting<?>> all = settings();
      int left = this.width / 2 - ROW_W / 2;
      int right = left + ROW_W;
      gfx.centeredText(this.font, Component.literal("OctoClient Settings"), this.width / 2, 24, -1);
      gfx.centeredText(
         this.font,
         Component.literal("Page " + (this.page + 1) + " / " + this.pages() + "  -  " + all.size() + " settings"),
         this.width / 2,
         40,
         -6775905
      );
      int start = this.page * PER_PAGE;
      int end = Math.min(all.size(), start + PER_PAGE);

      for (int i = start; i < end; i++) {
         Setting<?> setting = all.get(i);
         int y = TOP + (i - start) * ROW_H;
         gfx.text(this.font, Component.literal(setting.getName()), left, y + 6, -1051656, false);
         String value = "";

         if (setting instanceof NumberSetting number) {
            value = String.valueOf(Math.round(number.getSnapped() * 100.0) / 100.0);
         } else if (setting instanceof ColorSetting color) {
            value = String.format("#%06X", color.getRgb() & 0xFFFFFF);
         } else if (setting instanceof TextSetting text) {
            value = text.getValue() == null || text.getValue().isBlank() ? "(empty)" : text.getValue();
         }

         if (!value.isEmpty()) {
            int valueRight = setting instanceof NumberSetting ? right - 100 : right - 160;
            gfx.text(this.font, Component.literal(value), valueRight - this.font.width(value), y + 6, -6775905, false);
         }
      }
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      if (event.key() == 256) {
         this.onClose();
         return true;
      }

      return super.keyPressed(event);
   }

   @Override
   public void onClose() {
      this.minecraft.gui.setScreen(null);
   }
}
