package com.nnpg.glazed.modules.esp;

import com.nnpg.glazed.GlazedAddon;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.CameraType;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.Vec3;

public class SkeletonESP extends Module {
   private final SettingGroup sgGeneral = this.settings.createGroup("General");
   private final Setting<SettingColor> color = this.sgGeneral
      .add(new ColorSetting.Builder().name("color").description("Color of the skeleton ESP").defaultValue(new SettingColor(255, 255, 255, 255)).build());
   private final Setting<Boolean> distanceColors = this.sgGeneral
      .add(
         new BoolSetting.Builder().name("distance-colors").description("Change skeleton color based on distance").defaultValue(Boolean.valueOf(false)).build()
      );
   private final Setting<Double> verticalOffset = this.sgGeneral
      .add(
         new DoubleSetting.Builder()
            .name("vertical-offset")
            .description("Fixed vertical offset for skeleton placement.")
            .defaultValue(1.35)
            .min(1.0)
            .max(1.6)
            .sliderRange(1.0, 1.6)
            .build()
      );
   private final Setting<Double> forwardOffset = this.sgGeneral
      .add(
         new DoubleSetting.Builder()
            .name("forward-offset")
            .description("Forward/back offset of skeleton from chest center.")
            .defaultValue(0.0)
            .min(-0.3)
            .max(0.3)
            .sliderRange(-0.3, 0.3)
            .build()
      );
   private final Setting<Double> horizontalOffset = this.sgGeneral
      .add(
         new DoubleSetting.Builder()
            .name("horizontal-offset")
            .description("Horizontal width of shoulders/arms.")
            .defaultValue(0.25)
            .min(0.0)
            .max(0.5)
            .sliderRange(0.0, 0.5)
            .build()
      );

   public SkeletonESP() {
      super(GlazedAddon.esp, "skeleton-esp", "Renders player skeletons inside players with correct offsets & rotation (no legs).");
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.mc.player != null && this.mc.level != null) {
         for (AbstractClientPlayer player : this.mc.level.players()) {
            if (this.mc.options.getCameraType() != CameraType.FIRST_PERSON || player != this.mc.player) {
               Vec3 basePos = player.getPosition(event.tickDelta);
               Color skeletonColor = this.distanceColors.get() ? this.getColorFromDistance(basePos) : new Color(this.color.get());
               double yawRad = Math.toRadians((double)(-player.yBodyRot));
               Vec3 chestBase = basePos.add(0.0, this.verticalOffset.get(), 0.0);
               if (player.isShiftKeyDown()) {
                  chestBase = chestBase.add(0.0, -0.2, 0.0);
               }

               Vec3 forwardVec = new Vec3(0.0, 0.0, this.forwardOffset.get()).yRot((float)yawRad);
               chestBase = chestBase.add(forwardVec);
               Vec3 leftShoulder = chestBase.add(new Vec3(-this.horizontalOffset.get(), 0.0, 0.0).yRot((float)yawRad));
               Vec3 rightShoulder = chestBase.add(new Vec3(this.horizontalOffset.get(), 0.0, 0.0).yRot((float)yawRad));
               Vec3 leftArmEnd = leftShoulder.add(0.0, -0.6, 0.0);
               Vec3 rightArmEnd = rightShoulder.add(0.0, -0.6, 0.0);
               Vec3 spineStart = basePos.add(forwardVec);
               Vec3 headTop = chestBase.add(0.0, 0.25, 0.0);
               event.renderer.line(spineStart.x, spineStart.y, spineStart.z, chestBase.x, chestBase.y, chestBase.z, skeletonColor);
               event.renderer.line(leftShoulder.x, leftShoulder.y, leftShoulder.z, rightShoulder.x, rightShoulder.y, rightShoulder.z, skeletonColor);
               event.renderer.line(leftShoulder.x, leftShoulder.y, leftShoulder.z, leftArmEnd.x, leftArmEnd.y, leftArmEnd.z, skeletonColor);
               event.renderer.line(rightShoulder.x, rightShoulder.y, rightShoulder.z, rightArmEnd.x, rightArmEnd.y, rightArmEnd.z, skeletonColor);
               event.renderer.line(chestBase.x, chestBase.y, chestBase.z, headTop.x, headTop.y, headTop.z, skeletonColor);
            }
         }
      }
   }

   private Color getColorFromDistance(Vec3 pos) {
      double distance = this.mc.player.position().distanceTo(pos);
      double percent = Math.min(1.0, distance / 60.0);
      int r;
      int g;
      if (percent < 0.33) {
         r = (int)(percent / 0.33 * 255.0);
         g = 255;
      } else if (percent < 0.66) {
         r = 255;
         g = 255 - (int)((percent - 0.33) / 0.33 * 90.0);
      } else {
         r = 255;
         g = 165 - (int)((percent - 0.66) / 0.34 * 165.0);
      }

      return new Color(r, g, 0, 255);
   }
}
