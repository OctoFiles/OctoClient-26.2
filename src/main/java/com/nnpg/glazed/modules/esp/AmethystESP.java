package com.nnpg.glazed.modules.esp;

import com.nnpg.glazed.GlazedAddon;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.BlockUpdateEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.MeteorToast;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

public class AmethystESP extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgRender = this.settings.createGroup("Render");
   private final Setting<Integer> threshold = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("threshold")
            .description("Connected amethyst blocks needed for a chunk to be marked.")
            .defaultValue(Integer.valueOf(12))
            .min(1)
            .sliderRange(1, 100)
            .build()
      );
   private final Setting<Integer> simDistance = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("sim-distance")
            .description("Chunk radius to scan around you.")
            .defaultValue(Integer.valueOf(8))
            .min(1)
            .sliderRange(1, 32)
            .build()
      );
   private final Setting<Integer> minY = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("min-y")
            .description("Lowest Y level to scan.")
            .defaultValue(Integer.valueOf(-58))
            .min(-64)
            .sliderRange(-64, 320)
            .build()
      );
   private final Setting<Integer> maxY = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("max-y")
            .description("Highest Y level to scan.")
            .defaultValue(Integer.valueOf(30))
            .min(-64)
            .sliderRange(-64, 320)
            .build()
      );
   private final Setting<Integer> scanRadius = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("scan-radius")
            .description("How far around the middle of a geode to look for unlit spawnable space.")
            .defaultValue(Integer.valueOf(8))
            .min(1)
            .max(24)
            .sliderRange(1, 24)
            .build()
      );
   private final Setting<Boolean> linkGeodes = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("link-geodes")
            .description("Fill in the chunks between every pair of qualifying geodes.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> linkThreshold = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("link-threshold")
            .description("Hits a chunk needs before it counts as a link anchor.")
            .defaultValue(Integer.valueOf(12))
            .min(1)
            .max(100)
            .sliderRange(1, 100)
            .visible(this.linkGeodes::get)
            .build()
      );
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Toast when a new geode is found.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> tracers = this.sgRender
      .add(new BoolSetting.Builder().name("tracers").description("Draw lines to the amethyst blocks.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> chunkBox = this.sgRender
      .add(new BoolSetting.Builder().name("chunk-box").description("Draw a box around the whole marked chunk.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<SettingColor> espColor = this.sgRender
      .add(
         new ColorSetting.Builder().name("esp-color").description("Colour for the amethyst blocks.").defaultValue(new SettingColor(180, 100, 255, 255)).build()
      );
   private final Setting<SettingColor> chunkColor = this.sgRender
      .add(new ColorSetting.Builder().name("chunk-color").description("Colour for the chunk box.").defaultValue(new SettingColor(180, 100, 255, 60)).build());
   private final Setting<SettingColor> linkColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("link-color")
            .description("Colour of the area drawn between linked geodes.")
            .defaultValue(new SettingColor(180, 100, 255, 40))
            .visible(this.linkGeodes::get)
            .build()
      );
   private final Setting<ShapeMode> shapeMode = this.sgRender
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("shape-mode"))
                  .description("How the boxes are drawn."))
               .defaultValue(ShapeMode.Lines))
            .build()
      );
   private final Setting<Integer> maxBoxes = this.sgRender
      .add(
         new IntSetting.Builder()
            .name("max-boxes")
            .description("Cap on rendered block boxes, to keep frames stable.")
            .defaultValue(Integer.valueOf(400))
            .min(1)
            .sliderRange(50, 2000)
            .build()
      );
   private final Setting<Integer> maxTracers = this.sgRender
      .add(
         new IntSetting.Builder()
            .name("max-tracers")
            .description("Cap on rendered tracers.")
            .defaultValue(Integer.valueOf(80))
            .min(1)
            .sliderRange(10, 400)
            .build()
      );
   private static final int MAX_HITS_PER_CHUNK = 9000;
   private static final int NEIGHBOUR_LIGHT = 4;
   private static final int PRUNE_EXTRA_CHUNKS = 6;
   private static final int SCAN_INTERVAL_TICKS = 10;
   private final Set<Long> queuedChunks = ConcurrentHashMap.newKeySet();
   private final Set<ChunkPos> markedChunks = ConcurrentHashMap.newKeySet();
   private final Set<ChunkPos> linkedChunks = ConcurrentHashMap.newKeySet();
   private final Map<ChunkPos, Set<BlockPos>> foundPositions = new ConcurrentHashMap<>();
   private final LinkedBlockingQueue<ChunkPos> scanQueue = new LinkedBlockingQueue<>();
   private final AtomicBoolean scannerRunning = new AtomicBoolean(false);
   private final LinkedBlockingQueue<ChunkPos> pendingToasts = new LinkedBlockingQueue<>();
   private ExecutorService scanExecutor;
   private int tickCounter;

   public AmethystESP() {
      super(GlazedAddon.esp, "amethyst-esp", "Finds amethyst geodes and marks the chunks holding them.");
   }

   @Override
   public void onActivate() {
      this.reset();
      this.scanExecutor = Executors.newSingleThreadExecutor(runnable -> {
         Thread thread = new Thread(runnable, "Glazed-AmethystESP");
         thread.setDaemon(true);
         return thread;
      });
      this.enqueueAround();
   }

   @Override
   public void onDeactivate() {
      if (this.scanExecutor != null) {
         this.scanExecutor.shutdownNow();
         this.scanExecutor = null;
      }

      this.reset();
   }

   private void reset() {
      this.queuedChunks.clear();
      this.markedChunks.clear();
      this.linkedChunks.clear();
      this.foundPositions.clear();
      this.scanQueue.clear();
      this.pendingToasts.clear();
      this.scannerRunning.set(false);
      this.tickCounter = 0;
   }

   @EventHandler
   private void onTick(TickEvent.Post event) {
      if (this.mc.player != null && this.mc.level != null) {
         if (++this.tickCounter % 10 == 0) {
            this.enqueueAround();
         }

         this.drainScanQueue();
         this.pruneFarClusters();
         this.rebuildLinks();
         this.showPendingToasts();
      }
   }

   private void enqueueAround() {
      if (this.mc.player != null) {
         int radius = this.simDistance.get();
         ChunkPos center = this.mc.player.chunkPosition();

         for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
               this.enqueueChunk(center.x() + dx, center.z() + dz);
            }
         }
      }
   }

   private void enqueueChunk(int chunkX, int chunkZ) {
      long encoded = ChunkPos.pack(chunkX, chunkZ);
      if (this.queuedChunks.add(encoded)) {
         this.scanQueue.add(new ChunkPos(chunkX, chunkZ));
      }
   }

   private void drainScanQueue() {
      if (this.scanExecutor != null && !this.scannerRunning.get() && !this.scanQueue.isEmpty()) {
         List<ChunkPos> batch = new ArrayList<>();
         this.scanQueue.drainTo(batch);
         if (!batch.isEmpty()) {
            for (ChunkPos pos : batch) {
               this.queuedChunks.remove(ChunkPos.pack(pos.x(), pos.z()));
            }

            List<LevelChunk> chunks = new ArrayList<>(batch.size());

            for (ChunkPos pos : batch) {
               LevelChunk chunk = this.mc.level.getChunkSource().getChunkNow(pos.x(), pos.z());
               if (chunk != null) {
                  chunks.add(chunk);
               }
            }

            if (!chunks.isEmpty()) {
               this.scannerRunning.set(true);
               int minYValue = Math.min(this.minY.get(), this.maxY.get());
               int maxYValue = Math.max(this.minY.get(), this.maxY.get());
               int required = this.threshold.get();
               this.scanExecutor.submit(() -> {
                  try {
                     for (LevelChunk chunk : chunks) {
                        this.scanChunk(chunk, minYValue, maxYValue, required);
                     }
                  } finally {
                     this.scannerRunning.set(false);
                  }
               });
            }
         }
      }
   }

   private BlockPos findGeodeCentre(LevelChunk chunk, int fromY, int toY) {
      ChunkPos chunkPos = chunk.getPos();
      int originX = chunkPos.getMinBlockX();
      int originZ = chunkPos.getMinBlockZ();
      long sumX = 0L;
      long sumY = 0L;
      long sumZ = 0L;
      int count = 0;
      MutableBlockPos cursor = new MutableBlockPos();

      for (int y = fromY; y <= toY; y++) {
         for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
               cursor.set(originX + x, y, originZ + z);
               BlockState state = chunk.getBlockState(cursor);
               if (state.is(Blocks.AMETHYST_BLOCK) || state.is(Blocks.BUDDING_AMETHYST)) {
                  sumX += (long)cursor.getX();
                  sumY += (long)cursor.getY();
                  sumZ += (long)cursor.getZ();
                  count++;
               }
            }
         }
      }

      return count == 0 ? null : new BlockPos((int)(sumX / (long)count), (int)(sumY / (long)count), (int)(sumZ / (long)count));
   }

   private void scanChunk(LevelChunk chunk, int fromY, int toY, int required) {
      ChunkPos chunkPos = chunk.getPos();
      Level level = this.mc.level;
      if (level == null) {
         this.forget(chunkPos);
      } else {
         int bottom = Math.max(fromY, chunk.getMinY());
         int top = Math.min(toY, chunk.getMinY() + chunk.getHeight() - 1);
         BlockPos centre = this.findGeodeCentre(chunk, bottom, top);
         if (centre == null) {
            this.forget(chunkPos);
         } else {
            Set<BlockPos> hits = this.darkSpots(level, centre);
            if (hits.isEmpty()) {
               this.forget(chunkPos);
            } else {
               this.foundPositions.put(chunkPos, hits);
               if (hits.size() < required) {
                  this.markedChunks.remove(chunkPos);
               } else {
                  if (this.markedChunks.add(chunkPos) && this.notifications.get()) {
                     this.pendingToasts.add(chunkPos);
                  }
               }
            }
         }
      }
   }

   private Set<BlockPos> darkSpots(Level level, BlockPos centre) {
      Set<BlockPos> hits = new HashSet<>();
      int radius = this.scanRadius.get();
      MutableBlockPos cursor = new MutableBlockPos();
      MutableBlockPos neighbour = new MutableBlockPos();

      for (int dx = -radius; dx <= radius; dx++) {
         for (int dy = -radius; dy <= radius; dy++) {
            for (int dz = -radius; dz <= radius; dz++) {
               if (hits.size() >= 9000) {
                  return hits;
               }

               cursor.set(centre.getX() + dx, centre.getY() + dy, centre.getZ() + dz);
               BlockState state = level.getBlockState(cursor);
               if ((state.is(Blocks.AIR) || state.is(Blocks.AMETHYST_CLUSTER)) && level.getBrightness(LightLayer.BLOCK, cursor) == 0) {
                  BlockPos darkAir = null;
                  boolean lit = false;

                  for (Direction direction : Direction.values()) {
                     neighbour.set(cursor.getX() + direction.getStepX(), cursor.getY() + direction.getStepY(), cursor.getZ() + direction.getStepZ());
                     int light = level.getBrightness(LightLayer.BLOCK, neighbour);
                     if (light > 4) {
                        lit = true;
                        break;
                     }

                     if (darkAir == null && light == 0 && level.getBlockState(neighbour).is(Blocks.AIR)) {
                        darkAir = neighbour.immutable();
                     }
                  }

                  if (!lit && darkAir != null) {
                     for (Direction direction : Direction.values()) {
                        neighbour.set(darkAir.getX() + direction.getStepX(), darkAir.getY() + direction.getStepY(), darkAir.getZ() + direction.getStepZ());
                        if (level.getBrightness(LightLayer.BLOCK, neighbour) > 4) {
                           lit = true;
                           break;
                        }
                     }

                     if (!lit) {
                        hits.add(cursor.immutable());
                     }
                  }
               }
            }
         }
      }

      return hits;
   }

   private void forget(ChunkPos pos) {
      this.foundPositions.remove(pos);
      this.markedChunks.remove(pos);
   }

   private void rebuildLinks() {
      this.linkedChunks.clear();
      if (this.linkGeodes.get()) {
         int need = this.linkThreshold.get();
         List<ChunkPos> hot = new ArrayList<>();

         for (Entry<ChunkPos, Set<BlockPos>> entry : this.foundPositions.entrySet()) {
            if (entry.getValue().size() >= need) {
               hot.add(entry.getKey());
            }
         }

         if (!hot.isEmpty()) {
            this.linkedChunks.addAll(hot);

            for (int i = 0; i < hot.size(); i++) {
               for (int j = i + 1; j < hot.size(); j++) {
                  ChunkPos a = hot.get(i);
                  ChunkPos b = hot.get(j);

                  for (int x = Math.min(a.x(), b.x()); x <= Math.max(a.x(), b.x()); x++) {
                     for (int z = Math.min(a.z(), b.z()); z <= Math.max(a.z(), b.z()); z++) {
                        this.linkedChunks.add(new ChunkPos(x, z));
                     }
                  }
               }
            }
         }
      }
   }

   private void pruneFarClusters() {
      if (this.mc.player != null) {
         int radius = this.simDistance.get() + 6;
         ChunkPos center = this.mc.player.chunkPosition();
         this.foundPositions.keySet().removeIf(pos -> isOutside(pos, center, radius));
         this.markedChunks.removeIf(pos -> isOutside(pos, center, radius));
         this.linkedChunks.removeIf(pos -> isOutside(pos, center, radius));
      }
   }

   private static boolean isOutside(ChunkPos pos, ChunkPos center, int radius) {
      return Math.abs(pos.x() - center.x()) > radius || Math.abs(pos.z() - center.z()) > radius;
   }

   private void showPendingToasts() {
      ChunkPos pos = this.pendingToasts.poll();
      if (pos != null) {
         Set<BlockPos> hits = this.foundPositions.get(pos);
         int count = hits == null ? 0 : hits.size();
         this.mc
            .gui
            .toastManager()
            .addToast(
               new MeteorToast.Builder(this.title)
                  .text("Geode found: " + count + " blocks at " + (pos.x() * 16 + 8) + ", " + (pos.z() * 16 + 8))
                  .icon(Items.AMETHYST_CLUSTER)
                  .build()
            );
      }
   }

   @EventHandler
   private void onBlockUpdate(BlockUpdateEvent event) {
      this.enqueueChunk(event.pos.getX() >> 4, event.pos.getZ() >> 4);
   }

   @EventHandler
   private void onRender3D(Render3DEvent event) {
      if (this.mc.player != null && this.mc.level != null) {
         Color blockColor = new Color(this.espColor.get());
         if (this.chunkBox.get()) {
            Color boxColor = new Color(this.chunkColor.get());
            int lowY = Math.min(this.minY.get(), this.maxY.get());
            int highY = Math.max(this.minY.get(), this.maxY.get());

            for (ChunkPos pos : this.markedChunks) {
               event.renderer
                  .box(
                     (double)pos.getMinBlockX(),
                     (double)lowY,
                     (double)pos.getMinBlockZ(),
                     (double)(pos.getMaxBlockX() + 1),
                     (double)highY,
                     (double)(pos.getMaxBlockZ() + 1),
                     boxColor,
                     boxColor,
                     this.shapeMode.get(),
                     0
                  );
            }
         }

         if (this.linkGeodes.get() && !this.linkedChunks.isEmpty()) {
            Color areaColor = new Color(this.linkColor.get());
            int lowY = Math.min(this.minY.get(), this.maxY.get());
            int highY = Math.max(this.minY.get(), this.maxY.get());

            for (ChunkPos pos : this.linkedChunks) {
               if (!this.markedChunks.contains(pos)) {
                  event.renderer
                     .box(
                        (double)pos.getMinBlockX(),
                        (double)lowY,
                        (double)pos.getMinBlockZ(),
                        (double)(pos.getMaxBlockX() + 1),
                        (double)highY,
                        (double)(pos.getMaxBlockZ() + 1),
                        areaColor,
                        areaColor,
                        this.shapeMode.get(),
                        0
                     );
               }
            }
         }

         int boxes = 0;
         int boxBudget = this.maxBoxes.get();

         for (Set<BlockPos> positions : this.foundPositions.values()) {
            for (BlockPos posx : positions) {
               if (boxes++ >= boxBudget) {
                  break;
               }

               event.renderer
                  .box(
                     (double)posx.getX(),
                     (double)posx.getY(),
                     (double)posx.getZ(),
                     (double)(posx.getX() + 1),
                     (double)(posx.getY() + 1),
                     (double)(posx.getZ() + 1),
                     blockColor,
                     blockColor,
                     this.shapeMode.get(),
                     0
                  );
            }
         }

         if (this.tracers.get()) {
            int drawn = 0;
            int tracerBudget = this.maxTracers.get();

            for (Set<BlockPos> positions : this.foundPositions.values()) {
               if (!positions.isEmpty()) {
                  if (drawn++ >= tracerBudget) {
                     return;
                  }

                  double x = 0.0;
                  double y = 0.0;
                  double z = 0.0;

                  for (BlockPos posx : positions) {
                     x += (double)posx.getX() + 0.5;
                     y += (double)posx.getY() + 0.5;
                     z += (double)posx.getZ() + 0.5;
                  }

                  int count = positions.size();
                  event.renderer
                     .line(
                        RenderUtils.center.x(),
                        RenderUtils.center.y,
                        RenderUtils.center.z(),
                        x / (double)count,
                        y / (double)count,
                        z / (double)count,
                        blockColor
                     );
               }
            }
         }
      }
   }

   @Override
   public String getInfoString() {
      return String.valueOf(this.markedChunks.size());
   }
}
