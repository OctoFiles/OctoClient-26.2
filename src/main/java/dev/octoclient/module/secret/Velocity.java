package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.world.phys.Vec3;

public class Velocity extends Module implements Module.Tickable {
   private static Velocity instance;
   private final BooleanSetting knockback = new BooleanSetting("knockback", "Modifies the amount of knockback you take from attacks.", true);
   private final NumberSetting knockbackHorizontal = new NumberSetting(
      "knockback-horizontal", "How much horizontal knockback you will take.", 0.0, 0.0, 1.0, 0.05
   );
   private final NumberSetting knockbackVertical = new NumberSetting("knockback-vertical", "How much vertical knockback you will take.", 0.0, 0.0, 1.0, 0.05);
   private final BooleanSetting sinking = new BooleanSetting("sinking", "Prevents you from sinking in liquids.", false);

   public Velocity() {
      super("Velocity", "Prevents you from being moved by external forces.", 'V');
      this.addSetting(this.knockback);
      this.addSetting(this.knockbackHorizontal);
      this.addSetting(this.knockbackVertical);
      this.addSetting(this.sinking);
      instance = this;
   }

   @Override
   public void onTick(Minecraft client) {
      if (this.sinking.isEnabled() && client.player != null && client.options != null) {
         if (!client.options.keyJump.isDown() && !client.options.keyShift.isDown()) {
            LocalPlayer player = client.player;
            if ((player.isInWater() || player.isInLava()) && player.getDeltaMovement().y < 0.0) {
               Vec3 delta = player.getDeltaMovement();
               player.setDeltaMovement(delta.x, 0.0, delta.z);
            }
         }
      }
   }

   public static boolean handle(ClientboundSetEntityMotionPacket packet, LocalPlayer player) {
      Velocity module = instance;
      if (module != null && module.isEnabled() && player != null && packet.id() == player.getId() && module.knockback.isEnabled()) {
         Vec3 current = player.getDeltaMovement();
         Vec3 movement = packet.movement();
         double x = (movement.x - current.x) * (double)module.knockbackHorizontal.getFloat() + current.x;
         double y = (movement.y - current.y) * (double)module.knockbackVertical.getFloat() + current.y;
         double z = (movement.z - current.z) * (double)module.knockbackHorizontal.getFloat() + current.z;
         player.setDeltaMovement(x, y, z);
         return true;
      } else {
         return false;
      }
   }
}
