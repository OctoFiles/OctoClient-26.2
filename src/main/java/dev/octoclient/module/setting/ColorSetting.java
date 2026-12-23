package dev.octoclient.module.setting;

public class ColorSetting extends Setting<Integer> {
   public ColorSetting(String name, String description, int defaultArgb) {
      super(name, description, defaultArgb);
   }

   public int getRed() {
      return this.getValue() >> 16 & 0xFF;
   }

   public int getGreen() {
      return this.getValue() >> 8 & 0xFF;
   }

   public int getBlue() {
      return this.getValue() & 0xFF;
   }

   public int getAlpha() {
      return this.getValue() >>> 24 & 0xFF;
   }

   public void setRgba(int r, int g, int b, int a) {
      this.setValue(Integer.valueOf((a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | b & 0xFF));
   }

   public int getRgb() {
      return this.getValue() & 16777215;
   }
}
