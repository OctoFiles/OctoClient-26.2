package dev.octoclient.module.secret;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class AnchorUtil {
   static final double POWER = 5.0;

   private AnchorUtil() {
   }

   static int charge(Level level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      return state.getBlock() != Blocks.RESPAWN_ANCHOR ? -1 : state.getValue(RespawnAnchorBlock.CHARGE);
   }

   static boolean isAnchor(Level level, BlockPos pos) {
      return level.getBlockState(pos).getBlock() == Blocks.RESPAWN_ANCHOR;
   }

   static BlockPos bestCharged(Minecraft client, Entity target, double range, double minDamage, double maxSelf, int predict) {
      Level level = client.level;
      if (level != null && client.player != null) {
         BlockPos center = target.blockPosition();
         BlockPos best = null;
         double bestDamage = 0.0;

         for (BlockPos pos : BlockPos.betweenClosed(
            center.getX() - 4, center.getY() - 3, center.getZ() - 4, center.getX() + 4, center.getY() + 3, center.getZ() + 4
         )) {
            if (isAnchor(level, pos) && charge(level, pos) > 0 && inRange(client, pos, range)) {
               double damage = damageTo(target, pos, predict);
               if (!(damage < minDamage) && !(damage <= bestDamage) && !(selfDamage(client, pos) > maxSelf)) {
                  best = pos.immutable();
                  bestDamage = damage;
               }
            }
         }

         return best;
      } else {
         return null;
      }
   }

   static BlockPos bestUncharged(Minecraft client, Entity target, double range) {
      Level level = client.level;
      if (level == null) {
         return null;
      } else {
         BlockPos center = target.blockPosition();
         BlockPos best = null;
         double bestDistance = Double.MAX_VALUE;

         for (BlockPos pos : BlockPos.betweenClosed(
            center.getX() - 4, center.getY() - 3, center.getZ() - 4, center.getX() + 4, center.getY() + 3, center.getZ() + 4
         )) {
            int charge = charge(level, pos);
            if (charge >= 0 && charge < 4 && inRange(client, pos, range)) {
               double distance = target.distanceToSqr(Vec3.atCenterOf(pos));
               if (distance < bestDistance) {
                  bestDistance = distance;
                  best = pos.immutable();
               }
            }
         }

         return best;
      }
   }

   static AnchorUtil.Spot findSpot(Minecraft client, Entity target, double range, double minDamage, double maxSelf, int predict) {
      Level level = client.level;
      if (level != null && client.player != null) {
         BlockPos center = target.blockPosition();
         AnchorUtil.Spot best = null;
         double bestDamage = 0.0;

         for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
               for (int dz = -2; dz <= 2; dz++) {
                  BlockPos pos = center.offset(dx, dy, dz);
                  if (AuraUtil.replaceable(level, pos) && inRange(client, pos, range)) {
                     Direction face = supportFace(level, pos);
                     if (face != null && !(selfDamage(client, pos) > maxSelf)) {
                        double damage = damageTo(target, pos, predict);
                        if (!(damage < minDamage)
                           && (
                              damage > bestDamage + 0.01
                                 || Math.abs(damage - bestDamage) <= 0.01
                                    && best != null
                                    && target.distanceToSqr(Vec3.atCenterOf(pos)) < target.distanceToSqr(Vec3.atCenterOf(best.pos))
                           )) {
                           bestDamage = damage;
                           best = new AnchorUtil.Spot(pos.immutable(), face);
                        }
                     }
                  }
               }
            }
         }

         return best;
      } else {
         return null;
      }
   }

   static List<AnchorUtil.Spot> surroundSpots(Minecraft client, Entity target, double range) {
      Level level = client.level;
      List<AnchorUtil.Spot> spots = new ArrayList<>();
      if (level == null) {
         return spots;
      } else {
         BlockPos feet = target.blockPosition();
         int[][] offsets = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

         for (int[] offset : offsets) {
            for (int dy = 0; dy <= 1; dy++) {
               BlockPos pos = feet.offset(offset[0], dy, offset[1]);
               if (AuraUtil.replaceable(level, pos) && inRange(client, pos, range)) {
                  Direction face = supportFace(level, pos);
                  if (face != null) {
                     spots.add(new AnchorUtil.Spot(pos.immutable(), face));
                     break;
                  }
               }
            }
         }

         spots.sort(Comparator.comparingDouble(s -> s.pos().distSqr(feet)));
         return spots;
      }
   }

   static AnchorUtil.Spot trapSpot(Minecraft client, Entity target, double range) {
      Level level = client.level;
      if (level == null) {
         return null;
      } else {
         BlockPos head = target.blockPosition().above(2);

         for (int dy = 0; dy <= 2; dy++) {
            BlockPos pos = head.above(dy);
            if (AuraUtil.replaceable(level, pos) && inRange(client, pos, range)) {
               Direction face = supportFace(level, pos);
               if (face != null) {
                  return new AnchorUtil.Spot(pos.immutable(), face);
               }
            }
         }

         return null;
      }
   }

   static Direction supportFace(Level level, BlockPos pos) {
      if (AuraUtil.solid(level, pos.below())) {
         return Direction.UP;
      } else {
         for (Direction direction : Plane.HORIZONTAL) {
            if (AuraUtil.solid(level, pos.relative(direction))) {
               return direction.getOpposite();
            }
         }

         return null;
      }
   }

   static boolean place(Minecraft client, HotbarSwap swap, AnchorUtil.Spot spot) {
      return placeWith(client, swap, Items.RESPAWN_ANCHOR, spot);
   }

   static boolean placeWith(Minecraft client, HotbarSwap swap, Item item, AnchorUtil.Spot spot) {
      if (spot != null && swap.ensure(client, item)) {
         AuraUtil.lookAt(client.player, spot.pos());
         return AuraUtil.placeOn(client, spot.pos(), spot.face());
      } else {
         return false;
      }
   }

   static boolean chargeAnchor(Minecraft client, HotbarSwap swap, BlockPos pos) {
      if (pos != null && swap.ensure(client, Items.GLOWSTONE)) {
         AuraUtil.lookAt(client.player, pos);
         return AuraUtil.useOn(client, pos);
      } else {
         return false;
      }
   }

   static boolean detonate(Minecraft client, HotbarSwap swap, BlockPos pos) {
      if (pos == null) {
         return false;
      } else {
         boolean detonator = swap.ensure(client, stack -> stack.isEmpty() || !stack.is(Items.GLOWSTONE) && !stack.is(Items.RESPAWN_ANCHOR));
         if (!detonator) {
            return false;
         } else {
            AuraUtil.lookAt(client.player, pos);
            return AuraUtil.useOn(client, pos);
         }
      }
   }

   static boolean hasAnchor(Minecraft client) {
      return AuraUtil.slotOf(client, Items.RESPAWN_ANCHOR) >= 0;
   }

   static boolean hasGlowstone(Minecraft client) {
      return AuraUtil.slotOf(client, Items.GLOWSTONE) >= 0;
   }

   static boolean inRange(Minecraft client, BlockPos pos, double range) {
      return client.player != null && client.player.distanceToSqr(Vec3.atCenterOf(pos)) <= range * range;
   }

   static double damageTo(Entity target, BlockPos pos, int predict) {
      return (double)AuraUtil.explosionDamage(5.0, Vec3.atCenterOf(pos), AuraUtil.predictedEye(target, Math.max(0, predict)));
   }

   static double selfDamage(Minecraft client, BlockPos pos) {
      return client.player == null ? 0.0 : (double)AuraUtil.explosionDamage(5.0, Vec3.atCenterOf(pos), client.player.getEyePosition());
   }

   static boolean holdingAnchor(Minecraft client) {
      return client.player != null && !client.player.getMainHandItem().isEmpty() && client.player.getMainHandItem().is(Items.RESPAWN_ANCHOR);
   }

   static record Spot(BlockPos pos, Direction face) {
   }
}
