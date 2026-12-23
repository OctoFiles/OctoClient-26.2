package dev.octoclient.module.secret;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo.Style;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class Viz {
   private Viz() {
   }

   static void box(AABB box, int color, float width, int fillAlpha) {
      int fill = color & 16777215 | Math.max(0, Math.min(255, fillAlpha)) << 24;
      Gizmos.cuboid(box, fillAlpha > 0 ? GizmoStyle.strokeAndFill(color, width, fill) : GizmoStyle.stroke(color, width));
   }

   static void block(BlockPos pos, int color, float width, int fillAlpha) {
      box(new AABB(pos).inflate(0.002), color, width, fillAlpha);
   }

   static void label(Vec3 pos, String text, int color) {
      Gizmos.billboardText(text, pos, Style.forColorAndCentered(color).withScale(0.8F));
   }

   static void label(Entity entity, String text, int color) {
      label(entity.getBoundingBox().getCenter().add(0.0, (double)entity.getBbHeight() * 0.5 + 0.35, 0.0), text, color);
   }

   static boolean inRange(Entity from, Vec3 point, double range) {
      return from.distanceToSqr(point) <= range * range;
   }

   static String fmt(double value) {
      return String.format(Locale.ROOT, "%.1f", value);
   }

   static String secs(int ticks) {
      return String.format(Locale.ROOT, "%.1fs", (double)ticks / 20.0);
   }
}
