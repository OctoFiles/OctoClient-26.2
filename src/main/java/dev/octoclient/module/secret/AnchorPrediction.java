package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

public class AnchorPrediction extends Module implements Module.Tickable {
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to attack.", "Players", List.of("Players", "Mobs", "All"));
   private final NumberSetting range = new NumberSetting("range", "Maximum distance to the anchor.", 4.0, 0.0, 6.0, 0.1);
   private final NumberSetting predictTicks = new NumberSetting("predict-ticks", "How far ahead the target position is predicted.", 4.0, 0.0, 20.0, 1.0);
   private final NumberSetting minDamage = new NumberSetting("min-damage", "Only detonates above this predicted damage.", 6.0, 0.0, 40.0, 0.5);
   private final NumberSetting maxSelfDamage = new NumberSetting(
      "max-self-damage", "Never detonates an anchor that would hurt you more than this.", 6.0, 0.0, 20.0, 0.5
   );
   private final BooleanSetting announce = new BooleanSetting("announce", "Shows the predicted damage in the action bar.", false);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Rotates towards the anchor.", true);
   private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch", "Switches to a detonation item automatically.", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot afterwards.", true);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between detonations.", 2.0, 0.0, 20.0, 1.0);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never attacks friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;

   public AnchorPrediction() {
      super("AnchorPrediction", "Detonates anchors at the target's predicted position.", 'A');
      this.addSetting(this.targets);
      this.addSetting(this.range);
      this.addSetting(this.predictTicks);
      this.addSetting(this.minDamage);
      this.addSetting(this.maxSelfDamage);
      this.addSetting(this.announce);
      this.addSetting(this.rotate);
      this.addSetting(this.autoSwitch);
      this.addSetting(this.swapBack);
      this.addSetting(this.delay);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
   }

   @Override
   protected void onDisable() {
      this.swap.release(Minecraft.getInstance(), this.swapBack.isEnabled());
      this.timer = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null) {
         this.swap.respectManualChoice(client);
         if (this.timer > 0) {
            this.timer--;
         } else {
            LivingEntity target = AnchorTarget.lockedTarget(client);
            if (target == null) {
               target = AuraUtil.target(client, this.range.getValue(), this.targets.getValue(), this.ignoreFriends.isEnabled(), this.ignoreCreative.isEnabled());
            }

            if (target != null) {
               BlockPos anchor = AnchorUtil.bestCharged(
                  client, target, this.range.getValue(), this.minDamage.getValue(), this.maxSelfDamage.getValue(), this.predictTicks.getInt()
               );
               if (anchor != null) {
                  double damage = AnchorUtil.damageTo(target, anchor, this.predictTicks.getInt());
                  if (AnchorUtil.detonate(client, this.swap, anchor)) {
                     if (this.rotate.isEnabled()) {
                        AuraUtil.lookAt(client.player, anchor);
                     }

                     if (this.announce.isEnabled()) {
                        client.player.sendOverlayMessage(Component.literal("Predicted anchor damage: " + String.format("%.1f", damage)));
                     }

                     this.timer = Math.max(1, this.delay.getInt());
                  }
               }
            }
         }
      }
   }
}
