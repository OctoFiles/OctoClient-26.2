package dev.octoclient.module.hud;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.render.ClearBackground;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import dev.octoclient.module.settings.ClientSettings;
import dev.octoclient.render.LiquidGlass;
import dev.octoclient.render.UiShapes;
import dev.octoclient.ui.Theme;
import dev.octoclient.util.Draw;
import net.minecraft.network.chat.Component;

public abstract class HudModule extends Module {
   /** Flat No Risk panel tint and rim, used when the HUD Background setting is "No Risk". */
   public static final int NO_RISK_FILL = 1316379;
   public static final int NO_RISK_RIM_ALPHA = 46;
   /** Purxiy palette used by every HUD module. */
   public static final int PX_PURPLE = -4907020;
   public static final int PX_TEXT = -592897;
   public static final int PX_LABEL = -4936494;
   public static final int PX_VIOLET = -7860231;
   public static final int PX_PINK = -42279;
   public static final int PX_PANEL_TINT = -16119788;
   public static final int PX_DIVIDER = 318767103;
   public float x;
   public float y;
   public float width = 60.0F;
   public float height = 20.0F;
   private final NumberSetting size = new NumberSetting("HUD Scale", "Overall HUD element size", 1.0, 0.5, 3.0, 0.1);
   private final BooleanSetting showIcon = new BooleanSetting("Show Icon", "Show this HUD element's icon", true);
   private final ModeSetting hudStyle = new ModeSetting(
      "Module Style",
      "Look of this HUD element: Standard glass or the Purxiy panel style",
      "Purxiy",
      List.of("Standard", "Purxiy")
   );
   private float measuredScale = 1.0F;
   private static boolean previewTransparent;
   private static boolean editorPreview;
   private static boolean iconsVisibleNow = true;

   public static void setEditorPreview(boolean preview) {
      editorPreview = preview;
   }

   public static boolean isEditorPreview() {
      return editorPreview;
   }

   public static void setPreviewTransparent(boolean transparent) {
      previewTransparent = transparent;
   }

   public static boolean isPreviewTransparent() {
      return previewTransparent;
   }

   protected HudModule(String name, String description, char icon) {
      super(name, description, ModuleCategory.HUD, icon);
      this.addSetting(this.size);
      this.addSetting(this.showIcon);
      this.addSetting(this.hudStyle);
   }

   public abstract void render(HudDrawContext var1, float var2);

   public void renderEdit(HudDrawContext ctx, float tickDelta, boolean selected) {
      this.render(ctx, tickDelta);
   }

   public NumberSetting sizeSetting() {
      return this.size;
   }

   public void renderScaled(HudDrawContext ctx, float tickDelta, boolean editing, boolean selected) {
      this.width = this.width / this.measuredScale;
      this.height = this.height / this.measuredScale;
      float scale = this.size.getFloat();
      ctx.gfx.pose().pushMatrix();
      ctx.gfx.pose().translate(this.x, this.y);
      ctx.gfx.pose().scale(scale, scale);
      ctx.gfx.pose().translate(-this.x, -this.y);

      boolean prevIcons = iconsVisibleNow;
      iconsVisibleNow = this.showIcon.isEnabled() && ClientSettings.hudIcons();

      try {
         if (editing) {
            this.renderEdit(ctx, tickDelta, selected);
         } else {
            this.render(ctx, tickDelta);
         }
      } finally {
         iconsVisibleNow = prevIcons;
         ctx.gfx.pose().popMatrix();
         this.width *= scale;
         this.height *= scale;
         this.measuredScale = scale;
      }
   }

