package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;

public class FovChanger extends Module implements Module.Tickable {
   private final NumberSetting fov = new NumberSetting("FOV", "Base field of view", 90.0, 30.0, 110.0, 1.0);
   private Integer original;

   public FovChanger() {
      super("FOV Changer", "Set a custom base field of view", 'V');
      this.addSetting(this.fov);
   }

   @Override
   protected void onEnable() {
      this.original = Minecraft.getInstance().options.fov().get();
   }

   @Override
   protected void onDisable() {
      if (this.original != null) {
         Minecraft.getInstance().options.fov().set(this.original);
         this.original = null;
      }
   }

   @Override
   public void onTick(Minecraft client) {
      client.options.fov().set(this.fov.getInt());
   }
}
