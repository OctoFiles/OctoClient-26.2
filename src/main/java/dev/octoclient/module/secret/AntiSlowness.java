package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

public class AntiSlowness extends Module implements Module.WorldRenderable {
   private final BooleanSetting showSpeed = new BooleanSetting("show-speed", "Shows the current ground speed.", true);
   private final BooleanSetting showAmplifier = new BooleanSetting("show-amplifier", "Shows the slowness level.", true);

   public AntiSlowness() {
      super("AntiSlowness", "Analyses slowdown effects and their strength.", 'S');
      this.addSetting(this.showSpeed);
      this.addSetting(this.showAmplifier);
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null) {
         MobEffectInstance effect = client.player.getEffect(MobEffects.SLOWNESS);
         Vec3 velocity = client.player.getDeltaMovement();
         double speed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z) * 20.0;
         StringBuilder text = new StringBuilder(effect == null ? "slowness clear" : "slowness");
         if (effect != null) {
            text.append(' ').append(Viz.secs(effect.getDuration()));
            if (this.showAmplifier.isEnabled()) {
               text.append(" · ").append(effect.getAmplifier() + 1);
            }
         }

         if (this.showSpeed.isEnabled()) {
            text.append(" · ").append(Viz.fmt(speed)).append(" b/s");
         }

         Viz.label(client.player.position().add(0.0, 2.2, 0.0), text.toString(), effect == null ? -11141291 : -5614081);
      }
   }
}
