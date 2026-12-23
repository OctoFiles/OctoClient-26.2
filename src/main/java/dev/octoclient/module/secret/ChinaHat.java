package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class ChinaHat extends Module implements Module.WorldRenderable {
   private final NumberSetting size = new NumberSetting("size", "Radius of the hat.", 0.55, 0.1, 2.0, 0.05);
   private final NumberSetting height = new NumberSetting("height", "Height above the head.", 0.15, 0.0, 1.0, 0.05);
   private final NumberSetting opacity = new NumberSetting("opacity", "Fill opacity.", 160.0, 0.0, 255.0, 5.0);
   private final BooleanSetting self = new BooleanSetting("self", "Show it above your own head.", true);
   private final BooleanSetting others = new BooleanSetting("others", "Show it above other players too.", false);
   private final ColorSetting color = new ColorSetting("color", "Hat color.", -8875);

   public ChinaHat() {
      super("ChinaHat", "Draws a decorative hat above the player.", 'H');
      this.addSetting(this.size);
      this.addSetting(this.height);
      this.addSetting(this.opacity);
      this.addSetting(this.self);
      this.addSetting(this.others);
      this.addSetting(this.color);
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null && client.level != null) {
         int colorValue = this.color.getValue();
         int fill = colorValue & 16777215 | this.opacity.getInt() << 24;
         if (this.self.isEnabled()) {
            this.hat(client, client.player, colorValue, fill);
         }

         if (this.others.isEnabled()) {
            for (AbstractClientPlayer player : client.level.players()) {
               if (player != client.player) {
                  this.hat(client, player, colorValue, fill);
               }
            }
         }
      }
   }

   private void hat(Minecraft client, Player player, int color, int fill) {
      double y = player.getY() + (double)player.getBbHeight() + this.height.getValue();
      Vec3 base = new Vec3(player.getX(), y, player.getZ());
      float radius = this.size.getFloat();
      Gizmos.circle(base, radius, GizmoStyle.strokeAndFill(color, 1.5F, fill));
      Gizmos.circle(base.add(0.0, (double)radius * 0.8, 0.0), radius * 0.55F, GizmoStyle.strokeAndFill(color, 1.5F, fill));
      Gizmos.line(base.add((double)radius, 0.0, 0.0), base.add(0.0, (double)radius * 0.8, 0.0), color, 1.5F);
      Gizmos.line(base.add((double)(-radius), 0.0, 0.0), base.add(0.0, (double)radius * 0.8, 0.0), color, 1.5F);
      Gizmos.line(base.add(0.0, 0.0, (double)radius), base.add(0.0, (double)radius * 0.8, 0.0), color, 1.5F);
      Gizmos.line(base.add(0.0, 0.0, (double)(-radius)), base.add(0.0, (double)radius * 0.8, 0.0), color, 1.5F);
   }
}
