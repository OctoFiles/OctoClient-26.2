package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.ColorSetting;

public class GlintColorizer extends Module {
   private static GlintColorizer instance;
   private final ColorSetting color = new ColorSetting("Glint Color", "Enchantment glint color and opacity", -5085185);

   public GlintColorizer() {
      super("Glint Colorizer", "Customize the enchantment glint color", 'G');
      this.addSetting(this.color);
      instance = this;
   }

   public static boolean active() {
      return instance != null && instance.isEnabled();
   }

   public static int color() {
      return instance == null ? -1 : instance.color.getValue();
   }
}
