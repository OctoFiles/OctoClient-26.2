package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class GhostHand extends Module implements Module.Tickable {
   private final ModeSetting mode = new ModeSetting("mode", "What to interact with.", "Both", List.of("Both", "Blocks", "Entities"));
   private final NumberSetting reach = new NumberSetting("reach", "Interaction distance.", 5.5, 3.0, 8.0, 0.1);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between interactions.", 4.0, 0.0, 20.0, 1.0);
   private final BooleanSetting blocksOnly = new BooleanSetting("containers-only", "Only opens containers and interacts with blocks, no attacks.", false);
   private int timer;

   public GhostHand() {
      super("GhostHand", "Interacts with blocks and containers from further away.", 'G');
      this.addSetting(this.mode);
      this.addSetting(this.reach);
      this.addSetting(this.delay);
      this.addSetting(this.blocksOnly);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null) {
         if (this.timer > 0) {
            this.timer--;
         } else if (client.options.keyUse.isDown()) {
            if (client.hitResult == null || client.hitResult.getType() == Type.MISS || !(client.player.distanceToSqr(client.hitResult.getLocation()) <= 9.0)) {
               Vec3 eye = client.player.getEyePosition();
               Vec3 end = eye.add(client.player.getLookAngle().scale(this.reach.getValue()));
               BlockHitResult hit = client.level.clip(new ClipContext(eye, end, Block.OUTLINE, Fluid.NONE, client.player));
               if (hit.getType() == Type.BLOCK && !this.mode.getValue().equals("Entities")) {
                  AuraUtil.useOn(client, hit.getBlockPos());
                  client.player.swing(InteractionHand.MAIN_HAND, false);
                  this.timer = Math.max(0, this.delay.getInt());
               } else {
                  if (!this.mode.getValue().equals("Blocks") && !this.blocksOnly.isEnabled() && client.hitResult instanceof EntityHitResult entityHit) {
                     client.gameMode.interact(client.player, entityHit.getEntity(), entityHit, InteractionHand.MAIN_HAND);
                     this.timer = Math.max(0, this.delay.getInt());
                  }
               }
            }
         }
      }
   }
}
