package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;

public class FastBreak extends Module implements Module.Tickable {
   private final ModeSetting mode = new ModeSetting("mode", "How the break progress is driven.", "Fast", List.of("Fast", "Instant"));
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between destroy packets.", 0.0, 0.0, 10.0, 1.0);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Keeps the crosshair on the block.", false);
   private int timer;

   public FastBreak() {
      super("FastBreak", "Speeds up the client-side block breaking.", 'F');
      this.addSetting(this.mode);
      this.addSetting(this.delay);
      this.addSetting(this.rotate);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null) {
         if (!client.options.keyAttack.isDown()) {
            this.timer = 0;
         } else if (client.hitResult instanceof BlockHitResult hit) {
            if (this.timer > 0) {
               this.timer--;
            } else {
               this.timer = this.delay.getInt();
               BlockPos pos = hit.getBlockPos();
               if (!client.level.getBlockState(pos).isAir()) {
                  if (this.rotate.isEnabled()) {
                     AuraUtil.lookAt(client.player, pos);
                  }

                  client.gameMode.startDestroyBlock(pos, hit.getDirection());
                  client.gameMode.continueDestroyBlock(pos, hit.getDirection());
                  if (this.mode.getValue().equals("Instant")) {
                     client.gameMode.destroyBlock(pos);
                  } else {
                     client.player.swing(InteractionHand.MAIN_HAND, false);
                  }
               }
            }
         }
      }
   }
}
