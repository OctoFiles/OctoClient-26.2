package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.ColorSetting;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class HitColor extends Module {
   private static HitColor instance;
   private final ColorSetting color = new ColorSetting("Color", "Tint applied while an entity is hurt", -45715);

   public HitColor() {
      super("Hitcolor", "Change the tint shown on recently hit entities", 'H');
      this.addSetting(this.color);
      instance = this;
   }

   public static int tint(LivingEntityRenderState state, int vanillaTint) {
      return instance != null && instance.isEnabled() && state.hasRedOverlay ? instance.color.getValue() : vanillaTint;
   }
}
