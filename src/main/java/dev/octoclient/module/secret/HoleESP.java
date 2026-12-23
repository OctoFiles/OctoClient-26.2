package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class HoleESP extends Module {
   private static HoleESP instance;
   private final NumberSetting horizontalRadius = new NumberSetting("horizontal-radius", "The horizontal radius to search in.", 10.0, 0.0, 32.0, 1.0);
   private final NumberSetting verticalRadius = new NumberSetting("vertical-radius", "The vertical radius to search in.", 5.0, 0.0, 16.0, 1.0);
   private final NumberSetting minHeight = new NumberSetting("min-height", "The minimum height of a hole.", 3.0, 1.0, 5.0, 1.0);
   private final BooleanSetting doubles = new BooleanSetting("doubles", "Also highlights 2x1 holes.", true);
   private final BooleanSetting ignoreOwn = new BooleanSetting("ignore-own", "Ignores the hole you are standing in.", false);
   private final BooleanSetting webs = new BooleanSetting("webs", "Treats cobwebs as safe hole blocks.", false);
   private final ModeSetting shapeMode = new ModeSetting("shape-mode", "How the boxes are drawn.", "Both", List.of("Both", "Lines", "Sides"));
   private final NumberSetting height = new NumberSetting("height", "The height of the rendered box.", 0.2, 0.0, 1.0, 0.05);
   private final BooleanSetting topQuad = new BooleanSetting("top-quad", "Renders the top quad.", true);
   private final BooleanSetting bottomQuad = new BooleanSetting("bottom-quad", "Renders the bottom quad.", false);
   private final ColorSetting bedrockTop = new ColorSetting("bedrock-top", "The color of bedrock holes.", -932905216);
   private final ColorSetting obsidianTop = new ColorSetting("obsidian-top", "The color of obsidian holes.", -922812416);
   private final ColorSetting mixedTop = new ColorSetting("mixed-top", "The color of mixed holes.", -922779904);
   private long cacheTime;
   private List<AABB> cache = List.of();
   private final Map<AABB, Integer> boxColors = new HashMap<>();

   public HoleESP() {
      super("HoleESP", "Highlights safe holes in the ground.", 'H');
      this.addSetting(this.horizontalRadius);
      this.addSetting(this.verticalRadius);
      this.addSetting(this.minHeight);
      this.addSetting(this.doubles);
      this.addSetting(this.ignoreOwn);
      this.addSetting(this.webs);
      this.addSetting(this.shapeMode);
      this.addSetting(this.height);
      this.addSetting(this.topQuad);
      this.addSetting(this.bottomQuad);
      this.addSetting(this.bedrockTop);
      this.addSetting(this.obsidianTop);
      this.addSetting(this.mixedTop);
      instance = this;
   }

   public static void submitHoles(Minecraft client) {
      HoleESP module = instance;
      if (module != null && module.isEnabled() && client.level != null && client.player != null) {
         long now = System.currentTimeMillis();
         if (now - module.cacheTime > 250L) {
            module.cacheTime = now;
            module.cache = module.scan(client);
         }

         for (AABB box : module.cache) {
            Gizmos.cuboid(box, module.style(box));
         }
      }
   }

   private GizmoStyle style(AABB box) {
      int color = this.boxColor(box);
      int fill = color & 16777215 | (color >>> 24) / 2 << 24;
      return this.shapeMode.getValue().equals("Lines")
         ? GizmoStyle.stroke(color, 1.5F)
         : (this.shapeMode.getValue().equals("Sides") ? GizmoStyle.fill(fill) : GizmoStyle.strokeAndFill(color, 1.5F, fill));
   }

   private int boxColor(AABB box) {
      Integer color = this.boxColors.get(box);
      return color == null ? this.bedrockTop.getValue() : color;
   }

   private List<AABB> scan(Minecraft client) {
      List<AABB> boxes = new ArrayList<>();
      this.boxColors.clear();
      BlockPos center = client.player.blockPosition();
      int hr = this.horizontalRadius.getInt();
      int vr = this.verticalRadius.getInt();
      int min = this.minHeight.getInt();
      Set<BlockPos> holes = new HashSet<>();

      for (int x = -hr; x <= hr; x++) {
         for (int z = -hr; z <= hr; z++) {
            for (int y = -vr; y <= vr; y++) {
               BlockPos pos = center.offset(x, y, z);
               int type = this.holeType(client, pos, min);
               if (type != 0 && (!this.ignoreOwn.isEnabled() || pos.getX() != center.getX() || pos.getZ() != center.getZ())) {
                  holes.add(pos);
                  int color = type == 1 ? this.bedrockTop.getValue() : (type == 2 ? this.obsidianTop.getValue() : this.mixedTop.getValue());
                  AABB box = new AABB(
                     (double)pos.getX(),
                     (double)pos.getY(),
                     (double)pos.getZ(),
                     (double)(pos.getX() + 1),
                     (double)pos.getY() + this.height.getValue(),
                     (double)(pos.getZ() + 1)
                  );
                  boxes.add(box);
                  this.boxColors.put(box, color);
                  if (this.doubles.isEnabled()) {
                     BlockPos other = pos.offset(1, 0, 0);
                     if (holes.contains(other) || this.holeType(client, other, min) == type) {
                        AABB doubleBox = new AABB(
                           (double)pos.getX(),
                           (double)pos.getY(),
                           (double)pos.getZ(),
                           (double)(pos.getX() + 2),
                           (double)pos.getY() + this.height.getValue(),
                           (double)(pos.getZ() + 1)
                        );
                        boxes.add(doubleBox);
                        this.boxColors.put(doubleBox, color);
                     }
                  }
               }
            }
         }
      }

      return boxes;
   }

   private int holeType(Minecraft client, BlockPos pos, int min) {
      int bedrock = 0;
      int obsidian = 0;

      for (int i = 0; i < min; i++) {
         if (!this.isFree(client.level.getBlockState(pos.above(i)))) {
            return 0;
         }
      }

      BlockState floor = client.level.getBlockState(pos.below());
      int floorType = this.material(floor);
      if (floorType == 0) {
         return 0;
      } else {
         if (floorType == 1) {
            bedrock++;
         } else {
            obsidian++;
         }

         for (Direction direction : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            for (int ix = 0; ix < Math.min(min, 2); ix++) {
               int type = this.material(client.level.getBlockState(pos.relative(direction).above(ix)));
               if (type == 0) {
                  return 0;
               }

               if (type == 1) {
                  bedrock++;
               } else {
                  obsidian++;
               }
            }
         }

         if (bedrock > 0 && obsidian > 0) {
            return 3;
         } else {
            return bedrock > 0 ? 1 : 2;
         }
      }
   }

   private int material(BlockState state) {
      if (state.getBlock() == Blocks.BEDROCK) {
         return 1;
      } else if (state.getBlock() == Blocks.OBSIDIAN) {
         return 2;
      } else {
         return this.webs.isEnabled() && state.getBlock() == Blocks.COBWEB ? 2 : 0;
      }
   }

   private boolean isFree(BlockState state) {
      return state.isAir() || state.canBeReplaced();
   }

   private static record Hole(BlockPos pos, boolean doubles, int color) {
   }
}
