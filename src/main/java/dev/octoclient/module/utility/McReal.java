package dev.octoclient.module.utility;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.module.Module;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.TextSetting;
import dev.octoclient.ui.McRealScreen;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

public class McReal extends Module implements Module.Tickable {
   private final TextSetting folder = new TextSetting("Screenshot Folder", "Subfolder under screenshots to browse", "OctoClient", 32);
   private final KeybindSetting openKey = new KeybindSetting("Open Gallery Key", "Open the local screenshot gallery", 77);
   private boolean wasDown;

   public McReal() {
      super("McReal", "Browse and open your local screenshots", 'M');
      this.addSetting(this.folder);
      this.addSetting(this.openKey);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.gui.screen() == null && this.openKey.getKeyCode() != 0) {
         boolean down = InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), this.openKey.getKeyCode());
         if (down && !this.wasDown) {
            client.setScreenAndShow(new McRealScreen(this.screenshotFolder()));
         }

         this.wasDown = down;
      } else {
         this.wasDown = false;
      }
   }

   private Path screenshotFolder() {
      String safeName = this.folder.getValue().replaceAll("[^A-Za-z0-9_-]", "");
      if (safeName.isBlank()) {
         safeName = "OctoClient";
      }

      return FabricLoader.getInstance().getGameDir().resolve("screenshots").resolve(safeName);
   }
}
