package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Shows the flight direction and the knockback a wind charge would produce. */
public class WindChargeAssist extends Module implements Module.WorldRenderable {
    private final NumberSetting power = new NumberSetting("power",
            "Wind charge knockback strength used in the estimate.", 1.2, 0.2, 4.0, 0.1);
    private final NumberSetting range = new NumberSetting("range",
            "Maximum distance used for the estimate.", 8.0, 1, 24, 0.5);
    private final BooleanSetting showArrow = new BooleanSetting("show-arrow",
            "Draws the flight direction.", true);
    private final BooleanSetting showKnockback = new BooleanSetting("show-knockback",
            "Draws the expected knockback vector.", true);
    private final ColorSetting color = new ColorSetting("color",
            "Overlay color.", 0xFF7FE8FF);

    public WindChargeAssist() {
        super("WindChargeAssist", "Calculates wind charge flight direction and knockback.", 'W');
        addSetting(power);
        addSetting(range);
        addSetting(showArrow);
        addSetting(showKnockback);
        addSetting(color);
        requiresItem("wind_charge");
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null) {
            return;
        }
        int colorValue = color.getValue();
        Vec3 eye = client.player.getEyePosition();
        Vec3 look = client.player.getLookAngle();
        if (showArrow.isEnabled()) {
            Vec3 end = eye.add(look.scale(Math.min(range.getValue(), 6)));
            net.minecraft.gizmos.Gizmos.arrow(eye, end, colorValue, 2.0f);
            Viz.label(end, "wind charge", colorValue);
            // Ballistic arc: constant forward speed with vanilla gravity.
            Vec3 point = eye;
            Vec3 velocity = look.scale(1.5);
            for (int tick = 0; tick < 20; tick++) {
                Vec3 next = point.add(velocity);
                GizmoLine.draw(point, next, colorValue);
                point = next;
                velocity = velocity.add(0, -0.03, 0);
            }
        }
        if (showKnockback.isEnabled()) {
            Vec3 push = look.scale(power.getValue());
            Viz.label(eye.add(push).add(0, 0.4, 0),
                    "knockback " + Viz.fmt(push.length()), colorValue);
        }
    }
}
