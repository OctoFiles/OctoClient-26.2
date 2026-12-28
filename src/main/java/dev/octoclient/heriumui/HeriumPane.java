package dev.octoclient.heriumui;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.Setting;
import dev.octoclient.module.setting.TextSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/** Settings drawer of the Herium panel. Works on OctoClient settings. */
final class HeriumPane {
   /** Optional accent override for the Corz menu style. 0 keeps the Herium purple. */
   static int accentOverride;

   private static int ac() {
      return accentOverride != 0 ? accentOverride : MenuKit.accent();
   }

   private static final float ROW = 28.0F;
   private static final float RESET_H = 24.0F;
   private static final float RESET_BUTTON_H = 18.0F;
   private final List<Hit> hits = new ArrayList<>();
   private HModule module;
   private java.util.function.Predicate<Setting<?>> filter;
   private float scroll;
   private float scrollTarget;
   private float content;
   private float view;
   private int boxX;
   private int boxY;
   private int boxW;
   private int boxH;
   private float delta;
   private NumberSetting dragging;
   private KeybindSetting binding;
   private TextSetting editing;
   private String editBuffer;
   private String tooltip;
   private long swallowUntil;

   void show(HModule module) {
      this.show(module, null);
   }

   void show(HModule module, java.util.function.Predicate<Setting<?>> filter) {
      this.filter = filter;
      if (this.module != module) {
         this.module = module;
         this.scroll = 0.0F;
         this.scrollTarget = 0.0F;
         this.dragging = null;
         this.binding = null;
         this.editing = null;
         this.editBuffer = null;
         this.hits.clear();
         this.boxX = 0;
         this.boxY = 0;
         this.boxW = 0;
         this.boxH = 0;
      }
   }

   void commit() {
      this.commitText();
      ConfigManager.save();
   }

   private void commitText() {
      if (this.editing != null) {
         this.editing.setValue(this.editBuffer == null ? "" : this.editBuffer);
         this.editing = null;
         this.editBuffer = null;
         ConfigManager.save();
      }
   }

   String tooltip() {
      return this.tooltip;
   }

   boolean typing() {
      return this.binding != null || this.editing != null;
   }

   void render(GuiGraphics context, int x, int y, int w, int h, int mouseX, int mouseY, float alpha, float delta) {
      this.boxX = x;
      this.boxY = y;
      this.boxW = w;
      this.boxH = h;
      this.delta = delta;
      this.hits.clear();
      this.tooltip = null;

      if (this.module == null) {
         return;
      }

      List<Setting<?>> settings = new ArrayList<>();
      for (Setting<?> setting : this.module.settings()) {
         if (setting != null && (this.filter == null || this.filter.test(setting))) {
            settings.add(setting);
         }
      }

      float listH = Math.max(0.0F, h - RESET_H);
      this.content = settings.size() * ROW;
      this.view = listH;
      float max = Math.max(0.0F, this.content - this.view);
      this.scrollTarget = Math.max(0.0F, Math.min(this.scrollTarget, max));
      this.scroll = MenuKit.approach(this.scroll, this.scrollTarget, 14.0F, delta);

      if (settings.isEmpty()) {
         MenuKit.text(context, "No settings", x + 2, y + 10, 6.8F, MenuKit.alpha(-7434602, alpha), false);
      } else {
         context.enableScissor(x - 1, y - 1, x + w + 1, y + Math.round(listH) + 1);
         float lineY = y - this.scroll;

         for (Setting<?> setting : settings) {
            if (lineY + ROW > y && lineY < y + listH) {
               this.drawRow(context, setting, x, Math.round(lineY), w, mouseX, mouseY, alpha);
            }

            lineY += ROW;
         }

         context.disableScissor();

         if (this.content > this.view + 1.0F) {
            float track = listH - 4.0F;
            float thumb = Math.max(18.0F, track * this.view / this.content);
            float thumbY = y + 2.0F + (track - thumb) * (this.scroll / Math.max(1.0F, this.content - this.view));
            Smooth.rect(context, x + w + 2, Math.round(thumbY), 2, Math.round(thumb), 1, MenuKit.alpha(989855743, alpha));
         }
      }

      this.drawReset(context, x, y + h - Math.round(RESET_BUTTON_H), w, mouseX, mouseY, alpha);
   }

