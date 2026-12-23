package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.Vec3;

public class ArrowTrail extends Module {
   private static ArrowTrail instance;
   private final ModeSetting style = new ModeSetting("Trail Style", "Arrow trail rendering", "Particles", List.of("Particles", "Line"));
   private final NumberSetting length = new NumberSetting("Length", "Trail points retained per arrow", 12.0, 2.0, 40.0, 1.0);
   private final NumberSetting size = new NumberSetting("Size", "Trail particle size", 0.1, 0.04, 0.35, 0.01);
   private final ColorSetting color = new ColorSetting("Color", "Trail color", -10364728);
   private final Map<Integer, ArrayDeque<Vec3>> history = new HashMap<>();

   public ArrowTrail() {
      super("Arrowtrail", "Add a visual trail behind flying arrows", 'A');
      this.addSetting(this.style);
      this.addSetting(this.length);
      this.addSetting(this.size);
      this.addSetting(this.color);
      instance = this;
   }

   public static void submitTrails(ClientLevel level) {
      ArrowTrail module = instance;
      if (module != null && module.isEnabled()) {
         Set<Integer> visibleArrows = new HashSet<>();

         for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof AbstractArrow arrow && arrow.isAlive()) {
               int id = arrow.getId();
               visibleArrows.add(id);
               ArrayDeque<Vec3> points = module.history.computeIfAbsent(id, ignored -> new ArrayDeque<>());
               points.addLast(arrow.position());

               while (points.size() > module.length.getInt()) {
                  points.removeFirst();
               }

               Vec3 previous = null;

               for (Vec3 point : points) {
                  if (module.style.getValue().equals("Line")) {
                     if (previous != null) {
                        Gizmos.line(previous, point, module.color.getValue(), module.size.getFloat() * 8.0F);
                     }
                  } else {
                     Gizmos.point(point, module.color.getValue(), module.size.getFloat());
                  }

                  previous = point;
               }
            }
         }

         module.history.keySet().removeIf(idx -> !visibleArrows.contains(idx));
      }
   }
}
