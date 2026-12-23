package dev.octoclient.heriumui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;
import org.joml.Vector2f;

public final class Smooth {
   private static final int CIRCLE_SIZE = 128;
   private static final Identifier CIRCLE = Identifier.fromNamespaceAndPath("sober", "dynamic/circle");
   private static final Identifier GLOW = Identifier.fromNamespaceAndPath("sober", "dynamic/glow");
   private static final int[] LOGO_SIZES = new int[]{512, 256, 128, 64, 32, 16};
   private static final Identifier[] LOGOS = new Identifier[LOGO_SIZES.length];
   private static final Identifier WAVE;
   private static final int WAVE_SIZE = 256;
   private static final Identifier TRIANGLE;
   private static final int TRIANGLE_SIZE = 128;
   private static final Map<Integer, Identifier> RINGS;
   private static final Map<Integer, Identifier> DISCS;
   private static final Map<Integer, Identifier> LENSES;
   private static final Map<Integer, Identifier> BRANDS;
   private static NativeImage brandSource;
   private static boolean brandFailed;
   private static boolean created;
   public static final int TOP_LEFT = 1;
   public static final int TOP_RIGHT = 2;
   public static final int BOTTOM_LEFT = 4;
   public static final int BOTTOM_RIGHT = 8;
   public static final int ALL = 15;
   private static final GuiBatch BATCH;
   private static final GuiQuads LINES;
   private static final float[] CENTER_UV;
   private static final int[] BRAND_STEPS;
   private static final Map<Integer, Identifier> BRAND_WHITE;
   private static final Map<Integer, Identifier> BRAND_STEP;

   private Smooth() {
   }

   public static void register(Identifier id, NativeImage image) {
      Minecraft.getInstance().getTextureManager().register(id, new Smooth.LinearTexture(id::toString, image));
   }

   static float pixelScale() {
      return Minecraft.getInstance().getWindow().getGuiScale();
   }

   private static void ensureCreated() {
      if (!created) {
         created = true;
         NativeImage circle = new NativeImage(128, 128, false);
         NativeImage glow = new NativeImage(128, 128, false);
         float center = 64.0F;

         for (int x = 0; x < 128; x++) {
            for (int y = 0; y < 128; y++) {
               float dx = x + 0.5F - center;
               float dy = y + 0.5F - center;
               float distance = (float)Math.sqrt(dx * dx + dy * dy);
               float coverage = Math.max(0.0F, Math.min(1.0F, center - distance));
               circle.setPixel(x, y, Math.round(coverage * 255.0F) << 24 | 16777215);
               float falloff = Math.max(0.0F, 1.0F - distance / center);
               glow.setPixel(x, y, Math.round(falloff * falloff * falloff * 255.0F) << 24 | 16777215);
            }
         }

         register(CIRCLE, circle);
         register(GLOW, glow);
         NativeImage wave = new NativeImage(256, 256, false);
         float waveCenter = 128.0F;

         for (int x = 0; x < 256; x++) {
            for (int y = 0; y < 256; y++) {
               float dx = x + 0.5F - waveCenter;
               float dy = y + 0.5F - waveCenter;
               float distance = (float)Math.sqrt(dx * dx + dy * dy) / waveCenter;
               float d = (distance - 0.9F) / 0.05F;
               float value = distance > 1.0F ? 0.0F : (float)Math.exp(-d * d);
               wave.setPixel(x, y, Math.round(value * 255.0F) << 24 | 16777215);
            }
         }

         register(WAVE, wave);
         NativeImage triangle = new NativeImage(128, 128, false);
         float pad = 7.68F;
         float ax = 64.0F;
         float ay = pad;
         float bx = 128.0F - pad;
         float by = 128.0F - pad;
         float qx = pad;
         float qy = 128.0F - pad;

         for (int x = 0; x < 128; x++) {
            for (int y = 0; y < 128; y++) {
               int hits = 0;

               for (int sx = 0; sx < 4; sx++) {
                  for (int sy = 0; sy < 4; sy++) {
                     float px = x + (sx + 0.5F) / 4.0F;
                     float py = y + (sy + 0.5F) / 4.0F;
                     float e1 = (bx - ax) * (py - ay) - (by - ay) * (px - ax);
                     float e2 = (qx - bx) * (py - by) - (qy - by) * (px - bx);
                     float e3 = (ax - qx) * (py - qy) - (ay - qy) * (px - qx);
                     if (e1 >= 0.0F && e2 >= 0.0F && e3 >= 0.0F) {
                        hits++;
                     }
                  }
               }

               triangle.setPixel(x, y, Math.round(hits * 255.0F / 16.0F) << 24 | 16777215);
            }
         }

         register(TRIANGLE, triangle);

         for (int i = 0; i < LOGO_SIZES.length; i++) {
            try (InputStream stream = Minecraft.getInstance()
                  .getResourceManager()
                  .open(Identifier.fromNamespaceAndPath("sober", "textures/gui/logo_" + LOGO_SIZES[i] + ".png"))) {
               register(LOGOS[i], NativeImage.read(stream));
            } catch (Exception e) {
               System.err.println("HeriumUI: could not load logo: " + e);
            }
         }
      }
   }

