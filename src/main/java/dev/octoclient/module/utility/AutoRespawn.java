package dev.octoclient.module.utility;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;

public class AutoRespawn extends Module implements Module.Tickable {
   private final NumberSetting delay = new NumberSetting("Delay", "Ticks to wait before respawning", 20.0, 0.0, 100.0, 1.0);
   private final BooleanSetting closeScreen = new BooleanSetting("Close Screen", "Dismiss the death screen too", true);
   private int counter;
   private boolean fired;

   public AutoRespawn() {
      super("Auto Respawn", "Respawns without clicking", 'R');
      this.addSetting(this.delay);
      this.addSetting(this.closeScreen);
   }

   @Override
   protected void onEnable() {
      this.counter = 0;
      this.fired = false;
   }

   @Override
   public void onTick(Minecraft client) {
      if (!(client.gui.screen() instanceof DeathScreen)) {
         this.counter = 0;
         this.fired = false;
      } else if (!this.fired && client.player != null) {
         if (this.counter++ >= this.delay.getInt()) {
            this.fired = true;
            client.player.respawn();
            if (this.closeScreen.isEnabled()) {
               client.setScreenAndShow(null);
            }
         }
      }
   }
}
