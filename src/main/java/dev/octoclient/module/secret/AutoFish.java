package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class AutoFish extends Module implements Module.Tickable {
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between reel-in and recast.", 10.0, 2.0, 60.0, 1.0);
   private final BooleanSetting recast = new BooleanSetting("recast", "Casts the rod again after reeling in.", true);
   private final NumberSetting bobberRange = new NumberSetting("bobber-range", "Maximum distance to the own bobber.", 8.0, 2.0, 24.0, 0.5);
   private int timer;
   private boolean waitingToRecast;

   public AutoFish() {
      super("AutoFish", "Detects bites and handles the fishing rod.", 'F');
      this.addSetting(this.delay);
      this.addSetting(this.recast);
      this.addSetting(this.bobberRange);
   }

   @Override
   protected void onDisable() {
      this.timer = 0;
      this.waitingToRecast = false;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null) {
         ItemStack main = client.player.getMainHandItem();
         ItemStack off = client.player.getOffhandItem();
         InteractionHand hand;
         if (main.is(Items.FISHING_ROD)) {
            hand = InteractionHand.MAIN_HAND;
         } else {
            if (!off.is(Items.FISHING_ROD)) {
               return;
            }

            hand = InteractionHand.OFF_HAND;
         }

         if (this.timer > 0) {
            this.timer--;
            if (this.timer == 0 && this.waitingToRecast && this.recast.isEnabled()) {
               client.gameMode.useItem(client.player, hand);
               client.player.swing(hand, false);
               this.waitingToRecast = false;
            }
         } else {
            for (FishingHook hook : client.level.getEntitiesOfClass(FishingHook.class, client.player.getBoundingBox().inflate(this.bobberRange.getValue()))) {
               if (hook.getOwner() == client.player) {
                  double vy = hook.getDeltaMovement().y;
                  boolean biting = vy < -0.04;
                  if (biting) {
                     client.gameMode.useItem(client.player, hand);
                     client.player.swing(hand, false);
                     this.timer = Math.max(1, this.delay.getInt());
                     this.waitingToRecast = true;
                     return;
                  }
               }
            }
         }
      }
   }
}
