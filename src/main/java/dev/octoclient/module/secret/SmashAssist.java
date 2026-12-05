package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

/**
 * Reports the conditions for a mace smash: target below, enough fall distance
 * and a clear line to the target.
 */
public class SmashAssist extends Module implements Module.WorldRenderable, Module.Tickable {
    private final NumberSetting range = new NumberSetting("range",
            "Maximum target distance.", 4.5, 0, 8, 0.1);
    private final NumberSetting minFall = new NumberSetting("min-fall",
            "Fall distance required for a smash.", 1.5, 0, 10, 0.1);
    private final BooleanSetting announce = new BooleanSetting("announce",
            "Shows when a smash becomes possible.", true);
    private final BooleanSetting requireBelow = new BooleanSetting("require-below",
            "Only report targets below your feet.", true);

    private boolean wasReady;

    public SmashAssist() {
        super("SmashAssist", "Shows when a mace smash is actually possible.", 'S');
        addSetting(range);
        addSetting(minFall);
        addSetting(announce);
        addSetting(requireBelow);
        requiresItem("mace");
    }

    private LivingEntity target(Minecraft client) {
        LivingEntity target = MaceTarget.lockedTarget(client);
        if (target != null) {
            return target;
        }
        return AuraUtil.target(client, range.getValue(), "Players", true, true);
    }

    private boolean ready(Minecraft client, LivingEntity target) {
        if (client.player.fallDistance < minFall.getValue()) {
            return false;
        }
        return !requireBelow.isEnabled() || target.getY() < client.player.getY() + 0.2;
    }

    @Override
    public void onTick(Minecraft client) {
        if (!announce.isEnabled() || client.player == null || client.level == null) {
            return;
        }
        LivingEntity target = target(client);
        boolean ready = target != null && ready(client, target);
        if (ready && !wasReady) {
            client.player.sendOverlayMessage(Component.literal("Mace smash ready"));
        }
        wasReady = ready;
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null) {
            return;
        }
        LivingEntity target = target(client);
        if (target == null) {
            return;
        }
        boolean ready = ready(client, target);
        int color = ready ? 0xFF55FF55 : 0xFFFFAA33;
        Viz.box(target.getBoundingBox().inflate(0.12), color, ready ? 2.0f : 1.0f, 0);
        Viz.label(target, ready ? "SMASH READY" : "fall " + Viz.fmt(client.player.fallDistance)
                + " / " + Viz.fmt(minFall.getValue()), color);
    }
}
