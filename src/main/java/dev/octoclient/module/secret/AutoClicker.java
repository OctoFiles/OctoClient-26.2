package dev.octoclient.module.secret;

import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class AutoClicker extends Module implements Module.Tickable {
   private final BooleanSetting whileInScreens = new BooleanSetting("while-in-screens", "Clicks while a screen is open.", true);
   private final ModeSetting modeLeft = new ModeSetting("mode-left", "The clicking mode for the left button.", "Press", List.of("Press", "Hold"));
   private final NumberSetting delayLeft = new NumberSetting("delay-left", "The delay between left clicks, in ticks.", 2.0, 0.0, 20.0, 1.0);
   private final ModeSetting modeRight = new ModeSetting("mode-right", "The clicking mode for the right button.", "Press", List.of("Press", "Hold"));
   private final NumberSetting delayRight = new NumberSetting("delay-right", "The delay between right clicks, in ticks.", 2.0, 0.0, 20.0, 1.0);
   private int leftTimer;
   private int rightTimer;

   public AutoClicker() {
      super("AutoClicker", "Clicks automatically while the buttons are held.", 'A');
      this.addSetting(this.whileInScreens);
      this.addSetting(this.modeLeft);
      this.addSetting(this.delayLeft);
      this.addSetting(this.modeRight);
      this.addSetting(this.delayRight);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.options != null) {
         if (this.whileInScreens.isEnabled() || client.gui.screen() == null) {
            this.leftTimer = Math.max(0, this.leftTimer - 1);
            this.rightTimer = Math.max(0, this.rightTimer - 1);
            if (client.options.keyAttack.isDown() && this.leftTimer <= 0) {
               KeyMapping.click(Type.MOUSE.getOrCreate(0));
               this.leftTimer = this.delayLeft.getInt();
            }

            if (client.options.keyUse.isDown() && this.rightTimer <= 0) {
               KeyMapping.click(Type.MOUSE.getOrCreate(1));
               this.rightTimer = this.delayRight.getInt();
            }
         }
      }
   }
}
