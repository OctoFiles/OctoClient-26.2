package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;

public class ToggleAnimations extends Module {
   private final ModeSetting style = new ModeSetting("Style", "How chips enter and leave", "Slide", List.of("Slide", "Fade", "Pop"));
   private final NumberSetting speed = new NumberSetting("Speed", "Transition speed", 1.0, 0.3, 2.5, 0.1);
   private final BooleanSetting shadows = new BooleanSetting("Shadows", "Drop shadow on chips", true);

   public ToggleAnimations() {
      super("Toggle Animations", "Animated module list transitions", 'I');
      this.addSetting(this.style);
      this.addSetting(this.speed);
      this.addSetting(this.shadows);
   }

   public String transitionStyle() {
      return this.style.getValue();
   }

   public float speedMultiplier() {
      return this.speed.getFloat();
   }

   public boolean shadowsEnabled() {
      return this.shadows.isEnabled();
   }

   public static enum Style {
      SLIDE,
      FADE,
      POP;

      public static ToggleAnimations.Style of(String name) {
         for (ToggleAnimations.Style s : values()) {
            if (s.name().equalsIgnoreCase(name)) {
               return s;
            }
         }

         return SLIDE;
      }
   }
}
