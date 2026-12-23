package com.nnpg.glazed.utils.glazed;

import java.util.Objects;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;

public final class BlockUtil {
   public static Stream<LevelChunk> getLoadedChunks() {
      if (MeteorClient.mc.level != null && MeteorClient.mc.player != null) {
         int radius = Math.max(2, MeteorClient.mc.options.getEffectiveRenderDistance());
         ChunkPos center = MeteorClient.mc.player.chunkPosition();
         return IntStream.rangeClosed(center.x() - radius, center.x() + radius)
            .boxed()
            .flatMap(
               x -> IntStream.rangeClosed(center.z() - radius, center.z() + radius)
                     .filter(z -> MeteorClient.mc.level.hasChunk(x, z))
                     .mapToObj(z -> MeteorClient.mc.level.getChunk(x, z))
            )
            .filter(Objects::nonNull)
            .filter(chunk -> !(chunk instanceof EmptyLevelChunk));
      } else {
         return Stream.empty();
      }
   }

   public static boolean isBlockAtPosition(BlockPos blockPos, Block block) {
      return MeteorClient.mc.level != null && MeteorClient.mc.level.getBlockState(blockPos).getBlock() == block;
   }

   public static boolean isRespawnAnchorCharged(BlockPos blockPos) {
      return getRespawnAnchorCharges(blockPos) > 0;
   }

   public static boolean isRespawnAnchorUncharged(BlockPos blockPos) {
      return getRespawnAnchorCharges(blockPos) == 0;
   }

   private static int getRespawnAnchorCharges(BlockPos blockPos) {
      if (MeteorClient.mc.level == null) {
         return -1;
      } else {
         BlockState state = MeteorClient.mc.level.getBlockState(blockPos);
         return state.getBlock() != Blocks.RESPAWN_ANCHOR ? -1 : state.getValue(RespawnAnchorBlock.CHARGE);
      }
   }

   public static void interactWithBlock(BlockHitResult blockHitResult, boolean shouldSwingHand) {
      if (MeteorClient.mc.gameMode != null && MeteorClient.mc.player != null) {
         InteractionResult result = MeteorClient.mc.gameMode.useItemOn(MeteorClient.mc.player, InteractionHand.MAIN_HAND, blockHitResult);
         if (result.consumesAction() && shouldSwingHand) {
            MeteorClient.mc.player.swing(InteractionHand.MAIN_HAND);
         }
      }
   }
}
