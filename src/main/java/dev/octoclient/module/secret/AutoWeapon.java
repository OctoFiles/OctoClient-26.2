package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class AutoWeapon extends Module implements Module.Tickable {
   private final ModeSetting weapon = new ModeSetting("weapon", "Which weapon type to prefer.", "Auto", List.of("Auto", "Sword", "Axe", "Mace", "Spear"));
   private final ModeSetting targets = new ModeSetting("targets", "Which entities trigger the swap.", "Players", List.of("Players", "Mobs", "All"));
   private final NumberSetting range = new NumberSetting("range", "How close a target has to be.", 6.0, 1.0, 12.0, 0.5);
   private final BooleanSetting onlyOnClick = new BooleanSetting("only-on-click", "Only swaps while you hold the attack key.", true);
   private final BooleanSetting keepTotem = new BooleanSetting("keep-totem", "Never swaps a totem out of your hand.", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot when the module stops.", true);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between checks.", 2.0, 0.0, 20.0, 1.0);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never swaps for friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private final HotbarSwap swap = new HotbarSwap();
   private int timer;
   private int idleTicks;

   public AutoWeapon() {
      super("AutoWeapon", "Selects the best weapon in your hotbar for the target.", 'A');
      this.addSetting(this.weapon);
      this.addSetting(this.targets);
      this.addSetting(this.range);
      this.addSetting(this.onlyOnClick);
      this.addSetting(this.keepTotem);
      this.addSetting(this.swapBack);
      this.addSetting(this.delay);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
   }

   @Override
   protected void onDisable() {
      this.swap.release(Minecraft.getInstance(), this.swapBack.isEnabled());
      this.timer = 0;
      this.idleTicks = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gui.screen() == null && client.player.isAlive()) {
         this.swap.respectManualChoice(client);
         if (this.onlyOnClick.isEnabled() && !client.options.keyAttack.isDown()) {
            this.idle(client);
         } else if (this.timer > 0) {
            this.timer--;
         } else {
            this.timer = Math.max(1, this.delay.getInt());
            LivingEntity target = AuraUtil.target(
               client, this.range.getValue(), this.targets.getValue(), this.ignoreFriends.isEnabled(), this.ignoreCreative.isEnabled()
            );
            if (target == null) {
               this.idle(client);
            } else {
               this.idleTicks = 0;
               if (!this.keepTotem.isEnabled() || !AuraUtil.isTotem(client.player.getMainHandItem())) {
                  int slot = this.findSlot(client);
                  if (slot >= 0) {
                     this.swap.select(client, slot);
                  }
               }
            }
         }
      }
   }

   private int findSlot(Minecraft client) {
      int best = -1;
      int bestScore = 0;

      for (int slot = 0; slot < 9; slot++) {
         ItemStack stack = client.player.getInventory().getItem(slot);
         if (this.matches(stack)) {
            int score = AuraUtil.weaponScore(stack);
            if (score > bestScore) {
               bestScore = score;
               best = slot;
            }
         }
      }

      return best;
   }

   private boolean matches(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         String path = AuraUtil.pathOf(stack);
         String var3 = this.weapon.getValue();

         return switch (var3) {
            case "Sword" -> AuraUtil.isSword(stack);
            case "Axe" -> AuraUtil.isAxe(stack);
            case "Mace" -> path.equals("mace");
            case "Spear" -> AuraUtil.isSpear(stack);
            default -> AuraUtil.isWeapon(stack) || stack.is(Items.TRIDENT);
         };
      } else {
         return false;
      }
   }

   private void idle(Minecraft client) {
      if (this.swap.swapped() && ++this.idleTicks > 60) {
         this.swap.release(client, this.swapBack.isEnabled());
         this.idleTicks = 0;
      }
   }
}
