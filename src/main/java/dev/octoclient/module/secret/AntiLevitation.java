package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public class AntiLevitation extends Module implements Module.WorldRenderable {
   private final BooleanSetting showSpeed = new BooleanSetting("show-speed", "Shows the vertical speed.", true);
   private final BooleanSetting showAmplifier = new BooleanSetting("show-amplifier", "Shows the effect amplifier.", true);

   public AntiLevitation() {
      super("AntiLevitation", "Analyses the levitation effect.", 'L');
      this.addSetting(this.showSpeed);
      this.addSetting(this.showAmplifier);
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null) {
         MobEffectInstance effect = client.player.getEffect(MobEffects.LEVITATION);
         if (effect != null) {
            StringBuilder text = new StringBuilder("levitation " + Viz.secs(effect.getDuration()));
            if (this.showAmplifier.isEnabled()) {
               text.append(" · ").append(effect.getAmplifier() + 1);
            }

            if (this.showSpeed.isEnabled()) {
               text.append(" · ").append(Viz.fmt(client.player.getDeltaMovement().y)).append(" y/t");
            }

            Viz.label(client.player.position().add(0.0, 2.2, 0.0), text.toString(), -5210113);
         }
      }
   }
}
