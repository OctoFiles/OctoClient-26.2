package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import java.util.Locale;

public class DayCounter extends HudModule {
   private final BooleanSetting showDay = new BooleanSetting("Day", "Show the day number", true);
   private final BooleanSetting showTime = new BooleanSetting("Time", "Show the in-game clock", true);

   public DayCounter() {
      super("Day Counter", "World day and in-game clock", 'D');
      this.addSetting(this.showDay);
      this.addSetting(this.showTime);
      this.x = 4.0F;
      this.y = 150.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      if (ctx.mc.level != null) {
         long ticks = ctx.mc.level.getOverworldClockTime();
         int day = (int)(ticks / 24000L) + 1;
         int timeOfDay = (int)(ticks % 24000L);
         int hours = (timeOfDay / 1000 + 6) % 24;
         int minutes = timeOfDay % 1000 * 60 / 1000;
         String time = String.format(Locale.ROOT, "%02d:%02d", hours, minutes);
         boolean night = hours >= 18 || hours < 6;
         String icon = night ? "moon" : "sun";
         if (this.showDay.isEnabled() && this.showTime.isEnabled()) {
            this.pxStat(ctx, icon, "Day " + day, time, PX_TEXT);
         } else if (this.showDay.isEnabled()) {
            this.pxStat(ctx, icon, "Day " + day, null, PX_TEXT);
         } else if (this.showTime.isEnabled()) {
            this.pxStat(ctx, icon, time, null, PX_TEXT);
         }
      }
   }
}
