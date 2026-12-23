package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

public class AnchorPlace extends Module implements Module.Tickable {
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to place anchors next to.", "Players", List.of("Players", "Mobs", "All"));
   private final NumberSetting range = new NumberSetting("range", "Maximum placement distance.", 4.0, 0.0, 6.0, 0.1);
   private final NumberSetting minDamage = new NumberSetting(
      "min-damage", "Only places anchors that would deal at least this much damage.", 4.0, 0.0, 40.0, 0.5
   );
   private final NumberSetting maxSelfDamage = new NumberSetting(
      "max-self-damage", "Never places an anchor that would hurt you more than this.", 8.0, 0.0, 20.0, 0.5
   );
   private final NumberSetting predictTicks = new NumberSetting("predict-ticks", "Predicts the target position this many ticks ahead.", 2.0, 0.0, 20.0, 1.0);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Rotates towards the placement spot.", true);
   private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch", "Switches to respawn anchors automatically.", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot afterwards.", true);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between placements.", 2.0, 0.0, 20.0, 1.0);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never places anchors next to friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;

   public AnchorPlace() {
      super("AnchorPlace", "Places respawn anchors next to your target.", 'A');
      this.addSetting(this.targets);
      this.addSetting(this.range);
      this.addSetting(this.minDamage);
      this.addSetting(this.maxSelfDamage);
      this.addSetting(this.predictTicks);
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
               if (this.rotate.isEnabled()) {
                  AuraUtil.lookAt(client.player, target);
               }

               AnchorUtil.Spot spot = AnchorUtil.findSpot(
                  client, target, this.range.getValue(), this.minDamage.getValue(), this.maxSelfDamage.getValue(), this.predictTicks.getInt()
               );
               if (AnchorUtil.place(client, this.swap, spot)) {
                  this.timer = Math.max(1, this.delay.getInt());
               }
            }
         }
      }
   }
}
