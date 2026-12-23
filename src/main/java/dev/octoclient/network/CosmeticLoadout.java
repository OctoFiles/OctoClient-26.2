package dev.octoclient.network;

public record CosmeticLoadout(
   String bandana,
   String wings,
   boolean hat,
   int hatColor,
   boolean halo,
   int haloColor,
   boolean aura,
   int auraColor,
   String auraShape,
   String cape,
   String accessory,
   String hatDesign,
   String minimeSkinUser,
   String catalogSelection,
   boolean nametagEnabled,
   boolean nametagHealth,
   boolean nametagDistance,
   int nametagColor,
   String nametagAnimation,
   float nametagAnimationHeight,
   String capeSettings
) {
   public static final CosmeticLoadout EMPTY = new CosmeticLoadout("", "", false, 0, false, 0, false, 0, "Ring", "", "", "", "", "");
   public static final String DEFAULT_AURA_SHAPE = "Ring";
   private static final int SHARED_MAX_FIELD = 120;
   private static final int SHARED_MAX_CHARS = 512;

   public CosmeticLoadout(
      String bandana,
      String wings,
      boolean hat,
      int hatColor,
      boolean halo,
      int haloColor,
      boolean aura,
      int auraColor,
      String auraShape,
      String cape,
      String accessory,
      String hatDesign,
      String minimeSkinUser
   ) {
      this(bandana, wings, hat, hatColor, halo, haloColor, aura, auraColor, auraShape, cape, accessory, hatDesign, minimeSkinUser, "");
   }

   public CosmeticLoadout(
      String bandana,
      String wings,
      boolean hat,
      int hatColor,
      boolean halo,
      int haloColor,
      boolean aura,
      int auraColor,
      String auraShape,
      String cape,
      String accessory,
      String hatDesign,
      String minimeSkinUser,
      String catalogSelection
   ) {
      this(
         bandana,
         wings,
         hat,
         hatColor,
         halo,
         haloColor,
         aura,
         auraColor,
         auraShape,
         cape,
         accessory,
         hatDesign,
         minimeSkinUser,
         catalogSelection,
         false,
         true,
         false,
         -1,
         "None",
         0.18F,
         ""
      );
   }

   public CosmeticLoadout(
      String bandana,
      String wings,
      boolean hat,
      int hatColor,
      boolean halo,
      int haloColor,
      boolean aura,
      int auraColor,
      String auraShape,
      String cape,
      String accessory,
      String hatDesign,
      String minimeSkinUser,
      String catalogSelection,
      boolean nametagEnabled,
      boolean nametagHealth,
      boolean nametagDistance,
      int nametagColor,
      String nametagAnimation,
      float nametagAnimationHeight
   ) {
      this(
         bandana,
         wings,
         hat,
         hatColor,
         halo,
         haloColor,
         aura,
         auraColor,
         auraShape,
         cape,
         accessory,
         hatDesign,
         minimeSkinUser,
         catalogSelection,
         nametagEnabled,
         nametagHealth,
         nametagDistance,
         nametagColor,
         nametagAnimation,
         nametagAnimationHeight,
         ""
      );
   }

   public String encodeLegacy() {
      String legacyCape = this.cape;
      if (!this.capeSettings.isEmpty() && !legacyCape.isEmpty()) {
         legacyCape = legacyCape + "~" + this.capeSettings;
      }

      return String.join(
         "|",
         this.bandana,
         this.wings,
         this.hat ? "1" : "0",
         Integer.toString(this.hatColor),
         this.halo ? "1" : "0",
         Integer.toString(this.haloColor),
         this.aura ? "1" : "0",
         Integer.toString(this.auraColor),
         this.auraShape,
         legacyCape
      );
   }

   public String encodeCanonical() {
      return String.join(
         "|",
         this.bandana,
         this.wings,
         this.hat ? "1" : "0",
         Integer.toString(this.hatColor),
         this.halo ? "1" : "0",
         Integer.toString(this.haloColor),
         this.aura ? "1" : "0",
         Integer.toString(this.auraColor),
         this.auraShape,
         this.cape,
         this.accessory,
         this.hatDesign,
         this.minimeSkinUser,
         this.catalogSelection,
         this.nametagFields(),
         this.capeSettings
      );
   }

   public String encodeShared() {
      String canonical = this.encodeCanonical();
      return acceptedBySharedApi(canonical) ? canonical : this.encodeLegacy();
   }

   private static boolean acceptedBySharedApi(String encoded) {
      if (encoded.length() > 512) {
         return false;
      } else {
         for (String field : encoded.split("\\|", -1)) {
            if (field.length() > 120) {
               return false;
            }
         }

         return true;
      }
   }

   public String encode() {
      String base = String.join(
         "|",
         this.bandana,
         this.wings,
         this.hat ? "1" : "0",
         Integer.toString(this.hatColor),
         this.halo ? "1" : "0",
         Integer.toString(this.haloColor),
         this.aura ? "1" : "0",
         Integer.toString(this.auraColor),
         this.auraShape
      );
      if (!this.capeSettings.isEmpty()) {
         return base
            + "|"
            + this.cape
            + "|"
            + this.accessory
            + "|"
            + this.hatDesign
            + "|"
            + this.minimeSkinUser
            + "|"
            + this.catalogSelection
            + "|"
            + this.nametagFields()
            + "|"
            + this.capeSettings;
      } else {
         String result;
         if (!this.catalogSelection.isEmpty()) {
            result = base
               + "|"
               + this.cape
               + "|"
               + this.accessory
               + "|"
               + this.hatDesign
               + "|"
               + this.minimeSkinUser
               + "|"
               + this.catalogSelection
               + "|"
               + (this.nametagEnabled ? "1" : "0")
               + "|"
               + (this.nametagHealth ? "1" : "0")
               + "|"
               + (this.nametagDistance ? "1" : "0")
               + "|"
               + this.nametagColor
               + "|"
               + this.nametagAnimation
               + "|"
               + this.nametagAnimationHeight;
         } else if (this.cape.isEmpty() && this.accessory.isEmpty() && this.hatDesign.isEmpty() && this.minimeSkinUser.isEmpty() && !this.nametagEnabled) {
            result = base;
         } else if (this.cape.isEmpty() && this.accessory.isEmpty() && this.hatDesign.isEmpty() && this.minimeSkinUser.isEmpty()) {
            result = base + "|||||" + this.nametagFields();
         } else {
            String withCape = base + "|" + this.cape;
            if (!this.accessory.isEmpty() || !this.hatDesign.isEmpty() || !this.minimeSkinUser.isEmpty()) {
               withCape = withCape + "|" + this.accessory;
            }

            if (!this.hatDesign.isEmpty() || !this.minimeSkinUser.isEmpty()) {
               withCape = withCape + "|" + this.hatDesign;
            }

            result = this.minimeSkinUser.isEmpty() ? withCape : withCape + "|" + this.minimeSkinUser;
         }

         return this.capeSettings.isEmpty() ? result : result + "|" + this.capeSettings;
      }
   }

   private String nametagFields() {
      return (this.nametagEnabled ? "1" : "0")
         + "|"
         + (this.nametagHealth ? "1" : "0")
         + "|"
         + (this.nametagDistance ? "1" : "0")
         + "|"
         + this.nametagColor
         + "|"
         + this.nametagAnimation
         + "|"
         + this.nametagAnimationHeight;
   }

   public static CosmeticLoadout decode(String raw) {
      if (raw != null && !raw.isEmpty()) {
         String[] parts = raw.split("\\|", -1);
         if (parts.length < 9) {
            return EMPTY;
         } else {
            String capeField = parts.length > 9 ? parts[9] : "";
            String cape = capeField;
            String capeSettings = parts.length > 20 ? parts[20] : "";
            int packed = capeField.indexOf(126);
            if (packed > 0) {
               cape = capeField.substring(0, packed);
               if (capeSettings.isEmpty()) {
                  capeSettings = capeField.substring(packed + 1);
               }
            }

            return new CosmeticLoadout(
               parts[0],
               parts[1],
               "1".equals(parts[2]),
               parseInt(parts[3], 0),
               "1".equals(parts[4]),
               parseInt(parts[5], 0),
               "1".equals(parts[6]),
               parseInt(parts[7], 0),
               parts[8].isEmpty() ? "Ring" : parts[8],
               cape,
               parts.length > 10 ? parts[10] : "",
               parts.length > 11 ? parts[11] : "",
               parts.length > 12 ? parts[12] : "",
               parts.length > 13 ? parts[13] : "",
               parts.length > 14 && "1".equals(parts[14]),
               parts.length <= 15 || "1".equals(parts[15]),
               parts.length > 16 && "1".equals(parts[16]),
               parseInt(parts.length > 17 ? parts[17] : "-1", -1),
               parts.length > 18 && !parts[18].isEmpty() ? parts[18] : "None",
               parseFloat(parts.length > 19 ? parts[19] : "0.18", 0.18F),
               capeSettings
            );
         }
      } else {
         return EMPTY;
      }
   }

   public boolean isEmpty() {
      return this.bandana.isEmpty()
         && this.wings.isEmpty()
         && !this.hat
         && !this.halo
         && !this.aura
         && this.cape.isEmpty()
         && this.accessory.isEmpty()
         && this.hatDesign.isEmpty()
         && this.minimeSkinUser.isEmpty()
         && this.catalogSelection.isEmpty();
   }

   private static int parseInt(String value, int fallback) {
      try {
         return Integer.parseInt(value.trim());
      } catch (NumberFormatException var3) {
         return fallback;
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
