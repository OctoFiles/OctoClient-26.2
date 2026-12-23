package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.phys.Vec3;

public class Search extends Module implements Module.WorldRenderable {
   private final TextSetting block = new TextSetting("block", "Block id or part of it, e.g. diamond_ore", "diamond_ore", 48);
   private final NumberSetting range = new NumberSetting("range", "Search radius in blocks.", 24.0, 4.0, 64.0, 1.0);
   private final NumberSetting max = new NumberSetting("max-results", "Upper bound for drawn matches.", 32.0, 1.0, 128.0, 1.0);
   private final BooleanSetting tracers = new BooleanSetting("tracers", "Draws a line to the nearest match.", false);
   private final ColorSetting color = new ColorSetting("color", "Match color.", -11141121);

   public Search() {
      super("Search", "Searches for chosen block types and marks them.", 'S');
      this.addSetting(this.block);
      this.addSetting(this.range);
      this.addSetting(this.max);
      this.addSetting(this.tracers);
      this.addSetting(this.color);
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null && client.level != null) {
         String needle = this.block.getValue().toLowerCase(Locale.ROOT).trim();
         if (!needle.isEmpty()) {
            if (needle.contains(":")) {
               needle = needle.substring(needle.indexOf(58) + 1);
            }

            BlockPos center = client.player.blockPosition();
            int r = this.range.getInt();
            int shown = 0;
            BlockPos nearest = null;
            double nearestDistance = Double.MAX_VALUE;

            for (BlockPos pos : BlockPos.betweenClosed(
               center.getX() - r, center.getY() - r, center.getZ() - r, center.getX() + r, center.getY() + r, center.getZ() + r
            )) {
               String path = BuiltInRegistries.BLOCK.getKey(client.level.getBlockState(pos).getBlock()).getPath();
               if (path.contains(needle)) {
                  double distance = client.player.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5);
                  if (distance < nearestDistance) {
                     nearestDistance = distance;
                     nearest = pos.immutable();
                  }

                  if (shown < this.max.getInt()) {
                     Viz.block(pos, this.color.getValue(), 1.0F, 35);
                     shown++;
                  }
               }
            }

            if (nearest == null) {
               Viz.label(client.player.position().add(0.0, 2.2, 0.0), "search: none", -36752);
            } else {
               int colorValue = this.color.getValue();
               Viz.label(Vec3.atCenterOf(nearest).add(0.0, 0.9, 0.0), needle + " · " + Viz.fmt(Math.sqrt(nearestDistance)) + "m", colorValue);
               if (this.tracers.isEnabled()) {
                  GizmoLine.draw(client.player.getEyePosition(), Vec3.atCenterOf(nearest), colorValue);
               }
            }
         }
      }
   }
}
