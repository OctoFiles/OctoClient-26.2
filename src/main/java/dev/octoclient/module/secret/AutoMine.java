package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;
import net.minecraft.world.item.component.SwingAnimation;

/** Mines a chosen block type automatically, nearest block first. */
public class AutoMine extends Module implements Module.Tickable {
    private final TextSetting block = new TextSetting("block",
            "Block id or part of it, e.g. iron_ore", "iron_ore", 48);
    private final NumberSetting range = new NumberSetting("range",
            "Search and mining radius.", 4.0, 1, 6, 0.5);
    private final NumberSetting delay = new NumberSetting("delay",
            "Ticks between mining steps.", 1, 0, 10, 1);
    private final BooleanSetting autoTool = new BooleanSetting("auto-tool",
            "Switches to a matching tool.", true);
    private final BooleanSetting rotate = new BooleanSetting("rotate",
            "Looks at the block being mined.", true);

    private final HotbarSwap swap = new HotbarSwap();
    private int timer;
    private BlockPos current;

    public AutoMine() {
        super("AutoMine", "Mines a selected block type automatically.", 'A');
        addSetting(block);
        addSetting(range);
        addSetting(delay);
        addSetting(autoTool);
        addSetting(rotate);
    }

    @Override
    protected void onDisable() {
        swap.release(Minecraft.getInstance(), false);
        current = null;
        timer = 0;
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null || client.level == null || client.gameMode == null
                || client.gui.screen() != null) {
            return;
        }
        swap.respectManualChoice(client);
        if (timer > 0) {
            timer--;
            return;
        }
        String needle = block.getValue().toLowerCase(Locale.ROOT).replace("minecraft:", "").trim();
        if (needle.isEmpty()) {
            return;
        }
        if (current != null && (client.level.getBlockState(current).isAir()
                || !matches(client, current, needle))) {
            current = null;
        }
        if (current == null) {
            current = find(client, needle);
        }
        if (current == null) {
            return;
        }
        if (autoTool.isEnabled()) {
            swap.ensure(client, stack -> toolScore(stack, client.level
                    .getBlockState(current).getBlock().getDescriptionId()) > 0);
        }
        if (rotate.isEnabled()) {
            AuraUtil.lookAt(client.player, current);
        }
        client.gameMode.continueDestroyBlock(current, Direction.UP);
        client.gameMode.destroyBlock(current);
        client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, false);
        timer = Math.max(0, delay.getInt());
    }

    private BlockPos find(Minecraft client, String needle) {
        BlockPos center = client.player.blockPosition();
        int r = (int) Math.ceil(range.getValue());
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.getX() - r, center.getY() - r, center.getZ() - r,
                center.getX() + r, center.getY() + r, center.getZ() + r)) {
            if (!matches(client, pos, needle)) {
                continue;
            }
            double distance = client.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            if (distance > range.getValue() * range.getValue()) {
                continue;
            }
            if (distance < bestDistance) {
                bestDistance = distance;
                best = pos.immutable();
            }
        }
        return best;
    }

    private static boolean matches(Minecraft client, BlockPos pos, String needle) {
        String path = BuiltInRegistries.BLOCK.getKey(client.level.getBlockState(pos).getBlock()).getPath();
        return path.contains(needle) && !client.level.getBlockState(pos).isAir();
    }

    private static int toolScore(ItemStack stack, String blockName) {
        String tool = AuraUtil.pathOf(stack);
        if (tool.isEmpty()) {
            return 0;
        }
        String lower = blockName.toLowerCase(Locale.ROOT);
        if (lower.contains("stone") || lower.contains("ore") || lower.contains("obsidian")) {
            return tool.contains("pickaxe") ? 2 : 0;
        }
        if (lower.contains("wood") || lower.contains("log") || lower.contains("planks")) {
            return tool.contains("axe") ? 2 : 0;
        }
        if (lower.contains("dirt") || lower.contains("sand") || lower.contains("gravel")) {
            return tool.contains("shovel") ? 2 : 0;
        }
        return 1;
    }
}
