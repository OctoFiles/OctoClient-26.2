package dev.beli.skylyrics.render;

public final class SmoothPages {
   private static boolean placing;

   private SmoothPages() {
   }

   static boolean smooth(String namespace, Object bitmap) {
      return bitmap instanceof RgbaGlyph && "skylyrics".equals(namespace);
   }

   public static boolean begin(String namespace, Object bitmap) {
      boolean smooth = smooth(namespace, bitmap);
      if (smooth) {
         ((RgbaGlyph)bitmap).skylyrics$asPicture();
      }

      boolean before = placing;
      placing = smooth;
      return before;
   }

   public static void end(boolean before) {
      placing = before;
   }

   public static boolean newPageSmooth() {
      return placing;
   }

   public static boolean takes(boolean smoothPage) {
      return smoothPage == placing;
   }
}
