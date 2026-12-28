package dev.octoclient.perf;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;

/**
 * Keeps the game cheap while a pause-like menu (Escape menu, client menu) is open:
 * drops the frame rate to 60 and lowers the full-screen menu blur. The user's values come back when the menu closes.
 */
public final class MenuPerformance {
   private static final int MENU_FPS_LIMIT = 60;
   private static final int MENU_BLUR_LIMIT = 2;
   private static int savedFps = -1;
   private static int savedBlur = -1;

   private MenuPerformance() {
   }

   public static void tick(Minecraft client) {
      if (client == null) {
         return;
      }

      Options options = client.options;
      if (options == null) {
         return;
      }

      try {
         Screen screen = client.gui.screen();
         boolean menuOpen = client.level != null && screen != null && screen.isPauseScreen();
         if (menuOpen) {
            int fps = options.framerateLimit().get();
            if (savedFps < 0) {
               savedFps = fps;
               savedBlur = options.menuBackgroundBlurriness().get();
            }

            int targetFps = fps > 0 && fps < MENU_FPS_LIMIT ? fps : MENU_FPS_LIMIT;
            if (fps != targetFps) {
               options.framerateLimit().set(targetFps);
            }

            if (options.menuBackgroundBlurriness().get() > MENU_BLUR_LIMIT) {
               options.menuBackgroundBlurriness().set(MENU_BLUR_LIMIT);
            }
         } else if (savedFps >= 0) {
            options.framerateLimit().set(savedFps < 0 ? MENU_FPS_LIMIT : savedFps);
            options.menuBackgroundBlurriness().set(savedBlur);
            savedFps = -1;
            savedBlur = -1;
         }
      } catch (Throwable error) {
         savedFps = -1;
         savedBlur = -1;
      }
   }
}
