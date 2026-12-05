package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * FPS-Boost: two presets that describe how aggressive the recommendation is,
 * plus one explicit "Recommend &amp; Apply" action.
 *
 * <p>Nothing here changes a setting by itself. The action first prints exactly
 * which options it would change (preview), and only a second activation within
 * the confirmation window applies them - never silently, never on join. Every
 * value it touches is a normal vanilla option or an existing client module
 * setting, so it applies without a restart.</p>
 */
public class FpsBoost extends Module {
    public static final String BALANCED = "Balanced";
    public static final String MAX_FPS = "MAX FPS";

    private static final long CONFIRM_NANOS = 20_000_000_000L;

    private final ModeSetting preset = new ModeSetting("Preset",
            "How aggressive the recommendation is", MAX_FPS, List.of(BALANCED, MAX_FPS));
    private final BooleanSetting clientEffects = new BooleanSetting("Client Effects",
            "Also switch the client's own render levers (clouds, weather, particle cap)", true);
    private final NumberSetting particleCap = new NumberSetting("Particle Cap",
            "Non-important particles allowed per tick when client effects apply", 40, 0, 200, 10);
    private final ActionSetting apply = new ActionSetting("Recommend & Apply",
            "Preview the recommended settings, then apply them on the second press",
            "Preview / Apply", this::recommendAndApply);

    /** When the preview was shown; the second press inside this window applies. */
    private long confirmUntil;

    public FpsBoost() {
        super("FPS Boost", "Preset-based rendering recommendations, applied on request", 'P');
        addSetting(preset);
        addSetting(clientEffects);
        addSetting(particleCap);
        addSetting(apply);
    }

    private boolean aggressive() {
        return MAX_FPS.equals(preset.getValue());
    }

    /**
     * First press: print the plan. Second press inside the window: apply it.
     * The confirmation makes the change explicit without adding a new screen.
     */
    private void recommendAndApply() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.options == null) {
            return;
        }
        long now = System.nanoTime();
        if (now > confirmUntil) {
            confirmUntil = now + CONFIRM_NANOS;
            for (String line : plan(client.options)) {
                client.player.sendSystemMessage(Component.literal("[FPS Boost] " + line));
            }
            client.player.sendSystemMessage(Component.literal(
                    "[FPS Boost] press \"Preview / Apply\" again within 20 s to apply these values"));
            return;
        }
        confirmUntil = 0L;
        apply(client.options);
        client.player.sendSystemMessage(Component.literal("[FPS Boost] applied ("
                + preset.getValue() + "), no restart needed"));
    }

    private int targetRenderDistance(Options options) {
        return Math.min(options.renderDistance().get(), aggressive() ? 12 : 16);
    }

    private int targetSimulationDistance(Options options) {
        return Math.min(options.simulationDistance().get(), aggressive() ? 8 : 10);
    }

    private double targetEntityDistance() {
        return aggressive() ? 0.75 : 1.0;
    }

    private int targetBiomeBlend() {
        return aggressive() ? 0 : 2;
    }

    private ParticleStatus targetParticles() {
        return aggressive() ? ParticleStatus.MINIMAL : ParticleStatus.DECREASED;
    }

    /** What the plan would change, as readable lines (also the preview). */
    private List<String> plan(Options options) {
        List<String> lines = new ArrayList<>(10);
        lines.add(String.format(Locale.ROOT, "Render Distance %d -> %d",
                options.renderDistance().get(), targetRenderDistance(options)));
        lines.add(String.format(Locale.ROOT, "Simulation Distance %d -> %d",
                options.simulationDistance().get(), targetSimulationDistance(options)));
        lines.add("Graphics " + options.graphicsPreset().get() + " -> FAST");
        lines.add("Particles " + options.particles().get() + " -> " + targetParticles());
        lines.add("Entity Shadows " + options.entityShadows().get() + " -> false");
        lines.add(String.format(Locale.ROOT, "Entity Distance %.2f -> %.2f",
                options.entityDistanceScaling().get(), targetEntityDistance()));
        lines.add("Biome Blend " + options.biomeBlendRadius().get() + " -> " + targetBiomeBlend());
        lines.add("VSync " + options.enableVsync().get() + " -> false");
        lines.add("FPS Limit " + options.framerateLimit().get() + " -> 260");
        if (clientEffects.isEnabled()) {
            lines.add("Client effects -> clouds "
                    + (aggressive() ? "off" : "unchanged")
                    + ", weather " + (aggressive() ? "off" : "unchanged")
                    + ", particle cap " + particleCap.getInt());
        }
        return lines;
    }

    private void apply(Options options) {
        clampSet(options.renderDistance(), targetRenderDistance(options), 2, 32);
        clampSet(options.simulationDistance(), targetSimulationDistance(options), 2, 32);
        options.applyGraphicsPreset(GraphicsPreset.FAST);
        options.particles().set(targetParticles());
        options.entityShadows().set(false);
        options.entityDistanceScaling().set(targetEntityDistance());
        clampSet(options.biomeBlendRadius(), targetBiomeBlend(), 0, 14);
        options.enableVsync().set(false);
        clampSet(options.framerateLimit(), 260, 10, 260);
        options.save();

        if (!clientEffects.isEnabled()) {
            return;
        }
        BadOptimization optimization = ModuleManager.get().cached(BadOptimization.class);
        if (optimization != null) {
            optimization.applyPreset(aggressive(), aggressive(), aggressive(), particleCap.getInt());
        }
    }

    private static void clampSet(OptionInstance<Integer> option, int value, int min, int max) {
        option.set(Mth.clamp(value, min, max));
    }
}