   private void drawReset(GuiGraphics context, int x, int y, int w, int mouseX, int mouseY, float alpha) {
      int h = Math.round(RESET_BUTTON_H);
      boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
      Smooth.rect(context, x, y, w, h, 5, MenuKit.alpha(hover ? MenuKit.withAlpha(ac(), 80) : 352321535, alpha));
      Smooth.outline(context, x, y, w, h, 5, MenuKit.alpha(hover ? MenuKit.withAlpha(ac(), 200) : 486539263, alpha));
      String label = "Reset Settings";
      float tw = MenuKit.width(label, 6.8F, true);
      MenuKit.text(context, label, x + (w - tw) / 2.0F, y + 11.8F, 6.8F, MenuKit.alpha(hover ? -723723 : -7434602, alpha), true);
   }

   private void drawRow(GuiGraphics context, Setting<?> setting, int x, int y, int w, int mouseX, int mouseY, float alpha) {
      boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + ROW - 4 && mouseY >= this.boxY && mouseY < this.boxY + this.boxH;
      if (hover && setting.getDescription() != null && !setting.getDescription().isEmpty()) {
         this.tooltip = setting.getDescription();
      }

      if (hover) {
         Smooth.rect(context, x, y, w, Math.round(ROW - 4), 5, MenuKit.alpha(318767103, alpha));
      }

      int accent = ac();
      String name = MenuKit.fit(setting.getName(), w * 0.48F, 7.2F, false);
      MenuKit.text(context, name, x + 7, y + 9.5F, 7.2F, MenuKit.alpha(-723723, alpha), false);

      int controlX = x + Math.round(w * 0.52F);
      int controlW = w - Math.round(w * 0.52F) - 7;
      int controlY = y + 3;
      int controlH = Math.round(ROW - 4) - 6;
      int midY = controlY + controlH / 2;

      if (setting instanceof BooleanSetting flag) {
         int trackW = 22;
         int trackH = 12;
         int tx = x + w - 7 - trackW;
         int ty = midY - trackH / 2;
         float on = flag.isEnabled() ? 1.0F : 0.0F;
         Smooth.rect(context, tx, ty, trackW, trackH, 6, MenuKit.alpha(MenuKit.lerp(754974719, accent, on), alpha));
         int knobX = tx + 2 + Math.round(10.0F * on);
         Smooth.rect(context, knobX, ty + 2, 8, 8, 4, MenuKit.alpha(-1, alpha));
         this.hits.add(new Hit(setting, tx - 4, y, Math.max(0, x + w - (tx - 4)), Math.round(ROW - 4)));
      } else if (setting instanceof ModeSetting mode) {
         String value = mode.getValue() == null ? "" : mode.getValue();
         float max = controlW - 10.0F;
         String shown = MenuKit.fit(value, max, 6.6F, true);
         float tw = MenuKit.width(shown, 6.6F, true);
         Smooth.rect(context, x + w - 7 - Math.round(tw) - 10, controlY, Math.round(tw) + 10, controlH, 5, MenuKit.alpha(352321535, alpha));
         Smooth.outline(context, x + w - 7 - Math.round(tw) - 10, controlY, Math.round(tw) + 10, controlH, 5, MenuKit.alpha(486539263, alpha));
         MenuKit.text(context, shown, x + w - 7 - tw - 5, y + 9.5F, 6.6F, MenuKit.alpha(-7434602, alpha), true);
         this.hits.add(new Hit(setting, controlX, y, w - (controlX - x), ROW - 4));
      } else if (setting instanceof NumberSetting number) {
         float frac = Math.max(0.0F, Math.min(1.0F, number.getFraction()));
         int barX = controlX + 4;
         int barW = Math.max(20, controlW - 44);
         int barY = midY - 2;
         Smooth.rect(context, barX, barY, barW, 4, 2, MenuKit.alpha(385875967, alpha));
         Smooth.rect(context, barX, barY, Math.max(2, Math.round(barW * frac)), 4, 2, MenuKit.alpha(accent, alpha));
         Smooth.rect(context, barX + Math.round(barW * frac) - 3, midY - 5, 6, 10, 3, MenuKit.alpha(-1, alpha));
         String value = format(number.getSnapped());
         float tw = MenuKit.width(value, 6.2F, true);
         MenuKit.text(context, value, x + w - 7 - tw, y + 9.5F, 6.2F, MenuKit.alpha(-7434602, alpha), true);
         this.hits.add(new Hit(setting, barX, y, barW, ROW - 4));
         if (this.dragging == number && mouseX >= barX - 4) {
            float next = Math.max(0.0F, Math.min(1.0F, (mouseX - barX) / (float)barW));
            number.setFraction(next);
         }
      } else if (setting instanceof ColorSetting color) {
         int swatch = 14;
         int sx = x + w - 7 - swatch;
         int sy = midY - swatch / 2;
         Smooth.rect(context, sx - 1, sy - 1, swatch + 2, swatch + 2, 4, MenuKit.alpha(654311423, alpha));
         Smooth.rect(context, sx, sy, swatch, swatch, 3, MenuKit.alpha(color.getRgb() | 0xFF000000, alpha));
         String hex = String.format("#%06X", color.getRgb() & 0xFFFFFF);
         float tw = MenuKit.width(hex, 6.2F, true);
         MenuKit.text(context, hex, sx - 8 - tw, y + 9.5F, 6.2F, MenuKit.alpha(-7434602, alpha), true);
         this.hits.add(new Hit(setting, sx - Math.round(tw) - 14, y, swatch + Math.round(tw) + 14, ROW - 4));
      } else if (setting instanceof KeybindSetting key) {
         String shown = this.binding == key ? "..." : HModule.keyNameOf(key);
         float tw = MenuKit.width(shown, 6.6F, true);
         int bx = x + w - 7 - Math.round(tw) - 10;
         Smooth.rect(context, bx, controlY, Math.round(tw) + 10, controlH, 5, MenuKit.alpha(this.binding == key ? MenuKit.withAlpha(accent, 90) : 352321535, alpha));
         Smooth.outline(context, bx, controlY, Math.round(tw) + 10, controlH, 5, MenuKit.alpha(this.binding == key ? MenuKit.withAlpha(accent, 210) : 486539263, alpha));
         MenuKit.text(context, shown, bx + 5, y + 9.5F, 6.6F, MenuKit.alpha(-7434602, alpha), true);
         this.hits.add(new Hit(setting, bx, y, Math.round(tw) + 10, ROW - 4));
      } else if (setting instanceof ActionSetting action) {
         String label = action.getValue() == null ? "Run" : action.getValue();
         float tw = MenuKit.width(label, 6.6F, true);
         int bx = x + w - 7 - Math.round(tw) - 10;
         Smooth.rect(context, bx, controlY, Math.round(tw) + 10, controlH, 5, MenuKit.alpha(352321535, alpha));
         Smooth.outline(context, bx, controlY, Math.round(tw) + 10, controlH, 5, MenuKit.alpha(486539263, alpha));
         MenuKit.text(context, label, bx + 5, y + 9.5F, 6.6F, MenuKit.alpha(-1631662, alpha), true);
         this.hits.add(new Hit(setting, bx, y, Math.round(tw) + 10, ROW - 4));
      } else if (setting instanceof TextSetting text) {
         boolean active = this.editing == text;
         String raw = active ? (this.editBuffer == null ? "" : this.editBuffer) + "|" : (text.getValue() == null ? "" : text.getValue());
         String shown = MenuKit.fit(raw, controlW, 6.2F, false);
         float tw = MenuKit.width(shown, 6.2F, false);
         int tx = x + w - 7 - Math.round(tw);
         int fieldX = x + Math.round(w * 0.45F);
         int fieldW = w - Math.round(w * 0.45F) - 3;
         if (active) {
            Smooth.rect(context, fieldX, controlY, fieldW, controlH, 5, MenuKit.alpha(MenuKit.withAlpha(accent, 60), alpha));
            Smooth.outline(context, fieldX, controlY, fieldW, controlH, 5, MenuKit.alpha(MenuKit.withAlpha(accent, 170), alpha));
         }
         MenuKit.text(context, shown, tx, y + 9.5F, 6.2F, MenuKit.alpha(-7434602, alpha), false);
         this.hits.add(new Hit(setting, fieldX, y, fieldW, ROW - 4));
      } else {
         String value = String.valueOf(setting.getValue());
         String shown = MenuKit.fit(value, controlW, 6.2F, false);
         float tw = MenuKit.width(shown, 6.2F, false);
         MenuKit.text(context, shown, x + w - 7 - tw, y + 9.5F, 6.2F, MenuKit.alpha(-7434602, alpha), false);
      }
   }

