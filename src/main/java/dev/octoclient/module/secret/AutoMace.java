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
 * Mace helper: recognises the situations in which the mace is the right weapon
 * (target below, enough fall distance) and performs the attack.
 */
public class AutoMace extends Module implements Module.Tickable {
    private final ModeSetting targets = new ModeSetting("targets",
            "Which entities to attack.", "Players", List.of("Players", "Mobs", "All"));
    private final ModeSetting mode = new ModeSetting("mode",
            "Stay on the ground or jump before the attack.", "Ground", List.of("Ground", "Jump"));
    private final NumberSetting range = new NumberSetting("range",
            "Maximum attack distance.", 4.5, 0, 6, 0.1);
    private final NumberSetting minFall = new NumberSetting("min-fall",
            "Minimum fall distance for a mace hit.", 1.5, 0, 10, 0.1);
    private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch",
            "Switches to the mace automatically.", true);
    private final BooleanSetting swapBack = new BooleanSetting("swap-back",
            "Restores your hotbar slot afterwards.", true);
    private final BooleanSetting rotate = new BooleanSetting("rotate",
            "Looks at the target before hitting.", true);
    private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends",
            "Never attacks friends.", true);
    private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative",
            "Ignores creative players.", true);
    private final NumberSetting delay = new NumberSetting("delay",
            "Ticks between attacks.", 8, 0, 20, 1);

    private final HotbarSwap swap = new HotbarSwap();
    private int timer;

    public AutoMace() {
        super("AutoMace", "Recognises when the mace is the right weapon.", 'A');
        addSetting(targets);
        addSetting(mode);
        addSetting(range);
        addSetting(minFall);
        addSetting(autoSwitch);
        addSetting(swapBack);
        addSetting(rotate);
        addSetting(ignoreFriends);
        addSetting(ignoreCreative);
        addSetting(delay);
        requiresItem("mace");
    }

    @Override
    protected void onDisable() {
        swap.release(Minecraft.getInstance(), swapBack.isEnabled());
        timer = 0;
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null || client.level == null || client.gameMode == null
                || client.gui.screen() != null) {
            return;
        }
        swap.respectManualChoice(client);
        LivingEntity target = MaceTarget.lockedTarget(client);
        if (target == null) {
            target = AuraUtil.target(client, range.getValue(), targets.getValue(),
                    ignoreFriends.isEnabled(), ignoreCreative.isEnabled());
        }
        if (target == null) {
            return;
        }
        if (mode.getValue().equals("Jump") && client.player.onGround() && timer <= 0) {
            client.player.jumpFromGround();
        }
        if (timer > 0) {
            timer--;
            return;
        }
        if (autoSwitch.isEnabled()) {
            swap.ensure(client, stack -> AuraUtil.pathOf(stack).equals("mace"));
        }
        ItemStack held = client.player.getMainHandItem();
        if (!AuraUtil.pathOf(held).equals("mace") || client.player.fallDistance < minFall.getValue()) {
            return;
        }
        if (rotate.isEnabled()) {
            AuraUtil.lookAt(client.player, target);
        }
        client.gameMode.attack(client.player, target);
        client.player.swing(InteractionHand.MAIN_HAND, false);
        timer = Math.max(1, delay.getInt());
    }
}
