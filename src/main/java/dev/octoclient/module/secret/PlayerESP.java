package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.hud.Friends;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;

public class PlayerESP extends Module {
   private static PlayerESP instance;
   private final ModeSetting shapeMode = new ModeSetting("shape-mode", "How the boxes are drawn.", "Both", List.of("Both", "Lines", "Sides"));
   private final NumberSetting fillOpacity = new NumberSetting("fill-opacity", "The opacity of the fill.", 35.0, 0.0, 100.0, 1.0);
   private final NumberSetting width = new NumberSetting("width", "The width of the lines.", 1.5, 1.0, 5.0, 0.5);
   private final NumberSetting maxDistance = new NumberSetting("max-distance", "The maximum distance to highlight players.", 128.0, 0.0, 512.0, 8.0);
   private final BooleanSetting tracers = new BooleanSetting("tracers", "Draws lines from your eyes to each player.", false);
   private final BooleanSetting showNames = new BooleanSetting("show-names", "Draws the player name above the box.", false);
   private final BooleanSetting showInvisible = new BooleanSetting("show-invisible", "Highlights invisible players too.", true);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Skips friends entirely.", false);
   private final ColorSetting playersColor = new ColorSetting("players-color", "The color for players.", -12604929);
   private final ColorSetting friendsColor = new ColorSetting("friends-color", "The color for friends.", -11141291);

   public PlayerESP() {
      super("PlayerESP", "Outlines players through walls.", 'E');
      this.addSetting(this.shapeMode);
      this.addSetting(this.fillOpacity);
      this.addSetting(this.width);
      this.addSetting(this.maxDistance);
      this.addSetting(this.tracers);
      this.addSetting(this.showNames);
      this.addSetting(this.showInvisible);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.playersColor);
      this.addSetting(this.friendsColor);
      instance = this;
   }

   public static void submitPlayers(Minecraft client) {
      PlayerESP module = instance;
      if (module != null && module.isEnabled() && client.level != null && client.player != null) {
         double max = module.maxDistance.getValue();

         for (AbstractClientPlayer player : client.level.players()) {
            if (player != client.player
               && player != client.getCameraEntity()
               && player.isAlive()
               && !player.isRemoved()
               && (module.showInvisible.isEnabled() || !player.isInvisible())) {
               double distance = client.player.distanceToSqr(player);
               if (!(distance > max * max)) {
                  boolean friend = Friends.isFriend(player.getName().getString());
                  if (!friend || !module.ignoreFriends.isEnabled()) {
                     int color = friend ? module.friendsColor.getValue() : module.playersColor.getValue();
                     AABB box = player.getBoundingBox().inflate(0.05);
                     Gizmos.cuboid(box, module.style(color));
                     if (module.tracers.isEnabled()) {
                        Gizmos.line(client.player.getEyePosition(), box.getCenter(), color, module.width.getFloat());
                     }

                     if (module.showNames.isEnabled()) {
                        Gizmos.billboardTextOverMob(player, 0, player.getName().getString(), color, 0.9F);
                     }
                  }
               }
            }
         }
      }
   }

   private GizmoStyle style(int color) {
      int alpha = (int)Math.round(this.fillOpacity.getValue() / 100.0 * 255.0);
      int fill = color & 16777215 | alpha << 24;
      String var4 = this.shapeMode.getValue();

      return switch (var4) {
         case "Lines" -> GizmoStyle.stroke(color, this.width.getFloat());
         case "Sides" -> GizmoStyle.fill(fill);
         default -> GizmoStyle.strokeAndFill(color, this.width.getFloat(), fill);
      };
   }
}
