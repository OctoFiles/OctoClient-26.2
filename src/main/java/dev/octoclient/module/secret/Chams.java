package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * Coloured entity hulls: two filled boxes per body (feet and head) in a solid
 * material colour, independent of the entity's own texture. Works through
 * walls, which is what the model look is used for.
 */
public class Chams extends Module implements Module.WorldRenderable {
    private final NumberSetting range = new NumberSetting("range",
            "Maximum distance.", 48.0, 1, 128, 1);
    private final NumberSetting opacity = new NumberSetting("opacity",
            "Hull opacity.", 90, 10, 255, 5);
    private final BooleanSetting includeMobs = new BooleanSetting("include-mobs",
            "Colours mobs too, not only players.", false);
    private final BooleanSetting hitFlash = new BooleanSetting("hit-flash",
            "Uses the flash colour for entities that were just hit.", true);
    private final ColorSetting playerColor = new ColorSetting("player-color",
            "Player hull color.", 0xFF3FA9FF);
    private final ColorSetting mobColor = new ColorSetting("mob-color",
            "Mob hull color.", 0xFFFF8C42);
    private final ColorSetting flashColor = new ColorSetting("flash-color",
            "Color for entities that were just hit.", 0xFFFF4444);

    public Chams() {
        super("Chams", "Renders entities in a solid coloured material.", 'C');
        addSetting(range);
        addSetting(opacity);
        addSetting(includeMobs);
        addSetting(hitFlash);
        addSetting(playerColor);
        addSetting(mobColor);
        addSetting(flashColor);
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null || client.level == null) {
            return;
        }
        double max = range.getValue();
        int alpha = opacity.getInt();
        for (LivingEntity living : client.level.getEntitiesOfClass(LivingEntity.class,
                client.player.getBoundingBox().inflate(max))) {
            if (living == client.player || !living.isAlive()) {
                continue;
            }
            boolean player = living instanceof Player;
            if (!player && !includeMobs.isEnabled()) {
                continue;
            }
            if (client.player.distanceToSqr(living) > max * max) {
                continue;
            }
            int color = hitFlash.isEnabled() && living.hurtTime > 0
                    ? flashColor.getValue() : player ? playerColor.getValue() : mobColor.getValue();
            AABB box = living.getBoundingBox();
            double split = box.minY + box.getYsize() * 0.75;
            iBox(box.minX, box.minY, box.minZ, box.maxX, split, box.maxZ, color, alpha);
            iBox(box.minX, split, box.minZ, box.maxX, box.maxY, box.maxZ, color, alpha);
        }
    }

    private static void iBox(double x0, double y0, double z0, double x1, double y1, double z1,
                             int color, int alpha) {
        int fill = (color & 0x00FFFFFF) | (Math.max(0, Math.min(255, alpha)) << 24);
        net.minecraft.gizmos.Gizmos.cuboid(new AABB(x0, y0, z0, x1, y1, z1),
                net.minecraft.gizmos.GizmoStyle.strokeAndFill(color, 1.0f, fill));
    }
}
