package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;

import java.util.Locale;

/** Watches the client responsiveness and reports tick stalls. */
public class AntiFreeze extends Module implements Module.Tickable, Module.WorldRenderable {
    private final NumberSetting threshold = new NumberSetting("threshold-ms",
            "Tick gap considered a freeze.", 250, 50, 2000, 50);
    private final BooleanSetting warn = new BooleanSetting("warn",
            "Prints a warning after a freeze.", true);

    private long lastTick;
    private long lastGapMs;
    private long worstGapMs;
    private long freezeCount;

    public AntiFreeze() {
        super("AntiFreeze", "Detects frozen game states and client stalls.", 'F');
        addSetting(threshold);
        addSetting(warn);
    }

    @Override
    protected void onDisable() {
        lastGapMs = 0;
        worstGapMs = 0;
        freezeCount = 0;
        lastTick = 0;
    }

    @Override
    public void onTick(Minecraft client) {
        long now = System.nanoTime();
        if (lastTick != 0L) {
            lastGapMs = (now - lastTick) / 1_000_000L;
            if (lastGapMs > threshold.getInt()) {
                freezeCount++;
                worstGapMs = Math.max(worstGapMs, lastGapMs);
                if (warn.isEnabled() && client.player != null) {
                    client.player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(
                            "AntiFreeze: " + lastGapMs + " ms"));
                }
            }
        }
        lastTick = now;
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null) {
            return;
        }
        String text = String.format(Locale.ROOT, "tick %d ms · stalls %d · worst %d ms",
                lastGapMs, freezeCount, worstGapMs);
        Viz.label(client.player.position().add(0, 2.2, 0), text,
                lastGapMs > threshold.getInt() ? 0xFFFF4444 : 0xFF55FF55);
    }
}
