package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class FastBow extends Module implements Module.Tickable {
   private final NumberSetting chargeTicks = new NumberSetting("charge-ticks", "Ticks a bow is drawn before it is released.", 3.0, 0.0, 20.0, 1.0);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between shots.", 1.0, 0.0, 20.0, 1.0);
   private final NumberSetting range = new NumberSetting("range", "Target search distance when require-target is on.", 16.0, 2.0, 32.0, 0.5);
   private final NumberSetting predictTicks = new NumberSetting("predict-ticks", "Leads the target by this many ticks.", 4.0, 0.0, 20.0, 1.0);
   private final BooleanSetting requireTarget = new BooleanSetting("require-target", "Only shoots while a target is in range.", true);
   private final BooleanSetting onlyOnClick = new BooleanSetting("only-on-click", "Only draws the bow while you hold the use key.", true);
   private final BooleanSetting rotate = new BooleanSetting("rotate", "Rotates towards the target.", true);
   private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch", "Switches to a bow or crossbow automatically.", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot when the module stops.", true);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never shoots at friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;
   private int idleTicks;
   private boolean drawing;

   public FastBow() {
      super("FastBow", "Fires a bow or crossbow as soon as it is charged.", 'F');
      this.addSetting(this.chargeTicks);
      this.addSetting(this.delay);
      this.addSetting(this.range);
      this.addSetting(this.predictTicks);
      this.addSetting(this.requireTarget);
      this.addSetting(this.onlyOnClick);
      this.addSetting(this.rotate);
      this.addSetting(this.autoSwitch);
      this.addSetting(this.swapBack);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
   }

   @Override
   protected void onDisable() {
      Minecraft client = Minecraft.getInstance();
      this.release(client);
      this.swap.release(client, this.swapBack.isEnabled());
      this.timer = 0;
      this.idleTicks = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null && client.player.isAlive()) {
         this.swap.respectManualChoice(client);
         if (this.onlyOnClick.isEnabled() && !client.options.keyUse.isDown()) {
            this.release(client);
            this.idle(client);
         } else {
            LivingEntity target = null;
            if (this.requireTarget.isEnabled()) {
               target = AuraUtil.target(client, this.range.getValue(), "Players", this.ignoreFriends.isEnabled(), this.ignoreCreative.isEnabled());
               if (target == null) {
                  this.release(client);
                  this.idle(client);
                  return;
               }

               this.idleTicks = 0;
            }

            if (target != null && this.rotate.isEnabled()) {
               AuraUtil.lookAt(client.player, AuraUtil.predictedEye(target, this.predictTicks.getInt()));
            }

            if (!this.isBow(client.player.getMainHandItem()) && this.autoSwitch.isEnabled()) {
               this.swap.ensure(client, this::isBow);
            }

            if (!this.isBow(client.player.getMainHandItem())) {
               this.release(client);
            } else if (client.player.isUsingItem()) {
               ItemStack using = client.player.getUseItem();
               boolean ready;
               if (using.is(Items.CROSSBOW)) {
                  ready = CrossbowItem.isCharged(using);
               } else {
                  ready = client.player.getTicksUsingItem() >= this.chargeTicks.getInt();
               }

               if (ready) {
                  client.gameMode.releaseUsingItem(client.player);
                  client.player.swing(InteractionHand.MAIN_HAND, false);
                  this.drawing = false;
                  this.timer = Math.max(1, this.delay.getInt());
               }
            } else {
               this.drawing = false;
               if (this.timer > 0) {
                  this.timer--;
               } else {
                  client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
                  this.drawing = true;
               }
            }
         }
      } else {
         this.release(client);
      }
   }

   private boolean isBow(ItemStack stack) {
      return stack != null && !stack.isEmpty() && (stack.is(Items.BOW) || stack.is(Items.CROSSBOW));
   }

   private void release(Minecraft client) {
      if (this.drawing && client.player != null && client.player.isUsingItem()) {
         client.gameMode.releaseUsingItem(client.player);
      }

      this.drawing = false;
   }

   private void idle(Minecraft client) {
      if (this.swap.swapped() && ++this.idleTicks > 60) {
         this.swap.release(client, this.swapBack.isEnabled());
         this.idleTicks = 0;
      }
   }
}
