package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public class AutoMace extends Module implements Module.Tickable {
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to attack.", "Players", List.of("Players", "Mobs", "All"));
   private final ModeSetting mode = new ModeSetting("mode", "Stay on the ground or jump before the attack.", "Ground", List.of("Ground", "Jump"));
   private final NumberSetting range = new NumberSetting("range", "Maximum attack distance.", 4.5, 0.0, 6.0, 0.1);
   private final NumberSetting minFall = new NumberSetting("min-fall", "Minimum fall distance for a mace hit.", 1.5, 0.0, 10.0, 0.1);
   private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch", "Switches to the mace automatically.", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot afterwards.", true);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Looks at the target before hitting.", true);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never attacks friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between attacks.", 8.0, 0.0, 20.0, 1.0);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;

   public AutoMace() {
      super("AutoMace", "Recognises when the mace is the right weapon.", 'A');
      this.addSetting(this.targets);
      this.addSetting(this.mode);
      this.addSetting(this.range);
      this.addSetting(this.minFall);
      this.addSetting(this.autoSwitch);
      this.addSetting(this.swapBack);
      this.addSetting(this.rotate);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
      this.addSetting(this.delay);
      this.requiresItem("mace");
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
         LivingEntity target = MaceTarget.lockedTarget(client);
         if (target == null) {
            target = AuraUtil.target(client, this.range.getValue(), this.targets.getValue(), this.ignoreFriends.isEnabled(), this.ignoreCreative.isEnabled());
         }

         if (target != null) {
            if (this.mode.getValue().equals("Jump") && client.player.onGround() && this.timer <= 0) {
               client.player.jumpFromGround();
            }

            if (this.timer > 0) {
               this.timer--;
            } else {
               if (this.autoSwitch.isEnabled()) {
                  this.swap.ensure(client, stack -> AuraUtil.pathOf(stack).equals("mace"));
               }

               ItemStack held = client.player.getMainHandItem();
               if (AuraUtil.pathOf(held).equals("mace") && !(client.player.fallDistance < this.minFall.getValue())) {
                  if (this.rotate.isEnabled()) {
                     AuraUtil.lookAt(client.player, target);
                  }

                  client.gameMode.attack(client.player, target);
                  client.player.swing(InteractionHand.MAIN_HAND, false);
                  this.timer = Math.max(1, this.delay.getInt());
               }
            }
         }
      }
   }
}
