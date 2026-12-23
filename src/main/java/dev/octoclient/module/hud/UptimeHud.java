package dev.octoclient.module.hud;

import dev.octoclient.module.setting.ModeSetting;
import java.util.List;
import java.util.Locale;

public class UptimeHud extends HudModule {
   private final long startedAt = System.currentTimeMillis();
   private final ModeSetting format = new ModeSetting("Format", "Choose uptime formatting", "Clock", List.of("Clock", "Compact"));

   public UptimeHud() {
      super("Uptime", "How long the game has been open", 'U');
      this.addSetting(this.format);
      this.x = 4.0F;
      this.y = 28.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      long seconds = Math.max(0L, (System.currentTimeMillis() - this.startedAt) / 1000L);
      long days = seconds / 86400L;
      long hours = seconds % 86400L / 3600L;
      long minutes = seconds % 3600L / 60L;
      long remainingSeconds = seconds % 60L;
      String text = this.format.getValue().equals("Compact")
         ? (days > 0L ? days + "d " : "") + String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, remainingSeconds)
         : String.format(Locale.ROOT, "%02d:%02d:%02d", hours, minutes, remainingSeconds);
      this.pxStat(ctx, "activity", text, "Uptime", PX_TEXT);
   }
}
