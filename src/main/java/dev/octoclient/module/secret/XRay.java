package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.List;

/**
 * Makes selected blocks stand out: every matching block is boxed and labelled,
 * including blocks behind other blocks. The scan is limited to loaded chunks.
 */
public class XRay extends Module implements Module.WorldRenderable {
    private final ModeSetting mode = new ModeSetting("mode",
            "Which blocks to highlight.", "Ores", List.of("Ores", "Diamond", "Netherite", "Custom"));
    private final TextSetting custom = new TextSetting("custom",
            "Block id used by the Custom mode.", "emerald_ore", 48);
    private final NumberSetting range = new NumberSetting("range",
            "Search radius in blocks.", 20, 4, 64, 1);
    private final NumberSetting maxResults = new NumberSetting("max-results",
            "Upper bound for drawn blocks.", 64, 1, 256, 1);
    private final BooleanSetting fill = new BooleanSetting("fill",
            "Draw a filled box instead of an outline.", false);
    private final ColorSetting diamondColor = new ColorSetting("diamond-color",
            "Diamond color.", 0xFF55FFFF);
    private final ColorSetting netheriteColor = new ColorSetting("netherite-color",
            "Netherite color.", 0xFFFF55FF);
    private final ColorSetting otherColor = new ColorSetting("other-color",
            "Other ore color.", 0xFFFFD255);

    public XRay() {
        super("XRay", "Highlights selected block types through walls.", 'X');
        addSetting(mode);
        addSetting(custom);
        addSetting(range);
        addSetting(maxResults);
        addSetting(fill);
        addSetting(diamondColor);
        addSetting(netheriteColor);
        addSetting(otherColor);
    }

    private boolean matches(String path) {
        return switch (mode.getValue()) {
            case "Diamond" -> path.equals("diamond_ore") || path.equals("deepslate_diamond_ore");
            case "Netherite" -> path.equals("ancient_debris");
            case "Custom" -> path.contains(custom.getValue().toLowerCase().replace("minecraft:", ""));
            default -> path.endsWith("_ore") || path.equals("ancient_debris");
        };
    }

    private int colorFor(String path) {
        if (path.contains("diamond")) {
            return diamondColor.getValue();
        }
        if (path.equals("ancient_debris") || path.contains("netherite") || path.contains("gold")) {
            return netheriteColor.getValue();
        }
        return otherColor.getValue();
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null || client.level == null) {
            return;
        }
        BlockPos center = client.player.blockPosition();
        int r = range.getInt();
        int shown = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.getX() - r, center.getY() - r, center.getZ() - r,
                center.getX() + r, center.getY() + r, center.getZ() + r)) {
            String path = BuiltInRegistries.BLOCK.getKey(client.level.getBlockState(pos).getBlock()).getPath();
            if (!matches(path)) {
                continue;
            }
            int color = colorFor(path);
            Viz.block(pos, color, 1.2f, fill.isEnabled() ? 90 : 0);
            if (shown < maxResults.getInt()) {
                Viz.label(net.minecraft.world.phys.Vec3.atCenterOf(pos).add(0, 0.6, 0), path, color);
            }
            shown++;
        }
        Viz.label(client.player.position().add(0, 2.2, 0),
                "xray: " + shown + " " + mode.getValue().toLowerCase(), otherColor.getValue());
    }
}
