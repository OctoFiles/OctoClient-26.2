package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;

import java.util.List;
import net.minecraft.world.item.component.SwingAnimation;

/** Repeats item use faster than the manual click rate. */
public class FastUse extends Module implements Module.Tickable {
    private final ModeSetting items = new ModeSetting("items",
            "Which items are used repeatedly.", "Consumables",
            List.of("Consumables", "Projectiles", "All"));
    private final NumberSetting delay = new NumberSetting("delay",
            "Ticks between uses.", 1, 0, 10, 1);
    private final BooleanSetting requireUseKey = new BooleanSetting("require-use-key",
            "Only while the use key is held.", true);

    private int timer;

    public FastUse() {
        super("FastUse", "Uses items faster than the click rate allows.", 'F');
        addSetting(items);
        addSetting(delay);
        addSetting(requireUseKey);
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null || client.gameMode == null || client.gui.screen() != null) {
            return;
        }
        if (requireUseKey.isEnabled() && !client.options.keyUse.isDown()) {
            timer = 0;
            return;
        }
        if (timer > 0) {
            timer--;
            return;
        }
        String path = AuraUtil.pathOf(client.player.getMainHandItem());
        boolean allowed = switch (items.getValue()) {
            case "Consumables" -> path.contains("_apple") || path.contains("potion")
                    || path.contains("stew") || path.contains("bread") || path.contains("meat")
                    || path.contains("cooked") || path.contains("carrot") || path.contains("totem");
            case "Projectiles" -> path.equals("bow") || path.equals("crossbow")
                    || path.equals("snowball") || path.equals("egg") || path.equals("ender_pearl");
            default -> !path.isEmpty();
        };
        if (!allowed) {
            return;
        }
        client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
        client.player.swing(InteractionHand.MAIN_HAND, false);
        timer = Math.max(0, delay.getInt());
    }
}
