package dev.octoclient.module.hud;

import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.util.ServerTpsTracker;
import java.util.Locale;

public class TpsHud extends HudModule {
   private final NumberSetting lowThreshold = new NumberSetting("Low TPS Threshold", "Mark TPS below this value as low", 18.0, 1.0, 20.0, 0.5);
   private final ColorSetting normalColor = new ColorSetting("Normal Color", "Color at or above the threshold", -12397678);
   private final ColorSetting lowColor = new ColorSetting("Low Color", "Color below the threshold", -41107);

   public TpsHud() {
      super("TPS", "Estimate server ticks per second", 'T');
      this.addSetting(this.lowThreshold);
      this.addSetting(this.normalColor);
      this.addSetting(this.lowColor);
      this.x = 4.0F;
      this.y = 46.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      double tps = ServerTpsTracker.getTps();
      String value = tps < 0.0 ? "—" : String.format(Locale.ROOT, "%.1f", tps);
      int color = tps >= 0.0 && tps < this.lowThreshold.getSnapped() ? this.lowColor.getValue() : (tps < 0.0 ? PX_LABEL : this.normalColor.getValue());
      this.pxStat(ctx, "zap", value, "TPS", color);
   }
}
