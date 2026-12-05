package dev.octoclient.module.hud;

import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import dev.octoclient.ui.Theme;
import dev.octoclient.util.FpsCounter;

/** Frames-per-second HUD with configurable format and bounds. */
public class FpsHud extends HudModule {
    private final TextSetting textFormat =
            new TextSetting("Text Format", "Use {fps} for the current frame rate", "{fps} FPS", 48);
    private final ColorSetting color = new ColorSetting("Color", "FPS text color", 0xFFE2E8F0);
    private final BooleanSetting dynamicPadding =
            new BooleanSetting("Dynamic Padding", "Size padding to the rendered text", true);
    private final NumberSetting fixedWidth = new NumberSetting("Width", "Fixed HUD width; zero uses text width", 0, 0, 400, 1);
    private final NumberSetting fixedHeight = new NumberSetting("Height", "Fixed HUD height; zero uses text height", 0, 0, 100, 1);

    /*
     * The frame rate only changes when the counter's window closes, so the text
     * is built once per value instead of once per frame: no replace(), no
     * substring(), no Integer.toString() in the render loop.
     */
    private int cachedFps = Integer.MIN_VALUE;
    private String cachedFormat;
    private String text = "";
    private String head = "";
    private String tail = "";
    private String fpsText = "";
    private int headWidth;
    private int fpsWidth;
    private boolean split;

    private void rebuild(int fps, String format) {
        cachedFps = fps;
        cachedFormat = format;
        fpsText = Integer.toString(fps);
        text = format.replace("{fps}", fpsText);
        int cut = format.indexOf("{fps}");
        split = cut >= 0;
        if (split) {
            head = format.substring(0, cut);
            tail = format.substring(cut + 5);
            headWidth = textWidthOf(head);
            fpsWidth = textWidthOf(fpsText);
        }
    }

    /** Width through the same font metrics the draw uses. */
    private static int textWidthOf(String value) {
        return Math.round(dev.octoclient.util.Draw.uiWidth(value, false) * HudDrawContext.TEXT_SCALE);
    }

    public FpsHud() {
        super("FPS", "Frames per second", 'F');
        x = 4;
        y = 4;
        addSetting(textFormat);
        addSetting(color);
        addSetting(dynamicPadding);
        addSetting(fixedWidth);
        addSetting(fixedHeight);
    }

    @Override
    public void render(HudDrawContext ctx, float tickDelta) {
        // The client's own counter, so Client Settings -> FPS Averaging is the
        // window the number uses; the vanilla value seeds it until the first
        // window closes.
        int fps = FpsCounter.get().getFps();
        if (fps <= 0) {
            fps = ctx.mc.getFps();
        }
        String format = textFormat.getValue();
        if (fps != cachedFps || !format.equals(cachedFormat)) {
            rebuild(fps, format);
        }
        int textWidth = ctx.textWidth(text);
        int textHeight = ctx.textHeight();
        int padding = dynamicPadding.isEnabled() ? 6 : 0;
        int panelWidth = fixedWidth.getInt() == 0 ? textWidth + padding * 2
                : Math.max(fixedWidth.getInt(), textWidth);
        int panelHeight = fixedHeight.getInt() == 0 ? textHeight + padding * 2
                : Math.max(fixedHeight.getInt(), textHeight);
        width = panelWidth;
        height = panelHeight;
        drawPanel(ctx, (int) x, (int) y, panelWidth, panelHeight, cornerRadiusPx(), 0x8E97C4, 0.94f, 0f, 70);
        float tx = x + (panelWidth - textWidth) / 2f;
        float ty = y + (panelHeight - textHeight) / 2f;
        if (!split) {
            ctx.drawText(text, tx, ty, color.getValue(), false);
            return;
        }
        // Menu styling: the number carries the configured colour, the words
        // around it stay one step dimmer.
        int dim = Theme.withAlpha(color.getValue(), 150);
        ctx.drawText(head, tx, ty, dim, false);
        float valueX = tx + headWidth;
        ctx.drawText(fpsText, valueX, ty, color.getValue(), false);
        ctx.drawText(tail, valueX + fpsWidth, ty, dim, false);
    }
}
