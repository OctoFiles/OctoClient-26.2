package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;

/** Reports the fire state and the remaining fire protection. */
public class AntiFire extends Module implements Module.Tickable, Module.WorldRenderable {
    private final BooleanSetting warn = new BooleanSetting("warn",
            "Shows an action bar warning when you start burning.", true);
    private final NumberSetting warnDelay = new NumberSetting("warn-delay",
            "Ticks between warnings.", 40, 10, 200, 10);

    private boolean burning;
    private int timer;

    public AntiFire() {
        super("AntiFire", "Shows fire state and simulates fire protection.", 'F');
        addSetting(warn);
        addSetting(warnDelay);
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null) {
            return;
        }
        if (timer > 0) {
            timer--;
        }
        boolean now = client.player.isOnFire();
        if (now && !burning && warn.isEnabled() && timer == 0) {
            client.player.sendOverlayMessage(Component.literal("You are burning"));
            timer = Math.max(1, warnDelay.getInt());
        }
        burning = now;
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null) {
            return;
        }
        var resistance = client.player.getEffect(MobEffects.FIRE_RESISTANCE);
        String text;
        int color;
        if (client.player.isOnFire()) {
            text = resistance != null
                    ? "fire · protected " + Viz.secs(resistance.getDuration())
                    : "fire · no protection";
            color = resistance != null ? 0xFFFFAA33 : 0xFFFF4444;
        } else {
            text = resistance != null
                    ? "fire · resistance " + Viz.secs(resistance.getDuration())
                    : "fire · clear";
            color = 0xFF55FF55;
        }
        Viz.label(client.player.position().add(0, 2.2, 0), text, color);
    }
}
