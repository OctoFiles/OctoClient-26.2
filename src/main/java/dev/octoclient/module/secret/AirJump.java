package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import net.minecraft.client.Minecraft;

public class AirJump extends Module implements Module.Tickable {
   private final BooleanSetting maintainLevel = new BooleanSetting("maintain-level", "Maintains your current Y level when holding the jump key.", false);
   private int level;
   private boolean jumpWasDown;
   private boolean shiftWasDown;

   public AirJump() {
      super("AirJump", "Lets you jump in the air.", 'J');
      this.addSetting(this.maintainLevel);
   }

   @Override
   protected void onEnable() {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null) {
         this.level = client.player.blockPosition().getY();
      }
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null) {
         boolean jumpDown = client.options.keyJump.isDown();
         boolean shiftDown = client.options.keyShift.isDown();
         if (shiftDown && !this.shiftWasDown) {
            this.level--;
         }

         this.shiftWasDown = shiftDown;
         if (client.player.onGround()) {
            this.jumpWasDown = jumpDown;
         } else {
            if (jumpDown && !this.jumpWasDown) {
               this.level = client.player.blockPosition().getY();
               client.player.jumpFromGround();
            } else if (this.maintainLevel.isEnabled() && jumpDown && client.player.blockPosition().getY() == this.level) {
               client.player.jumpFromGround();
            }

            this.jumpWasDown = jumpDown;
         }
      }
   }
}
