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
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

public class PistonESP extends Module {
   private final SettingGroup sgGeneral = this.settings.createGroup("General");
   private final Setting<SettingColor> pistonColor = this.sgGeneral
      .add(new ColorSetting.Builder().name("piston-color").description("Regular piston box color").defaultValue(new SettingColor(255, 100, 100, 100)).build());
   private final Setting<SettingColor> stickyPistonColor = this.sgGeneral
      .add(
         new ColorSetting.Builder()
            .name("sticky-piston-color")
            .description("Sticky piston box color")
            .defaultValue(new SettingColor(100, 255, 100, 100))
            .build()
      );
   private final Setting<ShapeMode> pistonShapeMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("shape-mode")).description("Piston box render mode"))
               .defaultValue(ShapeMode.Both))
            .build()
      );
   private final Setting<Boolean> tracers = this.sgGeneral
      .add(new BoolSetting.Builder().name("tracers").description("Draw tracers to pistons").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<SettingColor> tracerColor = this.sgGeneral
      .add(
         new ColorSetting.Builder()
            .name("tracer-color")
            .description("Piston tracer color")
            .defaultValue(new SettingColor(255, 255, 255, 200))
            .visible(this.tracers::get)
            .build()
      );
   private final Setting<Boolean> pistonChat = this.sgGeneral
      .add(new BoolSetting.Builder().name("chat-feedback").description("Announce pistons in chat").defaultValue(Boolean.valueOf(true)).build());
   private final SettingGroup sgFiltering = this.settings.createGroup("Piston Types");
   private final Setting<Boolean> includeRegularPistons = this.sgFiltering
      .add(new BoolSetting.Builder().name("regular-pistons").description("Include regular pistons").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> includeStickyPistons = this.sgFiltering
      .add(new BoolSetting.Builder().name("sticky-pistons").description("Include sticky pistons").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> includeExtendedPistons = this.sgFiltering
      .add(new BoolSetting.Builder().name("extended-pistons").description("Include extended piston heads").defaultValue(Boolean.valueOf(false)).build());
   private final SettingGroup sgRange = this.settings.createGroup("Range");
   private final Setting<Integer> minY = this.sgRange
      .add(
         new IntSetting.Builder()
            .name("min-y")
            .description("Minimum Y level to scan for pistons")
            .defaultValue(Integer.valueOf(-64))
            .min(-64)
            .max(128)
            .sliderRange(-64, 128)
            .build()
      );
   private final Setting<Integer> maxY = this.sgRange
      .add(
         new IntSetting.Builder()
            .name("max-y")
            .description("Maximum Y level to scan for pistons")
            .defaultValue(Integer.valueOf(320))
            .min(-64)
            .max(320)
            .sliderRange(-64, 320)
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
   private final Setting<Boolean> limitChatSpam = this.sgThreading
      .add(
         new BoolSetting.Builder()
            .name("limit-chat-spam")
            .description("Reduce chat spam when using threading")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.useThreading::get)
            .build()
      );
   private final Set<BlockPos> regularPistonPositions = ConcurrentHashMap.newKeySet();
   private final Set<BlockPos> stickyPistonPositions = ConcurrentHashMap.newKeySet();
   private final Set<BlockPos> pistonHeadPositions = ConcurrentHashMap.newKeySet();
   private ExecutorService threadPool;

   public PistonESP() {
      super(GlazedAddon.esp, "piston-esp", "ESP for pistons and sticky pistons with threading and tracer support.");
   }

   @Override
   public void onActivate() {
      if (this.mc.level != null) {
         if (this.useThreading.get()) {
            this.threadPool = Executors.newFixedThreadPool(this.threadPoolSize.get());
         }

         this.regularPistonPositions.clear();
         this.stickyPistonPositions.clear();
         this.pistonHeadPositions.clear();
         if (this.useThreading.get()) {
            for (ChunkAccess chunk : Utils.chunks()) {
               if (chunk instanceof LevelChunk worldChunk) {
                  this.threadPool.submit(() -> this.scanChunkForPistons(worldChunk));
               }
            }
         } else {
            for (ChunkAccess chunkx : Utils.chunks()) {
               if (chunkx instanceof LevelChunk worldChunk) {
                  this.scanChunkForPistons(worldChunk);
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

      this.regularPistonPositions.clear();
      this.stickyPistonPositions.clear();
      this.pistonHeadPositions.clear();
   }

   @EventHandler
   private void onChunkLoad(ChunkDataEvent event) {
      if (this.useThreading.get() && this.threadPool != null && !this.threadPool.isShutdown()) {
         this.threadPool.submit(() -> this.scanChunkForPistons(event.chunk()));
      } else {
         this.scanChunkForPistons(event.chunk());
      }
   }

   @EventHandler
   private void onBlockUpdate(BlockUpdateEvent event) {
      BlockPos pos = event.pos;
      BlockState state = event.newState;
      Runnable updateTask = () -> {
         PistonESP.PistonType pistonType = this.getPistonType(state, pos.getY());
         this.regularPistonPositions.remove(pos);
         this.stickyPistonPositions.remove(pos);
         this.pistonHeadPositions.remove(pos);
         if (pistonType != PistonESP.PistonType.NONE) {
            boolean wasAdded = false;
            String blockType = "";
            switch (pistonType) {
               case REGULAR_PISTON:
                  wasAdded = this.regularPistonPositions.add(pos);
                  blockType = "Regular Piston";
                  break;
               case STICKY_PISTON:
                  wasAdded = this.stickyPistonPositions.add(pos);
                  blockType = "Sticky Piston";
                  break;
               case PISTON_HEAD:
                  wasAdded = this.pistonHeadPositions.add(pos);
                  blockType = "Piston Head";
            }

            if (wasAdded && this.pistonChat.get() && (!this.useThreading.get() || !this.limitChatSpam.get())) {
               this.info("§c[§6Piston ESP§c] §6" + blockType + " at " + pos.toShortString(), new Object[0]);
            }
         }
      };
      if (this.useThreading.get() && this.threadPool != null && !this.threadPool.isShutdown()) {
         this.threadPool.submit(updateTask);
      } else {
         updateTask.run();
      }
   }

   private void scanChunkForPistons(LevelChunk chunk) {
      ChunkPos cpos = chunk.getPos();
      int xStart = cpos.getMinBlockX();
      int zStart = cpos.getMinBlockZ();
      int yMin = Math.max(chunk.getMinY(), this.minY.get());
      int yMax = Math.min(chunk.getMinY() + chunk.getHeight(), this.maxY.get());
      Set<BlockPos> chunkRegularPistons = new HashSet<>();
      Set<BlockPos> chunkStickyPistons = new HashSet<>();
      Set<BlockPos> chunkPistonHeads = new HashSet<>();
      int foundCount = 0;

      for (int x = xStart; x < xStart + 16; x++) {
         for (int z = zStart; z < zStart + 16; z++) {
            for (int y = yMin; y < yMax; y++) {
               BlockPos pos = new BlockPos(x, y, z);
               BlockState state = chunk.getBlockState(pos);
               PistonESP.PistonType pistonType = this.getPistonType(state, y);
               if (pistonType != PistonESP.PistonType.NONE) {
                  switch (pistonType) {
                     case REGULAR_PISTON:
                        chunkRegularPistons.add(pos);
                        break;
                     case STICKY_PISTON:
                        chunkStickyPistons.add(pos);
                        break;
                     case PISTON_HEAD:
                        chunkPistonHeads.add(pos);
                  }

                  foundCount++;
               }
            }
         }
      }

      this.regularPistonPositions.removeIf(posx -> {
         ChunkPos blockChunk = new ChunkPos(posx.getX() >> 4, posx.getZ() >> 4);
         return blockChunk.equals(cpos) && !chunkRegularPistons.contains(posx);
      });
      this.stickyPistonPositions.removeIf(posx -> {
         ChunkPos blockChunk = new ChunkPos(posx.getX() >> 4, posx.getZ() >> 4);
         return blockChunk.equals(cpos) && !chunkStickyPistons.contains(posx);
      });
      this.pistonHeadPositions.removeIf(posx -> {
         ChunkPos blockChunk = new ChunkPos(posx.getX() >> 4, posx.getZ() >> 4);
         return blockChunk.equals(cpos) && !chunkPistonHeads.contains(posx);
      });
      int newBlocks = 0;

      for (BlockPos pos : chunkRegularPistons) {
         if (this.regularPistonPositions.add(pos)) {
            newBlocks++;
         }
      }

      for (BlockPos posx : chunkStickyPistons) {
         if (this.stickyPistonPositions.add(posx)) {
            newBlocks++;
         }
      }

      for (BlockPos posxx : chunkPistonHeads) {
         if (this.pistonHeadPositions.add(posxx)) {
            newBlocks++;
         }
      }

      if (this.pistonChat.get() && foundCount > 0) {
         if (this.useThreading.get() && this.limitChatSpam.get()) {
            if (newBlocks > 0) {
               this.info("§c[§6Piston ESP§c] §6Chunk " + cpos.x() + "," + cpos.z() + "§c: §6" + newBlocks + " new pistons found", new Object[0]);
            }
         } else {
            for (BlockPos posxxx : chunkRegularPistons) {
               if (!this.regularPistonPositions.contains(posxxx)) {
                  this.info("§c[§6Piston ESP§c] §6Regular Piston at " + posxxx.toShortString(), new Object[0]);
               }
            }

            for (BlockPos posxxxx : chunkStickyPistons) {
               if (!this.stickyPistonPositions.contains(posxxxx)) {
                  this.info("§c[§6Piston ESP§c] §6Sticky Piston at " + posxxxx.toShortString(), new Object[0]);
               }
            }

            for (BlockPos posxxxxx : chunkPistonHeads) {
               if (!this.pistonHeadPositions.contains(posxxxxx)) {
                  this.info("§c[§6Piston ESP§c] §6Piston Head at " + posxxxxx.toShortString(), new Object[0]);
               }
            }
         }
      }
   }

   private PistonESP.PistonType getPistonType(BlockState state, int y) {
      if (y < this.minY.get() || y > this.maxY.get()) {
         return PistonESP.PistonType.NONE;
      } else if (this.includeRegularPistons.get() && state.is(Blocks.PISTON)) {
         return PistonESP.PistonType.REGULAR_PISTON;
      } else if (this.includeStickyPistons.get() && state.is(Blocks.STICKY_PISTON)) {
         return PistonESP.PistonType.STICKY_PISTON;
      } else {
         return this.includeExtendedPistons.get() && state.is(Blocks.PISTON_HEAD) ? PistonESP.PistonType.PISTON_HEAD : PistonESP.PistonType.NONE;
      }
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.mc.player != null) {
         Vec3 playerPos = this.mc.player.getPosition(event.tickDelta);
         Color regularPistonSide = new Color(this.pistonColor.get());
         Color regularPistonOutline = new Color(this.pistonColor.get());
         Color stickyPistonSide = new Color(this.stickyPistonColor.get());
         Color stickyPistonOutline = new Color(this.stickyPistonColor.get());
         Color tracerColorValue = new Color(this.tracerColor.get());
         int renderDistance = this.mc.options.renderDistance().get() * 16;

         for (BlockPos pos : this.regularPistonPositions) {
            if (this.isWithinRenderDistance(playerPos, pos, renderDistance)) {
               event.renderer.box(pos, regularPistonSide, regularPistonOutline, this.pistonShapeMode.get(), 0);
               if (this.tracers.get()) {
                  this.renderTracer(event, playerPos, pos, tracerColorValue);
               }
            }
         }

         for (BlockPos posx : this.stickyPistonPositions) {
            if (this.isWithinRenderDistance(playerPos, posx, renderDistance)) {
               event.renderer.box(posx, stickyPistonSide, stickyPistonOutline, this.pistonShapeMode.get(), 0);
               if (this.tracers.get()) {
                  this.renderTracer(event, playerPos, posx, tracerColorValue);
               }
            }
         }

         Color pistonHeadSide = new Color(
            (this.pistonColor.get().r + this.stickyPistonColor.get().r) / 2,
            (this.pistonColor.get().g + this.stickyPistonColor.get().g) / 2,
            (this.pistonColor.get().b + this.stickyPistonColor.get().b) / 2,
            this.pistonColor.get().a
         );
         Color pistonHeadOutline = new Color(pistonHeadSide);

         for (BlockPos posxx : this.pistonHeadPositions) {
            if (this.isWithinRenderDistance(playerPos, posxx, renderDistance)) {
               event.renderer.box(posxx, pistonHeadSide, pistonHeadOutline, this.pistonShapeMode.get(), 0);
               if (this.tracers.get()) {
                  this.renderTracer(event, playerPos, posxx, tracerColorValue);
               }
            }
         }
      }
   }

   private boolean isWithinRenderDistance(Vec3 playerPos, BlockPos blockPos, int renderDistance) {
      double dx = playerPos.x - (double)blockPos.getX() - 0.5;
      double dz = playerPos.z - (double)blockPos.getZ() - 0.5;
      double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
      return horizontalDistance <= (double)renderDistance;
   }

   private void renderTracer(Render3DEvent event, Vec3 playerPos, BlockPos pos, Color tracerColorValue) {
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

      event.renderer.line(startPos.x, startPos.y, startPos.z, blockCenter.x, blockCenter.y, blockCenter.z, tracerColorValue);
   }

   private static enum PistonType {
      NONE,
      REGULAR_PISTON,
      STICKY_PISTON,
      PISTON_HEAD;
   }
}
