package com.nnpg.glazed.modules.esp;

import com.nnpg.glazed.GlazedAddon;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.AbstractMap.SimpleEntry;
import java.util.Map.Entry;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class CoveredHole extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgRender = this.settings.createGroup("Render");
   private final Setting<Boolean> chatNotifications = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("chat-notifications")
            .description("Send chat messages when covered holes are found")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> onlyPlayerCovered = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("only-player-covered")
            .description("Only detect holes that appear to be intentionally covered")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> maxThreads = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("max-threads")
            .description("Maximum number of threads to use for scanning")
            .defaultValue(Integer.valueOf(4))
            .min(1)
            .max(8)
            .build()
      );
   private final Setting<ShapeMode> shapeMode = this.sgRender
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("shape-mode"))
                  .description("How the shapes are rendered"))
               .defaultValue(ShapeMode.Both))
            .build()
      );
   private final Setting<SettingColor> lineColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("line-color")
            .description("The color of the lines for covered holes")
            .defaultValue(new SettingColor(255, 165, 0, 255))
            .build()
      );
   private final Setting<SettingColor> sideColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("side-color")
            .description("The color of the sides for covered holes")
            .defaultValue(new SettingColor(255, 165, 0, 50))
            .build()
      );
   private final Map<AABB, CoveredHole.CoveredHoleInfo> coveredHoles = new ConcurrentHashMap<>();
   private final Set<AABB> processedHoles = ConcurrentHashMap.newKeySet();
   private final Set<AABB> pendingProcessing = ConcurrentHashMap.newKeySet();
   private final Set<AABB> notifiedHoles = ConcurrentHashMap.newKeySet();
   private ExecutorService executorService;
   private final List<Future<Entry<AABB, CoveredHole.CoveredHoleInfo>>> pendingTasks = new ArrayList<>();
   private final Map<BlockPos, Boolean> solidBlockCache = new ConcurrentHashMap<>();
   private final Map<BlockPos, BlockState> blockStateCache = new ConcurrentHashMap<>();
   private HoleTunnelStairsESP holeESP;
   private int tickCounter = 0;
   private volatile boolean isScanning = false;
   private long lastCacheClear = 0L;
   private long lastCheckTime = 0L;
   private String currentWorld = "";

   public CoveredHole() {
      super(GlazedAddon.esp, "covered-hole", "Detects covered holes from HoleTunnelStairsESP with performance optimization.");
   }

   @Override
   public void onActivate() {
      this.executorService = Executors.newFixedThreadPool(this.maxThreads.get());
      this.holeESP = Modules.get().get(HoleTunnelStairsESP.class);
      if (this.holeESP != null && this.holeESP.isActive()) {
         this.clearAllData();
         if (this.mc.level != null) {
            this.currentWorld = this.mc.level.dimension().identifier().toString();
         }
      } else {
         if (this.chatNotifications.get()) {
            this.error("HoleTunnelStairsESP must be active for CoveredHole to work!", new Object[0]);
         }

         this.toggle();
      }
   }

   @Override
   public void onDeactivate() {
      this.shutdownExecutor();
      this.clearAllData();
   }

   private void clearAllData() {
      this.coveredHoles.clear();
      this.processedHoles.clear();
      this.pendingProcessing.clear();
      this.solidBlockCache.clear();
      this.blockStateCache.clear();
      this.pendingTasks.clear();
      this.notifiedHoles.clear();
      this.isScanning = false;
      this.tickCounter = 0;
      this.lastCacheClear = System.currentTimeMillis();
      this.lastCheckTime = 0L;
   }

   private void shutdownExecutor() {
      if (this.executorService != null) {
         this.isScanning = false;

         for (Future<?> task : this.pendingTasks) {
            task.cancel(true);
         }

         this.pendingTasks.clear();
         this.executorService.shutdown();

         try {
            if (!this.executorService.awaitTermination(500L, TimeUnit.MILLISECONDS)) {
               this.executorService.shutdownNow();
            }
         } catch (InterruptedException var3) {
            this.executorService.shutdownNow();
            Thread.currentThread().interrupt();
         }
      }
   }

   private void checkWorldChange() {
      if (this.mc.level == null) {
         this.currentWorld = "";
         this.clearAllData();
      } else {
         String newWorld = this.mc.level.dimension().identifier().toString();
         if (!newWorld.equals(this.currentWorld)) {
            this.currentWorld = newWorld;
            this.clearAllData();
         }
      }
   }

   @EventHandler
   private void onTick(TickEvent.Post event) {
      this.checkWorldChange();
      if (this.mc.level != null && this.mc.player != null) {
         if (this.holeESP != null && this.holeESP.isActive()) {
            this.tickCounter++;
            long currentTime = System.currentTimeMillis();
            if (currentTime - this.lastCacheClear > 5000L) {
               this.clearOldCacheEntries();
               this.lastCacheClear = currentTime;
            }

            if (currentTime - this.lastCheckTime > 5000L) {
               this.startAsyncScan();
               this.lastCheckTime = currentTime;
            }

            this.processCompletedTasks();
         } else {
            if (this.chatNotifications.get()) {
               this.error("HoleTunnelStairsESP was disabled!", new Object[0]);
            }

            this.toggle();
         }
      }
   }

   private void clearOldCacheEntries() {
      if (this.solidBlockCache.size() > 1000) {
         this.solidBlockCache.clear();
      }

      if (this.blockStateCache.size() > 1000) {
         this.blockStateCache.clear();
      }
   }

   private void startAsyncScan() {
      Set<AABB> holes = this.getHolesFromHoleESP();
      if (holes != null && !holes.isEmpty()) {
         this.isScanning = true;
         List<AABB> newHoles = new ArrayList<>();

         for (AABB hole : holes) {
            if (!this.processedHoles.contains(hole) && !this.pendingProcessing.contains(hole)) {
               newHoles.add(hole);
               this.pendingProcessing.add(hole);
            }
         }

         int maxConcurrentTasks = Math.min(newHoles.size(), this.maxThreads.get());

         for (int i = 0; i < maxConcurrentTasks; i++) {
            if (i < newHoles.size()) {
               Future<Entry<AABB, CoveredHole.CoveredHoleInfo>> future = this.executorService.submit(new CoveredHole.HoleCheckTask(newHoles.get(i)));
               this.pendingTasks.add(future);
            }
         }

         this.coveredHoles.keySet().retainAll(holes);
         this.processedHoles.retainAll(holes);
         this.pendingProcessing.retainAll(holes);
      }
   }

   private void processCompletedTasks() {
      Iterator<Future<Entry<AABB, CoveredHole.CoveredHoleInfo>>> iterator = this.pendingTasks.iterator();
      int processedCount = 0;
      int maxProcessPerTick = 3;

      while (iterator.hasNext() && processedCount < 3) {
         Future<Entry<AABB, CoveredHole.CoveredHoleInfo>> task = iterator.next();
         if (task.isDone()) {
            try {
               Entry<AABB, CoveredHole.CoveredHoleInfo> result = task.get(1L, TimeUnit.MILLISECONDS);
               if (result != null) {
                  this.coveredHoles.put(result.getKey(), result.getValue());
                  this.pendingProcessing.remove(result.getKey());
                  if (this.chatNotifications.get() && !this.notifiedHoles.contains(result.getKey())) {
                     AABB hole = result.getKey();
                     BlockPos coverPos = result.getValue().coverPos;
                     int depth = (int)(hole.maxY - hole.minY);
                     this.info(String.format("Covered Hole found at %s (depth: %d)", coverPos.toShortString(), depth), new Object[0]);
                     this.notifiedHoles.add(result.getKey());
                  }
               }
            } catch (Exception var12) {
            } finally {
               iterator.remove();
               processedCount++;
            }
         }
      }

      if (this.pendingTasks.isEmpty()) {
         this.isScanning = false;
      }
   }

   private Set<AABB> getHolesFromHoleESP() {
      try {
         return this.holeESP != null ? this.holeESP.getHoles() : Collections.emptySet();
      } catch (Exception var2) {
         return Collections.emptySet();
      }
   }

   @EventHandler
   private void onRender3D(Render3DEvent event) {
      if (this.mc.level != null) {
         for (Entry<AABB, CoveredHole.CoveredHoleInfo> entry : this.coveredHoles.entrySet()) {
            AABB hole = entry.getKey();
            CoveredHole.CoveredHoleInfo info = entry.getValue();

            try {
               event.renderer
                  .box(hole.minX, hole.minY, hole.minZ, hole.maxX, hole.maxY, hole.maxZ, this.sideColor.get(), this.lineColor.get(), this.shapeMode.get(), 0);
               event.renderer
                  .box(
                     (double)info.coverPos.getX(),
                     (double)info.coverPos.getY(),
                     (double)info.coverPos.getZ(),
                     (double)(info.coverPos.getX() + 1),
                     (double)(info.coverPos.getY() + 1),
                     (double)(info.coverPos.getZ() + 1),
                     this.sideColor.get(),
                     this.lineColor.get(),
                     this.shapeMode.get(),
                     0
                  );
            } catch (Exception var7) {
            }
         }
      }
   }

   private static class CoveredHoleInfo {
      public final BlockPos coverPos;
      public final AABB holeBox;

      public CoveredHoleInfo(BlockPos coverPos, AABB holeBox) {
         this.coverPos = coverPos;
         this.holeBox = holeBox;
      }
   }

   private class HoleCheckTask implements Callable<Entry<AABB, CoveredHole.CoveredHoleInfo>> {
      private final AABB hole;

      public HoleCheckTask(AABB hole) {
         Objects.requireNonNull(CoveredHole.this);
         super();
         this.hole = hole;
      }

      public Entry<AABB, CoveredHole.CoveredHoleInfo> call() {
         try {
            if (CoveredHole.this.mc.level == null) {
               return null;
            } else {
               BlockPos topPos = new BlockPos((int)this.hole.minX, (int)this.hole.maxY, (int)this.hole.minZ);
               if (this.isSolidBlockCached(topPos)) {
                  boolean isPlayerCovered = !CoveredHole.this.onlyPlayerCovered.get() || this.isLikelyPlayerCovered(topPos, this.hole);
                  if (isPlayerCovered) {
                     return new SimpleEntry<>(this.hole, new CoveredHole.CoveredHoleInfo(topPos, this.hole));
                  }
               }

               return null;
            }
         } catch (Exception var3) {
            return null;
         }
      }

      private boolean isLikelyPlayerCovered(BlockPos coverPos, AABB hole) {
         try {
            BlockState coverBlock = this.getBlockStateCached(coverPos);
            if (coverBlock == null) {
               return false;
            } else if (this.isCommonBuildingBlock(coverBlock)) {
               return true;
            } else {
               int matchingBlocks = 0;
               BlockPos[] checkPositions = new BlockPos[]{coverPos.north(), coverPos.south(), coverPos.east(), coverPos.west()};

               for (BlockPos pos : checkPositions) {
                  BlockState state = this.getBlockStateCached(pos);
                  if (state != null && state.getBlock() == coverBlock.getBlock()) {
                     matchingBlocks++;
                  }
               }

               return matchingBlocks < 2;
            }
         } catch (Exception var11) {
            return false;
         }
      }

      private boolean isCommonBuildingBlock(BlockState state) {
         if (state == null) {
            return false;
         } else {
            String blockName = state.getBlock().getDescriptionId().toLowerCase();
            return blockName.contains("cobblestone")
               || blockName.contains("stone_brick")
               || blockName.contains("plank")
               || blockName.contains("log")
               || blockName.contains("wool")
               || blockName.contains("concrete")
               || blockName.contains("terracotta")
               || blockName.contains("glass");
         }
      }

      private boolean isSolidBlockCached(BlockPos pos) {
         return CoveredHole.this.mc.level == null ? false : CoveredHole.this.solidBlockCache.computeIfAbsent(pos, p -> {
            try {
               BlockState state = CoveredHole.this.mc.level.getBlockState(p);
               return state != null && state.isRedstoneConductor(CoveredHole.this.mc.level, p);
            } catch (Exception var3) {
               return false;
            }
         });
      }

      private BlockState getBlockStateCached(BlockPos pos) {
         return CoveredHole.this.mc.level == null ? null : CoveredHole.this.blockStateCache.computeIfAbsent(pos, p -> {
            try {
               return CoveredHole.this.mc.level.getBlockState(p);
            } catch (Exception var3) {
               return null;
            }
         });
      }
   }
}
