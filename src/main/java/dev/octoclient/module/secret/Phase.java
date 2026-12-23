package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class Phase extends Module implements Module.WorldRenderable {
   private final NumberSetting range = new NumberSetting("range", "Radius around the player to inspect.", 1.0, 0.5, 4.0, 0.5);
   private final BooleanSetting showSolid = new BooleanSetting("show-solid", "Outlines the solid blocks around your feet.", true);
   private final BooleanSetting showGaps = new BooleanSetting("show-gaps", "Marks positions without a collision box.", true);
   private final ColorSetting solidColor = new ColorSetting("solid-color", "Color for solid blocks.", -9462785);
   private final ColorSetting gapColor = new ColorSetting("gap-color", "Color for passable positions.", -11141291);

   public Phase() {
      super("Phase", "Analyses movement behaviour at block boundaries.", 'P');
      this.addSetting(this.range);
      this.addSetting(this.showSolid);
      this.addSetting(this.showGaps);
      this.addSetting(this.solidColor);
      this.addSetting(this.gapColor);
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null && client.level != null) {
         BlockPos feet = client.player.blockPosition();
         int r = (int)Math.ceil(this.range.getValue());
         int gaps = 0;
         int solid = 0;

         for (BlockPos pos : BlockPos.betweenClosed(feet.getX() - r, feet.getY(), feet.getZ() - r, feet.getX() + r, feet.getY() + 1, feet.getZ() + r)) {
            BlockState state = client.level.getBlockState(pos);
            boolean passable = state.getCollisionShape(client.level, pos).isEmpty();
            Vec3 center = Vec3.atCenterOf(pos);
            if (passable) {
               if (this.showGaps.isEnabled()) {
                  Viz.block(pos, this.gapColor.getValue(), 1.0F, 24);
               }

               gaps++;
            } else {
               if (this.showSolid.isEnabled()) {
                  Viz.block(pos, this.solidColor.getValue(), 1.2F, 0);
               }

               solid++;
            }

            if (pos.getY() == feet.getY() && client.player.position().distanceTo(center) < 1.0) {
               Viz.label(center.add(0.0, 0.6, 0.0), passable ? "open" : "blocked", passable ? this.gapColor.getValue() : this.solidColor.getValue());
            }
         }

         Viz.label(client.player.position().add(0.0, 2.2, 0.0), "phase: " + solid + " solid / " + gaps + " open", this.solidColor.getValue());
      }
   }
}
