package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

public class SmashAssist extends Module implements Module.WorldRenderable, Module.Tickable {
   private final NumberSetting range = new NumberSetting("range", "Maximum target distance.", 4.5, 0.0, 8.0, 0.1);
   private final NumberSetting minFall = new NumberSetting("min-fall", "Fall distance required for a smash.", 1.5, 0.0, 10.0, 0.1);
   private final BooleanSetting announce = new BooleanSetting("announce", "Shows when a smash becomes possible.", true);
   private final BooleanSetting requireBelow = new BooleanSetting("require-below", "Only report targets below your feet.", true);
   private boolean wasReady;

   public SmashAssist() {
      super("SmashAssist", "Shows when a mace smash is actually possible.", 'S');
      this.addSetting(this.range);
      this.addSetting(this.minFall);
      this.addSetting(this.announce);
      this.addSetting(this.requireBelow);
      this.requiresItem("mace");
   }

   private LivingEntity target(Minecraft client) {
      LivingEntity target = MaceTarget.lockedTarget(client);
      return target != null ? target : AuraUtil.target(client, this.range.getValue(), "Players", true, true);
   }

   private boolean ready(Minecraft client, LivingEntity target) {
      return client.player.fallDistance < this.minFall.getValue() ? false : !this.requireBelow.isEnabled() || target.getY() < client.player.getY() + 0.2;
   }

   @Override
   public void onTick(Minecraft client) {
      if (this.announce.isEnabled() && client.player != null && client.level != null) {
         LivingEntity target = this.target(client);
         boolean ready = target != null && this.ready(client, target);
         if (ready && !this.wasReady) {
            client.player.sendOverlayMessage(Component.literal("Mace smash ready"));
         }

         this.wasReady = ready;
      }
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null) {
         LivingEntity target = this.target(client);
         if (target != null) {
            boolean ready = this.ready(client, target);
            int color = ready ? -11141291 : -21965;
            Viz.box(target.getBoundingBox().inflate(0.12), color, ready ? 2.0F : 1.0F, 0);
            Viz.label(target, ready ? "SMASH READY" : "fall " + Viz.fmt(client.player.fallDistance) + " / " + Viz.fmt(this.minFall.getValue()), color);
         }
      }
   }
}
