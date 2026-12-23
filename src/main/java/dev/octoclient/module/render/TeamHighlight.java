package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.hud.Friends;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.network.PartyRoster;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.PlayerTeam;

public class TeamHighlight extends Module implements Module.WorldRenderable {
   private final BooleanSetting boxes = new BooleanSetting("Boxes", "Draw a box around each teammate", true);
   private final BooleanSetting fill = new BooleanSetting("Fill", "Fill the boxes instead of only outlining them", false);
   private final BooleanSetting tracers = new BooleanSetting("Tracers", "Draw a line from your eyes to each teammate", false);
   private final BooleanSetting names = new BooleanSetting("Names", "Show the teammate's name above the box", true);
   private final BooleanSetting ignoreInvisible = new BooleanSetting("Ignore Invisible", "Skip invisible teammates", false);
   private final BooleanSetting party = new BooleanSetting("Party & Friends", "Treat launcher party members and friends as teammates", true);
   private final NumberSetting distance = new NumberSetting("Max Distance", "Maximum distance to highlight", 128.0, 8.0, 512.0, 8.0);
   private final NumberSetting lineWidth = new NumberSetting("Line Width", "Thickness of the box outlines", 1.5, 1.0, 5.0, 0.5);
   private final ColorSetting color = new ColorSetting("Color", "Colour of the teammate markers", -11141291);

   public TeamHighlight() {
      super("Team", "Highlights your teammates through walls", 'T');
      this.addSetting(this.boxes);
      this.addSetting(this.fill);
      this.addSetting(this.tracers);
      this.addSetting(this.names);
      this.addSetting(this.ignoreInvisible);
      this.addSetting(this.party);
      this.addSetting(this.distance);
      this.addSetting(this.lineWidth);
      this.addSetting(this.color);
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.level != null && client.player != null) {
         PlayerTeam ownTeam = client.player.getTeam();
         double max = this.distance.getValue();
         int markerColor = this.color.getValue();

         for (AbstractClientPlayer player : client.level.players()) {
            if (player != client.player && player.isAlive() && !player.isRemoved()) {
               String name = player.getName().getString();
               boolean sameTeam = ownTeam != null
                  && player.getTeam() != null
                  && (player.getTeam() == ownTeam || player.getTeam().getName().equalsIgnoreCase(ownTeam.getName()));
               if (!sameTeam && this.party.isEnabled()) {
                  sameTeam = Friends.isFriend(name) || PartyRoster.contains(name, player.getUUID());
               }

               if (sameTeam && (!this.ignoreInvisible.isEnabled() || !player.isInvisible())) {
                  double distanceSq = client.player.distanceToSqr(player);
                  if (!(distanceSq > max * max)) {
                     AABB box = player.getBoundingBox().inflate(0.05);
                     int alpha = Math.round(this.fillOpacity() * 255.0F);
                     int fillColor = markerColor & 16777215 | alpha << 24;
                     if (this.boxes.isEnabled()) {
                        Gizmos.cuboid(
                           box,
                           this.fill.isEnabled() ? GizmoStyle.fill(fillColor) : GizmoStyle.strokeAndFill(markerColor, this.lineWidth.getFloat(), fillColor)
                        );
                     }

                     if (this.tracers.isEnabled()) {
                        Gizmos.line(client.player.getEyePosition(), box.getCenter(), markerColor, this.lineWidth.getFloat());
                     }

                     if (this.names.isEnabled()) {
                        Gizmos.billboardTextOverMob(player, 0, name, markerColor, 0.9F);
                     }
                  }
               }
            }
         }
      }
   }

   private float fillOpacity() {
      return this.fill.isEnabled() ? 0.14F : 0.0F;
   }
}
