package dev.octoclient.module.secret;

import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.phys.Vec3;

public class InventoryMove extends Module implements Module.Tickable {
   private final NumberSetting speed = new NumberSetting("speed", "Movement speed applied while the inventory is open.", 0.22, 0.05, 0.6, 0.01);
   private final BooleanSetting sprint = new BooleanSetting("sprint", "Applies sprint speed while moving.", true);
   private final BooleanSetting jump = new BooleanSetting("jump", "Allows jumping from the inventory with the jump key.", true);
   private final BooleanSetting onlyContainers = new BooleanSetting("only-containers", "Only works for container screens, not every menu.", true);

   public InventoryMove() {
      super("InventoryMove", "Lets you walk while the inventory is open.", 'I');
      this.addSetting(this.speed);
      this.addSetting(this.sprint);
      this.addSetting(this.jump);
      this.addSetting(this.onlyContainers);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.getWindow() != null) {
         boolean container = client.gui.screen() instanceof AbstractContainerScreen;
         boolean applies = this.onlyContainers.isEnabled() ? container : client.gui.screen() != null;
         if (applies) {
            long window = client.getWindow().handle();
            boolean forward = key(window, 87);
            boolean back = key(window, 83);
            boolean left = key(window, 65);
            boolean right = key(window, 68);
            double f = (double)((forward ? 1 : 0) - (back ? 1 : 0));
            double s = (double)((left ? 1 : 0) - (right ? 1 : 0));
            if (f != 0.0 || s != 0.0) {
               double yaw = Math.toRadians((double)client.player.getYRot());
               double dx = -Math.sin(yaw) * f + Math.cos(yaw) * s;
               double dz = Math.cos(yaw) * f + Math.sin(yaw) * s;
               double length = Math.sqrt(dx * dx + dz * dz);
               if (length != 0.0) {
                  double value = this.speed.getValue() * (this.sprint.isEnabled() ? 1.3 : 1.0);
                  Vec3 current = client.player.getDeltaMovement();
                  client.player.setDeltaMovement(dx / length * value, current.y, dz / length * value);
                  if (this.jump.isEnabled() && key(window, 32) && client.player.onGround()) {
                     client.player.setDeltaMovement(client.player.getDeltaMovement().x, 0.42, client.player.getDeltaMovement().z);
                  }
               }
            }
         }
      }
   }

   private static boolean key(long window, int key) {
      return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key);
   }
}
