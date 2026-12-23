package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

public class Speed extends Module implements Module.Tickable {
   private static final double DEFAULT_SPEED = 0.2873;
   private final ModeSetting mode = new ModeSetting("mode", "The speed mode.", "Vanilla", List.of("Vanilla", "Strafe"));
   private final NumberSetting vanillaSpeed = new NumberSetting("vanilla-speed", "The speed of the Vanilla mode.", 5.6, 0.0, 50.0, 0.1);
   private final NumberSetting strafeSpeed = new NumberSetting("strafe-speed", "The speed of the Strafe mode.", 1.6, 0.0, 10.0, 0.1);
   private final BooleanSetting speedLimit = new BooleanSetting("speed-limit", "Limits your speed on servers with powerful setbacks.", false);
   private final NumberSetting timer = new NumberSetting("timer", "Timer speed.", 1.0, 0.01, 10.0, 0.01);
   private final BooleanSetting inLiquids = new BooleanSetting("in-liquids", "Allows you to speed in liquids.", false);
   private final BooleanSetting whenSneaking = new BooleanSetting("when-sneaking", "Allows you to speed while sneaking.", false);
   private final BooleanSetting onlyOnGround = new BooleanSetting("only-on-ground", "Only speed while on the ground.", false);
   private int stage;
   private double strafeValue = 0.2873;
   private double distance;
   private long limitTimer;

   public Speed() {
      super("Speed", "Makes you go faster.", 'S');
      this.addSetting(this.mode);
      this.addSetting(this.vanillaSpeed);
      this.addSetting(this.strafeSpeed);
      this.addSetting(this.speedLimit);
      this.addSetting(this.timer);
      this.addSetting(this.inLiquids);
      this.addSetting(this.whenSneaking);
      this.addSetting(this.onlyOnGround);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null) {
         if (!this.stopSpeed(client)) {
            this.distance = Math.sqrt(
               (client.player.getX() - client.player.xo) * (client.player.getX() - client.player.xo)
                  + (client.player.getZ() - client.player.zo) * (client.player.getZ() - client.player.zo)
            );
            if (this.mode.getValue().equals("Vanilla")) {
               this.tickVanilla(client);
            } else {
               this.tickStrafe(client);
            }
         }
      }
   }

   private boolean stopSpeed(Minecraft client) {
      if (client.player.isFallFlying() || client.player.onClimbable() || client.player.getVehicle() != null) {
         return true;
      } else if (!this.whenSneaking.isEnabled() && client.player.isShiftKeyDown()) {
         return true;
      } else {
         return this.onlyOnGround.isEnabled() && !client.player.onGround()
            ? true
            : !this.inLiquids.isEnabled() && (client.player.isInWater() || client.player.isInLava());
      }
   }

   private void tickVanilla(Minecraft client) {
      Vec2 input = client.player.input.getMoveVector();
      if (input.x != 0.0F || input.y != 0.0F) {
         float yaw = client.player.getYRot();
         double yawRadians = Math.toRadians((double)yaw);
         double forward = (double)input.y;
         double side = (double)input.x;
         double dx = side * Math.cos(yawRadians) - forward * Math.sin(yawRadians);
         double dz = side * Math.sin(yawRadians) + forward * Math.cos(yawRadians);
         double length = Math.sqrt(dx * dx + dz * dz);
         if (!(length <= 0.0)) {
            double magnitude = this.vanillaSpeed.getValue() / 20.0;
            if (client.player.hasEffect(MobEffects.SPEED)) {
               MobEffectInstance effect = client.player.getEffect(MobEffects.SPEED);
               if (effect != null) {
                  magnitude += magnitude * (double)(effect.getAmplifier() + 1) * 0.205;
               }
            }

            dx = dx / length * magnitude;
            dz = dz / length * magnitude;
            Vec3 delta = client.player.getDeltaMovement();
            client.player.setDeltaMovement(dx, delta.y, dz);
         }
      }
   }

   private void tickStrafe(Minecraft client) {
      switch (this.stage) {
         case 0:
            if (client.player.input.getMoveVector().x != 0.0F || client.player.input.getMoveVector().y != 0.0F) {
               this.stage = 1;
               this.strafeValue = 0.32901398493051526;
            }
            break;
         case 1:
            Vec2 input = client.player.input.getMoveVector();
            if ((input.x != 0.0F || input.y != 0.0F) && client.player.onGround()) {
               Vec3 delta = client.player.getDeltaMovement();
               client.player.setDeltaMovement(delta.x, 0.40123128, delta.z);
               this.strafeValue = Math.max(this.strafeValue, 0.2873);
               this.stage = 2;
            }
            break;
         case 2:
            this.strafeValue = this.distance - 0.76 * (this.distance - 0.2873);
            this.stage = 3;
            break;
         case 3:
            if (!client.level.noCollision(client.player.getBoundingBox().move(0.0, client.player.getDeltaMovement().y, 0.0))
               || client.player.verticalCollision && this.stage > 0) {
               this.stage = 0;
            }

            this.strafeValue = this.distance - this.distance / 159.0;
      }

      this.strafeValue = Math.max(this.strafeValue, 0.2873);
      if (this.speedLimit.isEnabled()) {
         if (System.currentTimeMillis() - this.limitTimer > 2500L) {
            this.limitTimer = System.currentTimeMillis();
         }

         this.strafeValue = Math.min(this.strafeValue, System.currentTimeMillis() - this.limitTimer > 1250L ? 0.44 : 0.43);
      }

      Vec2 inputx = client.player.input.getMoveVector();
      float forward = Math.signum(inputx.y);
      float side = Math.signum(inputx.x);
      if (forward != 0.0F || side != 0.0F) {
         float yaw = client.player.getYRot();
         float strafe = 90.0F * side;
         if (forward != 0.0F) {
            strafe *= forward * 0.5F;
         }

         yaw -= strafe;
         if (forward < 0.0F) {
            yaw -= 180.0F;
         }

         double yawRadians = Math.toRadians((double)yaw);
         Vec3 delta = client.player.getDeltaMovement();
         client.player.setDeltaMovement(-Math.sin(yawRadians) * this.strafeValue, delta.y, Math.cos(yawRadians) * this.strafeValue);
      }
   }
}
