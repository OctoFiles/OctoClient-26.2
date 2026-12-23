package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

public class TargetStrafe extends Module implements Module.Tickable {
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to circle.", "Players", List.of("Players", "Mobs", "All"));
   private final ModeSetting direction = new ModeSetting("direction", "Which way to circle the target.", "Left", List.of("Left", "Right", "Switch"));
   private final NumberSetting range = new NumberSetting("range", "Maximum distance to a target.", 6.0, 1.0, 12.0, 0.5);
   private final NumberSetting radius = new NumberSetting("radius", "Distance to keep from the target.", 2.5, 0.5, 6.0, 0.1);
   private final NumberSetting speed = new NumberSetting("speed", "Horizontal speed in blocks per tick.", 0.25, 0.05, 0.6, 0.01);
   private final BooleanSetting jump = new BooleanSetting("jump", "Jumps while strafing.", false);
   private final BooleanSetting onlyOnClick = new BooleanSetting("only-on-click", "Only strafes while you hold the attack key.", true);
   private final NumberSetting switchDelay = new NumberSetting("switch-delay", "Ticks between direction changes in Switch mode.", 30.0, 5.0, 100.0, 1.0);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never circles friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private int side = 1;
   private int switchTimer;

   public TargetStrafe() {
      super("TargetStrafe", "Circles around your target while attacking.", 'T');
      this.addSetting(this.targets);
      this.addSetting(this.direction);
      this.addSetting(this.range);
      this.addSetting(this.radius);
      this.addSetting(this.speed);
      this.addSetting(this.jump);
      this.addSetting(this.onlyOnClick);
      this.addSetting(this.switchDelay);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
   }

   @Override
   protected void onDisable() {
      this.switchTimer = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gui.screen() == null && client.player.isAlive()) {
         if (!this.onlyOnClick.isEnabled() || client.options.keyAttack.isDown()) {
            LivingEntity target = AuraUtil.target(
               client, this.range.getValue(), this.targets.getValue(), this.ignoreFriends.isEnabled(), this.ignoreCreative.isEnabled()
            );
            if (target != null) {
               if (this.direction.getValue().equals("Right")) {
                  this.side = -1;
               } else if (this.direction.getValue().equals("Switch")) {
                  if (--this.switchTimer <= 0) {
                     this.switchTimer = Math.max(1, this.switchDelay.getInt());
                     this.side = -this.side;
                  }
               } else {
                  this.side = 1;
               }

               double dx = client.player.getX() - target.getX();
               double dz = client.player.getZ() - target.getZ();
               double distance = Math.hypot(dx, dz);
               if (!(distance < 0.001)) {
                  double tangentX = -dz / distance * (double)this.side;
                  double tangentZ = dx / distance * (double)this.side;
                  double radial = (distance - this.radius.getValue()) * 0.2;
                  double vx = tangentX * this.speed.getValue() + dx / distance * radial;
                  double vz = tangentZ * this.speed.getValue() + dz / distance * radial;
                  double vy = client.player.getDeltaMovement().y;
                  if (this.jump.isEnabled() && client.player.onGround()) {
                     vy = 0.42;
                  }

                  client.player.setDeltaMovement(vx, vy, vz);
               }
            }
         }
      }
   }
}
