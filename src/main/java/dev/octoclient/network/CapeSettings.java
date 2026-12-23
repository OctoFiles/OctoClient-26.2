package dev.octoclient.network;

import dev.octoclient.module.cosmetics.Cape;

public record CapeSettings(String style, String windMode, String movement, float gravity, float heightMultiplier, boolean computeGravityVector) {
   public static final CapeSettings DEFAULT = new CapeSettings("Smooth", "Waves", "Simulation V2", 25.0F, 6.0F, false);

   public static CapeSettings from(Cape cape) {
      return new CapeSettings(
         cape.style.getValue(),
         cape.windMode.getValue(),
         cape.movement.getValue(),
         cape.gravity.getFloat(),
         cape.heightMultiplier.getFloat(),
         cape.computeGravityVector.isEnabled()
      );
   }

   public String encode() {
      return String.join(
         "~",
         this.style,
         this.windMode,
         this.movement,
         Float.toString(this.gravity),
         Float.toString(this.heightMultiplier),
         this.computeGravityVector ? "1" : "0"
      );
   }

   public static CapeSettings decode(String raw) {
      if (raw != null && !raw.isEmpty()) {
         String[] parts = raw.split("~", -1);
         return parts.length < 6
            ? DEFAULT
            : new CapeSettings(
               parts[0], parts[1], parts[2], parseFloat(parts[3], DEFAULT.gravity()), parseFloat(parts[4], DEFAULT.heightMultiplier()), "1".equals(parts[5])
            );
      } else {
         return DEFAULT;
      }
   }

   private static float parseFloat(String value, float fallback) {
      try {
         return Float.parseFloat(value.trim());
      } catch (NumberFormatException var3) {
         return fallback;
      }
   }
}
