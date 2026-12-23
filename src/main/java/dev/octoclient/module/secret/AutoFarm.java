package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

public class AutoFarm extends Module implements Module.Tickable {
   private final NumberSetting range = new NumberSetting("range", "Farm radius.", 4.0, 1.0, 8.0, 0.5);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between actions.", 2.0, 0.0, 20.0, 1.0);
   private final BooleanSetting harvest = new BooleanSetting("harvest", "Harvests mature crops.", true);
   private final BooleanSetting replant = new BooleanSetting("replant", "Plants a seed on empty farmland.", true);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Looks at the crop being harvested.", true);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;
   private BlockPos target;
   private boolean planting;

   public AutoFarm() {
      super("AutoFarm", "Harvests and replants crops automatically.", 'F');
      this.addSetting(this.range);
      this.addSetting(this.delay);
      this.addSetting(this.harvest);
      this.addSetting(this.replant);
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
         if (this.timer > 0) {
            this.timer--;
         } else if (this.planting && this.target != null) {
            if (this.swap.ensure(client, AutoFarm::isSeed)) {
               AuraUtil.lookAt(client.player, this.target);
               AuraUtil.useOn(client, this.target);
               client.player.swing(InteractionHand.MAIN_HAND, false);
            }

            this.planting = false;
            this.target = null;
            this.timer = Math.max(0, this.delay.getInt());
         } else {
            this.target = this.find(client);
            if (this.target != null) {
               if (this.rotate.isEnabled()) {
                  AuraUtil.lookAt(client.player, this.target);
               }

               client.gameMode.destroyBlock(this.target);
               client.player.swing(InteractionHand.MAIN_HAND, false);
               if (this.replant.isEnabled() && client.player.getInventory().countItem(Items.WHEAT_SEEDS) > 0) {
                  this.planting = true;
                  this.target = this.target.below();
               } else {
                  this.target = null;
               }

               this.timer = Math.max(0, this.delay.getInt());
            }
         }
      }
   }

   private BlockPos find(Minecraft client) {
      BlockPos center = client.player.blockPosition();
      int r = (int)Math.ceil(this.range.getValue());

      for (BlockPos pos : BlockPos.betweenClosed(
         center.getX() - r, center.getY() - 2, center.getZ() - r, center.getX() + r, center.getY() + 2, center.getZ() + r
      )) {
         BlockState state = client.level.getBlockState(pos);
         if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
            return pos.immutable();
         }
      }

      return null;
   }

   private static boolean isSeed(ItemStack stack) {
      return stack.is(Items.WHEAT_SEEDS) || stack.is(Items.CARROT) || stack.is(Items.POTATO) || stack.is(Items.BEETROOT_SEEDS);
   }
}
