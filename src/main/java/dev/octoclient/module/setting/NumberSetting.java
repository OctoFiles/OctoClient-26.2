package dev.octoclient.module.setting;

public class NumberSetting extends Setting<Double> {
   private final double min;
   private final double max;
   private final double step;

   public NumberSetting(String name, String description, double defaultValue, double min, double max, double step) {
      super(name, description, defaultValue);
      this.min = min;
      this.max = max;
      this.step = step;
   }

   public double getMin() {
      return this.min;
   }

   public double getMax() {
      return this.max;
   }

   public double getStep() {
      return this.step;
   }

   public double getSnapped() {
      double v = Math.max(this.min, Math.min(this.max, this.getValue()));
      if (this.step > 0.0) {
         v = this.min + (double)Math.round((v - this.min) / this.step) * this.step;
         v = Math.max(this.min, Math.min(this.max, v));
      }

      return v;
   }

   public int getInt() {
      return (int)Math.round(this.getSnapped());
   }

   public float getFloat() {
      return (float)this.getSnapped();
   }

   public void setRaw(double v) {
      this.setValue(Double.valueOf(Math.max(this.min, Math.min(this.max, v))));
   }

   public float getFraction() {
      return (float)((this.getSnapped() - this.min) / (this.max - this.min));
   }

   public void setFraction(float f) {
      this.setRaw(this.min + (this.max - this.min) * (double)f);
   }
}
