package dev.octoclient.module.secret;

import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/**
 * Tiny shared drawing helper for the self-contained secret modules. Keeping the
 * gizmo calls in one place means a broken overlay is a single try/catch away
 * from being harmless.
 */
final class Viz {
    private Viz() {
    }

    static void box(AABB box, int color, float width, int fillAlpha) {
        int fill = (color & 0x00FFFFFF) | (Math.max(0, Math.min(255, fillAlpha)) << 24);
        Gizmos.cuboid(box, fillAlpha > 0
                ? GizmoStyle.strokeAndFill(color, width, fill)
                : GizmoStyle.stroke(color, width));
    }

    static void block(BlockPos pos, int color, float width, int fillAlpha) {
        box(new AABB(pos).inflate(0.002), color, width, fillAlpha);
    }

    static void label(Vec3 pos, String text, int color) {
        Gizmos.billboardText(text, pos, TextGizmo.Style.forColorAndCentered(color).withScale(0.8f));
    }

    static void label(Entity entity, String text, int color) {
        label(entity.getBoundingBox().getCenter().add(0, entity.getBbHeight() * 0.5 + 0.35, 0), text, color);
    }

    static boolean inRange(Entity from, Vec3 point, double range) {
        return from.distanceToSqr(point) <= range * range;
    }

    static String fmt(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    static String secs(int ticks) {
        return String.format(Locale.ROOT, "%.1fs", ticks / 20.0);
    }
}
