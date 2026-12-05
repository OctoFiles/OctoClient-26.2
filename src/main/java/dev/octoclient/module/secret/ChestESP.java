package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;
import java.util.List;

/** Chest-focused ESP: only containers with an inventory, coloured by kind. */
public class ChestESP extends Module implements Module.WorldRenderable {
    private final NumberSetting range = new NumberSetting("range",
            "Horizontal range in chunks.", 6, 1, 12, 1);
    private final NumberSetting fill = new NumberSetting("fill",
            "Fill opacity.", 30, 0, 100, 1);
    private final BooleanSetting tracers = new BooleanSetting("tracers",
            "Draws a line to each container.", false);
    private final ColorSetting chestColor = new ColorSetting("chest-color", "Chest color.", 0xFFFFA000);
    private final ColorSetting enderColor = new ColorSetting("ender-color", "Ender chest color.", 0xFF7800FF);
    private final ColorSetting shulkerColor = new ColorSetting("shulker-color", "Shulker color.", 0xFFDA70D6);
    private final ColorSetting barrelColor = new ColorSetting("barrel-color", "Barrel color.", 0xFFB8860B);

    private long cacheTime;
    private List<BlockPos> cache = List.of();

    private record Marker(BlockPos pos, int color) {
    }

    private List<Marker> markers = List.of();

    public ChestESP() {
        super("ChestESP", "Marks chests and other containers.", 'C');
        addSetting(range);
        addSetting(fill);
        addSetting(tracers);
        addSetting(chestColor);
        addSetting(enderColor);
        addSetting(shulkerColor);
        addSetting(barrelColor);
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null || client.level == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - cacheTime > 500L) {
            cacheTime = now;
            markers = scan(client);
        }
        int fillAlpha = (int) Math.round(fill.getValue() / 100.0 * 255);
        for (Marker marker : markers) {
            Viz.block(marker.pos(), marker.color(), 1.2f, fillAlpha);
            if (tracers.isEnabled()) {
                GizmoLine.draw(client.player.getEyePosition(),
                        net.minecraft.world.phys.Vec3.atCenterOf(marker.pos()), marker.color());
            }
        }
    }

    private List<Marker> scan(Minecraft client) {
        List<Marker> found = new ArrayList<>();
        int radius = Math.min(range.getInt(), client.options.renderDistance().get());
        int cx0 = client.player.chunkPosition().x();
        int cz0 = client.player.chunkPosition().z();
        for (int cx = cx0 - radius; cx <= cx0 + radius; cx++) {
            for (int cz = cz0 - radius; cz <= cz0 + radius; cz++) {
                LevelChunk chunk = client.level.getChunk(cx, cz);
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    int color = switch (blockEntity) {
                        case EnderChestBlockEntity ignored -> enderColor.getValue();
                        case ShulkerBoxBlockEntity ignored -> shulkerColor.getValue();
                        case BarrelBlockEntity ignored -> barrelColor.getValue();
                        case ChestBlockEntity ignored -> chestColor.getValue();
                        default -> 0;
                    };
                    if (color != 0) {
                        found.add(new Marker(blockEntity.getBlockPos(), color));
                    }
                }
            }
        }
        return found;
    }
}
