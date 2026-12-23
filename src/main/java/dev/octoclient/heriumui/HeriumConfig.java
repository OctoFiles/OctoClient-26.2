package dev.octoclient.heriumui;

/** Window size values of the Herium panel: same defaults as Herium. */
final class HeriumConfig {
   static final HeriumConfig INSTANCE = new HeriumConfig();
   final OptInt panelWidth = new OptInt(68);
   final OptInt panelHeight = new OptInt(74);
   final OptInt panelScale = new OptInt(100);
   final OptBool blur = new OptBool(true);
   final OptInt backgroundDim = new OptInt(45);
   final OptInt glassTint = new OptInt(45);

   private HeriumConfig() {
   }

   int getKey() {
      return 344;
   }

   static final class OptInt {
      private int value;

      OptInt(int value) {
         this.value = value;
      }

      int get() {
         return this.value;
      }

      OptInt set(int value) {
         this.value = value;
         return this;
      }
   }

   static final class OptBool {
      private boolean value;

      OptBool(boolean value) {
         this.value = value;
      }

      boolean get() {
         return this.value;
      }

      OptBool set(boolean value) {
         this.value = value;
         return this;
      }
   }
}
