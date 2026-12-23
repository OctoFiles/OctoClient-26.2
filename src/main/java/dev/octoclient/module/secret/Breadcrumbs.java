package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

public class Breadcrumbs extends Module implements Module.Tickable, Module.WorldRenderable {
   private final NumberSetting length = new NumberSetting("length", "How many points the trail keeps.", 120.0, 10.0, 600.0, 10.0);
   private final NumberSetting spacing = new NumberSetting("spacing", "Minimum distance between two points.", 0.6, 0.1, 3.0, 0.1);
   private final NumberSetting width = new NumberSetting("width", "Line width.", 1.5, 0.5, 5.0, 0.5);
   private final BooleanSetting groundOnly = new BooleanSetting("ground-only", "Only records points while standing on the ground.", false);
   private final ColorSetting color = new ColorSetting("color", "Trail color.", -8394497);
   private final ArrayDeque<Vec3> points = new ArrayDeque<>();

   public Breadcrumbs() {
      super("Breadcrumbs", "Draws the path the player has walked.", 'B');
      this.addSetting(this.length);
      this.addSetting(this.spacing);
      this.addSetting(this.width);
      this.addSetting(this.groundOnly);
      this.addSetting(this.color);
   }

   @Override
   protected void onDisable() {
      this.points.clear();
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player == null) {
         this.points.clear();
      } else if (!this.groundOnly.isEnabled() || client.player.onGround()) {
         Vec3 position = client.player.position();
         Vec3 last = this.points.peekLast();
         if (last == null || !(last.distanceTo(position) < this.spacing.getValue())) {
            this.points.addLast(position);
            int keep = this.length.getInt();

            while (this.points.size() > keep) {
               this.points.removeFirst();
            }
         }
      }
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      Vec3 last = null;

      for (Vec3 point : this.points) {
         if (last != null) {
            Gizmos.line(last.add(0.0, 0.06, 0.0), point.add(0.0, 0.06, 0.0), this.color.getValue(), this.width.getFloat());
         }

         last = point;
      }
   }
}
