package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.ui.Theme;
import dev.octoclient.util.Anim;
import dev.octoclient.util.ClickCounter;
import dev.octoclient.util.Draw;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import com.mojang.blaze3d.platform.InputConstants;

/** WASD keys plus LMB/RMB chips with live CPS, styled like the reference design. */
public class KeystrokesHud extends HudModule {
    /** Dev-only: {@code -Doctoclient.keystrokesPressed} holds every cap down for captures. */
    private static final boolean FORCE_PRESSED = Boolean.getBoolean("octoclient.keystrokesPressed");
    private static volatile KeystrokesHud instance;
    private static volatile long leftClickUntilNanos;
    private static volatile long rightClickUntilNanos;

    private final NumberSetting scale = new NumberSetting("HUD Scale", "Size of the widget", 1.0, 0.7, 2.5, 0.1);
    private final ModeSetting layout =
            new ModeSetting("Layout", "Choose key cap density", "Grid", java.util.List.of("Grid", "Compact"));
    /** What the widget shows: the classic WASD block, only bound keys or a full keyboard. */
    private final ModeSetting mode = new ModeSetting("Mode",
            "Standard: WASD and mouse; Hotkeys: only keys with a keybind; Keyboard: full layout",
            "Standard", java.util.List.of("Standard", "Hotkeys", "Keyboard"));
    private final NumberSetting corners = new NumberSetting("Corners", "Key cap corner radius", 6, 0, 18, 1);
    private final NumberSetting fontSize = new NumberSetting("Font Size", "Key label size", 1, 0.7, 2, 0.1);
    private final NumberSetting keyGap = new NumberSetting("Key Gap", "Space between key caps", 3, 0, 10, 1);
    private final BooleanSetting showMouse = new BooleanSetting("Mouse", "Show LMB / RMB with CPS", true);
    private final BooleanSetting showSpace = new BooleanSetting("Space", "Show the space bar row", false);
    private final BooleanSetting showCps = new BooleanSetting("Show CPS", "Show clicks per second below mouse buttons", true);
    private final NumberSetting fadeDelay = new NumberSetting("Key Fade Delay", "Pressed-key animation duration in milliseconds", 100, 0, 500, 10);
    private final ColorSetting idleColor = new ColorSetting("Idle Color", "Unpressed key color", 0xA50E0F14);
    private final ColorSetting pressBackground = new ColorSetting("Press Background", "Pressed key fill color", 0xC4CAD4);
    private final ColorSetting pressTextColor = new ColorSetting("Press Text Color", "Pressed key label color", 0xFFE8ECF2);

    private float wAnim;
    private float aAnim;
    private float sAnim;
    private float dAnim;
    private float spaceAnim;
    private float lmbAnim;
    private float rmbAnim;

    public KeystrokesHud() {
        super("Keystrokes", "WASD and mouse buttons with CPS", 'K');
        instance = this;
        addSetting(scale);
        addSetting(mode);
        addSetting(layout);
        addSetting(corners);
        addSetting(fontSize);
        addSetting(keyGap);
        addSetting(showMouse);
        addSetting(showSpace);
        addSetting(showCps);
        addSetting(fadeDelay);
        addSetting(idleColor);
        addSetting(pressBackground);
        addSetting(pressTextColor);
        addSetting(new ActionSetting("Customize", "Open the HUD layout editor with a live Keystrokes preview",
                "Open Layout Editor", () -> Minecraft.getInstance().setScreenAndShow(new dev.octoclient.ui.EditHudScreen())));
        this.x = 160;
        this.y = 92;
    }

