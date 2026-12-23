package dev.octoclient.module.render;

import dev.octoclient.mixin.OptionInstanceAccessor;
import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;

public class Fullbright extends Module implements Module.Tickable {
   private final NumberSetting brightness = new NumberSetting("Brightness", "Gamma multiplier", 15.0, 1.0, 30.0, 0.5);
   private double previousGamma = 0.5;
   private boolean capturedGamma;

   public Fullbright() {
      super("Fullbright", "See in the dark", ModuleCategory.SECRET, 'B');
      this.addSetting(this.brightness);
   }

   @Override
   protected void onEnable() {
      this.capturedGamma = false;
   }

   @Override
   protected void onDisable() {
      if (this.capturedGamma) {
         applyGamma(this.previousGamma);
         this.capturedGamma = false;
      }
   }

   @Override
   public void onTick(Minecraft client) {
      if (!this.capturedGamma) {
         this.previousGamma = client.options.gamma().get();
         this.capturedGamma = true;
      }

      applyGamma(this.brightness.getSnapped());
   }

   public void onGammaChanged() {
      if (this.isEnabled()) {
         applyGamma(this.brightness.getSnapped());
      }
   }

   private static void applyGamma(double gamma) {
      OptionInstance<Double> gammaOption = Minecraft.getInstance().options.gamma();
      ((OptionInstanceAccessor)(Object)gammaOption).octoclient$forceValue(gamma);
   }
}
