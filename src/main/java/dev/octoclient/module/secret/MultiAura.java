package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

public class MultiAura extends Module implements Module.Tickable {
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to attack.", "Players", List.of("Players", "Mobs", "All"));
   private final ModeSetting priority = new ModeSetting("priority", "How targets are sorted.", "Closest", List.of("Closest", "LowestHealth", "Angle"));
   private final ModeSetting rotate = new ModeSetting("rotate", "Rotates towards the targets.", "Always", List.of("Always", "OnHit", "None"));
   private final NumberSetting range = new NumberSetting("range", "Maximum attack distance.", 4.5, 0.0, 6.0, 0.1);
   private final NumberSetting maxTargets = new NumberSetting("max-targets", "How many targets are hit per window.", 3.0, 1.0, 10.0, 1.0);
   private final NumberSetting hitDelay = new NumberSetting("hit-delay", "Ticks between attack windows.", 11.0, 0.0, 20.0, 1.0);
   private final BooleanSetting noCooldown = new BooleanSetting("no-cooldown", "Every hit is fully charged, even below the vanilla cooldown.", false);
   private final BooleanSetting todesDamage = new BooleanSetting("todes-damage", "Spoofs a critical hit on every sword attack.", false);
   private final BooleanSetting onlyOnClick = new BooleanSetting("only-on-click", "Only attacks while you hold the attack key.", false);
   private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch", "Switches to the best weapon before attacking.", false);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores your hotbar slot afterwards.", true);
   private final BooleanSetting ignorePassive = new BooleanSetting("ignore-passive", "Ignores passive mobs.", true);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never attacks friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private final HotbarSwap swap = new HotbarSwap();
   private int hitTimer;
   private int idleTicks;

   public MultiAura() {
      super("MultiAura", "Attacks several targets around you at once.", 'M');
      this.addSetting(this.targets);
      this.addSetting(this.priority);
      this.addSetting(this.rotate);
      this.addSetting(this.range);
      this.addSetting(this.maxTargets);
      this.addSetting(this.hitDelay);
      this.addSetting(this.noCooldown);
      this.addSetting(this.todesDamage);
      this.addSetting(this.onlyOnClick);
      this.addSetting(this.autoSwitch);
      this.addSetting(this.swapBack);
      this.addSetting(this.ignorePassive);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
   }

   @Override
   protected void onDisable() {
      this.swap.release(Minecraft.getInstance(), this.swapBack.isEnabled());
      this.hitTimer = 0;
      this.idleTicks = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null && client.player.isAlive()) {
         this.swap.respectManualChoice(client);
         if (this.onlyOnClick.isEnabled() && !client.options.keyAttack.isDown()) {
            this.idle(client);
         } else {
            List<LivingEntity> list = AuraUtil.targets(
               client, this.range.getValue(), this.targets.getValue(), this.ignoreFriends.isEnabled(), this.ignoreCreative.isEnabled()
            );
            if (this.ignorePassive.isEnabled() && !this.targets.getValue().equals("Players")) {
               list.removeIf(entity -> !(entity instanceof Player) && !(entity instanceof Enemy));
            }

            if (list.isEmpty()) {
               this.idle(client);
            } else {
               this.idleTicks = 0;
               String primary = this.priority.getValue();

               Comparator<LivingEntity> comparator = switch (primary) {
                  case "LowestHealth" -> Comparator.comparingDouble(LivingEntity::getHealth);
                  case "Angle" -> Comparator.comparingDouble(e -> AuraUtil.angleTo(client.player, e));
                  default -> Comparator.comparingDouble(e -> client.player.distanceToSqr(e));
               };
               list.sort(comparator);

               while (list.size() > this.maxTargets.getInt()) {
                  list.remove(list.size() - 1);
               }

               if (this.autoSwitch.isEnabled()) {
                  int slot = AuraUtil.bestWeaponSlot(client);
                  if (slot >= 0) {
                     this.swap.select(client, slot);
                  }
               }

               LivingEntity primary = list.getFirst();
               if (this.rotate.getValue().equals("Always")) {
                  AuraUtil.lookAt(client.player, primary);
               }

               if (this.hitTimer < this.hitDelay.getInt()) {
                  this.hitTimer++;
               } else {
                  boolean sword = AuraUtil.isSword(client.player.getMainHandItem());

                  for (LivingEntity target : list) {
                     if (this.rotate.getValue().equals("OnHit")) {
                        AuraUtil.lookAt(client.player, target);
                     }

                     if (this.todesDamage.isEnabled() && sword) {
                        AuraUtil.critSpoof(client);
                     }

                     client.gameMode.attack(client.player, target);
                     if (this.noCooldown.isEnabled()) {
                        client.player.swing(InteractionHand.MAIN_HAND, false);
                        AuraUtil.refill(client.player);
                     } else {
                        client.player.swing(InteractionHand.MAIN_HAND, false);
                     }
                  }

                  this.hitTimer = 0;
               }
            }
         }
      }
   }

   private void idle(Minecraft client) {
      this.hitTimer = 0;
      if (this.swap.swapped() && ++this.idleTicks > 60) {
         this.swap.release(client, this.swapBack.isEnabled());
         this.idleTicks = 0;
      }
   }
}
