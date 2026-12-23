package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.ui.Theme;
import dev.octoclient.util.ClickCounter;
import dev.octoclient.util.Draw;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class MouseTracker extends HudModule {
   private final BooleanSetting showMovement = new BooleanSetting("Movement", "Show a directional movement pad", true);
   private final BooleanSetting showClicks = new BooleanSetting("Clicks", "Show left and right mouse buttons", true);
   private final NumberSetting sensitivity = new NumberSetting("Sensitivity", "Movement indicator response", 1.0, 0.25, 4.0, 0.25);
   private final NumberSetting corners = new NumberSetting("Corners", "Widget and control corner radius", 8.0, 0.0, 20.0, 1.0);
   private final ColorSetting dotColor = new ColorSetting("Dot Color", "Mouse position and click color", -10036753);
   private final ModeSetting shape = new ModeSetting("Shape", "Mouse position marker shape", "Circle", List.of("Circle", "Square"));
   private final NumberSetting dotSize = new NumberSetting("Dot Size", "Mouse position marker size", 6.0, 2.0, 16.0, 1.0);
   private final BooleanSetting showCenterCross = new BooleanSetting("Show Center Cross", "Draw the movement pad center guides", true);
   private final BooleanSetting showTrail = new BooleanSetting("Show Trail", "Draw a fading trail behind the movement marker", true);
   private final BooleanSetting showCps = new BooleanSetting("Show CPS", "Show left and right clicks per second", true);
   private final NumberSetting decaySpeed = new NumberSetting("Decay Speed", "Trail opacity fade per second in percent", 100.0, 1.0, 500.0, 1.0);
   private final NumberSetting trailLength = new NumberSetting("Trail Length", "Maximum stored mouse trail points", 10.0, 1.0, 40.0, 1.0);
   private final NumberSetting updateInterval = new NumberSetting("Update Interval", "Trail sample interval in milliseconds", 16.0, 1.0, 200.0, 1.0);
   private final Deque<MouseTracker.TrailPoint> trail = new ArrayDeque<>();
   private double lastX = Double.NaN;
   private double lastY = Double.NaN;
   private float indicatorX;
   private float indicatorY;
   private long lastTrailUpdate;

   public MouseTracker() {
      super("Mousetracker", "Visualize mouse movement and clicks", 'M');
      this.addSetting(this.showMovement);
      this.addSetting(this.showClicks);
      this.addSetting(this.sensitivity);
      this.addSetting(this.corners);
      this.addSetting(this.dotColor);
      this.addSetting(this.shape);
      this.addSetting(this.dotSize);
      this.addSetting(this.showCenterCross);
      this.addSetting(this.showTrail);
      this.addSetting(this.showCps);
      this.addSetting(this.decaySpeed);
      this.addSetting(this.trailLength);
      this.addSetting(this.updateInterval);
      this.x = 10.0F;
      this.y = 170.0F;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      double mouseX = ctx.mc.mouseHandler.xpos();
      double mouseY = ctx.mc.mouseHandler.ypos();
      if (!Double.isNaN(this.lastX)) {
         this.indicatorX = clamp((float)((mouseX - this.lastX) * (double)this.sensitivity.getFloat() * 0.08), -13.0F, 13.0F);
         this.indicatorY = clamp((float)((mouseY - this.lastY) * (double)this.sensitivity.getFloat() * 0.08), -13.0F, 13.0F);
      }

      this.lastX = mouseX;
      this.lastY = mouseY;
      this.updateTrail();
      int pad = 6;
      int padSize = this.showMovement.isEnabled() ? 38 : 0;
      int clickWidth = this.showClicks.isEnabled() ? 66 : 0;
      int gap = padSize > 0 && clickWidth > 0 ? 6 : 0;
      if (padSize == 0 && clickWidth == 0) {
         this.width = 0.0F;
         this.height = 0.0F;
      } else {
         int panelWidth = pad * 2 + padSize + clickWidth + gap;
         int panelHeight = pad * 2 + Math.max(padSize, this.showClicks.isEnabled() ? 24 : 0);
         this.width = (float)panelWidth;
         this.height = (float)panelHeight;
         this.pxPanel(ctx, (int)this.x, (int)this.y, panelWidth, panelHeight);
         float currentX = this.x + (float)pad;
         if (this.showMovement.isEnabled()) {
            float centerX = currentX + 19.0F;
            float centerY = this.y + (float)pad + 19.0F;
            Draw.shapeF(ctx.gfx, currentX, this.y + (float)pad, 38.0F, 38.0F, Math.min(10.0F, (float)this.corners.getInt()), Theme.withAlpha(-15790319, 150));
            if (this.showCenterCross.isEnabled()) {
               ctx.fill(centerX - 10.0F, centerY, centerX + 11.0F, centerY + 1.0F, Theme.withAlpha(-7697782, 100));
               ctx.fill(centerX, centerY - 10.0F, centerX + 1.0F, centerY + 11.0F, Theme.withAlpha(-7697782, 100));
            }

            if (this.showTrail.isEnabled()) {
               int count = 0;

               for (MouseTracker.TrailPoint point : this.trail) {
                  float ageSeconds = (float)(System.currentTimeMillis() - point.timestamp) / 1000.0F;
                  int alpha = Math.max(0, Math.min(255, Math.round(255.0F * (1.0F - ageSeconds * this.decaySpeed.getFloat() / 100.0F))));
                  float size = Math.max(2.0F, this.dotSize.getFloat() * (0.55F + 0.45F * (float)alpha / 255.0F));
                  this.drawMarker(ctx, centerX + point.x - size / 2.0F, centerY + point.y - size / 2.0F, size, Theme.withAlpha(this.dotColor.getValue(), alpha));
                  if (++count >= this.trailLength.getInt()) {
                     break;
                  }
               }
            }

            float markerSize = this.dotSize.getFloat();
            this.drawMarker(
               ctx, centerX + this.indicatorX - markerSize / 2.0F, centerY + this.indicatorY - markerSize / 2.0F, markerSize, this.dotColor.getValue()
            );
            currentX += (float)(padSize + gap);
         }

         if (this.showClicks.isEnabled()) {
            boolean left = ctx.mc.mouseHandler.isLeftPressed();
            boolean right = ctx.mc.mouseHandler.isRightPressed();
            int idle = Theme.withAlpha(PX_TEXT, 165);
            int active = this.dotColor.getValue();
            Draw.shapeF(
               ctx.gfx,
               currentX,
               this.y + (float)pad + 2.0F,
               30.0F,
               20.0F,
               Math.min(10.0F, (float)this.corners.getInt()),
               left ? Theme.withAlpha(active, 140) : Theme.withAlpha(-15790319, 150)
            );
            Draw.shapeF(
               ctx.gfx,
               currentX + 34.0F,
               this.y + (float)pad + 2.0F,
               30.0F,
               20.0F,
               Math.min(10.0F, (float)this.corners.getInt()),
               right ? Theme.withAlpha(active, 140) : Theme.withAlpha(-15790319, 150)
            );
            if (this.showCps.isEnabled()) {
               ClickCounter clicks = ClickCounter.get();
               pxText(ctx, Integer.toString(clicks.getLeftCps()), currentX + 10.0F, this.y + (float)pad + 8.0F, left ? active : idle);
               pxText(ctx, Integer.toString(clicks.getRightCps()), currentX + 44.0F, this.y + (float)pad + 8.0F, right ? active : idle);
            } else {
               pxText(ctx, "L", currentX + 11.0F, this.y + (float)pad + 8.0F, left ? active : idle);
               pxText(ctx, "R", currentX + 45.0F, this.y + (float)pad + 8.0F, right ? active : idle);
            }
         }
      }
   }

   private void updateTrail() {
      long now = System.currentTimeMillis();
      if (!this.showTrail.isEnabled()) {
         this.trail.clear();
      } else if (now - this.lastTrailUpdate >= (long)this.updateInterval.getInt()) {
         this.lastTrailUpdate = now;
         this.trail.addFirst(new MouseTracker.TrailPoint(this.indicatorX, this.indicatorY, now));

         while (this.trail.size() > this.trailLength.getInt()) {
            this.trail.removeLast();
         }
      }
   }

   private void drawMarker(HudDrawContext ctx, float markerX, float markerY, float size, int color) {
      float radius = this.shape.getValue().equals("Circle") ? size / 2.0F : Math.min((float)this.corners.getInt(), size / 4.0F);
      Draw.shapeF(ctx.gfx, markerX, markerY, size, size, radius, color);
   }

   private static float clamp(float value, float min, float max) {
      return Math.max(min, Math.min(max, value));
   }

   private static record TrailPoint(float x, float y, long timestamp) {
   }
}
