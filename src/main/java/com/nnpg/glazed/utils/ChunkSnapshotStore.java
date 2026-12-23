package com.nnpg.glazed.utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongPredicate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class ChunkSnapshotStore {
   public static final int MIN_SECTION = 6;
   public static final int MAX_SECTION = 23;
   private static final int AIR_STATE = Block.getId(Blocks.AIR.defaultBlockState());
   private final Map<Long, Map<Integer, int[]>> snapshots = new HashMap<>();

   public static long key(int chunkX, int chunkZ) {
      return (long)chunkX << 32 | (long)chunkZ & 4294967295L;
   }

   public void store(int chunkX, int chunkZ, int[][] sections) {
      Map<Integer, int[]> filtered = new HashMap<>();

      for (int s = 6; s <= 23 && s < sections.length; s++) {
         if (sections[s] != null) {
            filtered.put(s, (int[])sections[s].clone());
         }
      }

      this.snapshots.put(key(chunkX, chunkZ), filtered);
   }

   public void remove(int chunkX, int chunkZ) {
      this.snapshots.remove(key(chunkX, chunkZ));
   }

   public void clear() {
      this.snapshots.clear();
   }

   public int size() {
      return this.snapshots.size();
   }

   public void retain(LongPredicate keep) {
      this.snapshots.keySet().removeIf(k -> !keep.test(k));
   }

   public List<ChunkSnapshotStore.BlockChange> compare(int chunkX, int chunkZ, int[][] newSections) {
      List<ChunkSnapshotStore.BlockChange> changes = new ArrayList<>();
      Map<Integer, int[]> previous = this.snapshots.get(key(chunkX, chunkZ));
      if (isEmpty(previous)) {
         return changes;
      } else {
         for (int s = 6; s <= 23; s++) {
            int[] before = previous.get(s);
            int[] after = s < newSections.length ? newSections[s] : null;
            if (before != null || after != null) {
               if (before != null && after != null) {
                  if (!Arrays.equals(before, after)) {
                     for (int i = 0; i < before.length; i++) {
                        if (before[i] != after[i]) {
                           changes.add(this.toChange(chunkX, chunkZ, s, i, after[i], before[i]));
                        }
                     }
                  }
               } else {
                  int[] present = before != null ? before : after;

                  for (int ix = 0; ix < present.length; ix++) {
                     int oldState = before != null ? before[ix] : 0;
                     int newState = after != null ? after[ix] : 0;
                     if (oldState != newState) {
                        changes.add(this.toChange(chunkX, chunkZ, s, ix, newState, oldState));
                     }
                  }
               }
            }
         }

         return changes;
      }
   }

   private ChunkSnapshotStore.BlockChange toChange(int chunkX, int chunkZ, int sectionIndex, int localIndex, int newState, int oldState) {
      int x = localIndex & 15;
      int z = localIndex >> 4 & 15;
      int y = localIndex >> 8 & 15;
      return new ChunkSnapshotStore.BlockChange(chunkX * 16 + x, (sectionIndex - 4) * 16 + y, chunkZ * 16 + z, newState, oldState);
   }

   private static boolean isEmpty(Map<Integer, int[]> sections) {
      if (sections == null) {
         return true;
      } else {
         for (int s = 6; s <= 23; s++) {
            int[] section = sections.get(s);
            if (section != null) {
               for (int state : section) {
                  if (state != AIR_STATE) {
                     return false;
                  }
               }
            }
         }

         return true;
      }
   }

   public static record BlockChange(int worldX, int worldY, int worldZ, int newState, int oldState) {
   }
}
