package dev.octoclient.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

/** Gives every main-menu screen its own custom picture (with the main menu picture as fallback). */
public final class MainScreenBackgrounds {
   private MainScreenBackgrounds() {
   }

   public static String imageKey(Screen screen) {
      if (screen == null) {
         return null;
      }

      Minecraft client = Minecraft.getInstance();
      if (screen instanceof ConnectScreen || screen instanceof LevelLoadingScreen) {
         return CustomMenuImage.MULTIPLAYER_MENU;
      }

      if (client.level != null) {
         return null;
      }

      if (screen instanceof TitleScreen) {
         return CustomMenuImage.MAIN_MENU;
      }

      String name = screen.getClass().getName();
      String simple = screen.getClass().getSimpleName();
      if (name.startsWith("dev.purxiy.")
         || name.startsWith("dev.octoclient.")
         || name.contains("OneConfig")
         || name.startsWith("com.terraformersmc.modmenu")
         || name.contains("Splash")
         || name.contains("Disconnected")
         || name.contains("Error")
         || name.contains("Death")
         || name.contains("Chat")
         || name.contains("Toast")) {
         return null;
      }

      if (simple.contains("SelectWorld")
         || simple.contains("CreateWorld")
         || simple.contains("EditWorld")
         || simple.contains("WorldList")
         || simple.contains("Experiments")
         || simple.contains("DataPack")
         || name.contains("worldselection")) {
         return CustomMenuImage.SINGLEPLAYER_MENU;
      }

      if (simple.contains("Multiplayer") || simple.contains("Server") || simple.contains("Realms")) {
         return CustomMenuImage.MULTIPLAYER_MENU;
      }

      if (name.contains(".options.")
         || simple.contains("Options")
         || simple.contains("Settings")
         || simple.contains("Controls")
         || simple.contains("KeyBinds")
         || simple.contains("Language")
         || simple.startsWith("ModMenu")) {
         return CustomMenuImage.OPTIONS_MENU;
      }

      if (name.startsWith("net.minecraft.client.gui.screens.")) {
         return CustomMenuImage.MAIN_MENU;
      }

      return null;
   }

   public static boolean draw(GuiGraphicsExtractor gfx, Screen screen) {
      String key = imageKey(screen);
      if (key == null) {
         return false;
      }

      int width = screen.width;
      int height = screen.height;
      if (!CustomMenuImage.draw(gfx, key, width, height)) {
         return false;
      }

      gfx.fill(0, 0, width, height, screen instanceof TitleScreen ? 0x33000000 : 0x55000000);
      return true;
   }
}
