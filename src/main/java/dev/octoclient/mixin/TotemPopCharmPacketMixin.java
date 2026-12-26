package dev.octoclient.mixin;

import dev.octoclient.module.render.TotemPopCharm;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ClientPacketListener.class})
public class TotemPopCharmPacketMixin {
   @Inject(
      method = {"handleEntityEvent(Lnet/minecraft/network/protocol/game/ClientboundEntityEventPacket;)V"},
      at = {@At("HEAD")}
   )
   private void octoclient$totemPopCharm(ClientboundEntityEventPacket packet, CallbackInfo ci) {
      TotemPopCharm.onEntityEvent(packet);
   }
}
