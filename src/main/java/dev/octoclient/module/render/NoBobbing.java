package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

public class NoBobbing extends Module {
   private Boolean original;

   public NoBobbing() {
      super("No Bobbing", "Stops the camera bob while walking", 'B');
   }

   @Override
   protected void onEnable() {
      Options options = Minecraft.getInstance().options;
      if (options != null) {
         this.original = options.bobView().get();
         options.bobView().set(false);
      }
   }

   @Override
   protected void onDisable() {
      Options options = Minecraft.getInstance().options;
      if (this.original != null && options != null) {
         options.bobView().set(this.original);
         this.original = null;
      }
   }
}
