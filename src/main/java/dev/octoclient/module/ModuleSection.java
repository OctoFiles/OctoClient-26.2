package dev.octoclient.module;

public enum ModuleSection {
   COMBAT("Combat"),
   CRYSTAL("Crystal PvP"),
   ANCHOR("Anchor PvP"),
   MACE("Mace PvP"),
   MOVEMENT("Movement"),
   RENDER("Render"),
   WORLD("World & Exploit"),
   DEFENSIVE("Defensive"),
   GLAZED("Glazed"),
   JORU("Joru"),
   REJECTS("Rejects");

   public final String label;

   private ModuleSection(String label) {
      this.label = label;
   }
}
