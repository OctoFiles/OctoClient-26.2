package dev.octoclient.module;

/**
 * Sections inside the hidden ??? tab. The tab itself stays one category, the
 * cards are grouped by these labels in the order below so the catalog reads
 * like the feature list (Combat, Crystal, Anchor, Mace, Movement, Render,
 * World, Defensive).
 */
public enum ModuleSection {
    COMBAT("Combat"),
    CRYSTAL("Crystal PvP"),
    ANCHOR("Anchor PvP"),
    MACE("Mace PvP"),
    MOVEMENT("Movement"),
    RENDER("Render"),
    WORLD("World & Exploit"),
    DEFENSIVE("Defensive");

    public final String label;

    ModuleSection(String label) {
        this.label = label;
    }
}
