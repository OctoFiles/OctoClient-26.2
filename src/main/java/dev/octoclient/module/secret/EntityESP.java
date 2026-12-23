package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public class EntityESP extends Module implements Module.WorldRenderable {
   private final ModeSetting filter = new ModeSetting("filter", "Which entities to mark.", "Living", List.of("Living", "Hostile", "Passive", "All"));
   private final NumberSetting range = new NumberSetting("range", "Maximum distance.", 64.0, 1.0, 256.0, 1.0);
   private final NumberSetting width = new NumberSetting("width", "Outline width.", 1.2, 0.5, 5.0, 0.5);
   private final NumberSetting fill = new NumberSetting("fill", "Fill opacity.", 20.0, 0.0, 100.0, 1.0);
   private final BooleanSetting tracers = new BooleanSetting("tracers", "Draws a line from your eyes to each entity.", false);
   private final BooleanSetting showNames = new BooleanSetting("show-names", "Draws entity names.", false);
   private final ColorSetting color = new ColorSetting("color", "ESP color.", -21965);

   public EntityESP() {
      super("EntityESP", "Marks all selected entities through walls.", 'E');
      this.addSetting(this.filter);
      this.addSetting(this.range);
      this.addSetting(this.width);
      this.addSetting(this.fill);
      this.addSetting(this.tracers);
      this.addSetting(this.showNames);
      this.addSetting(this.color);
   }

   private boolean matches(Entity entity) {
      String var2 = this.filter.getValue();

      return switch (var2) {
         case "Hostile" -> entity instanceof Enemy;
         case "Passive" -> entity instanceof LivingEntity && !(entity instanceof Enemy) && !(entity instanceof Player);
         case "Living" -> entity instanceof LivingEntity;
         default -> true;
      };
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null && client.level != null) {
         double max = this.range.getValue();

         for (Entity entity : client.level.entitiesForRendering()) {
            if (entity != client.player
               && entity != client.getCameraEntity()
               && entity.isAlive()
               && !entity.isInvisible()
               && this.matches(entity)
               && !(client.player.distanceToSqr(entity) > max * max)) {
               AABB box = entity.getBoundingBox().inflate(0.05);
               Viz.box(box, this.color.getValue(), this.width.getFloat(), (int)Math.round(this.fill.getValue() / 100.0 * 255.0));
               if (this.tracers.isEnabled()) {
                  GizmoLine.draw(client.player.getEyePosition(), box.getCenter(), this.color.getValue());
               }

               if (this.showNames.isEnabled()) {
                  Viz.label(entity, entity.getName().getString(), this.color.getValue());
               }
            }
         }
      }
   }
}
