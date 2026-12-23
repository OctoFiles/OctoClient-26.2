package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public class Strafe extends Module implements Module.Tickable, Module.WorldRenderable {
   private final NumberSetting sampleTicks = new NumberSetting("sample-ticks", "Ticks used for the speed average.", 10.0, 2.0, 40.0, 1.0);
   private final BooleanSetting showAngle = new BooleanSetting("show-angle", "Shows the angle between movement and view direction.", true);
   private final BooleanSetting showSpeed = new BooleanSetting("show-speed", "Shows the measured sideways speed.", true);
   private final NumberSetting trail = new NumberSetting("trail", "Length of the movement trail.", 20.0, 2.0, 80.0, 1.0);
   private final ArrayDeque<Vec3> history = new ArrayDeque<>();
   private double lastSpeed;
   private double sideSpeed;
   private double angle;

   public Strafe() {
      super("Strafe", "Analyses sideways movement and direction changes.", 'S');
      this.addSetting(this.sampleTicks);
      this.addSetting(this.showAngle);
      this.addSetting(this.showSpeed);
      this.addSetting(this.trail);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null) {
         Vec3 velocity = client.player.getDeltaMovement();
         this.lastSpeed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z) * 20.0;
         float yaw = client.player.getYRot();
         double moveAngle = Math.toDegrees(Math.atan2(-velocity.x, velocity.z));
         double relative = ((moveAngle - (double)yaw) % 360.0 + 540.0) % 360.0 - 180.0;
         this.angle = Math.abs(relative);
         this.sideSpeed = Math.abs(Math.sin(Math.toRadians(relative))) * this.lastSpeed;
         this.history.addLast(client.player.position());
         int keep = Math.max(2, this.trail.getInt());

         while (this.history.size() > keep) {
            this.history.removeFirst();
         }
      }
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null && !this.history.isEmpty()) {
         Vec3 last = null;

         for (Vec3 point : this.history) {
            if (last != null) {
               GizmoLine.draw(last.add(0.0, 0.1, 0.0), point.add(0.0, 0.1, 0.0), -11141291);
            }

            last = point;
         }

         StringBuilder text = new StringBuilder("strafe");
         if (this.showSpeed.isEnabled()) {
            text.append(" side ").append(Viz.fmt(this.sideSpeed)).append(" b/s");
         }

         if (this.showAngle.isEnabled()) {
            text.append(" angle ").append(Viz.fmt(this.angle)).append("°");
         }

         Viz.label(client.player.position().add(0.0, 2.3, 0.0), text.toString(), -11141291);
      }
   }
}
