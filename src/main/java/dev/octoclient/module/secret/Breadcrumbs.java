package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;

/** Draws the walked path as a line behind the player. */
public class Breadcrumbs extends Module implements Module.Tickable, Module.WorldRenderable {
    private final NumberSetting length = new NumberSetting("length",
            "How many points the trail keeps.", 120, 10, 600, 10);
    private final NumberSetting spacing = new NumberSetting("spacing",
            "Minimum distance between two points.", 0.6, 0.1, 3.0, 0.1);
    private final NumberSetting width = new NumberSetting("width",
            "Line width.", 1.5, 0.5, 5, 0.5);
    private final BooleanSetting groundOnly = new BooleanSetting("ground-only",
            "Only records points while standing on the ground.", false);
    private final ColorSetting color = new ColorSetting("color", "Trail color.", 0xFF7FE8FF);

    private final ArrayDeque<Vec3> points = new ArrayDeque<>();

    public Breadcrumbs() {
        super("Breadcrumbs", "Draws the path the player has walked.", 'B');
        addSetting(length);
        addSetting(spacing);
        addSetting(width);
        addSetting(groundOnly);
        addSetting(color);
    }

    @Override
    protected void onDisable() {
        points.clear();
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null) {
            points.clear();
            return;
        }
        if (groundOnly.isEnabled() && !client.player.onGround()) {
            return;
        }
        Vec3 position = client.player.position();
        Vec3 last = points.peekLast();
        if (last != null && last.distanceTo(position) < spacing.getValue()) {
            return;
        }
        points.addLast(position);
        int keep = length.getInt();
        while (points.size() > keep) {
            points.removeFirst();
        }
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        Vec3 last = null;
        for (Vec3 point : points) {
            if (last != null) {
                net.minecraft.gizmos.Gizmos.line(last.add(0, 0.06, 0), point.add(0, 0.06, 0),
                        color.getValue(), width.getFloat());
            }
            last = point;
        }
    }
}
