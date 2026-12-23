package dev.octoclient.module.hud;

import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

public class PingHud extends HudModule {
   private final NumberSetting widthSetting = new NumberSetting("Width", "Fixed widget width; zero sizes to its text", 0.0, 0.0, 400.0, 1.0);
   private final NumberSetting heightSetting = new NumberSetting("Height", "Fixed widget height; zero sizes to its text", 0.0, 0.0, 100.0, 1.0);
   private final NumberSetting goodPing = new NumberSetting("Good Ping Up To", "Upper bound for good ping in ms", 50.0, 0.0, 500.0, 5.0);
   private final NumberSetting mediumPing = new NumberSetting("Medium Ping Up To", "Upper bound for medium ping in ms", 100.0, 1.0, 1000.0, 5.0);
   private final ColorSetting color = new ColorSetting("Color", "Ping text color when dynamic coloring is disabled", -1);
   private final ColorSetting goodColor = new ColorSetting("Good Ping Color", "Color for low latency", -12397678);
   private final ColorSetting mediumColor = new ColorSetting("Medium Ping Color", "Color for moderate latency", -14249);
   private final ColorSetting badColor = new ColorSetting("Bad Ping Color", "Color for high latency or unavailable ping", -41107);
   private final TextSetting textFormat = new TextSetting("Text Format", "Use {ping} for the current latency", "{ping} ms", 48);
   private final BooleanSetting dynamicPadding = new BooleanSetting("Dynamic Padding", "Size padding to the rendered text", true);
   private final BooleanSetting showHud = new BooleanSetting("Show HUD", "Show the ping widget on the in-game HUD", true);
   private final BooleanSetting usePingColor = new BooleanSetting("Use Ping Color", "Color the widget by latency", true);
   private final BooleanSetting showInTab = new BooleanSetting("Show in Tab", "Append local ping to your name in the player list", false);

   public PingHud() {
      super("Ping", "Show your ping to server", 'P');
      this.addSetting(this.textFormat);
      this.addSetting(this.color);
      this.addSetting(this.dynamicPadding);
      this.addSetting(this.widthSetting);
      this.addSetting(this.heightSetting);
      this.addSetting(this.showHud);
      this.addSetting(this.usePingColor);
      this.addSetting(this.showInTab);
      this.addSetting(this.goodPing);
      this.addSetting(this.mediumPing);
      this.addSetting(this.goodColor);
      this.addSetting(this.mediumColor);
      this.addSetting(this.badColor);
      this.x = 10.0F;
      this.y = 70.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      if (!this.showHud.isEnabled()) {
         this.width = 0.0F;
         this.height = 0.0F;
      } else {
         int ping = this.getPing();
         String text = this.textFormat.getValue().replace("{ping}", ping >= 0 ? Integer.toString(ping) : "N/A");
         int pingColor = ping < 0
            ? this.badColor.getValue()
            : (
               ping <= this.goodPing.getInt()
                  ? this.goodColor.getValue()
                  : (ping <= Math.max(this.goodPing.getInt() + 1, this.mediumPing.getInt()) ? this.mediumColor.getValue() : this.badColor.getValue())
            );
         int textColor = this.usePingColor.isEnabled() ? pingColor : this.color.getValue();
         boolean custom = !this.dynamicPadding.isEnabled() || this.widthSetting.getInt() != 0 || this.heightSetting.getInt() != 0;
         if (!custom && "{ping} ms".equals(this.textFormat.getValue())) {
            boolean local = Minecraft.getInstance().hasSingleplayerServer();
            if (local) {
               this.pxStat(ctx, "wifi", "Local", null, PX_TEXT);
            } else {
               this.pxStat(ctx, "wifi", ping < 0 ? "—" : Integer.toString(ping), "ms", ping < 0 ? PX_PINK : textColor);
            }
            return;
         }

         int textW = ctx.textWidth(text);
         int textH = ctx.textHeight();
         int pad = this.dynamicPadding.isEnabled() ? 7 : 0;
         int widgetWidth = this.widthSetting.getInt() == 0 ? textW + pad * 2 : Math.max(this.widthSetting.getInt(), textW);
         int widgetHeight = this.heightSetting.getInt() == 0 ? 20 : Math.max(this.heightSetting.getInt(), textH + 6);
         this.width = (float)widgetWidth;
         this.height = (float)widgetHeight;
         this.pxPanel(ctx, (int)this.x, (int)this.y, widgetWidth, widgetHeight);
         float textX = this.x + (float)(widgetWidth - textW) / 2.0F;
         float textY = this.y + (float)(widgetHeight - textH) / 2.0F;
         pxText(ctx, text, textX, textY, textColor);
      }
   }

   public static String tabPingSuffix() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return null;
      } else {
         ClientPacketListener connection = mc.getConnection();
         PlayerInfo info = connection == null ? null : connection.getPlayerInfo(mc.player.getUUID());
         PingHud module = ModuleManager.get().byName("Ping", PingHud.class).orElse(null);
         return module != null && module.isEnabled() && module.showInTab.isEnabled() && info != null ? " (" + info.getLatency() + "ms)" : null;
      }
   }

   private int getPing() {
      Minecraft mc = Minecraft.getInstance();
      ClientPacketListener connection = mc.getConnection();
      if (connection != null && mc.player != null) {
         PlayerInfo info = connection.getPlayerInfo(mc.player.getUUID());
         return info == null ? -1 : info.getLatency();
      } else {
         return -1;
      }
   }
}
