package com.nnpg.glazed.gui.widgets;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorWidget;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Mth;

public class WRandomBetweenSlider extends WWidget implements MeteorWidget {
   public Runnable action;
   public Runnable actionOnRelease;
   private double valueMin;
   private double valueMax;
   private final double min;
   private final double max;
   private final int decimalPlaces;
   private boolean draggingMin = false;
   private boolean draggingMax = false;
   private boolean minHandleMouseOver = false;
   private boolean maxHandleMouseOver = false;
   private double valueMinAtDragStart;
   private double valueMaxAtDragStart;

   public WRandomBetweenSlider(double valueMin, double valueMax, double min, double max, int decimalPlaces) {
      this.valueMin = Mth.clamp(valueMin, min, max);
      this.valueMax = Mth.clamp(valueMax, min, max);
      this.min = min;
      this.max = max;
      this.decimalPlaces = decimalPlaces;
   }

   protected double handleSize() {
      return this.theme.textHeight();
   }

   @Override
   protected void onCalculateSize() {
      double s = this.handleSize();
      this.width = s * 6.0;
      this.height = s;
   }

   public void setMin(double min) {
      if (min > this.valueMax) {
         min = this.valueMax;
      }

      if (min < this.min) {
         min = this.min;
      }

      this.valueMin = min;
   }

   public void setMax(double max) {
      if (max < this.valueMin) {
         max = this.valueMin;
      }

      if (max > this.max) {
         max = this.max;
      }

      this.valueMax = max;
   }

   public void set(double min, double max) {
      this.setMin(min);
      this.setMax(max);
   }

   public double getMin() {
      return this.valueMin;
   }

   public double getMax() {
      return this.valueMax;
   }

   private double getMinHandlePos() {
      double valuePercentage = (this.valueMin - this.min) / (this.max - this.min);
      return valuePercentage * (this.width - this.handleSize());
   }

   private double getMaxHandlePos() {
      double valuePercentage = (this.valueMax - this.min) / (this.max - this.min);
      return valuePercentage * (this.width - this.handleSize());
   }

   @Override
   public boolean onMouseClicked(MouseButtonEvent click, boolean doubled) {
      double mouseX = click.x();
      int button = click.button();
      if (this.mouseOver) {
         this.valueMinAtDragStart = this.valueMin;
         this.valueMaxAtDragStart = this.valueMax;
         double handleSize = this.handleSize();
         double minHandleX = this.x + handleSize / 2.0 + this.getMinHandlePos();
         double maxHandleX = this.x + handleSize / 2.0 + this.getMaxHandlePos();
         double distToMin = Math.abs(mouseX - minHandleX);
         double distToMax = Math.abs(mouseX - maxHandleX);
         if (distToMin <= distToMax && distToMin <= handleSize / 2.0) {
            this.draggingMin = true;
            return true;
         } else if (distToMax <= handleSize / 2.0) {
            this.draggingMax = true;
            return true;
         } else {
            double clickValue = (mouseX - (this.x + handleSize / 2.0)) / (this.width - handleSize) * (this.max - this.min) + this.min;
            if (Math.abs(clickValue - this.valueMin) <= Math.abs(clickValue - this.valueMax)) {
               this.setMin(clickValue);
               this.draggingMin = true;
            } else {
               this.setMax(clickValue);
               this.draggingMax = true;
            }

            if (this.action != null) {
               this.action.run();
            }

            return true;
         }
      } else {
         return false;
      }
   }

   @Override
   public void onMouseMoved(double mouseX, double mouseY, double lastMouseX, double lastMouseY) {
      double handleSize = this.handleSize();
      double minHandleX = this.x + handleSize / 2.0 + this.getMinHandlePos();
      double maxHandleX = this.x + handleSize / 2.0 + this.getMaxHandlePos();
      this.minHandleMouseOver = Math.abs(mouseX - minHandleX) <= handleSize / 2.0 && mouseY >= this.y && mouseY <= this.y + this.height;
      this.maxHandleMouseOver = Math.abs(mouseX - maxHandleX) <= handleSize / 2.0 && mouseY >= this.y && mouseY <= this.y + this.height;
      boolean mouseOverX = mouseX >= this.x + handleSize / 2.0 && mouseX <= this.x + handleSize / 2.0 + this.width - handleSize;
      this.mouseOver = mouseOverX && mouseY >= this.y && mouseY <= this.y + this.height;
      if ((this.draggingMin || this.draggingMax) && mouseOverX) {
         double valueWidth = mouseX - (this.x + handleSize / 2.0);
         valueWidth = Mth.clamp(valueWidth, 0.0, this.width - handleSize);
         double newValue = valueWidth / (this.width - handleSize) * (this.max - this.min) + this.min;
         if (this.draggingMin) {
            this.setMin(newValue);
         } else {
            this.setMax(newValue);
         }

         if (this.action != null) {
            this.action.run();
         }
      }
   }

   @Override
   public boolean onMouseReleased(MouseButtonEvent click) {
      if (!this.draggingMin && !this.draggingMax) {
         return false;
      } else {
         if ((this.valueMin != this.valueMinAtDragStart || this.valueMax != this.valueMaxAtDragStart) && this.actionOnRelease != null) {
            this.actionOnRelease.run();
         }

         this.draggingMin = false;
         this.draggingMax = false;
         return true;
      }
   }

   @Override
   protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
      double handleSize = this.handleSize();
      double minHandlePos = this.getMinHandlePos();
      double maxHandlePos = this.getMaxHandlePos();
      this.renderBar(renderer, minHandlePos, maxHandlePos, handleSize);
      this.renderHandles(renderer, minHandlePos, maxHandlePos, handleSize);
   }

   private void renderBar(GuiRenderer renderer, double minHandlePos, double maxHandlePos, double handleSize) {
      MeteorGuiTheme theme = this.theme();
      double s = theme.scale(3.0);
      double barX = this.x + handleSize / 2.0;
      double barY = this.y + this.height / 2.0 - s / 2.0;
      double barWidth = this.width - handleSize;
      if (minHandlePos > 0.0) {
         renderer.quad(barX, barY, minHandlePos, s, theme.sliderRight.get());
      }

      double activeWidth = maxHandlePos - minHandlePos;
      if (activeWidth > 0.0) {
         renderer.quad(barX + minHandlePos, barY, activeWidth, s, theme.sliderLeft.get());
      }

      double rightWidth = barWidth - maxHandlePos;
      if (rightWidth > 0.0) {
         renderer.quad(barX + maxHandlePos, barY, rightWidth, s, theme.sliderRight.get());
      }
   }

   private void renderHandles(GuiRenderer renderer, double minHandlePos, double maxHandlePos, double handleSize) {
      MeteorGuiTheme theme = this.theme();
      Color minColor = theme.sliderHandle.get(this.draggingMin, this.minHandleMouseOver);
      renderer.quad(this.x + minHandlePos, this.y, handleSize, handleSize, GuiRenderer.CIRCLE, minColor);
      Color maxColor = theme.sliderHandle.get(this.draggingMax, this.maxHandleMouseOver);
      renderer.quad(this.x + maxHandlePos, this.y, handleSize, handleSize, GuiRenderer.CIRCLE, maxColor);
   }

   @Override
   public String toString() {
      return this.decimalPlaces == 0
         ? String.format("%.0f - %.0f", this.valueMin, this.valueMax)
         : String.format("%." + this.decimalPlaces + "f - %." + this.decimalPlaces + "f", this.valueMin, this.valueMax);
   }
}
