package com.nnpg.glazed.modules.esp;

import com.nnpg.glazed.GlazedAddon;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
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
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

public class BedrockVoidESP extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgRender = this.settings.createGroup("Render");
   private final SettingGroup sgPerformance = this.settings.createGroup("Performance");
   private final Setting<Integer> minVoidSize = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("min-void-size")
            .description("Minimum number of blocks to consider an area a void.")
            .defaultValue(Integer.valueOf(2))
            .min(1)
            .sliderMax(50)
            .onChanged(this::onSettingChanged)
            .build()
      );
   private final Setting<Boolean> showEsp = this.sgGeneral
      .add(new BoolSetting.Builder().name("show-esp").description("Show the void ESP.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> showTracers = this.sgGeneral
      .add(new BoolSetting.Builder().name("show-tracers").description("Show tracers to the voids.").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<Boolean> chatFeedback = this.sgGeneral
      .add(new BoolSetting.Builder().name("chat-feedback").description("Announce voids in chat").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Integer> maxMessagesPerMinute = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("max-messages-per-minute")
            .description("Maximum void messages per minute (0 = unlimited)")
            .defaultValue(Integer.valueOf(10))
            .min(0)
            .max(60)
            .sliderRange(0, 60)
            .visible(this.chatFeedback::get)
            .build()
      );
   private final Setting<SettingColor> espColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("esp-color")
            .description("Color of the void ESP.")
            .defaultValue(new SettingColor(240, 85, 80, 128))
            .visible(this.showEsp::get)
            .build()
      );
   private final Setting<ShapeMode> shapeMode = this.sgRender
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("shape-mode"))
                     .description("Shape mode of the void ESP."))
                  .defaultValue(ShapeMode.Both))
               .visible(this.showEsp::get))
            .build()
      );
   private final Setting<SettingColor> tracerColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("tracer-color")
            .description("Color of the void tracers.")
            .defaultValue(new SettingColor(255, 0, 0, 255))
            .visible(this.showTracers::get)
            .build()
      );
   private final Setting<Boolean> useThreading = this.sgPerformance
      .add(
         new BoolSetting.Builder()
            .name("enable-threading")
            .description("Use multi-threading for chunk scanning (better performance)")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> threadPoolSize = this.sgPerformance
      .add(
         new IntSetting.Builder()
            .name("thread-pool-size")
            .description("Number of threads to use for scanning")
            .defaultValue(Integer.valueOf(4))
            .min(1)
            .max(8)
            .sliderRange(1, 8)
            .visible(this.useThreading::get)
            .build()
      );
   private static final List<Integer> OVERWORLD_Y_LEVELS = List.of(-64, -63, -62, -61, -60);
   private static final List<Integer> NETHER_FLOOR_Y_LEVELS = List.of(0, 1, 2, 3, 4);
   private static final List<Integer> NETHER_ROOF_Y_LEVELS = List.of(123, 124, 125, 126, 127);
   private String currentDimension;
   private final Set<BlockPos> voidBlocks = ConcurrentHashMap.newKeySet();
   private ExecutorService threadPool;
   private long lastMinuteStart = 0L;
   private int messagesThisMinute = 0;

   public BedrockVoidESP() {
      super(
         GlazedAddon.esp, "bedrock-void-esp", "Finds voids in bedrock layers. Useful for indicating placeswhere spawners may be un-raidable if located there."
      );
   }

   @Override
   public void onActivate() {
      if (this.mc.level != null) {
         this.currentDimension = this.mc.level.dimension().identifier().toString();
         if (this.useThreading.get()) {
            this.threadPool = Executors.newFixedThreadPool(this.threadPoolSize.get());
         }

         this.voidBlocks.clear();
         this.lastMinuteStart = 0L;
         this.messagesThisMinute = 0;

         for (ChunkAccess chunk : Utils.chunks()) {
            if (chunk instanceof LevelChunk) {
               LevelChunk worldChunk = (LevelChunk)chunk;
               if (this.useThreading.get() && this.threadPool != null && !this.threadPool.isShutdown()) {
                  this.threadPool.submit(() -> this.scanChunk(worldChunk));
               } else {
                  this.scanChunk(worldChunk);
               }
            }
         }
      }
   }

   @Override
   public void onDeactivate() {
      if (this.threadPool != null && !this.threadPool.isShutdown()) {
         this.threadPool.shutdownNow();
         this.threadPool = null;
      }

      this.voidBlocks.clear();
   }

   @EventHandler
   private void onChunkLoad(ChunkDataEvent event) {
      LevelChunk var3 = event.chunk();
      if (var3 instanceof LevelChunk) {
         if (this.useThreading.get() && this.threadPool != null && !this.threadPool.isShutdown()) {
            this.threadPool.submit(() -> this.scanChunk(var3));
         } else {
            this.scanChunk(var3);
         }
      }
   }

   @EventHandler
   private void onBlockUpdate(BlockUpdateEvent event) {
      BlockPos pos = event.pos;
      BlockState state = event.newState;
      List<Integer> yLevels = this.getYLevelsForDimension();
      if (yLevels.contains(pos.getY())) {
         ChunkPos chunkPos = new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4);
         ChunkAccess chunk = this.mc.level.getChunk(chunkPos.x(), chunkPos.z());
         if (chunk instanceof LevelChunk worldChunk) {
            if (this.useThreading.get() && this.threadPool != null && !this.threadPool.isShutdown()) {
               this.threadPool.submit(() -> this.scanChunk(worldChunk));
            } else {
               this.scanChunk(worldChunk);
            }
         }
      }
   }

   @EventHandler
   private void onReceivePacket(PacketEvent.Receive event) {
      if (event.packet instanceof ClientboundForgetLevelChunkPacket packet) {
         ChunkPos chunkPos = packet.pos();
         this.voidBlocks.removeIf(blockPos -> new ChunkPos(blockPos.getX() >> 4, blockPos.getZ() >> 4).equals(chunkPos));
      }
   }

   private void scanChunk(LevelChunk chunk) {
      if (this.mc.level != null && chunk != null) {
         ChunkPos chunkPos = chunk.getPos();
         this.voidBlocks.removeIf(blockPos -> new ChunkPos(blockPos.getX() >> 4, blockPos.getZ() >> 4).equals(chunkPos));
         List<Integer> yLevels = this.getYLevelsForDimension();
         if (!yLevels.isEmpty()) {
            this.findVoidsInChunk(chunk, yLevels);
         }
      }
   }

   private List<Integer> getYLevelsForDimension() {
      String var1 = this.currentDimension;

      return (List<Integer>)(switch (var1) {
         case "minecraft:overworld" -> OVERWORLD_Y_LEVELS;
         case "minecraft:the_nether" -> {
            List<Integer> levels = new ArrayList<>();
            levels.addAll(NETHER_FLOOR_Y_LEVELS);
            levels.addAll(NETHER_ROOF_Y_LEVELS);
            yield levels;
         }
         default -> Collections.emptyList();
      });
   }

   private void findVoidsInChunk(LevelChunk chunk, List<Integer> yLevels) {
      ChunkPos chunkPos = chunk.getPos();
      int startX = chunkPos.getMinBlockX();
      int startZ = chunkPos.getMinBlockZ();
      Set<BlockPos> processed = new HashSet<>();

      for (int y : yLevels) {
         for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
               BlockPos pos = new BlockPos(startX + dx, y, startZ + dz);
               if (!processed.contains(pos) && !isBedrock(this.getBlockState(pos))) {
                  List<BlockPos> group = this.floodFillVoid(pos, yLevels, processed);
                  if (group.size() >= this.minVoidSize.get() && this.isVoidEnclosed(group)) {
                     this.voidBlocks.addAll(group);
                     if (!group.isEmpty()) {
                        BlockPos firstBlock = group.get(0);
                        this.sendVoidMessage("§5[§dBedrockVoidESP§5] §bVoid found§5: §b" + group.size() + " blocks at " + firstBlock.toShortString());
                     }
                  }
               }
            }
         }
      }
   }

   private List<BlockPos> floodFillVoid(BlockPos start, List<Integer> yLevels, Set<BlockPos> processed) {
      List<BlockPos> group = new ArrayList<>();
      Queue<BlockPos> queue = new LinkedList<>();
      queue.offer(start);

      while (!queue.isEmpty() && group.size() < 200) {
         BlockPos current = queue.poll();
         if (!processed.contains(current) && !isBedrock(this.getBlockState(current)) && yLevels.contains(current.getY())) {
            processed.add(current);
            group.add(current);

            for (Direction dir : Direction.values()) {
               BlockPos neighbor = current.relative(dir);
               if (!processed.contains(neighbor)) {
                  queue.offer(neighbor);
               }
            }
         }
      }

      return group;
   }

   private boolean isVoidEnclosed(List<BlockPos> group) {
      for (BlockPos pos : group) {
         for (Direction dir : Direction.values()) {
            BlockPos neighbor = pos.relative(dir);
            if (!group.contains(neighbor) && !isBedrock(this.getBlockState(neighbor))) {
               return false;
            }
         }
      }

      return true;
   }

   private BlockState getBlockState(BlockPos pos) {
      return this.mc.level == null ? Blocks.BEDROCK.defaultBlockState() : this.mc.level.getBlockState(pos);
   }

   private void onSettingChanged(Integer value) {
      if (this.isActive() && this.mc.level != null) {
         this.voidBlocks.clear();

         for (ChunkAccess chunk : Utils.chunks()) {
            if (chunk instanceof LevelChunk) {
               LevelChunk worldChunk = (LevelChunk)chunk;
               if (this.useThreading.get() && this.threadPool != null && !this.threadPool.isShutdown()) {
                  this.threadPool.submit(() -> this.scanChunk(worldChunk));
               } else {
                  this.scanChunk(worldChunk);
               }
            }
         }
      }
   }

   private static boolean isBedrock(BlockState state) {
      return state.getBlock() == Blocks.BEDROCK;
   }

   private void sendVoidMessage(String message) {
      if (this.chatFeedback.get()) {
         long currentTime = System.currentTimeMillis();
         long currentMinute = currentTime / 60000L;
         if (currentMinute != this.lastMinuteStart) {
            this.lastMinuteStart = currentMinute;
            this.messagesThisMinute = 0;
         }

         int maxMessages = this.maxMessagesPerMinute.get();
         if (maxMessages == 0 || this.messagesThisMinute < maxMessages) {
            this.info(message, new Object[0]);
            this.messagesThisMinute++;
         }
      }
   }

   @EventHandler
   private void onRender3D(Render3DEvent event) {
      if (this.showEsp.get()) {
         Color color = this.espColor.get();

         for (BlockPos pos : this.voidBlocks) {
            event.renderer.box(pos, color, color, this.shapeMode.get(), 0);
         }
      }

      if (this.showTracers.get()) {
         Color color = this.tracerColor.get();
         Vec3 camera = this.mc.gameRenderer.mainCamera().position();

         for (BlockPos pos : this.voidBlocks) {
            Vec3 blockCenter = Vec3.atCenterOf(pos);
            event.renderer.line(camera.x, camera.y, camera.z, blockCenter.x, blockCenter.y, blockCenter.z, color);
         }
      }
   }
}
