package dev.octoclient.util;

import dev.octoclient.module.settings.ClientSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

import java.util.HashMap;
import java.util.Map;

/**
 * Text helpers for the dashboard and the HUD editor.
 *
 * <p>All UI text renders with Minecraft's own font ({@code minecraft:default}):
 * the 8 px bitmap glyphs, one pixel of advance per glyph gap, and the vanilla
 * bold pass that draws every glyph a second time one pixel to the right. That
 * is what makes the dashboard read as part of the game instead of a web page
 * pasted on top of it.</p>
 *
 * <p>Sizes are therefore Minecraft sizes: {@code 1.0} = one glyph pixel = 8 px
 * of text, {@code 2.0} = the same glyphs at double size (16 px), exactly like
 * vanilla titles. Only Font Awesome is still a TTF, for the icon glyphs.</p>
 *
 * <p>The dashboard uses {@link #UI} rather than {@code minecraft:default}: it
 * is the same ascii atlas, but declared as an OctoClient font, so its glyph
 * sheet gets the mipmapped linear sampler from FontTextureMixin. At the
 * fractional GUI scales this UI renders at, that is the difference between
 * uneven doubled pixels and clean text.</p>
 */
public final class UiFonts {
    /**
     * TrueType UI font (font/ui_ttf.json): Windows Segoe UI, rendered from a
     * font outline instead of the 8 px bitmap atlas, so dashboard and HUD text
     * stays smooth at every GUI scale. Falls back to the vanilla default font
     * for the few glyphs Segoe UI does not carry.
     */
    public static final Identifier UI = Identifier.fromNamespaceAndPath("octoclient", "ui_ttf");
    /**
     * The Minecraft faces, one font resource each (font/ui_mc_*.json), rasterized
     * from the same OTF outlines the game's own font was traced into. Picked by
     * the client's Font setting; missing glyphs fall back to {@code minecraft:default}.
     */
    public static final Identifier UI_MC_REGULAR =
            Identifier.fromNamespaceAndPath("octoclient", "ui_mc_regular");
    public static final Identifier UI_MC_BOLD =
            Identifier.fromNamespaceAndPath("octoclient", "ui_mc_bold");
    public static final Identifier UI_MC_ITALIC =
            Identifier.fromNamespaceAndPath("octoclient", "ui_mc_italic");
    public static final Identifier UI_MC_BOLD_ITALIC =
            Identifier.fromNamespaceAndPath("octoclient", "ui_mc_bold_italic");
    public static final Identifier UI_MC_GALACTIC =
            Identifier.fromNamespaceAndPath("octoclient", "ui_mc_galactic");
    public static final Identifier UI_MC_ILLAGERALT =
            Identifier.fromNamespaceAndPath("octoclient", "ui_mc_illageralt");

    /** Font resource for the face chosen in the client's Font setting. */
    public static Identifier ui() {
        return switch (ClientSettings.uiFontName()) {
            case ClientSettings.FONT_VANILLA -> UI_MC_REGULAR;
            case ClientSettings.FONT_BOLD -> UI_MC_BOLD;
            case ClientSettings.FONT_ITALIC -> UI_MC_ITALIC;
            case ClientSettings.FONT_BOLD_ITALIC -> UI_MC_BOLD_ITALIC;
            case ClientSettings.FONT_GALACTIC -> UI_MC_GALACTIC;
            case ClientSettings.FONT_ILLAGERALT -> UI_MC_ILLAGERALT;
            default -> UI;
        };
    }
    /** Font Awesome Free 6.5.2 solid icon font (assets/octoclient/font/octo_icons.json). */
    public static final Identifier ICONS = Identifier.fromNamespaceAndPath("octoclient", "octo_icons");

    /** Glyph height of the vanilla font in GUI pixels. */
    public static final int TEXT_HEIGHT = 8;
    /** Vanilla line box. */
    public static final int LINE_HEIGHT = 9;

    // Font Awesome solid codepoints used by the dashboard (verified present in
    // fa-solid-900.ttf 6.5.2 via Java AWT canDisplay).
    public static final int ICON_GAUGE = 0xF625;          // fa-gauge
    public static final int ICON_EYE = 0xF06E;            // fa-eye
    public static final int ICON_SCREWDRIVER = 0xF7D9;    // fa-screwdriver-wrench
    public static final int ICON_SLIDERS = 0xF1DE;        // fa-sliders
    public static final int ICON_SEARCH = 0xF002;         // fa-magnifying-glass
    public static final int ICON_SHIELD = 0xF3ED;         // fa-shield-halved
    public static final int ICON_CHECK = 0xF058;          // fa-circle-check
    public static final int ICON_XMARK = 0xF00D;          // fa-xmark
    public static final int ICON_GEAR = 0xF013;           // fa-gear
    public static final int ICON_CHEVRON = 0xF078;        // fa-chevron-down
    public static final int ICON_CHEVRON_UP = 0xF077;     // fa-chevron-up
    public static final int ICON_CHEVRON_LEFT = 0xF053;   // fa-chevron-left
    public static final int ICON_CHEVRON_RIGHT = 0xF054;  // fa-chevron-right
    public static final int ICON_SHIRT = 0xF553;          // fa-shirt
    public static final int ICON_STAR = 0xF005;          // fa-star
    public static final int ICON_INFO = 0xF05A;          // fa-circle-info
    public static final int ICON_KEYBOARD = 0xF11C;      // fa-keyboard
    public static final int ICON_LIST = 0xF0CA;          // fa-list-ul
    public static final int ICON_WRENCH = 0xF7D9;        // fa-screwdriver-wrench (alias)

