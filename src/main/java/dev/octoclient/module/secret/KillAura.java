package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.hud.Friends;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class KillAura extends Module implements Module.Tickable {
   private final ModeSetting attackWhenHolding = new ModeSetting(
      "attack-when-holding", "Which items allow you to attack.", "Weapons", List.of("Weapons", "All")
   );
   private final ModeSetting rotate = new ModeSetting("rotate", "Rotates towards the target.", "Always", List.of("Always", "OnHit", "None"));
   private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch", "Automatically swaps to a weapon before attacking.", false);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Swaps back to the previous slot after attacking.", false);
   private final ModeSetting shieldMode = new ModeSetting("shield-mode", "What to do when your target is blocking.", "None", List.of("Ignore", "Break", "None"));
   private final BooleanSetting onlyOnClick = new BooleanSetting("only-on-click", "Only attacks when you are holding down the attack key.", false);
   private final BooleanSetting onlyOnLook = new BooleanSetting("only-on-look", "Only attacks the entity you are looking at.", false);
   private final ModeSetting entities = new ModeSetting("entities", "Which entities to attack.", "Players", List.of("Players", "Mobs", "All"));
   private final ModeSetting priority = new ModeSetting(
      "priority", "How targets are sorted.", "ClosestAngle", List.of("ClosestAngle", "Closest", "LowestHealth")
   );
   private final NumberSetting maxTargets = new NumberSetting("max-targets", "The maximum number of targets.", 1.0, 1.0, 10.0, 1.0);
   private final NumberSetting range = new NumberSetting("range", "The maximum range of the attacks.", 4.5, 0.0, 6.0, 0.1);
   private final NumberSetting wallsRange = new NumberSetting("walls-range", "The maximum range through walls.", 3.5, 0.0, 6.0, 0.1);
   private final BooleanSetting ignoreNamed = new BooleanSetting("ignore-named", "Ignores entities with a custom name.", false);
   private final BooleanSetting ignorePassive = new BooleanSetting("ignore-passive", "Ignores passive mobs.", true);
   private final BooleanSetting ignoreTamed = new BooleanSetting("ignore-tamed", "Ignores tamed mobs.", false);
   private final BooleanSetting pauseOnUse = new BooleanSetting("pause-on-use", "Pauses while you are using an item.", false);
   private final BooleanSetting customDelay = new BooleanSetting("custom-delay", "Uses a custom hit delay in ticks.", false);
   private final NumberSetting hitDelay = new NumberSetting("hit-delay", "The delay between hits, in ticks.", 11.0, 0.0, 20.0, 1.0);
   private final BooleanSetting noCooldown = new BooleanSetting(
      "no-cooldown", "Sword hits ignore the attack cooldown and always deal full damage. The rate is set by hit-delay; 0 hits every tick.", false
   );
   private final BooleanSetting todesDamage = new BooleanSetting("todes-damage", "Spoofs a critical hit on every sword attack for extra 'Todes Damage'.", false);
   private final List<Entity> targets = new ArrayList<>();
   private int hitTimer;
   private int previousSlot = -1;
   private boolean swapped;

   public KillAura() {
      super("KillAura", "Automatically attacks entities around you.", 'K');
      this.addSetting(this.attackWhenHolding);
      this.addSetting(this.rotate);
      this.addSetting(this.autoSwitch);
      this.addSetting(this.swapBack);
      this.addSetting(this.shieldMode);
      this.addSetting(this.onlyOnClick);
      this.addSetting(this.onlyOnLook);
      this.addSetting(this.entities);
      this.addSetting(this.priority);
      this.addSetting(this.maxTargets);
      this.addSetting(this.range);
      this.addSetting(this.wallsRange);
      this.addSetting(this.ignoreNamed);
      this.addSetting(this.ignorePassive);
      this.addSetting(this.ignoreTamed);
      this.addSetting(this.pauseOnUse);
      this.addSetting(this.customDelay);
      this.addSetting(this.hitDelay);
      this.addSetting(this.noCooldown);
      this.addSetting(this.todesDamage);
   }

   @Override
   protected void onDisable() {
      this.targets.clear();
      this.stopAttacking();
      this.hitTimer = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.player.isAlive() && !client.player.isSpectator()) {
         if (!this.pauseOnUse.isEnabled() || !client.gameMode.isDestroying() && !client.player.isUsingItem()) {
            if (this.onlyOnClick.isEnabled() && !client.options.keyAttack.isDown()) {
               this.stopAttacking();
            } else {
               if (this.onlyOnLook.isEnabled()) {
                  if (!(client.hitResult instanceof EntityHitResult hit) || !this.entityCheck(client, hit.getEntity())) {
                     this.stopAttacking();
                     return;
                  }

                  this.targets.clear();
                  this.targets.add(hit.getEntity());
               } else {
                  this.targets.clear();

                  for (Entity entity : client.level.entitiesForRendering()) {
                     if (this.entityCheck(client, entity)) {
                        this.targets.add(entity);
                     }
                  }

                  String var10 = this.priority.getValue();

                  Comparator<Entity> comparator = switch (var10) {
                     case "Closest" -> Comparator.comparingDouble(e -> client.player.distanceToSqr(e));
                     case "LowestHealth" -> Comparator.comparingDouble(e -> e instanceof LivingEntity living ? (double)living.getHealth() : Double.MAX_VALUE);
                     default -> Comparator.comparingDouble(e -> angleTo(client.player, e));
                  };
                  this.targets.sort(comparator);

                  while (this.targets.size() > this.maxTargets.getInt()) {
                     this.targets.remove(this.targets.size() - 1);
                  }
               }

               if (this.targets.isEmpty()) {
                  this.stopAttacking();
               } else {
                  Entity primary = this.targets.getFirst();
                  if (this.autoSwitch.isEnabled()) {
                     int weapon = this.findWeapon(client);
                     if (weapon >= 0) {
                        if (!this.swapped) {
                           this.previousSlot = client.player.getInventory().getSelectedSlot();
                           this.swapped = true;
                        }

                        client.player.getInventory().setSelectedSlot(weapon);
                     }
                  }

                  if (this.attackWhenHolding.getValue().equals("Weapons") && !isWeapon(client.player.getMainHandItem())) {
                     this.stopAttacking();
                  } else {
                     if (this.rotate.getValue().equals("Always")) {
                        lookAt(client.player, primary);
                     }

                     if (this.delayCheck(client)) {
                        boolean sword = AuraUtil.isSword(client.player.getMainHandItem());

                        for (Entity target : new ArrayList<>(this.targets)) {
                           if (this.rotate.getValue().equals("OnHit")) {
                              lookAt(client.player, target);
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

                           this.hitTimer = 0;
                        }
                     }
                  }
               }
            }
         } else {
            this.stopAttacking();
         }
      } else {
         this.stopAttacking();
      }
   }

   private void stopAttacking() {
      if (this.swapBack.isEnabled() && this.swapped && this.previousSlot >= 0 && Minecraft.getInstance().player != null) {
         Minecraft.getInstance().player.getInventory().setSelectedSlot(this.previousSlot);
      }

      this.swapped = false;
   }

   private boolean delayCheck(Minecraft client) {
      if (this.noCooldown.isEnabled()) {
         if (this.hitTimer < this.hitDelay.getInt()) {
            this.hitTimer++;
            return false;
         } else {
            return true;
         }
      } else if (!this.customDelay.isEnabled()) {
         return client.player.getAttackStrengthScale(0.5F) >= 1.0F;
      } else if (this.hitTimer < this.hitDelay.getInt()) {
         this.hitTimer++;
         return false;
      } else {
         return true;
      }
   }

   private boolean entityCheck(Minecraft client, Entity entity) {
      if (entity != client.player && entity != client.getCameraEntity()) {
         if (entity instanceof LivingEntity living && living.isDeadOrDying()) {
            return false;
         }

         if (!entity.isAlive()) {
            return false;
         } else {
            AABB box = entity.getBoundingBox();
            double cx = Math.max(box.minX, Math.min(client.player.getX(), box.maxX));
            double cy = Math.max(box.minY, Math.min(client.player.getY(), box.maxY));
            double cz = Math.max(box.minZ, Math.min(client.player.getZ(), box.maxZ));
            if (client.player.distanceToSqr(cx, cy, cz) > this.range.getValue() * this.range.getValue()) {
               return false;
            } else {
               boolean isPlayer = entity instanceof Player;
               if (this.entities.getValue().equals("Players") && !isPlayer) {
                  return false;
               } else if (this.entities.getValue().equals("Mobs") && isPlayer) {
                  return false;
               } else if (this.ignoreNamed.isEnabled() && entity.hasCustomName()) {
                  return false;
               } else if (!client.player.hasLineOfSight(entity)
                  && client.player.distanceToSqr(entity) > this.wallsRange.getValue() * this.wallsRange.getValue()) {
                  return false;
               } else {
                  if (this.ignoreTamed.isEnabled()
                     && entity instanceof OwnableEntity ownable
                     && ownable.getOwner() != null
                     && ownable.getOwner() == client.player) {
                     return false;
                  }

                  if (isPlayer) {
                     Player player = (Player)entity;
                     if (player.isCreative()) {
                        return false;
                     }

                     if (Friends.isFriend(player.getName().getString())) {
                        return false;
                     }

                     if (this.shieldMode.getValue().equals("Ignore") && player.isBlocking()) {
                        return false;
                     }
                  } else if (this.ignorePassive.isEnabled() && !(entity instanceof Enemy)) {
                     return false;
                  }

                  return true;
               }
            }
         }
      } else {
         return false;
      }
   }

   private static double angleTo(Player player, Entity entity) {
      Vec3 eye = player.getEyePosition();
      Vec3 center = entity.getBoundingBox().getCenter();
      Vec3 look = player.getLookAngle();
      Vec3 diff = center.subtract(eye).normalize();
      return Math.acos(Math.max(-1.0, Math.min(1.0, look.dot(diff))));
   }

   private int findWeapon(Minecraft client) {
      for (int slot = 0; slot < 9; slot++) {
         if (isWeapon(client.player.getInventory().getItem(slot))) {
            return slot;
         }
      }

      return -1;
   }

   private static boolean isWeapon(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else {
         String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
         return path.endsWith("_sword") || path.endsWith("_axe") || path.equals("trident") || path.equals("mace") || path.endsWith("_spear");
      }
   }

   private static void lookAt(Player player, Entity target) {
      Vec3 eye = player.getEyePosition();
      Vec3 center = target.getBoundingBox().getCenter();
      double dx = center.x - eye.x;
      double dy = center.y - eye.y;
      double dz = center.z - eye.z;
      double horizontal = Math.sqrt(dx * dx + dz * dz);
      float yaw = (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horizontal)));
      player.setYRot(yaw);
      player.setXRot(pitch);
      player.setYHeadRot(yaw);
   }
}
