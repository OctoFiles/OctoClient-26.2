package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffects;

/** Analyses the levitation effect and its vertical movement. */
public class AntiLevitation extends Module implements Module.WorldRenderable {
    private final BooleanSetting showSpeed = new BooleanSetting("show-speed",
            "Shows the vertical speed.", true);
    private final BooleanSetting showAmplifier = new BooleanSetting("show-amplifier",
            "Shows the effect amplifier.", true);

    public AntiLevitation() {
        super("AntiLevitation", "Analyses the levitation effect.", 'L');
        addSetting(showSpeed);
        addSetting(showAmplifier);
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null) {
            return;
        }
        var effect = client.player.getEffect(MobEffects.LEVITATION);
        if (effect == null) {
            return;
        }
        StringBuilder text = new StringBuilder("levitation " + Viz.secs(effect.getDuration()));
        if (showAmplifier.isEnabled()) {
            text.append(" · ").append(effect.getAmplifier() + 1);
        }
        if (showSpeed.isEnabled()) {
            text.append(" · ").append(Viz.fmt(client.player.getDeltaMovement().y)).append(" y/t");
        }
        Viz.label(client.player.position().add(0, 2.2, 0), text.toString(), 0xFFB07FFF);
    }
}
