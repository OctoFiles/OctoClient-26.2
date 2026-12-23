package com.nnpg.glazed.modules.pvp;

import com.nnpg.glazed.GlazedAddon;
import java.util.Random;
import java.util.Set;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EntityTypeListSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.entity.EntityUtils;
import meteordevelopment.meteorclient.utils.entity.SortPriority;
import meteordevelopment.meteorclient.utils.entity.Target;
import meteordevelopment.meteorclient.utils.entity.TargetUtils;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class AimAssist extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private final SettingGroup sgSpeed = this.settings.createGroup("Aim Speed");
   private final SettingGroup sgBypass = this.settings.createGroup("Grim Bypass");
   private final Setting<Set<EntityType<?>>> entities = this.sgGeneral
      .add(new EntityTypeListSetting.Builder().name("entities").description("Entities to aim at.").defaultValue(Set.of(EntityTypes.PLAYER)).build());
   private final Setting<Double> range = this.sgGeneral
      .add(
         new DoubleSetting.Builder()
            .name("range")
            .description("The range at which an entity can be targeted.")
            .defaultValue(5.0)
            .min(0.0)
            .sliderRange(0.0, 10.0)
            .build()
      );
   private final Setting<Double> fov = this.sgGeneral
      .add(
         new DoubleSetting.Builder()
            .name("fov")
            .description("Will only aim entities in the FOV.")
            .defaultValue(360.0)
            .min(0.0)
            .max(360.0)
            .sliderRange(0.0, 360.0)
            .build()
      );
   private final Setting<Boolean> ignoreWalls = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("ignore-walls")
            .description("Whether or not to ignore aiming through walls.")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<SortPriority> priority = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("priority"))
                  .description("How to filter targets within range."))
               .defaultValue(SortPriority.LowestHealth))
            .build()
      );
   private final Setting<Target> bodyTarget = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("aim-target"))
                  .description("Which part of the entities body to aim at."))
               .defaultValue(Target.Body))
            .build()
      );
   private final Setting<Boolean> instant = this.sgSpeed
      .add(new BoolSetting.Builder().name("instant-look").description("Instantly looks at the entity.").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<Double> speed = this.sgSpeed
      .add(
         new DoubleSetting.Builder()
            .name("speed")
            .description("How fast to aim at the entity.")
            .defaultValue(5.0)
            .min(0.0)
            .sliderRange(0.0, 20.0)
            .visible(() -> !this.instant.get())
            .build()
      );
   private final Setting<Boolean> randomizeRotation = this.sgBypass
      .add(
         new BoolSetting.Builder()
            .name("randomize-rotation")
            .description("Add random noise to rotations to bypass Grim AC v3.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Double> randomNoise = this.sgBypass
      .add(
         new DoubleSetting.Builder()
            .name("random-noise")
            .description("Amount of random noise to add to rotations.")
            .defaultValue(0.5)
            .min(0.0)
            .max(3.0)
            .sliderRange(0.0, 3.0)
            .visible(this.randomizeRotation::get)
            .build()
      );
   private final Setting<Double> maxRotationDelta = this.sgBypass
      .add(
         new DoubleSetting.Builder()
            .name("max-rotation-delta")
            .description("Maximum rotation change per tick to bypass Grim AC v3.")
            .defaultValue(2.5)
            .min(0.5)
            .max(10.0)
            .sliderRange(0.5, 10.0)
            .build()
      );
   private final Random random = new Random();
   private Entity target;

   public AimAssist() {
      super(GlazedAddon.pvp, "aim-assist", "Automatically aims at entities, with Grim AC v3 bypass.");
   }

   @Override
   public void onActivate() {
      if (this.mc.player != null && this.mc.level != null) {
         this.target = null;
         if (this.notifications.get()) {
            ChatUtils.info("AimAssist activated. Targeting range: " + this.range.get() + " blocks.");
         }
      } else {
         if (this.notifications.get()) {
            ChatUtils.error("Cannot activate AimAssist: Player or world is null!");
         }

         this.toggle();
      }
   }

   @Override
   public void onDeactivate() {
      this.target = null;
      if (this.notifications.get()) {
         ChatUtils.info("AimAssist deactivated.");
      }
   }

   @EventHandler
   private void onTick(TickEvent.Post event) {
      this.target = TargetUtils.get(entity -> {
         if (!entity.isAlive()) {
            return false;
         } else if (!PlayerUtils.isWithin(entity, this.range.get())) {
            return false;
         } else if (!this.ignoreWalls.get() && !PlayerUtils.canSeeEntity(entity)) {
            return false;
         } else if (entity == this.mc.player || !this.entities.get().contains(entity.getType())) {
            return false;
         } else {
            return entity instanceof Player && !Friends.get().shouldAttack((Player)entity) ? false : this.isInFov(entity, this.fov.get());
         }
      }, this.priority.get());
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.target != null) {
         this.aim(this.target, event.tickDelta, this.instant.get());
      }
   }

   private void aim(Entity target, float delta, boolean instant) {
      Vec3 pos = target.getPosition(delta);
      Vec3 targetPos = new Vec3(pos.x, pos.y, pos.z);
      switch ((Target)this.bodyTarget.get()) {
         case Head:
            targetPos = targetPos.add(0.0, (double)target.getEyeHeight(target.getPose()), 0.0);
            break;
         case Body:
            targetPos = targetPos.add(0.0, (double)(target.getEyeHeight(target.getPose()) / 2.0F), 0.0);
      }

      double deltaX = targetPos.x - this.mc.player.getX();
      double deltaZ = targetPos.z - this.mc.player.getZ();
      double deltaY = targetPos.y - (this.mc.player.getY() + (double)this.mc.player.getEyeHeight(this.mc.player.getPose()));
      double angle = Math.toDegrees(Math.atan2(deltaZ, deltaX)) - 90.0;
      if (this.randomizeRotation.get()) {
         angle += (double)(this.random.nextFloat() - 0.5F) * this.randomNoise.get() * 2.0;
      }

      if (instant) {
         this.mc.player.setYRot((float)angle);
      } else {
         double deltaAngle = Mth.wrapDegrees(angle - (double)this.mc.player.getYRot());
         double toRotate = Math.min(Math.abs(deltaAngle), this.speed.get() * (double)delta);
         toRotate = Math.copySign(toRotate, deltaAngle);
         if (Math.abs(toRotate) > this.maxRotationDelta.get()) {
            toRotate = Math.copySign(this.maxRotationDelta.get(), toRotate);
         }

         this.mc.player.setYRot(this.mc.player.getYRot() + (float)toRotate);
      }

      double idk = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
      angle = -Math.toDegrees(Math.atan2(deltaY, idk));
      if (this.randomizeRotation.get()) {
         angle += (double)(this.random.nextFloat() - 0.5F) * this.randomNoise.get() * 2.0;
      }

      if (instant) {
         this.mc.player.setXRot((float)angle);
      } else {
         double deltaAngle = Mth.wrapDegrees(angle - (double)this.mc.player.getXRot());
         double toRotate = Math.min(Math.abs(deltaAngle), this.speed.get() * (double)delta);
         toRotate = Math.copySign(toRotate, deltaAngle);
         if (Math.abs(toRotate) > this.maxRotationDelta.get()) {
            toRotate = Math.copySign(this.maxRotationDelta.get(), toRotate);
         }

         this.mc.player.setXRot(this.mc.player.getXRot() + (float)toRotate);
      }
   }

   private boolean isInFov(Entity entity, double fov) {
      if (fov >= 360.0) {
         return true;
      } else {
         Vec3 entityPos = entity.position();
         Vec3 playerPos = this.mc.player.getEyePosition();
         Vec3 direction = entityPos.subtract(playerPos).normalize();
         double yaw = Math.toDegrees(Math.atan2(direction.z, direction.x)) - 90.0;
         double pitch = -Math.toDegrees(Math.asin(direction.y));
         double yawDiff = Mth.wrapDegrees(yaw - (double)this.mc.player.getYRot());
         double pitchDiff = Mth.wrapDegrees(pitch - (double)this.mc.player.getXRot());
         return Math.sqrt(yawDiff * yawDiff + pitchDiff * pitchDiff) <= fov / 2.0;
      }
   }

   @Override
   public String getInfoString() {
      return EntityUtils.getName(this.target);
   }
}
