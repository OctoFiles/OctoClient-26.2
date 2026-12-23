package com.nnpg.glazed.modules.esp;

import com.nnpg.glazed.GlazedAddon;
import java.util.stream.StreamSupport;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class DrownedTridentESP extends Module {
   private final SettingGroup sgRender = this.settings.createGroup("Rendering");
   private final Setting<SettingColor> color = this.sgRender
      .add(new ColorSetting.Builder().name("color").description("Color of the ESP box and lines.").defaultValue(new SettingColor(50, 255, 100, 200)).build());
   private final Setting<Double> lineWidth = this.sgRender
      .add(
         new DoubleSetting.Builder().name("line-width").description("Thickness of the outline lines.").defaultValue(1.5).min(0.5).sliderRange(0.5, 5.0).build()
      );
   private final Setting<DrownedTridentESP.RenderMode> mode = this.sgRender
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("mode"))
                  .description("How the ESP should be rendered."))
               .defaultValue(DrownedTridentESP.RenderMode.Both))
            .build()
      );
   private final Setting<Boolean> tracers = this.sgRender
      .add(
         new BoolSetting.Builder()
            .name("tracers")
            .description("Draw tracers from the player to Drowned holding tridents.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<SettingColor> tracerColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("tracer-color")
            .description("Color of the tracers.")
            .defaultValue(new SettingColor(255, 50, 50, 200))
            .visible(this.tracers::get)
            .build()
      );

   public DrownedTridentESP() {
      super(GlazedAddon.esp, "drowned-trident-esp", "Highlights Drowned mobs holding tridents with optional tracers.");
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.mc.player != null && this.mc.level != null) {
         Vec3 playerPos = this.mc.player.getPosition(event.tickDelta);
         StreamSupport.stream(this.mc.level.entitiesForRendering().spliterator(), false)
            .filter(entity -> entity instanceof Drowned)
            .map(entity -> (Drowned)entity)
            .filter(this::isHoldingTrident)
            .forEach(drowned -> {
               AABB box = drowned.getBoundingBox();
               Color fillColor = new Color(this.color.get());
               Color lineColor = new Color(this.color.get());
               if (this.mode.get() == DrownedTridentESP.RenderMode.Box || this.mode.get() == DrownedTridentESP.RenderMode.Both) {
                  event.renderer.box(box, fillColor, lineColor, ShapeMode.Sides, 0);
               }

               if (this.mode.get() == DrownedTridentESP.RenderMode.Lines || this.mode.get() == DrownedTridentESP.RenderMode.Both) {
                  event.renderer.box(box, fillColor, lineColor, ShapeMode.Lines, 0);
               }

               if (this.tracers.get()) {
                  Vec3 entityPos = drowned.position().add(0.0, (double)drowned.getBbHeight() / 2.0, 0.0);
                  Vec3 startPos;
                  if (this.mc.options.getCameraType().isFirstPerson()) {
                     Vec3 lookDir = this.mc.player.getLookAngle();
                     startPos = playerPos.add(0.0, (double)this.mc.player.getEyeHeight(this.mc.player.getPose()), 0.0).add(lookDir.scale(0.5));
                  } else {
                     startPos = playerPos.add(0.0, (double)this.mc.player.getEyeHeight(this.mc.player.getPose()), 0.0);
                  }

                  Color tracerCol = new Color(this.tracerColor.get());
                  event.renderer.line(startPos.x, startPos.y, startPos.z, entityPos.x, entityPos.y, entityPos.z, tracerCol);
               }
            });
      }
   }

   private boolean isHoldingTrident(Drowned drowned) {
      return drowned.getItemInHand(InteractionHand.MAIN_HAND).getItem() == Items.TRIDENT
         || drowned.getItemInHand(InteractionHand.OFF_HAND).getItem() == Items.TRIDENT;
   }

   public static enum RenderMode {
      Lines,
      Box,
      Both;
   }
}
