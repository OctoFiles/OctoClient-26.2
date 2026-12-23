package dev.octoclient.util;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

public final class TargetTracker {
   private static final TargetTracker INSTANCE = new TargetTracker();
   private LivingEntity target;
   private long lastAttackTime;

   private TargetTracker() {
   }

   public static TargetTracker get() {
      return INSTANCE;
   }

   public void init() {
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, level, hand, entity, hitResult) -> {
         if (entity instanceof LivingEntity living && entity != player) {
            this.target = living;
            this.lastAttackTime = System.currentTimeMillis();
         }

         return InteractionResult.PASS;
      });
   }

   public LivingEntity getTarget(Minecraft mc) {
      if (this.target == null) {
         return null;
      } else if (this.target.isAlive() && !this.target.isRemoved() && System.currentTimeMillis() - this.lastAttackTime <= 5000L) {
         return this.target;
      } else {
         this.target = null;
         return null;
      }
   }
}
