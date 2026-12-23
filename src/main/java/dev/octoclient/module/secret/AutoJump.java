package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import net.minecraft.client.Minecraft;

public class AutoJump extends Module implements Module.Tickable {
   public AutoJump() {
      super("Auto Jump", "Jump automatically while moving forward", 'J');
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null
         && client.level != null
         && client.gui.screen() == null
         && client.options.keyUp.isDown()
         && !client.player.isPassenger()
         && client.player.onGround()) {
         client.player.jumpFromGround();
      }
   }
}
