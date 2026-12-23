package dev.octoclient.module.secret;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class CrystalUtil {
   static final double POWER = 6.0;

   private CrystalUtil() {
   }

   static List<EndCrystal> crystals(Minecraft client, double range) {
      List<EndCrystal> found = new ArrayList<>();
      if (client.player != null && client.level != null) {
         for (EndCrystal crystal : client.level.getEntitiesOfClass(EndCrystal.class, client.player.getBoundingBox().inflate(range + 2.0))) {
            if (crystal.isAlive() && !(crystal.distanceToSqr(client.player) > range * range)) {
               found.add(crystal);
            }
         }

         found.sort(Comparator.comparingDouble(c -> c.distanceToSqr(client.player)));
         return found;
      } else {
         return found;
      }
   }

   static EndCrystal bestCrystal(Minecraft client, Entity target, double range, double minDamage, double maxSelf, int predict) {
      EndCrystal best = null;
      double bestDamage = 0.0;

      for (EndCrystal crystal : crystals(client, range)) {
         double damage = damageTo(target, crystal.position(), predict);
         if (!(damage < minDamage) && !(damage <= bestDamage) && !(selfDamage(client, crystal.position()) > maxSelf)) {
            best = crystal;
            bestDamage = damage;
         }
      }

      return best;
   }

   static BlockPos bestBase(Minecraft client, Entity target, double range, double minDamage, double maxSelf, int predict) {
      Level level = client.level;
      if (level != null && client.player != null) {
         BlockPos center = target.blockPosition();
         BlockPos best = null;
         double bestDamage = 0.0;

         for (BlockPos base : BlockPos.betweenClosed(
            center.getX() - 3, center.getY() - 2, center.getZ() - 3, center.getX() + 3, center.getY() + 2, center.getZ() + 3
         )) {
            BlockState state = level.getBlockState(base);
            if (isBase(state)) {
               BlockPos above = base.above();
               if (AuraUtil.replaceable(level, above) && inRange(client, base, range)) {
                  Vec3 blast = Vec3.atCenterOf(above);
                  double damage = damageTo(target, blast, predict);
                  if (!(damage < minDamage) && !(damage <= bestDamage) && !(selfDamage(client, blast) > maxSelf)) {
                     best = base.immutable();
                     bestDamage = damage;
                  }
               }
            }
         }

         return best;
      } else {
         return null;
      }
   }

   static boolean isBase(BlockState state) {
      return state.getBlock() == Blocks.OBSIDIAN || state.getBlock() == Blocks.BEDROCK || state.getBlock() == Blocks.CRYING_OBSIDIAN;
   }

   static boolean place(Minecraft client, HotbarSwap swap, BlockPos base) {
      if (base != null && swap.ensure(client, Items.END_CRYSTAL)) {
         AuraUtil.lookAt(client.player, base.above());
         return AuraUtil.useOn(client, base);
      } else {
         return false;
      }
   }

   static boolean breakCrystal(Minecraft client, EndCrystal crystal) {
      if (crystal != null && client.player != null && client.gameMode != null) {
         AuraUtil.lookAt(client.player, crystal);
         client.gameMode.attack(client.player, crystal);
         client.player.swing(InteractionHand.MAIN_HAND, false);
         return true;
      } else {
         return false;
      }
   }

   static boolean hasCrystal(Minecraft client) {
      return AuraUtil.slotOf(client, Items.END_CRYSTAL) >= 0;
   }

   static boolean inRange(Minecraft client, BlockPos pos, double range) {
      return client.player != null && client.player.distanceToSqr(Vec3.atCenterOf(pos)) <= range * range;
   }

   static double damageTo(Entity target, Vec3 center, int predict) {
      return (double)AuraUtil.explosionDamage(6.0, center, AuraUtil.predictedEye(target, Math.max(0, predict)));
   }

   static double selfDamage(Minecraft client, Vec3 center) {
      return client.player == null ? 0.0 : (double)AuraUtil.explosionDamage(6.0, center, client.player.getEyePosition());
   }
}
