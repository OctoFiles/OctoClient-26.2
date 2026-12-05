package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Lists every active potion effect with its remaining duration. */
public class AntiPotion extends Module implements Module.WorldRenderable {
    private final NumberSetting maxEffects = new NumberSetting("max-effects",
            "How many effects to list.", 5, 1, 12, 1);
    private final BooleanSetting sortByTime = new BooleanSetting("sort-by-time",
            "Lists the effect that ends first at the top.", true);
    private final BooleanSetting showAmplifier = new BooleanSetting("show-amplifier",
            "Shows effect levels.", true);

    public AntiPotion() {
        super("AntiPotion", "Shows all active potion effects and durations.", 'P');
        addSetting(maxEffects);
        addSetting(sortByTime);
        addSetting(showAmplifier);
    }

    @Override
    public void onRenderWorld(Minecraft client) {
        if (client.player == null) {
            return;
        }
        List<MobEffectInstance> effects = new ArrayList<>(client.player.getActiveEffects());
        if (effects.isEmpty()) {
            return;
        }
        if (sortByTime.isEnabled()) {
            effects.sort(Comparator.comparingInt(MobEffectInstance::getDuration));
        }
        int shown = Math.min(effects.size(), maxEffects.getInt());
        for (int i = 0; i < shown; i++) {
            MobEffectInstance effect = effects.get(i);
            String name = BuiltInRegistries.MOB_EFFECT
                    .getKey(effect.getEffect().value()).getPath().replace('_', ' ');
            String level = effect.getAmplifier() > 0 || showAmplifier.isEnabled()
                    ? " " + (effect.getAmplifier() + 1) : "";
            String text = name + level + " · " + Viz.secs(effect.getDuration());
            Viz.label(client.player.position().add(0, 2.2 + i * 0.24, 0), text, 0xFF7FE8FF);
        }
    }
}
