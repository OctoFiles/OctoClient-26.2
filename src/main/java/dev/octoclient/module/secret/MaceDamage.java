package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * Estimates mace damage from the current fall height and the configured
 * enchantment, and can print it to the action bar.
 */
public class MaceDamage extends Module implements Module.WorldRenderable, Module.Tickable {
    private final ModeSetting targets = new ModeSetting("targets",
            "Which entities to evaluate.", "Players", List.of("Players", "Mobs", "All"));
    private final NumberSetting range = new NumberSetting("range",
            "Maximum target distance.", 6.0, 0, 12, 0.5);
    private final NumberSetting density = new NumberSetting("density",
            "Density enchantment level used in the estimate.", 0, 0, 5, 1);
    private final NumberSetting breach = new NumberSetting("breach",
            "Breach enchantment level used in the estimate.", 0, 0, 4, 1);
    private final NumberSetting baseDamage = new NumberSetting("base-damage",
            "Base mace damage before the fall bonus.", 6.0, 1, 20, 0.5);
    private final BooleanSetting announce = new BooleanSetting("announce",
            "Shows the best estimate in the action bar.", false);
    private final NumberSetting announceDelay = new NumberSetting("announce-delay",
            "Ticks between action bar updates.", 20, 5, 100, 1);

    private int announceTimer;

    public MaceDamage() {
        super("MaceDamage", "Calculates mace damage from fall height and enchantments.", 'D');
        addSetting(targets);
        addSetting(range);
        addSetting(density);
        addSetting(breach);
        addSetting(baseDamage);
        addSetting(announce);
        addSetting(announceDelay);
        requiresItem("mace");
    }

    /** Vanilla-style estimate: 4 damage per block of fall, density adds more. */
    static double estimate(double base, double fallDistance, int densityLevel, int breachLevel) {
        double fall = Math.max(0, Math.min(60, fallDistance));
        double damage = base + fall * 4.0 + fall * 0.5 * densityLevel;
        damage *= 1.0 - Math.min(0.6, breachLevel * 0.15);
        return Math.max(0, damage);
    }

    @Override
    public void onTick(Minecraft client) {
        if (!announce.isEnabled() || client.player == null || announceTimer-- > 0) {
            if (announceTimer < 0) {
                announceTimer = 0;
            }
            return;
        }
        announceTimer = Math.max(1, announceDelay.getInt());
        LivingEntity target = AuraUtil.target(client, range.getValue(), targets.getValue(), true, true);
        if (target == null) {
            return;
        }
        double damage = estimate(baseDamage.getValue(), client.player.fallDistance,
                density.getInt(), breach.getInt());
        client.player.sendOverlayMessage(Component.literal("Mace damage: " + Viz.fmt(damage)));
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null || client.level == null) {
            return;
        }
        LivingEntity target = MaceTarget.lockedTarget(client);
        if (target == null) {
            target = AuraUtil.target(client, range.getValue(), targets.getValue(), true, true);
        }
        if (target == null) {
            return;
        }
        double now = estimate(baseDamage.getValue(), client.player.fallDistance,
                density.getInt(), breach.getInt());
        double full = estimate(baseDamage.getValue(), 10, density.getInt(), breach.getInt());
        int color = now >= full * 0.5 ? 0xFF55FF55 : 0xFFFFAA33;
        Viz.label(target, Viz.fmt(now) + " dmg (" + Viz.fmt(client.player.fallDistance) + " fall)", color);
    }
}
