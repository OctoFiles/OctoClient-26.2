package dev.octoclient.integration.oneconfig

import dev.octoclient.module.cosmetics.CosmeticKind

private object CosmeticGalleryState private constructor() {
   @JvmStatic
   public CosmeticGalleryState INSTANCE = new CosmeticGalleryState();

   public final var filter: CosmeticKind?
      internal set
   public final var search: String = ""
      internal set
   public final var previewName: String?
      internal set
   public final var yaw: Float
      internal set

}
