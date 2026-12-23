package dev.beli.skylyrics.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import dev.beli.skylyrics.SkyLyricsClient;
import dev.beli.skylyrics.config.SkyLyricsConfig;
import dev.beli.skylyrics.util.Guard;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public final class HatLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
   private static final int SEGMENTS = 40;
   private static final float HEAD_TOP = -0.5F;
   private static final float HALO_LIFT = 0.17F;
   private static final float HALO_RADIUS = 0.27F;
   private static final float HALO_TUBE = 0.022F;
   private static final float HALO_SHINE = 0.11F;
   static final float HEAD_CENTER = -0.25F;
   static final float WORN_HEAD_SCALE = 1.15F;
   static final float SKULL_SCALE = 1.1875F;
   static final float REST = 0.7F;
   static final float FLARE = 0.3F;
   private static final int FULL_BRIGHT = 15728880;
   private static final int DARK = -14408658;
   private static final int STRAW = -2574216;
   private static final int STRAW_DARK = -3759006;
   private static final int STRAW_TIP = -1651566;
   private static final int GOLD = -868018;
   private static final int GOLD_DARK = -4158934;
   private static final int GOLD_LIGHT = -8054;
   static final float CUP_IN = 0.27F;
   static final float CUP_OUT = 0.33F;
   static final float CUP_Y = -0.23F;
   static final float CUP_HALF = 0.11F;
   static final float BAND_TOP = -0.6F;
   static final float CONE_BRIM = 0.5F;
   static final float CONE_BASE = -0.45F;
   static final float CONE_APEX = -0.82F;
   private static final int CROWN_POINTS = 8;
   private static final int NOTES = 3;
   private static final float NOTE_RADIUS = 0.42F;
   private static final float NOTE_Y = -0.34F;
   private static final float NOTE_SPREAD = 0.13F;
   private static final float NOTE_DEPTH = 0.014F;
   static final float NOTE_ORBIT = 0.6F;
   static final float NOTE_BOB = 0.035F;
   static final float NOTE_BOB_SPEED = 2.2F;
   static final float NOTE_SWAY = 0.2F;
   static final float NOTE_SWAY_SPEED = 1.6F;
   static final float NOTE_POP = 0.2F;
   static final double NOTE_LOOP = Math.PI * 10;
   private static final int EAR_DARK = -14409682;
   static final float PUMPKIN_HALF = 0.32F;
   static final float PUMPKIN_TOP = -0.57F;
   static final float PUMPKIN_BOTTOM = 0.07F;
   private static final int RIBS = 4;
   private static final int GRIN_COLUMNS = 5;
   static final float TOP_HAT_BRIM_Y = -0.535F;
   static final float TOP_HAT_HEIGHT = 0.38F;
   static final float TOP_HAT_RADIUS = 0.27F;
   static final float TOP_HAT_BRIM = 0.43F;
   private static final int SILK = -12961206;
   static final float ANTENNA_X = 0.12F;
   static final float ANTENNA_LENGTH = 0.36F;
   static final float ANTENNA_STALK = 0.011F;
   static final float ANTENNA_BALL = 0.045F;
   private static final float ANTENNA_LEAN = 14.0F;
   private static final float ANTENNA_WOBBLE = 6.0F;
   static final float ANTENNA_POP = 0.35F;
   static final float ANTENNA_WOBBLE_SPEED = 3.0F;
   static final float HORN_X = 0.14F;
   static final float HORN_BASE = -0.51F;
   static final float HORN_Z = -0.06F;
   static final float HORN_LENGTH = 0.3F;
   static final float HORN_RADIUS = 0.06F;
   private static final float HORN_LEAN = 40.0F;
   private static final float HORN_CURL = 105.0F;
   static final int HORN_STEPS = 8;
   private static final int HORN_SIDES = 10;
   private static final int HORN = -7727582;
   private static final int HORN_DARK = -10875368;
   static final float LENS_IN = 0.03F;
   static final float LENS_OUT = 0.225F;
   static final float LENS_IN_LOW = 0.05F;
   static final float LENS_OUT_LOW = 0.185F;
   static final float LENS_TOP = -0.31F;
   static final float LENS_BOTTOM = -0.17500001F;
   static final float LENS_Z = -0.295F;
   static final float RIM = 0.014F;
   private static final float ARM_X = 0.29F;
   private static final float ARM_BACK = 0.12F;
   private static final int LENS = -15724520;
   private static final int ORANGE = -1867745;
   private static final int ORANGE_DARK = -3578342;
   private static final int STEM = -11572693;
   static final float FLOWER_Y = -0.545F;
   static final float FLOWER_VINE = 0.27F;
   static final float FLOWER_RADIUS = 0.29F;
   static final float FLOWER_LIFT = 0.015F;
   static final float PETAL_IN = 0.01F;
   static final float PETAL_OUT = 0.05F;
   static final float PETAL_NARROW = 0.006F;
   static final float PETAL_WIDE = 0.019F;
   static final float FLOWER_HEART = 0.013F;
   private static final int FLOWERS = 8;
   private static final int PETALS = 5;
   private static final float FLOWER_TILT = 35.0F;
   private static final float LEAF = 0.075F;
   private static final float LEAF_WIDE = 0.018F;
   static final float FLOWER_POP = 0.25F;
   static final float FLOWER_SPIN = 0.4F;
   private static final int LEAF_LIGHT = -8543414;
   static final float CAP_Y = -0.535F;
   static final float CAP_RADIUS = 0.31F;
   static final float CAP_HEIGHT = 0.15F;
   static final float PEAK = 0.16F;
   static final float PEAK_DIP = 0.03F;
   static final float PEAK_ANGLE = (float) (Math.PI * 3.0 / 2.0);
   static final float PEAK_SPREAD = 0.9599311F;
   static final float MAST = 0.07F;
   static final float MAST_HALF = 0.012F;
   static final float HUB = 0.024F;
   static final float BLADE = 0.22F;
   static final float BLADE_ROOT = 0.016F;
   static final float BLADE_TIP = 0.04F;
   private static final float BLADE_PITCH = 0.012F;
   static final float PROP_SPIN = 6.0F;
   static final float PROP_BOOST = 2.0F;
   private static final int CAP_PANELS = 6;
   private static final int CAP_RINGS = 6;
   private static final int PEAK_STEPS = 10;
   private static float propAngle;
   private static long propLast;
   private static float flowerAngle;
   private static float noteAngle;
   private static long flowerLast;
   private static long noteLast;
   private static final Identifier WHITE = SkyLyricsClient.id("textures/misc/white.png");
   private final LyricsRenderer lyrics;
   private static final String GUARD = "hat";

   public HatLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, LyricsRenderer lyrics) {
      super(parent);
      this.lyrics = lyrics;
   }

   static boolean headCovered(boolean armorEmpty, boolean itemEmpty, boolean skull) {
      return !armorEmpty || !itemEmpty || skull;
   }

   static float hatScale(boolean headCovered) {
      return headCovered ? 1.15F : 1.0F;
   }

   static float hatScale(boolean headCovered, boolean skull) {
      return skull ? 1.1875F : hatScale(headCovered);
   }

   static float hatPivot(boolean skull) {
      return skull ? 0.0F : -0.25F;
   }

   private static void submitPart(SubmitNodeCollector out, PoseStack pose, RenderType type, HatLayer.HatPart part) {
      out.submitCustomGeometry(pose, type, part);
   }

   private static RenderType paint() {
      return RenderTypes.textBackground();
   }

   public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yaw, float pitch) {
      SkyLyricsConfig cfg = SkyLyricsConfig.get();
      Minecraft mc = Minecraft.getInstance();
      if (cfg.hat != SkyLyricsConfig.Hat.NONE && !state.isInvisible && mc.player != null && state.id == mc.player.getId()) {
         float still = Calm.motion();
         Guard.run("hat", () -> {
            float since = cfg.hatPulse ? this.lyrics.secondsSinceLineChange() : Float.NaN;
            float bright = brightness(since);
            int rgb = this.lyrics.color();
            int glow = 0xFF000000 | LyricsRenderer.mix(rgb, 16777215, 0.55F * bright);
            pose.pushPose();

            try {
               this.getParentModel().root().translateAndRotate(pose);
               this.getParentModel().translateToHead(pose);
               boolean skull = state.wornHeadType != null;
               float scale = hatScale(headCovered(state.headEquipment.isEmpty(), state.headItem.isEmpty(), skull), skull);
               if (scale != 1.0F) {
                  float pivot = hatPivot(skull);
                  pose.translate(0.0F, pivot, 0.0F);
                  pose.scale(scale, scale, scale);
                  pose.translate(0.0F, -pivot, 0.0F);
               }

               switch (cfg.hat) {
                  case HALO:
                     pose.translate(0.0F, -0.67F, 0.0F);
                     submitPart(out, pose, paint(), (p, vc) -> tube(p, vc, 0.27F, 0.022F, 0.0F, glow, 15728880));
                     int shine = Math.round(150.0F * bright) << 24 | rgb;
                     submitPart(out, pose, RenderTypes.lightning(), (p, vc) -> shine(p, vc, 0.27F, 0.11F, shine));
                     break;
                  case HEADPHONES:
                     submitPart(out, pose, paint(), (p, vc) -> headphones(p, vc, light, glow));

                     for (int side = -1; side <= 1; side += 2) {
                        pose.pushPose();

                        try {
                           pose.translate((float)side * 0.333F, -0.23F, 0.0F);
                           pose.mulPose(Axis.ZP.rotationDegrees(90.0F));
                           submitPart(out, pose, paint(), (p, vc) -> tube(p, vc, 0.065F, 0.011F, 0.0F, glow, 15728880));
                        } finally {
                           pose.popPose();
                        }
                     }
                     break;
                  case CONICAL:
                     submitPart(out, pose, paint(), (p, vc) -> conical(p, vc, light, glow));
                     break;
                  case CROWN:
                     submitPart(out, pose, paint(), (p, vc) -> crown(p, vc, light, glow));
                     break;
                  case CAT_EARS:
                     submitPart(out, pose, paint(), (p, vc) -> catEars(p, vc, light, glow));
                     break;
                  case PUMPKIN:
                     submitPart(out, pose, paint(), (p, vc) -> pumpkin(p, vc, light, glow));
                     break;
                  case TOP_HAT:
                     submitPart(out, pose, paint(), (p, vc) -> topHat(p, vc, light, glow));
                     break;
                  case DEVIL_HORNS:
                     submitPart(out, pose, paint(), (p, vc) -> horns(p, vc, light, glow));
                     break;
                  case SHADES:
                     submitPart(out, pose, paint(), (p, vc) -> shades(p, vc, light, glow));
                     break;
                  case ANTENNAE: {
                     float t = seconds();
                     float pop = swell(since, 0.35F);

                     for (int side = -1; side <= 1; side += 2) {
                        pose.pushPose();

                        try {
                           pose.translate((float)side * 0.12F, -0.5F, 0.0F);
                           float wobble = still * 6.0F * Mth.sin((double)(t * 3.0F + (float)side));
                           pose.mulPose(Axis.ZP.rotationDegrees((float)side * 14.0F + wobble));
                           submitPart(out, pose, paint(), (p, vc) -> antenna(p, vc, light, glow, pop));
                        } finally {
                           pose.popPose();
                        }
                     }
                     break;
                  }
                  case FLOWER_CROWN: {
                     long nowF = System.nanoTime();
                     flowerAngle = spinTurn(flowerAngle, flowerLast == 0L ? 0.0F : (float)(nowF - flowerLast) / 1.0E9F, 0.4F, still);
                     flowerLast = nowF;
                     float spin = flowerAngle;
                     float pop = swell(since, 0.25F);
                     int pale = 0xFF000000 | LyricsRenderer.mix(glow & 16777215, 16777215, 0.45F);
                     submitPart(out, pose, paint(), (p, vc) -> flowerCrown(p, vc, light, glow, pale, spin, pop));
                     break;
                  }
                  case MUSIC_NOTES: {
                     float t = seconds();
                     long nowN = System.nanoTime();
                     noteAngle = spinTurn(noteAngle, noteLast == 0L ? 0.0F : (float)(nowN - noteLast) / 1.0E9F, 0.6F, still);
                     noteLast = nowN;
                     float orbit = noteAngle;
                     float pop = swell(since, 0.2F);

                     for (int i = 0; i < 3; i++) {
                        boolean pair = i % 2 == 1;
                        float phase = (float)i * (float) (Math.PI * 2) / 3.0F;
                        pose.pushPose();

                        try {
                           pose.translate(0.0F, -0.34F + still * 0.035F * Mth.sin((double)(t * 2.2F + phase * 2.0F)), 0.0F);
                           pose.mulPose(Axis.YP.rotation(orbit + phase));
                           pose.translate(0.0F, 0.0F, 0.42F);
                           pose.mulPose(Axis.ZP.rotation(still * 0.2F * Mth.sin((double)(t * 1.6F + phase))));
                           pose.scale(pop, pop, pop);
                           submitPart(out, pose, paint(), (p, vc) -> note(p, vc, pair, glow));
                        } finally {
                           pose.popPose();
                        }
                     }
                     break;
                  }
                  case PROPELLER_CAP:
                     long now = System.nanoTime();
                     propAngle = propellerTurn(propAngle, propLast == 0L ? 0.0F : (float)(now - propLast) / 1.0E9F * still, since);
                     propLast = now;
                     submitPart(out, pose, paint(), (p, vc) -> propellerCap(p, vc, light, glow));
                     pose.pushPose();

                     try {
                        pose.translate(0.0F, -0.75500005F, 0.0F);
                        pose.mulPose(Axis.YP.rotation(propAngle));
                        submitPart(out, pose, paint(), (p, vc) -> blades(p, vc, light, glow));
                     } finally {
                        pose.popPose();
                     }
                  case NONE:
               }
            } finally {
               pose.popPose();
            }
         });
      }
   }

   static float brightness(float since) {
      return Float.isNaN(since) ? 0.85F : 0.7F + 0.3F * LyricsRenderer.pulse(since);
   }

   static float swell(float since, float amount) {
      return Float.isNaN(since) ? 1.0F : 1.0F + amount * (brightness(since) - 0.7F) / 0.3F;
   }

   private static void tube(Pose p, VertexConsumer vc, float radius, float half, float y, int argb, int light) {
      for (int i = 0; i < 40; i++) {
         float a0 = (float)i * (float) (Math.PI * 2) / 40.0F;
         float a1 = (float)(i + 1) * (float) (Math.PI * 2) / 40.0F;
         float c0 = Mth.cos((double)a0);
         float s0 = Mth.sin((double)a0);
         float c1 = Mth.cos((double)a1);
         float s1 = Mth.sin((double)a1);
         float in = radius - half;
         float out = radius + half;
         quad(p, vc, light, argb, argb, c0, s0, c1, s1, in, out, y - half, y - half);
         quad(p, vc, light, argb, argb, c0, s0, c1, s1, in, out, y + half, y + half);
         quad(p, vc, light, argb, argb, c0, s0, c1, s1, out, out, y - half, y + half);
         quad(p, vc, light, argb, argb, c0, s0, c1, s1, in, in, y - half, y + half);
      }
   }

   private static void shine(Pose p, VertexConsumer vc, float radius, float reach, int argb) {
      int clear = argb & 16777215;

      for (int i = 0; i < 40; i++) {
         float a0 = (float)i * (float) (Math.PI * 2) / 40.0F;
         float a1 = (float)(i + 1) * (float) (Math.PI * 2) / 40.0F;
         float c0 = Mth.cos((double)a0);
         float s0 = Mth.sin((double)a0);
         float c1 = Mth.cos((double)a1);
         float s1 = Mth.sin((double)a1);
         quad(p, vc, 15728880, argb, clear, c0, s0, c1, s1, radius, radius - reach, 0.0F, 0.0F);
         quad(p, vc, 15728880, argb, clear, c0, s0, c1, s1, radius, radius + reach, 0.0F, 0.0F);
         quad(p, vc, 15728880, argb, clear, c0, s0, c1, s1, radius, radius, 0.0F, -reach * 0.6F);
         quad(p, vc, 15728880, argb, clear, c0, s0, c1, s1, radius, radius, 0.0F, reach * 0.6F);
      }
   }

   private static void quad(
      Pose p, VertexConsumer vc, int light, int from, int to, float c0, float s0, float c1, float s1, float r0, float r1, float y0, float y1
   ) {
      face(p, vc, light, from, to, c0 * r0, y0, s0 * r0, c1 * r0, y0, s1 * r0, c1 * r1, y1, s1 * r1, c0 * r1, y1, s0 * r1);
   }

   static void face(
      Pose p,
      VertexConsumer vc,
      int light,
      int from,
      int to,
      float x0,
      float y0,
      float z0,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3
   ) {
      vc.addVertex(p, x0, y0, z0).setColor(from).setUv(0.5F, 0.5F).setLight(light);
      vc.addVertex(p, x1, y1, z1).setColor(from).setUv(0.5F, 0.5F).setLight(light);
      vc.addVertex(p, x2, y2, z2).setColor(to).setUv(0.5F, 0.5F).setLight(light);
      vc.addVertex(p, x3, y3, z3).setColor(to).setUv(0.5F, 0.5F).setLight(light);
      vc.addVertex(p, x3, y3, z3).setColor(to).setUv(0.5F, 0.5F).setLight(light);
      vc.addVertex(p, x2, y2, z2).setColor(to).setUv(0.5F, 0.5F).setLight(light);
      vc.addVertex(p, x1, y1, z1).setColor(from).setUv(0.5F, 0.5F).setLight(light);
      vc.addVertex(p, x0, y0, z0).setColor(from).setUv(0.5F, 0.5F).setLight(light);
   }

   private static void box(Pose p, VertexConsumer vc, int light, int argb, float x0, float y0, float z0, float x1, float y1, float z1) {
      face(p, vc, light, argb, argb, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0);
      face(p, vc, light, argb, argb, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
      face(p, vc, light, argb, argb, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
      face(p, vc, light, argb, argb, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0);
      face(p, vc, light, argb, argb, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
      face(p, vc, light, argb, argb, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1);
   }

   private static void headphones(Pose p, VertexConsumer vc, int light, int glow) {
      for (int side = -1; side <= 1; side += 2) {
         box(p, vc, light, -14408658, (float)side * 0.27F, -0.34F, -0.099F, (float)side * 0.33F, -0.120000005F, 0.099F);
      }

      float rx = 0.3F;
      float ry = 0.37F;
      float t = 0.03F;
      float w = 0.035F;
      float line = 0.012F;
      int n = 20;

      for (int i = 0; i < n; i++) {
         float[] a = bandPoint((float)i * (float) Math.PI / (float)n, rx, ry);
         float[] b = bandPoint((float)(i + 1) * (float) Math.PI / (float)n, rx, ry);
         float ax = a[0];
         float ay = a[1];
         float bx = b[0];
         float by = b[1];
         float ox0 = ax + a[2] * t;
         float oy0 = ay + a[3] * t;
         float ox1 = bx + b[2] * t;
         float oy1 = by + b[3] * t;
         face(p, vc, light, -14408658, -14408658, ax, ay, -w, bx, by, -w, bx, by, w, ax, ay, w);
         face(p, vc, light, -14408658, -14408658, ox0, oy0, -w, ox1, oy1, -w, ox1, oy1, w, ox0, oy0, w);
         face(p, vc, light, -14408658, -14408658, ax, ay, -w, bx, by, -w, ox1, oy1, -w, ox0, oy0, -w);
         face(p, vc, light, -14408658, -14408658, ax, ay, w, bx, by, w, ox1, oy1, w, ox0, oy0, w);
         float e = t + 0.003F;
         face(
            p,
            vc,
            15728880,
            glow,
            glow,
            ax + a[2] * e,
            ay + a[3] * e,
            -line,
            bx + b[2] * e,
            by + b[3] * e,
            -line,
            bx + b[2] * e,
            by + b[3] * e,
            line,
            ax + a[2] * e,
            ay + a[3] * e,
            line
         );
      }
   }

   static float[] bandPoint(float a, float rx, float ry) {
      float c = Mth.cos((double)a);
      float s = Mth.sin((double)a);
      float nx = c / rx;
      float ny = -s / ry;
      float len = Mth.sqrt(nx * nx + ny * ny);
      return new float[]{rx * c, -0.23F - ry * s, nx / len, ny / len};
   }

   private static void conical(Pose p, VertexConsumer vc, int light, int glow) {
      for (int i = 0; i < 40; i++) {
         float a0 = (float)i * (float) (Math.PI * 2) / 40.0F;
         float a1 = (float)(i + 1) * (float) (Math.PI * 2) / 40.0F;
         float c0 = Mth.cos((double)a0);
         float s0 = Mth.sin((double)a0);
         float c1 = Mth.cos((double)a1);
         float s1 = Mth.sin((double)a1);
         int straw = i % 2 == 0 ? -2574216 : -3759006;
         quad(p, vc, light, straw, -1651566, c0, s0, c1, s1, 0.5F, 0.0F, -0.45F, -0.82F);
         float y0 = -0.52F;
         float y1 = -0.55F;
         quad(p, vc, 15728880, glow, glow, c0, s0, c1, s1, coneRadius(y0) + 0.004F, coneRadius(y1) + 0.004F, y0, y1);
      }

      tube(p, vc, 0.5F, 0.01F, -0.45F, glow, 15728880);
   }

   static float coneRadius(float y) {
      return 0.5F * Mth.clamp((y - -0.82F) / 0.37F, 0.0F, 1.0F);
   }

   private static void crown(Pose p, VertexConsumer vc, int light, int glow) {
      float r = 0.275F;
      float bottom = -0.47F;
      float top = -0.59000003F;
      float tip = -0.71F;

      for (int i = 0; i < 40; i++) {
         float a0 = (float)i * (float) (Math.PI * 2) / 40.0F;
         float a1 = (float)(i + 1) * (float) (Math.PI * 2) / 40.0F;
         quad(p, vc, light, -4158934, -868018, Mth.cos((double)a0), Mth.sin((double)a0), Mth.cos((double)a1), Mth.sin((double)a1), r, r, bottom, top);
      }

      float half = (float) (Math.PI / 10);
      float gemY = (bottom + top) / 2.0F;
      float gemH = 0.032F;
      float gemA = gemH / r;
      float gr = r + 0.004F;

      for (int k = 0; k < 8; k++) {
         float a = (float)k * (float) (Math.PI * 2) / 8.0F;
         float l = a - half;
         float rt = a + half;
         face(
            p,
            vc,
            light,
            -868018,
            -8054,
            Mth.cos((double)l) * r,
            top,
            Mth.sin((double)l) * r,
            Mth.cos((double)rt) * r,
            top,
            Mth.sin((double)rt) * r,
            Mth.cos((double)a) * r,
            tip,
            Mth.sin((double)a) * r,
            Mth.cos((double)a) * r,
            tip,
            Mth.sin((double)a) * r
         );
         face(
            p,
            vc,
            15728880,
            glow,
            glow,
            Mth.cos((double)a) * gr,
            gemY - gemH,
            Mth.sin((double)a) * gr,
            Mth.cos((double)(a + gemA)) * gr,
            gemY,
            Mth.sin((double)(a + gemA)) * gr,
            Mth.cos((double)a) * gr,
            gemY + gemH,
            Mth.sin((double)a) * gr,
            Mth.cos((double)(a - gemA)) * gr,
            gemY,
            Mth.sin((double)(a - gemA)) * gr
         );
      }
   }

   static float[] ear(float side) {
      float c = side * 0.15F;
      return new float[]{c - 0.09F, c + 0.09F, c + side * 0.035F, -0.7F};
   }

   private static void catEars(Pose p, VertexConsumer vc, int light, int glow) {
      float base = -0.49F;
      float z = 0.02F;

      for (float side : new float[]{-1.0F, 1.0F}) {
         float[] e = ear(side);
         face(p, vc, light, -14409682, -14409682, e[0], base, z, e[1], base, z, e[2], e[3], z, e[2], e[3], z);
         float in = 0.045F;
         float mid = (e[0] + e[1]) / 2.0F;
         face(
            p,
            vc,
            15728880,
            glow,
            glow,
            e[0] + in,
            base - 0.015F,
            z - 0.004F,
            e[1] - in,
            base - 0.015F,
            z - 0.004F,
            Mth.lerp(0.25F, e[2], mid),
            e[3] + 0.06F,
            z - 0.004F,
            Mth.lerp(0.25F, e[2], mid),
            e[3] + 0.06F,
            z - 0.004F
         );
      }
   }

   private static void antenna(Pose p, VertexConsumer vc, int light, int glow, float pop) {
      float s = 0.011F;
      float b = 0.045F * pop;
      float top = -0.36F;
      box(p, vc, light, -14408658, -s, top, -s, s, 0.0F, s);
      box(p, vc, 15728880, glow, -b, top - b, -b, b, top + b, b);
   }

   private static void flowerCrown(Pose p, VertexConsumer vc, int light, int glow, int pale, float spin, float pop) {
      tube(p, vc, 0.27F, 0.011F, -0.545F, -11572693, light);
      float tilt = (float)Math.toRadians(35.0);
      float up = Mth.sin((double)tilt);
      float out = Mth.cos((double)tilt);

      for (int i = 0; i < 8; i++) {
         float a = (float)i * (float) (Math.PI * 2) / 8.0F - (float) (Math.PI / 2);
         float c = Mth.cos((double)a);
         float s = Mth.sin((double)a);
         float tx = -s;
         float tz = c;
         float vx = -up * c;
         float vy = -out;
         float vz = -up * s;
         float cx = c * 0.29F;
         float cy = -0.56F;
         float cz = s * 0.29F;
         int petal = i % 2 == 0 ? glow : pale;
         int heart = 0xFF000000 | LyricsRenderer.mix(petal & 16777215, 16777215, 0.5F);
         float turn = (i % 2 == 0 ? spin : -spin) + (float)i;
         float n = 0.01F * pop;
         float f = 0.05F * pop;
         float wn = 0.006F * pop;
         float wf = 0.019F * pop;

         for (int k = 0; k < 5; k++) {
            float phi = turn + (float)k * (float) (Math.PI * 2) / 5.0F;
            float dc = Mth.cos((double)phi);
            float ds = Mth.sin((double)phi);
            float ax = dc * tx + ds * vx;
            float ay = ds * vy;
            float az = dc * tz + ds * vz;
            float bx = -ds * tx + dc * vx;
            float by = dc * vy;
            float bz = -ds * tz + dc * vz;
            face(
               p,
               vc,
               15728880,
               heart,
               petal,
               cx + ax * n - bx * wn,
               cy + ay * n - by * wn,
               cz + az * n - bz * wn,
               cx + ax * n + bx * wn,
               cy + ay * n + by * wn,
               cz + az * n + bz * wn,
               cx + ax * f + bx * wf,
               cy + ay * f + by * wf,
               cz + az * f + bz * wf,
               cx + ax * f - bx * wf,
               cy + ay * f - by * wf,
               cz + az * f - bz * wf
            );
         }

         float r = 0.013F * pop;
         box(p, vc, 15728880, -8054, cx - r, cy - r, cz - r, cx + r, cy + r, cz + r);
         float b = a + (float) (Math.PI / 8);
         float bc = Mth.cos((double)b);
         float bs = Mth.sin((double)b);
         float lx = bc * 0.27F;
         float lz = bs * 0.27F;
         float half = 0.0375F;
         face(
            p,
            vc,
            light,
            -11572693,
            -8543414,
            lx + bs * half,
            -0.545F,
            lz - bc * half,
            lx + bc * 0.018F,
            -0.555F,
            lz + bs * 0.018F,
            lx - bs * half,
            -0.57F,
            lz + bc * half,
            lx - bc * 0.018F,
            -0.555F,
            lz - bs * 0.018F
         );
      }
   }

   private static void topHat(Pose p, VertexConsumer vc, int light, int glow) {
      float brim = -0.535F;
      float top = brim - 0.38F;
      float r = 0.27F;

      for (int i = 0; i < 40; i++) {
         float a0 = (float)i * (float) (Math.PI * 2) / 40.0F;
         float a1 = (float)(i + 1) * (float) (Math.PI * 2) / 40.0F;
         float c0 = Mth.cos((double)a0);
         float s0 = Mth.sin((double)a0);
         float c1 = Mth.cos((double)a1);
         float s1 = Mth.sin((double)a1);
         quad(p, vc, light, -14408658, -12961206, c0, s0, c1, s1, r, r, brim, top);
         quad(p, vc, light, -12961206, -12961206, c0, s0, c1, s1, r, 0.0F, top, top);
         quad(p, vc, light, -14408658, -14408658, c0, s0, c1, s1, 0.43F, r, brim, brim);
         quad(p, vc, 15728880, glow, glow, c0, s0, c1, s1, r + 0.004F, r + 0.004F, brim - 0.025F, brim - 0.08F);
      }

      tube(p, vc, 0.43F, 0.008F, brim, glow, 15728880);
   }

   private static void shades(Pose p, VertexConsumer vc, int light, int glow) {
      float rimZ = -0.29099998F;
      float shineZ = -0.297F;
      float r = 0.014F;
      int shine = 1610612736 | LyricsRenderer.mix(glow & 16777215, 16777215, 0.6F);

      for (int side = -1; side <= 1; side += 2) {
         float in = (float)side * 0.03F;
         float out = (float)side * 0.225F;
         float inLow = (float)side * 0.05F;
         float outLow = (float)side * 0.185F;
         face(
            p,
            vc,
            15728880,
            glow,
            glow,
            in - (float)side * r,
            -0.31F - r,
            rimZ,
            out + (float)side * r,
            -0.31F - r,
            rimZ,
            outLow + (float)side * r,
            -0.17500001F + r,
            rimZ,
            inLow - (float)side * r,
            -0.17500001F + r,
            rimZ
         );
         face(p, vc, light, -15724520, -15724520, in, -0.31F, -0.295F, out, -0.31F, -0.295F, outLow, -0.17500001F, -0.295F, inLow, -0.17500001F, -0.295F);
         float a = Mth.lerp(0.35F, in, out);
         float w = 0.03F;
         float drop = 0.045F;
         face(p, vc, 15728880, shine, shine, a, -0.298F, shineZ, a + w, -0.298F, shineZ, a + w - drop, -0.187F, shineZ, a - drop, -0.187F, shineZ);
         float x0 = Math.min(out, (float)side * 0.29F);
         float x1 = Math.max(out, (float)side * 0.29F);
         box(p, vc, 15728880, glow, x0, -0.31F - r, rimZ - 0.004F, x1, -0.298F, rimZ + 0.006F);
         float a0 = (float)side * 0.29F;
         float a1 = (float)side * 0.302F;
         box(p, vc, light, -15724520, Math.min(a0, a1), -0.31F - r, rimZ, Math.max(a0, a1), -0.3F, 0.12F);
      }

      box(p, vc, 15728880, glow, -0.03F, -0.31F - r, rimZ - 0.002F, 0.03F, -0.298F, rimZ + 0.004F);
   }

   static float propellerTurn(float angle, float dt, float since) {
      float speed = Float.isNaN(since) ? 6.0F : 6.0F * (1.0F + 2.0F * (brightness(since) - 0.7F) / 0.3F);
      return (angle + speed * Mth.clamp(dt, 0.0F, 0.1F)) % (float) (Math.PI * 2);
   }

   static float spinTurn(float angle, float dt, float speed, float still) {
      return (angle + speed * still * Mth.clamp(dt, 0.0F, 0.1F)) % (float) (Math.PI * 2);
   }

   private static void propellerCap(Pose p, VertexConsumer vc, int light, int glow) {
      for (int i = 0; i < 40; i++) {
         float a0 = (float)i * (float) (Math.PI * 2) / 40.0F;
         float a1 = (float)(i + 1) * (float) (Math.PI * 2) / 40.0F;
         float c0 = Mth.cos((double)a0);
         float s0 = Mth.sin((double)a0);
         float c1 = Mth.cos((double)a1);
         float s1 = Mth.sin((double)a1);
         int panel = i * 6 / 40 % 2 == 0 ? -14408658 : glow;

         for (int k = 0; k < 6; k++) {
            float f0 = (float)k * (float) (Math.PI / 2) / 6.0F;
            float f1 = (float)(k + 1) * (float) (Math.PI / 2) / 6.0F;
            quad(
               p,
               vc,
               light,
               panel,
               panel,
               c0,
               s0,
               c1,
               s1,
               0.31F * Mth.cos((double)f0),
               0.31F * Mth.cos((double)f1),
               -0.535F - 0.15F * Mth.sin((double)f0),
               -0.535F - 0.15F * Mth.sin((double)f1)
            );
         }
      }

      tube(p, vc, 0.31F, 0.008F, -0.541F, glow, 15728880);

      for (int i = 0; i < 10; i++) {
         float t0 = -1.0F + 2.0F * (float)i / 10.0F;
         float t1 = -1.0F + 2.0F * (float)(i + 1) / 10.0F;
         float a0 = (float) (Math.PI * 3.0 / 2.0) + t0 * 0.9599311F;
         float a1 = (float) (Math.PI * 3.0 / 2.0) + t1 * 0.9599311F;
         float l0 = 0.16F * Mth.cos((double)(t0 * (float) (Math.PI / 2)));
         float l1 = 0.16F * Mth.cos((double)(t1 * (float) (Math.PI / 2)));
         float r0 = 0.31F + l0;
         float r1 = 0.31F + l1;
         float y0 = -0.535F + 0.03F * l0 / 0.16F;
         float y1 = -0.535F + 0.03F * l1 / 0.16F;
         float c0 = Mth.cos((double)a0);
         float s0 = Mth.sin((double)a0);
         float c1 = Mth.cos((double)a1);
         float s1 = Mth.sin((double)a1);
         face(p, vc, light, -14408658, -12961206, c0 * 0.31F, -0.535F, s0 * 0.31F, c1 * 0.31F, -0.535F, s1 * 0.31F, c1 * r1, y1, s1 * r1, c0 * r0, y0, s0 * r0);
      }

      float apex = -0.68500006F;
      box(p, vc, light, -4158934, -0.012F, apex - 0.07F, -0.012F, 0.012F, apex + 0.01F, 0.012F);
   }

   private static void blades(Pose p, VertexConsumer vc, int light, int glow) {
      box(p, vc, light, -868018, -0.024F, -0.012F, -0.024F, 0.024F, 0.012F, 0.024F);
      int tip = 0xFF000000 | LyricsRenderer.mix(glow & 16777215, 16777215, 0.4F);

      for (int side = -1; side <= 1; side += 2) {
         float lead = (float)(-side) * 0.012F;
         face(
            p,
            vc,
            15728880,
            glow,
            tip,
            (float)side * 0.024F,
            -lead,
            (float)(-side) * 0.016F,
            (float)side * 0.024F,
            lead,
            (float)side * 0.016F,
            (float)side * 0.22F,
            lead,
            (float)side * 0.04F,
            (float)side * 0.22F,
            -lead,
            (float)(-side) * 0.04F
         );
      }
   }

   private static float seconds() {
      return (float)((double)System.nanoTime() / 1.0E9 % (Math.PI * 10));
   }

   private static void note(Pose p, VertexConsumer vc, boolean pair, int glow) {
      float d = 0.014F;
      float top = -0.24F;
      int heads = pair ? 2 : 1;

      for (int h = 0; h < heads; h++) {
         float x = ((float)h - (float)(heads - 1) / 2.0F) * 0.13F;
         box(p, vc, 15728880, glow, x - 0.045F, -0.025F, -d, x + 0.03F, 0.005F, d);
         box(p, vc, 15728880, glow, x - 0.035F, -0.035F, -d, x + 0.02F, 0.015F, d);
         box(p, vc, 15728880, glow, x + 0.012F, top, -d, x + 0.03F, -0.02F, d);
      }

      if (pair) {
         box(p, vc, 15728880, glow, -0.052999996F, top, -d, 0.095F, top + 0.035F, d);
      } else {
         box(p, vc, 15728880, glow, 0.03F, top, -d, 0.07F, top + 0.03F, d);
         box(p, vc, 15728880, glow, 0.055F, top + 0.02F, -d, 0.085F, top + 0.09F, d);
      }
   }

   private static void horns(Pose p, VertexConsumer vc, int light, int glow) {
      for (float side : new float[]{-1.0F, 1.0F}) {
         float[][] h = horn(side);

         for (int j = 0; j < 8; j++) {
            float[] a = h[j];
            float[] b = h[j + 1];
            boolean tip = j >= 6;
            int from = tip ? glow : (j % 2 == 0 ? -7727582 : -10875368);
            int to = j + 1 >= 6 ? glow : ((j + 1) % 2 == 0 ? -7727582 : -10875368);

            for (int i = 0; i < 10; i++) {
               float k0 = (float)i * (float) (Math.PI * 2) / 10.0F;
               float k1 = (float)(i + 1) * (float) (Math.PI * 2) / 10.0F;
               face(
                  p,
                  vc,
                  tip ? 15728880 : light,
                  from,
                  to,
                  ring(a, k0, 0),
                  ring(a, k0, 1),
                  ring(a, k0, 2),
                  ring(a, k1, 0),
                  ring(a, k1, 1),
                  ring(a, k1, 2),
                  ring(b, k1, 0),
                  ring(b, k1, 1),
                  ring(b, k1, 2),
                  ring(b, k0, 0),
                  ring(b, k0, 1),
                  ring(b, k0, 2)
               );
            }
         }
      }
   }

   static float[][] horn(float side) {
      float[][] points = new float[9][];
      float x = side * 0.14F;
      float y = -0.51F;
      float z = -0.06F;
      float step = 0.0375F;

      for (int j = 0; j <= 8; j++) {
         float t = (float)j / 8.0F;
         float angle = Mth.lerp(t, 40.0F, 105.0F) * (float) (Math.PI / 180.0);
         float out = side * Mth.cos((double)angle);
         float up = Mth.sin((double)angle);
         points[j] = new float[]{x, y, z, 0.06F * (1.0F - t) + 0.006F, out, up};
         x += out * step;
         y -= up * step;
      }

      return points;
   }

   private static float ring(float[] c, float k, int axis) {
      float across = Mth.cos((double)k) * c[3];
      float deep = Mth.sin((double)k) * c[3];

      return switch (axis) {
         case 0 -> c[0] + across * c[5];
         case 1 -> c[1] + across * c[4];
         default -> c[2] + deep;
      };
   }

   private static void pumpkin(Pose p, VertexConsumer vc, int light, int glow) {
      float h = 0.32F;
      float top = -0.57F;
      float bottom = 0.07F;

      for (int i = 0; i < 4; i++) {
         float a = -h + 2.0F * h * (float)i / 4.0F;
         float b = -h + 2.0F * h * (float)(i + 1) / 4.0F;
         int c = i % 2 == 0 ? -1867745 : -3578342;
         face(p, vc, light, c, c, a, top, -h, b, top, -h, b, bottom, -h, a, bottom, -h);
         face(p, vc, light, c, c, a, top, h, b, top, h, b, bottom, h, a, bottom, h);
         face(p, vc, light, c, c, -h, top, a, -h, top, b, -h, bottom, b, -h, bottom, a);
         face(p, vc, light, c, c, h, top, a, h, top, b, h, bottom, b, h, bottom, a);
         face(p, vc, light, c, c, a, top, -h, b, top, -h, b, top, h, a, top, h);
      }

      face(p, vc, light, -3578342, -3578342, -h, bottom, -h, h, bottom, -h, h, bottom, h, -h, bottom, h);
      box(p, vc, light, -11572693, -0.035F, top - 0.09F, -0.035F, 0.035F, top, 0.035F);
      float z = -h - 0.004F;

      for (float side : new float[]{-1.0F, 1.0F}) {
         float x0 = side * 0.05F;
         float x1 = side * 0.18F;
         face(p, vc, 15728880, glow, glow, x0, -0.22F, z, x1, -0.22F, z, (x0 + x1) / 2.0F, -0.35F, z, (x0 + x1) / 2.0F, -0.35F, z);
      }

      face(p, vc, 15728880, glow, glow, -0.03F, -0.15F, z, 0.03F, -0.15F, z, 0.0F, -0.2F, z, 0.0F, -0.2F, z);

      for (int k = 0; k < 5; k++) {
         float[] g = grinColumn(k);
         face(p, vc, 15728880, glow, glow, g[0], g[2], z, g[1], g[3], z, g[1], g[5], z, g[0], g[4], z);
      }
   }

   static float[] grinColumn(int k) {
      float width = 0.42F;
      float step = width / 5.0F;
      float x0 = -width / 2.0F + (float)k * step;
      float x1 = x0 + step;
      float lowerTop = k != 1 && k != 3 ? 0.0F : 0.035F;
      float raiseBottom = k == 2 ? 0.035F : 0.0F;
      return new float[]{x0, x1, grin(x0, -0.11F) + lowerTop, grin(x1, -0.11F) + lowerTop, grin(x0, -0.03F) - raiseBottom, grin(x1, -0.03F) - raiseBottom};
   }

   private static float grin(float x, float y) {
      float t = x / 0.21F;
      return y - 0.07F * t * t;
   }

   @FunctionalInterface
   interface HatPart extends CustomGeometryRenderer, BiConsumer<Pose, VertexConsumer> {
      @Override
      default void render(Pose pose, VertexConsumer vc) {
         Guard.run("hat", this, pose, vc);
      }
   }
}
