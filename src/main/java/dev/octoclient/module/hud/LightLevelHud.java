package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class LightLevelHud extends HudModule {
   private static LightLevelHud instance;
   private final NumberSetting warnBelow = new NumberSetting("Warn Below", "Turn red under this light level (0 = off)", 8.0, 0.0, 15.0, 1.0);
   private final BooleanSetting overlay = new BooleanSetting("Spawn Overlay", "Draw markers on blocks where mobs can spawn", false);
   private final ModeSetting overlayMode = new ModeSetting("Overlay Mode", "How the spawn markers look", "Carpet", List.of("Carpet", "Cross", "Marker"));
   private final NumberSetting radius = new NumberSetting("Overlay Radius", "Block radius scanned around the player", 8.0, 2.0, 24.0, 1.0);
   private final NumberSetting height = new NumberSetting("Overlay Height", "Vertical scan range", 6.0, 1.0, 16.0, 1.0);
   private final NumberSetting thresholdOverworld = new NumberSetting("Threshold Overworld", "Light level below which mobs can spawn", 1.0, 0.0, 15.0, 1.0);
   private final NumberSetting thresholdNether = new NumberSetting("Threshold Nether", "Nether spawn light threshold", 12.0, 0.0, 15.0, 1.0);
   private final NumberSetting thresholdEnd = new NumberSetting("Threshold End", "End spawn light threshold", 1.0, 0.0, 15.0, 1.0);
   private final BooleanSetting hideGreen = new BooleanSetting("Hide Green", "Only draw spawnable (red) blocks", true);
   private final BooleanSetting hideWater = new BooleanSetting("Hide Water", "Skip blocks covered by water", true);
   private long cacheTime;
   private List<LightLevelHud.Marker> cache = List.of();

   public LightLevelHud() {
      super("Light Level", "Light at your feet where mobs can spawn", 'L');
      this.addSetting(this.warnBelow);
      this.addSetting(this.overlay);
      this.addSetting(this.overlayMode);
      this.addSetting(this.radius);
      this.addSetting(this.height);
      this.addSetting(this.thresholdOverworld);
      this.addSetting(this.thresholdNether);
      this.addSetting(this.thresholdEnd);
      this.addSetting(this.hideGreen);
      this.addSetting(this.hideWater);
      this.x = 4.0F;
      this.y = 165.0F;
      instance = this;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      if (ctx.mc.player != null && ctx.mc.level != null) {
         int light = ctx.mc.level.getMaxLocalRawBrightness(ctx.mc.player.blockPosition());
         int limit = this.warnBelow.getInt();
         boolean warn = limit > 0 && light < limit;
         this.pxStat(ctx, "bulb", Integer.toString(light), "Light", warn ? PX_PINK : PX_TEXT);
      }
   }

   public static void submitWorldOverlay(Minecraft client) {
      LightLevelHud module = instance;
      if (module != null && module.isEnabled() && module.overlay.isEnabled() && client.level != null && client.player != null) {
         long now = System.currentTimeMillis();
         if (now - module.cacheTime > 400L) {
            module.cacheTime = now;
            module.cache = module.scan(client);
         }

         for (LightLevelHud.Marker marker : module.cache) {
            BlockPos pos = marker.pos();
            int color = marker.color();
            double x = (double)pos.getX();
            double y = (double)pos.getY() + 1.002;
            double z = (double)pos.getZ();
            String var14 = module.overlayMode.getValue();
            switch (var14) {
               case "Cross":
                  Gizmos.line(new Vec3(x + 0.15, y, z + 0.15), new Vec3(x + 0.85, y, z + 0.85), color, 2.0F);
                  Gizmos.line(new Vec3(x + 0.15, y, z + 0.85), new Vec3(x + 0.85, y, z + 0.15), color, 2.0F);
                  break;
               case "Marker":
                  Gizmos.point(new Vec3(x + 0.5, y, z + 0.5), color, 7.0F);
                  break;
               default:
                  Gizmos.cuboid(new AABB(x + 0.05, y, z + 0.05, x + 0.95, y + 0.01, z + 0.95), GizmoStyle.fill(color));
            }
         }
      }
   }

   private List<LightLevelHud.Marker> scan(Minecraft client) {
      List<LightLevelHud.Marker> markers = new ArrayList<>();
      if (client.level != null && client.player != null) {
         Level level = client.level;
         BlockPos center = client.player.blockPosition();
         int r = this.radius.getInt();
         int h = this.height.getInt();
         int threshold = this.threshold(level);

         for (BlockPos pos : BlockPos.betweenClosed(
            center.getX() - r, center.getY() - h, center.getZ() - r, center.getX() + r, center.getY() + h, center.getZ() + r
         )) {
            BlockPos floor = pos.immutable();
            BlockState below = level.getBlockState(floor);
            if (below.canOcclude() && (!this.hideWater.isEnabled() || level.getFluidState(floor.above()).isEmpty())) {
               BlockState above = level.getBlockState(floor.above());
               if (!above.canOcclude() && level.getFluidState(floor.above()).isEmpty()) {
                  int light = level.getMaxLocalRawBrightness(floor.above());
                  boolean safe = light >= threshold;
                  if (!safe || !this.hideGreen.isEnabled()) {
                     markers.add(new LightLevelHud.Marker(floor, safe ? -12136096 : -46518));
                  }
               }
            }
         }

         return markers;
      } else {
         return markers;
      }
   }

   private int threshold(Level level) {
      if (Level.NETHER.equals(level.dimension())) {
         return this.thresholdNether.getInt();
      } else {
         return Level.END.equals(level.dimension()) ? this.thresholdEnd.getInt() : this.thresholdOverworld.getInt();
      }
   }

   private static record Marker(BlockPos pos, int color) {
   }
}
