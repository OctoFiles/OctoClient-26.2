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

public class DeepslateESP extends Module {
   private final SettingGroup sgGeneral = this.settings.createGroup("General");
   private final Setting<SettingColor> deepslateColor = this.sgGeneral
      .add(new ColorSetting.Builder().name("esp-color").description("Deepslate box color").defaultValue(new SettingColor(0, 200, 255, 100)).build());
   private final Setting<ShapeMode> shapeMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("shape-mode"))
                  .description("Deepslate box render mode"))
               .defaultValue(ShapeMode.Both))
            .build()
      );
   private final Setting<Boolean> tracers = this.sgGeneral
      .add(new BoolSetting.Builder().name("tracers").description("Draw tracers to deepslate blocks").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<SettingColor> tracerColor = this.sgGeneral
      .add(
         new ColorSetting.Builder()
            .name("tracer-color")
            .description("Deepslate tracer color")
            .defaultValue(new SettingColor(0, 200, 255, 200))
            .visible(this.tracers::get)
            .build()
      );
   private final Setting<Boolean> chatFeedback = this.sgGeneral
      .add(new BoolSetting.Builder().name("chat-feedback").description("Announce deepslate in chat").defaultValue(Boolean.valueOf(true)).build());
   private final SettingGroup sgFiltering = this.settings.createGroup("Filtering");
   private final Setting<Integer> minY = this.sgFiltering
      .add(
         new IntSetting.Builder()
            .name("min-y")
            .description("Minimum Y level to scan for deepslate")
            .defaultValue(Integer.valueOf(8))
            .min(-64)
            .max(128)
            .sliderRange(-64, 128)
            .build()
      );
   private final Setting<Integer> maxY = this.sgFiltering
      .add(
         new IntSetting.Builder()
            .name("max-y")
            .description("Maximum Y level to scan for deepslate")
            .defaultValue(Integer.valueOf(128))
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
   private final Set<BlockPos> deepslatePositions = ConcurrentHashMap.newKeySet();
   private ExecutorService threadPool;

   public DeepslateESP() {
      super(GlazedAddon.esp, "deepslate-esp", "ESP for deepslate blocks with threading and tracer support.");
   }

   @Override
   public void onActivate() {
      if (this.mc.level != null) {
         if (this.useThreading.get()) {
            this.threadPool = Executors.newFixedThreadPool(this.threadPoolSize.get());
         }

         this.deepslatePositions.clear();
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

      this.deepslatePositions.clear();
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
      Runnable updateTask = () -> {
         boolean isDeepslate = this.isDeepslateInRange(state, pos.getY());
         if (isDeepslate) {
            boolean wasAdded = this.deepslatePositions.add(pos);
            if (wasAdded && this.chatFeedback.get() && (!this.useThreading.get() || !this.limitChatSpam.get())) {
               this.info("§5[§dDeepslateESP§5] §bDeepslateESP§5: §bDeepslate at " + pos.toShortString(), new Object[0]);
            }
         } else {
            this.deepslatePositions.remove(pos);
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
      int yMin = Math.max(chunk.getMinY(), this.minY.get());
      int yMax = Math.min(chunk.getMinY() + chunk.getHeight(), this.maxY.get());
      Set<BlockPos> chunkDeepslate = new HashSet<>();
      int foundCount = 0;

      for (int x = xStart; x < xStart + 16; x++) {
         for (int z = zStart; z < zStart + 16; z++) {
            for (int y = yMin; y < yMax; y++) {
               BlockPos pos = new BlockPos(x, y, z);
               if (this.isDeepslateInRange(chunk.getBlockState(pos), y)) {
                  chunkDeepslate.add(pos);
                  foundCount++;
               }
            }
         }
      }

      this.deepslatePositions.removeIf(posx -> {
         ChunkPos blockChunk = new ChunkPos(posx.getX() >> 4, posx.getZ() >> 4);
         return blockChunk.equals(cpos) && !chunkDeepslate.contains(posx);
      });
      int newBlocks = 0;

      for (BlockPos pos : chunkDeepslate) {
         if (this.deepslatePositions.add(pos)) {
            newBlocks++;
         }
      }

      if (this.chatFeedback.get() && foundCount > 0) {
         if (this.useThreading.get() && this.limitChatSpam.get()) {
            if (newBlocks > 0) {
               this.info("§5[§dDeepslateESP§5] §bChunk " + cpos.x() + "," + cpos.z() + "§5: §b" + newBlocks + " new deepslate blocks found", new Object[0]);
            }
         } else {
            for (BlockPos posx : chunkDeepslate) {
               if (!this.deepslatePositions.contains(posx)) {
                  this.info("§5[§dDeepslateESP§5] §bDeepslateESP§5: §bDeepslate at " + posx.toShortString(), new Object[0]);
               }
            }
         }
      }
   }

   private boolean isDeepslateInRange(BlockState state, int y) {
      return y >= this.minY.get() && y <= this.maxY.get() && state.getBlock() == Blocks.DEEPSLATE;
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.mc.player != null) {
         Vec3 playerPos = this.mc.player.getPosition(event.tickDelta);
         Color side = new Color(this.deepslateColor.get());
         Color outline = new Color(this.deepslateColor.get());
         Color tracerColorValue = new Color(this.tracerColor.get());

         for (BlockPos pos : this.deepslatePositions) {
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
