package xyz.angames.astolfoclient.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.ClientClockManager;
import net.minecraft.core.Holder;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.angames.astolfoclient.client.AstolfoclientClient;
import xyz.angames.astolfoclient.client.module.modules.render.AmbientsModule;

@Environment(EnvType.CLIENT)
@Mixin({ClientClockManager.class})
public class ClientWorldPropertiesMixin {
   @Inject(
      method = {"getTotalTicks"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void onGetTimeOfDay(Holder<WorldClock> clock, CallbackInfoReturnable<Long> cir) {
      if (clock.is(WorldClocks.OVERWORLD) && AstolfoclientClient.moduleManager != null) {
         AmbientsModule ambients = (AmbientsModule)AstolfoclientClient.moduleManager.getModuleByName("Ambients");
         if (ambients != null && ambients.isEnabled() && ambients.customTime.get()) {
            cir.setReturnValue((long)ambients.time.get());
         }
      }
   }
}
