package dev.octoclient.module.cosmetics;

import java.util.List;
import java.util.Locale;
import net.minecraft.resources.Identifier;

public final class BandanaDesigns {
   private static final List<String> FILES = List.of(
      "black_lightning_bandana/black_lightning_bandana.png",
      "cny_bandana/cny_bandana.png",
      "green_lightning_bandana/green_lightning_bandana.png",
      "heaven_lightning_bandana/heaven_lightning_bandana.png",
      "norisk_inferno_bandana/norisk_inferno_bandana.png",
      "norisk_plasma_bandana/norisk_plasma_bandana.png",
      "pink_lightning_bandana/pink_lightning_bandana.png",
      "purple_lightning_bandana/purple_lightning_bandana.png",
      "red_lightning_bandana/red_lightning_bandana.png",
      "spring_bandana/spring_bandana.png",
      "summer_love_bandana/summer_love_bandana.png",
      "turquoise_lightning_bandana/turquoise_lightning_bandana.png",
      "white_lightning_bandana/white_lightning_bandana.png"
   );
   public static final List<BandanaDesigns.Design> ALL = FILES.stream().map(BandanaDesigns::create).toList();

   private BandanaDesigns() {
   }

   private static BandanaDesigns.Design create(String texturePath) {
      String fileName = texturePath.substring(texturePath.lastIndexOf(47) + 1);
      int dot = fileName.lastIndexOf('.');
      if (dot >= 0) {
         fileName = fileName.substring(0, dot);
      }
      StringBuilder name = new StringBuilder();

      for (String word : fileName.split("_")) {
         if (!name.isEmpty()) {
            name.append(' ');
         }

         name.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
      }

      return new BandanaDesigns.Design(name.toString(), texturePath);
   }

   public static List<String> names() {
      return ALL.stream().map(BandanaDesigns.Design::name).toList();
   }

   public static BandanaDesigns.Design byName(String name) {
      return ALL.stream().filter(design -> design.name().equals(name)).findFirst().orElse(null);
   }

   public static record Design(String name, String texturePath) {
      public Identifier texture() {
         return Identifier.fromNamespaceAndPath("octoclient", "textures/cosmetic/bandanas/" + this.texturePath);
      }

      private String baseName() {
         int dot = this.texturePath.lastIndexOf('.');
         return dot >= 0 ? this.texturePath.substring(0, dot) : this.texturePath;
      }

      public String geometryResource() {
         return "/assets/octoclient/cosmetic/bandanas/" + this.baseName() + ".geo.json";
      }

      public String animationResource() {
         return "/assets/octoclient/cosmetic/bandanas/" + this.baseName() + ".animation.json";
      }
   }
}
