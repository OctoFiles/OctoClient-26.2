package dev.octoclient.integration.oneconfig;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.hud.HudModule;
import dev.octoclient.module.setting.NumberSetting;
import java.nio.DoubleBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.BufferUtils;

public final class OctoHudEditor {
   private static final String EDITOR_SCREEN = "org.polyfrost.oneconfig.internal.ui.compose.impls.HudEditorUIScreen";
   private static final int SAVE_DELAY_TICKS = 20;
   private static final double FACTOR = 1.08;
   private static final DoubleBuffer CURSOR_X = BufferUtils.createDoubleBuffer(1);
   private static final DoubleBuffer CURSOR_Y = BufferUtils.createDoubleBuffer(1);
   private static int saveTicks = -1;
   private static Class<?> editorType;

   private OctoHudEditor() {
   }

   public static boolean isEditing() {
      Minecraft minecraft = Minecraft.getInstance();
      Screen screen = minecraft != null && minecraft.gui != null ? minecraft.gui.screen() : null;
      if (screen == null) {
         return false;
      } else {
         try {
            if (editorType == null) {
               editorType = Class.forName("org.polyfrost.oneconfig.internal.ui.compose.impls.HudEditorUIScreen");
            }

            return editorType.isInstance(screen);
         } catch (Throwable var3) {
            return false;
         }
      }
   }

   public static boolean onScroll(double vertical) {
      if (vertical != 0.0 && isEditing()) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.getWindow() != null) {
            long window = minecraft.getWindow().handle();
            CURSOR_X.clear();
            CURSOR_Y.clear();
            double scale = Math.max(1.0, (double)minecraft.getWindow().getGuiScale());
            double x = minecraft.mouseHandler.xpos() / scale;
            double y = minecraft.mouseHandler.ypos() / scale;

            for (HudModule module : ModuleManager.get().getHudModules()) {
               float width = module.width;
               float height = module.height;
               if (!(width <= 0.0F)
                  && !(height <= 0.0F)
                  && !(x < (double)module.x)
                  && !(x > (double)(module.x + width))
                  && !(y < (double)module.y)
                  && !(y > (double)(module.y + height))) {
                  NumberSetting size = module.sizeSetting();
                  double next = size.getSnapped() * (vertical > 0.0 ? 1.08 : 0.9259259259259258);
                  next = Math.max(size.getMin(), Math.min(size.getMax(), next));
                  if (Math.abs(next - size.getSnapped()) < 1.0E-4) {
                     return true;
                  }

                  size.setRaw(next);
                  saveTicks = 20;
                  return true;
               }
            }

            return false;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void tick() {
      if (saveTicks >= 0) {
         if (--saveTicks <= 0) {
            saveTicks = -1;

            try {
               ConfigManager.save();
            } catch (Throwable var1) {
               System.err.println("[OctoClient] could not save the HUD scale: " + var1);
            }
         }
      }
   }
}
