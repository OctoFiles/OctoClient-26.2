package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

public class ChestESP extends Module implements Module.WorldRenderable {
   private final NumberSetting range = new NumberSetting("range", "Horizontal range in chunks.", 6.0, 1.0, 12.0, 1.0);
   private final NumberSetting fill = new NumberSetting("fill", "Fill opacity.", 30.0, 0.0, 100.0, 1.0);
   private final BooleanSetting tracers = new BooleanSetting("tracers", "Draws a line to each container.", false);
   private final ColorSetting chestColor = new ColorSetting("chest-color", "Chest color.", -24576);
   private final ColorSetting enderColor = new ColorSetting("ender-color", "Ender chest color.", -8912641);
   private final ColorSetting shulkerColor = new ColorSetting("shulker-color", "Shulker color.", -2461482);
   private final ColorSetting barrelColor = new ColorSetting("barrel-color", "Barrel color.", -4684277);
   private long cacheTime;
   private List<BlockPos> cache = List.of();
   private List<ChestESP.Marker> markers = List.of();

   public ChestESP() {
      super("ChestESP", "Marks chests and other containers.", 'C');
      this.addSetting(this.range);
      this.addSetting(this.fill);
      this.addSetting(this.tracers);
      this.addSetting(this.chestColor);
      this.addSetting(this.enderColor);
      this.addSetting(this.shulkerColor);
      this.addSetting(this.barrelColor);
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null && client.level != null) {
         long now = System.currentTimeMillis();
         if (now - this.cacheTime > 500L) {
            this.cacheTime = now;
            this.markers = this.scan(client);
         }

         int fillAlpha = (int)Math.round(this.fill.getValue() / 100.0 * 255.0);

         for (ChestESP.Marker marker : this.markers) {
            Viz.block(marker.pos(), marker.color(), 1.2F, fillAlpha);
            if (this.tracers.isEnabled()) {
               GizmoLine.draw(client.player.getEyePosition(), Vec3.atCenterOf(marker.pos()), marker.color());
            }
         }
      }
   }

   private List<ChestESP.Marker> scan(Minecraft client) {
      List<ChestESP.Marker> found = new ArrayList<>();
      int radius = Math.min(this.range.getInt(), client.options.renderDistance().get());
      int cx0 = client.player.chunkPosition().x();
      int cz0 = client.player.chunkPosition().z();

      for (int cx = cx0 - radius; cx <= cx0 + radius; cx++) {
         for (int cz = cz0 - radius; cz <= cz0 + radius; cz++) {
            LevelChunk chunk = client.level.getChunk(cx, cz);

            for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
               Objects.requireNonNull(blockEntity);

               int color = switch (blockEntity) {
                  case EnderChestBlockEntity ignored -> this.enderColor.getValue();
                  case ShulkerBoxBlockEntity ignoredx -> this.shulkerColor.getValue();
                  case BarrelBlockEntity ignoredxx -> this.barrelColor.getValue();
                  case ChestBlockEntity ignoredxxx -> this.chestColor.getValue();
                  default -> 0;
               };
               if (color != 0) {
                  found.add(new ChestESP.Marker(blockEntity.getBlockPos(), color));
               }
            }
         }
      }

      return found;
   }

   private static record Marker(BlockPos pos, int color) {
   }
}
