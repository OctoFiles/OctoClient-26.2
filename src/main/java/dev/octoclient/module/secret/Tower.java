package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;

/** Vertical building: places a block below the player while jumping. */
public class Tower extends Module implements Module.Tickable {
    private final NumberSetting delay = new NumberSetting("delay",
            "Ticks between placements.", 1, 0, 10, 1);
    private final BooleanSetting autoJump = new BooleanSetting("auto-jump",
            "Jumps automatically while the use key is held.", true);
    private final BooleanSetting rotate = new BooleanSetting("rotate",
            "Looks straight down while placing.", false);
    private final BooleanSetting onlyOnGround = new BooleanSetting("only-on-ground",
            "Only places while standing.", false);

    private final HotbarSwap swap = new HotbarSwap();
    private int timer;
    private boolean jumped;

    public Tower() {
        super("Tower", "Builds a tower straight up.", 'T');
        addSetting(delay);
        addSetting(autoJump);
        addSetting(rotate);
        addSetting(onlyOnGround);
    }

    @Override
    protected void onDisable() {
        swap.release(Minecraft.getInstance(), false);
        timer = 0;
        jumped = false;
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
        boolean jumping = client.player.getDeltaMovement().y > 0.0 || !client.player.onGround();
        boolean place = client.options.keyUse.isDown() || (autoJump.isEnabled() && jumping);
        if (!place) {
            jumped = false;
            return;
        }
        if (onlyOnGround.isEnabled() && !client.player.onGround()) {
            return;
        }
        if (autoJump.isEnabled() && client.player.onGround() && !jumped) {
            client.player.setDeltaMovement(client.player.getDeltaMovement().x, 0.42,
                    client.player.getDeltaMovement().z);
            jumped = true;
        }
        boolean holdingBlock = swap.ensure(client, stack -> stack.getItem() instanceof BlockItem);
        if (!holdingBlock) {
            return;
        }
        BlockPos feet = client.player.blockPosition();
        BlockPos target = feet.below();
        if (!AuraUtil.replaceable(client.level, target)) {
            // Standing on the freshly placed block: the next one goes below it.
            target = feet.below(2);
        }
        if (!AuraUtil.replaceable(client.level, target)) {
            return;
        }
        if (rotate.isEnabled()) {
            client.player.setXRot(90f);
            client.player.setYRot(0f);
        }
        boolean placed = AuraUtil.placeOn(client, target, Direction.UP);
        if (placed) {
            ItemStack held = client.player.getMainHandItem();
            client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, false);
            timer = Math.max(0, delay.getInt());
        }
    }
}
