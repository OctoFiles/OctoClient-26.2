package com.nnpg.glazed.mixins;

import com.nnpg.glazed.modules.main.GlazedFreecam;
import com.nnpg.glazed.modules.main.GlazedFreelook;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Entity.class})
public class EntityMixin {
   @Inject(
      method = {"turn"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void glazed$freecamLook(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
      if (this == MeteorClient.mc.player) {
         GlazedFreecam freecam = Modules.get().get(GlazedFreecam.class);
         if (freecam != null && freecam.isActive()) {
            freecam.updateRotation(cursorDeltaX * 0.15, cursorDeltaY * 0.15);
            ci.cancel();
         } else {
            GlazedFreelook freelook = Modules.get().get(GlazedFreelook.class);
            if (freelook != null && freelook.isActive()) {
               freelook.updateRotation(cursorDeltaX * 0.15, cursorDeltaY * 0.15);
               ci.cancel();
            }
         }
      }
   }
}
