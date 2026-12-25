package dev.octoclient.menu;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.integration.oneconfig.ModuleCardTooltip;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.Setting;
import dev.octoclient.module.setting.TextSetting;
import dev.octoclient.module.settings.ClientSettings;
import dev.octoclient.util.Draw;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public final class ModuleSettingsAccordion {
   private static final int PANEL_WIDTH = 250;
   private static final int HEADER_HEIGHT = 25;
   private static final int ROW_HEIGHT = 21;
   private static String displayedModule;
   private static int panelX;
   private static int panelY;
   private static int panelHeight;
   private static int visibleRows;
   private static KeybindSetting pendingKeybind;
   private static TextSetting pendingText;

   private ModuleSettingsAccordion() {
   }

   public static void render(GuiGraphicsExtractor gfx, Screen screen, int mouseX, int mouseY) {
      if (ClientSettings.popupSettingsEnabled()) {
         return;
      }

      OctoMenuState state = OctoMenuState.INSTANCE;
      String moduleName = state.getSettingsModule();
      if (moduleName == null) {
         displayedModule = null;
         pendingKeybind = null;
         pendingText = null;
         return;
      }

      Module module = state.getSettingsModuleRef();
      if (module == null) {
         module = ModuleManager.get().byName(moduleName).orElse(null);
      }
      if (module == null) {
         return;
      }

      if (!moduleName.equals(displayedModule)) {
         displayedModule = moduleName;
         pendingKeybind = null;
         pendingText = null;
      }

      List<Setting<?>> settings = module.getSettings();
      int maxHeight = Math.max(HEADER_HEIGHT + ROW_HEIGHT, screen.height - 24);
      visibleRows = Math.max(1, Math.min(settings.size(), (maxHeight - HEADER_HEIGHT) / ROW_HEIGHT));
      panelHeight = HEADER_HEIGHT + visibleRows * ROW_HEIGHT;

      float scale = (float)Minecraft.getInstance().getWindow().getGuiScale();
      float[] bounds = ModuleCardTooltip.bounds(moduleName);
      if (bounds == null) {
         panelX = Math.max(8, screen.width - PANEL_WIDTH - 8);
         panelY = 48;
      } else {
         panelX = Math.max(8, Math.min(screen.width - PANEL_WIDTH - 8, (int)(bounds[0] / scale)));
         int cardBottom = (int)(bounds[3] / scale);
         panelY = cardBottom + 4;
         if (panelY + panelHeight > screen.height - 8) {
            panelY = Math.max(8, (int)(bounds[1] / scale) - panelHeight - 4);
         }
      }

      Draw.roundedRect(gfx, panelX, panelY, PANEL_WIDTH, panelHeight, 9, 0xF0181A20);
      Draw.roundedOutline(gfx, panelX, panelY, PANEL_WIDTH, panelHeight, 9, 0x667F8798);
      var font = Minecraft.getInstance().font;
      gfx.text(font, Component.literal(module.getName()), panelX + 8, panelY + 8, -1);
      gfx.text(font, Component.literal("×"), panelX + PANEL_WIDTH - 15, panelY + 7, -1);

      int end = Math.min(settings.size(), visibleRows);
      for (int index = 0; index < end; index++) {
         Setting<?> setting = settings.get(index);
         int rowY = panelY + HEADER_HEIGHT + index * ROW_HEIGHT;
         if (mouseX >= panelX && mouseX < panelX + PANEL_WIDTH && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT) {
            gfx.fill(panelX + 3, rowY, panelX + PANEL_WIDTH - 3, rowY + ROW_HEIGHT, 0x443F4554);
            if (ClientSettings.tooltipsEnabled() && setting.getDescription() != null && !setting.getDescription().isBlank()) {
               gfx.setTooltipForNextFrame(Component.literal(setting.getDescription()), mouseX, mouseY);
            }
         }

         String name = trim(font, setting.getName(), 130);
         String value = trim(font, settingValue(setting), 95);
         gfx.text(font, Component.literal(name), panelX + 8, rowY + 6, 0xFFE5E7EB);
         int valueX = panelX + PANEL_WIDTH - 8 - font.width(value);
         gfx.text(font, Component.literal(value), valueX, rowY + 6, 0xFFB7C0D0);
      }
   }

   private static boolean mouseClickedPanel(double mouseX, double mouseY, int button) {
      String moduleName = OctoMenuState.INSTANCE.getSettingsModule();
      if (ClientSettings.popupSettingsEnabled() || moduleName == null) {
         return false;
      }
      if (!moduleName.equals(displayedModule)) {
         return false;
      }
      if (mouseX < panelX || mouseX >= panelX + PANEL_WIDTH || mouseY < panelY || mouseY >= panelY + panelHeight) {
         return false;
      }

      if (mouseY < panelY + HEADER_HEIGHT && mouseX >= panelX + PANEL_WIDTH - 24) {
         OctoMenuState.closeModuleSettings();
         pendingKeybind = null;
         pendingText = null;
         ConfigManager.save();
         return true;
      }
      if (mouseY < panelY + HEADER_HEIGHT) {
         return true;
      }

      Module module = OctoMenuState.INSTANCE.getSettingsModuleRef();
      if (module == null) {
         module = ModuleManager.get().byName(moduleName).orElse(null);
      }
      if (module == null) {
         return true;
      }

      int index = (int)(mouseY - panelY - HEADER_HEIGHT) / ROW_HEIGHT;
      if (index < 0 || index >= Math.min(module.getSettings().size(), visibleRows)) {
         return true;
      }

      Setting<?> setting = module.getSettings().get(index);
      if (setting instanceof BooleanSetting flag) {
         flag.toggle();
      } else if (setting instanceof ModeSetting mode) {
         if (button == 1) {
            List<String> options = mode.getOptions();
            int current = options.indexOf(mode.getValue());
            mode.select(options.get(Math.floorMod(current - 1, options.size())));
         } else {
            mode.cycle();
         }
      } else if (setting instanceof NumberSetting number) {
         double delta = mouseX < panelX + PANEL_WIDTH * 0.58 ? -number.getStep() : number.getStep();
         number.setRaw(number.getSnapped() + delta);
      } else if (setting instanceof ColorSetting color) {
         if (button == 1) {
            color.reset();
         } else {
            int[] palette = new int[]{
               0xFF7F5AF0, 0xFF2CB67D, 0xFF7BD389, 0xFFE53170, 0xFFFF8906,
               0xFF00B4D8, 0xFFF72585, 0xFFB5E48C, 0xFFFFFFFF, 0xFF9D4EDD
            };
            int current = color.getRgb() | 0xFF000000;
            int next = 0;
            for (int i = 0; i < palette.length; i++) {
               if (palette[i] == current) {
                  next = (i + 1) % palette.length;
                  break;
               }
               next = (i + 1) % palette.length;
            }
            color.setValue(palette[next]);
         }
      } else if (setting instanceof ActionSetting action) {
         action.activate();
      } else if (setting instanceof KeybindSetting keybind) {
         pendingKeybind = keybind;
         pendingText = null;
      } else if (setting instanceof TextSetting text) {
         pendingText = text;
         pendingKeybind = null;
      }

      ConfigManager.save();
      return true;
   }

   public static boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (pendingKeybind != null) {
         int mouseKey = dev.octoclient.util.KeyState.mouseCode(button);
         if (mouseKey != 0) {
            pendingKeybind.setValue(Integer.valueOf(mouseKey));
            pendingKeybind = null;
            ConfigManager.save();
         }
         return true;
      }
      return mouseClickedPanel(mouseX, mouseY, button);
   }

   public static boolean keyPressed(KeyEvent event) {
      if (pendingText != null) {
         if (event.key() == 256 || event.key() == 257) {
            pendingText = null;
            ConfigManager.save();
            return true;
         }
         if (event.key() == 259) {
            String value = pendingText.getValue();
            if (!value.isEmpty()) {
               int end = value.offsetByCodePoints(value.length(), -1);
               pendingText.setValue(value.substring(0, end));
               ConfigManager.save();
            }
            return true;
         }
         return true;
      }

      if (pendingKeybind == null) {
         return false;
      }
      if (event.key() == 256) {
         pendingKeybind = null;
         return true;
      }

      pendingKeybind.setValue(event.key());
      pendingKeybind = null;
      ConfigManager.save();
      return true;
   }

   public static boolean charTyped(CharacterEvent event) {
      if (pendingText == null) {
         return false;
      }

      String value = event.codepointAsString();
      if (value != null && !value.isEmpty() && !value.codePoints().anyMatch(Character::isISOControl)
         && pendingText.getValue().length() < pendingText.getMaxLength()) {
         pendingText.setValue(pendingText.getValue() + value);
         ConfigManager.save();
      }
      return true;
   }

   public static void onMenuClosed() {
      displayedModule = null;
      pendingKeybind = null;
      pendingText = null;
   }

   private static String settingValue(Setting<?> setting) {
      if (setting instanceof BooleanSetting flag) {
         return flag.isEnabled() ? "On" : "Off";
      } else if (setting instanceof ModeSetting mode) {
         return String.valueOf(mode.getValue());
      } else if (setting instanceof NumberSetting number) {
         return String.valueOf(Math.round(number.getSnapped() * 100.0) / 100.0);
      } else if (setting instanceof ColorSetting color) {
         return String.format("#%06X", color.getRgb());
      } else if (setting instanceof KeybindSetting keybind) {
         return pendingKeybind == keybind ? "Press key…" : keybind.getDisplayName();
      } else if (setting instanceof TextSetting text) {
         String value = text.getValue() == null || text.getValue().isBlank() ? "(empty)" : text.getValue();
         return pendingText == text ? value + "…" : value;
      } else if (setting instanceof ActionSetting action) {
         return String.valueOf(action.getValue());
      }

      return String.valueOf(setting.getValue());
   }

   private static String trim(net.minecraft.client.gui.Font font, String value, int width) {
      String result = value == null ? "" : value;
      while (!result.isEmpty() && font.width(result) > width) {
         result = result.substring(0, result.length() - 1);
      }
      return result;
   }
}
