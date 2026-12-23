package dev.octoclient.module;

public enum ModuleCategory {
   HUD("HUD", "hud"),
   RENDER("Render", "render"),
   UTILITY("Utility", "utility"),
   COSMETICS("Cosmetics", "cosmetics"),
   SETTINGS("Settings", "settings"),
   SECRET("???", "secret");

   public final String title;
   public final String id;

   private ModuleCategory(String title, String id) {
      this.title = title;
      this.id = id;
   }
}
