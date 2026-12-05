package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import net.minecraft.world.item.component.SwingAnimation;

/**
 * Switches to the mace when a hit from above is actually possible, and hands
 * the hotbar slot back afterwards.
 */
public class MaceSwap extends Module implements Module.Tickable {
    private final ModeSetting mode = new ModeSetting("mode",
            "Which item to select.", "Auto", List.of("Auto", "Mace", "Wind Charge"));
    private final NumberSetting range = new NumberSetting("range",
            "Maximum target distance for a swap.", 4.5, 0, 8, 0.1);
    private final NumberSetting minFall = new NumberSetting("min-fall",
            "Minimum fall distance before switching to the mace.", 1.5, 0, 10, 0.1);
    private final BooleanSetting swapBack = new BooleanSetting("swap-back",
            "Restores the previous slot when no swap is needed.", true);
    private final BooleanSetting attack = new BooleanSetting("attack",
            "Attacks once the mace is held and the fall is high enough.", true);
    private final NumberSetting delay = new NumberSetting("delay",
            "Ticks between attacks.", 6, 0, 20, 1);

    private final HotbarSwap swap = new HotbarSwap();
    private int timer;

    public MaceSwap() {
        super("MaceSwap", "Swaps between mace, wind charges and your weapon.", 'S');
        addSetting(mode);
        addSetting(range);
        addSetting(minFall);
        addSetting(swapBack);
        addSetting(attack);
        addSetting(delay);
        requiresItem("mace");
        requiresItem("wind_charge");
    }

    @Override
    protected void onDisable() {
        swap.release(Minecraft.getInstance(), swapBack.isEnabled());
        timer = 0;
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null || client.level == null || client.gameMode == null) {
            return;
        }
        swap.respectManualChoice(client);
        LivingEntity target = MaceTarget.lockedTarget(client);
        if (target == null) {
            target = AuraUtil.target(client, range.getValue(), "Players", true, true);
        }
        if (target == null) {
            if (swapBack.isEnabled()) {
                swap.release(client, true);
            }
            timer = 0;
            return;
        }
        double fall = client.player.fallDistance;
        String wanted = mode.getValue();
        if (wanted.equals("Auto")) {
            wanted = fall >= minFall.getValue() ? "Mace" : "Wind Charge";
        }
        if (wanted.equals("Mace")) {
            swap.ensure(client, stack -> AuraUtil.pathOf(stack).equals("mace"));
        } else {
            swap.ensure(client, net.minecraft.world.item.Items.WIND_CHARGE);
        }
        if (!attack.isEnabled() || timer > 0) {
            if (timer > 0) {
                timer--;
            }
            return;
        }
        ItemStack held = client.player.getMainHandItem();
        if (AuraUtil.pathOf(held).equals("mace") && fall >= minFall.getValue()) {
            AuraUtil.lookAt(client.player, target);
            client.gameMode.attack(client.player, target);
            client.player.swing(InteractionHand.MAIN_HAND, false);
            timer = Math.max(1, delay.getInt());
        } else if (held.is(net.minecraft.world.item.Items.WIND_CHARGE)) {
            AuraUtil.lookAt(client.player, target.getBoundingBox().getCenter().add(0, 0.6, 0));
            client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
            client.player.swing(InteractionHand.MAIN_HAND, false);
            timer = Math.max(1, delay.getInt());
        }
    }
}
