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
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

public class SweetBerryESP extends Module {
   private final SettingGroup sgGeneral = this.settings.createGroup("General");
   private final Setting<SettingColor> berryColor = this.sgGeneral
      .add(new ColorSetting.Builder().name("berry-color").description("Sweet berry bush box color").defaultValue(new SettingColor(220, 20, 60, 100)).build());
   private final Setting<ShapeMode> berryShapeMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("shape-mode"))
                  .description("Sweet berry bush box render mode"))
               .defaultValue(ShapeMode.Both))
            .build()
      );
   private final Setting<Boolean> tracers = this.sgGeneral
      .add(new BoolSetting.Builder().name("tracers").description("Draw tracers to sweet berry bushes").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<SettingColor> tracerColor = this.sgGeneral
      .add(
         new ColorSetting.Builder()
            .name("tracer-color")
            .description("Sweet berry bush tracer color")
            .defaultValue(new SettingColor(220, 20, 60, 200))
            .visible(this.tracers::get)
            .build()
      );
   private final Setting<Boolean> berryChat = this.sgGeneral
      .add(new BoolSetting.Builder().name("chat-feedback").description("Announce sweet berry bushes in chat").defaultValue(Boolean.valueOf(true)).build());
   private final SettingGroup sgFiltering = this.settings.createGroup("Berry Ages");
   private final Setting<Boolean> includeAge0 = this.sgFiltering
      .add(new BoolSetting.Builder().name("age-0").description("Include age 0 berry bushes (just planted)").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<Boolean> includeAge1 = this.sgFiltering
      .add(new BoolSetting.Builder().name("age-1").description("Include age 1 berry bushes (growing)").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<Boolean> includeAge2 = this.sgFiltering
      .add(
         new BoolSetting.Builder()
            .name("age-2")
            .description("Include age 2 berry bushes (harvestable - few berries)")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> includeAge3 = this.sgFiltering
      .add(
         new BoolSetting.Builder()
            .name("age-3")
            .description("Include age 3 berry bushes (fully grown - many berries)")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final SettingGroup sgRange = this.settings.createGroup("Range");
   private final Setting<Integer> minY = this.sgRange
      .add(
         new IntSetting.Builder()
            .name("min-y")
            .description("Minimum Y level to scan for sweet berry bushes")
            .defaultValue(Integer.valueOf(50))
            .min(-64)
            .max(128)
            .sliderRange(-64, 128)
            .build()
      );
   private final Setting<Integer> maxY = this.sgRange
      .add(
         new IntSetting.Builder()
            .name("max-y")
            .description("Maximum Y level to scan for sweet berry bushes")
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
   private final Set<BlockPos> berryPositions = ConcurrentHashMap.newKeySet();
   private ExecutorService threadPool;

   public SweetBerryESP() {
      super(GlazedAddon.esp, "sweet-berry-esp", "ESP for sweet berry bushes at specific growth ages with threading and tracer support.");
   }

   @Override
   public void onActivate() {
      if (this.mc.level != null) {
         if (this.useThreading.get()) {
            this.threadPool = Executors.newFixedThreadPool(this.threadPoolSize.get());
         }

         this.berryPositions.clear();
         if (this.useThreading.get()) {
            for (ChunkAccess chunk : Utils.chunks()) {
               if (chunk instanceof LevelChunk worldChunk) {
                  this.threadPool.submit(() -> this.scanChunkForBerries(worldChunk));
               }
            }
         } else {
            for (ChunkAccess chunkx : Utils.chunks()) {
               if (chunkx instanceof LevelChunk worldChunk) {
                  this.scanChunkForBerries(worldChunk);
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

      this.berryPositions.clear();
   }

   @EventHandler
   private void onChunkLoad(ChunkDataEvent event) {
      if (this.useThreading.get() && this.threadPool != null && !this.threadPool.isShutdown()) {
         this.threadPool.submit(() -> this.scanChunkForBerries(event.chunk()));
      } else {
         this.scanChunkForBerries(event.chunk());
      }
   }

   @EventHandler
   private void onBlockUpdate(BlockUpdateEvent event) {
      BlockPos pos = event.pos;
      BlockState state = event.newState;
      Runnable updateTask = () -> {
         boolean isBerry = this.isSweetBerryBush(state, pos.getY());
         if (isBerry) {
            boolean wasAdded = this.berryPositions.add(pos);
            if (wasAdded && this.berryChat.get() && (!this.useThreading.get() || !this.limitChatSpam.get())) {
               int age = this.getBerryAge(state);
               String ageDescription = this.getBerryAgeDescription(age);
               this.info("§c[§6Sweet Berry ESP§c] §6" + ageDescription + " at " + pos.toShortString(), new Object[0]);
            }
         } else {
            this.berryPositions.remove(pos);
         }
      };
      if (this.useThreading.get() && this.threadPool != null && !this.threadPool.isShutdown()) {
         this.threadPool.submit(updateTask);
      } else {
         updateTask.run();
      }
   }

   private void scanChunkForBerries(LevelChunk chunk) {
      ChunkPos cpos = chunk.getPos();
      int xStart = cpos.getMinBlockX();
      int zStart = cpos.getMinBlockZ();
      int yMin = Math.max(chunk.getMinY(), this.minY.get());
      int yMax = Math.min(chunk.getMinY() + chunk.getHeight(), this.maxY.get());
      Set<BlockPos> chunkBerries = new HashSet<>();
      int foundCount = 0;

      for (int x = xStart; x < xStart + 16; x++) {
         for (int z = zStart; z < zStart + 16; z++) {
            for (int y = yMin; y < yMax; y++) {
               BlockPos pos = new BlockPos(x, y, z);
               BlockState state = chunk.getBlockState(pos);
               if (this.isSweetBerryBush(state, y)) {
                  chunkBerries.add(pos);
                  foundCount++;
               }
            }
         }
      }

      this.berryPositions.removeIf(posx -> {
         ChunkPos blockChunk = new ChunkPos(posx.getX() >> 4, posx.getZ() >> 4);
         return blockChunk.equals(cpos) && !chunkBerries.contains(posx);
      });
      int newBlocks = 0;

      for (BlockPos pos : chunkBerries) {
         if (this.berryPositions.add(pos)) {
            newBlocks++;
         }
      }

      if (this.berryChat.get() && foundCount > 0) {
         if (this.useThreading.get() && this.limitChatSpam.get()) {
            if (newBlocks > 0) {
               this.info("§c[§6Sweet Berry ESP§c] §6Chunk " + cpos.x() + "," + cpos.z() + "§c: §6" + newBlocks + " new berry bushes found", new Object[0]);
            }
         } else {
            for (BlockPos posx : chunkBerries) {
               if (!this.berryPositions.contains(posx)) {
                  BlockState state = chunk.getBlockState(posx);
                  int age = this.getBerryAge(state);
                  String ageDescription = this.getBerryAgeDescription(age);
                  this.info("§c[§6Sweet Berry ESP§c] §6" + ageDescription + " at " + posx.toShortString(), new Object[0]);
               }
            }
         }
      }
   }

   private boolean isSweetBerryBush(BlockState state, int y) {
      if (y < this.minY.get() || y > this.maxY.get()) {
         return false;
      } else if (!state.is(Blocks.SWEET_BERRY_BUSH)) {
         return false;
      } else {
         int age = this.getBerryAge(state);
         if (this.includeAge0.get() && age == 0) {
            return true;
         } else if (this.includeAge1.get() && age == 1) {
            return true;
         } else {
            return this.includeAge2.get() && age == 2 ? true : this.includeAge3.get() && age == 3;
         }
      }
   }

   private int getBerryAge(BlockState state) {
      return state.is(Blocks.SWEET_BERRY_BUSH) ? state.getValue(SweetBerryBushBlock.AGE) : -1;
   }

   private String getBerryAgeDescription(int age) {
      switch (age) {
         case 0:
            return "Planted Berry Bush (Age 0)";
         case 1:
            return "Growing Berry Bush (Age 1)";
         case 2:
            return "Harvestable Berry Bush (Age 2)";
         case 3:
            return "Fully Grown Berry Bush (Age 3)";
         default:
            return "Sweet Berry Bush";
      }
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.mc.player != null) {
         Vec3 playerPos = this.mc.player.getPosition(event.tickDelta);
         Color side = new Color(this.berryColor.get());
         Color outline = new Color(this.berryColor.get());
         Color tracerColorValue = new Color(this.tracerColor.get());
         int renderDistance = this.mc.options.renderDistance().get() * 16;

         for (BlockPos pos : this.berryPositions) {
            if (this.isWithinRenderDistance(playerPos, pos, renderDistance)) {
               BlockState state = this.mc.level.getBlockState(pos);
               int age = this.getBerryAge(state);
               Color ageAdjustedSide;
               Color ageAdjustedOutline;
               switch (age) {
                  case 0:
                     ageAdjustedSide = new Color(side.r / 4, side.g / 4, side.b / 4, side.a);
                     ageAdjustedOutline = new Color(outline.r / 4, outline.g / 4, outline.b / 4, outline.a);
                     break;
                  case 1:
                     ageAdjustedSide = new Color(side.r / 2, side.g / 2, side.b / 2, side.a);
                     ageAdjustedOutline = new Color(outline.r / 2, outline.g / 2, outline.b / 2, outline.a);
                     break;
                  case 2:
                     ageAdjustedSide = side;
                     ageAdjustedOutline = outline;
                     break;
                  case 3:
                     ageAdjustedSide = new Color(
                        Math.min(255, (int)((double)side.r * 1.2)),
                        Math.min(255, (int)((double)side.g * 1.2)),
                        Math.min(255, (int)((double)side.b * 1.2)),
                        side.a
                     );
                     ageAdjustedOutline = new Color(
                        Math.min(255, (int)((double)outline.r * 1.2)),
                        Math.min(255, (int)((double)outline.g * 1.2)),
                        Math.min(255, (int)((double)outline.b * 1.2)),
                        outline.a
                     );
                     break;
                  default:
                     ageAdjustedSide = side;
                     ageAdjustedOutline = outline;
               }

               event.renderer.box(pos, ageAdjustedSide, ageAdjustedOutline, this.berryShapeMode.get(), 0);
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

   private boolean isWithinRenderDistance(Vec3 playerPos, BlockPos blockPos, int renderDistance) {
      double dx = playerPos.x - (double)blockPos.getX() - 0.5;
      double dz = playerPos.z - (double)blockPos.getZ() - 0.5;
      double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
      return horizontalDistance <= (double)renderDistance;
   }
}
