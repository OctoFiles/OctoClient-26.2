package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.Locale;
import net.minecraft.client.Minecraft;

public class Timer extends Module implements Module.Tickable, Module.WorldRenderable {
   private final NumberSetting speed = new NumberSetting("speed", "Simulated speed used for the comparison.", 1.0, 0.2, 3.0, 0.05);
   private final BooleanSetting showHud = new BooleanSetting("show-hud", "Draws the measured tick rate above the player.", true);
   private long lastTickNanos;
   private double measuredTicksPerSecond = 20.0;

   public Timer() {
      super("Timer", "Compares the simulated game speed with the real tick rate.", 'T');
      this.addSetting(this.speed);
      this.addSetting(this.showHud);
   }

   @Override
   public void onTick(Minecraft client) {
      long now = System.nanoTime();
      if (this.lastTickNanos != 0L) {
         double delta = (double)(now - this.lastTickNanos) / 1.0E9;
         if (delta > 0.0 && delta < 1.0) {
            double instant = 1.0 / delta;
            this.measuredTicksPerSecond = this.measuredTicksPerSecond + (instant - this.measuredTicksPerSecond) * 0.05;
         }
      }

      this.lastTickNanos = now;
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (this.showHud.isEnabled() && client.player != null) {
         String text = String.format(Locale.ROOT, "%.1f tps  ·  sim x%.2f", this.measuredTicksPerSecond, this.speed.getValue());
         Viz.label(client.player.position().add(0.0, 2.4, 0.0), text, -8394497);
      }
   }
}