   /**
    * Purxiy-style panel: deep navy glass with a 10px pill radius. Every HUD module
    * goes through here, so the caller's old tint/opacity values are normalized to
    * the Purxiy look (tint -16119788, 0.55 glass strength, blur 90).
    */
   protected void drawPanel(HudDrawContext ctx, int x, int y, int width, int height, int radius, int tint, float saturation, float edge, int blur) {
      if (!ClientSettings.hudModuleBackground()) {
         return;
      }

      if (!previewTransparent) {
         int limit = Math.max(0, height / 2);
         int base = radius <= 0 ? 10 : radius;
         int configured = this.cornerRadiusPx();
         int chosen = configured == 10 ? base : configured;
         int r = Math.max(0, Math.min(chosen, limit));
         String style = this.hudStyle.getValue();
         int panelTint = PX_PANEL_TINT & 16777215;
         if (ClientSettings.HUD_BG_NORISK.equals(style)) {
            Draw.frostedPanel(ctx.gfx, x, y, width, height, r, NO_RISK_FILL, 0.92F, NO_RISK_RIM_ALPHA);
         } else if (ClientSettings.HUD_BG_FROSTED.equals(style)) {
            if (!ClientSettings.hudRefractionEnabled()
               || !LiquidGlass.drawFrosted(ctx.gfx, x, y, width, height, r, 0.341F, 0.0F, panelTint, 90)) {
               Draw.frostedPanel(ctx.gfx, x, y, width, height, r, panelTint, 0.341F, 90);
            }
         } else if ("Standard".equals(style) || ClientSettings.HUD_BG_CLEAR.equals(style)) {
            if (!ClientSettings.hudRefractionEnabled()
               || !LiquidGlass.draw(ctx.gfx, x, y, width, height, r, 0.187F, 0.0F, panelTint, 70, true)) {
               Draw.glassPanel(ctx.gfx, x, y, width, height, r, panelTint, 0.187F);
            }
         } else {
            boolean drawn = ClientSettings.hudRefractionEnabled()
               && LiquidGlass.draw(ctx.gfx, x, y, width, height, r, 0.55F, 0.0F, panelTint, 90, true);
            if (!drawn) {
               if (!UiShapes.draw(ctx.gfx, x, y, width, height, r, Theme.withAlpha(PX_PANEL_TINT, 140))) {
                  Draw.glassPanel(ctx.gfx, x, y, width, height, r, panelTint, 0.55F);
               }
            }
         }
      }
   }

   /** Purxiy-style glass panel with the standard pill radius. */
   protected void pxPanel(HudDrawContext ctx, int x, int y, int width, int height) {
      this.drawPanel(ctx, x, y, width, height, Math.min(10, height / 2), PX_PANEL_TINT, 0.55F, 0.0F, 90);
   }

   private static int textColor(int argb) {
      if (!ClientSettings.hudTextColorEnabled()) {
         return argb;
      }

      return argb & 0xFF000000 | ClientSettings.hudTextColor() & 0xFFFFFF;
   }

   /** Raw Purxiy text: no black outline, no shadow. */
   protected static void pxText(HudDrawContext ctx, String text, float x, float y, int argb) {
      ctx.gfx.text(ctx.font(), Component.literal(text), (int)x, (int)y, textColor(argb), false);
   }

   protected static void pxTextScaled(HudDrawContext ctx, String text, float x, float y, int argb, float scale) {
      if (!(scale <= 0.01F)) {
         ctx.gfx.pose().pushMatrix();
         ctx.gfx.pose().translate(x, y);
         ctx.gfx.pose().scale(scale, scale);
         ctx.gfx.text(ctx.font(), Component.literal(text), 0, 0, textColor(argb), false);
         ctx.gfx.pose().popMatrix();
      }
   }

   /** Keeps digits the same width so live values do not jitter. */
   protected static String pxStable(String s) {
      StringBuilder b = new StringBuilder(s.length());

      for (int i = 0; i < s.length(); i++) {
         char ch = s.charAt(i);
         b.append(Character.isDigit(ch) ? '0' : ch);
      }

      return b.toString();
   }

   /**
    * Purxiy StatHud pill: 20px tall, accent icon, semibold value in PX_TEXT and
    * a small label in PX_LABEL. Returns the measured pill width.
    */
   protected float pxStat(HudDrawContext ctx, String icon, String value, String label, int valueColor) {
      float valueW = (float)ctx.textWidth(pxStable(value));
      float labelW = label == null ? 0.0F : (float)ctx.textWidth(label);
      float iconSpace = iconsVisibleNow ? 22.0F : 7.0F;
      float w = iconSpace + valueW;
      if (label != null) {
         w += 3.5F + labelW;
      }

      w += 7.0F;
      int ix = (int)this.x;
      int iy = (int)this.y;
      int iw = (int)Math.ceil(w);
      this.width = w;
      this.height = 20.0F;
      this.pxPanel(ctx, ix, iy, iw, 20);
      pxIcon(ctx, icon, this.x + 12.0F, this.y + 10.0F, 10.0F, this.color());
      pxText(ctx, value, this.x + iconSpace, this.y + 5.5F, valueColor);
      if (label != null) {
         pxTextScaled(ctx, label, this.x + iconSpace + valueW + 3.5F, this.y + 6.8F, PX_LABEL, 0.85F);
      }

      return w;
   }

