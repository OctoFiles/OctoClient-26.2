package dev.octoclient.util;

import dev.octoclient.module.render.ClearBackground;
import dev.octoclient.module.settings.ClientSettings;
import dev.octoclient.render.LiquidGlass;
import dev.octoclient.render.UiShapes;
import dev.octoclient.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

public final class Draw {
   private static final float ICON_EM = 24.0F;
   private static final float ICON_EM_BASE = 10.0F;

   private Draw() {
   }

   public static void roundedRect(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int r, int argb) {
      if (w > 0 && h > 0) {
         r = Math.min(r, Math.min(w, h) / 2);
         if (r <= 0) {
            gfx.fill(x, y, x + w, y + h, argb);
         } else {
            gfx.fill(x, y + r, x + w, y + h - r, argb);

            for (int i = 0; i < r; i++) {
               int inset = r - (int)Math.sqrt((double)r * (double)r - (double)(r - i - 1) * (double)(r - i - 1));
               gfx.fill(x + inset, y + i, x + w - inset, y + i + 1, argb);
               gfx.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, argb);
            }
         }
      }
   }

   public static void roundedRectGlow(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int r, int glowColor, int fillColor) {
      if (w > 0 && h > 0) {
         roundedRect(gfx, x - 2, y - 2, w + 4, h + 4, r + 2, Theme.withAlpha(glowColor, 40));
         roundedRect(gfx, x - 1, y - 1, w + 2, h + 2, r + 1, Theme.withAlpha(glowColor, 60));
         roundedRectBorder(gfx, x, y, w, h, r, Theme.withAlpha(glowColor, 120), fillColor);
      }
   }

   public static void shadowRect(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int r) {
      roundedRect(gfx, x + 3, y + 4, w, h, r, Theme.withAlpha(0, 60));
      roundedRect(gfx, x + 2, y + 3, w, h, r, Theme.withAlpha(0, 80));
   }

   public static void roundedRectBorder(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int r, int borderArgb, int fillArgb) {
      roundedRect(gfx, x, y, w, h, r, borderArgb);
      roundedRect(gfx, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), fillArgb);
   }

   public static void gradientPanel(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int r, int topArgb, int bottomArgb, int borderArgb) {
      roundedRect(gfx, x, y, w, h, r, borderArgb);

      for (int i = 1; i < h - 1; i++) {
         float t = (float)(i - 1) / (float)Math.max(1, h - 3);
         int color = Theme.mix(topArgb, bottomArgb, t);
         roundedRow(gfx, x + 1, y + i, w - 2, 1, r - 1, color);
      }
   }

   private static void roundedRow(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int r, int argb) {
      r = Math.min(r, w / 2);
      if (r <= 0) {
         gfx.fill(x, y, x + w, y + h, argb);
      } else {
         for (int i = 0; i < h; i++) {
            int inset = r - (int)Math.sqrt(Math.max(0.0, (double)r * (double)r - (double)(r - i - 1) * (double)(r - i - 1)));
            gfx.fill(x + inset, y + i, x + w - inset, y + i + 1, argb);
         }
      }
   }

   public static void glassPanel(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int radius) {
      glassPanel(gfx, x, y, w, h, radius, 16777215, 1.0F);
   }

   public static void glassPanel(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int radius, int tintRgb, float opacity) {
      if (w > 0 && h > 0 && !(opacity <= 0.01F)) {
         int r = Math.min(radius, Math.min(w, h) / 2);
         float o = Math.min(1.0F, opacity);
         roundedRect(gfx, x, y + 2, w, h, r, withAlphaF(0, 0.14F * o));
         int top = Theme.mix(1712428, tintRgb, 0.3F);
         int bottom = Theme.mix(527120, tintRgb, 0.14F);
         fillGlassBody(gfx, x, y, w, h, r, top, bottom, (int)(206.0F * o));

         for (int i = 1; i <= 2 && i < h - 1; i++) {
            int ins = rowInset(r, i, h);
            gfx.fill(x + ins + 1, y + i, x + w - ins - 1, y + i + 1, withAlphaF(16777215, (i == 1 ? 0.26F : 0.1F) * o));
         }

         if (h > 4) {
            int insF = rowInset(r, h - 2, h);
            gfx.fill(x + insF + 1, y + h - 2, x + w - insF - 1, y + h - 1, withAlphaF(0, 0.22F * o));
         }

         int rim = withAlphaF(16777215, 0.16F * o);
         gfx.fill(x + r, y, x + w - r, y + 1, rim);
         gfx.fill(x + r, y + h - 1, x + w - r, y + h, rim);
         gfx.fill(x, y + r, x + 1, y + h - r, rim);
         gfx.fill(x + w - 1, y + r, x + w, y + h - r, rim);
         gfx.fill(x + rowInset(r, 0, h), y, x + w - rowInset(r, 0, h), y + 1, withAlphaF(16777215, 0.22F * o));
      }
   }

   public static void roundedOutline(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int r, int argb) {
      if (w > 0 && h > 0) {
         int rr = Math.min(r, Math.min(w, h) / 2);
         if (rr <= 0) {
            gfx.fill(x, y, x + w, y + 1, argb);
            gfx.fill(x, y + h - 1, x + w, y + h, argb);
            gfx.fill(x, y, x + 1, y + h, argb);
            gfx.fill(x + w - 1, y, x + w, y + h, argb);
         } else {
            gfx.fill(x + rr, y, x + w - rr, y + 1, argb);
            gfx.fill(x + rr, y + h - 1, x + w - rr, y + h, argb);
            gfx.fill(x, y + rr, x + 1, y + h - rr, argb);
            gfx.fill(x + w - 1, y + rr, x + w, y + h - rr, argb);

            for (int i = 0; i < rr; i++) {
               int c = cornerInset(rr, i);
               gfx.fill(x + c, y + i, x + c + 1, y + i + 1, argb);
               gfx.fill(x + w - c - 1, y + i, x + w - c, y + i + 1, argb);
               gfx.fill(x + c, y + h - i - 1, x + c + 1, y + h - i, argb);
               gfx.fill(x + w - c - 1, y + h - i - 1, x + w - c, y + h - i, argb);
            }
         }
      }
   }

   private static void fillGlassBody(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int r, int topArgb, int bottomArgb, int alpha) {
      int rr = Math.min(r, h / 2);
      int midFrom = y + rr;
      int midTo = y + h - rr;
      if (midTo > midFrom) {
         gfx.fillGradient(x, midFrom, x + w, midTo, bodyColor(topArgb, bottomArgb, alpha, rr, h), bodyColor(topArgb, bottomArgb, alpha, h - rr - 1, h));
      }

      for (int i = 0; i < rr; i++) {
         int ins = rowInset(r, i, h);
         gfx.fill(x + ins, y + i, x + w - ins, y + i + 1, bodyColor(topArgb, bottomArgb, alpha, i, h));
         int j = h - 1 - i;
         if (j != i) {
            int insB = rowInset(r, j, h);
            gfx.fill(x + insB, y + j, x + w - insB, y + j + 1, bodyColor(topArgb, bottomArgb, alpha, j, h));
         }
      }
   }

   private static int bodyColor(int topArgb, int bottomArgb, int alpha, int row, int height) {
      float t = height <= 1 ? 0.0F : (float)row / (float)(height - 1);
      t = t * t * (3.0F - 2.0F * t);
      return Theme.withAlpha(Theme.mix(topArgb, bottomArgb, t), alpha);
   }

   private static int rowInset(int r, int i, int h) {
      if (r <= 0) {
         return 0;
      } else {
         int top = i < r ? cornerInset(r, i) : 0;
         int bottom = h - 1 - i < r ? cornerInset(r, h - 1 - i) : 0;
         return Math.max(top, bottom);
      }
   }

   private static int cornerInset(int r, int row) {
      return r - (int)Math.sqrt(Math.max(0.0, (double)r * (double)r - (double)(r - row - 1) * (double)(r - row - 1)));
   }

   public static int withAlphaF(int rgb, float alpha) {
      int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
      return a << 24 | rgb & 16777215;
   }

   public static boolean liquidGlass(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int radius, int tintRgb, float opacity) {
      return liquidGlass(gfx, x, y, w, h, radius, tintRgb, opacity, 0.0F, 0);
   }

   public static boolean liquidGlass(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int radius, int tintRgb, float opacity, float hover) {
      return liquidGlass(gfx, x, y, w, h, radius, tintRgb, opacity, hover, 0);
   }

   public static boolean liquidGlass(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int radius, int tintRgb, float opacity, float hover, int borderAlpha) {
      opacity *= ClearBackground.opacityMultiplier();
      if (ClientSettings.liquidGlassEnabled() && LiquidGlass.draw(gfx, x, y, w, h, (float)radius, opacity, hover, tintRgb, borderAlpha)) {
         return true;
      } else {
         glassPanel(gfx, x, y, w, h, radius, tintRgb, opacity);
         return false;
      }
   }

   public static boolean screenBlur(GuiGraphicsExtractor gfx, float radiusPx, float dim) {
      float strength = ClientSettings.blurStrength();
      float radius = radiusPx * ClientSettings.blurRadiusScale() * ClientSettings.blurQualityScale() * strength;
      return strength > 0.0F && LiquidGlass.drawBlur(gfx, radius, dim * strength);
   }

   public static boolean liquidGlassClear(
      GuiGraphicsExtractor gfx, int x, int y, int w, int h, int radius, int tintRgb, float opacity, float hover, int borderAlpha
   ) {
      opacity *= ClearBackground.opacityMultiplier();
      if (ClientSettings.liquidGlassEnabled() && LiquidGlass.draw(gfx, x, y, w, h, (float)radius, opacity, hover, tintRgb, borderAlpha, true)) {
         return true;
      } else {
         glassPanel(gfx, x, y, w, h, radius, tintRgb, opacity);
         return false;
      }
   }

   public static boolean frostedGlass(
      GuiGraphicsExtractor gfx, int x, int y, int w, int h, int radius, int tintRgb, float opacity, float hover, int borderAlpha
   ) {
      opacity *= ClearBackground.opacityMultiplier();
      if (ClientSettings.liquidGlassEnabled() && LiquidGlass.drawFrosted(gfx, x, y, w, h, (float)radius, opacity, hover, tintRgb, borderAlpha)) {
         return true;
      } else {
         frostedPanel(gfx, x, y, w, h, radius, tintRgb, opacity, borderAlpha);
         return false;
      }
   }

   public static void frostedPanel(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int radius, int tintRgb, float opacity, int borderAlpha) {
      if (w > 0 && h > 0 && !(opacity <= 0.01F)) {
         int r = Math.min(radius, Math.min(w, h) / 2);
         float o = Math.min(1.0F, opacity);
         roundedRect(gfx, x + 1, y + 3, w, h, r, withAlphaF(0, 0.16F * o));
         roundedRect(gfx, x, y + 1, w, h, r, withAlphaF(0, 0.1F * o));
         int top = Theme.mix(-15131613, tintRgb, 0.06F);
         int bottom = Theme.mix(-15724010, tintRgb, 0.04F);
         fillGlassBody(gfx, x, y, w, h, r, top, bottom, Math.round(238.0F * o));
         float rim = Math.min(0.34F, Math.max(0.06F, (float)borderAlpha / 255.0F * 0.55F));
         roundedOutline(gfx, x, y, w, h, r, withAlphaF(16777215, rim * o));
      }
   }

   public static void shapeF(GuiGraphicsExtractor gfx, float x, float y, float w, float h, float r, int argb) {
      if (!UiShapes.draw(gfx, x, y, w, h, r, argb)) {
         pushSnap(gfx, x, y);
         roundedRect(gfx, Math.round(x), Math.round(y), Math.round(w), Math.round(h), Math.round(r), argb);
         popSnap(gfx);
      }
   }

   public static void glassSheen(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int r, float progress, float strength) {
      if (!(strength <= 0.005F) && w > 0 && h > 0) {
         int rr = Math.min(r, Math.min(w, h) / 2);
         float p = Math.max(0.0F, Math.min(1.0F, progress));
         float bandW = Math.max(28.0F, (float)w * 0.42F);
         float cx = (float)x - bandW + ((float)w + bandW * 2.0F) * p;
         int steps = 9;
         int stepW = Math.max(1, (int)(bandW / (float)steps));

         for (int s = 0; s < steps; s++) {
            float f = ((float)s + 0.5F) / (float)steps;
            float a = (float)Math.sin((double)f * Math.PI) * strength;
            int argb = withAlphaF(16777215, a);
            int bx = (int)(cx - bandW / 2.0F) + s * stepW;

            for (int i = 0; i < h; i++) {
               int ins = rowInset(rr, i, h);
               int x0 = Math.max(x + ins, bx);
               int x1 = Math.min(x + w - ins, bx + stepW);
               if (x1 > x0) {
                  gfx.fill(x0, y + i, x1, y + i + 1, argb);
               }
            }
         }
      }
   }

   public static void progressBar(GuiGraphicsExtractor gfx, int x, int y, int w, int h, float fraction, int trackArgb, int fillArgb) {
      roundedRect(gfx, x, y, w, h, h / 2, trackArgb);
      int fillW = (int)((float)w * clamp01(fraction));
      if (fillW > h / 2) {
         roundedRect(gfx, x, y, fillW, h, h / 2, fillArgb);
      } else if (fillW > 0) {
         gfx.fill(x, y + 1, x + fillW, y + h - 1, fillArgb);
      }
   }

   public static void slider(GuiGraphicsExtractor gfx, int x, int y, int w, float fraction, int accentArgb) {
      int trackH = 5;
      roundedRect(gfx, x, y, w, trackH, trackH / 2, Theme.withAlpha(-16448250, 205));
      int fillW = (int)((float)w * clamp01(fraction));
      if (fillW > trackH / 2) {
         roundedRect(gfx, x, y, fillW, trackH, trackH / 2, accentArgb);
      }

      int knobX = x + (int)((float)(w - 8) * clamp01(fraction));
      roundedRect(gfx, knobX, y, 8, 7, 3, Theme.withAlpha(0, 90));
      roundedRect(gfx, knobX, y - 1, 8, 7, 3, -460552);
   }

   public static void toggleSwitch(GuiGraphicsExtractor gfx, int x, int y, float on) {
      int w = 36;
      int h = 20;
      int track = Theme.mix(-2139586410, -1709842, on);
      int border = Theme.mix(536870911, 536870911, on);
      roundedRectBorder(gfx, x, y, w, h, h / 2, border, track);
      int knobSize = h - 6;
      float travel = Math.min(1.03F, Anim.easeOutBack(on));
      int knobX = x + 3 + (int)((float)(w - knobSize - 6) * travel);
      if (on > 0.05F) {
         roundedRect(gfx, knobX, y + 2, knobSize, knobSize, knobSize / 2, Theme.withAlpha(0, 50));
      }

      int knobColor = Theme.mix(-1, -1, on);
      roundedRect(gfx, knobX, y + 3, knobSize, knobSize, knobSize / 2, knobColor);
   }

   public static void pushSnap(GuiGraphicsExtractor gfx, float x, float y) {
      gfx.pose().pushMatrix();
      gfx.pose().translate(x - (float)Math.round(x), y - (float)Math.round(y));
   }

   public static void popSnap(GuiGraphicsExtractor gfx) {
      gfx.pose().popMatrix();
   }

   public static void circle(GuiGraphicsExtractor gfx, float cx, float cy, float r, int argb) {
      pushSnap(gfx, cx - r, cy - r);
      roundedRect(gfx, Math.round(cx - r), Math.round(cy - r), Math.round(r * 2.0F), Math.round(r * 2.0F), Math.round(r), argb);
      popSnap(gfx);
   }

   public static void switchF(GuiGraphicsExtractor gfx, float x, float y, float w, float h, float on) {
      float a = clamp01(on);
      if (UiShapes.isAvailable()) {
         int border = Theme.mix(536870911, 536870911, a);
         int trackColor = Theme.mix(-2139586410, -1709842, a);
         UiShapes.draw(gfx, x, y, w, h, h / 2.0F, border);
         UiShapes.draw(gfx, x + 0.8F, y + 0.8F, w - 1.6F, h - 1.6F, (h - 1.6F) / 2.0F, trackColor);
         float knob = h - 4.0F;
         float kx = x + 2.0F + on * (w - knob - 4.0F);
         float ky = y + 2.0F;
         UiShapes.draw(gfx, kx, ky + 0.8F, knob, knob, knob / 2.0F, 771751936);
         UiShapes.draw(gfx, kx, ky, knob, knob, knob / 2.0F, Theme.mix(-1, -1, a));
      } else {
         int ix = Math.round(x);
         int iy = Math.round(y);
         int iw = Math.round(w);
         int ih = Math.round(h);
         pushSnap(gfx, x, y);
         roundedRect(gfx, ix, iy, iw, ih, ih / 2, Theme.mix(-2139586410, -1709842, a));
         roundedOutline(gfx, ix, iy, iw, ih, ih / 2, Theme.mix(536870911, 536870911, a));
         popSnap(gfx);
         int knob = ih - 6;
         float kx = x + 3.0F + on * (w - (float)knob - 6.0F);
         float ky = y + 3.0F;
         pushSnap(gfx, kx, ky);
         roundedRect(gfx, Math.round(kx), Math.round(ky), knob, knob, knob / 2, Theme.mix(-1, -1, a));
         popSnap(gfx);
      }
   }

   public static void sliderF(GuiGraphicsExtractor gfx, float x, float y, float w, float frac, int argb, boolean hot) {
      float f = clamp01(frac);
      if (UiShapes.isAvailable()) {
         UiShapes.draw(gfx, x, y, w, 3.0F, 1.5F, Theme.withAlpha(16777215, 34));
         UiShapes.draw(gfx, x, y, Math.max(3.0F, w * f), 3.0F, 1.5F, argb);
         float kx = x + w * f;
         float ky = y + 1.5F;
         float r = hot ? 5.2F : 4.2F;
         UiShapes.draw(gfx, kx - r, ky - r, r * 2.0F, r * 2.0F, r, 1711276032);
         UiShapes.draw(gfx, kx - r + 0.8F, ky - r + 0.8F, r * 2.0F - 1.6F, r * 2.0F - 1.6F, r - 0.4F, -460552);
      } else {
         int ix = Math.round(x);
         int iy = Math.round(y);
         int iw = Math.round(w);
         pushSnap(gfx, x, y);
         roundedRect(gfx, ix, iy, iw, 3, 1, Theme.withAlpha(16777215, 34));
         int fw = Math.max(3, Math.round(w * f));
         roundedRect(gfx, ix, iy, fw, 3, 1, argb);
         popSnap(gfx);
         float kx = x + w * f;
         float ky = y + 1.5F;
         float r = hot ? 5.2F : 4.2F;
         circle(gfx, kx, ky, r, -460552);
         pushSnap(gfx, kx - r, ky - r);
         roundedOutline(gfx, Math.round(kx - r), Math.round(ky - r), Math.round(r * 2.0F), Math.round(r * 2.0F), Math.round(r), Theme.withAlpha(0, 115));
         popSnap(gfx);
      }
   }

   public static void uiIconRot(GuiGraphicsExtractor gfx, int codepoint, float cx, float cy, int argb, float angle) {
      Matrix3x2fStack pose = gfx.pose();
      pose.pushMatrix();
      pose.translate(cx, cy);
      pose.rotate(angle);
      uiIcon(gfx, codepoint, 0.0F, 0.0F, argb);
      pose.popMatrix();
   }

   public static void checkbox(GuiGraphicsExtractor gfx, int x, int y, boolean checked) {
      int s = 12;
      if (checked) {
         roundedRect(gfx, x, y, s, s, 3, -460552);
         gfx.fill(x + 3, y + 6, x + 5, y + 8, -16448250);
         gfx.fill(x + 5, y + 7, x + 7, y + 9, -16448250);
         gfx.fill(x + 7, y + 4, x + 9, y + 6, -16448250);
      } else {
         roundedRectBorder(gfx, x, y, s, s, 3, -12632252, -16448250);
      }
   }

   public static void tile(GuiGraphicsExtractor gfx, int x, int y, int size, int radius, int fill, int border) {
      roundedRectBorder(gfx, x, y, size, size, radius, border, fill);
   }

   public static void scrollbar(GuiGraphicsExtractor gfx, int x, int y, int w, int h, double scroll, double maxScroll, int contentH, float vis) {
      float v = Math.max(0.0F, Math.min(1.0F, vis));
      roundedRect(gfx, x, y, w, h, w / 2, Theme.withAlpha(-16448250, (int)(200.0F * v)));
      int thumbH = Math.max(24, (int)((double)h * ((double)h / (double)Math.max(h, contentH))));
      int travel = h - thumbH;
      int thumbY = y + (maxScroll <= 0.0 ? 0 : (int)((double)travel * (scroll / maxScroll)));
      int thumb = Theme.withAlpha(Theme.mix(-12632252, -1513240, v * 0.5F), (int)(255.0F * v));
      roundedRect(gfx, x, thumbY, w, thumbH, w / 2, thumb);
   }

   public static void dashedRect(GuiGraphicsExtractor gfx, int x, int y, int w, int h, int argb) {
      dashH(gfx, x, y, w, argb);
      dashH(gfx, x, y + h - 1, w, argb);
      dashV(gfx, x, y, h, argb);
      dashV(gfx, x + w - 1, y, h, argb);
   }

   private static void dashH(GuiGraphicsExtractor gfx, int x, int y, int w, int argb) {
      for (int i = 0; i < w; i += 4) {
         gfx.fill(x + i, y, x + Math.min(i + 2, w), y + 1, argb);
      }
   }

   private static void dashV(GuiGraphicsExtractor gfx, int x, int y, int h, int argb) {
      for (int i = 0; i < h; i += 4) {
         gfx.fill(x, y + i, x + 1, y + Math.min(i + 2, h), argb);
      }
   }

   public static void text(GuiGraphicsExtractor gfx, Font font, String text, float x, float y, int argb, float scale, boolean shadow) {
      if (scale == 1.0F) {
         gfx.text(font, text, (int)x, (int)y, argb, shadow);
      } else {
         Matrix3x2fStack pose = gfx.pose();
         pose.pushMatrix();
         pose.scale(scale, scale);
         gfx.text(font, text, (int)(x / scale), (int)(y / scale), argb, shadow);
         pose.popMatrix();
      }
   }

   public static float textWidth(Font font, String text, float scale) {
      return (float)font.width(text) * scale;
   }

   public static void ui(GuiGraphicsExtractor gfx, String text, float x, float y, int argb, boolean shadow) {
      gfx.text(Minecraft.getInstance().font, UiFonts.seq(text, false), (int)x, (int)y, argb, shadow);
   }

   public static void ui(GuiGraphicsExtractor gfx, String text, float x, float y, int argb, float scale, boolean bold, boolean shadow) {
      if (scale == 1.0F) {
         gfx.text(Minecraft.getInstance().font, UiFonts.seq(text, bold), (int)x, (int)y, argb, shadow);
      } else {
         Matrix3x2fStack pose = gfx.pose();
         pose.pushMatrix();
         pose.scale(scale, scale);
         gfx.text(Minecraft.getInstance().font, UiFonts.seq(text, bold), (int)(x / scale), (int)(y / scale), argb, shadow);
         pose.popMatrix();
      }
   }

   public static void uiCentered(GuiGraphicsExtractor gfx, String text, float cx, float y, int argb, float scale, boolean bold, boolean shadow) {
      float w = uiWidth(text, bold) * scale;
      ui(gfx, text, cx - w / 2.0F, y, argb, scale, bold, shadow);
   }

   public static float uiWidth(String text, boolean bold) {
      return (float)UiFonts.width(text, bold);
   }

   public static void uiIcon(GuiGraphicsExtractor gfx, int codepoint, float cx, float cy, int argb) {
      uiIcon(gfx, codepoint, cx, cy, argb, 1.0F);
   }

   public static void uiIcon(GuiGraphicsExtractor gfx, int codepoint, float cx, float cy, int argb, float scale) {
      Font font = Minecraft.getInstance().font;
      int w = UiFonts.iconWidth(codepoint);
      float k = scale * 0.41666666F;
      Matrix3x2fStack pose = gfx.pose();
      pose.pushMatrix();
      pose.scale(k, k);
      gfx.text(font, UiFonts.iconSeq(codepoint), (int)(cx / k - (float)w / 2.0F), (int)(cy / k - 12.0F), argb, false);
      pose.popMatrix();
   }

   public static void item(GuiGraphicsExtractor gfx, ItemStack stack, int x, int y) {
      if (!stack.isEmpty()) {
         gfx.item(stack, x, y);
      }
   }

   private static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }
}
