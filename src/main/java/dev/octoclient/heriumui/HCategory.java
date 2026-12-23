package dev.octoclient.heriumui;

/** Herium sidebar categories. */
public final class HCategory {
   public static final HCategory ALL = new HCategory("All");
   public static final HCategory COMBAT = new HCategory("Combat");
   public static final HCategory MOVEMENT = new HCategory("Movement");
   public static final HCategory RENDER = new HCategory("Render");
   public static final HCategory PLAYER = new HCategory("Player");
   public static final HCategory WORLD = new HCategory("World");
   public static final HCategory UTILITY = new HCategory("Utility");
   public static final HCategory HUD = new HCategory("HUD");
   public static final HCategory COSMETICS = new HCategory("Cosmetics");
   public static final HCategory CLIENT = new HCategory("Client");
   public static final HCategory SECRET = new HCategory("???");

   public final String title;

   private HCategory(String title) {
      this.title = title;
   }
}
