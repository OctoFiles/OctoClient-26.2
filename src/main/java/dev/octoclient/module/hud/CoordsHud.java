package dev.octoclient.module.hud;

import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.utility.StreamerMode;
import dev.octoclient.ui.Theme;
import dev.octoclient.util.Anim;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;

/**
 * Coordinates, biome and sprint state without opening F3.
 *
 * <p>Nothing here is rebuilt per frame: the XYZ line only changes when a block
 * coordinate changes, the biome name at most every 100 ms, and the streamer
 * module is looked up through the cached type lookup instead of streaming the
 * whole catalog every frame.</p>
 */
public class CoordsHud extends HudModule {
    private static final String SPRINT_LABEL = "Sprint: ";
    private static final long BIOME_INTERVAL_NANOS = 100_000_000L;

    private final BooleanSetting showBiome = new BooleanSetting("Biome", "Show the current biome", true);
    private final BooleanSetting showSprint = new BooleanSetting("Sprint", "Show sprint status", true);

    private float appearAnim;
    private StreamerMode streamer;

    /** Cached state of the XYZ line. */
    private String xyz = "XYZ: ";
    private int cachedX = Integer.MIN_VALUE;
    private int cachedY = Integer.MIN_VALUE;
    private int cachedZ = Integer.MIN_VALUE;
    private boolean cachedHidden;
    private boolean xyzValid;

    /** Cached biome label and when it was last resolved. */
    private String biome;
    private long biomeSampleNanos;

    public CoordsHud() {
        super("Coordinates", "XYZ, biome and sprint state", 'X');
        addSetting(showBiome);
        addSetting(showSprint);
        this.x = 4;
        this.y = 96;
    }

    @Override
    public void render(HudDrawContext ctx, float tickDelta) {
        Minecraft mc = ctx.mc;
        if (mc.player == null) {
            return;
        }
        appearAnim = Anim.approach(appearAnim, 1, 0.4f, tickDelta);

        if (streamer == null) {
            streamer = ModuleManager.get().cached(StreamerMode.class);
        }
        boolean hideXyz = streamer != null && streamer.hidesCoords();
        int bx = (int) Math.floor(mc.player.getX());
        int by = (int) Math.floor(mc.player.getY());
        int bz = (int) Math.floor(mc.player.getZ());
        if (!xyzValid || hideXyz != cachedHidden
                || (!hideXyz && (bx != cachedX || by != cachedY || bz != cachedZ))) {
            xyz = hideXyz ? "XYZ: Hidden" : "XYZ: " + bx + " / " + by + " / " + bz;
            cachedX = bx;
            cachedY = by;
            cachedZ = bz;
            cachedHidden = hideXyz;
            xyzValid = true;
        }

        String biomeLine = null;
        if (showBiome.isEnabled()) {
            long now = System.nanoTime();
            if (biome == null || now - biomeSampleNanos >= BIOME_INTERVAL_NANOS) {
                biome = "Biome: " + biomeName(mc);
                biomeSampleNanos = now;
            }
            biomeLine = biome;
        }
        String sprint = showSprint.isEnabled() ? SPRINT_LABEL : null;

        int pad = 8;
        int lineH = ctx.textHeight() + 1;
        int lines = 1 + (biomeLine == null ? 0 : 1) + (sprint == null ? 0 : 1);
        int w = ctx.textWidth(xyz);
        if (biomeLine != null) {
            w = Math.max(w, ctx.textWidth(biomeLine));
        }
        if (sprint != null) {
            w = Math.max(w, ctx.textWidth(SPRINT_LABEL + "[Toggled]"));
        }
        w += pad * 2;
        int h = pad * 2 + lines * lineH - 1;
        this.width = w;
        this.height = h;

        int alpha = (int) (Anim.clamp01(appearAnim) * 255);
        drawPanel(ctx, (int) x, (int) y, w, h, cornerRadiusPx(), 0x8E97C4, 0.94f, 0f, 70);

        float cy = y + pad;
        ctx.drawText(xyz, x + pad, cy, Theme.withAlpha(Theme.TEXT_SECONDARY, alpha), false);
        cy += lineH;
        if (biomeLine != null) {
            ctx.drawText(biomeLine, x + pad, cy, Theme.withAlpha(Theme.TEXT_MUTED, alpha), false);
            cy += lineH;
        }
        if (sprint != null) {
            ctx.drawText(sprint, x + pad, cy, Theme.withAlpha(Theme.TEXT_MUTED, alpha), false);
            boolean sprinting = mc.player.isSprinting();
            int tagX = (int) (x + pad + ctx.textWidth(sprint));
            ctx.drawText("[Toggled]", tagX, cy,
                    Theme.withAlpha(sprinting ? Theme.EMERALD : Theme.TEXT_FAINT, alpha), false);
        }
    }

    /** Resolved at most ten times per second, not once per frame. */
    private static String biomeName(Minecraft mc) {
        try {
            Identifier id = mc.level.registryAccess()
                    .lookupOrThrow(Registries.BIOME)
                    .getKey(mc.level.getBiome(mc.player.blockPosition()).value());
            if (id != null) {
                String path = id.getPath();
                return Character.toUpperCase(path.charAt(0)) + path.substring(1).replace('_', ' ');
            }
        } catch (Exception ignored) {
        }
        return "Unknown";
    }
}
