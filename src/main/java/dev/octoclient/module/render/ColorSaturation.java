package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.render.ColorSaturationPost;

/** World color grading, ported 1:1 from Polyfrost's ColorSaturation mod. */
public class ColorSaturation extends Module {
   private static ColorSaturation cached;
   private final NumberSetting saturation = new NumberSetting(
      "Saturation Strength", "Crank it up for punchier colors, or down for grayscale", 1.0, -1.0, 5.0, 0.05
   );
   private final NumberSetting contrast = new NumberSetting("Contrast", "How far apart bright and dark colors are", 1.0, 0.0, 2.0, 0.05);
   private final NumberSetting brightness = new NumberSetting("Brightness", "Brighten or darken the world", 1.0, 0.0, 2.0, 0.05);
   private final NumberSetting hue = new NumberSetting("Hue Shift", "Rotate every color around the color wheel", 0.0, -180.0, 180.0, 1.0);

   public ColorSaturation() {
      super("Color Saturation", "Recolors your world: saturation, contrast, brightness and hue shift", 'C');
      this.addSetting(this.saturation);
      this.addSetting(this.contrast);
      this.addSetting(this.brightness);
      this.addSetting(this.hue);
   }

   @Override
   public void setEnabled(boolean enabled) {
      if (enabled && !this.isEnabled()) {
         ColorSaturationPost.reset();
      }

      super.setEnabled(enabled);
   }

   /** The active module when it is on and changes at least one value, otherwise null. */
   public static ColorSaturation active() {
      ColorSaturation module = cached;
      if (module == null) {
         cached = module = ModuleManager.get().byName("Color Saturation", ColorSaturation.class).orElse(null);
      }

      return module != null && module.isEnabled() && !module.isIdentity() ? module : null;
   }

   public boolean isIdentity() {
      return Math.abs(this.saturation.getFloat() - 1.0F) < 1.0E-4F
         && Math.abs(this.contrast.getFloat() - 1.0F) < 1.0E-4F
         && Math.abs(this.brightness.getFloat() - 1.0F) < 1.0E-4F
         && Math.abs(this.hue.getFloat()) < 1.0E-4F;
   }

   public float saturationStrength() {
      return this.saturation.getFloat();
   }

   public float contrast() {
      return this.contrast.getFloat();
   }

   public float brightness() {
      return this.brightness.getFloat();
   }

   public float hueShift() {
      return this.hue.getFloat();
   }
}
