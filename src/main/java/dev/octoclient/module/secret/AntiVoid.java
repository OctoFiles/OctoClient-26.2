package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.ModeSetting;
import java.util.List;
import net.minecraft.client.Minecraft;

public class AntiVoid extends Module implements Module.Tickable {
   private final ModeSetting mode = new ModeSetting("mode", "The method to prevent you from falling into the void.", "Jump", List.of("Flight", "Jump"));
   private boolean wasFlightEnabled;
   private boolean hasRun;

   public AntiVoid() {
      super("AntiVoid", "Attempts to prevent you from falling into the void.", 'V');
      this.addSetting(this.mode);
   }

   @Override
   protected void onEnable() {
      if (this.mode.getValue().equals("Flight")) {
         Fly flight = Fly.get();
         this.wasFlightEnabled = flight != null && flight.isEnabled();
      }
   }

   @Override
   protected void onDisable() {
      Fly flight = Fly.get();
      if (!this.wasFlightEnabled && this.mode.getValue().equals("Flight") && flight != null) {
         flight.setEnabled(false);
      }
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null) {
         int minY = client.level.getMinY();
         if (!(client.player.getY() > (double)minY) && !(client.player.getY() < (double)(minY - 15))) {
            if (this.mode.getValue().equals("Flight")) {
               Fly flight = Fly.get();
               if (flight != null) {
                  flight.setEnabled(true);
                  this.hasRun = true;
               }
            } else {
               client.player.jumpFromGround();
            }
         } else {
            Fly flight = Fly.get();
            if (this.hasRun && this.mode.getValue().equals("Flight") && flight != null) {
               flight.setEnabled(false);
               this.hasRun = false;
            }
         }
      }
   }
}
