package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Marks every selected entity through walls. */
public class EntityESP extends Module implements Module.WorldRenderable {
    private final ModeSetting filter = new ModeSetting("filter",
            "Which entities to mark.", "Living", List.of("Living", "Hostile", "Passive", "All"));
    private final NumberSetting range = new NumberSetting("range",
            "Maximum distance.", 64.0, 1, 256, 1);
    private final NumberSetting width = new NumberSetting("width",
            "Outline width.", 1.2, 0.5, 5, 0.5);
    private final NumberSetting fill = new NumberSetting("fill",
            "Fill opacity.", 20, 0, 100, 1);
    private final BooleanSetting tracers = new BooleanSetting("tracers",
            "Draws a line from your eyes to each entity.", false);
    private final BooleanSetting showNames = new BooleanSetting("show-names",
            "Draws entity names.", false);
    private final ColorSetting color = new ColorSetting("color", "ESP color.", 0xFFFFAA33);

    public EntityESP() {
        super("EntityESP", "Marks all selected entities through walls.", 'E');
        addSetting(filter);
        addSetting(range);
        addSetting(width);
        addSetting(fill);
        addSetting(tracers);
        addSetting(showNames);
        addSetting(color);
    }

    private boolean matches(Entity entity) {
        return switch (filter.getValue()) {
            case "Hostile" -> entity instanceof Enemy;
            case "Passive" -> entity instanceof LivingEntity && !(entity instanceof Enemy)
                    && !(entity instanceof Player);
            case "Living" -> entity instanceof LivingEntity;
            default -> true;
        };
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null || client.level == null) {
            return;
        }
        double max = range.getValue();
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity == client.player || entity == client.getCameraEntity() || !entity.isAlive()
                    || entity.isInvisible() || !matches(entity)) {
                continue;
            }
            if (client.player.distanceToSqr(entity) > max * max) {
                continue;
            }
            AABB box = entity.getBoundingBox().inflate(0.05);
            Viz.box(box, color.getValue(), width.getFloat(), (int) Math.round(fill.getValue() / 100.0 * 255));
            if (tracers.isEnabled()) {
                GizmoLine.draw(client.player.getEyePosition(), box.getCenter(), color.getValue());
            }
            if (showNames.isEnabled()) {
                Viz.label(entity, entity.getName().getString(), color.getValue());
            }
        }
    }
}
