package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

public class MaceDamage extends Module implements Module.WorldRenderable, Module.Tickable {
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to evaluate.", "Players", List.of("Players", "Mobs", "All"));
   private final NumberSetting range = new NumberSetting("range", "Maximum target distance.", 6.0, 0.0, 12.0, 0.5);
   private final NumberSetting density = new NumberSetting("density", "Density enchantment level used in the estimate.", 0.0, 0.0, 5.0, 1.0);
   private final NumberSetting breach = new NumberSetting("breach", "Breach enchantment level used in the estimate.", 0.0, 0.0, 4.0, 1.0);
   private final NumberSetting baseDamage = new NumberSetting("base-damage", "Base mace damage before the fall bonus.", 6.0, 1.0, 20.0, 0.5);
   private final BooleanSetting announce = new BooleanSetting("announce", "Shows the best estimate in the action bar.", false);
   private final NumberSetting announceDelay = new NumberSetting("announce-delay", "Ticks between action bar updates.", 20.0, 5.0, 100.0, 1.0);
   private int announceTimer;

   public MaceDamage() {
      super("MaceDamage", "Calculates mace damage from fall height and enchantments.", 'D');
      this.addSetting(this.targets);
      this.addSetting(this.range);
      this.addSetting(this.density);
      this.addSetting(this.breach);
      this.addSetting(this.baseDamage);
      this.addSetting(this.announce);
      this.addSetting(this.announceDelay);
      this.requiresItem("mace");
   }

   static double estimate(double base, double fallDistance, int densityLevel, int breachLevel) {
      double fall = Math.max(0.0, Math.min(60.0, fallDistance));
      double damage = base + fall * 4.0 + fall * 0.5 * (double)densityLevel;
      damage *= 1.0 - Math.min(0.6, (double)breachLevel * 0.15);
      return Math.max(0.0, damage);
   }

   @Override
   public void onTick(Minecraft client) {
      if (this.announce.isEnabled() && client.player != null && this.announceTimer-- <= 0) {
         this.announceTimer = Math.max(1, this.announceDelay.getInt());
         LivingEntity target = AuraUtil.target(client, this.range.getValue(), this.targets.getValue(), true, true);
         if (target != null) {
            double damage = estimate(this.baseDamage.getValue(), client.player.fallDistance, this.density.getInt(), this.breach.getInt());
            client.player.sendOverlayMessage(Component.literal("Mace damage: " + Viz.fmt(damage)));
         }
      } else {
         if (this.announceTimer < 0) {
            this.announceTimer = 0;
         }
      }
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (client.player != null && client.level != null) {
         LivingEntity target = MaceTarget.lockedTarget(client);
         if (target == null) {
            target = AuraUtil.target(client, this.range.getValue(), this.targets.getValue(), true, true);
         }

         if (target != null) {
            double now = estimate(this.baseDamage.getValue(), client.player.fallDistance, this.density.getInt(), this.breach.getInt());
            double full = estimate(this.baseDamage.getValue(), 10.0, this.density.getInt(), this.breach.getInt());
            int color = now >= full * 0.5 ? -11141291 : -21965;
            Viz.label(target, Viz.fmt(now) + " dmg (" + Viz.fmt(client.player.fallDistance) + " fall)", color);
         }
      }
   }
}
