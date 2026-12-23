package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class Blink extends Module implements Module.Tickable, Module.WorldRenderable {
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between the real and the shown position.", 10.0, 1.0, 40.0, 1.0);
   private final BooleanSetting showGhost = new BooleanSetting("show-ghost", "Draws the delayed position.", true);
   private final BooleanSetting showTrail = new BooleanSetting("show-trail", "Connects the two positions.", true);
   private final ColorSetting color = new ColorSetting("color", "Ghost color.", -6521857);
   private final ArrayDeque<Vec3> history = new ArrayDeque<>();

   public Blink() {
      super("Blink", "Records movement and shows its delayed representation.", 'B');
      this.addSetting(this.delay);
      this.addSetting(this.showGhost);
      this.addSetting(this.showTrail);
      this.addSetting(this.color);
   }

   @Override
   protected void onDisable() {
      this.history.clear();
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player == null) {
         this.history.clear();
      } else {
         this.history.addLast(client.player.position());

         while (this.history.size() > 60) {
            this.history.removeFirst();
         }
      }
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null && this.history.size() > this.delay.getInt()) {
         Vec3 delayed = null;
         int index = this.history.size() - 1 - Math.min(this.delay.getInt(), this.history.size() - 1);
         int i = 0;

         for (Vec3 point : this.history) {
            if (i++ == index) {
               delayed = point;
               break;
            }
         }

         if (delayed != null) {
            int colorValue = this.color.getValue();
            if (this.showTrail.isEnabled()) {
               GizmoLine.draw(client.player.getEyePosition(), delayed.add(0.0, 0.9, 0.0), colorValue);
            }

            if (this.showGhost.isEnabled()) {
               AABB ghost = client.player.getBoundingBox().move(delayed.subtract(client.player.position()));
               Viz.box(ghost, colorValue, 1.5F, 28);
               Viz.label(delayed.add(0.0, 2.1, 0.0), "-" + this.delay.getInt() + "t", colorValue);
            }
         }
      }
   }
}
