package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public class RTPBaseFinder extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private BlockPos currentTarget = null;
   private boolean waitingForTeleport = false;
   private long lastTeleportTime = 0L;

   public RTPBaseFinder() {
      super(GlazedAddon.CATEGORY, "rtp-base-finder", "Aimbots downward, holds left click to mine to Y=-58, then runs /rtp east.");
   }

   @Override
   public void onActivate() {
      this.currentTarget = this.mc.player.blockPosition().below();
      this.waitingForTeleport = false;
      if (this.notifications.get()) {
         this.info("RTPBaseFinder activated. Mining straight down.", new Object[0]);
      }
   }

   @Override
   public void onDeactivate() {
      this.releaseLeftClick();
      if (this.notifications.get()) {
         this.info("RTPBaseFinder disabled.", new Object[0]);
      }
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.level != null && this.mc.options != null && this.mc.gui.screen() == null) {
         if (this.waitingForTeleport) {
            if (System.currentTimeMillis() - this.lastTeleportTime > 3000L) {
               this.currentTarget = this.mc.player.blockPosition().below();
               this.waitingForTeleport = false;
            }
         } else {
            this.aimDownward();
            if (this.currentTarget != null && this.currentTarget.getY() > -58) {
               this.holdLeftClick();
               if (this.mc.level.getBlockState(this.currentTarget).isAir()) {
                  this.currentTarget = this.currentTarget.below();
               }
            } else {
               this.triggerTeleport();
            }
         }
      }
   }

   private void aimDownward() {
      this.mc.player.setXRot(90.0F);
      Vec3 eyePos = this.mc.player.getEyePosition();
      Vec3 targetVec = Vec3.atCenterOf(this.currentTarget);
      Vec3 dir = targetVec.subtract(eyePos).normalize();
      float yaw = (float)Math.toDegrees(Math.atan2(-dir.x, dir.z));
      this.mc.player.setYRot(yaw);
   }

   private void holdLeftClick() {
      KeyMapping.set(this.mc.options.keyAttack.getDefaultKey(), true);
   }

   private void releaseLeftClick() {
      KeyMapping.set(this.mc.options.keyAttack.getDefaultKey(), false);
   }

   private void triggerTeleport() {
      this.releaseLeftClick();
      this.mc.player.connection.sendCommand("rtp east");
      this.lastTeleportTime = System.currentTimeMillis();
      this.waitingForTeleport = true;
      if (this.notifications.get()) {
         this.info("Reached Y=-58. Teleporting east.", new Object[0]);
      }
   }
}