   /** Legacy chip kept for modules that show a plain text pill; renders as a Purxiy stat pill. */
   protected void chip(HudDrawContext ctx, String text, int textColor) {
      float iconSpace = iconsVisibleNow ? 22.0F : 7.0F;
      float w = iconSpace + (float)ctx.textWidth(text) + 7.0F;
      int ix = (int)this.x;
      int iy = (int)this.y;
      this.width = w;
      this.height = 20.0F;
      this.pxPanel(ctx, ix, iy, (int)Math.ceil(w), 20);
      if (iconsVisibleNow) {
         Draw.shapeF(ctx.gfx, this.x + 10.0F, this.y + 7.0F, 6.0F, 6.0F, 3.0F, this.color());
      }

      pxText(ctx, text, this.x + iconSpace, this.y + 5.5F, textColor);
   }

   /** Draws a 24x24-grid line icon scaled into a size box, Purxiy style. */
   protected static void pxIcon(HudDrawContext ctx, String kind, float cx, float cy, float size, int color) {
      if (!iconsVisibleNow) {
         return;
      }

      float s = size / 24.0F;
      float ox = cx - size / 2.0F;
      float oy = cy - size / 2.0F;
      float t = Math.max(1.0F, 1.5F * size / 10.0F);
      switch (kind) {
         case "activity":
            pxPath(ctx, ox, oy, s, t, color, new float[]{2.0F, 12.0F, 6.0F, 12.0F, 9.0F, 20.0F, 15.0F, 4.0F, 18.0F, 12.0F, 22.0F, 12.0F});
            break;
         case "mouse":
            pxPath(ctx, ox, oy, s, t, color, new float[]{7.0F, 3.0F, 17.0F, 3.0F, 17.0F, 21.0F, 7.0F, 21.0F, 7.0F, 3.0F});
            pxPath(ctx, ox, oy, s, t, color, new float[]{12.0F, 3.0F, 12.0F, 10.0F});
            break;
         case "wifi":
            pxPath(ctx, ox, oy, s, t, color, new float[]{3.0F, 9.0F, 8.0F, 5.0F, 12.0F, 4.0F, 16.0F, 5.0F, 21.0F, 9.0F});
            pxPath(ctx, ox, oy, s, t, color, new float[]{7.0F, 13.0F, 10.0F, 10.0F, 12.0F, 9.5F, 14.0F, 10.0F, 17.0F, 13.0F});
            pxPath(ctx, ox, oy, s, t, color, new float[]{12.0F, 17.0F, 12.4F, 18.0F, 12.0F, 19.0F});
            break;
         case "chip":
            pxPath(ctx, ox, oy, s, t, color, new float[]{7.0F, 7.0F, 17.0F, 7.0F, 17.0F, 17.0F, 7.0F, 17.0F, 7.0F, 7.0F});
            pxPath(ctx, ox, oy, s, t, color, new float[]{9.0F, 3.0F, 9.0F, 7.0F, 15.0F, 3.0F, 15.0F, 7.0F, 9.0F, 17.0F, 9.0F, 21.0F, 15.0F, 17.0F, 15.0F, 21.0F, 3.0F, 9.0F, 7.0F, 9.0F, 3.0F, 15.0F, 7.0F, 15.0F, 17.0F, 9.0F, 21.0F, 9.0F, 17.0F, 15.0F, 21.0F, 15.0F});
            break;
         case "trend":
            pxPath(ctx, ox, oy, s, t, color, new float[]{3.0F, 17.0F, 9.0F, 11.0F, 13.0F, 15.0F, 21.0F, 7.0F});
            pxPath(ctx, ox, oy, s, t, color, new float[]{15.0F, 7.0F, 21.0F, 7.0F, 21.0F, 13.0F});
            break;
         case "clock":
            pxRing(ctx, ox, oy, s, t, color, 12.0F, 12.0F, 9.0F);
            pxPath(ctx, ox, oy, s, t, color, new float[]{12.0F, 7.0F, 12.0F, 12.0F, 16.0F, 14.0F});
            break;
         case "zap":
            pxPath(ctx, ox, oy, s, t, color, new float[]{13.0F, 2.0F, 3.0F, 14.0F, 11.0F, 14.0F, 10.0F, 22.0F, 21.0F, 10.0F, 13.0F, 10.0F, 13.0F, 2.0F});
            break;
         case "compass":
            pxRing(ctx, ox, oy, s, t, color, 12.0F, 12.0F, 9.0F);
            pxPath(ctx, ox, oy, s, t, color, new float[]{16.0F, 8.0F, 13.5F, 13.5F, 8.0F, 16.0F, 10.5F, 10.5F, 16.0F, 8.0F});
            break;
         case "shield":
            pxPath(ctx, ox, oy, s, t, color, new float[]{12.0F, 3.0F, 4.0F, 6.0F, 4.0F, 12.0F, 6.0F, 17.0F, 12.0F, 21.0F, 18.0F, 17.0F, 20.0F, 12.0F, 20.0F, 6.0F, 12.0F, 3.0F});
            break;
         case "target":
            pxRing(ctx, ox, oy, s, t, color, 12.0F, 12.0F, 8.0F);
            pxPath(ctx, ox, oy, s, t, color, new float[]{12.0F, 2.0F, 12.0F, 6.0F, 12.0F, 18.0F, 12.0F, 22.0F, 2.0F, 12.0F, 6.0F, 12.0F, 18.0F, 12.0F, 22.0F, 12.0F});
            break;
         case "sun":
            pxRing(ctx, ox, oy, s, t, color, 12.0F, 12.0F, 4.0F);
            pxPath(ctx, ox, oy, s, t, color, new float[]{12.0F, 2.0F, 12.0F, 4.0F, 12.0F, 20.0F, 12.0F, 22.0F, 2.0F, 12.0F, 4.0F, 12.0F, 20.0F, 12.0F, 22.0F, 12.0F});
            break;
         case "moon":
            pxRing(ctx, ox, oy, s, t, color, 12.0F, 12.0F, 9.0F);
            pxPath(ctx, ox, oy, s, t, color, new float[]{16.0F, 4.0F, 14.0F, 10.0F, 16.0F, 20.0F});
            break;
         case "bulb":
            pxPath(ctx, ox, oy, s, t, color, new float[]{9.0F, 18.0F, 6.0F, 14.0F, 8.0F, 8.0F, 12.0F, 6.0F, 16.0F, 8.0F, 18.0F, 14.0F, 15.0F, 18.0F, 9.0F, 18.0F});
            pxPath(ctx, ox, oy, s, t, color, new float[]{10.0F, 21.0F, 14.0F, 21.0F});
            break;
         case "drop":
            pxPath(ctx, ox, oy, s, t, color, new float[]{12.0F, 3.0F, 7.0F, 11.0F, 6.0F, 15.0F, 9.0F, 20.0F, 12.0F, 21.0F, 15.0F, 20.0F, 18.0F, 15.0F, 17.0F, 11.0F, 12.0F, 3.0F});
            break;
         case "sword":
            pxPath(ctx, ox, oy, s, t, color, new float[]{5.0F, 19.0F, 19.0F, 5.0F, 20.0F, 9.0F, 15.0F, 4.0F, 19.0F, 5.0F});
            pxPath(ctx, ox, oy, s, t, color, new float[]{7.0F, 12.0F, 12.0F, 17.0F});
            break;
         case "keys":
            pxPath(ctx, ox, oy, s, t, color, new float[]{3.0F, 6.0F, 21.0F, 6.0F, 21.0F, 18.0F, 3.0F, 18.0F, 3.0F, 6.0F});
            pxPath(ctx, ox, oy, s, t, color, new float[]{6.0F, 10.0F, 9.0F, 10.0F, 12.0F, 10.0F, 15.0F, 10.0F, 18.0F, 10.0F});
            pxPath(ctx, ox, oy, s, t, color, new float[]{8.0F, 14.0F, 16.0F, 14.0F});
            break;
         case "armor":
            pxPath(ctx, ox, oy, s, t, color, new float[]{8.0F, 4.0F, 4.0F, 7.0F, 4.0F, 12.0F, 8.0F, 11.0F, 16.0F, 11.0F, 20.0F, 12.0F, 20.0F, 7.0F, 16.0F, 4.0F, 14.0F, 6.0F, 10.0F, 6.0F, 8.0F, 4.0F});
            break;
         case "potion":
            pxPath(ctx, ox, oy, s, t, color, new float[]{9.0F, 3.0F, 15.0F, 3.0F, 15.0F, 6.0F, 18.0F, 10.0F, 19.0F, 15.0F, 16.0F, 20.0F, 8.0F, 20.0F, 5.0F, 15.0F, 6.0F, 10.0F, 9.0F, 6.0F, 9.0F, 3.0F});
            pxPath(ctx, ox, oy, s, t, color, new float[]{7.0F, 14.0F, 17.0F, 14.0F});
            break;
         case "diamond":
            pxPath(ctx, ox, oy, s, t, color, new float[]{12.0F, 3.0F, 20.0F, 9.0F, 12.0F, 21.0F, 4.0F, 9.0F, 12.0F, 3.0F});
            pxPath(ctx, ox, oy, s, t, color, new float[]{4.0F, 9.0F, 20.0F, 9.0F});
            break;
         case "list":
            pxPath(ctx, ox, oy, s, t, color, new float[]{4.0F, 7.0F, 20.0F, 7.0F, 4.0F, 12.0F, 16.0F, 12.0F, 4.0F, 17.0F, 12.0F, 17.0F});
            break;
         case "globe":
            pxRing(ctx, ox, oy, s, t, color, 12.0F, 12.0F, 9.0F);
            pxPath(ctx, ox, oy, s, t, color, new float[]{3.0F, 12.0F, 21.0F, 12.0F, 12.0F, 3.0F, 12.0F, 21.0F, 7.0F, 6.0F, 17.0F, 18.0F});
            break;
         case "user":
            pxRing(ctx, ox, oy, s, t, color, 12.0F, 8.0F, 4.0F);
            pxPath(ctx, ox, oy, s, t, color, new float[]{4.0F, 21.0F, 4.0F, 17.0F, 8.0F, 14.0F, 12.0F, 13.0F, 16.0F, 14.0F, 20.0F, 17.0F, 20.0F, 21.0F});
            break;
         case "music":
            pxPath(ctx, ox, oy, s, t, color, new float[]{9.0F, 18.0F, 9.0F, 6.0F, 19.0F, 4.0F, 19.0F, 16.0F});
            pxRing(ctx, ox, oy, s, t, color, 7.0F, 18.0F, 2.4F);
            pxRing(ctx, ox, oy, s, t, color, 17.0F, 16.0F, 2.4F);
            break;
         case "box":
            pxPath(ctx, ox, oy, s, t, color, new float[]{4.0F, 7.0F, 20.0F, 7.0F, 20.0F, 19.0F, 4.0F, 19.0F, 4.0F, 7.0F, 12.0F, 3.0F, 20.0F, 7.0F, 12.0F, 11.0F, 12.0F, 19.0F});
            break;
         case "heart":
            pxPath(ctx, ox, oy, s, t, color, new float[]{12.0F, 20.0F, 4.0F, 12.0F, 4.0F, 8.0F, 7.0F, 5.0F, 10.0F, 5.0F, 12.0F, 7.0F, 14.0F, 5.0F, 17.0F, 5.0F, 20.0F, 8.0F, 20.0F, 12.0F, 12.0F, 20.0F});
            break;
         case "up":
            pxPath(ctx, ox, oy, s, t, color, new float[]{12.0F, 20.0F, 12.0F, 4.0F, 5.0F, 11.0F, 12.0F, 4.0F, 19.0F, 11.0F});
            break;
         default:
            Draw.shapeF(ctx.gfx, cx - 3.0F, cy - 3.0F, 6.0F, 6.0F, 3.0F, color);
      }
   }

