package dev.octoclient.perf;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;

/**
 * Keeps the game cheap while a pause-like menu (Escape menu, client menu) is open:
 * lowers the full-screen menu blur. The user's blur value comes back when the menu closes.
 * The frame rate limit is left alone so other FPS limiters (Dynamic FPS, user setting) are never fought over.
 */
public final class MenuPerformance {
   private static final int MENU_BLUR_LIMIT = 2;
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
            if (savedBlur < 0) {
               savedBlur = options.menuBackgroundBlurriness().get();
            }

            if (options.menuBackgroundBlurriness().get() > MENU_BLUR_LIMIT) {
               options.menuBackgroundBlurriness().set(MENU_BLUR_LIMIT);
            }
         } else if (savedBlur >= 0) {
            options.menuBackgroundBlurriness().set(savedBlur);
            savedBlur = -1;
         }
      } catch (Throwable error) {
         savedBlur = -1;
      }
   }
}
