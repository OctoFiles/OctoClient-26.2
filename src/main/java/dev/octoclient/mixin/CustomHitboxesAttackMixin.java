package dev.octoclient.mixin;

import dev.octoclient.module.render.CustomHitboxes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.PiercingWeapon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({MultiPlayerGameMode.class})
public class CustomHitboxesAttackMixin {
   @Inject(
      method = {"attack(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V"},
      at = {@At("HEAD")}
   )
   private void octoclient$recordAttack(Player player, Entity target, CallbackInfo ci) {
      if (target != null) {
         CustomHitboxes.recordAttackAttempt(target.getId());
      }
   }

   @Inject(
      method = {"piercingAttack(Lnet/minecraft/world/item/component/PiercingWeapon;)V"},
      at = {@At("HEAD")}
   )
   private void octoclient$recordPiercingAttack(PiercingWeapon weapon, CallbackInfo ci) {
      for (Entity target : CustomHitboxes.findAttackTargets(Minecraft.getInstance())) {
         CustomHitboxes.recordAttackAttempt(target.getId());
      }
   }
}
