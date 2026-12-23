package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public class MobESP extends Module implements Module.WorldRenderable {
   private final NumberSetting range = new NumberSetting("range", "Maximum distance.", 64.0, 1.0, 256.0, 1.0);
   private final NumberSetting fill = new NumberSetting("fill", "Fill opacity.", 20.0, 0.0, 100.0, 1.0);
   private final BooleanSetting showNames = new BooleanSetting("show-names", "Draws the mob type above the box.", true);
   private final BooleanSetting hostileOnly = new BooleanSetting("hostile-only", "Only marks monsters.", false);
   private final ColorSetting hostileColor = new ColorSetting("hostile-color", "Hostile mob color.", -48060);
   private final ColorSetting passiveColor = new ColorSetting("passive-color", "Passive mob color.", -11141291);

   public MobESP() {
      super("MobESP", "Marks mobs and separates hostile from passive.", 'M');
      this.addSetting(this.range);
      this.addSetting(this.fill);
      this.addSetting(this.showNames);
      this.addSetting(this.hostileOnly);
      this.addSetting(this.hostileColor);
      this.addSetting(this.passiveColor);
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null && client.level != null) {
         double max = this.range.getValue();
         int fillAlpha = (int)Math.round(this.fill.getValue() / 100.0 * 255.0);

         for (LivingEntity living : client.level.getEntitiesOfClass(LivingEntity.class, client.player.getBoundingBox().inflate(max))) {
            if (living != client.player && !(living instanceof Player) && living.isAlive() && !living.isInvisible()) {
               boolean hostile = living instanceof Enemy;
               if ((!this.hostileOnly.isEnabled() || hostile) && !(client.player.distanceToSqr(living) > max * max)) {
                  int color = hostile ? this.hostileColor.getValue() : this.passiveColor.getValue();
                  AABB box = living.getBoundingBox().inflate(0.05);
                  Viz.box(box, color, 1.2F, fillAlpha);
                  if (this.showNames.isEnabled()) {
                     Viz.label(living, living.getName().getString(), color);
                  }
               }
            }
         }
      }
   }
}
