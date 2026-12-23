package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;

public class AntiPotion extends Module implements Module.WorldRenderable {
   private final NumberSetting maxEffects = new NumberSetting("max-effects", "How many effects to list.", 5.0, 1.0, 12.0, 1.0);
   private final BooleanSetting sortByTime = new BooleanSetting("sort-by-time", "Lists the effect that ends first at the top.", true);
   private final BooleanSetting showAmplifier = new BooleanSetting("show-amplifier", "Shows effect levels.", true);

   public AntiPotion() {
      super("AntiPotion", "Shows all active potion effects and durations.", 'P');
      this.addSetting(this.maxEffects);
      this.addSetting(this.sortByTime);
      this.addSetting(this.showAmplifier);
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null) {
         List<MobEffectInstance> effects = new ArrayList<>(client.player.getActiveEffects());
         if (!effects.isEmpty()) {
            if (this.sortByTime.isEnabled()) {
               effects.sort(Comparator.comparingInt(MobEffectInstance::getDuration));
            }

            int shown = Math.min(effects.size(), this.maxEffects.getInt());

            for (int i = 0; i < shown; i++) {
               MobEffectInstance effect = effects.get(i);
               String name = BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect().value()).getPath().replace('_', ' ');
               String level = effect.getAmplifier() <= 0 && !this.showAmplifier.isEnabled() ? "" : " " + (effect.getAmplifier() + 1);
               String text = name + level + " · " + Viz.secs(effect.getDuration());
               Viz.label(client.player.position().add(0.0, 2.2 + (double)i * 0.24, 0.0), text, -8394497);
            }
         }
      }
   }
}
