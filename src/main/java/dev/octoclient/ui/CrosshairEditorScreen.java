package dev.octoclient.ui;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.render.CustomCrosshair;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class CrosshairEditorScreen extends Screen {
   private static final int[] PALETTE = new int[]{-1, -46261, -22997, -7347, -10164878, -12721199, -11885569, -6590209, -36664, -4670520, -12565681, -15329509};
   private final Screen parent;
   private final CustomCrosshair module;
   private final ModeSetting style;
   private final NumberSetting size;
   private final NumberSetting thickness;
   private final NumberSetting gap;
   private final ColorSetting color;
   private final BooleanSetting outline;

   public CrosshairEditorScreen(Screen parent, CustomCrosshair module) {
      super(Component.literal("Custom Crosshair Editor"));
      this.parent = parent;
      this.module = module;
      this.style = module.setting("Style", ModeSetting.class);
      this.size = module.setting("Size", NumberSetting.class);
      this.thickness = module.setting("Thickness", NumberSetting.class);
      this.gap = module.setting("Gap", NumberSetting.class);
      this.color = module.setting("Color", ColorSetting.class);
      this.outline = module.setting("Outline", BooleanSetting.class);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      super.extractRenderState(graphics, mouseX, mouseY, partialTick);
      graphics.fill(0, 0, this.width, this.height, -267382768);
      graphics.centeredText(this.font, "Build Your Crosshair", this.width / 2, 22, -1);
      graphics.centeredText(this.font, "Click the buttons to adjust it; the result updates immediately", this.width / 2, 40, -4670520);
      int centerX = this.width / 2;
      int centerY = this.height / 2 - 16;
      if (this.module.gridEnabled()) {
         for (int offset = -48; offset <= 48; offset += 8) {
            graphics.fill(centerX + offset, centerY - 48, centerX + offset + 1, centerY + 49, 576480370);
            graphics.fill(centerX - 48, centerY + offset, centerX + 49, centerY + offset + 1, 576480370);
         }
      }

      this.module.render(graphics, Minecraft.getInstance());
      int pixels = this.size.getInt();
      int line = this.thickness.getInt();
      int spacing = this.gap.getInt();
      graphics.centeredText(this.font, "Preview", this.width / 2, centerY + 20, -4670520);
      int y = Math.min(this.height - 104, centerY + 48);
      this.drawButton(graphics, "Style: " + this.style.getValue(), this.width / 2 - 100, y, 200, 22, mouseX, mouseY);
      this.drawStepper(graphics, "Size: " + pixels, this.width / 2 - 100, y + 28, this.size, mouseX, mouseY);
      this.drawStepper(graphics, "Thickness: " + line, this.width / 2 - 100, y + 56, this.thickness, mouseX, mouseY);
      this.drawStepper(graphics, "Gap: " + spacing, this.width / 2 - 100, y + 84, this.gap, mouseX, mouseY);
      graphics.centeredText(this.font, "Color palette", this.width / 2, y + 120, -4670520);
      int paletteX = this.width / 2 - (PALETTE.length * 22 - 4) / 2;

      for (int i = 0; i < PALETTE.length; i++) {
         int x = paletteX + i * 22;
         graphics.fill(x, y + 132, x + 18, y + 150, PALETTE[i]);
         graphics.outline(x, y + 132, 18, 18, this.color.getValue() == PALETTE[i] ? -1 : -9999754);
      }

      String[] actions = new String[]{"Grid: " + (this.module.gridEnabled() ? "On" : "Off"), "Undo", "Clear", "Copy", "Paste"};
      int buttonWidth = Math.min(72, (this.width - 24) / actions.length);
      int buttonGap = 4;
      int actionX = this.width / 2 - (actions.length * buttonWidth + (actions.length - 1) * buttonGap) / 2;

      for (int i = 0; i < actions.length; i++) {
         this.drawButton(graphics, actions[i], actionX + i * (buttonWidth + buttonGap), this.height - 38, buttonWidth, 22, mouseX, mouseY);
      }

      this.drawButton(graphics, "Outline: " + (this.outline.isEnabled() ? "On" : "Off"), this.width / 2 - 62, this.height - 66, 124, 22, mouseX, mouseY);
   }

   private void drawButton(GuiGraphicsExtractor gfx, String label, int x, int y, int w, int h, int mouseX, int mouseY) {
      boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
      gfx.fill(x, y, x + w, y + h, hover ? -12236458 : -14079180);
      gfx.outline(x, y, w, h, -9144185);
      gfx.centeredText(this.font, label, x + w / 2, y + 7, -1);
   }

   private void drawStepper(GuiGraphicsExtractor gfx, String label, int x, int y, NumberSetting setting, int mouseX, int mouseY) {
      this.drawButton(gfx, "-", x, y, 26, 22, mouseX, mouseY);
      this.drawButton(gfx, label, x + 30, y, 140, 22, mouseX, mouseY);
      this.drawButton(gfx, "+", x + 174, y, 26, 22, mouseX, mouseY);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() != 0) {
         return super.mouseClicked(event, doubleClick);
      } else {
         int centerY = this.height / 2 - 16;
         int y = Math.min(this.height - 104, centerY + 48);
         int x = this.width / 2 - 100;
         if (inside(event, x, y, 200, 22)) {
            this.module.rememberEdit();
            this.style.cycle();
         } else if (inside(event, x, y + 28, 26, 22)) {
            this.module.rememberEdit();
            this.size.setRaw(this.size.getValue() - this.size.getStep());
         } else if (inside(event, x + 174, y + 28, 26, 22)) {
            this.module.rememberEdit();
            this.size.setRaw(this.size.getValue() + this.size.getStep());
         } else if (inside(event, x, y + 56, 26, 22)) {
            this.module.rememberEdit();
            this.thickness.setRaw(this.thickness.getValue() - this.thickness.getStep());
         } else if (inside(event, x + 174, y + 56, 26, 22)) {
            this.module.rememberEdit();
            this.thickness.setRaw(this.thickness.getValue() + this.thickness.getStep());
         } else if (inside(event, x, y + 84, 26, 22)) {
            this.module.rememberEdit();
            this.gap.setRaw(this.gap.getValue() - this.gap.getStep());
         } else {
            if (!inside(event, x + 174, y + 84, 26, 22)) {
               int paletteX = this.width / 2 - (PALETTE.length * 22 - 4) / 2;
               int paletteY = y + 132;

               for (int i = 0; i < PALETTE.length; i++) {
                  if (inside(event, paletteX + i * 22, paletteY, 18, 18)) {
                     this.module.rememberEdit();
                     this.color.setValue(Integer.valueOf(PALETTE[i]));
                     return true;
                  }
               }

               if (inside(event, this.width / 2 - 62, this.height - 66, 124, 22)) {
                  this.module.rememberEdit();
                  this.outline.toggle();
                  return true;
               }

               String[] actions = new String[]{"Grid", "Undo", "Clear", "Copy", "Paste"};
               int buttonWidth = Math.min(72, (this.width - 24) / actions.length);
               int buttonGap = 4;
               int actionX = this.width / 2 - (actions.length * buttonWidth + (actions.length - 1) * buttonGap) / 2;

               for (int ix = 0; ix < actions.length; ix++) {
                  if (inside(event, actionX + ix * (buttonWidth + buttonGap), this.height - 38, buttonWidth, 22)) {
                     String var13 = actions[ix];
                     switch (var13) {
                        case "Grid":
                           this.module.setting("Grid", BooleanSetting.class).toggle();
                           break;
                        case "Undo":
                           this.module.undo();
                           break;
                        case "Clear":
                           this.module.clear();
                           break;
                        case "Copy":
                           this.module.copy();
                           break;
                        case "Paste":
                           this.module.paste();
                           break;
                        default:
                           throw new IllegalStateException("Unknown crosshair editor action");
                     }

                     return true;
                  }
               }

               return super.mouseClicked(event, doubleClick);
            }

            this.module.rememberEdit();
            this.gap.setRaw(this.gap.getValue() + this.gap.getStep());
         }

         return true;
      }
   }

   private static boolean inside(MouseButtonEvent event, int x, int y, int w, int h) {
      return event.x() >= (double)x && event.x() < (double)(x + w) && event.y() >= (double)y && event.y() < (double)(y + h);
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
