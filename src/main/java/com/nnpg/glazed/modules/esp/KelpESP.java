package com.nnpg.glazed.modules.esp;

import com.nnpg.glazed.GlazedAddon;
import java.util.HashSet;
import java.util.Set;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.BlockUpdateEvent;
import meteordevelopment.meteorclient.events.world.ChunkDataEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.KelpBlock;
import net.minecraft.world.level.block.KelpPlantBlock;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;

public class KelpESP extends Module {
   private final SettingGroup sgGeneral = this.settings.createGroup("General");
   private final Setting<SettingColor> kelpColor = this.sgGeneral
      .add(new ColorSetting.Builder().name("esp-color").description("Kelp ESP box color").defaultValue(new SettingColor(0, 255, 0, 100)).build());
   private final Setting<ShapeMode> kelpShapeMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("shape-mode"))
                  .description("Kelp ESP box render mode"))
               .defaultValue(ShapeMode.Lines))
            .build()
      );
   private final Setting<Boolean> kelpChat = this.sgGeneral
      .add(new BoolSetting.Builder().name("chat-feedback").description("Announce flagged kelp chunks in chat").defaultValue(Boolean.valueOf(true)).build());
   private final Set<ChunkPos> flaggedKelpChunks = new HashSet<>();

   public KelpESP() {
      super(GlazedAddon.esp, "kelp-esp", "ESP for kelp chunks with suspicious patterns.");
   }

   @Override
   public void onActivate() {
      if (this.mc.level != null) {
         this.flaggedKelpChunks.clear();

         for (ChunkAccess chunk : Utils.chunks()) {
            if (chunk instanceof LevelChunk worldChunk) {
               this.scanChunkForKelp(worldChunk);
            }
         }
      }
   }

   @EventHandler
   private void onChunkLoad(ChunkDataEvent event) {
      this.scanChunkForKelp(event.chunk());
   }

   @EventHandler
   private void onBlockUpdate(BlockUpdateEvent event) {
      BlockPos pos = event.pos;
      if (this.mc.level.getChunk(pos) instanceof LevelChunk worldChunk) {
         this.scanChunkForKelp(worldChunk);
      }
   }

   private void scanChunkForKelp(LevelChunk chunk) {
      ChunkPos cpos = chunk.getPos();
      this.flaggedKelpChunks.remove(cpos);
      int xStart = cpos.getMinBlockX();
      int zStart = cpos.getMinBlockZ();
      int yMin = chunk.getMinY();
      int yMax = yMin + chunk.getHeight();
      int kelpColumns = 0;
      int kelpTopsAt62 = 0;

      for (int x = xStart; x < xStart + 16; x++) {
         for (int z = zStart; z < zStart + 16; z++) {
            int bottom = -1;
            int top = -1;

            for (int y = yMin; y < yMax; y++) {
               Block block = chunk.getBlockState(new BlockPos(x, y, z)).getBlock();
               if (block instanceof KelpBlock || block instanceof KelpPlantBlock) {
                  if (bottom < 0) {
                     bottom = y;
                  }

                  top = y;
               }
            }

            if (bottom >= 0 && top - bottom + 1 >= 8) {
               kelpColumns++;
               if (top == 62) {
                  kelpTopsAt62++;
               }
            }
         }
      }

      if (kelpColumns >= 10 && (double)kelpTopsAt62 / (double)kelpColumns >= 0.6) {
         this.flaggedKelpChunks.add(cpos);
         if (this.kelpChat.get()) {
            this.info("§5[§dkelpEsp§5] §akelpEsp§5: §aChunk " + cpos + " flagged: " + kelpTopsAt62 + "/" + kelpColumns + " kelp tops at Y=62", new Object[0]);
         }
      }
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      Color side = new Color(this.kelpColor.get());
      Color outline = new Color(this.kelpColor.get());

      for (ChunkPos pos : this.flaggedKelpChunks) {
         event.renderer
            .box(
               (double)pos.getMinBlockX(),
               63.0,
               (double)pos.getMinBlockZ(),
               (double)(pos.getMinBlockX() + 16),
               63.0,
               (double)(pos.getMinBlockZ() + 16),
               side,
               outline,
               this.kelpShapeMode.get(),
               0
            );
      }
   }
}
