package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class AntiFreeze extends Module implements Module.Tickable, Module.WorldRenderable {
   private final NumberSetting threshold = new NumberSetting("threshold-ms", "Tick gap considered a freeze.", 250.0, 50.0, 2000.0, 50.0);
   private final BooleanSetting warn = new BooleanSetting("warn", "Prints a warning after a freeze.", true);
   private long lastTick;
   private long lastGapMs;
   private long worstGapMs;
   private long freezeCount;

   public AntiFreeze() {
      super("AntiFreeze", "Detects frozen game states and client stalls.", 'F');
      this.addSetting(this.threshold);
      this.addSetting(this.warn);
   }

   @Override
   protected void onDisable() {
      this.lastGapMs = 0L;
      this.worstGapMs = 0L;
      this.freezeCount = 0L;
      this.lastTick = 0L;
   }

   @Override
   public void onTick(Minecraft client) {
      long now = System.nanoTime();
      if (this.lastTick != 0L) {
         this.lastGapMs = (now - this.lastTick) / 1000000L;
         if (this.lastGapMs > (long)this.threshold.getInt()) {
            this.freezeCount++;
            this.worstGapMs = Math.max(this.worstGapMs, this.lastGapMs);
            if (this.warn.isEnabled() && client.player != null) {
               client.player.sendOverlayMessage(Component.literal("AntiFreeze: " + this.lastGapMs + " ms"));
            }
         }
      }

      this.lastTick = now;
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null) {
         String text = String.format(Locale.ROOT, "tick %d ms · stalls %d · worst %d ms", this.lastGapMs, this.freezeCount, this.worstGapMs);
         Viz.label(client.player.position().add(0.0, 2.2, 0.0), text, this.lastGapMs > (long)this.threshold.getInt() ? -48060 : -11141291);
      }
   }
}
