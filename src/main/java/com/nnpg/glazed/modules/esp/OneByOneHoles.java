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
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

public class OneByOneHoles extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgThreading = this.settings.createGroup("Threading");
   private final Setting<SettingColor> holeColor = this.sgGeneral
      .add(new ColorSetting.Builder().name("hole-color").description("Color for 1x1x1 holes").defaultValue(new SettingColor(255, 0, 0, 100)).build());
   private final Setting<ShapeMode> shapeMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("shape-mode"))
                  .description("Render mode for 1x1x1 holes"))
               .defaultValue(ShapeMode.Both))
            .build()
      );
   private final Setting<Boolean> tracers = this.sgGeneral
      .add(new BoolSetting.Builder().name("tracers").description("Draw tracers to 1x1x1 holes").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<SettingColor> tracerColor = this.sgGeneral
      .add(
         new ColorSetting.Builder()
            .name("tracer-color")
            .description("1x1x1 hole tracer color")
            .defaultValue(new SettingColor(255, 0, 0, 200))
            .visible(this.tracers::get)
            .build()
      );
   private final Setting<Boolean> chatNotifications = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("chat-notifications")
            .description("Send chat messages when 1x1x1 holes are found")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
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
   private final Set<BlockPos> oneByOneHoles = ConcurrentHashMap.newKeySet();
   private ExecutorService threadPool;

   public OneByOneHoles() {
      super(GlazedAddon.esp, "1x1x1-holes", "Highlights 1x1x1 air holes that are likely player-made.");
   }

   @Override
   public void onActivate() {
      if (this.mc.level != null) {
         if (this.useThreading.get()) {
            this.threadPool = Executors.newFixedThreadPool(this.threadPoolSize.get());
         }

         this.oneByOneHoles.clear();
         if (this.useThreading.get() && this.threadPool != null) {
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

      this.oneByOneHoles.clear();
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
      Runnable updateTask = () -> {
         if (this.isOneByOneHole(pos)) {
            boolean wasAdded = this.oneByOneHoles.add(pos);
            if (wasAdded && this.chatNotifications.get() && (!this.useThreading.get() || !this.limitChatSpam.get())) {
               this.mc.execute(() -> {
                  if (this.mc.player != null) {
                     this.mc.player.sendSystemMessage(Component.nullToEmpty("1x1x1 hole detected at: " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ()));
                  }
               });
            }
         } else {
            this.oneByOneHoles.remove(pos);
         }

         for (Direction direction : Direction.values()) {
            BlockPos neighborPos = pos.relative(direction);
            if (this.isOneByOneHole(neighborPos)) {
               this.oneByOneHoles.add(neighborPos);
            } else {
               this.oneByOneHoles.remove(neighborPos);
            }
         }
      };
      if (this.useThreading.get() && this.threadPool != null && !this.threadPool.isShutdown()) {
         this.threadPool.submit(updateTask);
      } else {
         updateTask.run();
      }
   }

   private void scanChunk(LevelChunk chunk) {
      ChunkPos cpos = chunk.getPos();
      int xStart = cpos.getMinBlockX();
      int zStart = cpos.getMinBlockZ();
      Set<BlockPos> chunkHoles = new HashSet<>();
      int foundCount = 0;

      for (int x = xStart; x < xStart + 16; x++) {
         for (int z = zStart; z < zStart + 16; z++) {
            for (int y = chunk.getMinY(); y < chunk.getMinY() + chunk.getHeight(); y++) {
               BlockPos pos = new BlockPos(x, y, z);
               if (this.isOneByOneHole(pos)) {
                  chunkHoles.add(pos);
                  foundCount++;
               }
            }
         }
      }

      this.oneByOneHoles.removeIf(posx -> {
         ChunkPos blockChunk = new ChunkPos(posx.getX() >> 4, posx.getZ() >> 4);
         return blockChunk.equals(cpos) && !chunkHoles.contains(posx);
      });
      int newHoles = 0;

      for (BlockPos pos : chunkHoles) {
         if (this.oneByOneHoles.add(pos)) {
            newHoles++;
         }
      }

      if (this.chatNotifications.get() && foundCount > 0) {
         if (this.useThreading.get() && this.limitChatSpam.get()) {
            if (newHoles > 0) {
               int finalNewHoles = newHoles;
               this.mc.execute(() -> {
                  if (this.mc.player != null) {
                     this.mc.player.sendSystemMessage(Component.nullToEmpty("1x1x1 holes: " + finalNewHoles + " new in chunk " + cpos.x() + "," + cpos.z()));
                  }
               });
            }
         } else {
            for (BlockPos posx : chunkHoles) {
               if (this.oneByOneHoles.contains(posx)) {
                  this.mc
                     .execute(
                        () -> {
                           if (this.mc.player != null) {
                              this.mc
                                 .player
                                 .sendSystemMessage(Component.nullToEmpty("1x1x1 hole detected at: " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ()));
                           }
                        }
                     );
               }
            }
         }
      }
   }

   private boolean isOneByOneHole(BlockPos pos) {
      if (this.mc.level == null) {
         return false;
      } else {
         BlockState selfState = this.mc.level.getBlockState(pos);
         if (pos.getY() <= 1) {
            return false;
         } else if (selfState.getBlock() != Blocks.AIR) {
            return false;
         } else {
            for (Direction direction : Direction.values()) {
               BlockPos neighborPos = pos.relative(direction);
               BlockState neighborState = this.mc.level.getBlockState(neighborPos);
               if (!neighborState.isRedstoneConductor(this.mc.level, neighborPos)) {
                  return false;
               }
            }

            for (int radius = 1; radius <= 5; radius++) {
               for (int x = -radius; x <= radius; x++) {
                  for (int y = -radius; y <= radius; y++) {
                     for (int z = -radius; z <= radius; z++) {
                        if ((Math.abs(x) == radius || Math.abs(y) == radius || Math.abs(z) == radius) && (x != 0 || y != 0 || z != 0)) {
                           BlockPos checkPos = pos.offset(x, y, z);
                           BlockState checkState = this.mc.level.getBlockState(checkPos);
                           if (!checkState.isRedstoneConductor(this.mc.level, checkPos)) {
                              return false;
                           }
                        }
                     }
                  }
               }
            }

            return true;
         }
      }
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.mc.player != null) {
         Vec3 playerPos = this.mc.player.getPosition(event.tickDelta);
         Color side = new Color(this.holeColor.get());
         Color outline = new Color(this.holeColor.get());
         Color tracerColorValue = new Color(this.tracerColor.get());

         for (BlockPos pos : this.oneByOneHoles) {
            event.renderer.box(pos, side, outline, this.shapeMode.get(), 0);
            if (this.tracers.get()) {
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
         }
      }
   }
}
