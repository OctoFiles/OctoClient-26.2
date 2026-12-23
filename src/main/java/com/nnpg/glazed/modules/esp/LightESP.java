package com.nnpg.glazed.modules.esp;

import com.nnpg.glazed.GlazedAddon;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

public class LightESP extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgFilter = this.settings.createGroup("Filters");
   private final SettingGroup sgRender = this.settings.createGroup("Render");
   private final Setting<Integer> chunkRadius = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("chunk-radius")
            .description("Radius of chunks to scan around the player.")
            .defaultValue(Integer.valueOf(4))
            .min(1)
            .max(16)
            .sliderMax(16)
            .build()
      );
   private final Setting<Integer> minY = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("min-y")
            .description("Minimum Y level to scan.")
            .defaultValue(Integer.valueOf(-64))
            .min(-64)
            .max(319)
            .sliderMin(-64)
            .sliderMax(319)
            .build()
      );
   private final Setting<Integer> maxY = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("max-y")
            .description("Maximum Y level to scan.")
            .defaultValue(Integer.valueOf(100))
            .min(-64)
            .max(319)
            .sliderMin(-64)
            .sliderMax(319)
            .build()
      );
   private final Setting<Integer> minLightLevel = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("min-light-level")
            .description("Minimum light level to display.")
            .defaultValue(Integer.valueOf(8))
            .min(0)
            .max(15)
            .sliderMax(15)
            .build()
      );
   private final Setting<Boolean> onlySourceBlocks = this.sgFilter
      .add(
         new BoolSetting.Builder()
            .name("only-source-blocks")
            .description("Only show actual light emitting blocks not propagated light thanks claude.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> filterNaturalLight = this.sgFilter
      .add(
         new BoolSetting.Builder()
            .name("filter-natural-light")
            .description("Ignore natural light sources (lava magma etc.).")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Boolean> showTorches = this.sgFilter
      .add(new BoolSetting.Builder().name("show-torches").description("torches and lanterns.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> showGlowstone = this.sgFilter
      .add(new BoolSetting.Builder().name("show-glowstone").description("Show glowstone and sea lanterns.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> showRedstone = this.sgFilter
      .add(new BoolSetting.Builder().name("show-redstone").description("Show redstone lamps and powered blocks.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> showBeacons = this.sgFilter
      .add(new BoolSetting.Builder().name("show-beacons").description("Show beacons and conduits.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> distanceLimit = this.sgGeneral
      .add(new BoolSetting.Builder().name("distance-limit").description("Enable distance-based rendering limit.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Integer> maxDistance = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("max-distance")
            .description("Maximum distance to render lights.")
            .defaultValue(Integer.valueOf(128))
            .min(16)
            .max(512)
            .sliderMax(512)
            .visible(this.distanceLimit::get)
            .build()
      );
   private final Setting<ShapeMode> shapeMode = this.sgRender
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("shape-mode"))
                  .description("How the shapes are rendered."))
               .defaultValue(ShapeMode.Both))
            .build()
      );
   private final Setting<Boolean> thermalColors = this.sgRender
      .add(
         new BoolSetting.Builder()
            .name("thermal-colors")
            .description("Use thermal-style colors based on light level.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<SettingColor> sideColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("side-color")
            .description("Side color (used when thermal colors are off).")
            .defaultValue(new SettingColor(255, 255, 0, 75))
            .visible(() -> !this.thermalColors.get())
            .build()
      );
   private final Setting<SettingColor> lineColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("line-color")
            .description("Line color (used when thermal colors are off).")
            .defaultValue(new SettingColor(255, 255, 0, 255))
            .visible(() -> !this.thermalColors.get())
            .build()
      );
   private final Map<BlockPos, Integer> lightCache = new ConcurrentHashMap<>();
   private long lastScanTime = 0L;
   private static final long SCAN_INTERVAL = 500L;

   public LightESP() {
      super(GlazedAddon.esp, "light-esp", "Improved light source detection");
   }

   @Override
   public void onActivate() {
      this.lightCache.clear();
      this.lastScanTime = 0L;
   }

   @Override
   public void onDeactivate() {
      this.lightCache.clear();
   }

   @EventHandler
   private void onRender3D(Render3DEvent event) {
      if (this.mc.level != null && this.mc.player != null) {
         long currentTime = System.currentTimeMillis();
         if (currentTime - this.lastScanTime >= 500L) {
            this.scanForLights();
            this.lastScanTime = currentTime;
         }

         this.renderCachedLights(event);
      }
   }

   private void scanForLights() {
      if (this.mc.level != null && this.mc.player != null) {
         ChunkPos playerChunkPos = this.mc.player.chunkPosition();
         Map<BlockPos, Integer> newCache = new HashMap<>();
         int radius = this.chunkRadius.get();

         for (int chunkX = playerChunkPos.x() - radius; chunkX <= playerChunkPos.x() + radius; chunkX++) {
            for (int chunkZ = playerChunkPos.z() - radius; chunkZ <= playerChunkPos.z() + radius; chunkZ++) {
               ChunkAccess chunk = this.mc.level.getChunk(chunkX, chunkZ);
               if (chunk != null && chunk.getPersistedStatus().isOrAfter(ChunkStatus.FULL)) {
                  this.scanChunk(chunkX, chunkZ, newCache);
               }
            }
         }

         this.lightCache.clear();
         this.lightCache.putAll(newCache);
      }
   }

   private void scanChunk(int chunkX, int chunkZ, Map<BlockPos, Integer> cache) {
      int startX = chunkX * 16;
      int startZ = chunkZ * 16;

      for (int x = 0; x < 16; x++) {
         for (int z = 0; z < 16; z++) {
            for (int y = this.minY.get(); y <= this.maxY.get(); y++) {
               BlockPos pos = new BlockPos(startX + x, y, startZ + z);
               if (!this.distanceLimit.get()
                  || !(
                     this.mc.player.distanceToSqr((double)pos.getX(), (double)pos.getY(), (double)pos.getZ())
                        > (double)(this.maxDistance.get() * this.maxDistance.get())
                  )) {
                  int blockLight = this.mc.level.getBrightness(LightLayer.BLOCK, pos);
                  int skyLight = this.mc.level.getBrightness(LightLayer.SKY, pos);
                  if (blockLight >= this.minLightLevel.get() && blockLight > skyLight) {
                     BlockState state = this.mc.level.getBlockState(pos);
                     Block block = state.getBlock();
                     if ((!this.onlySourceBlocks.get() || this.isLightSourceBlock(block, state)) && this.passesFilters(block)) {
                        cache.put(pos, blockLight);
                     }
                  }
               }
            }
         }
      }
   }

   private boolean isLightSourceBlock(Block block, BlockState state) {
      int luminance = state.getLightEmission();
      return luminance > 0;
   }

   private boolean passesFilters(Block block) {
      if (!this.filterNaturalLight.get() || block != Blocks.LAVA && block != Blocks.MAGMA_BLOCK && block != Blocks.FIRE && block != Blocks.SOUL_FIRE) {
         if (this.showTorches.get()
            || block != Blocks.TORCH
               && block != Blocks.WALL_TORCH
               && block != Blocks.SOUL_TORCH
               && block != Blocks.SOUL_WALL_TORCH
               && block != Blocks.LANTERN
               && block != Blocks.SOUL_LANTERN) {
            if (this.showGlowstone.get() || block != Blocks.GLOWSTONE && block != Blocks.SEA_LANTERN && block != Blocks.SHROOMLIGHT) {
               return this.showRedstone.get() || block != Blocks.REDSTONE_LAMP && block != Blocks.REDSTONE_TORCH && block != Blocks.REDSTONE_WALL_TORCH
                  ? this.showBeacons.get() || block != Blocks.BEACON && block != Blocks.CONDUIT
                  : false;
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private void renderCachedLights(Render3DEvent event) {
      for (Entry<BlockPos, Integer> entry : this.lightCache.entrySet()) {
         BlockPos pos = entry.getKey();
         int lightLevel = entry.getValue();
         SettingColor sColor;
         SettingColor lColor;
         if (this.thermalColors.get()) {
            float[] thermal = this.getThermalColor(lightLevel);
            sColor = new SettingColor((int)(thermal[0] * 255.0F), (int)(thermal[1] * 255.0F), (int)(thermal[2] * 255.0F), (int)(thermal[3] * 255.0F));
            lColor = new SettingColor((int)(thermal[0] * 255.0F), (int)(thermal[1] * 255.0F), (int)(thermal[2] * 255.0F), 255);
         } else {
            sColor = this.sideColor.get();
            lColor = this.lineColor.get();
         }

         event.renderer.box(pos, sColor, lColor, this.shapeMode.get(), 0);
      }
   }

   private float[] getThermalColor(int lightLevel) {
      float[] color = new float[4];
      float normalized = (float)lightLevel / 15.0F;
      color[3] = 0.3F + normalized * 0.7F;
      if (lightLevel <= 5) {
         float t = (float)lightLevel / 5.0F;
         color[0] = 0.0F + t * 0.2F;
         color[1] = 0.0F + t * 0.4F;
         color[2] = 0.4F + t * 0.6F;
      } else if (lightLevel <= 9) {
         float t = (float)(lightLevel - 5) / 4.0F;
         color[0] = 0.2F + t * 0.8F;
         color[1] = 0.4F + t * 0.6F;
         color[2] = 1.0F - t * 0.8F;
      } else if (lightLevel <= 12) {
         float t = (float)(lightLevel - 9) / 3.0F;
         color[0] = 1.0F;
         color[1] = 1.0F - t * 0.5F;
         color[2] = 0.2F - t * 0.2F;
      } else {
         float t = (float)(lightLevel - 12) / 3.0F;
         color[0] = 1.0F;
         color[1] = 0.5F + t * 0.5F;
         color[2] = 0.0F + t * 1.0F;
         color[3] = 0.8F + t * 0.2F;
      }

      return color;
   }
}
