package dev.octoclient.menu

import androidx.compose.runtime.internal.StabilityInferred
import dev.octoclient.module.Module
import dev.octoclient.module.integration.JoruAdapter

@StabilityInferred(parameters = 1)
object OctoStudios private constructor() {
   @JvmStatic
   public OctoStudios INSTANCE = new OctoStudios();
   @JvmField
   @JvmStatic
   public int $stable;

   public final val all: List<StudioEntry> =
      CollectionsKt.listOf(
         new StudioEntry[]{
            new StudioEntry(
               "mapart",
               "Mapart Studio",
               "Bilder als Mapart planen, Materialien zählen und Schematic exportieren.",
               "Rechnet ein Bild in Mapart um: Materialliste, Aufbauplan und Schematic-Export für den Bau."
            ),
            new StudioEntry(
               "rename_studio",
               "Rename Studio",
               "Itemnamen mit Farben und Stilen für /rename vorbereiten.",
               "Setzt Farbcodes und Stile für /rename zusammen und legt den fertigen Namen in die Zwischenablage."
            ),
            new StudioEntry(
               "skin_studio",
               "Skin Studio",
               "Skins bearbeiten, sammeln und auf den eigenen Account anwenden.",
               "Bearbeitet die Skin-Teile auf einem 3D-Modell. Speichern wendet den Skin auf den eigenen Account an."
            ),
            new StudioEntry(
               "sky_studio",
               "Sky Studio",
               "Eigene Bilder als Himmel und gespeicherte Skies auswählen.",
               "Ersetzt den Himmel durch ein eigenes Bild; gespeicherte Skies lassen sich direkt umschalten."
            ),
            new StudioEntry(
               "texture_studio",
               "Texture Studio",
               "Texturen importieren, auswählen und zu einem eigenen Pack kombinieren.",
               "Baut aus importierten Bildern ein Texturen-Pack. Der Schalter lädt das Pack ins Spiel, ohne das Menü zu verlassen."
            )
         }
      )


   public fun module(id: String): Module? {
      return JoruAdapter.moduleFor(id);
   }

   public fun hasSwitch(id: String): Boolean {
      return JoruAdapter.hasSwitch(id);
   }

   public fun open(id: String) {
      JoruAdapter.openStudio(id);
   }
}
