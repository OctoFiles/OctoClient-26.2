package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.component.SwingAnimation;

/** Harvests mature crops and optionally replants them. */
public class AutoFarm extends Module implements Module.Tickable {
    private final NumberSetting range = new NumberSetting("range",
            "Farm radius.", 4.0, 1, 8, 0.5);
    private final NumberSetting delay = new NumberSetting("delay",
            "Ticks between actions.", 2, 0, 20, 1);
    private final BooleanSetting harvest = new BooleanSetting("harvest",
            "Harvests mature crops.", true);
    private final BooleanSetting replant = new BooleanSetting("replant",
            "Plants a seed on empty farmland.", true);
    private final BooleanSetting rotate = new BooleanSetting("rotate",
            "Looks at the crop being harvested.", true);

    private final HotbarSwap swap = new HotbarSwap();
    private int timer;
    private BlockPos target;
    private boolean planting;

    public AutoFarm() {
        super("AutoFarm", "Harvests and replants crops automatically.", 'F');
        addSetting(range);
        addSetting(delay);
        addSetting(harvest);
        addSetting(replant);
        addSetting(rotate);
    }

    @Override
    protected void onDisable() {
        swap.release(Minecraft.getInstance(), false);
        target = null;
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
        if (planting && target != null) {
            if (swap.ensure(client, AutoFarm::isSeed)) {
                AuraUtil.lookAt(client.player, target);
                AuraUtil.useOn(client, target);
                client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, false);
            }
            planting = false;
            target = null;
            timer = Math.max(0, delay.getInt());
            return;
        }
        target = find(client);
        if (target == null) {
            return;
        }
        if (rotate.isEnabled()) {
            AuraUtil.lookAt(client.player, target);
        }
        client.gameMode.destroyBlock(target);
        client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, false);
        if (replant.isEnabled() && client.player.getInventory().countItem(Items.WHEAT_SEEDS) > 0) {
            planting = true;
            target = target.below();
        } else {
            target = null;
        }
        timer = Math.max(0, delay.getInt());
    }

    private BlockPos find(Minecraft client) {
        BlockPos center = client.player.blockPosition();
        int r = (int) Math.ceil(range.getValue());
        for (BlockPos pos : BlockPos.betweenClosed(center.getX() - r, center.getY() - 2, center.getZ() - r,
                center.getX() + r, center.getY() + 2, center.getZ() + r)) {
            BlockState state = client.level.getBlockState(pos);
            if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
                return pos.immutable();
            }
        }
        return null;
    }

    private static boolean isSeed(ItemStack stack) {
        return stack.is(Items.WHEAT_SEEDS) || stack.is(Items.CARROT) || stack.is(Items.POTATO)
                || stack.is(Items.BEETROOT_SEEDS);
    }
}
