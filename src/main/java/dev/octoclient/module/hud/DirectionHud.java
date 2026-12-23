package dev.octoclient.module.hud;

import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public class DirectionHud extends HudModule {
   private final NumberSetting scale = new NumberSetting("Scale", "Size of the widget", 1.0, 0.7, 2.0, 0.1);

   public DirectionHud() {
      super("Direction", "Show player facing direction", 'D');
      this.addSetting(this.scale);
      this.x = 10.0F;
      this.y = 130.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         float yaw = Mth.wrapDegrees(mc.player.getYRot());
         String direction = this.getDirection(yaw);
         this.pxStat(ctx, "compass", direction, Math.round(yaw) + "°", PX_TEXT);
      }
   }

   private String getDirection(float yaw) {
      yaw = (yaw % 360.0F + 360.0F) % 360.0F;
      if ((double)yaw >= 337.5 || (double)yaw < 22.5) {
         return "South";
      } else if ((double)yaw >= 22.5 && (double)yaw < 67.5) {
         return "South-West";
      } else if ((double)yaw >= 67.5 && (double)yaw < 112.5) {
         return "West";
      } else if ((double)yaw >= 112.5 && (double)yaw < 157.5) {
         return "North-West";
      } else if ((double)yaw >= 157.5 && (double)yaw < 202.5) {
         return "North";
      } else if ((double)yaw >= 202.5 && (double)yaw < 247.5) {
         return "North-East";
      } else if ((double)yaw >= 247.5 && (double)yaw < 292.5) {
         return "East";
      } else {
         return (double)yaw >= 292.5 && (double)yaw < 337.5 ? "South-East" : "South";
      }
   }
}
