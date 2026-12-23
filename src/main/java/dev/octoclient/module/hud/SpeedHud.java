package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import java.util.Locale;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public class SpeedHud extends HudModule {
   private final BooleanSetting vertical = new BooleanSetting("Vertical", "Include Y speed", false);
   private float smoothed;
   private boolean primed;

   public SpeedHud() {
      super("Speed", "Movement in blocks per second", 'S');
      this.x = 4.0F;
      this.y = 4.0F;
      this.addSetting(this.vertical);
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      LocalPlayer player = ctx.player();
      if (player != null) {
         Vec3 delta = player.getDeltaMovement();
         double raw = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
         if (this.vertical.isEnabled()) {
            raw = delta.length();
         }

         float bps = (float)(raw * 20.0);
         if (!this.primed) {
            this.primed = true;
            this.smoothed = bps;
         }

         this.smoothed = this.smoothed + (bps - this.smoothed) * 0.25F;
         this.pxStat(ctx, "trend", String.format(Locale.ROOT, "%.2f", this.smoothed), "b/s", PX_TEXT);
      }
   }
}