    public static void recordMousePress(int button, int action) {
        if (action != InputConstants.PRESS || Minecraft.getInstance().player == null
                || Minecraft.getInstance().gui.screen() != null || instance == null || !instance.isEnabled()) {
            return;
        }
        long pulseNanos = (long) (Math.max(180f, instance.fadeDelay.getFloat()) * 1_000_000L);
        long until = System.nanoTime() + pulseNanos;
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            leftClickUntilNanos = until;
        } else if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
            rightClickUntilNanos = until;
        }
    }

    @Override
    public void render(HudDrawContext ctx, float tickDelta) {
        Minecraft mc = ctx.mc;
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        String currentMode = mode.getValue();
        if ("Hotkeys".equals(currentMode)) {
            renderHotkeys(ctx, mc, tickDelta);
            return;
        }
        if ("Keyboard".equals(currentMode)) {
            renderKeyboard(ctx, mc, tickDelta);
            return;
        }
        Options options = mc.options;
        float s = scale.getFloat();
        boolean compact = layout.getValue().equals("Compact");
        int key = (int) ((compact ? 14 : 18) * s);
        int gap = Math.max(0, Math.round(keyGap.getFloat() * s));
        int pad = Math.max(2, (int) ((compact ? 3 : 5) * s));
        int radius = Math.max(0, Math.round(corners.getFloat() * s));
        float animationStep = fadeDelay.getFloat() <= 0 ? 1f
                : Math.max(0.35f, Math.min(1f, 50f / fadeDelay.getFloat()));
        float dt = Math.max(tickDelta, 0.05f);

        wAnim = Anim.approach(wAnim, options.keyUp.isDown() ? 1 : 0, animationStep, dt);
        aAnim = Anim.approach(aAnim, options.keyLeft.isDown() ? 1 : 0, animationStep, dt);
        sAnim = Anim.approach(sAnim, options.keyDown.isDown() ? 1 : 0, animationStep, dt);
        dAnim = Anim.approach(dAnim, options.keyRight.isDown() ? 1 : 0, animationStep, dt);
        spaceAnim = Anim.approach(spaceAnim, options.keyJump.isDown() ? 1 : 0, animationStep, dt);
        long now = System.nanoTime();
        boolean leftPressed = mc.mouseHandler.isLeftPressed() || now < leftClickUntilNanos;
        boolean rightPressed = mc.mouseHandler.isRightPressed() || now < rightClickUntilNanos;
        lmbAnim = Anim.approach(lmbAnim, leftPressed ? 1 : 0, animationStep, dt);
        rmbAnim = Anim.approach(rmbAnim, rightPressed ? 1 : 0, animationStep, dt);
        if (FORCE_PRESSED) {
            // A capture cannot hold a key, so this pins every cap in its held look.
            wAnim = aAnim = sAnim = dAnim = spaceAnim = lmbAnim = rmbAnim = 1f;
        }

        // WASD is two rows (W + ASD), so the key block is 2 keys plus one gap.
        // The old 3-key height reserved a whole extra row and left a key-sized
        // hole under the mouse buttons.
        int width = key * 3 + gap * 2 + pad * 2;
        int height = key * 2 + gap + pad * 2;
        if (showSpace.isEnabled()) {
            height += gap + (int) ((compact ? 5 : 7) * s);
        }
        if (showMouse.isEnabled()) {
            height += gap + (int) ((compact ? 17 : 20) * s);
        }
        this.width = width;
        this.height = height;

        // Frosted sheet behind the keys — same liquid-glass pipeline as the
        // dashboard, so the widget reads as glass instead of a flat grey plate.
        int panelR = Math.min(Math.min(width, height) / 2, Math.max(2, radius));
        drawPanel(ctx, (int) x, (int) y, width, height, panelR,
                0x8E97C4, 0.94f, 0f, 70);

        float kx = x + pad;
        float ky = y + pad;
        // W centered above ASD.
        drawKey(ctx, kx + key + gap, ky, key, key, "W", wAnim, radius, s, false, null);
        drawKey(ctx, kx, ky + key + gap, key, key, "A", aAnim, radius, s, false, null);
        drawKey(ctx, kx + key + gap, ky + key + gap, key, key, "S", sAnim, radius, s, false, null);
        drawKey(ctx, kx + (key + gap) * 2, ky + key + gap, key, key, "D", dAnim, radius, s, false, null);
        float rowY = ky + (key + gap) * 2;

        if (showSpace.isEnabled()) {
            int spaceH = (int) ((compact ? 5 : 7) * s);
            drawKey(ctx, kx, rowY, width - pad * 2, spaceH, "", spaceAnim, radius, s, false, null);
            rowY += spaceH + gap;
        }
        if (showMouse.isEnabled()) {
            int mouseH = (int) ((compact ? 17 : 20) * s);
            int halfW = (width - pad * 2 - gap) / 2;
            ClickCounter clicks = ClickCounter.get();
            drawKey(ctx, kx, rowY, halfW, mouseH, "LMB", lmbAnim, radius, s, showCps.isEnabled(),
                    showCps.isEnabled() ? clicks.getLeftCps() + " CPS" : null);
            drawKey(ctx, kx + halfW + gap, rowY, halfW, mouseH, "RMB", rmbAnim, radius, s, showCps.isEnabled(),
                    showCps.isEnabled() ? clicks.getRightCps() + " CPS" : null);
        }
    }

    /** Smoothed press state per keybind (Hotkeys mode). */
    private final java.util.Map<KeyMapping, Float> hotkeyAnims = new java.util.IdentityHashMap<>();
    /** Smoothed press state per GLFW key code (Keyboard mode). */
    private final java.util.Map<Integer, Float> keyboardAnims = new java.util.HashMap<>();

    /**
     * Bound controls and their labels are rebuilt at most once per second: the
     * key map only changes when the player edits their controls, and the old
     * path allocated a list, ran a getString() per control and sorted the result
     * on every frame.
     */
    private final java.util.List<KeyMapping> hotkeyBound = new java.util.ArrayList<>();
    private final java.util.List<String> hotkeyLabels = new java.util.ArrayList<>();
    private long hotkeyCacheNanos;
    private boolean hotkeyCacheValid;

    private void rebuildHotkeyCache(Minecraft mc) {
        hotkeyBound.clear();
        hotkeyLabels.clear();
        for (KeyMapping mapping : mc.options.keyMappings) {
            if (mapping != null && !mapping.isUnbound()) {
                hotkeyBound.add(mapping);
            }
        }
        hotkeyBound.sort(java.util.Comparator.comparing(m -> m.getTranslatedKeyMessage().getString()));
        for (KeyMapping mapping : hotkeyBound) {
            hotkeyLabels.add(labelFor(mapping));
        }
        hotkeyCacheValid = true;
        hotkeyCacheNanos = System.nanoTime();
    }

    /**
     * Hotkeys mode: every key that actually has a keybind in the game's controls,
     * in a compact grid. Unbound controls are left out, as requested.
     */
    private void renderHotkeys(HudDrawContext ctx, Minecraft mc, float tickDelta) {
        float s = scale.getFloat();
        boolean compact = layout.getValue().equals("Compact");
        int keyH = (int) ((compact ? 14 : 18) * s);
        int gap = Math.max(0, Math.round(keyGap.getFloat() * s));
        int pad = Math.max(2, (int) ((compact ? 3 : 5) * s));
        int radius = Math.max(0, Math.round(corners.getFloat() * s));
        float step = fadeDelay.getFloat() <= 0 ? 1f
                : Math.max(0.35f, Math.min(1f, 50f / fadeDelay.getFloat()));
        float dt = Math.max(tickDelta, 0.05f);

        if (!hotkeyCacheValid || System.nanoTime() - hotkeyCacheNanos > 1_000_000_000L) {
            rebuildHotkeyCache(mc);
        }
        java.util.List<KeyMapping> bound = hotkeyBound;
        int shown = Math.min(bound.size(), 30);
        if (shown == 0) {
            this.width = 0;
            this.height = 0;
            return;
        }
        int cols = Math.max(1, Math.min(3, (int) Math.ceil(Math.sqrt(shown))));
        int rows = (shown + cols - 1) / cols;
        int labelW = 0;
        for (int i = 0; i < shown; i++) {
            labelW = Math.max(labelW, ctx.textWidth(hotkeyLabels.get(i)));
        }
        int cellW = Math.max((int) (keyH * 1.6f), labelW + pad * 2);
        int sheetW = cols * cellW + (cols - 1) * gap + pad * 2;
        int sheetH = rows * keyH + (rows - 1) * gap + pad * 2;
        this.width = sheetW;
        this.height = sheetH;
        drawPanel(ctx, (int) x, (int) y, sheetW, sheetH,
                Math.min(Math.min(sheetW, sheetH) / 2, Math.max(2, radius)), 0x8E97C4, 0.94f, 0f, 70);

        for (int i = 0; i < shown; i++) {
            KeyMapping mapping = bound.get(i);
            float a = hotkeyAnims.getOrDefault(mapping, 0f);
            a = Anim.approach(a, mapping.isDown() ? 1f : 0f, step, dt);
            hotkeyAnims.put(mapping, a);
            int col = i % cols;
            int row = i / cols;
            drawKey(ctx, x + pad + col * (cellW + gap), y + pad + row * (keyH + gap),
                    cellW, keyH, hotkeyLabels.get(i), a, radius, s, false, null);
        }
    }

    private static String labelFor(KeyMapping mapping) {
        String label = mapping.getTranslatedKeyMessage().getString();
        return label.isEmpty() ? "?" : label;
    }

    // ------------------------------------------------------------------ keyboard

    private static final String[][] KEYBOARD_LABELS = {
            {"Esc", "1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "-", "=", "Bksp"},
            {"Tab", "Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P", "[", "]", "\\"},
            {"Caps", "A", "S", "D", "F", "G", "H", "J", "K", "L", ";", "'", "Enter"},
            {"Shift", "Z", "X", "C", "V", "B", "N", "M", ",", ".", "/", "Shift"},
            {"Ctrl", "Win", "Alt", "Space", "Alt", "Fn", "Ctrl"}
    };

    private static final int[][] KEYBOARD_CODES = {
            {InputConstants.KEY_ESCAPE, InputConstants.KEY_1, InputConstants.KEY_2, InputConstants.KEY_3,
                    InputConstants.KEY_4, InputConstants.KEY_5, InputConstants.KEY_6, InputConstants.KEY_7,
                    InputConstants.KEY_8, InputConstants.KEY_9, InputConstants.KEY_0, InputConstants.KEY_MINUS,
                    InputConstants.KEY_EQUALS, InputConstants.KEY_BACKSPACE},
            {InputConstants.KEY_TAB, InputConstants.KEY_Q, InputConstants.KEY_W, InputConstants.KEY_E,
                    InputConstants.KEY_R, InputConstants.KEY_T, InputConstants.KEY_Y, InputConstants.KEY_U,
                    InputConstants.KEY_I, InputConstants.KEY_O, InputConstants.KEY_P,
                    InputConstants.KEY_LBRACKET, InputConstants.KEY_RBRACKET, InputConstants.KEY_BACKSLASH},
            {InputConstants.KEY_CAPSLOCK, InputConstants.KEY_A, InputConstants.KEY_S, InputConstants.KEY_D,
                    InputConstants.KEY_F, InputConstants.KEY_G, InputConstants.KEY_H, InputConstants.KEY_J,
                    InputConstants.KEY_K, InputConstants.KEY_L, InputConstants.KEY_SEMICOLON,
                    InputConstants.KEY_APOSTROPHE, InputConstants.KEY_RETURN},
            {InputConstants.KEY_LSHIFT, InputConstants.KEY_Z, InputConstants.KEY_X, InputConstants.KEY_C,
                    InputConstants.KEY_V, InputConstants.KEY_B, InputConstants.KEY_N, InputConstants.KEY_M,
                    InputConstants.KEY_COMMA, InputConstants.KEY_PERIOD, InputConstants.KEY_SLASH,
                    InputConstants.KEY_RSHIFT},
            {InputConstants.KEY_LCONTROL, org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SUPER, InputConstants.KEY_LALT,
                    InputConstants.KEY_SPACE, InputConstants.KEY_RALT, org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SUPER,
                    InputConstants.KEY_RCONTROL}
    };

    private static final float[][] KEYBOARD_WEIGHTS = {
            {1.3f, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1.7f},
            {1.6f, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1.6f},
            {1.9f, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1.9f},
            {2.4f, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2.4f},
            {1.5f, 1.1f, 1.1f, 6.0f, 1.1f, 1.1f, 1.5f}
    };

    /** Full keyboard layout with every pressed key lit up live. */
    private void renderKeyboard(HudDrawContext ctx, Minecraft mc, float tickDelta) {
        float s = scale.getFloat();
        int keyH = (int) (16 * s);
        int gap = Math.max(1, Math.round(2 * s));
        int pad = Math.max(2, (int) (5 * s));
        int radius = Math.max(0, Math.round(Math.min(corners.getFloat(), 5f) * s));
        float step = fadeDelay.getFloat() <= 0 ? 1f
                : Math.max(0.35f, Math.min(1f, 50f / fadeDelay.getFloat()));
        float dt = Math.max(tickDelta, 0.05f);
        float unit = Math.max(8f, 11f * s);

        float widest = 0f;
        for (int row = 0; row < KEYBOARD_WEIGHTS.length; row++) {
            float total = 0f;
            for (float weight : KEYBOARD_WEIGHTS[row]) {
                total += weight;
            }
            widest = Math.max(widest, total * unit + (KEYBOARD_WEIGHTS[row].length - 1) * gap);
        }
        int sheetW = Math.round(widest) + pad * 2;
        int sheetH = KEYBOARD_CODES.length * keyH
                + (KEYBOARD_CODES.length - 1) * gap + pad * 2;
        this.width = sheetW;
        this.height = sheetH;
        drawPanel(ctx, (int) x, (int) y, sheetW, sheetH,
                Math.min(Math.min(sheetW, sheetH) / 2, Math.max(2, radius)), 0x8E97C4, 0.94f, 0f, 70);

        long window = mc.getWindow().handle();
        for (int row = 0; row < KEYBOARD_CODES.length; row++) {
            float rowY = y + pad + row * (keyH + gap);
            float rowW = 0f;
            for (float weight : KEYBOARD_WEIGHTS[row]) {
                rowW += weight * unit;
            }
            rowW += (KEYBOARD_WEIGHTS[row].length - 1) * gap;
            float cx = x + pad + (widest - rowW) / 2f;
            for (int col = 0; col < KEYBOARD_CODES[row].length; col++) {
                int code = KEYBOARD_CODES[row][col];
                int kw = Math.round(KEYBOARD_WEIGHTS[row][col] * unit);
                boolean down = InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), code);
                float a = keyboardAnims.getOrDefault(code, 0f);
                a = Anim.approach(a, down ? 1f : 0f, step, dt);
                keyboardAnims.put(code, a);
                drawKey(ctx, cx, rowY, kw, keyH, KEYBOARD_LABELS[row][col], a, radius, s, false, null);
                cx += kw + gap;
            }
        }
    }

    private void drawKey(HudDrawContext ctx, float kx, float ky, int kw, int kh, String label,
                         float pressed, int radius, float s, boolean withCps, String cpsText) {
        int ix = Math.round(kx);
        int iy = Math.round(ky + pressed * 1.5f);
        // Caps glow neutral grey when held — the accent blue made every screen
        // read like a notification, grey keeps the widget quiet.
        int glow = pressBackground.getRgb();
        // The default press fill is a pale grey, so a light press text vanished
        // into it while a key was held. The label flips to ink on bright fills
        // and keeps the configured colour everywhere else.
        int labelColor = readableOn(glow, pressTextColor.getRgb());
        int r = Math.max(0, Math.min(radius, Math.min(kw, kh) / 2));

        // Rest: a soft translucent cap with a hairline rim. Pressed: the cap
        // fills solid grey, sinks a pixel and the rim lights up, so a key press
        // is unmistakable.
        int fill = Theme.mix(Theme.withAlpha(idleColor.getRgb(), 165), Theme.withAlpha(glow, 235), pressed);
        int rim = Theme.mix(Theme.withAlpha(0x9AA3B0, 40), Theme.withAlpha(0xE8ECF2, 235), pressed);

        if (pressed > 0.02f) {
            // Grey halo that breathes out while the key is held.
            Draw.shapeF(ctx.gfx, ix - 2, iy - 2, kw + 4, kh + 4, r + 2,
                    Theme.withAlpha(glow, Math.round(80 * pressed)));
        }
        Draw.shapeF(ctx.gfx, ix - 1, iy - 1, kw + 2, kh + 2, r + 1, rim);
        Draw.shapeF(ctx.gfx, ix, iy, kw, kh, r, fill);
        // Top-lit sheen along the upper edge.
        Draw.shapeF(ctx.gfx, ix + 1, iy + 1, kw - 2, Math.max(3, Math.round(kh * 0.35f)),
                Math.max(0, r - 1), Theme.withAlpha(0xFFFFFF, Math.round(14 + 16 * pressed)));

        if (label.isEmpty()) {
            return;
        }
        // Labels scale with the widget so large keystroke pads don't end up
        // with tiny letters; both lines are centred on the key itself.
        float labelScale = Math.max(0.6f, Math.min(2f, s * fontSize.getFloat()));
        if (withCps) {
            float blockH = ctx.textHeight() * labelScale + 1 + ctx.textHeight() * Math.max(1f, labelScale * 0.85f);
            float labelY = ky + (kh - blockH) / 2f;
            float labelW = ctx.textWidth(label) * labelScale;
            ctx.drawTextScaled(label, kx + (kw - labelW) / 2f, labelY,
                    Theme.mix(Theme.TEXT_SECONDARY, labelColor, pressed), labelScale, false);
            if (cpsText != null) {
                float cpsScale = Math.max(1f, labelScale * 0.85f);
                float cpsW = ctx.textWidth(cpsText) * cpsScale;
                ctx.drawTextScaled(cpsText, kx + (kw - cpsW) / 2f,
                        labelY + ctx.textHeight() * labelScale + 1,
                        Theme.mix(Theme.TEXT_FAINT, labelColor, pressed * 0.7f), cpsScale, false);
            }
        } else {
            float labelW = ctx.textWidth(label) * labelScale;
            float labelY = ky + (kh - ctx.textHeight() * labelScale) / 2f;
            ctx.drawTextScaled(label, kx + (kw - labelW) / 2f, labelY,
                    Theme.mix(Theme.TEXT_SECONDARY, labelColor, pressed), labelScale, false);
        }
    }

    /**
     * Label colour for a pressed key: the configured colour on dark fills, dark
     * ink when the fill is bright enough to swallow it.
     */
    private static int readableOn(int fill, int configured) {
        int r = (fill >> 16) & 0xFF;
        int g = (fill >> 8) & 0xFF;
        int b = fill & 0xFF;
        if ((0.299 * r + 0.587 * g + 0.114 * b) < 150.0) {
            return configured;
        }
        int configuredLuma = ((configured >> 16) & 0xFF) + ((configured >> 8) & 0xFF) + (configured & 0xFF);
        return configuredLuma < 330 ? configured : 0xFF14161C;
    }
}
