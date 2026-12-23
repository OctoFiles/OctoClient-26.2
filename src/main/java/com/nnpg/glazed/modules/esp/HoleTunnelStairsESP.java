package com.nnpg.glazed.modules.esp;

import com.nnpg.glazed.GlazedAddon;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.Renderer3D;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.network.MeteorExecutor;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class HoleTunnelStairsESP extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgHParams = this.settings.createGroup("Hole Parameters");
   private final SettingGroup sgTParams = this.settings.createGroup("Tunnel Parameters");
   private final SettingGroup sgSParams = this.settings.createGroup("Stairs Parameters");
   private final SettingGroup sgRender = this.settings.createGroup("Rendering");
   private final Setting<HoleTunnelStairsESP.DetectionMode> detectionMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("Detection Mode"))
                  .description("Choose what to detect: holes, tunnels, stairs, or all."))
               .defaultValue(HoleTunnelStairsESP.DetectionMode.ALL))
            .build()
      );
   private final Setting<Integer> maxChunks = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("Chunks to process/tick")
            .description("Amount of Chunks to process per tick")
            .defaultValue(Integer.valueOf(10))
            .min(1)
            .sliderRange(1, 100)
            .build()
      );
   private final Setting<Boolean> airBlocks = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("Detect only Air blocks as passable.")
            .description("Only marks tunnels or holes if their blocks are air as oppose to if the blocks are passable.")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Integer> minY = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("Detection Y Minimum OffSet")
            .description("Scans blocks above or at this this many blocks from minimum build limit.")
            .min(0)
            .sliderRange(0, 319)
            .defaultValue(Integer.valueOf(0))
            .build()
      );
   private final Setting<Integer> maxY = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("Detection Y Maximum OffSet")
            .description("Scans blocks below or at this this many blocks from maximum build limit.")
            .min(0)
            .sliderRange(0, 319)
            .defaultValue(Integer.valueOf(0))
            .build()
      );
   private final Setting<Integer> minHoleDepth = this.sgHParams
      .add(
         new IntSetting.Builder()
            .name("Min Hole Depth")
            .description("Minimum depth for a hole to be detected")
            .defaultValue(Integer.valueOf(4))
            .min(1)
            .sliderMax(20)
            .build()
      );
   private final Setting<Integer> minTunnelLength = this.sgTParams
      .add(
         new IntSetting.Builder()
            .name("Min Tunnel Length")
            .description("Minimum length for a tunnel to be detected")
            .defaultValue(Integer.valueOf(3))
            .min(1)
            .sliderMax(20)
            .build()
      );
   private final Setting<Integer> minTunnelHeight = this.sgTParams
      .add(
         new IntSetting.Builder()
            .name("Min Tunnel Height")
            .description("Minimum height of the tunnels to be detected")
            .defaultValue(Integer.valueOf(2))
            .min(1)
            .sliderMax(10)
            .build()
      );
   private final Setting<Integer> maxTunnelHeight = this.sgTParams
      .add(
         new IntSetting.Builder()
            .name("Max Tunnel Height")
            .description("Maximum height of the tunnels to be detected")
            .defaultValue(Integer.valueOf(3))
            .min(2)
            .sliderMax(10)
            .build()
      );
   private final Setting<Boolean> diagonals = this.sgTParams
      .add(
         new BoolSetting.Builder()
            .name("Detect Diagonal Tunnels.")
            .description("Detects diagonal tunnels when tunnels are selected to be detected.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> minDiagonalLength = this.sgTParams
      .add(
         new IntSetting.Builder()
            .name("Min Diagonal Tunnel Length")
            .description("Minimum length for diagonal tunnels to be detected")
            .defaultValue(Integer.valueOf(3))
            .min(1)
            .sliderMax(20)
            .visible(this.diagonals::get)
            .build()
      );
   private final Setting<Integer> minDiagonalWidth = this.sgTParams
      .add(
         new IntSetting.Builder()
            .name("Min Diagonal Tunnel Width")
            .description("Minimum width for diagonal tunnels to be detected")
            .defaultValue(Integer.valueOf(2))
            .min(2)
            .sliderMax(10)
            .visible(this.diagonals::get)
            .build()
      );
   private final Setting<Integer> maxDiagonalWidth = this.sgTParams
      .add(
         new IntSetting.Builder()
            .name("Max Diagonal Tunnel Width")
            .description("Maximum width for diagonal tunnels to be detected")
            .defaultValue(Integer.valueOf(4))
            .min(2)
            .sliderMax(10)
            .visible(this.diagonals::get)
            .build()
      );
   private final Setting<Integer> minStaircaseLength = this.sgSParams
      .add(
         new IntSetting.Builder()
            .name("Min Staircase Length")
            .description("Minimum length for a staircase to be detected")
            .defaultValue(Integer.valueOf(3))
            .min(1)
            .sliderMax(20)
            .build()
      );
   private final Setting<Integer> minStaircaseHeight = this.sgSParams
      .add(
         new IntSetting.Builder()
            .name("Min Staircase Height")
            .description("Minimum height of the staircase to be detected")
            .defaultValue(Integer.valueOf(3))
            .min(2)
            .sliderMax(10)
            .build()
      );
   private final Setting<Integer> maxStaircaseHeight = this.sgSParams
      .add(
         new IntSetting.Builder()
            .name("Max Staircase Height")
            .description("Maximum height of the staircase to be detected")
            .defaultValue(Integer.valueOf(5))
            .min(2)
            .sliderMax(10)
            .build()
      );
   private final Setting<ShapeMode> shapeMode = this.sgRender
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("shape-mode"))
                  .description("How the shapes are rendered."))
               .defaultValue(ShapeMode.Both))
            .build()
      );
   private final Setting<SettingColor> holeLineColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("1x1-hole-line-color")
            .description("The color of the lines for 1x1 holes being rendered.")
            .defaultValue(new SettingColor(255, 0, 0, 95))
            .build()
      );
   private final Setting<SettingColor> holeSideColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("1x1-hole-side-color")
            .description("The color of the sides for 1x1 holes being rendered.")
            .defaultValue(new SettingColor(255, 0, 0, 30))
            .build()
      );
   private final Setting<SettingColor> hole3x1LineColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("3x1-hole-line-color")
            .description("The color of the lines for 3x1 holes being rendered.")
            .defaultValue(new SettingColor(255, 165, 0, 95))
            .build()
      );
   private final Setting<SettingColor> hole3x1SideColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("3x1-hole-side-color")
            .description("The color of the sides for 3x1 holes being rendered.")
            .defaultValue(new SettingColor(255, 165, 0, 30))
            .build()
      );
   private final Setting<SettingColor> tunnelLineColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("tunnel-line-color")
            .description("The color of the lines for the tunnels being rendered.")
            .defaultValue(new SettingColor(0, 0, 255, 95))
            .build()
      );
   private final Setting<SettingColor> tunnelSideColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("tunnel-side-color")
            .description("The color of the sides for the tunnels being rendered.")
            .defaultValue(new SettingColor(0, 0, 255, 30))
            .build()
      );
   private final Setting<SettingColor> staircaseLineColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("staircase-line-color")
            .description("The color of the lines for the staircases being rendered.")
            .defaultValue(new SettingColor(255, 0, 255, 95))
            .build()
      );
   private final Setting<SettingColor> staircaseSideColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("staircase-side-color")
            .description("The color of the sides for the staircases being rendered.")
            .defaultValue(new SettingColor(255, 0, 255, 30))
            .build()
      );
   private static final Direction[] DIRECTIONS = new Direction[]{Direction.EAST, Direction.WEST, Direction.NORTH, Direction.SOUTH};
   private final Long2ObjectMap<HoleTunnelStairsESP.TChunk> chunks = new Long2ObjectOpenHashMap();
   private final Queue<ChunkAccess> chunkQueue = new LinkedList<>();
   private final Set<AABB> holes = Collections.newSetFromMap(new ConcurrentHashMap<>());
   private final Set<AABB> tunnels = Collections.newSetFromMap(new ConcurrentHashMap<>());
   private final Set<AABB> staircases = Collections.newSetFromMap(new ConcurrentHashMap<>());
   private final Set<AABB> holes3x1 = Collections.newSetFromMap(new ConcurrentHashMap<>());
   private static final int CLEANUP_INTERVAL_TICKS = 20;
   private int cleanupTicks = 0;
   private final Set<Long> loadedChunkKeys = new HashSet<>();

   public HoleTunnelStairsESP() {
      super(GlazedAddon.esp, "hole-tunnel-stair-esp", "Finds and highlights holes and tunnels and stairs.");
   }

   public Set<AABB> getHoles() {
      return new HashSet<>(this.holes);
   }

   @Override
   public void onDeactivate() {
      this.chunks.clear();
      this.chunkQueue.clear();
      this.holes.clear();
      this.tunnels.clear();
      this.staircases.clear();
      this.holes3x1.clear();
   }

   @EventHandler
   private void onTick(TickEvent.Post event) {
      synchronized (this.chunks) {
         ObjectIterator var3 = this.chunks.values().iterator();

         while (var3.hasNext()) {
            HoleTunnelStairsESP.TChunk tChunk = (HoleTunnelStairsESP.TChunk)var3.next();
            tChunk.marked = false;
         }

         for (ChunkAccess chunk : Utils.chunks(true)) {
            long key = ChunkPos.pack(chunk.getPos().x(), chunk.getPos().z());
            if (this.chunks.containsKey(key)) {
               ((HoleTunnelStairsESP.TChunk)this.chunks.get(key)).marked = true;
            } else if (!this.chunkQueue.contains(chunk)) {
               this.chunkQueue.add(chunk);
            }
         }

         this.processChunkQueue();
         this.chunks.values().removeIf(tChunk -> !tChunk.marked);
      }

      if (++this.cleanupTicks >= 20) {
         this.cleanupTicks = 0;
         this.removeBoxesOutsideRenderDistance();
      }
   }

   private void removeBoxesOutsideRenderDistance() {
      this.loadedChunkKeys.clear();

      for (ChunkAccess chunk : Utils.chunks(true)) {
         this.loadedChunkKeys.add(ChunkPos.pack(chunk.getPos().x(), chunk.getPos().z()));
      }

      if (!this.loadedChunkKeys.isEmpty()) {
         this.removeBoxesOutsideRenderDistance(this.holes);
         this.removeBoxesOutsideRenderDistance(this.tunnels);
         this.removeBoxesOutsideRenderDistance(this.staircases);
         this.removeBoxesOutsideRenderDistance(this.holes3x1);
      }
   }

   private void removeBoxesOutsideRenderDistance(Set<AABB> boxSet) {
      boxSet.removeIf(box -> !this.loadedChunkKeys.contains(ChunkPos.pack((int)Math.floor(box.minX) >> 4, (int)Math.floor(box.minZ) >> 4)));
   }

   @EventHandler
   private void onRender3D(Render3DEvent event) {
      switch ((HoleTunnelStairsESP.DetectionMode)this.detectionMode.get()) {
         case ALL:
            this.renderHoles(event.renderer);
            this.renderTunnels(event.renderer);
            this.renderStaircases(event.renderer);
            this.render3x1Holes(event.renderer);
            break;
         case HOLES_AND_TUNNELS:
            this.renderHoles(event.renderer);
            this.renderTunnels(event.renderer);
            this.render3x1Holes(event.renderer);
            break;
         case HOLES_AND_STAIRCASES:
            this.renderHoles(event.renderer);
            this.renderStaircases(event.renderer);
            this.render3x1Holes(event.renderer);
            break;
         case TUNNELS_AND_STAIRCASES:
            this.renderTunnels(event.renderer);
            this.renderStaircases(event.renderer);
            break;
         case HOLES:
            this.renderHoles(event.renderer);
            this.render3x1Holes(event.renderer);
            break;
         case TUNNELS:
            this.renderTunnels(event.renderer);
            break;
         case STAIRCASES:
            this.renderStaircases(event.renderer);
            break;
         case HOLES_3X1_AND_TUNNELS:
            this.renderHoles(event.renderer);
            this.render3x1Holes(event.renderer);
            this.renderTunnels(event.renderer);
      }
   }

   private void renderHoles(Renderer3D renderer) {
      for (AABB box : this.holes) {
         renderer.box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, this.holeSideColor.get(), this.holeLineColor.get(), this.shapeMode.get(), 0);
      }
   }

   private void render3x1Holes(Renderer3D renderer) {
      for (AABB box : this.holes3x1) {
         renderer.box(
            box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, this.hole3x1SideColor.get(), this.hole3x1LineColor.get(), this.shapeMode.get(), 0
         );
      }
   }

   private void renderTunnels(Renderer3D renderer) {
      for (AABB box : this.tunnels) {
         renderer.box(
            box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, this.tunnelSideColor.get(), this.tunnelLineColor.get(), this.shapeMode.get(), 0
         );
      }
   }

   private void renderStaircases(Renderer3D renderer) {
      for (AABB box : this.staircases) {
         renderer.box(
            box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, this.staircaseSideColor.get(), this.staircaseLineColor.get(), this.shapeMode.get(), 0
         );
      }
   }

   private void processChunkQueue() {
      int maxChunksPerTick = this.maxChunks.get();
      int processed = 0;

      while (!this.chunkQueue.isEmpty() && processed < maxChunksPerTick) {
         ChunkAccess chunk = this.chunkQueue.poll();
         if (chunk != null) {
            HoleTunnelStairsESP.TChunk tChunk = new HoleTunnelStairsESP.TChunk(chunk.getPos().x(), chunk.getPos().z());
            this.chunks.put(tChunk.getKey(), tChunk);
            MeteorExecutor.execute(() -> this.searchChunk(chunk, tChunk));
            processed++;
         }
      }
   }

   private void searchChunk(ChunkAccess chunk, HoleTunnelStairsESP.TChunk tChunk) {
      LevelChunkSection[] sections = chunk.getSections();
      int Ymin = this.mc.level.getMinY() + this.minY.get();
      int Ymax = this.mc.level.getMaxY() - this.maxY.get();
      int Y = this.mc.level.getMinY();

      for (LevelChunkSection section : sections) {
         if (section != null && !section.hasOnlyAir()) {
            for (int z = 0; z < 16; z++) {
               for (int x = 0; x < 16; x++) {
                  for (int y = 0; y < 16; y++) {
                     int currentY = Y + y;
                     if (currentY > Ymin && currentY < Ymax) {
                        BlockPos pos = chunk.getPos().getBlockAt(x, currentY, z);
                        if (this.isPassableBlock(pos)) {
                           switch ((HoleTunnelStairsESP.DetectionMode)this.detectionMode.get()) {
                              case ALL:
                                 this.checkHole(pos, this.holes);
                                 this.check3x1Hole(pos, this.holes3x1);
                                 this.checkTunnel(pos);
                                 if (this.diagonals.get()) {
                                    this.checkDiagonalTunnel(pos);
                                 }

                                 this.checkStaircase(pos);
                                 break;
                              case HOLES_AND_TUNNELS:
                                 this.checkHole(pos, this.holes);
                                 this.check3x1Hole(pos, this.holes3x1);
                                 this.checkTunnel(pos);
                                 if (this.diagonals.get()) {
                                    this.checkDiagonalTunnel(pos);
                                 }
                                 break;
                              case HOLES_AND_STAIRCASES:
                                 this.checkHole(pos, this.holes);
                                 this.check3x1Hole(pos, this.holes3x1);
                                 this.checkStaircase(pos);
                                 break;
                              case TUNNELS_AND_STAIRCASES:
                                 this.checkTunnel(pos);
                                 if (this.diagonals.get()) {
                                    this.checkDiagonalTunnel(pos);
                                 }

                                 this.checkStaircase(pos);
                                 break;
                              case HOLES:
                                 this.checkHole(pos, this.holes);
                                 this.check3x1Hole(pos, this.holes3x1);
                                 break;
                              case TUNNELS:
                                 this.checkTunnel(pos);
                                 if (this.diagonals.get()) {
                                    this.checkDiagonalTunnel(pos);
                                 }
                                 break;
                              case STAIRCASES:
                                 this.checkStaircase(pos);
                                 break;
                              case HOLES_3X1_AND_TUNNELS:
                                 this.checkHole(pos, this.holes);
                                 this.check3x1Hole(pos, this.holes3x1);
                                 this.checkTunnel(pos);
                                 if (this.diagonals.get()) {
                                    this.checkDiagonalTunnel(pos);
                                 }
                           }
                        }
                     }
                  }
               }
            }
         }

         Y += 16;
      }
   }

   private void checkHole(BlockPos pos, Set<AABB> holes) {
      if (this.isValidHoleSection(pos)) {
         MutableBlockPos currentPos = pos.mutable();

         while (this.isValidHoleSection(currentPos)) {
            currentPos.move(Direction.UP);
         }

         if (currentPos.getY() - pos.getY() >= this.minHoleDepth.get()) {
            AABB holeBox = new AABB(
               (double)pos.getX(), (double)pos.getY(), (double)pos.getZ(), (double)(pos.getX() + 1), (double)currentPos.getY(), (double)(pos.getZ() + 1)
            );
            if (!holes.contains(holeBox) && holes.stream().noneMatch(existingHole -> existingHole.intersects(holeBox))) {
               holes.add(holeBox);
            }
         }
      }
   }

   private void check3x1Hole(BlockPos pos, Set<AABB> holes3x1) {
      if (this.isValid3x1HoleSectionX(pos)) {
         MutableBlockPos currentPos = pos.mutable();

         while (this.isValid3x1HoleSectionX(currentPos)) {
            currentPos.move(Direction.UP);
         }

         if (currentPos.getY() - pos.getY() >= this.minHoleDepth.get()) {
            AABB holeBox = new AABB(
               (double)pos.getX(), (double)pos.getY(), (double)pos.getZ(), (double)(pos.getX() + 3), (double)currentPos.getY(), (double)(pos.getZ() + 1)
            );
            if (!holes3x1.contains(holeBox) && holes3x1.stream().noneMatch(existingHole -> existingHole.intersects(holeBox))) {
               holes3x1.add(holeBox);
            }
         }
      }

      if (this.isValid3x1HoleSectionZ(pos)) {
         MutableBlockPos currentPos = pos.mutable();

         while (this.isValid3x1HoleSectionZ(currentPos)) {
            currentPos.move(Direction.UP);
         }

         if (currentPos.getY() - pos.getY() >= this.minHoleDepth.get()) {
            AABB holeBox = new AABB(
               (double)pos.getX(), (double)pos.getY(), (double)pos.getZ(), (double)(pos.getX() + 1), (double)currentPos.getY(), (double)(pos.getZ() + 3)
            );
            if (!holes3x1.contains(holeBox) && holes3x1.stream().noneMatch(existingHole -> existingHole.intersects(holeBox))) {
               holes3x1.add(holeBox);
            }
         }
      }
   }

   private boolean isValidHoleSection(BlockPos pos) {
      return this.isPassableBlock(pos)
         && !this.isPassableBlock(pos.north())
         && !this.isPassableBlock(pos.south())
         && !this.isPassableBlock(pos.east())
         && !this.isPassableBlock(pos.west());
   }

   private boolean isValid3x1HoleSectionX(BlockPos pos) {
      return this.isPassableBlock(pos)
         && this.isPassableBlock(pos.east())
         && this.isPassableBlock(pos.east(2))
         && !this.isPassableBlock(pos.north())
         && !this.isPassableBlock(pos.south())
         && !this.isPassableBlock(pos.east(3))
         && !this.isPassableBlock(pos.west())
         && !this.isPassableBlock(pos.east().north())
         && !this.isPassableBlock(pos.east().south())
         && !this.isPassableBlock(pos.east(2).north())
         && !this.isPassableBlock(pos.east(2).south());
   }

   private boolean isValid3x1HoleSectionZ(BlockPos pos) {
      return this.isPassableBlock(pos)
         && this.isPassableBlock(pos.south())
         && this.isPassableBlock(pos.south(2))
         && !this.isPassableBlock(pos.east())
         && !this.isPassableBlock(pos.west())
         && !this.isPassableBlock(pos.south(3))
         && !this.isPassableBlock(pos.north())
         && !this.isPassableBlock(pos.south().east())
         && !this.isPassableBlock(pos.south().west())
         && !this.isPassableBlock(pos.south(2).east())
         && !this.isPassableBlock(pos.south(2).west());
   }

   private void checkTunnel(BlockPos pos) {
      for (Direction dir : DIRECTIONS) {
         MutableBlockPos currentPos = pos.mutable();
         int stepCount = 0;
         BlockPos startPos = null;
         BlockPos endPos = null;
         int maxHeight = 0;
         if (startPos == null && this.isTunnelSection(currentPos, dir)) {
            startPos = currentPos.immutable();
         }

         while (this.isTunnelSection(currentPos, dir)) {
            maxHeight = Math.max(maxHeight, this.getTunnelHeight(currentPos));
            endPos = currentPos.immutable();
            currentPos.move(dir);
            stepCount++;
         }

         if (stepCount >= this.minTunnelLength.get() && maxHeight >= this.minTunnelHeight.get() && maxHeight <= this.maxTunnelHeight.get()) {
            AABB tunnelBox = new AABB(
               (double)Math.min(startPos.getX(), endPos.getX()),
               (double)startPos.getY(),
               (double)Math.min(startPos.getZ(), endPos.getZ()),
               (double)(Math.max(startPos.getX(), endPos.getX()) + 1),
               (double)(startPos.getY() + maxHeight),
               (double)(Math.max(startPos.getZ(), endPos.getZ()) + 1)
            );
            if (!this.tunnels.contains(tunnelBox) && this.tunnels.stream().noneMatch(existingTunnel -> existingTunnel.intersects(tunnelBox))) {
               this.tunnels.add(tunnelBox);
            }
         }
      }
   }

   private boolean isTunnelSection(BlockPos pos, Direction dir) {
      int height = this.getTunnelHeight(pos);
      if (height >= this.minTunnelHeight.get() && height <= this.maxTunnelHeight.get()) {
         if (!this.isPassableBlock(pos.below()) && !this.isPassableBlock(pos.above(height))) {
            Direction[] perpDirs = dir.getAxis() == Axis.X
               ? new Direction[]{Direction.NORTH, Direction.SOUTH}
               : new Direction[]{Direction.EAST, Direction.WEST};

            for (Direction perpDir : perpDirs) {
               for (int i = 0; i < height; i++) {
                  if (this.isPassableBlock(pos.above(i).relative(perpDir))) {
                     return false;
                  }
               }
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private void checkDiagonalTunnel(BlockPos pos) {
      for (Direction dir : DIRECTIONS) {
         for (int i = this.minDiagonalWidth.get() - 1; i < this.maxDiagonalWidth.get(); i++) {
            MutableBlockPos currentPos = pos.mutable();
            int stepCount = 0;
            List<AABB> potentialBoxes = new ArrayList<>();
            Direction checkingDir = dir;

            for (boolean turnRight = true; this.isDiagonalTunnelSection(currentPos, checkingDir); stepCount++) {
               int height = this.getTunnelHeight(currentPos);
               AABB tunnelBox = new AABB(
                  (double)currentPos.getX(),
                  (double)currentPos.getY(),
                  (double)currentPos.getZ(),
                  (double)(currentPos.getX() + 1),
                  (double)(currentPos.getY() + height),
                  (double)(currentPos.getZ() + 1)
               );
               if (!potentialBoxes.contains(tunnelBox) && !potentialBoxes.stream().anyMatch(existingDiagonal -> existingDiagonal.intersects(tunnelBox))) {
                  potentialBoxes.add(tunnelBox);
               }

               if (turnRight) {
                  checkingDir = checkingDir.getClockWise();
                  currentPos.move(checkingDir.getClockWise(), i);
                  turnRight = false;
               } else {
                  checkingDir = checkingDir.getCounterClockWise();
                  currentPos.move(checkingDir.getCounterClockWise(), i);
                  turnRight = true;
               }
            }

            if (stepCount / this.minDiagonalWidth.get() >= this.minDiagonalLength.get()) {
               potentialBoxes.forEach(potentialBox -> {
                  if (!this.tunnels.contains(potentialBox) && this.tunnels.stream().noneMatch(existingDiagonal -> existingDiagonal.intersects(potentialBox))) {
                     this.tunnels.add(potentialBox);
                  }
               });
            }
         }
      }
   }

   private boolean isDiagonalTunnelSection(BlockPos pos, Direction dir) {
      int height = this.getTunnelHeight(pos);
      if (height >= this.minTunnelHeight.get() && height <= this.maxTunnelHeight.get()) {
         if (!this.isPassableBlock(pos.below()) && !this.isPassableBlock(pos.above(height))) {
            boolean wasPassableBlockFound = false;

            for (int i = 0; i < height; i++) {
               if (this.isPassableBlock(pos.above(i).relative(dir))) {
                  wasPassableBlockFound = true;
               }
            }

            return !wasPassableBlockFound;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private int getTunnelHeight(BlockPos pos) {
      int height = 0;

      while (this.isPassableBlock(pos.above(height)) && height < this.maxTunnelHeight.get()) {
         height++;
      }

      return height;
   }

   private void checkStaircase(BlockPos pos) {
      for (Direction dir : DIRECTIONS) {
         MutableBlockPos currentPos = pos.mutable();
         int stepCount = 0;

         List<AABB> potentialStaircaseBoxes;
         for (potentialStaircaseBoxes = new ArrayList<>(); this.isStaircaseSection(currentPos, dir); stepCount++) {
            int height = this.getStaircaseHeight(currentPos);
            AABB stairsBox = new AABB(
               (double)currentPos.getX(),
               (double)currentPos.getY(),
               (double)currentPos.getZ(),
               (double)(currentPos.getX() + 1),
               (double)(currentPos.getY() + height),
               (double)(currentPos.getZ() + 1)
            );
            if (!potentialStaircaseBoxes.contains(stairsBox)
               && !potentialStaircaseBoxes.stream().anyMatch(existingStaircase -> existingStaircase.intersects(stairsBox))) {
               potentialStaircaseBoxes.add(stairsBox);
            }

            currentPos.move(dir);
            currentPos.move(Direction.UP);
         }

         for (AABB stairsBox : potentialStaircaseBoxes) {
            if (stepCount >= this.minStaircaseLength.get()
               && !this.staircases.contains(stairsBox)
               && !this.staircases.stream().anyMatch(existingStaircase -> existingStaircase.intersects(stairsBox))) {
               this.staircases.add(stairsBox);
            }
         }
      }
   }

   private int getStaircaseHeight(BlockPos pos) {
      int height = 0;

      while (this.isPassableBlock(pos.above(height)) && height < this.maxStaircaseHeight.get()) {
         height++;
      }

      return height;
   }

   private boolean isStaircaseSection(BlockPos pos, Direction dir) {
      int height = this.getStaircaseHeight(pos);
      if (height >= this.minStaircaseHeight.get() && height <= this.maxStaircaseHeight.get()) {
         if (!this.isPassableBlock(pos.below()) && !this.isPassableBlock(pos.above(height))) {
            Direction[] perpDirs = dir.getAxis() == Axis.X
               ? new Direction[]{Direction.NORTH, Direction.SOUTH}
               : new Direction[]{Direction.EAST, Direction.WEST};

            for (Direction perpDir : perpDirs) {
               for (int i = 0; i < height; i++) {
                  if (this.isPassableBlock(pos.above(i).relative(perpDir))) {
                     return false;
                  }
               }
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean isPassableBlock(BlockPos pos) {
      BlockState state = this.mc.level.getBlockState(pos);
      if (this.airBlocks.get()) {
         return state.isAir();
      } else {
         VoxelShape shape = state.getCollisionShape(this.mc.level, pos);
         return shape.isEmpty() || !Shapes.block().equals(shape);
      }
   }

   public static enum DetectionMode {
      ALL,
      HOLES_AND_TUNNELS,
      HOLES_AND_STAIRCASES,
      TUNNELS_AND_STAIRCASES,
      HOLES,
      TUNNELS,
      STAIRCASES,
      HOLES_3X1_AND_TUNNELS;
   }

   private class TChunk {
      private final int x;
      private final int z;
      public boolean marked;

      public TChunk(int x, int z) {
         Objects.requireNonNull(HoleTunnelStairsESP.this);
         super();
         this.x = x;
         this.z = z;
         this.marked = true;
      }

      public long getKey() {
         return ChunkPos.pack(this.x, this.z);
      }
   }
}
