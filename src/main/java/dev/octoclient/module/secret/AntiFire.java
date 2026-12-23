package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public class AntiFire extends Module implements Module.Tickable, Module.WorldRenderable {
   private final BooleanSetting warn = new BooleanSetting("warn", "Shows an action bar warning when you start burning.", true);
   private final NumberSetting warnDelay = new NumberSetting("warn-delay", "Ticks between warnings.", 40.0, 10.0, 200.0, 10.0);
   private boolean burning;
   private int timer;

   public AntiFire() {
      super("AntiFire", "Shows fire state and simulates fire protection.", 'F');
      this.addSetting(this.warn);
      this.addSetting(this.warnDelay);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null) {
         if (this.timer > 0) {
            this.timer--;
         }

         boolean now = client.player.isOnFire();
         if (now && !this.burning && this.warn.isEnabled() && this.timer == 0) {
            client.player.sendOverlayMessage(Component.literal("You are burning"));
            this.timer = Math.max(1, this.warnDelay.getInt());
         }

         this.burning = now;
      }
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null) {
         MobEffectInstance resistance = client.player.getEffect(MobEffects.FIRE_RESISTANCE);
         String text;
         int color;
         if (client.player.isOnFire()) {
            text = resistance != null ? "fire · protected " + Viz.secs(resistance.getDuration()) : "fire · no protection";
            color = resistance != null ? -21965 : -48060;
         } else {
            text = resistance != null ? "fire · resistance " + Viz.secs(resistance.getDuration()) : "fire · clear";
            color = -11141291;
         }

         Viz.label(client.player.position().add(0.0, 2.2, 0.0), text, color);
      }
   }
}
