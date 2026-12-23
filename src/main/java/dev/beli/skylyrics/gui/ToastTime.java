package dev.beli.skylyrics.gui;

import net.minecraft.client.Minecraft;

public final class ToastTime {
   private ToastTime() {
   }

   public static double multiplier() {
      Minecraft mc = Minecraft.getInstance();
      return mc != null && mc.options != null ? mc.options.notificationDisplayTime().get() : 1.0;
   }

   public static float shownFor(float base, double multiplier) {
      if (Double.isNaN(multiplier)) {
         multiplier = 1.0;
      }

      return base * (float)Math.max(0.0, Math.min(10.0, multiplier));
   }
}
