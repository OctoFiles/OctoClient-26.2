package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

public class Tower extends Module implements Module.Tickable {
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between placements.", 1.0, 0.0, 10.0, 1.0);
   private final BooleanSetting autoJump = new BooleanSetting("auto-jump", "Jumps automatically while the use key is held.", true);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Looks straight down while placing.", false);
   private final BooleanSetting onlyOnGround = new BooleanSetting("only-on-ground", "Only places while standing.", false);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;
   private boolean jumped;

   public Tower() {
      super("Tower", "Builds a tower straight up.", 'T');
      this.addSetting(this.delay);
      this.addSetting(this.autoJump);
      this.addSetting(this.rotate);
      this.addSetting(this.onlyOnGround);
   }

   @Override
   protected void onDisable() {
      this.swap.release(Minecraft.getInstance(), false);
      this.timer = 0;
      this.jumped = false;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null) {
         this.swap.respectManualChoice(client);
         if (this.timer > 0) {
            this.timer--;
         } else {
            boolean jumping = client.player.getDeltaMovement().y > 0.0 || !client.player.onGround();
            boolean place = client.options.keyUse.isDown() || this.autoJump.isEnabled() && jumping;
            if (!place) {
               this.jumped = false;
            } else if (!this.onlyOnGround.isEnabled() || client.player.onGround()) {
               if (this.autoJump.isEnabled() && client.player.onGround() && !this.jumped) {
                  client.player.setDeltaMovement(client.player.getDeltaMovement().x, 0.42, client.player.getDeltaMovement().z);
                  this.jumped = true;
               }

               boolean holdingBlock = this.swap.ensure(client, stack -> stack.getItem() instanceof BlockItem);
               if (holdingBlock) {
                  BlockPos feet = client.player.blockPosition();
                  BlockPos target = feet.below();
                  if (!AuraUtil.replaceable(client.level, target)) {
                     target = feet.below(2);
                  }

                  if (AuraUtil.replaceable(client.level, target)) {
                     if (this.rotate.isEnabled()) {
                        client.player.setXRot(90.0F);
                        client.player.setYRot(0.0F);
                     }

                     boolean placed = AuraUtil.placeOn(client, target, Direction.UP);
                     if (placed) {
                        ItemStack held = client.player.getMainHandItem();
                        client.player.swing(InteractionHand.MAIN_HAND, false);
                        this.timer = Math.max(0, this.delay.getInt());
                     }
                  }
               }
            }
         }
      }
   }
}
