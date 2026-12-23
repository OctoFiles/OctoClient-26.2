package dev.octoclient.module.cosmetics;

public enum CosmeticKind {
   CAPE("Capes"),
   BANDANA("Bandanas"),
   SHIELD("Shields"),
   WINGS("Wings"),
   PET("Pets"),
   ACCESSORY("Accessories"),
   HAT("Hats"),
   NAMETAG("Name Tags"),
   BLC_ICONS("BLC Icons"),
   AURA("Aura");

   public final String title;

   private CosmeticKind(String title) {
      this.title = title;
   }
}
