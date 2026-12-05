package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * Strafe analysis: measures sideways speed and the size of direction changes
 * while moving, so strafing patterns can be compared.
 */
public class Strafe extends Module implements Module.Tickable, Module.WorldRenderable {
    private final NumberSetting sampleTicks = new NumberSetting("sample-ticks",
            "Ticks used for the speed average.", 10, 2, 40, 1);
    private final BooleanSetting showAngle = new BooleanSetting("show-angle",
            "Shows the angle between movement and view direction.", true);
    private final BooleanSetting showSpeed = new BooleanSetting("show-speed",
            "Shows the measured sideways speed.", true);
    private final NumberSetting trail = new NumberSetting("trail",
            "Length of the movement trail.", 20, 2, 80, 1);

    private final java.util.ArrayDeque<Vec3> history = new java.util.ArrayDeque<>();
    private double lastSpeed;
    private double sideSpeed;
    private double angle;

    public Strafe() {
        super("Strafe", "Analyses sideways movement and direction changes.", 'S');
        addSetting(sampleTicks);
        addSetting(showAngle);
        addSetting(showSpeed);
        addSetting(trail);
    }

    @Override
    public void onTick(Minecraft client) {
        if (client.player == null) {
            return;
        }
        Vec3 velocity = client.player.getDeltaMovement();
        lastSpeed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z) * 20.0;
        float yaw = client.player.getYRot();
        double moveAngle = Math.toDegrees(Math.atan2(-velocity.x, velocity.z));
        double relative = ((moveAngle - yaw) % 360 + 540) % 360 - 180;
        angle = Math.abs(relative);
        sideSpeed = Math.abs(Math.sin(Math.toRadians(relative))) * lastSpeed;
        history.addLast(client.player.position());
        int keep = Math.max(2, trail.getInt());
        while (history.size() > keep) {
            history.removeFirst();
        }
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null || history.isEmpty()) {
            return;
        }
        Vec3 last = null;
        for (Vec3 point : history) {
            if (last != null) {
                GizmoLine.draw(last.add(0, 0.1, 0), point.add(0, 0.1, 0), 0xFF55FF55);
            }
            last = point;
        }
        StringBuilder text = new StringBuilder("strafe");
        if (showSpeed.isEnabled()) {
            text.append(" side ").append(Viz.fmt(sideSpeed)).append(" b/s");
        }
        if (showAngle.isEnabled()) {
            text.append(" angle ").append(Viz.fmt(angle)).append("°");
        }
        Viz.label(client.player.position().add(0, 2.3, 0), text.toString(), 0xFF55FF55);
    }
}
