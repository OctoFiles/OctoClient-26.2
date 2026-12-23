package dev.octoclient.module.secret;

import dev.octoclient.mixin.LivingEntityAttackStrengthAccessor;
import dev.octoclient.module.Module;
import dev.octoclient.module.hud.Friends;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import dev.octoclient.module.setting.NumberSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.phys.Vec3;

public class MaceAura extends Module implements Module.Tickable {
   private static MaceAura instance;
   private static final double SPOOF_STEP = 6.0;
   private final String forcedMode;
   private final ModeSetting mode = new ModeSetting("mode", "The weapon used for the dive.", "Mace", List.of("Mace", "Spear", "Auto"));
   private final ModeSetting targets = new ModeSetting("targets", "Which entities to dive on.", "Players", List.of("Players", "Mobs", "All"));
   private final BooleanSetting visibleOnly = new BooleanSetting(
      "visible-only", "Only targets with a clear line of sight, so it never flies up for something behind a wall.", true
   );
   private final NumberSetting fieldOfView = new NumberSetting(
      "field-of-view", "Only targets inside this view cone (degrees). 360 disables the check.", 180.0, 30.0, 360.0, 10.0
   );
   private final NumberSetting range = new NumberSetting("range", "Horizontal search radius around you.", 8.0, 2.0, 24.0, 0.5);
   private final NumberSetting cruiseHeight = new NumberSetting("cruise-height", "How high above the target the dive starts.", 5.0, 2.0, 20.0, 0.5);
   private final NumberSetting diveSpeed = new NumberSetting("dive-speed", "Downward speed of the dive, in blocks per tick.", 0.9, 0.2, 2.0, 0.05);
   private final NumberSetting climbSpeed = new NumberSetting("climb-speed", "Upward speed of the climb, in blocks per tick.", 0.55, 0.1, 1.5, 0.05);
   private final NumberSetting attackRange = new NumberSetting("attack-range", "Distance at which the hit is sent.", 3.0, 1.0, 6.0, 0.1);
   private final NumberSetting hitDelay = new NumberSetting("hit-delay", "Ticks between hits. 1 hits every tick, 2 every other tick.", 2.0, 1.0, 40.0, 1.0);
   private final BooleanSetting noCooldown = new BooleanSetting("no-cooldown", "Keeps the attack bar full and every hit fully charged.", true);
   private final BooleanSetting autoSwitch = new BooleanSetting("auto-switch", "Swaps to a matching weapon before diving.", true);
   private final BooleanSetting swapBack = new BooleanSetting("swap-back", "Restores the previous hotbar slot afterwards.", true);
   private final BooleanSetting keepTotem = new BooleanSetting("keep-totem", "Never swaps a totem out of your hand and pauses while you hold one.", true);
   private final BooleanSetting requireAirborne = new BooleanSetting("require-airborne", "Only engages while you are in the air.", true);
   private final BooleanSetting waitForSmash = new BooleanSetting(
      "wait-for-smash", "Mace only: waits until the fall is long enough for the smash bonus.", false
   );
   private final NumberSetting simulatedHeight = new NumberSetting(
      "simulated-height", "Fakes a fall from this height, so a hit from below still deals the smash damage. 0 disables it.", 0.0, 0.0, 20.0, 0.5
   );
   private final BooleanSetting autoMove = new BooleanSetting(
      "auto-move", "Flies the climb/dive cycle itself. Off: only aims and hits, you move yourself.", true
   );
   private final BooleanSetting ignoreFriends = new BooleanSetting("ignore-friends", "Never dives on friends.", true);
   private final BooleanSetting ignoreCreative = new BooleanSetting("ignore-creative", "Never dives on creative players.", true);
   private int cooldown;
   private int chargeWait;
   private int inRangeTicks;
   private int idleTicks;
   private int previousSlot = -1;
   private int moduleSlot = -1;
   private boolean swapped;
   private boolean diving;
   private Entity lastTarget;

   public MaceAura() {
      this("MaceAura", "Dives onto targets with a mace and hits them automatically.", 'M', null);
   }

