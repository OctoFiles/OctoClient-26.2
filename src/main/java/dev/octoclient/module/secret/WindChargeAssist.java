package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

public class WindChargeAssist extends Module implements Module.WorldRenderable {
   private final NumberSetting power = new NumberSetting("power", "Wind charge knockback strength used in the estimate.", 1.2, 0.2, 4.0, 0.1);
   private final NumberSetting range = new NumberSetting("range", "Maximum distance used for the estimate.", 8.0, 1.0, 24.0, 0.5);
   private final BooleanSetting showArrow = new BooleanSetting("show-arrow", "Draws the flight direction.", true);
   private final BooleanSetting showKnockback = new BooleanSetting("show-knockback", "Draws the expected knockback vector.", true);
   private final ColorSetting color = new ColorSetting("color", "Overlay color.", -8394497);

   public WindChargeAssist() {
      super("WindChargeAssist", "Calculates wind charge flight direction and knockback.", 'W');
      this.addSetting(this.power);
      this.addSetting(this.range);
      this.addSetting(this.showArrow);
      this.addSetting(this.showKnockback);
      this.addSetting(this.color);
      this.requiresItem("wind_charge");
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null) {
         int colorValue = this.color.getValue();
         Vec3 eye = client.player.getEyePosition();
         Vec3 look = client.player.getLookAngle();
         if (this.showArrow.isEnabled()) {
            Vec3 end = eye.add(look.scale(Math.min(this.range.getValue(), 6.0)));
            Gizmos.arrow(eye, end, colorValue, 2.0F);
            Viz.label(end, "wind charge", colorValue);
            Vec3 point = eye;
            Vec3 velocity = look.scale(1.5);

            for (int tick = 0; tick < 20; tick++) {
               Vec3 next = point.add(velocity);
               GizmoLine.draw(point, next, colorValue);
               point = next;
               velocity = velocity.add(0.0, -0.03, 0.0);
            }
         }

         if (this.showKnockback.isEnabled()) {
            Vec3 push = look.scale(this.power.getValue());
            Viz.label(eye.add(push).add(0.0, 0.4, 0.0), "knockback " + Viz.fmt(push.length()), colorValue);
         }
      }
   }
}