    /**
     * Shaping a Component for every draw and width query dominated the UI frame
     * time. Both results only depend on the text and weight, so they are cached;
     * the caches are dropped whenever the font instance is replaced (resource
     * reload) because its glyph metrics may change with it.
     */
    private static final int CACHE_LIMIT = 2048;
    private static final Map<String, FormattedCharSequence> SEQ = new HashMap<>();
    private static final Map<String, FormattedCharSequence> SEQ_BOLD = new HashMap<>();
    private static final Map<String, Integer> WIDTH = new HashMap<>();
    private static final Map<String, Integer> WIDTH_BOLD = new HashMap<>();
    private static final Map<Integer, FormattedCharSequence> ICON_SEQ = new HashMap<>();
    private static final Map<Integer, Integer> ICON_WIDTH = new HashMap<>();
    private static Font cacheFont;
    /** Font resource the caches were built with; a Font setting change drops them. */
    private static Identifier cacheFace;

    private UiFonts() {
    }

    private static void checkFont() {
        Font font = Minecraft.getInstance().font;
        Identifier face = ui();
        if (font == cacheFont && face.equals(cacheFace)) {
            return;
        }
        cacheFont = font;
        cacheFace = face;
        SEQ.clear();
        SEQ_BOLD.clear();
        WIDTH.clear();
        WIDTH_BOLD.clear();
        ICON_SEQ.clear();
        ICON_WIDTH.clear();
    }

    /** Vanilla-glyph component, bold uses the game's own bold pass. */
    public static Component component(String text, boolean bold) {
        return Component.literal(text).withStyle(Style.EMPTY.withBold(bold)
                .withFont(new FontDescription.Resource(ui())));
    }

    /** Pre-shaped sequence ready for GuiGraphicsExtractor.text(). */
    public static FormattedCharSequence seq(String text, boolean bold) {
        checkFont();
        Map<String, FormattedCharSequence> cache = bold ? SEQ_BOLD : SEQ;
        FormattedCharSequence cached = cache.get(text);
        if (cached != null) {
            return cached;
        }
        if (cache.size() >= CACHE_LIMIT) {
            cache.clear();
        }
        FormattedCharSequence shaped = component(text, bold).getVisualOrderText();
        cache.put(text, shaped);
        return shaped;
    }

    /** Width of a text string in GUI pixels (vanilla metrics). */
    public static int width(String text, boolean bold) {
        checkFont();
        Map<String, Integer> cache = bold ? WIDTH_BOLD : WIDTH;
        Integer cached = cache.get(text);
        if (cached != null) {
            return cached;
        }
        if (cache.size() >= CACHE_LIMIT) {
            cache.clear();
        }
        int width = Minecraft.getInstance().font.width(component(text, bold));
        cache.put(text, width);
        return width;
    }

    /** Component that renders a single Font Awesome icon glyph. */
    public static Component iconComponent(int codepoint) {
        return Component.literal(new String(Character.toChars(codepoint)))
                .withStyle(Style.EMPTY.withFont(new FontDescription.Resource(ICONS)));
    }

    /** Pre-shaped icon sequence ready for GuiGraphicsExtractor.text(). */
    public static FormattedCharSequence iconSeq(int codepoint) {
        checkFont();
        FormattedCharSequence cached = ICON_SEQ.get(codepoint);
        if (cached != null) {
            return cached;
        }
        FormattedCharSequence shaped = iconComponent(codepoint).getVisualOrderText();
        ICON_SEQ.put(codepoint, shaped);
        return shaped;
    }

    /** Width of an icon glyph in GUI pixels. */
    public static int iconWidth(int codepoint) {
        checkFont();
        Integer cached = ICON_WIDTH.get(codepoint);
        if (cached != null) {
            return cached;
        }
        int width = Minecraft.getInstance().font.width(iconComponent(codepoint));
        ICON_WIDTH.put(codepoint, width);
        return width;
    }
}
