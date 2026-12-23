package com.nnpg.glazed.modules.esp;

import com.nnpg.glazed.GlazedAddon;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.BlockUpdateEvent;
import meteordevelopment.meteorclient.events.world.ChunkDataEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

public class DripstoneESP extends Module {
   private final SettingGroup sgStalactite = this.settings.createGroup("Stalactite ESP");
   private final Setting<SettingColor> stalactiteColor = this.sgStalactite
      .add(new ColorSetting.Builder().name("esp-color").description("Stalactite ESP box color").defaultValue(new SettingColor(100, 255, 200, 100)).build());
   private final Setting<ShapeMode> stalactiteShapeMode = this.sgStalactite
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("shape-mode"))
                  .description("Stalactite box render mode"))
               .defaultValue(ShapeMode.Both))
            .build()
      );
   private final Setting<Boolean> stalactiteTracers = this.sgStalactite
      .add(new BoolSetting.Builder().name("tracers").description("Draw tracers to stalactites").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<SettingColor> stalactiteTracerColor = this.sgStalactite
      .add(
         new ColorSetting.Builder()
            .name("tracer-color")
            .description("Stalactite tracer color")
            .defaultValue(new SettingColor(100, 255, 200, 200))
            .visible(this.stalactiteTracers::get)
            .build()
      );
   private final Setting<Boolean> stalactiteChat = this.sgStalactite
      .add(
         new BoolSetting.Builder().name("chat-feedback").description("Announce long dripstone stalactites in chat").defaultValue(Boolean.valueOf(true)).build()
      );
   private final Setting<Integer> stalactiteMinLength = this.sgStalactite
      .add(
         new IntSetting.Builder()
            .name("min-length")
            .description("Minimum length for stalactite to show ESP")
            .defaultValue(Integer.valueOf(4))
            .min(4)
            .max(16)
            .sliderRange(4, 16)
            .build()
      );
   private final SettingGroup sgStalagmite = this.settings.createGroup("Stalagmite ESP");
   private final Setting<SettingColor> stalagmiteColor = this.sgStalagmite
      .add(new ColorSetting.Builder().name("esp-color").description("Stalagmite ESP box color").defaultValue(new SettingColor(255, 150, 100, 100)).build());
   private final Setting<ShapeMode> stalagmiteShapeMode = this.sgStalagmite
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("shape-mode"))
                  .description("Stalagmite box render mode"))
               .defaultValue(ShapeMode.Both))
            .build()
      );
   private final Setting<Boolean> stalagmiteTracers = this.sgStalagmite
      .add(new BoolSetting.Builder().name("tracers").description("Draw tracers to stalagmites").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<SettingColor> stalagmiteTracerColor = this.sgStalagmite
      .add(
         new ColorSetting.Builder()
            .name("tracer-color")
            .description("Stalagmite tracer color")
            .defaultValue(new SettingColor(255, 150, 100, 200))
            .visible(this.stalagmiteTracers::get)
            .build()
      );
   private final Setting<Boolean> stalagmiteChat = this.sgStalagmite
      .add(
         new BoolSetting.Builder().name("chat-feedback").description("Announce long dripstone stalagmites in chat").defaultValue(Boolean.valueOf(true)).build()
      );
   private final Setting<Integer> stalagmiteMinLength = this.sgStalagmite
      .add(
         new IntSetting.Builder()
            .name("min-length")
            .description("Minimum length for stalagmite to show ESP")
            .defaultValue(Integer.valueOf(8))
            .min(4)
            .max(16)
            .sliderRange(4, 16)
            .build()
      );
   private final SettingGroup sgThreading = this.settings.createGroup("Threading");
   private final Setting<Boolean> useThreading = this.sgThreading
      .add(
         new BoolSetting.Builder()
            .name("enable-threading")
            .description("Use multi-threading for chunk scanning (better performance)")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> threadPoolSize = this.sgThreading
      .add(
         new IntSetting.Builder()
            .name("thread-pool-size")
            .description("Number of threads to use for scanning")
            .defaultValue(Integer.valueOf(2))
            .min(1)
            .max(8)
            .sliderRange(1, 8)
            .visible(this.useThreading::get)
            .build()
      );
   private final Set<BlockPos> longStalactiteBottoms = ConcurrentHashMap.newKeySet();
   private final Set<BlockPos> longStalagmiteTops = ConcurrentHashMap.newKeySet();
   private ExecutorService threadPool;

   public DripstoneESP() {
      super(GlazedAddon.esp, "dripstone-esp", "ESP for long dripstone stalactites and stalagmites with threading support.");
   }

   @Override
   public void onActivate() {
      if (this.mc.level != null) {
         if (this.useThreading.get()) {
            this.threadPool = Executors.newFixedThreadPool(this.threadPoolSize.get());
         }

         this.longStalactiteBottoms.clear();
         this.longStalagmiteTops.clear();
         if (this.useThreading.get()) {
            for (ChunkAccess chunk : Utils.chunks()) {
               if (chunk instanceof LevelChunk worldChunk) {
                  this.threadPool.submit(() -> this.scanChunk(worldChunk));
               }
            }
         } else {
            for (ChunkAccess chunkx : Utils.chunks()) {
               if (chunkx instanceof LevelChunk worldChunk) {
                  this.scanChunk(worldChunk);
               }
            }
         }
      }
   }

   @Override
   public void onDeactivate() {
      if (this.threadPool != null && !this.threadPool.isShutdown()) {
         this.threadPool.shutdown();
         this.threadPool = null;
      }

      this.longStalactiteBottoms.clear();
      this.longStalagmiteTops.clear();
   }

   @EventHandler
   private void onChunkLoad(ChunkDataEvent event) {
      if (this.useThreading.get() && this.threadPool != null && !this.threadPool.isShutdown()) {
         this.threadPool.submit(() -> this.scanChunk(event.chunk()));
      } else {
         this.scanChunk(event.chunk());
      }
   }

   @EventHandler
   private void onBlockUpdate(BlockUpdateEvent event) {
      BlockPos pos = event.pos;
      BlockState state = event.newState;
      Runnable scanTask = () -> {
         if (state.is(Blocks.POINTED_DRIPSTONE)) {
            for (int dx = -2; dx <= 2; dx++) {
               for (int dz = -2; dz <= 2; dz++) {
                  for (int dy = -16; dy <= 16; dy++) {
                     BlockPos scanPos = pos.offset(dx, dy, dz);
                     BlockState scanState = this.mc.level.getBlockState(scanPos);
                     if (this.isDripstoneTipDown(scanState)) {
                        DripstoneESP.StalactiteInfo stalactiteInfo = this.getStalactiteInfo(scanPos);
                        if (stalactiteInfo != null && stalactiteInfo.length >= this.stalactiteMinLength.get()) {
                           if (this.longStalactiteBottoms.add(stalactiteInfo.bottomPos) && this.stalactiteChat.get()) {
                              this.info(
                                 "§5[§dDripstone Esp§5] §3Dripstone Esp§5: §3Long stalactite at "
                                    + scanPos.toShortString()
                                    + " (length "
                                    + stalactiteInfo.length
                                    + ")",
                                 new Object[0]
                              );
                           }
                        } else if (stalactiteInfo != null) {
                           this.longStalactiteBottoms.remove(stalactiteInfo.bottomPos);
                        }
                     }

                     if (this.isDripstoneTipUp(scanState)) {
                        DripstoneESP.StalagmiteInfo stalagmiteInfo = this.getStalagmiteInfo(scanPos);
                        if (stalagmiteInfo != null && stalagmiteInfo.length >= this.stalagmiteMinLength.get()) {
                           if (this.longStalagmiteTops.add(stalagmiteInfo.topPos) && this.stalagmiteChat.get()) {
                              this.info(
                                 "§5[§dDripstoneUp§5] §6DripstoneUp§5: §6Long stalagmite at "
                                    + scanPos.toShortString()
                                    + " (length "
                                    + stalagmiteInfo.length
                                    + ")",
                                 new Object[0]
                              );
                           }
                        } else if (stalagmiteInfo != null) {
                           this.longStalagmiteTops.remove(stalagmiteInfo.topPos);
                        }
                     }
                  }
               }
            }
         } else {
            this.longStalagmiteTops.removeIf(topPos -> {
               BlockState topState = this.mc.level.getBlockState(topPos);
               return !topState.is(Blocks.POINTED_DRIPSTONE) || !this.isDripstoneTipUp(topState);
            });
         }
      };
      if (this.useThreading.get() && this.threadPool != null && !this.threadPool.isShutdown()) {
         this.threadPool.submit(scanTask);
      } else {
         scanTask.run();
      }
   }

   private void scanChunk(LevelChunk chunk) {
      this.scanChunkForStalactites(chunk);
      this.scanChunkForStalagmites(chunk);
   }

   private void scanChunkForStalactites(LevelChunk chunk) {
      ChunkPos cpos = chunk.getPos();
      int xStart = cpos.getMinBlockX();
      int zStart = cpos.getMinBlockZ();
      int yMin = chunk.getMinY();
      int yMax = yMin + chunk.getHeight();
      Set<BlockPos> chunkBottoms = new HashSet<>();

      for (int x = xStart; x < xStart + 16; x++) {
         for (int z = zStart; z < zStart + 16; z++) {
            for (int y = yMin; y < yMax; y++) {
               BlockPos pos = new BlockPos(x, y, z);
               BlockState state = chunk.getBlockState(pos);
               if (this.isDripstoneTipDown(state)) {
                  DripstoneESP.StalactiteInfo info = this.getStalactiteInfo(pos);
                  if (info != null && info.length >= this.stalactiteMinLength.get()) {
                     chunkBottoms.add(info.bottomPos);
                     if (!this.longStalactiteBottoms.contains(info.bottomPos) && this.stalactiteChat.get()) {
                        this.info(
                           "§5[§dDripstone§5] §3Dripstone§5: §3Long stalactite at " + pos.toShortString() + " (length " + info.length + ")", new Object[0]
                        );
                     }
                  }
               }
            }
         }
      }

      this.longStalactiteBottoms.removeIf(posx -> {
         ChunkPos tipChunk = new ChunkPos(posx.getX() >> 4, posx.getZ() >> 4);
         return tipChunk.equals(cpos) && !chunkBottoms.contains(posx);
      });
      this.longStalactiteBottoms.addAll(chunkBottoms);
   }

   private void scanChunkForStalagmites(LevelChunk chunk) {
      ChunkPos cpos = chunk.getPos();
      int xStart = cpos.getMinBlockX();
      int zStart = cpos.getMinBlockZ();
      int yMin = chunk.getMinY();
      int yMax = yMin + chunk.getHeight();
      Set<BlockPos> chunkTops = new HashSet<>();

      for (int x = xStart; x < xStart + 16; x++) {
         for (int z = zStart; z < zStart + 16; z++) {
            for (int y = yMin; y < yMax; y++) {
               BlockPos pos = new BlockPos(x, y, z);
               BlockState state = chunk.getBlockState(pos);
               if (this.isDripstoneTipUp(state)) {
                  int length = this.getStalagmiteLength(pos);
                  if (length >= this.stalagmiteMinLength.get()) {
                     chunkTops.add(pos);
                     if (!this.longStalagmiteTops.contains(pos) && this.stalagmiteChat.get()) {
                        this.info(
                           "§5[§dDripstoneUp§5] §6DripstoneUp§5: §6Long stalagmite at " + pos.toShortString() + " (length " + length + ")", new Object[0]
                        );
                     }
                  }
               }
            }
         }
      }

      this.longStalagmiteTops.removeIf(posx -> {
         ChunkPos tipChunk = new ChunkPos(posx.getX() >> 4, posx.getZ() >> 4);
         return tipChunk.equals(cpos) && !chunkTops.contains(posx);
      });
      this.longStalagmiteTops.addAll(chunkTops);
   }

   private boolean isDripstoneTipDown(BlockState state) {
      return state.is(Blocks.POINTED_DRIPSTONE)
         && state.hasProperty(PointedDripstoneBlock.TIP_DIRECTION)
         && state.getValue(PointedDripstoneBlock.TIP_DIRECTION) == Direction.DOWN;
   }

   private boolean isDripstoneTipUp(BlockState state) {
      return state.is(Blocks.POINTED_DRIPSTONE)
         && state.hasProperty(PointedDripstoneBlock.TIP_DIRECTION)
         && state.getValue(PointedDripstoneBlock.TIP_DIRECTION) == Direction.UP;
   }

   private DripstoneESP.StalactiteInfo getStalactiteInfo(BlockPos tipPos) {
      if (this.mc.level == null) {
         return null;
      } else {
         int length = 0;
         BlockPos currentPos = tipPos;

         BlockPos bottomPos;
         for (bottomPos = tipPos; currentPos.getY() >= this.mc.level.getMinY(); currentPos = currentPos.below()) {
            BlockState state = this.mc.level.getBlockState(currentPos);
            if (!state.is(Blocks.POINTED_DRIPSTONE) || !state.hasProperty(PointedDripstoneBlock.TIP_DIRECTION)) {
               break;
            }

            Direction tipDirection = state.getValue(PointedDripstoneBlock.TIP_DIRECTION);
            if (tipDirection != Direction.DOWN) {
               break;
            }

            length++;
            bottomPos = currentPos;
         }

         return length > 0 ? new DripstoneESP.StalactiteInfo(length, bottomPos) : null;
      }
   }

   private DripstoneESP.StalagmiteInfo getStalagmiteInfo(BlockPos tipPos) {
      if (this.mc.level == null) {
         return null;
      } else {
         int length = 0;
         BlockPos currentPos = tipPos;

         BlockPos topPos;
         for (topPos = tipPos; currentPos.getY() < 320; currentPos = currentPos.above()) {
            BlockState state = this.mc.level.getBlockState(currentPos);
            if (!state.is(Blocks.POINTED_DRIPSTONE) || !state.hasProperty(PointedDripstoneBlock.TIP_DIRECTION)) {
               break;
            }

            Direction tipDirection = state.getValue(PointedDripstoneBlock.TIP_DIRECTION);
            if (tipDirection != Direction.UP) {
               break;
            }

            length++;
            topPos = currentPos;
         }

         return length > 0 ? new DripstoneESP.StalagmiteInfo(length, topPos) : null;
      }
   }

   private int getStalagmiteLength(BlockPos tipPos) {
      DripstoneESP.StalagmiteInfo info = this.getStalagmiteInfo(tipPos);
      return info != null ? info.length : 0;
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.mc.player != null) {
         Vec3 playerPos = this.mc.player.getPosition(event.tickDelta);
         Color stalactiteSide = new Color(this.stalactiteColor.get());
         Color stalactiteOutline = new Color(this.stalactiteColor.get());
         Color stalactiteTracer = new Color(this.stalactiteTracerColor.get());

         for (BlockPos pos : this.longStalactiteBottoms) {
            event.renderer.box(pos, stalactiteSide, stalactiteOutline, this.stalactiteShapeMode.get(), 0);
            if (this.stalactiteTracers.get()) {
               Vec3 blockCenter = Vec3.atCenterOf(pos);
               Vec3 startPos;
               if (this.mc.options.getCameraType().isFirstPerson()) {
                  Vec3 lookDirection = this.mc.player.getLookAngle();
                  startPos = new Vec3(
                     playerPos.x + lookDirection.x * 0.5,
                     playerPos.y + (double)this.mc.player.getEyeHeight(this.mc.player.getPose()) + lookDirection.y * 0.5,
                     playerPos.z + lookDirection.z * 0.5
                  );
               } else {
                  startPos = new Vec3(playerPos.x, playerPos.y + (double)this.mc.player.getEyeHeight(this.mc.player.getPose()), playerPos.z);
               }

               event.renderer.line(startPos.x, startPos.y, startPos.z, blockCenter.x, blockCenter.y, blockCenter.z, stalactiteTracer);
            }
         }

         Color stalagmiteSide = new Color(this.stalagmiteColor.get());
         Color stalagmiteOutline = new Color(this.stalagmiteColor.get());
         Color stalagmiteTracer = new Color(this.stalagmiteTracerColor.get());

         for (BlockPos posx : this.longStalagmiteTops) {
            event.renderer.box(posx, stalagmiteSide, stalagmiteOutline, this.stalagmiteShapeMode.get(), 0);
            if (this.stalagmiteTracers.get()) {
               Vec3 blockCenter = Vec3.atCenterOf(posx);
               Vec3 startPos;
               if (this.mc.options.getCameraType().isFirstPerson()) {
                  Vec3 lookDirection = this.mc.player.getLookAngle();
                  startPos = new Vec3(
                     playerPos.x + lookDirection.x * 0.5,
                     playerPos.y + (double)this.mc.player.getEyeHeight(this.mc.player.getPose()) + lookDirection.y * 0.5,
                     playerPos.z + lookDirection.z * 0.5
                  );
               } else {
                  startPos = new Vec3(playerPos.x, playerPos.y + (double)this.mc.player.getEyeHeight(this.mc.player.getPose()), playerPos.z);
               }

               event.renderer.line(startPos.x, startPos.y, startPos.z, blockCenter.x, blockCenter.y, blockCenter.z, stalagmiteTracer);
            }
         }
      }
   }

   private static class StalactiteInfo {
      final int length;
      final BlockPos bottomPos;

      StalactiteInfo(int length, BlockPos bottomPos) {
         this.length = length;
         this.bottomPos = bottomPos;
      }
   }

   private static class StalagmiteInfo {
      final int length;
      final BlockPos topPos;

      StalagmiteInfo(int length, BlockPos topPos) {
         this.length = length;
         this.topPos = topPos;
      }
   }
}
