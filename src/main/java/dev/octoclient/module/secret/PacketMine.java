package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;

public class PacketMine extends Module implements Module.Tickable {
   private final NumberSetting range = new NumberSetting("range", "Maximum distance to the clicked block.", 5.0, 1.0, 8.0, 0.5);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between start and finish.", 6.0, 1.0, 40.0, 1.0);
   private final BooleanSetting autoTool = new BooleanSetting("auto-tool", "Switches to the right tool first.", true);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Looks at the block.", true);
   private final HotbarSwap swap = new HotbarSwap();
   private BlockPos target;
   private int timer;

   public PacketMine() {
      super("PacketMine", "Splits block breaking into a start and a finish packet.", 'P');
      this.addSetting(this.range);
      this.addSetting(this.delay);
      this.addSetting(this.autoTool);
      this.addSetting(this.rotate);
   }

   @Override
   protected void onDisable() {
      this.swap.release(Minecraft.getInstance(), false);
      this.target = null;
      this.timer = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null) {
         this.swap.respectManualChoice(client);
         if (this.target != null) {
            if (client.level.getBlockState(this.target).isAir()) {
               this.target = null;
               this.timer = 0;
            } else if (this.timer > 0) {
               this.timer--;
            } else {
               if (this.rotate.isEnabled()) {
                  AuraUtil.lookAt(client.player, this.target);
               }

               client.gameMode.destroyBlock(this.target);
               client.player.swing(InteractionHand.MAIN_HAND, false);
               this.target = null;
            }
         } else if (client.options.keyAttack.isDown() && client.hitResult instanceof BlockHitResult hit) {
            BlockPos var4 = hit.getBlockPos();
            if (!(
               client.player.distanceToSqr((double)var4.getX() + 0.5, (double)var4.getY() + 0.5, (double)var4.getZ() + 0.5)
                  > this.range.getValue() * this.range.getValue()
            )) {
               if (this.autoTool.isEnabled()) {
                  this.swap.ensure(client, stack -> AuraUtil.pathOf(stack).contains("pickaxe"));
               }

               if (this.rotate.isEnabled()) {
                  AuraUtil.lookAt(client.player, var4);
               }

               client.gameMode.startDestroyBlock(var4, hit.getDirection() == null ? Direction.UP : hit.getDirection());
               this.target = var4.immutable();
               this.timer = Math.max(1, this.delay.getInt());
            }
         }
      }
   }
}
