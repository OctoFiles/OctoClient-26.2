package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public class Chams extends Module implements Module.WorldRenderable {
   private final NumberSetting range = new NumberSetting("range", "Maximum distance.", 48.0, 1.0, 128.0, 1.0);
   private final NumberSetting opacity = new NumberSetting("opacity", "Hull opacity.", 90.0, 10.0, 255.0, 5.0);
   private final BooleanSetting includeMobs = new BooleanSetting("include-mobs", "Colours mobs too, not only players.", false);
   private final BooleanSetting hitFlash = new BooleanSetting("hit-flash", "Uses the flash colour for entities that were just hit.", true);
   private final ColorSetting playerColor = new ColorSetting("player-color", "Player hull color.", -12604929);
   private final ColorSetting mobColor = new ColorSetting("mob-color", "Mob hull color.", -29630);
   private final ColorSetting flashColor = new ColorSetting("flash-color", "Color for entities that were just hit.", -48060);

   public Chams() {
      super("Chams", "Renders entities in a solid coloured material.", 'C');
      this.addSetting(this.range);
      this.addSetting(this.opacity);
      this.addSetting(this.includeMobs);
      this.addSetting(this.hitFlash);
      this.addSetting(this.playerColor);
      this.addSetting(this.mobColor);
      this.addSetting(this.flashColor);
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null && client.level != null) {
         double max = this.range.getValue();
         int alpha = this.opacity.getInt();

         for (LivingEntity living : client.level.getEntitiesOfClass(LivingEntity.class, client.player.getBoundingBox().inflate(max))) {
            if (living != client.player && living.isAlive()) {
               boolean player = living instanceof Player;
               if ((player || this.includeMobs.isEnabled()) && !(client.player.distanceToSqr(living) > max * max)) {
                  int color = this.hitFlash.isEnabled() && living.hurtTime > 0
                     ? this.flashColor.getValue()
                     : (player ? this.playerColor.getValue() : this.mobColor.getValue());
                  AABB box = living.getBoundingBox();
                  double split = box.minY + box.getYsize() * 0.75;
                  iBox(box.minX, box.minY, box.minZ, box.maxX, split, box.maxZ, color, alpha);
                  iBox(box.minX, split, box.minZ, box.maxX, box.maxY, box.maxZ, color, alpha);
               }
            }
         }
      }
   }

   private static void iBox(double x0, double y0, double z0, double x1, double y1, double z1, int color, int alpha) {
      int fill = color & 16777215 | Math.max(0, Math.min(255, alpha)) << 24;
      Gizmos.cuboid(new AABB(x0, y0, z0, x1, y1, z1), GizmoStyle.strokeAndFill(color, 1.0F, fill));
   }
}
