package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.CameraType;
import net.minecraft.util.Mth;

public class GlazedFreelook extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> seeThroughWalls = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("see-through-walls")
            .description("Let the camera pass through blocks instead of pulling in against them.")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   public float yaw;
   public float pitch;
   public float previousYaw;
   public float previousPitch;
   private CameraType savedPerspective;

   public GlazedFreelook() {
      super(GlazedAddon.CATEGORY, "glazed-freelook", "Look around without turning the way you walk.");
   }

   @Override
   public void onActivate() {
      if (this.mc.player != null && this.mc.options != null) {
         this.yaw = this.mc.player.getYRot();
         this.pitch = this.mc.player.getXRot();
         this.previousYaw = this.yaw;
         this.previousPitch = this.pitch;
         this.savedPerspective = this.mc.options.getCameraType();
         this.mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      } else {
         this.toggle();
      }
   }

   @Override
   public void onDeactivate() {
      this.restoreView();
   }

   @EventHandler
   private void onGameLeft(GameLeftEvent event) {
      this.restoreView();
      this.toggle();
   }

   private void restoreView() {
      if (this.mc.options != null) {
         this.mc.options.setCameraType(this.savedPerspective != null ? this.savedPerspective : CameraType.FIRST_PERSON);
      }
   }

   public boolean allowCameraNoClip() {
      return this.seeThroughWalls.get();
   }

   public void updateRotation(double deltaYaw, double deltaPitch) {
      this.previousYaw = this.yaw;
      this.previousPitch = this.pitch;
      this.yaw += (float)deltaYaw;
      this.pitch += (float)deltaPitch;
      this.yaw = Mth.wrapDegrees(this.yaw);
      this.pitch = Mth.clamp(this.pitch, -90.0F, 90.0F);
   }

   public double getInterpolatedYaw(float partialTicks) {
      return (double)this.yaw;
   }

   public double getInterpolatedPitch(float partialTicks) {
      return (double)this.pitch;
   }
}
