package com.nnpg.glazed.gui.widgets;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.containers.WHorizontalList;

public class WRandomBetweenDoubleEdit extends WHorizontalList {
   public Runnable action;
   private final meteordevelopment.meteorclient.gui.widgets.input.WTextBox minEdit;
   private final meteordevelopment.meteorclient.gui.widgets.input.WTextBox maxEdit;
   private final WRandomBetweenSlider slider;
   private final double absoluteMin;
   private final double absoluteMax;
   private final double sliderMin;
   private final double sliderMax;
   private final boolean noSlider;

   public WRandomBetweenDoubleEdit(
      GuiTheme theme, double min, double max, double absoluteMin, double absoluteMax, double sliderMin, double sliderMax, boolean noSlider
   ) {
      this.theme = theme;
      this.absoluteMin = absoluteMin;
      this.absoluteMax = absoluteMax;
      this.sliderMin = sliderMin;
      this.sliderMax = sliderMax;
      this.noSlider = noSlider;
      this.minEdit = this.add(theme.textBox(String.format("%.2f", min), this::filter)).minWidth(50.0).widget();
      if (!noSlider) {
         this.slider = this.add(new WRandomBetweenSlider(min, max, sliderMin, sliderMax, 2)).expandX().widget();
      } else {
         this.slider = null;
      }

      this.maxEdit = this.add(theme.textBox(String.format("%.2f", max), this::filter)).minWidth(50.0).widget();
      this.minEdit.action = () -> {
         try {
            double newMin = Double.parseDouble(this.minEdit.get());
            newMin = Math.max(absoluteMin, Math.min(absoluteMax, newMin));
            if (newMin > this.getMax()) {
               this.maxEdit.set(String.format("%.2f", newMin));
            }

            if (!noSlider && this.slider != null) {
               this.slider.set(newMin, this.getMax());
            }

            if (this.action != null) {
               this.action.run();
            }
         } catch (NumberFormatException var8x) {
            this.minEdit.set(String.format("%.2f", this.getMin()));
         }
      };
      this.maxEdit.action = () -> {
         try {
            double newMax = Double.parseDouble(this.maxEdit.get());
            newMax = Math.max(absoluteMin, Math.min(absoluteMax, newMax));
            if (newMax < this.getMin()) {
               this.minEdit.set(String.format("%.2f", newMax));
            }

            if (!noSlider && this.slider != null) {
               this.slider.set(this.getMin(), newMax);
            }

            if (this.action != null) {
               this.action.run();
            }
         } catch (NumberFormatException var8x) {
            this.maxEdit.set(String.format("%.2f", this.getMax()));
         }
      };
      if (this.slider != null) {
         this.slider.action = () -> {
            this.minEdit.set(String.format("%.2f", this.slider.getMin()));
            this.maxEdit.set(String.format("%.2f", this.slider.getMax()));
            if (this.action != null) {
               this.action.run();
            }
         };
      }
   }

   public void set(double min, double max) {
      this.minEdit.set(String.format("%.2f", min));
      this.maxEdit.set(String.format("%.2f", max));
      if (this.slider != null) {
         this.slider.set(min, max);
      }
   }

   public double getMin() {
      try {
         return Double.parseDouble(this.minEdit.get());
      } catch (NumberFormatException var2) {
         return this.absoluteMin;
      }
   }

   public double getMax() {
      try {
         return Double.parseDouble(this.maxEdit.get());
      } catch (NumberFormatException var2) {
         return this.absoluteMax;
      }
   }

   private boolean filter(String text, char c) {
      boolean validate = true;
      boolean good;
      if (c == '-' && !text.contains("-")) {
         good = true;
         validate = false;
      } else if (c == '.' && !text.contains(".")) {
         good = true;
      } else {
         good = Character.isDigit(c);
      }

      if (good && validate) {
         try {
            Double.parseDouble(text + c);
         } catch (NumberFormatException var6) {
            good = false;
         }
      }

      return good;
   }
}
