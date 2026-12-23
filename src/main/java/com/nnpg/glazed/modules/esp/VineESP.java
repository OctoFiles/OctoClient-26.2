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

public class VineESP extends Module {
   private final SettingGroup sgRender = this.settings.getDefaultGroup();
   private final SettingGroup sgRange = this.settings.createGroup("Range");
   private final SettingGroup sgThreading = this.settings.createGroup("Threading");
   private final Setting<Boolean> notifications = this.sgRender
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<SettingColor> espColor = this.sgRender
      .add(new ColorSetting.Builder().name("ESP Color").description("Color for the ESP boxes").defaultValue(new SettingColor(0, 255, 0, 100)).build());
   private final Setting<ShapeMode> shapeMode = this.sgRender
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("Shape Mode"))
                  .description("Rendering mode for the ESP boxes"))
               .defaultValue(ShapeMode.Both))
            .build()
      );
   private final Setting<Boolean> showTracers = this.sgRender
      .add(new BoolSetting.Builder().name("Show Tracers").description("Draw tracer lines to grounded vines").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<SettingColor> tracerColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("Tracer Color")
            .description("Color for the tracer lines")
            .defaultValue(new SettingColor(0, 255, 0, 200))
            .visible(this.showTracers::get)
            .build()
      );
   private final Setting<Boolean> chatFeedback = this.sgRender
      .add(new BoolSetting.Builder().name("Chat Feedback").description("Announce vine detections in chat").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Integer> minVineLength = this.sgRender
      .add(
         new IntSetting.Builder()
            .name("Min Vine Length")
            .description("Minimum vine length to highlight")
            .defaultValue(Integer.valueOf(20))
            .min(15)
            .max(35)
            .sliderMax(35)
            .build()
      );
   private final Setting<Integer> minY = this.sgRange
      .add(
         new IntSetting.Builder()
            .name("Min Y")
            .description("Minimum Y level to scan for vines")
            .defaultValue(Integer.valueOf(-64))
            .min(-64)
            .max(128)
            .sliderRange(-64, 128)
            .build()
      );
   private final Setting<Integer> maxY = this.sgRange
      .add(
         new IntSetting.Builder()
            .name("Max Y")
            .description("Maximum Y level to scan for vines")
            .defaultValue(Integer.valueOf(320))
            .min(-64)
            .max(320)
            .sliderRange(-64, 320)
            .build()
      );
   private final Setting<Boolean> useThreading = this.sgThreading
      .add(
         new BoolSetting.Builder()
            .name("Enable Threading")
            .description("Use multi-threading for chunk scanning (better performance)")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> threadPoolSize = this.sgThreading
      .add(
         new IntSetting.Builder()
            .name("Thread Pool Size")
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
            .name("Limit Chat Spam")
            .description("Reduce chat spam when using threading")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.useThreading::get)
            .build()
      );
   private final Set<BlockPos> groundedVines = ConcurrentHashMap.newKeySet();
   private ExecutorService threadPool;

   public VineESP() {
      super(GlazedAddon.esp, "vine-esp", "ESP for vines that touch the ground.");
   }

   @Override
   public void onActivate() {
      if (this.mc.level != null) {
         if (this.useThreading.get()) {
            this.threadPool = Executors.newFixedThreadPool(this.threadPoolSize.get());
         }

         this.groundedVines.clear();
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

      this.groundedVines.clear();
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
         boolean isGrounded = this.isGroundedVine(state, pos);
         if (isGrounded) {
            boolean wasAdded = this.groundedVines.add(pos);
            if (wasAdded && this.chatFeedback.get() && (!this.useThreading.get() || !this.limitChatSpam.get()) && this.notifications.get()) {
               this.info("§aVineESP§f: Found vine at §a%s", new Object[]{pos.toShortString()});
            }
         } else {
            this.groundedVines.remove(pos);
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
      Set<BlockPos> chunkVines = new HashSet<>();
      int foundCount = 0;

      for (int x = xStart; x < xStart + 16; x++) {
         for (int z = zStart; z < zStart + 16; z++) {
            for (int y = yMin; y < yMax; y++) {
               BlockPos pos = new BlockPos(x, y, z);
               BlockState state = chunk.getBlockState(pos);
               if (this.isGroundedVineChunk(chunk, pos)) {
                  chunkVines.add(pos);
                  foundCount++;
               }
            }
         }
      }

      this.groundedVines.removeIf(posx -> {
         ChunkPos blockChunk = new ChunkPos(posx.getX() >> 4, posx.getZ() >> 4);
         return blockChunk.equals(cpos) && !chunkVines.contains(posx);
      });
      int newVines = 0;

      for (BlockPos pos : chunkVines) {
         if (this.groundedVines.add(pos)) {
            newVines++;
         }
      }

      if (this.chatFeedback.get() && foundCount > 0) {
         if (this.useThreading.get() && this.limitChatSpam.get()) {
            if (newVines > 0 && this.notifications.get()) {
               this.info("§aVineESP§f: Chunk %s,%s: §a%d new vines found", new Object[]{cpos.x(), cpos.z(), newVines});
            }
         } else {
            for (BlockPos posx : chunkVines) {
               if (!this.groundedVines.contains(posx) && this.notifications.get()) {
                  this.info("§aVineESP§f: Found vine at §a%s", new Object[]{posx.toShortString()});
               }
            }
         }
      }
   }

   private boolean isGroundedVine(BlockState state, BlockPos pos) {
      if (!state.is(Blocks.VINE)) {
         return false;
      } else if (pos.getY() >= this.minY.get() && pos.getY() <= this.maxY.get()) {
         BlockPos below = pos.below();
         if (this.mc.level == null) {
            return false;
         } else {
            BlockState belowState = this.mc.level.getBlockState(below);
            return !belowState.isAir() && belowState.isRedstoneConductor(this.mc.level, below) && !belowState.is(Blocks.VINE)
               ? this.getVineLength(pos) >= this.minVineLength.get()
               : false;
         }
      } else {
         return false;
      }
   }

   private boolean isGroundedVineChunk(LevelChunk chunk, BlockPos pos) {
      if (!chunk.getBlockState(pos).is(Blocks.VINE)) {
         return false;
      } else if (pos.getY() >= this.minY.get() && pos.getY() <= this.maxY.get()) {
         BlockPos below = pos.below();
         BlockState belowState = chunk.getBlockState(below);
         return !belowState.isAir() && belowState.isRedstoneConductor(this.mc.level, below) && !belowState.is(Blocks.VINE)
            ? this.getVineLengthChunk(chunk, pos) >= this.minVineLength.get()
            : false;
      } else {
         return false;
      }
   }

   private int getVineLength(BlockPos start) {
      int length = 1;

      for (BlockPos current = start.above(); this.mc.level != null && this.mc.level.getBlockState(current).is(Blocks.VINE); current = current.above()) {
         length++;
      }

      return length;
   }

   private int getVineLengthChunk(LevelChunk chunk, BlockPos start) {
      int length = 1;

      for (BlockPos current = start.above(); chunk.getBlockState(current).is(Blocks.VINE); current = current.above()) {
         length++;
      }

      return length;
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.mc.player != null) {
         Vec3 playerPos = this.mc.player.getPosition(event.tickDelta);
         Color sideColor = new Color(this.espColor.get());
         Color lineColor = new Color(this.espColor.get());
         Color tracerColorValue = new Color(this.tracerColor.get());

         for (BlockPos pos : this.groundedVines) {
            event.renderer.box(pos, sideColor, lineColor, this.shapeMode.get(), 0);
            if (this.showTracers.get()) {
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
