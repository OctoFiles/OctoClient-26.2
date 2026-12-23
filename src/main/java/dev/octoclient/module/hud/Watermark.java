package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.util.FpsCounter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;

public class Watermark extends HudModule {
   private final BooleanSetting showStats = new BooleanSetting("Stats", "Show FPS and ping line", true);

   public Watermark() {
      super("Watermark", "Client branding with FPS / ping", 'O');
      this.addSetting(this.showStats);
      this.x = 4.0F;
      this.y = 4.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      String name = "OctoClient";
      String version = "v1.0.0";
      String stats = this.statsLine(ctx);
      float nameW = (float)ctx.textWidth(name);
      float versionW = (float)ctx.textWidth(version) * 0.8F;
      float contentW = nameW + 4.0F + versionW;
      if (stats != null) {
         contentW = Math.max(contentW, (float)ctx.textWidth(stats) * 0.85F);
      }

      float w = 22.0F + contentW + 7.0F;
      float h = stats == null ? 20.0F : 30.0F;
      int ix = (int)this.x;
      int iy = (int)this.y;
      this.width = w;
      this.height = h;
      this.pxPanel(ctx, ix, iy, (int)Math.ceil(w), (int)h);
      pxIcon(ctx, "diamond", this.x + 12.0F, this.y + 10.0F, 10.0F, this.color());
      pxText(ctx, name, this.x + 22.0F, this.y + 5.5F, PX_TEXT);
      pxTextScaled(ctx, version, this.x + 22.0F + nameW + 4.0F, this.y + 6.8F, PX_LABEL, 0.8F);
      if (stats != null) {
         pxTextScaled(ctx, stats, this.x + 22.0F, this.y + 18.5F, PX_LABEL, 0.85F);
      }
   }

   private String statsLine(HudDrawContext ctx) {
      if (!this.showStats.isEnabled()) {
         return null;
      } else {
         StringBuilder sb = new StringBuilder();
         sb.append(FpsCounter.get().getFps()).append(" FPS");
         int ping = this.ping();
         if (ping >= 0) {
            sb.append("  ·  ").append(ping).append(" ms");
         }

         return sb.toString();
      }
   }

   private int ping() {
      ClientPacketListener connection = Minecraft.getInstance().getConnection();
      LocalPlayer player = Minecraft.getInstance().player;
      if (connection != null && player != null) {
         PlayerInfo info = connection.getPlayerInfo(player.getUUID());
         return info == null ? -1 : info.getLatency();
      } else {
         return -1;
      }
   }
}
