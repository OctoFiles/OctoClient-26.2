package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

public class AutoBlock extends Module implements Module.Tickable {
   private final ModeSetting mode = new ModeSetting("mode", "Where the shield is held.", "Shield", List.of("Shield", "Sword"));
   private final ModeSetting targets = new ModeSetting("targets", "Which entities trigger the block.", "Players", List.of("Players", "Mobs", "All"));
   private final NumberSetting range = new NumberSetting("range", "How close a target has to be.", 4.5, 1.0, 8.0, 0.1);
   private final BooleanSetting onlyOnClick = new BooleanSetting("only-on-click", "Only blocks while you hold the attack key.", false);
   private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch", "Switches to a shield (Shield mode) or a weapon (Sword mode).", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot when the module stops.", true);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between block refreshes in Sword mode.", 2.0, 0.0, 20.0, 1.0);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never blocks for friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private final HotbarSwap swap = new HotbarSwap();
   private boolean blocking;
   private int useTimer;
   private int idleTicks;

   public AutoBlock() {
      super("AutoBlock", "Raises a shield automatically while enemies are close.", 'A');
      this.addSetting(this.mode);
      this.addSetting(this.targets);
      this.addSetting(this.range);
      this.addSetting(this.onlyOnClick);
      this.addSetting(this.autoSwitch);
      this.addSetting(this.swapBack);
      this.addSetting(this.delay);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
   }

   @Override
   protected void onDisable() {
      this.stopBlocking(Minecraft.getInstance());
      this.swap.release(Minecraft.getInstance(), this.swapBack.isEnabled());
      this.idleTicks = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null && client.player.isAlive()) {
         this.swap.respectManualChoice(client);
         if (this.onlyOnClick.isEnabled() && !client.options.keyAttack.isDown()) {
            this.stopBlocking(client);
            this.idle(client);
         } else {
            LivingEntity target = AuraUtil.target(
               client, this.range.getValue(), this.targets.getValue(), this.ignoreFriends.isEnabled(), this.ignoreCreative.isEnabled()
            );
            if (target == null) {
               this.stopBlocking(client);
               this.idle(client);
            } else {
               this.idleTicks = 0;
               if (this.mode.getValue().equals("Shield")) {
                  if (this.autoSwitch.isEnabled() && !AuraUtil.holding(client.player, Items.SHIELD)) {
                     this.swap.ensure(client, Items.SHIELD);
                  }

                  if (!AuraUtil.holding(client.player, Items.SHIELD)) {
                     this.stopBlocking(client);
                     return;
                  }

                  if (!client.player.isUsingItem()) {
                     client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
                  }

                  this.blocking = true;
               } else {
                  if (this.autoSwitch.isEnabled() && !AuraUtil.isWeapon(client.player.getMainHandItem())) {
                     int slot = AuraUtil.bestWeaponSlot(client);
                     if (slot >= 0) {
                        this.swap.select(client, slot);
                     }
                  }

                  if (!client.player.getOffhandItem().is(Items.SHIELD)) {
                     this.stopBlocking(client);
                     return;
                  }

                  if (this.useTimer > 0) {
                     this.useTimer--;
                  } else {
                     client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
                     this.useTimer = Math.max(1, this.delay.getInt());
                  }

                  this.blocking = true;
               }
            }
         }
      } else {
         this.stopBlocking(client);
      }
   }

   private void stopBlocking(Minecraft client) {
      if (this.blocking && client.player != null && client.player.isUsingItem()) {
         client.gameMode.releaseUsingItem(client.player);
      }

      this.blocking = false;
      this.useTimer = 0;
   }

   private void idle(Minecraft client) {
      if (this.swap.swapped() && ++this.idleTicks > 60) {
         this.swap.release(client, this.swapBack.isEnabled());
         this.idleTicks = 0;
      }
   }
}