   private static int logoIndex(int size) {
      int pixels = (int)Math.ceil(size * Minecraft.getInstance().getWindow().getGuiScale());

      for (int i = LOGO_SIZES.length - 1; i >= 0; i--) {
         if (LOGO_SIZES[i] >= pixels) {
            return i;
         }
      }

      return 0;
   }

   private static int scale(GuiGraphics context) {
      Matrix3x2fStack m = context.pose();
      double zoom = Math.max(Math.sqrt(m.m00() * m.m00() + m.m01() * m.m01()), Math.sqrt(m.m10() * m.m10() + m.m11() * m.m11()));
      if (!(zoom > 0.01)) {
         zoom = 1.0;
      }

      Window window = Minecraft.getInstance().getWindow();
      double pixels = (double)window.getHeight() / Math.max(1, window.getGuiScaledHeight());
      return Math.max(2, Math.min(24, (int)Math.ceil(pixels * zoom * 3.0)));
   }

   private static Identifier disc(int radius, int requested, boolean ring) {
      int scale = Math.max(1, Math.min(requested, 1024 / Math.max(1, radius * 2)));
      int key = radius * 1000 + scale * 2 + (ring ? 1 : 0);
      return (ring ? RINGS : DISCS).computeIfAbsent(key, k -> {
         int size = radius * 2 * scale;
         NativeImage image = new NativeImage(size, size, false);
         float center = size / 2.0F;
         float inner = center - scale;

         for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
               float dx = x + 0.5F - center;
               float dy = y + 0.5F - center;
               float distance = (float)Math.sqrt(dx * dx + dy * dy);
               float coverage = Math.max(0.0F, Math.min(1.0F, center - distance + 0.5F));
               if (ring) {
                  coverage = Math.min(coverage, Math.max(0.0F, Math.min(1.0F, distance - inner + 0.5F)));
               }

               image.setPixel(x, y, Math.round(coverage * 255.0F) << 24 | 16777215);
            }
         }

         Identifier id = Identifier.fromNamespaceAndPath("sober", "dynamic/" + (ring ? "ring_" : "disc_") + radius + "_" + scale);
         register(id, image);
         return id;
      });
   }

   private static void solid(GuiBatch batch, int x1, int y1, int x2, int y2) {
      batch.quad(x1, y1, x2, y2, 0.5F, 0.5F, 0.5F, 0.5F);
   }

   private static void corners(GuiBatch batch, int x, int y, int w, int h, int r, int mask) {
      if ((mask & 1) != 0) {
         batch.quad(x, y, x + r, y + r, 0.0F, 0.0F, 0.5F, 0.5F);
      }

      if ((mask & 2) != 0) {
         batch.quad(x + w - r, y, x + w, y + r, 0.5F, 0.0F, 1.0F, 0.5F);
      }

      if ((mask & 4) != 0) {
         batch.quad(x, y + h - r, x + r, y + h, 0.0F, 0.5F, 0.5F, 1.0F);
      }

      if ((mask & 8) != 0) {
         batch.quad(x + w - r, y + h - r, x + w, y + h, 0.5F, 0.5F, 1.0F, 1.0F);
      }
   }

   public static void rect(GuiGraphics context, int x, int y, int w, int h, int r, int color, int mask) {
      if (color >>> 24 != 0 && w > 0 && h > 0) {
         ensureCreated();
         boolean stacked = (mask & 1) != 0 && (mask & 4) != 0 || (mask & 2) != 0 && (mask & 8) != 0;
         r = Math.max(0, Math.min(r, Math.min(w / 2, stacked ? h / 2 : h)));
         if (r != 0 && mask != 0) {
            GuiBatch batch = BATCH.reset();
            solid(batch, x + r, y, x + w - r, y + h);
            int leftTop = (mask & 1) != 0 ? y + r : y;
            int leftBottom = (mask & 4) != 0 ? y + h - r : y + h;
            int rightTop = (mask & 2) != 0 ? y + r : y;
            int rightBottom = (mask & 8) != 0 ? y + h - r : y + h;
            if (leftBottom > leftTop) {
               solid(batch, x, leftTop, x + r, leftBottom);
            }

            if (rightBottom > rightTop) {
               solid(batch, x + w - r, rightTop, x + w, rightBottom);
            }

            corners(batch, x, y, w, h, r, mask);
            batch.submitTextured(context, RenderPipelines.GUI_TEXTURED, disc(r, scale(context), false), color);
         } else {
            context.fill(x, y, x + w, y + h, color);
         }
      }
   }

   public static void circle(GuiGraphics context, int cx, int cy, int radius, int color) {
      rect(context, cx - radius, cy - radius, radius * 2, radius * 2, radius, color);
   }

   public static void ring(GuiGraphics context, int cx, int cy, int radius, int color) {
      outline(context, cx - radius, cy - radius, radius * 2, radius * 2, radius, color);
   }

   public static void orb(GuiGraphics context, int cx, int cy, int radius, int base) {
      circle(context, cx, cy + 1, radius + 1, 805306368);
      circle(context, cx, cy + 2, radius + 2, 335544320);
      circle(context, cx, cy, radius, base);
      glow(context, cx, cy - Math.round(radius * 0.45F), Math.round(radius * 0.72F), 486539263);
      ring(context, cx, cy, radius, 587202559);
   }

   public static void triangle(GuiGraphics context, float cx, float cy, float size, int color) {
      if (color >>> 24 != 0 && !(size <= 0.0F)) {
         ensureCreated();
         Matrix3x2fStack matrices = context.pose();
         matrices.pushMatrix();
         matrices.translate(cx, cy);
         float s = size / 16.0F;
         matrices.scale(s, s);
         context.blit(RenderPipelines.GUI_TEXTURED, TRIANGLE, -8, -8, 0.0F, 0.0F, 16, 16, 128, 128, 128, 128, color);
         matrices.popMatrix();
      }
   }

   public static void rect(GuiGraphics context, int x, int y, int w, int h, int r, int color) {
      if (color >>> 24 != 0 && w > 0 && h > 0) {
         ensureCreated();
         r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
         if (r == 0) {
            context.fill(x, y, x + w, y + h, color);
         } else {
            GuiBatch batch = BATCH.reset();
            solid(batch, x + r, y + r, x + w - r, y + h - r);
            edges(batch, x, y, w, h, r);
            corners(batch, x, y, w, h, r, 15);
            batch.submitTextured(context, RenderPipelines.GUI_TEXTURED, disc(r, scale(context), false), color);
         }
      }
   }

   private static void edges(GuiBatch batch, int x, int y, int w, int h, int r) {
      batch.quad(x + r, y, x + w - r, y + r, 0.5F, 0.0F, 0.5F, 0.5F);
      batch.quad(x + r, y + h - r, x + w - r, y + h, 0.5F, 0.5F, 0.5F, 1.0F);
      batch.quad(x, y + r, x + r, y + h - r, 0.0F, 0.5F, 0.5F, 0.5F);
      batch.quad(x + w - r, y + r, x + w, y + h - r, 0.5F, 0.5F, 1.0F, 0.5F);
   }

   public static void outline(GuiGraphics context, int x, int y, int w, int h, int r, int color) {
      if (color >>> 24 != 0 && w > 0 && h > 0) {
         ensureCreated();
         r = Math.max(1, Math.min(r, Math.min(w, h) / 2));
         GuiBatch batch = BATCH.reset();
         edges(batch, x, y, w, h, r);
         corners(batch, x, y, w, h, r, 15);
         batch.submitTextured(context, RenderPipelines.GUI_TEXTURED, disc(r, scale(context), true), color);
      }
   }

   public static void glass(GuiGraphics context, int x, int y, int w, int h, int r, int base) {
      glass(context, x, y, w, h, r, base, 1.0F);
   }

   public static void glass(GuiGraphics context, int x, int y, int w, int h, int r, int base, float opacity) {
      if (w > 0 && h > 0 && !(opacity <= 0.01F)) {
         r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
         rect(context, x, y + 1, w, h + 1, r, alphaOf(704643072, opacity));
         rect(context, x + 1, y + 2, w - 2, h + 2, r, alphaOf(335544320, opacity));
         rect(context, x, y, w, h, r, alphaOf(base, opacity));
         sheen(context, x, y, w, h, r, alphaOf(352321535, opacity));
         outline(context, x, y, w, h, r, alphaOf(520093695, opacity));
      }
   }

   private static Identifier lens(int radius, int requested, int kind) {
      int scale = Math.max(1, Math.min(requested, 1024 / Math.max(1, radius * 2)));
      int key = (radius * 100 + scale) * 4 + kind;
      return LENSES.computeIfAbsent(key, k -> {
         int size = radius * 2 * scale;
         NativeImage image = new NativeImage(size, size, false);
         float center = size / 2.0F;
         float line = scale;

         for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
               float dx = x + 0.5F - center;
               float dy = y + 0.5F - center;
               float distance = (float)Math.sqrt(dx * dx + dy * dy);
               float body = clamp(center - distance + 0.5F);
               float value = 0.0F;
               if (body > 0.0F) {
                  float rim = Math.min(body, clamp(distance - (center - line) + 0.5F));
                  float inner = Math.min(clamp(center - line - distance + 0.5F), clamp(distance - (center - line * 2.0F) + 0.5F));
                  float light = distance > 0.001F ? (-dx - dy) / (distance * 1.4142135F) : 0.0F;
                  float height = dy / center;
                  if (kind == 0) {
                     float edge = rim * (0.16F + 0.62F * (float)Math.pow(Math.max(0.0F, light), 2.2));
                     float second = inner * (0.04F + 0.1F * Math.max(0.0F, light));
                     float sheen = body * 0.085F * (float)Math.pow(clamp((0.3F - height) / 1.3F), 1.7);
                     value = 1.0F - (1.0F - edge) * (1.0F - second) * (1.0F - sheen);
                  } else if (kind == 1) {
                     value = rim * 0.55F * (float)Math.pow(Math.max(0.0F, -light), 2.0);
                  } else {
                     value = body * 0.11F * (float)Math.pow(clamp((height - 0.1F) / 0.9F), 2.0);
                  }
               }

               image.setPixel(x, y, Math.round(clamp(value) * 255.0F) << 24 | 16777215);
            }
         }

         Identifier id = Identifier.fromNamespaceAndPath("sober", "dynamic/lens_" + kind + "_" + radius + "_" + scale);
         register(id, image);
         return id;
      });
   }

   private static float clamp(float value) {
      return Math.max(0.0F, Math.min(1.0F, value));
   }

   private static void lens(GuiGraphics context, int x, int y, int w, int h, int kind, int color) {
      if (color >>> 24 != 0) {
         int radius = Math.max(1, Math.min(w, h) / 2);
         GuiBatch batch = BATCH.reset();
         if (w >= h) {
            batch.quad(x, y, x + radius, y + h, 0.0F, 0.0F, 0.5F, 1.0F);
            batch.quad(x + radius, y, x + w - radius, y + h, 0.5F, 0.0F, 0.5F, 1.0F);
            batch.quad(x + w - radius, y, x + w, y + h, 0.5F, 0.0F, 1.0F, 1.0F);
         } else {
            batch.quad(x, y, x + w, y + radius, 0.0F, 0.0F, 1.0F, 0.5F);
            batch.quad(x, y + radius, x + w, y + h - radius, 0.0F, 0.5F, 1.0F, 0.5F);
            batch.quad(x, y + h - radius, x + w, y + h, 0.0F, 0.5F, 1.0F, 1.0F);
         }

         batch.submitTextured(context, RenderPipelines.GUI_TEXTURED, lens(radius, scale(context), kind), color);
      }
   }

   private static float bend(int w, int h) {
      return Math.max(2.0F, Math.min(13.0F, Math.min(w, h) * 0.13F));
   }

   private static void liquidRound(GuiGraphics context, int x, int y, int w, int h, int r, float opacity, boolean blurred) {
      Backdrop.draw(context, x, y, w, h, r, opacity, bend(w, h));
      rect(context, x, y, w, h, r, alphaOf((blurred ? 1543503872 : 1677721600) | Theme.glassTint(), opacity));
      rect(context, x, y, w, h, r, alphaOf(150994943, opacity));
      lens(context, x, y, w, h, 2, alphaOf(-16777216, opacity));
      lens(context, x, y, w, h, 0, alphaOf(-1, opacity));
      lens(context, x, y, w, h, 1, alphaOf(0xFF000000 | Theme.glassRim(), opacity));
   }

   public static void liquid(GuiGraphics context, int x, int y, int w, int h, int r, float opacity, boolean blurred) {
      liquid(context, x, y, w, h, r, opacity, blurred, true);
   }

   public static void liquid(GuiGraphics context, int x, int y, int w, int h, int r, float opacity, boolean blurred, boolean shine) {
      if (w > 0 && h > 0 && !(opacity <= 0.01F)) {
         r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
         liquidBody(context, x, y, w, h, r, opacity, blurred);
         if (shine && Theme.shimmer()) {
            shimmer(context, x, y, w, h, opacity);
         }
      }
   }

   public static void shimmer(GuiGraphics context, int x, int y, int w, int h, float opacity) {
      if (w > 6 && h > 6 && !(opacity <= 0.01F)) {
         double seconds = System.nanoTime() / 1.0E9;
         float cycle = 4.6F;
         float run = 1.5F;
         float t = (float)((seconds + x * 0.003 + y * 0.0015) % cycle);
         if (!(t > run)) {
            float p = t / run;
            float eased = p * p * (3.0F - 2.0F * p);
            float slant = h * 0.6F;
            float travel = w + slant * 2.0F + 24.0F;
            float cx = x - slant - 12.0F + travel * eased;
            float strength = opacity * (float)Math.sin(p * Math.PI);
            int soft = alphaOf(587202559, strength);
            int line = alphaOf(1191182335, strength);
            float band = Math.max(6.0F, Math.min(h * 0.5F, 22.0F));
            context.enableScissor(x + 1, y + 1, x + w - 1, y + h - 1);
            polyline(
               context,
               new float[]{cx - slant / 2.0F, cx + slant / 2.0F},
               new float[]{y + h + 2.0F, y - 2.0F},
               new float[]{band, band},
               new int[]{soft, soft},
               2
            );
            polyline(
               context,
               new float[]{cx - slant / 2.0F + band * 0.7F, cx + slant / 2.0F + band * 0.7F},
               new float[]{y + h + 2.0F, y - 2.0F},
               new float[]{1.4F, 1.4F},
               new int[]{line, line},
               2
            );
            context.disableScissor();
         }
      }
   }

   private static void liquidBody(GuiGraphics context, int x, int y, int w, int h, int r, float opacity, boolean blurred) {
      if (!Backdrop.glass(context, x, y, w, h, r, opacity, bend(w, h), Theme.glassTint())) {
         if (r > 2 && r * 2 >= Math.min(w, h) - 1) {
            liquidRound(context, x, y, w, h, r, opacity, blurred);
         } else {
            float bend = bend(w, h);
            Backdrop.draw(context, x, y, w, h, r, opacity, bend);
            rect(context, x, y, w, h, r, alphaOf((blurred ? 1543503872 : 1677721600) | Theme.glassTint(), opacity));
            rect(context, x, y, w, h, r, alphaOf(117440511, opacity));
            sheen(context, x, y, w, h, r, alphaOf(251658239, opacity));
            int depth = Math.max(2, h * 2 / 5);
            int inset = Math.max(1, r / 2);
            if (h > r * 2 + 2 && w > inset * 2) {
               context.fillGradient(x + inset, y + h - depth, x + w - inset, y + h - Math.max(1, r / 2), alphaOf(0, opacity), alphaOf(369098752, opacity));
            }

            int glowSteps = Math.max(1, Math.round(bend / 2.5F));

            for (int i = 0; i < glowSteps; i++) {
               int step = 3 + i * 2;
               if (w <= step * 2 + 2 || h <= step * 2 + 2) {
                  break;
               }

               float fall = 1.0F - (float)i / glowSteps;
               outline(
                  context,
                  x + step,
                  y + step,
                  w - step * 2,
                  h - step * 2,
                  Math.max(1, r - step),
                  alphaOf(Math.round(12.0F * fall * fall) << 24 | 16777215, opacity)
               );
            }

            outline(context, x, y, w, h, r, alphaOf(1090519039, opacity));
            if (w > 4 && h > 4) {
               outline(context, x + 1, y + 1, w - 2, h - 2, Math.max(1, r - 1), alphaOf(704643072, opacity));
            }

            if (w > 6 && h > 6) {
               outline(context, x + 2, y + 2, w - 4, h - 4, Math.max(1, r - 2), alphaOf(352321535, opacity));
            }

            int bright = alphaOf(-1090519041, opacity);
            int soft = alphaOf(2046820352 | Theme.glassRim(), opacity);
            int clear = alphaOf(16777215, opacity);
            arcs(context, x, y, w, h, r, bright, 1);
            arcs(context, x, y, w, h, r, soft, 8);
            int span = w - r * 2;
            int rise = h - r * 2;
            if (span > 2) {
               horizontalGradient(context, x + r, y, x + w - r, y + 1, bright, clear);
               horizontalGradient(context, x + r, y + h - 1, x + w - r, y + h, clear, soft);
            }

            if (span > 8 && h > 6) {
               int middle = x + r + span / 2;
               int line = alphaOf(788529151, opacity);
               horizontalGradient(context, x + r, y + 1, middle, y + 2, clear, line);
               horizontalGradient(context, middle, y + 1, x + w - r, y + 2, line, clear);
            }

            if (rise > 2) {
               context.fillGradient(x, y + r, x + 1, y + h - r, bright, clear);
               context.fillGradient(x + w - 1, y + r, x + w, y + h - r, clear, soft);
            }
         }
      }
   }

   public static void chip(GuiGraphics context, int x, int y, int w, int h, int r, float hover, float opacity) {
      if (w > 0 && h > 0 && !(opacity <= 0.01F)) {
         r = Math.max(1, Math.min(r, Math.min(w, h) / 2));
         rect(context, x, y, w, h, r, alphaOf(872415232, opacity));
         if (hover > 0.01F) {
            rect(context, x, y, w, h, r, alphaOf(Math.round(14.0F * hover) << 24 | 16777215, opacity));
         }

         int span = w - r * 2;
         if (span > 4 && h > 8) {
            int depth = Math.max(2, Math.min(6, h / 5));
            context.fillGradient(x + r / 2, y + 1, x + w - r / 2, y + 1 + depth, alphaOf(738197504, opacity), alphaOf(0, opacity));
         }

         outline(context, x, y, w, h, r, alphaOf(Math.round(22.0F + 38.0F * hover) << 24 | 16777215, opacity));
         if (span > 4 && h > 6) {
            int middle = x + r + span / 2;
            int clear = alphaOf(16777215, opacity);
            int line = alphaOf(Math.round(38.0F + 42.0F * hover) << 24 | 16777215, opacity);
            horizontalGradient(context, x + r, y + h - 1, middle, y + h, clear, line);
            horizontalGradient(context, middle, y + h - 1, x + w - r, y + h, line, clear);
         }
      }
   }

   private static void arcs(GuiGraphics context, int x, int y, int w, int h, int r, int color, int mask) {
      if (color >>> 24 != 0 && w > 0 && h > 0) {
         ensureCreated();
         r = Math.max(1, Math.min(r, Math.min(w, h) / 2));
         GuiBatch batch = BATCH.reset();
         corners(batch, x, y, w, h, r, mask);
         batch.submitTextured(context, RenderPipelines.GUI_TEXTURED, disc(r, scale(context), true), color);
      }
   }

   public static void sheen(GuiGraphics context, int x, int y, int w, int h, int r, int color) {
      if (color >>> 24 != 0 && w > 0 && h > 0) {
         int top = Math.max(1, r);
         rect(context, x, y, w, top, top, color, 3);
         int depth = Math.min(h - r, Math.max(top + 2, h * 3 / 5));
         if (depth > top) {
            context.fillGradient(x, y + top, x + w, y + depth, color, color & 16777215);
         }
      }
   }

   private static int alphaOf(int color, float opacity) {
      int a = Math.round((color >>> 24) * Math.max(0.0F, Math.min(1.0F, opacity)));
      return a << 24 | color & 16777215;
   }

   public static void polygon(GuiGraphics context, float[] corners, int color) {
      if (color >>> 24 != 0) {
         polygon(context, corners, new int[]{color, color, color, color});
      }
   }

   public static void polygon(GuiGraphics context, float[] corners, int[] colors) {
      if (corners.length >= 8 && colors.length >= 4) {
         ensureCreated();
         GuiQuads quads = LINES.reset();
         quads.quad(corners, CENTER_UV, colors);
         quads.submit(context, RenderPipelines.GUI_TEXTURED, CIRCLE);
      }
   }

   public static void polyline(GuiGraphics context, float[] xs, float[] ys, float[] widths, int[] colors, int count) {
      if (count >= 2) {
         ensureCreated();
         float feather = 1.1F / Math.max(0.5F, pixelsPerUnit(context));
         GuiQuads quads = LINES.reset();

         for (int i = 0; i + 1 < count; i++) {
            float x0 = xs[i];
            float y0 = ys[i];
            float x1 = xs[i + 1];
            float y1 = ys[i + 1];
            float dx = x1 - x0;
            float dy = y1 - y0;
            float length = (float)Math.sqrt(dx * dx + dy * dy);
            if (!(length < 1.0E-4F)) {
               float nx = -dy / length;
               float ny = dx / length;
               float h0 = widths[i] / 2.0F;
               float h1 = widths[i + 1] / 2.0F;
               int c0 = colors[i];
               int c1 = colors[i + 1];
               int t0 = c0 & 16777215;
               int t1 = c1 & 16777215;
               if (c0 >>> 24 != 0 || c1 >>> 24 != 0) {
                  quads.quad(
                     new float[]{x0 + nx * h0, y0 + ny * h0, x1 + nx * h1, y1 + ny * h1, x1 - nx * h1, y1 - ny * h1, x0 - nx * h0, y0 - ny * h0},
                     CENTER_UV,
                     new int[]{c0, c1, c1, c0}
                  );
                  float o0 = h0 + feather;
                  float o1 = h1 + feather;
                  quads.quad(
                     new float[]{x0 + nx * o0, y0 + ny * o0, x1 + nx * o1, y1 + ny * o1, x1 + nx * h1, y1 + ny * h1, x0 + nx * h0, y0 + ny * h0},
                     CENTER_UV,
                     new int[]{t0, t1, c1, c0}
                  );
                  quads.quad(
                     new float[]{x0 - nx * h0, y0 - ny * h0, x1 - nx * h1, y1 - ny * h1, x1 - nx * o1, y1 - ny * o1, x0 - nx * o0, y0 - ny * o0},
                     CENTER_UV,
                     new int[]{c0, c1, t1, t0}
                  );
               }
            }
         }

         quads.submit(context, RenderPipelines.GUI_TEXTURED, CIRCLE);
      }
   }

   public static void glow(GuiGraphics context, int cx, int cy, int radius, int color) {
      if (color >>> 24 != 0 && radius > 0) {
         ensureCreated();
         context.blit(RenderPipelines.GUI_TEXTURED, GLOW, cx - radius, cy - radius, 0.0F, 0.0F, radius * 2, radius * 2, 128, 128, 128, 128, color);
      }
   }

   public static void softDot(GuiGraphics context, float cx, float cy, float radius, int color) {
      if (color >>> 24 != 0 && !(radius <= 0.0F)) {
         ensureCreated();
         Matrix3x2fStack matrices = context.pose();
         matrices.pushMatrix();
         matrices.translate(cx, cy);
         float s = radius / 16.0F;
         matrices.scale(s, s);
         context.blit(RenderPipelines.GUI_TEXTURED, GLOW, -16, -16, 0.0F, 0.0F, 32, 32, 128, 128, 128, 128, color);
         matrices.popMatrix();
      }
   }

   public static void horizontalGradient(GuiGraphics context, int x1, int y1, int x2, int y2, int left, int right) {
      if (x2 > x1 && y2 > y1) {
         Matrix3x2fStack matrices = context.pose();
         matrices.pushMatrix();
         matrices.translate(x1, y2);
         matrices.rotate((float) (-Math.PI / 2));
         context.fillGradient(0, 0, y2 - y1, x2 - x1, left, right);
         matrices.popMatrix();
      }
   }

   public static void wave(GuiGraphics context, int cx, int cy, int radius, int color) {
      if (color >>> 24 != 0 && radius > 0) {
         ensureCreated();
         context.blit(RenderPipelines.GUI_TEXTURED, WAVE, cx - radius, cy - radius, 0.0F, 0.0F, radius * 2, radius * 2, 256, 256, 256, 256, color);
      }
   }

   public static void logo(GuiGraphics context, int x, int y, int size, int color) {
      if (color >>> 24 != 0) {
         ensureCreated();
         int index = logoIndex(size);
         int texture = LOGO_SIZES[index];
         context.blit(RenderPipelines.GUI_TEXTURED, LOGOS[index], x, y, 0.0F, 0.0F, size, size, texture, texture, texture, texture, color);
      }
   }

   public static void brand(GuiGraphics context, int x, int y, int size, float scale, int color) {
      if (color >>> 24 != 0) {
         int pixels = Math.max(8, Math.min(384, Math.round(size * scale * pixelScale())));
         Identifier texture = brandTexture(pixels);
         if (texture != null) {
            context.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0.0F, 0.0F, size, size, pixels, pixels, pixels, pixels, color);
         }
      }
   }

   private static Identifier brandTexture(int pixels) {
      Identifier cached = BRANDS.get(pixels);
      if (cached != null) {
         return cached;
      }

      label42:
      if (brandSource != null) {
         if (BRANDS.size() >= 12) {
            Iterator<Entry<Integer, Identifier>> oldest = BRANDS.entrySet().iterator();
            Minecraft.getInstance().getTextureManager().release(oldest.next().getValue());
            oldest.remove();
         }

         Identifier id = Identifier.fromNamespaceAndPath("sober", "dynamic/brand_" + pixels);
         register(id, downscale(brandSource, pixels, 1.7F));
         BRANDS.put(pixels, id);
         return id;
      } else {
         if (brandFailed) {
            return null;
         }

         try (InputStream stream = Minecraft.getInstance().getResourceManager().open(Identifier.fromNamespaceAndPath("sober", "textures/gui/brand.png"))) {
            brandSource = NativeImage.read(stream);
            break label42;
         } catch (Exception e) {
            brandFailed = true;
            System.err.println("HeriumUI: could not load brand logo: " + e);
            return null;
         }
      }

      return null;
   }

   public static void brandCrisp(GuiGraphics context, float x, float y, float size, int color) {
      if (color >>> 24 != 0 && !(size <= 0.0F)) {
         int pixels = Math.max(8, Math.min(384, Math.round(size * pixelsPerUnit(context))));
         Identifier texture = brandTexture(pixels);
         if (texture != null) {
            Window window = Minecraft.getInstance().getWindow();
            float ratio = (float)window.getHeight() / Math.max(1, window.getGuiScaledHeight());
            Matrix3x2fStack matrices = context.pose();
            Vector2f origin = matrices.transformPosition(x, y, new Vector2f());
            int left = Math.round(origin.x * ratio);
            int top = Math.round(origin.y * ratio);
            matrices.pushMatrix();
            matrices.identity();
            matrices.scale(1.0F / ratio, 1.0F / ratio);
            context.blit(RenderPipelines.GUI_TEXTURED, texture, left, top, 0.0F, 0.0F, pixels, pixels, pixels, pixels, pixels, pixels, color);
            matrices.popMatrix();
         }
      }
   }

   static float pixelsPerUnit(GuiGraphics context) {
      Matrix3x2fStack m = context.pose();
      double zoom = Math.max(Math.sqrt(m.m00() * m.m00() + m.m01() * m.m01()), Math.sqrt(m.m10() * m.m10() + m.m11() * m.m11()));
      if (!(zoom > 0.01)) {
         zoom = 1.0;
      }

      Window window = Minecraft.getInstance().getWindow();
      return (float)(zoom * window.getHeight() / Math.max(1, window.getGuiScaledHeight()));
   }

   static Identifier brandStep(float pixels, boolean white) {
      int step = BRAND_STEPS[BRAND_STEPS.length - 1];

      for (int candidate : BRAND_STEPS) {
         if (candidate >= pixels) {
            step = candidate;
            break;
         }
      }

      if (brandSource == null && brandTexture(step) == null) {
         return null;
      }

      int size = step;
      return (white ? BRAND_WHITE : BRAND_STEP).computeIfAbsent(size, k -> {
         NativeImage image = downscale(brandSource, size, 1.7F);
         if (white) {
            for (int y = 0; y < size; y++) {
               for (int x = 0; x < size; x++) {
                  image.setPixel(x, y, image.getPixel(x, y) & 0xFF000000 | 16777215);
               }
            }
         }

         Identifier id = Identifier.fromNamespaceAndPath("sober", "dynamic/brand_" + (white ? "white_" : "step_") + size);
         register(id, image);
         return id;
      });
   }

   private static NativeImage downscale(NativeImage source, int size, float boost) {
      int width = source.getWidth();
      int height = source.getHeight();
      float ratioX = (float)width / size;
      float ratioY = (float)height / size;
      NativeImage image = new NativeImage(size, size, false);

      for (int oy = 0; oy < size; oy++) {
         float y0 = oy * ratioY;
         float y1 = y0 + ratioY;

         for (int ox = 0; ox < size; ox++) {
            float x0 = ox * ratioX;
            float x1 = x0 + ratioX;
            double a = 0.0;
            double r = 0.0;
            double g = 0.0;
            double b = 0.0;
            double total = 0.0;

            for (int sy = (int)y0; sy < Math.min(height, (int)Math.ceil(y1)); sy++) {
               float wy = Math.min(y1, sy + 1) - Math.max(y0, sy);

               for (int sx = (int)x0; sx < Math.min(width, (int)Math.ceil(x1)); sx++) {
                  float w = wy * (Math.min(x1, sx + 1) - Math.max(x0, sx));
                  int argb = source.getPixel(sx, sy);
                  double alpha = (argb >>> 24) / 255.0 * w;
                  a += alpha;
                  r += (argb >> 16 & 0xFF) * alpha;
                  g += (argb >> 8 & 0xFF) * alpha;
                  b += (argb & 0xFF) * alpha;
                  total += w;
               }
            }

            if (!(a <= 0.0) && !(total <= 0.0)) {
               int alpha = (int)Math.round(Math.min(1.0, a / total * boost) * 255.0);
               image.setPixel(ox, oy, alpha << 24 | (int)Math.round(r / a) << 16 | (int)Math.round(g / a) << 8 | (int)Math.round(b / a));
            } else {
               image.setPixel(ox, oy, 0);
            }
         }
      }

      return image;
   }

   static {
      for (int i = 0; i < LOGO_SIZES.length; i++) {
         LOGOS[i] = Identifier.fromNamespaceAndPath("sober", "dynamic/logo_" + LOGO_SIZES[i]);
      }

      WAVE = Identifier.fromNamespaceAndPath("sober", "dynamic/wave");
      TRIANGLE = Identifier.fromNamespaceAndPath("sober", "dynamic/triangle");
      RINGS = new HashMap<>();
      DISCS = new HashMap<>();
      LENSES = new HashMap<>();
      BRANDS = new LinkedHashMap<>();
      BATCH = new GuiBatch();
      LINES = new GuiQuads();
      CENTER_UV = new float[]{0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F, 0.5F};
      BRAND_STEPS = new int[]{32, 48, 64, 96, 128, 192, 256, 384};
      BRAND_WHITE = new HashMap<>();
      BRAND_STEP = new HashMap<>();
   }

   private static final class LinearTexture extends DynamicTexture {
      LinearTexture(Supplier<String> name, NativeImage image) {
         super(name, image);
      }

      public GpuSampler getSampler() {
         return RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false);
      }
   }
}
