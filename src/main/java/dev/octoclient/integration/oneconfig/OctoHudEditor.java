package dev.octoclient.integration.oneconfig;

import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.hud.HudModule;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.BufferUtils;
import com.mojang.blaze3d.platform.InputConstants;

import java.nio.DoubleBuffer;

/**
 * Turns the mouse wheel into a size control inside OneConfig's HUD editor.
 *
 * <p>OneConfig's editor only moves elements: its corner handles are for width and
 * height of real widgets, and a compat wrapper has no widget at all. OctoClient's
 * HUDs are drawn by the client, so the wheel over one of them is the natural way
 * to scale it. The value written is the module's own {@code HUD Scale} setting, so
 * the result persists exactly like a slider drag in the dashboard.</p>
 */
public final class OctoHudEditor {
    /** OneConfig's design studio; the class is internal, so match it by name. */
    private static final String EDITOR_SCREEN =
            "org.polyfrost.oneconfig.internal.ui.compose.impls.HudEditorUIScreen";
    /** Scroll steps are collected and written once the wheel rests. */
    private static final int SAVE_DELAY_TICKS = 20;
    private static final double FACTOR = 1.08;

    private static final DoubleBuffer CURSOR_X = BufferUtils.createDoubleBuffer(1);
    private static final DoubleBuffer CURSOR_Y = BufferUtils.createDoubleBuffer(1);

    private static int saveTicks = -1;
    private static Class<?> editorType;

    private OctoHudEditor() {
    }

    /** Whether OneConfig's HUD editor is the open screen. */
    public static boolean isEditing() {
        Minecraft minecraft = Minecraft.getInstance();
        Screen screen = minecraft == null || minecraft.gui == null ? null : minecraft.gui.screen();
        if (screen == null) {
            return false;
        }
        try {
            if (editorType == null) {
                editorType = Class.forName(EDITOR_SCREEN);
            }
            return editorType.isInstance(screen);
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Scales the HUD element under the cursor.
     *
     * @return whether the scroll was used and should not reach the game
     */
    public static boolean onScroll(double vertical) {
        if (vertical == 0d || !isEditing()) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.getWindow() == null) {
            return false;
        }
        long window = minecraft.getWindow().handle();
        CURSOR_X.clear();
        CURSOR_Y.clear();
        double scale = Math.max(1d, minecraft.getWindow().getGuiScale());
        double x = minecraft.mouseHandler.xpos() / scale;
        double y = minecraft.mouseHandler.ypos() / scale;

        for (HudModule module : ModuleManager.get().getHudModules()) {
            float width = module.width;
            float height = module.height;
            if (width <= 0f || height <= 0f) {
                continue;
            }
            if (x < module.x || x > module.x + width || y < module.y || y > module.y + height) {
                continue;
            }
            NumberSetting size = module.sizeSetting();
            double next = size.getSnapped() * (vertical > 0d ? FACTOR : 1d / FACTOR);
            next = Math.max(size.getMin(), Math.min(size.getMax(), next));
            if (Math.abs(next - size.getSnapped()) < 1.0e-4) {
                return true;
            }
            size.setRaw(next);
            saveTicks = SAVE_DELAY_TICKS;
            return true;
        }
        return false;
    }

    /** Writes the scale once the wheel has rested, so a spin saves only once. */
    public static void tick() {
        if (saveTicks < 0) {
            return;
        }
        if (--saveTicks <= 0) {
            saveTicks = -1;
            try {
                ConfigManager.save();
            } catch (Throwable t) {
                System.err.println("[OctoClient] could not save the HUD scale: " + t);
            }
        }
    }
}
