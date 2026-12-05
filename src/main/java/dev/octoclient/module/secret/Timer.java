package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;

import java.util.Locale;

/**
 * Timer analysis: measures the real client tick rate and compares it with the
 * simulated speed selected here. The comparison is drawn into the world, so
 * timing differences are visible in a controlled test environment.
 */
public class Timer extends Module implements Module.Tickable, Module.WorldRenderable {
    private final NumberSetting speed = new NumberSetting("speed",
            "Simulated speed used for the comparison.", 1.0, 0.2, 3.0, 0.05);
    private final BooleanSetting showHud = new BooleanSetting("show-hud",
            "Draws the measured tick rate above the player.", true);

    private long lastTickNanos;
    private double measuredTicksPerSecond = 20.0;

    public Timer() {
        super("Timer", "Compares the simulated game speed with the real tick rate.", 'T');
        addSetting(speed);
        addSetting(showHud);
    }

    @Override
    public void onTick(Minecraft client) {
        long now = System.nanoTime();
        if (lastTickNanos != 0L) {
            double delta = (now - lastTickNanos) / 1.0e9;
            if (delta > 0 && delta < 1.0) {
                double instant = 1.0 / delta;
                measuredTicksPerSecond += (instant - measuredTicksPerSecond) * 0.05;
            }
        }
        lastTickNanos = now;
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (!showHud.isEnabled() || client.player == null) {
            return;
        }
        String text = String.format(Locale.ROOT, "%.1f tps  ·  sim x%.2f",
                measuredTicksPerSecond, speed.getValue());
        Viz.label(client.player.position().add(0, 2.4, 0), text, 0xFF7FE8FF);
    }
}
