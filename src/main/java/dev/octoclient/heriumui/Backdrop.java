package dev.octoclient.heriumui;

/** Liquid glass backdrop is not used in the OctoClient build. */
final class Backdrop {
   private Backdrop() {
   }

   static boolean glass(GuiGraphics context, int x, int y, int w, int h, int r, float opacity, float bend, int tint) {
      return false;
   }

   static void draw(GuiGraphics context, int x, int y, int w, int h, int r, float opacity, float bend) {
   }
}
