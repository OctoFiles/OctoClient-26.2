package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import net.minecraft.world.item.component.SwingAnimation;

/**
 * Watches the own bobber: a sharp downward movement is the bite, then the rod
 * is reeled in and optionally cast again.
 */
public class AutoFish extends Module implements Module.Tickable {
    private final NumberSetting delay = new NumberSetting("delay",
            "Ticks between reel-in and recast.", 10, 2, 60, 1);
    private final BooleanSetting recast = new BooleanSetting("recast",
            "Casts the rod again after reeling in.", true);
    private final NumberSetting bobberRange = new NumberSetting("bobber-range",
            "Maximum distance to the own bobber.", 8.0, 2, 24, 0.5);

    private int timer;
    private boolean waitingToRecast;

    public AutoFish() {
        super("AutoFish", "Detects bites and handles the fishing rod.", 'F');
        addSetting(delay);
        addSetting(recast);
        addSetting(bobberRange);
    }

    @Override
    protected void onDisable() {
        timer = 0;
        waitingToRecast = false;
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null || client.level == null || client.gameMode == null
                || client.gui.screen() != null) {
            return;
        }
        ItemStack main = client.player.getMainHandItem();
        ItemStack off = client.player.getOffhandItem();
        InteractionHand hand;
        if (main.is(net.minecraft.world.item.Items.FISHING_ROD)) {
            hand = InteractionHand.MAIN_HAND;
        } else if (off.is(net.minecraft.world.item.Items.FISHING_ROD)) {
            hand = InteractionHand.OFF_HAND;
        } else {
            return;
        }
        if (timer > 0) {
            timer--;
            if (timer == 0 && waitingToRecast && recast.isEnabled()) {
                client.gameMode.useItem(client.player, hand);
                client.player.swing(hand, false);
                waitingToRecast = false;
            }
            return;
        }
        for (FishingHook hook : client.level.getEntitiesOfClass(FishingHook.class,
                client.player.getBoundingBox().inflate(bobberRange.getValue()))) {
            if (hook.getOwner() != client.player) {
                continue;
            }
            double vy = hook.getDeltaMovement().y;
            boolean biting = vy < -0.04;
            if (biting) {
                client.gameMode.useItem(client.player, hand);
                client.player.swing(hand, false);
                timer = Math.max(1, delay.getInt());
                waitingToRecast = true;
                return;
            }
        }
    }
}
