package com.nnpg.glazed.modules.pvp;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.InventoryUtils;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult.Type;

public class ShieldBreaker extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> autoBreak = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("auto-break")
            .description("Automatically break shields without requiring clicks")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> returnToPrevSlot = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("return-to-prev-slot")
            .description("Return to the previous slot after breaking shield instead of a specific weapon slot")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> weaponSlot = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("weapon-slot")
            .description("The hotbar slot to switch back to after breaking shield (1-9)")
            .defaultValue(Integer.valueOf(1))
            .range(0, 9)
            .sliderRange(1, 9)
            .visible(() -> !this.returnToPrevSlot.get())
            .build()
      );
   private final Setting<Integer> attackDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("attack-delay")
            .description("Delay in ticks between shield break and weapon switch")
            .defaultValue(Integer.valueOf(0))
            .range(0, 40)
            .sliderRange(1, 20)
            .build()
      );
   private final Setting<Integer> killDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("kill-delay")
            .description("Delay in ticks between weapon switch and kill attack")
            .defaultValue(Integer.valueOf(1))
            .range(0, 40)
            .sliderRange(1, 20)
            .build()
      );
   private final Setting<Integer> axeSwitchDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("axe-switch-delay")
            .description("Delay in ticks to ensure axe switch is completed")
            .defaultValue(Integer.valueOf(0))
            .range(0, 20)
            .sliderRange(1, 10)
            .build()
      );
   private final Setting<Integer> manualShieldBreakDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("manual-shield-break-delay")
            .description("Delay in ticks before switching back in manual mode")
            .defaultValue(Integer.valueOf(1))
            .range(0, 20)
            .sliderRange(1, 10)
            .build()
      );
   private final Setting<Integer> cycleCooldown = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("cycle-cooldown")
            .description("Delay in ticks before starting the next shield break cycle.")
            .defaultValue(Integer.valueOf(4))
            .range(0, 20)
            .sliderRange(0, 10)
            .build()
      );
   private final Setting<Integer> weaponSwitchDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("weapon-switch-delay")
            .description("Delay in ticks to ensure weapon switch is completed")
            .defaultValue(Integer.valueOf(0))
            .range(0, 20)
            .sliderRange(1, 10)
            .build()
      );
   private final Setting<Boolean> onlyPlayers = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("only-players")
            .description("Only break shields of players, not other entities")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Double> range = this.sgGeneral
      .add(
         new DoubleSetting.Builder()
            .name("range")
            .description("Maximum range to detect shield usage")
            .defaultValue(6.0)
            .range(0.0, 10.0)
            .sliderRange(1.0, 6.0)
            .build()
      );
   private final Setting<Boolean> chatInfo = this.sgGeneral
      .add(new BoolSetting.Builder().name("chat-info").description("Send info messages to chat").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> killSwitch = this.sgGeneral
      .add(new BoolSetting.Builder().name("kill-switch").description("Enable auto attack after breaking shield").defaultValue(Boolean.valueOf(true)).build());
   private Player targetPlayer = null;
   private int originalSlot = -1;
   private int tickCounter = 0;
   private ShieldBreaker.ShieldBreakerState state = ShieldBreaker.ShieldBreakerState.IDLE;
   private boolean shieldBroken = false;
   private long lastBreakAttempt = 0L;
   private int cooldownTicks = 0;

   public ShieldBreaker() {
      super(GlazedAddon.pvp, "shield-breaker", "Automatically breaks player shields with axe then switches back to weapon for kill.");
   }

   @Override
   public void onActivate() {
      this.resetState();
      if (this.chatInfo.get()) {
         this.info("Shield Breaker activated - aim at players using shields!", new Object[0]);
      }
   }

   @Override
   public void onDeactivate() {
      this.resetState();
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.level != null && this.mc.gameMode != null) {
         if (!this.mc.player.isUsingItem()) {
            if (this.autoBreak.get()) {
               if (this.cooldownTicks > 0) {
                  this.cooldownTicks--;
                  return;
               }

               switch (this.state) {
                  case IDLE:
                     this.checkForShieldUser();
                     break;
                  case SWITCHING_AXE:
                     this.handleAxeSwitch();
                     break;
                  case BREAKING:
                     this.handleShieldBreak();
                     break;
                  case SWITCHING_BACK:
                     this.handleWeaponSwitch();
                     break;
                  case KILLING:
                     this.handleKillAttack();
               }
            } else {
               this.checkForShieldUser();
            }
         }
      }
   }

   private void checkForShieldUser() {
      if (this.mc.hitResult != null && this.mc.hitResult.getType() == Type.ENTITY) {
         EntityHitResult entityHit = (EntityHitResult)this.mc.hitResult;
         if (!this.onlyPlayers.get() || entityHit.getEntity() instanceof Player) {
            if (entityHit.getEntity() instanceof Player player) {
               if ((double)this.mc.player.distanceTo(player) > this.range.get()) {
                  return;
               }

               if (this.isUsingShield(player)) {
                  this.targetPlayer = player;
                  boolean isAttacking = this.mc.options.keyAttack.isDown();
                  if (!this.autoBreak.get() && isAttacking) {
                     this.originalSlot = InventoryUtils.getSelectedSlot(this.mc.player.getInventory());
                     FindItemResult axeResult = InvUtils.findInHotbar(itemStack -> itemStack.getItem() instanceof AxeItem);
                     if (!axeResult.found()) {
                        if (this.chatInfo.get()) {
                           this.error("No axe found in hotbar!", new Object[0]);
                        }

                        return;
                     }

                     if (this.chatInfo.get()) {
                        this.info("Shield detected! Breaking with axe", new Object[0]);
                     }

                     InvUtils.swap(axeResult.slot(), false);
                     this.mc.gameMode.attack(this.mc.player, player);
                     this.mc.player.swing(InteractionHand.MAIN_HAND);
                     this.tickCounter = 0;
                     this.state = ShieldBreaker.ShieldBreakerState.BREAKING;
                  } else if (this.autoBreak.get()) {
                     if (this.originalSlot == -1) {
                        this.originalSlot = InventoryUtils.getSelectedSlot(this.mc.player.getInventory());
                     }

                     FindItemResult axeResultx = InvUtils.findInHotbar(itemStack -> itemStack.getItem() instanceof AxeItem);
                     if (!axeResultx.found()) {
                        if (this.chatInfo.get()) {
                           this.error("No axe found in hotbar!", new Object[0]);
                        }

                        return;
                     }

                     if (this.chatInfo.get()) {
                        this.info("Shield detected! Breaking with axe", new Object[0]);
                     }

                     InvUtils.swap(axeResultx.slot(), false);
                     this.state = ShieldBreaker.ShieldBreakerState.SWITCHING_AXE;
                     this.tickCounter = 0;
                  }
               }
            }
         }
      }
   }

   private void handleAxeSwitch() {
      this.tickCounter++;
      if (this.tickCounter >= this.axeSwitchDelay.get()) {
         if (!this.shieldBroken) {
            long currentTime = System.currentTimeMillis();
            if (currentTime - this.lastBreakAttempt > 150L) {
               this.mc.gameMode.attack(this.mc.player, this.targetPlayer);
               this.mc.player.swing(InteractionHand.MAIN_HAND);
               this.lastBreakAttempt = currentTime;
               this.shieldBroken = true;
               if (this.chatInfo.get()) {
                  this.info("Shield broken! Switching to weapon...", new Object[0]);
               }
            }
         }

         this.state = ShieldBreaker.ShieldBreakerState.BREAKING;
         this.tickCounter = 0;
      }
   }

   private void handleShieldBreak() {
      this.tickCounter++;
      if (this.shieldBroken) {
         if (!this.autoBreak.get()) {
            if (this.originalSlot != -1) {
               InvUtils.swap(this.originalSlot, false);
               if (this.targetPlayer != null && !this.targetPlayer.isRemoved() && (double)this.mc.player.distanceTo(this.targetPlayer) <= this.range.get()) {
                  this.mc.gameMode.attack(this.mc.player, this.targetPlayer);
                  this.mc.player.swing(InteractionHand.MAIN_HAND);
                  if (this.chatInfo.get()) {
                     this.info("Attacking with original weapon!", new Object[0]);
                  }
               }

               this.resetState();
               return;
            }
         } else {
            if (this.returnToPrevSlot.get()) {
               if (this.originalSlot != -1) {
                  InvUtils.swap(this.originalSlot, false);
               }
            } else {
               int weaponSlotIndex = this.weaponSlot.get() - 1;
               InvUtils.swap(weaponSlotIndex, false);
            }

            this.state = ShieldBreaker.ShieldBreakerState.SWITCHING_BACK;
            this.tickCounter = 0;
         }
      } else if (this.tickCounter >= 3) {
         if (this.chatInfo.get()) {
            this.error("Shield break failed, retrying...", new Object[0]);
         }

         this.state = ShieldBreaker.ShieldBreakerState.IDLE;
         this.tickCounter = 0;
      }
   }

   private void handleWeaponSwitch() {
      this.tickCounter++;
      if (this.tickCounter >= this.weaponSwitchDelay.get()) {
         this.state = ShieldBreaker.ShieldBreakerState.KILLING;
         this.tickCounter = 0;
      }
   }

   private void handleKillAttack() {
      this.tickCounter++;
      if (this.tickCounter >= this.killDelay.get()) {
         if (this.killSwitch.get()) {
            if (this.targetPlayer != null && !this.targetPlayer.isRemoved()) {
               this.mc.gameMode.attack(this.mc.player, this.targetPlayer);
               this.mc.player.swing(InteractionHand.MAIN_HAND);
               if (this.chatInfo.get()) {
                  this.info("Kill attack executed!", new Object[0]);
               }
            }
         } else if (this.chatInfo.get()) {
            this.info("Shield broken - Kill switch disabled", new Object[0]);
         }

         this.resetState();
         this.cooldownTicks = this.cycleCooldown.get();
      }
   }

   private boolean isUsingShield(Player player) {
      if (this.isPlayerBehindTarget(this.mc.player, player)) {
         if (this.chatInfo.get()) {
            this.info("Cannot break shield from behind!", new Object[0]);
         }

         return false;
      } else {
         ItemStack mainHand = player.getMainHandItem();
         if (mainHand.getItem() == Items.SHIELD && player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND) {
            return true;
         } else {
            ItemStack offHand = player.getOffhandItem();
            return offHand.getItem() == Items.SHIELD && player.isUsingItem() && player.getUsedItemHand() == InteractionHand.OFF_HAND;
         }
      }
   }

   private boolean isPlayerBehindTarget(Player source, Player target) {
      double dx = source.getX() - target.getX();
      double dz = source.getZ() - target.getZ();
      double angle = Math.toDegrees(Math.atan2(dz, dx));
      float targetYaw = target.getYRot() % 360.0F;
      if (targetYaw < 0.0F) {
         targetYaw += 360.0F;
      }

      if (angle < 0.0) {
         angle += 360.0;
      }

      double angleDiff = Math.abs(angle - (double)targetYaw);
      return angleDiff < 90.0 || angleDiff > 270.0;
   }

   private void resetState() {
      this.targetPlayer = null;
      this.originalSlot = -1;
      this.tickCounter = 0;
      this.state = ShieldBreaker.ShieldBreakerState.IDLE;
      this.shieldBroken = false;
      this.lastBreakAttempt = 0L;
   }

   @Override
   public String getInfoString() {
      return switch (this.state) {
         case IDLE -> null;
         case SWITCHING_AXE -> "Switching to Axe";
         case BREAKING -> "Breaking Shield";
         case SWITCHING_BACK -> "Switching to Weapon";
         case KILLING -> "Executing Kill";
      };
   }

   private static enum ShieldBreakerState {
      IDLE,
      SWITCHING_AXE,
      BREAKING,
      SWITCHING_BACK,
      KILLING;
   }
}