   private static String format(double value) {
      double rounded = Math.round(value * 100.0) / 100.0;
      return Math.abs(rounded - Math.rint(rounded)) < 1.0E-6 ? Long.toString(Math.round(rounded)) : String.format(java.util.Locale.ROOT, "%.2f", rounded);
   }

   boolean click(double mouseX, double mouseY, int button, boolean doubleClick) {
      if (this.module == null) {
         return false;
      }

      if (this.editing != null) {
         this.commitText();
      }

      if (this.binding != null) {
         int mouseKey = dev.octoclient.util.KeyState.mouseCode(button);
         if (mouseKey != 0) {
            this.binding.setValue(mouseKey);
            ConfigManager.save();
         }
         this.binding = null;
         this.swallowUntil = System.currentTimeMillis() + 150L;
         return true;
      }

      int resetY = this.boxY + this.boxH - Math.round(RESET_BUTTON_H);
      if (mouseX >= this.boxX && mouseX < this.boxX + this.boxW && mouseY >= resetY && mouseY < resetY + RESET_BUTTON_H) {
         if (this.module != null) {
            this.module.resetSettings();
         }

         return true;
      }

      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Hit hit = this.hits.get(i);
         if (mouseX >= hit.x && mouseX < hit.x + hit.w && mouseY >= hit.y && mouseY < hit.y + hit.h) {
            Setting<?> setting = hit.setting;
            if (setting instanceof BooleanSetting flag) {
               flag.toggle();
               ConfigManager.save();
            } else if (setting instanceof ModeSetting mode) {
               mode.cycle();
               ConfigManager.save();
            } else if (setting instanceof NumberSetting number) {
               this.dragging = number;
               int barW = Math.max(20, this.controlBarWidth());
               float next = Math.max(0.0F, Math.min(1.0F, ((float)mouseX - hit.x) / (float)barW));
               number.setFraction(next);
            } else if (setting instanceof ColorSetting color) {
               int r = color.getRed();
               int g = color.getGreen();
               int b = color.getBlue();
               r = (r + 48) % 256;
               if (r < 48) {
                  g = (g + 32) % 256;
                  if (g < 32) {
                     b = (b + 24) % 256;
                  }
               }

               color.setRgba(r, g, b, color.getAlpha());
               ConfigManager.save();
            } else if (setting instanceof TextSetting text) {
               this.editing = text;
               this.editBuffer = text.getValue() == null ? "" : text.getValue();
            } else if (setting instanceof KeybindSetting key) {
               this.binding = key;
            } else if (setting instanceof ActionSetting action) {
               action.activate();
               ConfigManager.save();
            }

            return true;
         }
      }

