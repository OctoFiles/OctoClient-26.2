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
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

public class RotatedDeepslateESP extends Module {
   private final SettingGroup sgGeneral = this.settings.createGroup("General");
   private final Setting<SettingColor> deepslateColor = this.sgGeneral
      .add(new ColorSetting.Builder().name("esp-color").description("Rotated deepslate box color").defaultValue(new SettingColor(255, 0, 255, 100)).build());
   private final Setting<ShapeMode> deepslateShapeMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("shape-mode"))
                  .description("Rotated deepslate box render mode"))
               .defaultValue(ShapeMode.Both))
            .build()
      );
   private final Setting<Boolean> tracers = this.sgGeneral
      .add(new BoolSetting.Builder().name("tracers").description("Draw tracers to rotated deepslate blocks").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<SettingColor> tracerColor = this.sgGeneral
      .add(
         new ColorSetting.Builder()
            .name("tracer-color")
            .description("Rotated deepslate tracer color")
            .defaultValue(new SettingColor(255, 0, 255, 200))
            .visible(this.tracers::get)
            .build()
      );
   private final Setting<Boolean> deepslateChat = this.sgGeneral
      .add(new BoolSetting.Builder().name("chat-feedback").description("Announce rotated deepslate in chat").defaultValue(Boolean.valueOf(true)).build());
   private final SettingGroup sgFiltering = this.settings.createGroup("Block Types");
   private final Setting<Boolean> includeRegularDeepslate = this.sgFiltering
      .add(
         new BoolSetting.Builder()
            .name("regular-deepslate")
            .description("Include rotated regular deepslate blocks")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> includePolishedDeepslate = this.sgFiltering
      .add(
         new BoolSetting.Builder()
            .name("polished-deepslate")
            .description("Include rotated polished deepslate blocks")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> includeDeepslateBricks = this.sgFiltering
      .add(new BoolSetting.Builder().name("deepslate-bricks").description("Include rotated deepslate bricks").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> includeDeepslateTiles = this.sgFiltering
      .add(new BoolSetting.Builder().name("deepslate-tiles").description("Include rotated deepslate tiles").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> includeChiseledDeepslate = this.sgFiltering
      .add(new BoolSetting.Builder().name("chiseled-deepslate").description("Include rotated chiseled deepslate").defaultValue(Boolean.valueOf(true)).build());
   private final SettingGroup sgRange = this.settings.createGroup("Range");
   private final Setting<Integer> minY = this.sgRange
      .add(
         new IntSetting.Builder()
            .name("min-y")
            .description("Minimum Y level to scan for rotated deepslate")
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
            .description("Maximum Y level to scan for rotated deepslate")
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
   private final Set<BlockPos> rotatedDeepslatePositions = ConcurrentHashMap.newKeySet();
   private ExecutorService threadPool;

   public RotatedDeepslateESP() {
      super(GlazedAddon.esp, "rotated-deepslate-esp", "ESP for rotated deepslate blocks with threading and tracer support.");
   }

   @Override
   public void onActivate() {
      if (this.mc.level != null) {
         if (this.useThreading.get()) {
            this.threadPool = Executors.newFixedThreadPool(this.threadPoolSize.get());
         }

         this.rotatedDeepslatePositions.clear();
         if (this.useThreading.get()) {
            for (ChunkAccess chunk : Utils.chunks()) {
               if (chunk instanceof LevelChunk worldChunk) {
                  this.threadPool.submit(() -> this.scanChunkForRotatedDeepslate(worldChunk));
               }
            }
         } else {
            for (ChunkAccess chunkx : Utils.chunks()) {
               if (chunkx instanceof LevelChunk worldChunk) {
                  this.scanChunkForRotatedDeepslate(worldChunk);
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

      this.rotatedDeepslatePositions.clear();
   }

   @EventHandler
   private void onChunkLoad(ChunkDataEvent event) {
      if (this.useThreading.get() && this.threadPool != null && !this.threadPool.isShutdown()) {
         this.threadPool.submit(() -> this.scanChunkForRotatedDeepslate(event.chunk()));
      } else {
         this.scanChunkForRotatedDeepslate(event.chunk());
      }
   }

   @EventHandler
   private void onBlockUpdate(BlockUpdateEvent event) {
      BlockPos pos = event.pos;
      BlockState state = event.newState;
      Runnable updateTask = () -> {
         boolean isRotated = this.isRotatedDeepslate(state, pos.getY());
         if (isRotated) {
            boolean wasAdded = this.rotatedDeepslatePositions.add(pos);
            if (wasAdded && this.deepslateChat.get() && (!this.useThreading.get() || !this.limitChatSpam.get())) {
               String blockType = this.getBlockTypeName(state);
               this.info("§5[§dRotated Deepslate§5] §dRotated Deepslate§5: §d" + blockType + " at " + pos.toShortString(), new Object[0]);
            }
         } else {
            this.rotatedDeepslatePositions.remove(pos);
         }
      };
      if (this.useThreading.get() && this.threadPool != null && !this.threadPool.isShutdown()) {
         this.threadPool.submit(updateTask);
      } else {
         updateTask.run();
      }
   }

   private void scanChunkForRotatedDeepslate(LevelChunk chunk) {
      ChunkPos cpos = chunk.getPos();
      int xStart = cpos.getMinBlockX();
      int zStart = cpos.getMinBlockZ();
      int yMin = Math.max(chunk.getMinY(), this.minY.get());
      int yMax = Math.min(chunk.getMinY() + chunk.getHeight(), this.maxY.get());
      Set<BlockPos> chunkRotatedDeepslate = new HashSet<>();
      int foundCount = 0;

      for (int x = xStart; x < xStart + 16; x++) {
         for (int z = zStart; z < zStart + 16; z++) {
            for (int y = yMin; y < yMax; y++) {
               BlockPos pos = new BlockPos(x, y, z);
               BlockState state = chunk.getBlockState(pos);
               if (this.isRotatedDeepslate(state, y)) {
                  chunkRotatedDeepslate.add(pos);
                  foundCount++;
               }
            }
         }
      }

      this.rotatedDeepslatePositions.removeIf(posx -> {
         ChunkPos blockChunk = new ChunkPos(posx.getX() >> 4, posx.getZ() >> 4);
         return blockChunk.equals(cpos) && !chunkRotatedDeepslate.contains(posx);
      });
      int newBlocks = 0;

      for (BlockPos pos : chunkRotatedDeepslate) {
         if (this.rotatedDeepslatePositions.add(pos)) {
            newBlocks++;
         }
      }

      if (this.deepslateChat.get() && foundCount > 0) {
         if (this.useThreading.get() && this.limitChatSpam.get()) {
            if (newBlocks > 0) {
               this.info(
                  "§5[§dRotated Deepslate§5] §dChunk " + cpos.x() + "," + cpos.z() + "§5: §d" + newBlocks + " new rotated deepslate blocks found",
                  new Object[0]
               );
            }
         } else {
            for (BlockPos posx : chunkRotatedDeepslate) {
               if (!this.rotatedDeepslatePositions.contains(posx)) {
                  BlockState state = chunk.getBlockState(posx);
                  String blockType = this.getBlockTypeName(state);
                  this.info("§5[§dRotated Deepslate§5] §dRotated Deepslate§5: §d" + blockType + " at " + posx.toShortString(), new Object[0]);
               }
            }
         }
      }
   }

   private boolean isRotatedDeepslate(BlockState state, int y) {
      if (y < this.minY.get() || y > this.maxY.get()) {
         return false;
      } else if (!state.hasProperty(BlockStateProperties.AXIS)) {
         return false;
      } else {
         Axis axis = state.getValue(BlockStateProperties.AXIS);
         if (axis == Axis.Y) {
            return false;
         } else if (this.includeRegularDeepslate.get() && state.is(Blocks.DEEPSLATE)) {
            return true;
         } else if (this.includePolishedDeepslate.get() && state.is(Blocks.POLISHED_DEEPSLATE)) {
            return true;
         } else if (this.includeDeepslateBricks.get() && state.is(Blocks.DEEPSLATE_BRICKS)) {
            return true;
         } else {
            return this.includeDeepslateTiles.get() && state.is(Blocks.DEEPSLATE_TILES)
               ? true
               : this.includeChiseledDeepslate.get() && state.is(Blocks.CHISELED_DEEPSLATE);
         }
      }
   }

   private String getBlockTypeName(BlockState state) {
      if (state.is(Blocks.DEEPSLATE)) {
         return "Rotated Deepslate";
      } else if (state.is(Blocks.POLISHED_DEEPSLATE)) {
         return "Rotated Polished Deepslate";
      } else if (state.is(Blocks.DEEPSLATE_BRICKS)) {
         return "Rotated Deepslate Bricks";
      } else if (state.is(Blocks.DEEPSLATE_TILES)) {
         return "Rotated Deepslate Tiles";
      } else {
         return state.is(Blocks.CHISELED_DEEPSLATE) ? "Rotated Chiseled Deepslate" : "Rotated Deepslate Block";
      }
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.mc.player != null) {
         Vec3 playerPos = this.mc.player.getPosition(event.tickDelta);
         Color side = new Color(this.deepslateColor.get());
         Color outline = new Color(this.deepslateColor.get());
         Color tracerColorValue = new Color(this.tracerColor.get());

         for (BlockPos pos : this.rotatedDeepslatePositions) {
            event.renderer.box(pos, side, outline, this.deepslateShapeMode.get(), 0);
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
