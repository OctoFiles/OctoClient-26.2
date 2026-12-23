package dev.beli.skylyrics.mixin;

import dev.beli.skylyrics.dev.DevTestHook;
import dev.beli.skylyrics.util.Guard;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Minecraft.class})
abstract class MinecraftFrameMixin {
   @Inject(
      method = {"runTick"},
      at = {@At("HEAD")},
      require = 0
   )
   private void skylyrics$frame(CallbackInfo ci) {
      Guard.run("test hook frame", () -> DevTestHook.frame((Minecraft)this));
   }
}
