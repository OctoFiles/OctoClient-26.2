package dev.octoclient.module.hud;

import dev.octoclient.module.setting.ModeSetting;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;

public class ClockHud extends HudModule {
   private final ModeSetting source = new ModeSetting("Source", "Which clock to show", "Real time", List.of("Real time", "World time", "Both"));
   private final ModeSetting format = new ModeSetting("Format", "12h or 24h clock", "24h", List.of("24h", "12h"));
   private static final DateTimeFormatter F24 = DateTimeFormatter.ofPattern("HH:mm");
   private static final DateTimeFormatter F12 = DateTimeFormatter.ofPattern("hh:mm a");

   public ClockHud() {
      super("Clock", "Real or in-game time", 'C');
      this.x = 4.0F;
      this.y = 4.0F;
      this.addSetting(this.source);
      this.addSetting(this.format);
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      DateTimeFormatter fmt = "12h".equals(this.format.getValue()) ? F12 : F24;
      String mode = this.source.getValue();
      String line;
      if ("World time".equals(mode)) {
         line = this.worldTime(ctx);
      } else if ("Both".equals(mode)) {
         line = this.worldTime(ctx) + "  " + LocalDateTime.now().format(fmt);
      } else {
         line = LocalDateTime.now().format(fmt);
      }

      this.pxStat(ctx, "clock", line, null, PX_TEXT);
   }

   private String worldTime(HudDrawContext ctx) {
      ClientLevel level = ctx.mc.level;
      if (level == null) {
         return "--:--";
      } else {
         long ticks = level.getOverworldClockTime() % 24000L;
         long minutes = (ticks + 6000L) % 24000L * 60L / 1000L;
         LocalTime time = LocalTime.of((int)(minutes / 60L % 24L), (int)(minutes % 60L));
         return time.format("12h".equals(this.format.getValue()) ? F12 : F24);
      }
   }
}
