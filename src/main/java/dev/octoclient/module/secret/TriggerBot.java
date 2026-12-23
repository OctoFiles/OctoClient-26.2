package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.hud.Friends;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class TriggerBot extends Module implements Module.Tickable {
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to attack.", "Players", List.of("Players", "Mobs", "All"));
   private final ModeSetting shieldMode = new ModeSetting("shield-mode", "What to do when the target is blocking.", "None", List.of("Ignore", "Break", "None"));
   private final NumberSetting range = new NumberSetting("range", "Maximum attack distance.", 4.0, 0.0, 6.0, 0.1);
   private final BooleanSetting onlyOnClick = new BooleanSetting("only-on-click", "Only attacks while you hold the attack key.", false);
   private final BooleanSetting weaponsOnly = new BooleanSetting("weapons-only", "Only attacks while holding a weapon.", true);
   private final BooleanSetting noCooldown = new BooleanSetting("no-cooldown", "Ignores the attack cooldown; the delay setting decides the rate.", false);
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between attacks when no-cooldown is on.", 11.0, 0.0, 20.0, 1.0);
   private final BooleanSetting critSpoof = new BooleanSetting("todes-damage", "Spoofs a critical hit on every attack.", false);
   private final BooleanSetting ignoreInvisible = new BooleanSetting("ignore-invisible", "Never attacks invisible entities.", true);
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never attacks friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Ignores creative players.", true);
   private int timer;

   public TriggerBot() {
      super("TriggerBot", "Attacks whatever is under your crosshair.", 'T');
      this.addSetting(this.targets);
      this.addSetting(this.shieldMode);
      this.addSetting(this.range);
      this.addSetting(this.onlyOnClick);
      this.addSetting(this.weaponsOnly);
      this.addSetting(this.noCooldown);
      this.addSetting(this.delay);
      this.addSetting(this.critSpoof);
      this.addSetting(this.ignoreInvisible);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
   }

   @Override
   protected void onDisable() {
      this.timer = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null && client.gui.screen() == null && client.player.isAlive()) {
         if (!this.onlyOnClick.isEnabled() || client.options.keyAttack.isDown()) {
            if (!this.weaponsOnly.isEnabled() || AuraUtil.isWeapon(client.player.getMainHandItem())) {
               Entity entity = client.crosshairPickEntity;
               if (this.entityCheck(client, entity)) {
                  if (!(AuraUtil.hitboxDistance(client.player, entity) > this.range.getValue())) {
                     if (client.player.isWithinAttackRange(client.player.getMainHandItem(), entity.getBoundingBox(), 3.0)) {
                        if (this.noCooldown.isEnabled()) {
                           if (this.timer > 0) {
                              this.timer--;
                              return;
                           }
                        } else if (client.player.getAttackStrengthScale(0.5F) < 1.0F) {
                           return;
                        }

                        if (this.critSpoof.isEnabled()) {
                           AuraUtil.critSpoof(client);
                        }

                        client.gameMode.attack(client.player, entity);
                        if (this.noCooldown.isEnabled()) {
                           client.player.swing(InteractionHand.MAIN_HAND, false);
                           AuraUtil.refill(client.player);
                           this.timer = this.delay.getInt();
                        } else {
                           client.player.swing(InteractionHand.MAIN_HAND, false);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private boolean entityCheck(Minecraft client, Entity entity) {
      if (entity == null || entity == client.player || entity == client.getCameraEntity()) {
         return false;
      } else if (entity.isAlive() && entity instanceof LivingEntity living) {
         if (!living.isDeadOrDying() && (!this.ignoreInvisible.isEnabled() || !entity.isInvisible())) {
            boolean isPlayer = entity instanceof Player;
            if (this.targets.getValue().equals("Players") && !isPlayer) {
               return false;
            } else if (this.targets.getValue().equals("Mobs") && isPlayer) {
               return false;
            } else {
               if (isPlayer) {
                  Player other = (Player)entity;
                  if (other.isSpectator()) {
                     return false;
                  }

                  if (this.ignoreCreative.isEnabled() && other.isCreative()) {
                     return false;
                  }

                  if (this.ignoreFriends.isEnabled() && Friends.isFriend(other.getName().getString())) {
                     return false;
                  }

                  if (this.shieldMode.getValue().equals("Ignore") && other.isBlocking()) {
                     return false;
                  }
               }

               return true;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }
}
