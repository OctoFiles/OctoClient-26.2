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
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

public class BeehiveESP extends Module {
   private final SettingGroup sgGeneral = this.settings.createGroup("General");
   private final Setting<SettingColor> beehiveColor = this.sgGeneral
      .add(new ColorSetting.Builder().name("beehive-color").description("Full beehive box color").defaultValue(new SettingColor(255, 215, 0, 100)).build());
   private final Setting<ShapeMode> beehiveShapeMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("shape-mode")).description("Beehive box render mode"))
               .defaultValue(ShapeMode.Both))
            .build()
      );
   private final Setting<Boolean> tracers = this.sgGeneral
      .add(new BoolSetting.Builder().name("tracers").description("Draw tracers to full beehives").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<SettingColor> tracerColor = this.sgGeneral
      .add(
         new ColorSetting.Builder()
            .name("tracer-color")
            .description("Beehive tracer color")
            .defaultValue(new SettingColor(255, 215, 0, 200))
            .visible(this.tracers::get)
            .build()
      );
   private final Setting<Boolean> beehiveChat = this.sgGeneral
      .add(new BoolSetting.Builder().name("chat-feedback").description("Announce full beehives in chat").defaultValue(Boolean.valueOf(true)).build());
   private final SettingGroup sgFiltering = this.settings.createGroup("Honey Levels");
   private final Setting<Boolean> includeLevel0 = this.sgFiltering
      .add(new BoolSetting.Builder().name("level-0").description("Include empty beehives (0% honey)").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<Boolean> includeLevel1 = this.sgFiltering
      .add(new BoolSetting.Builder().name("level-1").description("Include beehives with 20% honey").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<Boolean> includeLevel2 = this.sgFiltering
      .add(new BoolSetting.Builder().name("level-2").description("Include beehives with 40% honey").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<Boolean> includeLevel3 = this.sgFiltering
      .add(new BoolSetting.Builder().name("level-3").description("Include beehives with 60% honey").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<Boolean> includeLevel4 = this.sgFiltering
      .add(new BoolSetting.Builder().name("level-4").description("Include beehives with 80% honey").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<Boolean> includeLevel5 = this.sgFiltering
      .add(
         new BoolSetting.Builder().name("level-5").description("Include full beehives (100% honey - harvestable)").defaultValue(Boolean.valueOf(true)).build()
      );
   private final SettingGroup sgHiveTypes = this.settings.createGroup("Hive Types");
   private final Setting<Boolean> includeBeehives = this.sgHiveTypes
      .add(new BoolSetting.Builder().name("beehives").description("Include crafted beehives").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> includeBeeNests = this.sgHiveTypes
      .add(new BoolSetting.Builder().name("bee-nests").description("Include natural bee nests").defaultValue(Boolean.valueOf(true)).build());
   private final SettingGroup sgRange = this.settings.createGroup("Range");
   private final Setting<Integer> minY = this.sgRange
      .add(
         new IntSetting.Builder()
            .name("min-y")
            .description("Minimum Y level to scan for beehives")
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
            .description("Maximum Y level to scan for beehives")
            .defaultValue(Integer.valueOf(200))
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
   private final Set<BlockPos> beehivePositions = ConcurrentHashMap.newKeySet();
   private ExecutorService threadPool;

   public BeehiveESP() {
      super(GlazedAddon.esp, "beehive-esp", "ESP for beehives and bee nests when full of honey with threading and tracer support.");
   }

   @Override
   public void onActivate() {
      if (this.mc.level != null) {
         if (this.useThreading.get()) {
            this.threadPool = Executors.newFixedThreadPool(this.threadPoolSize.get());
         }

         this.beehivePositions.clear();
         if (this.useThreading.get()) {
            for (ChunkAccess chunk : Utils.chunks()) {
               if (chunk instanceof LevelChunk worldChunk) {
                  this.threadPool.submit(() -> this.scanChunkForBeehives(worldChunk));
               }
            }
         } else {
            for (ChunkAccess chunkx : Utils.chunks()) {
               if (chunkx instanceof LevelChunk worldChunk) {
                  this.scanChunkForBeehives(worldChunk);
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

      this.beehivePositions.clear();
   }

   @EventHandler
   private void onChunkLoad(ChunkDataEvent event) {
      if (this.useThreading.get() && this.threadPool != null && !this.threadPool.isShutdown()) {
         this.threadPool.submit(() -> this.scanChunkForBeehives(event.chunk()));
      } else {
         this.scanChunkForBeehives(event.chunk());
      }
   }

   @EventHandler
   private void onBlockUpdate(BlockUpdateEvent event) {
      BlockPos pos = event.pos;
      BlockState state = event.newState;
      Runnable updateTask = () -> {
         boolean isBeehive = this.isValidBeehive(state, pos.getY());
         if (isBeehive) {
            boolean wasAdded = this.beehivePositions.add(pos);
            if (wasAdded && this.beehiveChat.get() && (!this.useThreading.get() || !this.limitChatSpam.get())) {
               int honeyLevel = this.getHoneyLevel(state);
               String hiveType = this.getHiveTypeName(state);
               String honeyDescription = this.getHoneyLevelDescription(honeyLevel);
               this.info("§e[§6Beehive ESP§e] §6" + hiveType + " " + honeyDescription + " at " + pos.toShortString(), new Object[0]);
            }
         } else {
            this.beehivePositions.remove(pos);
         }
      };
      if (this.useThreading.get() && this.threadPool != null && !this.threadPool.isShutdown()) {
         this.threadPool.submit(updateTask);
      } else {
         updateTask.run();
      }
   }

   private void scanChunkForBeehives(LevelChunk chunk) {
      ChunkPos cpos = chunk.getPos();
      int xStart = cpos.getMinBlockX();
      int zStart = cpos.getMinBlockZ();
      int yMin = Math.max(chunk.getMinY(), this.minY.get());
      int yMax = Math.min(chunk.getMinY() + chunk.getHeight(), this.maxY.get());
      Set<BlockPos> chunkBeehives = new HashSet<>();
      int foundCount = 0;

      for (int x = xStart; x < xStart + 16; x++) {
         for (int z = zStart; z < zStart + 16; z++) {
            for (int y = yMin; y < yMax; y++) {
               BlockPos pos = new BlockPos(x, y, z);
               BlockState state = chunk.getBlockState(pos);
               if (this.isValidBeehive(state, y)) {
                  chunkBeehives.add(pos);
                  foundCount++;
               }
            }
         }
      }

      this.beehivePositions.removeIf(posx -> {
         ChunkPos blockChunk = new ChunkPos(posx.getX() >> 4, posx.getZ() >> 4);
         return blockChunk.equals(cpos) && !chunkBeehives.contains(posx);
      });
      int newBlocks = 0;

      for (BlockPos pos : chunkBeehives) {
         if (this.beehivePositions.add(pos)) {
            newBlocks++;
         }
      }

      if (this.beehiveChat.get() && foundCount > 0) {
         if (this.useThreading.get() && this.limitChatSpam.get()) {
            if (newBlocks > 0) {
               this.info("§e[§6Beehive ESP§e] §6Chunk " + cpos.x() + "," + cpos.z() + "§e: §6" + newBlocks + " new beehives found", new Object[0]);
            }
         } else {
            for (BlockPos posx : chunkBeehives) {
               if (!this.beehivePositions.contains(posx)) {
                  BlockState state = chunk.getBlockState(posx);
                  int honeyLevel = this.getHoneyLevel(state);
                  String hiveType = this.getHiveTypeName(state);
                  String honeyDescription = this.getHoneyLevelDescription(honeyLevel);
                  this.info("§e[§6Beehive ESP§e] §6" + hiveType + " " + honeyDescription + " at " + posx.toShortString(), new Object[0]);
               }
            }
         }
      }
   }

   private boolean isValidBeehive(BlockState state, int y) {
      if (y >= this.minY.get() && y <= this.maxY.get()) {
         boolean isBeehive = this.includeBeehives.get() && state.is(Blocks.BEEHIVE);
         boolean isBeeNest = this.includeBeeNests.get() && state.is(Blocks.BEE_NEST);
         if (!isBeehive && !isBeeNest) {
            return false;
         } else {
            int honeyLevel = this.getHoneyLevel(state);
            if (this.includeLevel0.get() && honeyLevel == 0) {
               return true;
            } else if (this.includeLevel1.get() && honeyLevel == 1) {
               return true;
            } else if (this.includeLevel2.get() && honeyLevel == 2) {
               return true;
            } else if (this.includeLevel3.get() && honeyLevel == 3) {
               return true;
            } else {
               return this.includeLevel4.get() && honeyLevel == 4 ? true : this.includeLevel5.get() && honeyLevel == 5;
            }
         }
      } else {
         return false;
      }
   }

   private int getHoneyLevel(BlockState state) {
      return !state.is(Blocks.BEEHIVE) && !state.is(Blocks.BEE_NEST) ? -1 : state.getValue(BeehiveBlock.HONEY_LEVEL);
   }

   private String getHiveTypeName(BlockState state) {
      if (state.is(Blocks.BEEHIVE)) {
         return "Beehive";
      } else {
         return state.is(Blocks.BEE_NEST) ? "Bee Nest" : "Hive";
      }
   }

   private String getHoneyLevelDescription(int honeyLevel) {
      switch (honeyLevel) {
         case 0:
            return "(Empty - 0%)";
         case 1:
            return "(20% Honey)";
         case 2:
            return "(40% Honey)";
         case 3:
            return "(60% Honey)";
         case 4:
            return "(80% Honey)";
         case 5:
            return "(Full - 100% - HARVESTABLE)";
         default:
            return "(Unknown Level)";
      }
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.mc.player != null) {
         Vec3 playerPos = this.mc.player.getPosition(event.tickDelta);
         Color side = new Color(this.beehiveColor.get());
         Color outline = new Color(this.beehiveColor.get());
         Color tracerColorValue = new Color(this.tracerColor.get());
         int renderDistance = this.mc.options.renderDistance().get() * 16;

         for (BlockPos pos : this.beehivePositions) {
            if (this.isWithinRenderDistance(playerPos, pos, renderDistance)) {
               BlockState state = this.mc.level.getBlockState(pos);
               int honeyLevel = this.getHoneyLevel(state);
               float intensity = (float)(honeyLevel + 1) / 6.0F;
               Color levelAdjustedSide;
               Color levelAdjustedOutline;
               switch (honeyLevel) {
                  case 0:
                     levelAdjustedSide = new Color((int)((float)side.r * 0.2F), (int)((float)side.g * 0.2F), (int)((float)side.b * 0.2F), side.a);
                     levelAdjustedOutline = new Color((int)((float)outline.r * 0.2F), (int)((float)outline.g * 0.2F), (int)((float)outline.b * 0.2F), outline.a);
                     break;
                  case 1:
                     levelAdjustedSide = new Color((int)((float)side.r * 0.4F), (int)((float)side.g * 0.4F), (int)((float)side.b * 0.4F), side.a);
                     levelAdjustedOutline = new Color((int)((float)outline.r * 0.4F), (int)((float)outline.g * 0.4F), (int)((float)outline.b * 0.4F), outline.a);
                     break;
                  case 2:
                     levelAdjustedSide = new Color((int)((float)side.r * 0.6F), (int)((float)side.g * 0.6F), (int)((float)side.b * 0.6F), side.a);
                     levelAdjustedOutline = new Color((int)((float)outline.r * 0.6F), (int)((float)outline.g * 0.6F), (int)((float)outline.b * 0.6F), outline.a);
                     break;
                  case 3:
                     levelAdjustedSide = new Color((int)((float)side.r * 0.8F), (int)((float)side.g * 0.8F), (int)((float)side.b * 0.8F), side.a);
                     levelAdjustedOutline = new Color((int)((float)outline.r * 0.8F), (int)((float)outline.g * 0.8F), (int)((float)outline.b * 0.8F), outline.a);
                     break;
                  case 4:
                     levelAdjustedSide = side;
                     levelAdjustedOutline = outline;
                     break;
                  case 5:
                     levelAdjustedSide = new Color(
                        Math.min(255, (int)((float)side.r * 1.3F)),
                        Math.min(255, (int)((float)side.g * 1.3F)),
                        Math.min(255, (int)((float)side.b * 1.1F)),
                        side.a
                     );
                     levelAdjustedOutline = new Color(
                        Math.min(255, (int)((float)outline.r * 1.3F)),
                        Math.min(255, (int)((float)outline.g * 1.3F)),
                        Math.min(255, (int)((float)outline.b * 1.1F)),
                        outline.a
                     );
                     break;
                  default:
                     levelAdjustedSide = side;
                     levelAdjustedOutline = outline;
               }

               event.renderer.box(pos, levelAdjustedSide, levelAdjustedOutline, this.beehiveShapeMode.get(), 0);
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
