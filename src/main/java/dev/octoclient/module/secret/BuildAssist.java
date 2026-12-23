package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class BuildAssist extends Module implements Module.WorldRenderable, Module.Tickable {
   private final ModeSetting snap = new ModeSetting("snap", "Which rotation to snap.", "Both", List.of("Both", "Yaw", "Pitch", "None"));
   private final NumberSetting strength = new NumberSetting("strength", "Snap strength per tick.", 0.6, 0.1, 1.0, 0.05);
   private final BooleanSetting highlight = new BooleanSetting("highlight", "Marks the block position you are building on.", true);
   private final BooleanSetting onlyWithBlock = new BooleanSetting("only-with-block", "Only snaps while holding a block.", true);

   public BuildAssist() {
      super("BuildAssist", "Snaps block placement to the aimed grid position.", 'B');
      this.addSetting(this.snap);
      this.addSetting(this.strength);
      this.addSetting(this.highlight);
      this.addSetting(this.onlyWithBlock);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.gameMode != null && client.level != null && client.gui.screen() == null) {
         if (!this.onlyWithBlock.isEnabled() || client.player.getMainHandItem().getItem() instanceof BlockItem) {
            if (client.hitResult instanceof BlockHitResult hit) {
               if (!this.snap.getValue().equals("None")) {
                  BlockPos pos = hit.getBlockPos();
                  Direction direction = hit.getDirection();
                  double dx = (double)pos.getX() + 0.5 + (double)direction.getStepX() * 0.5 - client.player.getX();
                  double dy = (double)pos.getY() + 0.5 + (double)direction.getStepY() * 0.5 - client.player.getEyePosition().y;
                  double dz = (double)pos.getZ() + 0.5 + (double)direction.getStepZ() * 0.5 - client.player.getZ();
                  double horizontal = Math.sqrt(dx * dx + dz * dz);
                  float targetYaw = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
                  float targetPitch = (float)(-Math.toDegrees(Math.atan2(dy, horizontal)));
                  float s = this.strength.getFloat();
                  if (!this.snap.getValue().equals("Pitch")) {
                     client.player.setYRot(client.player.getYRot() + wrap(targetYaw - client.player.getYRot()) * s);
                     client.player.setYHeadRot(client.player.getYRot());
                  }

                  if (!this.snap.getValue().equals("Yaw")) {
                     client.player.setXRot(client.player.getXRot() + (targetPitch - client.player.getXRot()) * s);
                  }
               }
            }
         }
      }
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (this.highlight.isEnabled() && client.player != null && client.level != null && client.hitResult instanceof BlockHitResult hit) {
         BlockPos place = hit.getBlockPos().relative(hit.getDirection());
         Viz.block(place, -8394497, 1.2F, 30);
         Viz.label(Vec3.atCenterOf(place).add(0.0, 0.7, 0.0), "place " + place.getX() + " " + place.getY() + " " + place.getZ(), -8394497);
      }
   }

   private static float wrap(float degrees) {
      float d = degrees % 360.0F;
      if (d >= 180.0F) {
         d -= 360.0F;
      }

      if (d < -180.0F) {
         d += 360.0F;
      }

      return d;
   }
}
