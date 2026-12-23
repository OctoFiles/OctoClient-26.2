package dev.octoclient.integration.oneconfig

import dev.octoclient.integration.oneconfig.PolyTheme.Surface

private class StyleLook(name: String, background: Int, border: Int, text: Int, muted: Int, surface: Surface, treatment: String) {
   public final val name: String
   public final val background: Int
   public final val border: Int
   public final val text: Int
   public final val muted: Int
   public final val surface: Surface
   public final val treatment: String

   init {
      this.name = name;
      this.background = background;
      this.border = border;
      this.text = text;
      this.muted = muted;
      this.surface = surface;
      this.treatment = treatment;
   }
}
