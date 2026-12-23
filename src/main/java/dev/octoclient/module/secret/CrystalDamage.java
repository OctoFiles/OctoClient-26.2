package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

public class CrystalDamage extends Module implements Module.Tickable {
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to attack.", "Players", List.of("Players", "Mobs", "All"));
   private final NumberSetting range = new NumberSetting("range", "Maximum distance to the crystal.", 4.5, 0.0, 6.0, 0.1);
   private final NumberSetting minDamage = new NumberSetting("min-damage", "Minimum predicted damage for a detonation.", 10.0, 0.0, 40.0, 0.5);
   private final NumberSetting maxSelfDamage = new NumberSetting(
      "max-self-damage", "Never detonates a crystal that would hurt you more than this.", 8.0, 0.0, 20.0, 0.5
   );
   private final BooleanSetting announce = new BooleanSetting("announce", "Shows the predicted damage in the action bar.", true);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Rotates towards the crystal.", true);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between detonations.", 1.0, 0.0, 20.0, 1.0);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never attacks friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private int timer;

   public CrystalDamage() {
      super("CrystalDamage", "Only detonates crystals above a damage threshold.", 'C');
      this.addSetting(this.targets);
      this.addSetting(this.range);
      this.addSetting(this.minDamage);
      this.addSetting(this.maxSelfDamage);
      this.addSetting(this.announce);
      this.addSetting(this.rotate);
      this.addSetting(this.delay);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
   }

   @Override
   protected void onDisable() {
      this.timer = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null) {
         if (this.timer > 0) {
            this.timer--;
         } else {
            double reach = CrystalRange.breakRange(this.range.getValue());
            LivingEntity target = CrystalTarget.lockedTarget(client);
            if (target == null) {
               target = AuraUtil.target(client, reach, this.targets.getValue(), this.ignoreFriends.isEnabled(), this.ignoreCreative.isEnabled());
            }

            if (target != null) {
               EndCrystal crystal = CrystalUtil.bestCrystal(client, target, reach, this.minDamage.getValue(), this.maxSelfDamage.getValue(), 0);
               if (crystal != null) {
                  double damage = CrystalUtil.damageTo(target, crystal.position(), 0);
                  if (CrystalUtil.breakCrystal(client, crystal)) {
                     if (this.rotate.isEnabled()) {
                        AuraUtil.lookAt(client.player, crystal);
                     }

                     if (this.announce.isEnabled()) {
                        client.player.sendOverlayMessage(Component.literal("Crystal damage: " + String.format("%.1f", damage)));
                     }

                     this.timer = Math.max(1, this.delay.getInt());
                  }
               }
            }
         }
      }
   }
}
