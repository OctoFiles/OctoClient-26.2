package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;

public class TimeChanger extends Module implements Module.Tickable {
   private final NumberSetting time = new NumberSetting("Time", "Time of day from 0 to 24000 ticks", 6000.0, 0.0, 24000.0, 100.0);

   public TimeChanger() {
      super("Time Changer", "Set the time of day locally", 'T');
      this.addSetting(this.time);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.level != null) {
         client.level.setTimeFromServer((long)this.time.getInt());
      }
   }
}
