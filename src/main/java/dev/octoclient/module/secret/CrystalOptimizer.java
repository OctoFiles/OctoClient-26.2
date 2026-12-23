package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

public class CrystalOptimizer extends Module implements Module.Tickable {
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to attack.", "Players", List.of("Players", "Mobs", "All"));
   private final NumberSetting range = new NumberSetting("range", "Maximum distance to the crystal.", 4.5, 0.0, 6.0, 0.1);
   private final NumberSetting minDamage = new NumberSetting("min-damage", "Only breaks crystals above this predicted damage.", 4.0, 0.0, 40.0, 0.5);
   private final NumberSetting maxSelfDamage = new NumberSetting(
      "max-self-damage", "Never breaks a crystal that would hurt you more than this.", 8.0, 0.0, 20.0, 0.5
   );
   private final NumberSetting predictTicks = new NumberSetting("predict-ticks", "Predicts the target position this many ticks ahead.", 1.0, 0.0, 20.0, 1.0);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Rotates towards the crystal.", true);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never attacks friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);

   public CrystalOptimizer() {
      super("CrystalOptimizer", "Breaks useful crystals instantly, every tick.", 'C');
      this.addSetting(this.targets);
      this.addSetting(this.range);
      this.addSetting(this.minDamage);
      this.addSetting(this.maxSelfDamage);
      this.addSetting(this.predictTicks);
      this.addSetting(this.rotate);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null) {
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
               CrystalUtil.breakCrystal(client, crystal);
               if (this.rotate.isEnabled()) {
                  AuraUtil.lookAt(client.player, crystal);
               }
            }
         }
      }
   }
}
