package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.utility.FreeLook;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

public class Freecam extends Module implements Module.Tickable {
   private final NumberSetting distance = new NumberSetting("distance", "Camera distance from the player.", 6.0, 1.0, 32.0, 0.5);
   private final BooleanSetting firstPersonOnExit = new BooleanSetting("first-person-on-exit", "Return to first person when the module is disabled.", true);
   private boolean active;

   public Freecam() {
      super("Freecam", "Moves the camera independently while the player stays.", 'F');
      this.addSetting(this.distance);
      this.addSetting(this.firstPersonOnExit);
   }

   private static FreeLook freeLook() {
      return ModuleManager.get().byName("Free Look", FreeLook.class).orElse(null);
   }

   @Override
   protected void onEnable() {
      FreeLook look = freeLook();
      if (look != null) {
         look.setForced(true);
         look.setDistance(this.distance.getValue());
         this.active = true;
      }
   }

   @Override
   protected void onDisable() {
      FreeLook look = freeLook();
      if (look != null) {
         look.setForced(false);
      }

      if (this.active && this.firstPersonOnExit.isEnabled()) {
         Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
      }

      this.active = false;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && this.active) {
         FreeLook look = freeLook();
         if (look != null) {
            look.setDistance(this.distance.getValue());
         }
      }
   }
}
