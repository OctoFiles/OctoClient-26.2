package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffects;

/** Analyses the blindness effect and shows its remaining duration. */
public class AntiBlind extends Module implements Module.WorldRenderable {
    private final BooleanSetting showAmplifier = new BooleanSetting("show-amplifier",
            "Shows the effect amplifier.", true);
    private final BooleanSetting announceEnd = new BooleanSetting("announce-end",
            "Marks when the effect ends.", false);

    private boolean hadEffect;

    public AntiBlind() {
        super("AntiBlind", "Analyses the blindness effect.", 'B');
        addSetting(showAmplifier);
        addSetting(announceEnd);
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null) {
            return;
        }
        var effect = client.player.getEffect(MobEffects.BLINDNESS);
        if (effect == null) {
            if (hadEffect && announceEnd.isEnabled()) {
                Viz.label(client.player.position().add(0, 2.2, 0), "blindness ended", 0xFF55FF55);
            }
            hadEffect = false;
            return;
        }
        hadEffect = true;
        String text = "blind " + Viz.secs(effect.getDuration())
                + (showAmplifier.isEnabled() ? " · " + (effect.getAmplifier() + 1) : "");
        Viz.label(client.player.position().add(0, 2.2, 0), text, 0xFF5555FF);
    }
}
