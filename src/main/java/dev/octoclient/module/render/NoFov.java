package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

public class NoFov extends Module {
   private Double original;

   public NoFov() {
      super("No FOV Effects", "Removes sprint and damage FOV kicks", 'O');
   }

   @Override
   protected void onEnable() {
      Options options = Minecraft.getInstance().options;
      this.original = options.fovEffectScale().get();
      options.fovEffectScale().set(0.0);
   }

   @Override
   protected void onDisable() {
      if (this.original != null) {
         Minecraft.getInstance().options.fovEffectScale().set(this.original);
         this.original = null;
      }
   }
}
