package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** Separates hostile and passive mobs by colour. */
public class MobESP extends Module implements Module.WorldRenderable {
    private final NumberSetting range = new NumberSetting("range",
            "Maximum distance.", 64.0, 1, 256, 1);
    private final NumberSetting fill = new NumberSetting("fill",
            "Fill opacity.", 20, 0, 100, 1);
    private final BooleanSetting showNames = new BooleanSetting("show-names",
            "Draws the mob type above the box.", true);
    private final BooleanSetting hostileOnly = new BooleanSetting("hostile-only",
            "Only marks monsters.", false);
    private final ColorSetting hostileColor = new ColorSetting("hostile-color",
            "Hostile mob color.", 0xFFFF4444);
    private final ColorSetting passiveColor = new ColorSetting("passive-color",
            "Passive mob color.", 0xFF55FF55);

    public MobESP() {
        super("MobESP", "Marks mobs and separates hostile from passive.", 'M');
        addSetting(range);
        addSetting(fill);
        addSetting(showNames);
        addSetting(hostileOnly);
        addSetting(hostileColor);
        addSetting(passiveColor);
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null || client.level == null) {
            return;
        }
        double max = range.getValue();
        int fillAlpha = (int) Math.round(fill.getValue() / 100.0 * 255);
        for (LivingEntity living : client.level.getEntitiesOfClass(LivingEntity.class,
                client.player.getBoundingBox().inflate(max))) {
            if (living == client.player || living instanceof Player || !living.isAlive()
                    || living.isInvisible()) {
                continue;
            }
            boolean hostile = living instanceof Enemy;
            if (hostileOnly.isEnabled() && !hostile) {
                continue;
            }
            if (client.player.distanceToSqr(living) > max * max) {
                continue;
            }
            int color = hostile ? hostileColor.getValue() : passiveColor.getValue();
            AABB box = living.getBoundingBox().inflate(0.05);
            Viz.box(box, color, 1.2f, fillAlpha);
            if (showNames.isEnabled()) {
                Viz.label(living, living.getName().getString(), color);
            }
        }
    }
}
