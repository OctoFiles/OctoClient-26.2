package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import net.minecraft.world.item.component.SwingAnimation;

/** Throws wind charges at the selected target to launch it (or yourself). */
public class WindChargeAura extends Module implements Module.Tickable {
    private final ModeSetting targets = new ModeSetting("targets",
            "Which entities to aim at.", "Players", List.of("Players", "Mobs", "All"));
    private final ModeSetting aim = new ModeSetting("aim",
            "Where to aim the charge.", "Feet", List.of("Feet", "Body", "Above"));
    private final NumberSetting range = new NumberSetting("range",
            "Maximum target distance.", 4.0, 0, 8, 0.1);
    private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch",
            "Switches to wind charges automatically.", true);
    private final BooleanSetting swapBack = new BooleanSetting("swap-back",
            "Restores your hotbar slot afterwards.", true);
    private final BooleanSetting rotate = new BooleanSetting("rotate",
            "Looks at the aim point.", true);
    private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends",
            "Never attacks friends.", true);
    private final NumberSetting delay = new NumberSetting("delay",
            "Ticks between throws.", 12, 0, 40, 1);

    private final HotbarSwap swap = new HotbarSwap();
    private int timer;

    public WindChargeAura() {
        super("WindChargeAura", "Automates wind charge attacks at the selected target.", 'W');
        addSetting(targets);
        addSetting(aim);
        addSetting(range);
        addSetting(autoSwitch);
        addSetting(swapBack);
        addSetting(rotate);
        addSetting(ignoreFriends);
        addSetting(delay);
        requiresItem("wind_charge");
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
        if (timer > 0) {
            timer--;
            return;
        }
        LivingEntity target = AuraUtil.target(client, range.getValue(), targets.getValue(),
                ignoreFriends.isEnabled(), true);
        if (target == null) {
            return;
        }
        if (autoSwitch.isEnabled()) {
            swap.ensure(client, net.minecraft.world.item.Items.WIND_CHARGE);
        }
        if (!client.player.getMainHandItem().is(net.minecraft.world.item.Items.WIND_CHARGE)) {
            return;
        }
        Vec3 point = switch (aim.getValue()) {
            case "Body" -> target.getBoundingBox().getCenter();
            case "Above" -> target.getBoundingBox().getCenter().add(0, 1.0, 0);
            default -> target.position();
        };
        if (rotate.isEnabled()) {
            AuraUtil.lookAt(client.player, point);
        }
        client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
        client.player.swing(InteractionHand.MAIN_HAND, false);
        timer = Math.max(1, delay.getInt());
    }
}
