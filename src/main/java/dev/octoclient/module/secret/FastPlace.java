package dev.octoclient.module.secret;

import dev.octoclient.mixin.MinecraftAccessor;
import dev.octoclient.module.Module;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;

public class FastPlace extends Module implements Module.Tickable {
   private final NumberSetting delay = new NumberSetting("Delay", "Ticks to wait between uses (vanilla is 4)", 0.0, 0.0, 4.0, 1.0);

   public FastPlace() {
      super("Fast Place", "Reduce the delay between placing blocks and using items", 'P');
      this.addSetting(this.delay);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gui.screen() == null && client.options.keyUse.isDown()) {
         ((MinecraftAccessor)client).octoclient$setRightClickDelay(this.delay.getInt());
      }
   }
}
