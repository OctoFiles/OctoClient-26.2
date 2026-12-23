package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public class AntiBlind extends Module implements Module.WorldRenderable {
   private final BooleanSetting showAmplifier = new BooleanSetting("show-amplifier", "Shows the effect amplifier.", true);
   private final BooleanSetting announceEnd = new BooleanSetting("announce-end", "Marks when the effect ends.", false);
   private boolean hadEffect;

   public AntiBlind() {
      super("AntiBlind", "Analyses the blindness effect.", 'B');
      this.addSetting(this.showAmplifier);
      this.addSetting(this.announceEnd);
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null) {
         MobEffectInstance effect = client.player.getEffect(MobEffects.BLINDNESS);
         if (effect == null) {
            if (this.hadEffect && this.announceEnd.isEnabled()) {
               Viz.label(client.player.position().add(0.0, 2.2, 0.0), "blindness ended", -11141291);
            }

            this.hadEffect = false;
         } else {
            this.hadEffect = true;
            String text = "blind " + Viz.secs(effect.getDuration()) + (this.showAmplifier.isEnabled() ? " · " + (effect.getAmplifier() + 1) : "");
            Viz.label(client.player.position().add(0.0, 2.2, 0.0), text, -11184641);
         }
      }
   }
}
