package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;

public class SwingSpeed extends Module {
   public static SwingSpeed INSTANCE;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   public final Setting<Double> level = this.sgGeneral
      .add(
         new DoubleSetting.Builder()
            .name("level")
            .description("5 = normal vanilla speed. Lower = slower, higher = faster.")
            .defaultValue(1.0)
            .min(1.0)
            .max(10.0)
            .sliderMin(1.0)
            .sliderMax(10.0)
            .build()
      );

   public SwingSpeed() {
      super(GlazedAddon.CATEGORY, "swing-speed", "Speeds up or slows down your hand swing/mining animation.");
      INSTANCE = this;
   }

   public double getMultiplier() {
      return this.level.get() / 5.0;
   }
}
