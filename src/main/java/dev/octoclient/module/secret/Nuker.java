package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.state.BlockState;

public class Nuker extends Module implements Module.Tickable {
   private final ModeSetting shape = new ModeSetting("shape", "The shape of the area.", "Sphere", List.of("Sphere", "Cube"));
   private final ModeSetting mode = new ModeSetting("mode", "What blocks to break.", "Flatten", List.of("Flatten", "All"));
   private final NumberSetting range = new NumberSetting("range", "The radius to break blocks in.", 4.0, 0.0, 6.0, 0.1);
   private final NumberSetting up = new NumberSetting("up", "Blocks above you.", 1.0, 0.0, 6.0, 1.0);
   private final NumberSetting down = new NumberSetting("down", "Blocks below you.", 1.0, 0.0, 6.0, 1.0);
   private final NumberSetting left = new NumberSetting("left", "Blocks to the left.", 1.0, 0.0, 6.0, 1.0);
   private final NumberSetting right = new NumberSetting("right", "Blocks to the right.", 1.0, 0.0, 6.0, 1.0);
   private final NumberSetting forward = new NumberSetting("forward", "Blocks in front.", 1.0, 0.0, 6.0, 1.0);
   private final NumberSetting back = new NumberSetting("back", "Blocks behind.", 1.0, 0.0, 6.0, 1.0);
   private final NumberSetting wallsRange = new NumberSetting("walls-range", "The range through walls.", 4.0, 0.0, 6.0, 0.1);
   private final NumberSetting delay = new NumberSetting("delay", "The delay between breaking blocks, in ticks.", 0.0, 0.0, 20.0, 1.0);
   private final NumberSetting maxBlocksPerTick = new NumberSetting("max-blocks-per-tick", "The maximum blocks to break per tick.", 1.0, 1.0, 10.0, 1.0);
   private final ModeSetting sortMode = new ModeSetting("sort-mode", "How blocks are sorted.", "Closest", List.of("Closest", "Furthest"));
   private final BooleanSetting packetMine = new BooleanSetting("packet-mine", "Mines blocks with packets.", false);
   private final BooleanSetting onlySuitableTools = new BooleanSetting("only-suitable-tools", "Only breaks blocks you have the right tool for.", false);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Rotates towards the block being broken.", true);
   private final BooleanSetting swing = new BooleanSetting("swing", "Swings your hand.", true);
   private int timer;

   public Nuker() {
      super("Nuker", "Breaks blocks around you.", 'N');
      this.addSetting(this.shape);
      this.addSetting(this.mode);
      this.addSetting(this.range);
      this.addSetting(this.up);
      this.addSetting(this.down);
      this.addSetting(this.left);
      this.addSetting(this.right);
      this.addSetting(this.forward);
      this.addSetting(this.back);
      this.addSetting(this.wallsRange);
      this.addSetting(this.delay);
      this.addSetting(this.maxBlocksPerTick);
      this.addSetting(this.sortMode);
      this.addSetting(this.packetMine);
      this.addSetting(this.onlySuitableTools);
      this.addSetting(this.rotate);
      this.addSetting(this.swing);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null) {
         if (this.timer > 0) {
            this.timer--;
         } else {
            this.timer = this.delay.getInt();
            List<BlockPos> blocks = this.findBlocks(client);
            if (!blocks.isEmpty()) {
               int limit = Math.min(this.maxBlocksPerTick.getInt(), blocks.size());

               for (int i = 0; i < limit; i++) {
                  BlockPos pos = blocks.get(i);
                  if (this.rotate.isEnabled()) {
                     lookAt(client, pos);
                  }

                  client.gameMode.continueDestroyBlock(pos, Direction.UP);
                  if (this.swing.isEnabled()) {
                     client.player.swing(InteractionHand.MAIN_HAND, false);
                  }

                  client.gameMode.destroyBlock(pos);
               }
            }
         }
      }
   }

   private List<BlockPos> findBlocks(Minecraft client) {
      List<BlockPos> found = new ArrayList<>();
      BlockPos center = client.player.blockPosition();
      int r = (int)Math.ceil(this.range.getValue());

      for (BlockPos pos : BlockPos.betweenClosed(
         center.getX() - r, center.getY() - r, center.getZ() - r, center.getX() + r, center.getY() + r, center.getZ() + r
      )) {
         double distance = Math.sqrt(client.player.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5));
         if (!(distance > this.range.getValue())
            && (!this.shape.getValue().equals("Cube") || this.inBox(client, pos, center))
            && (!this.mode.getValue().equals("Flatten") || pos.getY() <= center.getY() + this.up.getInt() && pos.getY() >= center.getY() - this.down.getInt())) {
            BlockState state = client.level.getBlockState(pos);
            if (!state.isAir() && !(state.getDestroySpeed(client.level, pos) < 0.0F)) {
               found.add(pos.immutable());
            }
         }
      }

      boolean closest = this.sortMode.getValue().equals("Closest");
      found.sort(
         Comparator.comparingDouble(
            posx -> (double)(closest ? 1 : -1) * client.player.distanceToSqr((double)posx.getX() + 0.5, (double)posx.getY() + 0.5, (double)posx.getZ() + 0.5)
         )
      );
      return found;
   }

   private boolean inBox(Minecraft client, BlockPos pos, BlockPos center) {
      return Math.abs(pos.getY() - center.getY()) <= this.up.getInt()
         && Math.abs(pos.getY() - center.getY()) <= this.down.getInt()
         && Math.abs(pos.getX() - center.getX()) <= Math.max(this.left.getInt(), this.right.getInt())
         && Math.abs(pos.getZ() - center.getZ()) <= Math.max(this.forward.getInt(), this.back.getInt());
   }

   private static void lookAt(Minecraft client, BlockPos pos) {
      double dx = (double)pos.getX() + 0.5 - client.player.getX();
      double dy = (double)pos.getY() + 0.5 - client.player.getEyePosition().y;
      double dz = (double)pos.getZ() + 0.5 - client.player.getZ();
      double horizontal = Math.sqrt(dx * dx + dz * dz);
      client.player.setYRot((float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
      client.player.setXRot((float)(-Math.toDegrees(Math.atan2(dy, horizontal))));
   }
}
