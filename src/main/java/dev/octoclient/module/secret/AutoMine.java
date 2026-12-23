package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public class AutoMine extends Module implements Module.Tickable {
   private final TextSetting block = new TextSetting("block", "Block id or part of it, e.g. iron_ore", "iron_ore", 48);
   private final NumberSetting range = new NumberSetting("range", "Search and mining radius.", 4.0, 1.0, 6.0, 0.5);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between mining steps.", 1.0, 0.0, 10.0, 1.0);
   private final BooleanSetting autoTool = new BooleanSetting("auto-tool", "Switches to a matching tool.", true);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Looks at the block being mined.", true);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;
   private BlockPos current;

   public AutoMine() {
      super("AutoMine", "Mines a selected block type automatically.", 'A');
      this.addSetting(this.block);
      this.addSetting(this.range);
      this.addSetting(this.delay);
      this.addSetting(this.autoTool);
      this.addSetting(this.rotate);
   }

   @Override
   protected void onDisable() {
      this.swap.release(Minecraft.getInstance(), false);
      this.current = null;
      this.timer = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null) {
         this.swap.respectManualChoice(client);
         if (this.timer > 0) {
            this.timer--;
         } else {
            String needle = this.block.getValue().toLowerCase(Locale.ROOT).replace("minecraft:", "").trim();
            if (!needle.isEmpty()) {
               if (this.current != null && (client.level.getBlockState(this.current).isAir() || !matches(client, this.current, needle))) {
                  this.current = null;
               }

               if (this.current == null) {
                  this.current = this.find(client, needle);
               }

               if (this.current != null) {
                  if (this.autoTool.isEnabled()) {
                     this.swap.ensure(client, stack -> toolScore(stack, client.level.getBlockState(this.current).getBlock().getDescriptionId()) > 0);
                  }

                  if (this.rotate.isEnabled()) {
                     AuraUtil.lookAt(client.player, this.current);
                  }

                  client.gameMode.continueDestroyBlock(this.current, Direction.UP);
                  client.gameMode.destroyBlock(this.current);
                  client.player.swing(InteractionHand.MAIN_HAND, false);
                  this.timer = Math.max(0, this.delay.getInt());
               }
            }
         }
      }
   }

   private BlockPos find(Minecraft client, String needle) {
      BlockPos center = client.player.blockPosition();
      int r = (int)Math.ceil(this.range.getValue());
      BlockPos best = null;
      double bestDistance = Double.MAX_VALUE;

      for (BlockPos pos : BlockPos.betweenClosed(
         center.getX() - r, center.getY() - r, center.getZ() - r, center.getX() + r, center.getY() + r, center.getZ() + r
      )) {
         if (matches(client, pos, needle)) {
            double distance = client.player.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5);
            if (!(distance > this.range.getValue() * this.range.getValue()) && distance < bestDistance) {
               bestDistance = distance;
               best = pos.immutable();
            }
         }
      }

      return best;
   }

   private static boolean matches(Minecraft client, BlockPos pos, String needle) {
      String path = BuiltInRegistries.BLOCK.getKey(client.level.getBlockState(pos).getBlock()).getPath();
      return path.contains(needle) && !client.level.getBlockState(pos).isAir();
   }

   private static int toolScore(ItemStack stack, String blockName) {
      String tool = AuraUtil.pathOf(stack);
      if (tool.isEmpty()) {
         return 0;
      } else {
         String lower = blockName.toLowerCase(Locale.ROOT);
         if (lower.contains("stone") || lower.contains("ore") || lower.contains("obsidian")) {
            return tool.contains("pickaxe") ? 2 : 0;
         } else if (lower.contains("wood") || lower.contains("log") || lower.contains("planks")) {
            return tool.contains("axe") ? 2 : 0;
         } else if (!lower.contains("dirt") && !lower.contains("sand") && !lower.contains("gravel")) {
            return 1;
         } else {
            return tool.contains("shovel") ? 2 : 0;
         }
      }
   }
}
