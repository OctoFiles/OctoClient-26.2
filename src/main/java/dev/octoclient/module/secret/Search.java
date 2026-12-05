package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.Locale;

/** Searches nearby blocks by name and marks every match. */
public class Search extends Module implements Module.WorldRenderable {
    private final TextSetting block = new TextSetting("block",
            "Block id or part of it, e.g. diamond_ore", "diamond_ore", 48);
    private final NumberSetting range = new NumberSetting("range",
            "Search radius in blocks.", 24, 4, 64, 1);
    private final NumberSetting max = new NumberSetting("max-results",
            "Upper bound for drawn matches.", 32, 1, 128, 1);
    private final BooleanSetting tracers = new BooleanSetting("tracers",
            "Draws a line to the nearest match.", false);
    private final ColorSetting color = new ColorSetting("color", "Match color.", 0xFF55FFFF);

    public Search() {
        super("Search", "Searches for chosen block types and marks them.", 'S');
        addSetting(block);
        addSetting(range);
        addSetting(max);
        addSetting(tracers);
        addSetting(color);
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null || client.level == null) {
            return;
        }
        String needle = block.getValue().toLowerCase(Locale.ROOT).trim();
        if (needle.isEmpty()) {
            return;
        }
        if (needle.contains(":")) {
            needle = needle.substring(needle.indexOf(':') + 1);
        }
        BlockPos center = client.player.blockPosition();
        int r = range.getInt();
        int shown = 0;
        BlockPos nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.getX() - r, center.getY() - r, center.getZ() - r,
                center.getX() + r, center.getY() + r, center.getZ() + r)) {
            String path = BuiltInRegistries.BLOCK.getKey(client.level.getBlockState(pos).getBlock()).getPath();
            if (!path.contains(needle)) {
                continue;
            }
            double distance = client.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = pos.immutable();
            }
            if (shown < max.getInt()) {
                Viz.block(pos, color.getValue(), 1.0f, 35);
                shown++;
            }
        }
        if (nearest == null) {
            Viz.label(client.player.position().add(0, 2.2, 0), "search: none", 0xFFFF7070);
            return;
        }
        int colorValue = color.getValue();
        Viz.label(net.minecraft.world.phys.Vec3.atCenterOf(nearest).add(0, 0.9, 0),
                needle + " · " + Viz.fmt(Math.sqrt(nearestDistance)) + "m", colorValue);
        if (tracers.isEnabled()) {
            GizmoLine.draw(client.player.getEyePosition(), net.minecraft.world.phys.Vec3.atCenterOf(nearest),
                    colorValue);
        }
    }
}
