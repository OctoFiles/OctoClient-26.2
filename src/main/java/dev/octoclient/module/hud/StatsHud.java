package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.util.ClickCounter;
import dev.octoclient.util.FpsCounter;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

public class StatsHud extends HudModule {
   private final ModeSetting mode = new ModeSetting("Mode", "Layout style", "Pill", List.of("Pill", "Plain"));
   private final BooleanSetting showFps = new BooleanSetting("FPS", "Show frames per second", true);
   private final BooleanSetting showCps = new BooleanSetting("CPS", "Show clicks per second", true);
   private final BooleanSetting showPing = new BooleanSetting("Ping", "Show server latency", true);

   public StatsHud() {
      super("Stats", "FPS, CPS and ping counter", 'S');
      this.addSetting(this.mode);
      this.addSetting(this.showFps);
      this.addSetting(this.showCps);
      this.addSetting(this.showPing);
      this.x = 4.0F;
      this.y = 40.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      Minecraft mc = ctx.mc;
      if (mc.player != null) {
         List<String> parts = new ArrayList<>();
         if (this.showFps.isEnabled()) {
            parts.add(FpsCounter.get().getFps() + " FPS");
         }

         if (this.showCps.isEnabled()) {
            ClickCounter clicks = ClickCounter.get();
            parts.add(clicks.getLeftCps() + " · " + clicks.getRightCps() + " CPS");
         }

         if (this.showPing.isEnabled()) {
            int ping = ping(mc);
            if (ping >= 0) {
               parts.add(ping + " ms");
            }
         }

         if (parts.isEmpty()) {
            this.width = 0.0F;
            this.height = 0.0F;
         } else {
            String value = parts.remove(0);
            String label = parts.isEmpty() ? null : String.join(" · ", parts);
            this.pxStat(ctx, "activity", value, label, PX_TEXT);
         }
      }
   }

   private static int ping(Minecraft mc) {
      ClientPacketListener connection = mc.getConnection();
      if (connection != null && mc.player != null) {
         PlayerInfo info = connection.getPlayerInfo(mc.player.getUUID());
         return info == null ? -1 : info.getLatency();
      } else {
         return -1;
      }
   }
}
