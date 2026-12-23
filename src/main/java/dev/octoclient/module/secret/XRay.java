package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.phys.Vec3;

public class XRay extends Module implements Module.WorldRenderable {
   private final ModeSetting mode = new ModeSetting("mode", "Which blocks to highlight.", "Ores", List.of("Ores", "Diamond", "Netherite", "Custom"));
   private final TextSetting custom = new TextSetting("custom", "Block id used by the Custom mode.", "emerald_ore", 48);
   private final NumberSetting range = new NumberSetting("range", "Search radius in blocks.", 20.0, 4.0, 64.0, 1.0);
   private final NumberSetting maxResults = new NumberSetting("max-results", "Upper bound for drawn blocks.", 64.0, 1.0, 256.0, 1.0);
   private final BooleanSetting fill = new BooleanSetting("fill", "Draw a filled box instead of an outline.", false);
   private final ColorSetting diamondColor = new ColorSetting("diamond-color", "Diamond color.", -11141121);
   private final ColorSetting netheriteColor = new ColorSetting("netherite-color", "Netherite color.", -43521);
   private final ColorSetting otherColor = new ColorSetting("other-color", "Other ore color.", -11691);

   public XRay() {
      super("XRay", "Highlights selected block types through walls.", 'X');
      this.addSetting(this.mode);
      this.addSetting(this.custom);
      this.addSetting(this.range);
      this.addSetting(this.maxResults);
      this.addSetting(this.fill);
      this.addSetting(this.diamondColor);
      this.addSetting(this.netheriteColor);
      this.addSetting(this.otherColor);
   }

   private boolean matches(String path) {
      String var2 = this.mode.getValue();

      return switch (var2) {
         case "Diamond" -> path.equals("diamond_ore") || path.equals("deepslate_diamond_ore");
         case "Netherite" -> path.equals("ancient_debris");
         case "Custom" -> path.contains(this.custom.getValue().toLowerCase().replace("minecraft:", ""));
         default -> path.endsWith("_ore") || path.equals("ancient_debris");
      };
   }

   private int colorFor(String path) {
      if (path.contains("diamond")) {
         return this.diamondColor.getValue();
      } else {
         return !path.equals("ancient_debris") && !path.contains("netherite") && !path.contains("gold")
            ? this.otherColor.getValue()
            : this.netheriteColor.getValue();
      }
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null && client.level != null) {
         BlockPos center = client.player.blockPosition();
         int r = this.range.getInt();
         int shown = 0;

         for (BlockPos pos : BlockPos.betweenClosed(
            center.getX() - r, center.getY() - r, center.getZ() - r, center.getX() + r, center.getY() + r, center.getZ() + r
         )) {
            String path = BuiltInRegistries.BLOCK.getKey(client.level.getBlockState(pos).getBlock()).getPath();
            if (this.matches(path)) {
               int color = this.colorFor(path);
               Viz.block(pos, color, 1.2F, this.fill.isEnabled() ? 90 : 0);
               if (shown < this.maxResults.getInt()) {
                  Viz.label(Vec3.atCenterOf(pos).add(0.0, 0.6, 0.0), path, color);
               }

               shown++;
            }
         }

         Viz.label(client.player.position().add(0.0, 2.2, 0.0), "xray: " + shown + " " + this.mode.getValue().toLowerCase(), this.otherColor.getValue());
      }
   }
}