      return false;
   }

   private int controlBarWidth() {
      int controlX = this.boxX + Math.round(this.boxW * 0.52F);
      int controlW = this.boxW - Math.round(this.boxW * 0.52F) - 7;
      return controlW - 44;
   }

   boolean drag(double mouseX, double mouseY) {
      if (this.dragging != null) {
         NumberSetting number = this.dragging;
         float frac = number.getFraction();
         int barX = this.boxX + Math.round(this.boxW * 0.52F) + 4;
         int barW = Math.max(20, this.controlBarWidth());
         float next = Math.max(0.0F, Math.min(1.0F, ((float)mouseX - barX) / (float)barW));
         number.setFraction(next);
         return true;
      }

      return false;
   }

   boolean release() {
      if (this.dragging != null) {
         this.dragging = null;
         ConfigManager.save();
         return true;
      }

      return false;
   }

   boolean scroll(double mouseX, double mouseY, double amount, boolean ctrl, boolean shift) {
      if (this.module == null) {
         return false;
      }

      float max = Math.max(0.0F, this.content - this.view);
      if (max > 0.0F) {
         this.scrollTarget = Math.max(0.0F, Math.min(max, this.scrollTarget - (float)amount * 26.0F));
         return true;
      }

      return false;
   }

   boolean key(KeyEvent event) {
      if (this.editing != null) {
         int code = event.key();
         if (code == 256 || code == 257) {
            this.commitText();
         } else if (code == 259 && this.editBuffer != null && !this.editBuffer.isEmpty()) {
            int cut = this.editBuffer.offsetByCodePoints(this.editBuffer.length(), -1);
            this.editBuffer = this.editBuffer.substring(0, cut);
         }
         return true;
      }

      if (this.binding != null) {
         int key = event.key();
         this.binding.setValue(key != 256 && key != 259 && key != 261 ? key : 0);
         this.binding = null;
         this.swallowUntil = System.currentTimeMillis() + 150L;
         ConfigManager.save();
         return true;
      }

      return false;
   }

   boolean typed(CharacterEvent event) {
      if (this.editing != null) {
         String add = event.codepointAsString();
         if (add != null && this.editBuffer != null && this.editBuffer.length() + add.length() <= this.editing.getMaxLength()) {
            this.editBuffer += add;
         }
         return true;
      }

      if (System.currentTimeMillis() < this.swallowUntil) {
         this.swallowUntil = 0L;
         return true;
      }

      return false;
   }

   private record Hit(Setting<?> setting, float x, float y, float w, float h) {
   }
}
