package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.util.ClickCounter;

public class CpsHud extends HudModule {
   private final NumberSetting scale = new NumberSetting("Scale", "Size of the widget", 1.0, 0.7, 2.0, 0.1);
   private final BooleanSetting showBoth = new BooleanSetting("Show Both", "Show LMB and RMB CPS", true);

   public CpsHud() {
      super("CPS", "Clicks per second counter", 'C');
      this.addSetting(this.scale);
      this.addSetting(this.showBoth);
      this.x = 10.0F;
      this.y = 40.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      ClickCounter clicks = ClickCounter.get();
      String value;
      if (this.showBoth.isEnabled()) {
         value = clicks.getLeftCps() + " · " + clicks.getRightCps();
      } else {
         value = Integer.toString(clicks.getLeftCps() + clicks.getRightCps());
      }

      this.pxStat(ctx, "mouse", value, "CPS", PX_TEXT);
   }
}
