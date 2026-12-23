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

public class CrystalPrediction extends Module implements Module.Tickable {
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to attack.", "Players", List.of("Players", "Mobs", "All"));
   private final NumberSetting range = new NumberSetting("range", "Maximum distance to the crystal.", 4.5, 0.0, 6.0, 0.1);
   private final NumberSetting predictTicks = new NumberSetting("predict-ticks", "How far ahead the target position is predicted.", 4.0, 0.0, 20.0, 1.0);
   private final NumberSetting minDamage = new NumberSetting("min-damage", "Only breaks crystals above this predicted damage.", 6.0, 0.0, 40.0, 0.5);
   private final NumberSetting maxSelfDamage = new NumberSetting(
      "max-self-damage", "Never breaks a crystal that would hurt you more than this.", 8.0, 0.0, 20.0, 0.5
   );
   private final BooleanSetting announce = new BooleanSetting("announce", "Shows the predicted damage in the action bar.", false);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Rotates towards the crystal.", true);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between detonations.", 1.0, 0.0, 20.0, 1.0);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never attacks friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private int timer;

   public CrystalPrediction() {
      super("CrystalPrediction", "Detonates crystals at the target's predicted position.", 'C');
      this.addSetting(this.targets);
      this.addSetting(this.range);
      this.addSetting(this.predictTicks);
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
               EndCrystal crystal = CrystalUtil.bestCrystal(
                  client, target, reach, this.minDamage.getValue(), this.maxSelfDamage.getValue(), this.predictTicks.getInt()
               );
               if (crystal != null) {
                  double damage = CrystalUtil.damageTo(target, crystal.position(), this.predictTicks.getInt());
                  if (CrystalUtil.breakCrystal(client, crystal)) {
                     if (this.rotate.isEnabled()) {
                        AuraUtil.lookAt(client.player, crystal);
                     }

                     if (this.announce.isEnabled()) {
                        client.player.sendOverlayMessage(Component.literal("Predicted crystal damage: " + String.format("%.1f", damage)));
                     }

                     this.timer = Math.max(1, this.delay.getInt());
                  }
               }
            }
         }
      }
   }
}