   protected MaceAura(String name, String description, char icon, String forcedMode) {
      super(name, description, icon);
      this.forcedMode = forcedMode;
      if (forcedMode == null) {
         this.addSetting(this.mode);
      }

      this.addSetting(this.targets);
      this.addSetting(this.visibleOnly);
      this.addSetting(this.fieldOfView);
      this.addSetting(this.range);
      this.addSetting(this.cruiseHeight);
      this.addSetting(this.diveSpeed);
      this.addSetting(this.climbSpeed);
      this.addSetting(this.attackRange);
      this.addSetting(this.hitDelay);
      this.addSetting(this.noCooldown);
      this.addSetting(this.autoSwitch);
      this.addSetting(this.swapBack);
      this.addSetting(this.keepTotem);
      this.addSetting(this.requireAirborne);
      this.addSetting(this.waitForSmash);
      this.addSetting(this.simulatedHeight);
      this.addSetting(this.autoMove);
      this.addSetting(this.ignoreFriends);
      this.addSetting(this.ignoreCreative);
      if (forcedMode == null) {
         instance = this;
      }
   }

   @Override
   protected void onDisable() {
      this.releaseWeapon(Minecraft.getInstance());
      this.stop();
      this.cooldown = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player != null && client.level != null && client.gameMode != null) {
         Player player = client.player;
         if (player.isAlive() && !player.isSpectator()) {
            if (this.swapped && this.moduleSlot >= 0 && player.getInventory().getSelectedSlot() != this.moduleSlot) {
               this.swapped = false;
               this.previousSlot = -1;
               this.moduleSlot = -1;
            }

            if (this.cooldown > 0) {
               this.cooldown--;
            }

            if (this.chargeWait > 0) {
               this.chargeWait--;
            }

            if (this.requireAirborne.isEnabled() && player.onGround()) {
               this.stop();
            } else {
               Entity target = this.findTarget(client);
               if (target == null) {
                  this.idle(client);
               } else if (!this.selectWeapon(client)) {
                  this.idle(client);
               } else {
                  this.idleTicks = 0;
                  this.refillCharge(player);
                  Vec3 center = target.getBoundingBox().getCenter();
                  double top = target.getBoundingBox().maxY;
                  double reach = Math.sqrt(target.getBoundingBox().distanceToSqr(player.getEyePosition()));
                  boolean serverReach = player.isWithinAttackRange(player.getMainHandItem(), target.getBoundingBox(), 3.0);
                  if (reach <= (double)this.attackRange.getFloat()) {
                     this.inRangeTicks++;
                     if (serverReach && this.canHit() && (!this.waitForSmash.isEnabled() || this.smashReady(player) || this.inRangeTicks > 20)) {
                        lookAt(player, target);
                        this.spoofHeight(client, player);
                        client.gameMode.attack(player, target);
                        player.swing(InteractionHand.MAIN_HAND, false);
                        this.refillCharge(player);
                        this.cooldown = Math.max(1, this.hitDelay.getInt());
                        this.inRangeTicks = 0;
                        this.diving = false;
                        return;
                     }

                     if (serverReach) {
                        lookAt(player, target);
                        steer(player, center, 0.0, 0.0);
                        return;
                     }
                  } else {
                     this.inRangeTicks = 0;
                  }

                  if (!this.autoMove.isEnabled()) {
                     this.diving = false;
                  } else {
                     if (target != this.lastTarget) {
                        this.lastTarget = target;
                        this.diving = false;
                     }

                     double cruise = top + (double)this.cruiseHeight.getFloat();
                     double horizontal = Math.hypot(center.x - player.getX(), center.z - player.getZ());
                     boolean highEnough = player.getY() >= cruise - 0.5;
                     boolean overTarget = horizontal <= 1.5;
                     if (!this.diving && highEnough && overTarget) {
                        this.diving = true;
                     }

                     if (this.diving) {
                        if (!(player.getY() < top - 1.0)) {
                           steer(player, center, (double)this.diveSpeed.getFloat(), (double)(-this.diveSpeed.getFloat()));
                           return;
                        }

                        this.diving = false;
                     }

                     if (player.getY() < cruise - 0.5) {
                        steer(player, center, (double)this.climbSpeed.getFloat(), (double)this.climbSpeed.getFloat());
                     } else {
                        steer(player, center, (double)this.climbSpeed.getFloat(), 0.0);
                     }
                  }
               }
            }
         } else {
            this.releaseWeapon(client);
            this.stop();
         }
      } else {
         this.stop();
      }
   }

   private boolean canHit() {
      return this.cooldown <= 0 && this.chargeWait <= 0;
   }

   private void refillCharge(Player player) {
      if (this.noCooldown.isEnabled()) {
         ((LivingEntityAttackStrengthAccessor)player).octoclient$setAttackStrengthTicker(100);
      }
   }

   private boolean smashReady(Player player) {
      return this.simulatedHeight.getValue() > 0.0 || MaceItem.canSmashAttack(player);
   }

   private void spoofHeight(Minecraft client, Player player) {
      double height = this.simulatedHeight.getValue();
      if (!(height <= 0.0) && client.getConnection() != null && !player.isFallFlying()) {
         if (pathOf(player.getMainHandItem()).equals("mace")) {
            if (!(player.fallDistance >= height)) {
               for (double offset = 6.0; offset < height - 0.01; offset += 6.0) {
                  sendY(client, offset);
               }

               sendY(client, height);

               for (double offset = height - 6.0; offset > 0.01; offset -= 6.0) {
                  sendY(client, offset);
               }

               sendY(client, 0.0);
            }
         }
      }
   }

   private static void sendY(Minecraft client, double offset) {
      if (client.player != null && client.getConnection() != null) {
         client.getConnection().send(new Pos(client.player.getX(), client.player.getY() + offset, client.player.getZ(), false, false));
      }
   }

   public static boolean simulationActive() {
      MaceAura module = instance;
      if (module != null && module.isEnabled() && !(module.simulatedHeight.getValue() <= 0.0)) {
         Minecraft client = Minecraft.getInstance();
         return client.player != null && pathOf(client.player.getMainHandItem()).equals("mace");
      } else {
         return false;
      }
   }

   private Entity findTarget(Minecraft client) {
      Player player = client.player;
      double max = this.range.getValue();
      double vertical = this.cruiseHeight.getValue() + 6.0;
      Entity best = null;
      double bestDistance = Double.MAX_VALUE;

      for (Entity entity : client.level.entitiesForRendering()) {
         if (entity != player && entity != client.getCameraEntity() && this.entityCheck(client, entity, max, vertical)) {
            double distance = player.distanceToSqr(entity);
            if (distance < bestDistance) {
               bestDistance = distance;
               best = entity;
            }
         }
      }

      return best;
   }

   private boolean entityCheck(Minecraft client, Entity entity, double max, double vertical) {
      if (!entity.isAlive() || entity.isInvisible()) {
         return false;
      } else if (this.visibleOnly.isEnabled() && !client.player.hasLineOfSight(entity)) {
         return false;
      } else if (this.fieldOfView.getValue() < 360.0 && Math.toDegrees(angleTo(client.player, entity)) > this.fieldOfView.getValue() / 2.0) {
         return false;
      } else {
         if (entity instanceof LivingEntity living && living.isDeadOrDying()) {
            return false;
         }

         boolean isPlayer = entity instanceof Player;
         if (this.targets.getValue().equals("Players") && !isPlayer) {
            return false;
         } else if (this.targets.getValue().equals("Mobs") && isPlayer) {
            return false;
         } else if (!isPlayer && this.targets.getValue().equals("Mobs") && !(entity instanceof Enemy)) {
            return false;
         } else if (!isPlayer && !(entity instanceof LivingEntity)) {
            return false;
         } else {
            double dx = entity.getX() - client.player.getX();
            double dz = entity.getZ() - client.player.getZ();
            if (dx * dx + dz * dz > max * max) {
               return false;
            } else {
               double dy = entity.getY() - client.player.getY();
               if (!(dy > 2.0) && !(dy < -vertical)) {
                  if (isPlayer) {
                     Player other = (Player)entity;
                     if (other.isSpectator() || other.isDeadOrDying()) {
                        return false;
                     }

                     if (this.ignoreCreative.isEnabled() && other.isCreative()) {
                        return false;
                     }

                     if (this.ignoreFriends.isEnabled() && Friends.isFriend(other.getName().getString())) {
                        return false;
                     }
                  }

                  return true;
               } else {
                  return false;
               }
            }
         }
      }
   }

   private static double angleTo(Player player, Entity entity) {
      Vec3 eye = player.getEyePosition();
      Vec3 center = entity.getBoundingBox().getCenter();
      Vec3 look = player.getLookAngle();
      Vec3 diff = center.subtract(eye).normalize();
      return Math.acos(Math.max(-1.0, Math.min(1.0, look.dot(diff))));
   }

   private boolean selectWeapon(Minecraft client) {
      Player player = client.player;
      if (this.matches(player.getMainHandItem())) {
         return true;
      } else if (this.keepTotem.isEnabled() && isTotem(player.getMainHandItem())) {
         this.swapped = false;
         this.previousSlot = -1;
         this.moduleSlot = -1;
         return false;
      } else if (!this.autoSwitch.isEnabled()) {
         return false;
      } else {
         int slot = this.findWeapon(client);
         if (slot < 0) {
            return false;
         } else {
            if (!this.swapped) {
               this.previousSlot = player.getInventory().getSelectedSlot();
               this.swapped = true;
            }

            if (slot != player.getInventory().getSelectedSlot()) {
               player.getInventory().setSelectedSlot(slot);
               this.chargeWait = Math.max(this.chargeWait, 36);
            }

            this.moduleSlot = slot;
            return true;
         }
      }
   }

   private static boolean isTotem(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.is(Items.TOTEM_OF_UNDYING);
   }

   private int findWeapon(Minecraft client) {
      int fallback = -1;

      for (int slot = 0; slot < 9; slot++) {
         ItemStack stack = client.player.getInventory().getItem(slot);
         if (this.matches(stack)) {
            if (pathOf(stack).equals("mace")) {
               return slot;
            }

            if (fallback < 0) {
               fallback = slot;
            }
         }
      }

      return fallback;
   }

   private boolean matches(ItemStack stack) {
      String path = pathOf(stack);
      if (path.isEmpty()) {
         return false;
      } else {
         String var3 = this.forcedMode != null ? this.forcedMode : this.mode.getValue();

         return switch (var3) {
            case "Mace" -> path.equals("mace");
            case "Spear" -> isSpear(path);
            default -> path.equals("mace") || isSpear(path);
         };
      }
   }

   private static boolean isSpear(String path) {
      return path.equals("trident") || path.endsWith("_spear");
   }

   private static String pathOf(ItemStack stack) {
      return stack != null && !stack.isEmpty() ? BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath() : "";
   }

   private void stop() {
      this.inRangeTicks = 0;
      this.diving = false;
      this.lastTarget = null;
   }

   private void idle(Minecraft client) {
      this.stop();
      if (this.swapped && ++this.idleTicks > 100) {
         this.releaseWeapon(client);
      }
   }

   private void releaseWeapon(Minecraft client) {
      if (this.swapped && this.previousSlot >= 0 && client.player != null && this.swapBack.isEnabled()) {
         client.player.getInventory().setSelectedSlot(this.previousSlot);
      }

      this.swapped = false;
      this.previousSlot = -1;
      this.moduleSlot = -1;
      this.idleTicks = 0;
   }

   private static void steer(Player player, Vec3 aim, double horizontalSpeed, double verticalSpeed) {
      double dx = aim.x - player.getX();
      double dz = aim.z - player.getZ();
      double horizontal = Math.sqrt(dx * dx + dz * dz);
      if (horizontal > 1.0E-4) {
         dx = dx / horizontal * horizontalSpeed;
         dz = dz / horizontal * horizontalSpeed;
      } else {
         dx = 0.0;
         dz = 0.0;
      }

      player.setDeltaMovement(dx, verticalSpeed + 0.08, dz);
      player.getAbilities().flying = false;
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
