package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public class Spider extends Module implements Module.Tickable {
   private final NumberSetting climbSpeed = new NumberSetting("climb-speed", "The speed you go up blocks.", 0.2, 0.0, 5.0, 0.01);

   public Spider() {
      super("Spider", "Allows you to climb walls like a spider.", 'S');
      this.addSetting(this.climbSpeed);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null) {
         if (client.player.horizontalCollision) {
            Vec3 delta = client.player.getDeltaMovement();
            if (!(delta.y >= 0.2)) {
               client.player.setDeltaMovement(delta.x, this.climbSpeed.getValue(), delta.z);
            }
         }
      }
   }
}
