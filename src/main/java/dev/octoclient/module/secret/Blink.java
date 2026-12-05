package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;

/**
 * Records the player's movement and shows a delayed ghost of it. Nothing is
 * hidden from the server: the module only visualises the delayed position, so a
 * private test world can compare both states.
 */
public class Blink extends Module implements Module.Tickable, Module.WorldRenderable {
    private final NumberSetting delay = new NumberSetting("delay",
            "Ticks between the real and the shown position.", 10, 1, 40, 1);
    private final BooleanSetting showGhost = new BooleanSetting("show-ghost",
            "Draws the delayed position.", true);
    private final BooleanSetting showTrail = new BooleanSetting("show-trail",
            "Connects the two positions.", true);
    private final ColorSetting color = new ColorSetting("color",
            "Ghost color.", 0xFF9C7BFF);

    private final ArrayDeque<Vec3> history = new ArrayDeque<>();

    public Blink() {
        super("Blink", "Records movement and shows its delayed representation.", 'B');
        addSetting(delay);
        addSetting(showGhost);
        addSetting(showTrail);
        addSetting(color);
    }

    @Override
    protected void onDisable() {
        history.clear();
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null) {
            history.clear();
            return;
        }
        history.addLast(client.player.position());
        while (history.size() > 60) {
            history.removeFirst();
        }
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null || history.size() <= delay.getInt()) {
            return;
        }
        Vec3 delayed = null;
        int index = history.size() - 1 - Math.min(delay.getInt(), history.size() - 1);
        int i = 0;
        for (Vec3 point : history) {
            if (i++ == index) {
                delayed = point;
                break;
            }
        }
        if (delayed == null) {
            return;
        }
        int colorValue = color.getValue();
        if (showTrail.isEnabled()) {
            GizmoLine.draw(client.player.getEyePosition(), delayed.add(0, 0.9, 0), colorValue);
        }
        if (showGhost.isEnabled()) {
            AABB ghost = client.player.getBoundingBox().move(delayed.subtract(client.player.position()));
            Viz.box(ghost, colorValue, 1.5f, 28);
            Viz.label(delayed.add(0, 2.1, 0), "-" + delay.getInt() + "t", colorValue);
        }
    }
}
