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
import net.minecraft.world.item.Items;

public class MaceSwap extends Module implements Module.Tickable {
   private final ModeSetting mode = new ModeSetting("mode", "Which item to select.", "Auto", List.of("Auto", "Mace", "Wind Charge"));
   private final NumberSetting range = new NumberSetting("range", "Maximum target distance for a swap.", 4.5, 0.0, 8.0, 0.1);
   private final NumberSetting minFall = new NumberSetting("min-fall", "Minimum fall distance before switching to the mace.", 1.5, 0.0, 10.0, 0.1);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores the previous slot when no swap is needed.", true);
   private final BooleanSetting attack = new BooleanSetting("attack", "Attacks once the mace is held and the fall is high enough.", true);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between attacks.", 6.0, 0.0, 20.0, 1.0);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;

   public MaceSwap() {
      super("MaceSwap", "Swaps between mace, wind charges and your weapon.", 'S');
      this.addSetting(this.mode);
      this.addSetting(this.range);
      this.addSetting(this.minFall);
      this.addSetting(this.swapBack);
      this.addSetting(this.attack);
      this.addSetting(this.delay);
      this.requiresItem("mace");
      this.requiresItem("wind_charge");
   }

   @Override
   protected void onDisable() {
      this.swap.release(Minecraft.getInstance(), this.swapBack.isEnabled());
      this.timer = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null) {
         this.swap.respectManualChoice(client);
         LivingEntity target = MaceTarget.lockedTarget(client);
         if (target == null) {
            target = AuraUtil.target(client, this.range.getValue(), "Players", true, true);
         }

         if (target == null) {
            if (this.swapBack.isEnabled()) {
               this.swap.release(client, true);
            }

            this.timer = 0;
         } else {
            double fall = client.player.fallDistance;
            String wanted = this.mode.getValue();
            if (wanted.equals("Auto")) {
               wanted = fall >= this.minFall.getValue() ? "Mace" : "Wind Charge";
            }

            if (wanted.equals("Mace")) {
               this.swap.ensure(client, stack -> AuraUtil.pathOf(stack).equals("mace"));
            } else {
               this.swap.ensure(client, Items.WIND_CHARGE);
            }

            if (this.attack.isEnabled() && this.timer <= 0) {
               ItemStack held = client.player.getMainHandItem();
               if (AuraUtil.pathOf(held).equals("mace") && fall >= this.minFall.getValue()) {
                  AuraUtil.lookAt(client.player, target);
                  client.gameMode.attack(client.player, target);
                  client.player.swing(InteractionHand.MAIN_HAND, false);
                  this.timer = Math.max(1, this.delay.getInt());
               } else if (held.is(Items.WIND_CHARGE)) {
                  AuraUtil.lookAt(client.player, target.getBoundingBox().getCenter().add(0.0, 0.6, 0.0));
                  client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
                  client.player.swing(InteractionHand.MAIN_HAND, false);
                  this.timer = Math.max(1, this.delay.getInt());
               }
            } else {
               if (this.timer > 0) {
                  this.timer--;
               }
            }
         }
      }
   }
}
