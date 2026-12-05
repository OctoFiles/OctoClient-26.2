package dev.octoclient.module.secret;

import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

/** One-line gizmo shorthand used by the prediction overlays. */
final class GizmoLine {
    private GizmoLine() {
    }

    static void draw(Vec3 from, Vec3 to, int color) {
        Gizmos.line(from, to, color, 1.2f);
    }
}
