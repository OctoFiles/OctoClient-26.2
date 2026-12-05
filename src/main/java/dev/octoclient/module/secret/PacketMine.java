package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.component.SwingAnimation;

/**
 * Packet mine: starts the break, keeps the progress client-side and only sends
 * the finishing packet after the configured delay. Useful to study how the
 * server counts break time.
 */
public class PacketMine extends Module implements Module.Tickable {
    private final NumberSetting range = new NumberSetting("range",
            "Maximum distance to the clicked block.", 5.0, 1, 8, 0.5);
    private final NumberSetting delay = new NumberSetting("delay",
            "Ticks between start and finish.", 6, 1, 40, 1);
    private final BooleanSetting autoTool = new BooleanSetting("auto-tool",
            "Switches to the right tool first.", true);
    private final BooleanSetting rotate = new BooleanSetting("rotate",
            "Looks at the block.", true);

    private final HotbarSwap swap = new HotbarSwap();
    private BlockPos target;
    private int timer;

    public PacketMine() {
        super("PacketMine", "Splits block breaking into a start and a finish packet.", 'P');
        addSetting(range);
        addSetting(delay);
        addSetting(autoTool);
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
        if (target != null) {
            if (client.level.getBlockState(target).isAir()) {
                target = null;
                timer = 0;
                return;
            }
            if (timer > 0) {
                timer--;
                return;
            }
            if (rotate.isEnabled()) {
                AuraUtil.lookAt(client.player, target);
            }
            client.gameMode.destroyBlock(target);
            client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, false);
            target = null;
            return;
        }
        if (!client.options.keyAttack.isDown() || !(client.hitResult instanceof BlockHitResult hit)) {
            return;
        }
        BlockPos pos = hit.getBlockPos();
        if (client.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)
                > range.getValue() * range.getValue()) {
            return;
        }
        if (autoTool.isEnabled()) {
            swap.ensure(client, stack -> AuraUtil.pathOf(stack).contains("pickaxe"));
        }
        if (rotate.isEnabled()) {
            AuraUtil.lookAt(client.player, pos);
        }
        client.gameMode.startDestroyBlock(pos, hit.getDirection() == null
                ? Direction.UP : hit.getDirection());
        target = pos.immutable();
        timer = Math.max(1, delay.getInt());
    }
}
