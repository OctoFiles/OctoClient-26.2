package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws where a target will be after the selected amount of ticks, plus the
 * vertical path a mace smash would take.
 */
public class MacePrediction extends Module implements Module.WorldRenderable {
    private final NumberSetting range = new NumberSetting("range",
            "Maximum target distance to predict.", 8.0, 0, 24, 0.5);
    private final NumberSetting predictTicks = new NumberSetting("predict-ticks",
            "How many ticks to look ahead.", 6, 1, 20, 1);
    private final BooleanSetting showPath = new BooleanSetting("show-path",
            "Draws the movement path of the target.", true);
    private final BooleanSetting showDrop = new BooleanSetting("show-drop",
            "Draws how far you would fall during the prediction.", true);
    private final ColorSetting color = new ColorSetting("color",
            "Prediction color.", 0xFFFFAA33);

    public MacePrediction() {
        super("MacePrediction", "Visualises fall movement and future target positions.", 'P');
        addSetting(range);
        addSetting(predictTicks);
        addSetting(showPath);
        addSetting(showDrop);
        addSetting(color);
        requiresItem("mace");
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null || client.level == null) {
            return;
        }
        LivingEntity target = MaceTarget.lockedTarget(client);
        if (target == null) {
            target = AuraUtil.target(client, range.getValue(), "Players", true, true);
        }
        if (target == null) {
            return;
        }
        int ticks = predictTicks.getInt();
        int colorValue = color.getValue();
        AABB ghost = target.getBoundingBox().move(
                AuraUtil.predicted(target, ticks).subtract(target.position()));
        Viz.box(ghost, colorValue, 1.5f, 40);
        Viz.label(ghost.getCenter().add(0, 1.0, 0), "target +" + ticks + "t", colorValue);
        if (showPath.isEnabled()) {
            Vec3 last = target.position().add(0, target.getBbHeight() * 0.5, 0);
            for (int step = 1; step <= ticks; step += 2) {
                Vec3 point = AuraUtil.predicted(target, step).add(0, target.getBbHeight() * 0.5, 0);
                GizmoLine.draw(last, point, colorValue);
                last = point;
            }
        }
        if (showDrop.isEnabled()) {
            // 0.08 blocks per tick² approximation of vanilla gravity.
            double drop = 0.5 * 0.08 * ticks * ticks;
            Vec3 feet = client.player.position();
            Viz.box(new AABB(feet.x - 0.3, feet.y - drop, feet.z - 0.3,
                    feet.x + 0.3, feet.y, feet.z + 0.3), colorValue, 1.0f, 0);
            Viz.label(new Vec3(feet.x, feet.y - drop - 0.2, feet.z),
                    "-" + Viz.fmt(drop) + " blocks", colorValue);
        }
    }
}