   private static void pxRing(HudDrawContext ctx, float ox, float oy, float s, float t, int color, float gx, float gy, float gr) {
      int steps = Math.max(14, (int)(gr * s * 8.0F));
      for (int i = 0; i < steps; i++) {
         double a = Math.PI * 2.0 * (double)i / (double)steps;
         float px = ox + (gx + (float)Math.cos(a) * gr) * s;
         float py = oy + (gy + (float)Math.sin(a) * gr) * s;
         Draw.shapeF(ctx.gfx, px - t / 2.0F, py - t / 2.0F, t, t, t / 2.0F, color);
      }
   }

   private static void pxPath(HudDrawContext ctx, float ox, float oy, float s, float t, int color, float[] pts) {
      for (int i = 0; i + 3 < pts.length; i += 2) {
         float ax = ox + pts[i] * s;
         float ay = oy + pts[i + 1] * s;
         float bx = ox + pts[i + 2] * s;
         float by = oy + pts[i + 3] * s;
         float len = (float)Math.sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay));
         int steps = Math.max(1, (int)Math.ceil(len / 0.7F));
         for (int k = 0; k <= steps; k++) {
            float f = (float)k / (float)steps;
            Draw.shapeF(ctx.gfx, ax + (bx - ax) * f - t / 2.0F, ay + (by - ay) * f - t / 2.0F, t, t, t / 2.0F, color);
         }
      }
   }

   /** Purxiy StatHud pill with a right-hand extra area (bar, graph, icon). */
   protected float pxStatWidth(HudDrawContext ctx, String value, String label, float extra) {
      float w = (iconsVisibleNow ? 22.0F : 7.0F) + (float)ctx.textWidth(pxStable(value));
      if (label != null) {
         w += 3.5F + (float)ctx.textWidth(label);
      }

      if (extra > 0.0F) {
         w += 7.0F + extra;
      }

      return w + 7.0F;
   }
}
