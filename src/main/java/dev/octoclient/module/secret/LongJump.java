package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class LongJump extends Module implements Module.Tickable {
   private static final float[] GLIDE_MOTION = new float[]{
      0.4206065F,
      0.4179245F,
      0.41525924F,
      0.41261F,
      0.409978F,
      0.407361F,
      0.404761F,
      0.402178F,
      0.399611F,
      0.39706F,
      0.394525F,
      0.392F,
      0.3894F,
      0.38644F,
      0.383655F,
      0.381105F,
      0.37867F,
      0.37625F,
      0.37384F,
      0.37145F,
      0.369F,
      0.3666F,
      0.3642F,
      0.3618F,
      0.35945F,
      0.357F,
      0.354F,
      0.351F,
      0.348F,
      0.345F,
      0.342F,
      0.339F,
      0.336F,
      0.333F,
      0.33F,
      0.327F,
      0.324F,
      0.321F,
      0.318F,
      0.315F,
      0.312F,
      0.309F,
      0.307F,
      0.305F,
      0.303F,
      0.3F,
      0.297F,
      0.295F,
      0.293F,
      0.291F,
      0.289F,
      0.287F,
      0.285F,
      0.283F,
      0.281F,
      0.279F,
      0.277F,
      0.275F,
      0.273F,
      0.271F,
      0.269F,
      0.267F,
      0.265F,
      0.263F,
      0.261F,
      0.259F,
      0.257F,
      0.255F,
      0.253F,
      0.251F,
      0.249F,
      0.247F,
      0.245F,
      0.243F,
      0.241F,
      0.239F,
      0.237F
   };
   private static final float[] GLIDE_RAMP = new float[]{0.3425F, 0.5445F, 0.65425F, 0.685F, 0.675F, 0.2F, 0.895F, 0.719F, 0.76F};
   private final ModeSetting jumpMode = new ModeSetting("mode", "The method of jumping.", "Vanilla", List.of("Vanilla", "Burst", "Glide"));
   private final NumberSetting vanillaBoostFactor = new NumberSetting("vanilla-boost-factor", "The amount by which to boost the jump.", 1.261, 0.0, 5.0, 0.001);
   private final NumberSetting burstInitialSpeed = new NumberSetting("burst-initial-speed", "The initial speed of the runup.", 6.0, 0.0, 20.0, 0.1);
   private final NumberSetting burstBoostFactor = new NumberSetting("burst-boost-factor", "The amount by which to boost the jump.", 2.149, 0.0, 20.0, 0.001);
   private final BooleanSetting onlyOnGround = new BooleanSetting("only-on-ground", "Only performs the jump if you are on the ground.", true);
   private final BooleanSetting onJump = new BooleanSetting("on-jump", "Whether the player needs to jump first or not.", false);
   private final NumberSetting glideMultiplier = new NumberSetting("glide-multiplier", "The amount by to multiply the glide velocity.", 1.0, 0.0, 5.0, 0.01);
   private final NumberSetting timer = new NumberSetting("timer", "Timer override.", 1.0, 0.01, 10.0, 0.01);
   private final BooleanSetting autoDisable = new BooleanSetting("auto-disable", "Automatically disables the module after jumping.", true);
   private final BooleanSetting disableOnRubberband = new BooleanSetting("disable-on-rubberband", "Disables the module when you get lagged back.", true);
   private int stage;
   private int airTicks;
   private int groundTicks;
   private double moveSpeed;
   private double lastX;
   private double lastZ;
   private boolean jumping;
   private boolean jumped;

   public LongJump() {
      super("LongJump", "Allows you to jump further.", 'L');
      this.addSetting(this.jumpMode);
      this.addSetting(this.vanillaBoostFactor);
      this.addSetting(this.burstInitialSpeed);
      this.addSetting(this.burstBoostFactor);
      this.addSetting(this.onlyOnGround);
      this.addSetting(this.onJump);
      this.addSetting(this.glideMultiplier);
      this.addSetting(this.timer);
      this.addSetting(this.autoDisable);
      this.addSetting(this.disableOnRubberband);
   }

   @Override
   protected void onEnable() {
      this.stage = 0;
      this.airTicks = 0;
      this.groundTicks = 0;
      this.moveSpeed = 0.0;
      this.jumping = false;
      this.jumped = false;
      Minecraft client = Minecraft.getInstance();
      if (client.player != null) {
         this.lastX = client.player.getX();
         this.lastZ = client.player.getZ();
      }
   }

   @Override
   public void onTick(Minecraft client) {
      Player player = client.player;
      if (player != null && client.level != null) {
         String var3 = this.jumpMode.getValue();
         switch (var3) {
            case "Vanilla":
               this.vanilla(client, player);
               break;
            case "Burst":
               this.burst(client, player);
               break;
            case "Glide":
               this.glide(client, player);
         }

         this.lastX = player.getX();
         this.lastZ = player.getZ();
      }
   }

   private void vanilla(Minecraft client, Player player) {
      if (isMoving(player) && client.options.keyJump.isDown()) {
         double dir = getDir(player);
         double xDir = Math.cos(Math.toRadians(dir + 90.0));
         double zDir = Math.sin(Math.toRadians(dir + 90.0));
         Vec3 delta = player.getDeltaMovement();
         if (player.verticalCollision || !client.level.noCollision(player, player.getBoundingBox().move(0.0, delta.y, 0.0))) {
            player.setDeltaMovement(xDir * 0.29, delta.y, zDir * 0.29);
         }

         if (Math.abs(delta.y - 0.33319999363422365) < 1.0E-9) {
            player.setDeltaMovement(xDir * this.vanillaBoostFactor.getValue(), delta.y, zDir * this.vanillaBoostFactor.getValue());
         }
      }
   }

   private void burst(Minecraft client, Player player) {
      if (this.stage != 0 && !player.onGround() && this.autoDisable.isEnabled()) {
         this.jumping = true;
      }

      if (this.jumping && player.getY() - (double)((int)player.getY()) < 0.01) {
         this.jumping = false;
         this.toggle();
      } else if (!this.onlyOnGround.isEnabled() || player.onGround() || this.stage != 0) {
         double xDist = player.getX() - this.lastX;
         double zDist = player.getZ() - this.lastZ;
         double lastDist = Math.sqrt(xDist * xDist + zDist * zDist);
         if (isMoving(player) && (!this.onJump.isEnabled() || client.options.keyJump.isDown()) && !player.isInLava() && !player.isInWater()) {
            switch (this.stage) {
               case 0:
                  this.moveSpeed = getMoveSpeed(player) * this.burstInitialSpeed.getValue();
                  break;
               case 1:
                  Vec3 delta = player.getDeltaMovement();
                  player.setDeltaMovement(delta.x, 0.42, delta.z);
                  this.moveSpeed = this.moveSpeed * this.burstBoostFactor.getValue();
                  break;
               case 2:
                  double difference = lastDist - getMoveSpeed(player);
                  this.moveSpeed = lastDist - difference;
                  break;
               default:
                  this.moveSpeed = lastDist - lastDist / 159.0;
            }

            setMoveSpeed(player, this.moveSpeed = Math.max(getMoveSpeed(player), this.moveSpeed));
            if (!player.verticalCollision
               && !client.level.noCollision(player, player.getBoundingBox().move(0.0, player.getDeltaMovement().y, 0.0))
               && !client.level.noCollision(player, player.getBoundingBox().move(0.0, -0.4, 0.0))) {
               Vec3 delta = player.getDeltaMovement();
               player.setDeltaMovement(delta.x, -0.001, delta.z);
            }

            this.stage++;
         }
      }
   }

   private void glide(Minecraft client, Player player) {
      if (isMoving(player)) {
         float forward = player.zza != 0.0F ? (float)(player.zza > 0.0F ? 1 : -1) : 0.0F;
         double yaw = Math.toRadians((double)(player.getYRot() + 90.0F));
         double cos = Math.cos(yaw);
         double sin = Math.sin(yaw);
         double mult = this.glideMultiplier.getValue();
         Vec3 delta = player.getDeltaMovement();
         if (!player.verticalCollision && !player.onGround()) {
            this.jumped = true;
            this.airTicks++;
            this.groundTicks = -5;
            double velocityY = delta.y;
            if (this.airTicks - 6 >= 0 && this.airTicks - 6 < GLIDE_RAMP.length) {
               this.setY(player, velocityY * (double)GLIDE_RAMP[this.airTicks - 6] * mult);
            }

            if (velocityY < -0.2 && velocityY > -0.24) {
               this.setY(player, velocityY * 0.7 * mult);
            } else if (velocityY < -0.25 && velocityY > -0.32) {
               this.setY(player, velocityY * 0.8 * mult);
            } else if (velocityY < -0.35 && velocityY > -0.8) {
               this.setY(player, velocityY * 0.98 * mult);
            }

            if (this.airTicks - 1 >= 0 && this.airTicks - 1 < GLIDE_MOTION.length) {
               double motion = (double)(GLIDE_MOTION[this.airTicks - 1] * 3.0F) * mult;
               player.setDeltaMovement((double)forward * motion * cos, player.getDeltaMovement().y, (double)forward * motion * sin);
            } else {
               player.setDeltaMovement(0.0, player.getDeltaMovement().y, 0.0);
            }
         } else {
            if (this.autoDisable.isEnabled() && this.jumped) {
               this.jumped = false;
               this.toggle();
               return;
            }

            this.airTicks = 0;
            this.groundTicks++;
            if (this.groundTicks <= 2) {
               double speed = (double)forward * 0.01 * mult;
               player.setDeltaMovement(speed * cos, player.getDeltaMovement().y, speed * sin);
            } else {
               double speed = (double)forward * 0.3 * mult;
               player.setDeltaMovement(speed * cos, 0.424, speed * sin);
            }
         }
      }
   }

   private void setY(Player player, double y) {
      Vec3 delta = player.getDeltaMovement();
      player.setDeltaMovement(delta.x, y, delta.z);
   }

   private static boolean isMoving(Player player) {
      return player.zza != 0.0F || player.xxa != 0.0F;
   }

   private static double getDir(Player player) {
      double dir = (double)(player.getYRot() + (float)(player.zza < 0.0F ? 180 : 0));
      if (player.xxa > 0.0F) {
         dir += (double)(-90.0F * (player.zza < 0.0F ? -0.5F : (player.zza > 0.0F ? 0.5F : 1.0F)));
      } else if (player.xxa < 0.0F) {
         dir += (double)(90.0F * (player.zza < 0.0F ? -0.5F : (player.zza > 0.0F ? 0.5F : 1.0F)));
      }

      return dir;
   }

   private static double getMoveSpeed(Player player) {
      double base = 0.2873;
      MobEffectInstance speed = player.getEffect(MobEffects.SPEED);
      if (speed != null) {
         base *= 1.0 + 0.2 * (double)(speed.getAmplifier() + 1);
      }

      return base;
   }

   private static void setMoveSpeed(Player player, double speed) {
      double forward = (double)player.zza;
      double strafe = (double)player.xxa;
      float yaw = player.getYRot();
      if (!isMoving(player)) {
         Vec3 delta = player.getDeltaMovement();
         player.setDeltaMovement(0.0, delta.y, 0.0);
      } else {
         if (forward != 0.0) {
            if (strafe > 0.0) {
               yaw += forward > 0.0 ? -45.0F : 45.0F;
            } else if (strafe < 0.0) {
               yaw += forward > 0.0 ? 45.0F : -45.0F;
            }
         }

         strafe = 0.0;
         if (forward > 0.0) {
            forward = 1.0;
         } else if (forward < 0.0) {
            forward = -1.0;
         }

         double cos = Math.cos(Math.toRadians((double)(yaw + 90.0F)));
         double sin = Math.sin(Math.toRadians((double)(yaw + 90.0F)));
         Vec3 delta = player.getDeltaMovement();
         player.setDeltaMovement(forward * speed * cos + strafe * speed * sin, delta.y, forward * speed * sin + strafe * speed * cos);
      }
   }
}
