package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;

public class AntiAfk extends Module implements Module.Tickable {
   private final NumberSetting interval = new NumberSetting("Interval", "Seconds between idle jumps", 60.0, 10.0, 300.0, 5.0);
   private int ticks;

   public AntiAfk() {
      super("Anti AFK", "Periodically jump while standing still", 'A');
      this.addSetting(this.interval);
   }

   @Override
   protected void onEnable() {
      this.ticks = 0;
   }

   @Override
   protected void onDisable() {
      this.ticks = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player == null || client.level == null || client.gui.screen() != null) {
         this.ticks = 0;
      } else if (!client.player.isPassenger()
         && client.player.onGround()
         && !client.options.keyUp.isDown()
         && !client.options.keyDown.isDown()
         && !client.options.keyLeft.isDown()
         && !client.options.keyRight.isDown()) {
         if (++this.ticks >= this.interval.getInt() * 20) {
            client.player.jumpFromGround();
            this.ticks = 0;
         }
      } else {
         this.ticks = 0;
      }
   }
}
