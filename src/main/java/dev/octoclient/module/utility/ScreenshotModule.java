package dev.octoclient.module.utility;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.module.Module;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.TextSetting;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.Component;

public class ScreenshotModule extends Module implements Module.Tickable {
   private final KeybindSetting screenshotKey = new KeybindSetting("Screenshot Key", "Capture a screenshot", 301);
   private final TextSetting folderName = new TextSetting("Folder", "Subfolder under screenshots", "OctoClient", 32);
   private boolean wasDown;

   public ScreenshotModule() {
      super("Screenshot", "Capture and organize high-resolution screenshots", 'S');
      this.addSetting(this.screenshotKey);
      this.addSetting(this.folderName);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.gui.screen() == null && client.player != null && this.screenshotKey.getKeyCode() != 0) {
         boolean down = InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), this.screenshotKey.getKeyCode());
         if (down && !this.wasDown) {
            Path folder = this.screenshotDirectory();

            try {
               Files.createDirectories(folder);
            } catch (IOException var5) {
               System.err.println("[OctoClient] Could not create screenshot folder: " + var5.getMessage());
               if (client.player != null) {
                  client.player.sendSystemMessage(Component.literal("Screenshot folder could not be created"));
               }

               this.wasDown = down;
               return;
            }

            Screenshot.grab(folder.toFile(), "OctoClient", client.gameRenderer.mainRenderTarget(), 1, message -> {
               if (client.player != null) {
                  client.player.sendSystemMessage(message);
               }
            });
         }

         this.wasDown = down;
      } else {
         this.wasDown = false;
      }
   }

   private Path screenshotDirectory() {
      String safeName = this.folderName.getValue().replaceAll("[^A-Za-z0-9_-]", "");
      if (safeName.isBlank()) {
         safeName = "OctoClient";
      }

      return FabricLoader.getInstance().getGameDir().resolve("screenshots").resolve(safeName);
   }
}
