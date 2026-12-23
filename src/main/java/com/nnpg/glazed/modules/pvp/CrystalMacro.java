package com.nnpg.glazed.modules.pvp;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.glazed.BlockUtil;
import java.util.Random;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;

public class CrystalMacro extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgObsidian = this.settings.createGroup("Obsidian");
   private final SettingGroup sgStopOnKill = this.settings.createGroup("Stop On Kill");
   private final Setting<Double> placeDelay = this.sgGeneral
      .add(
         new DoubleSetting.Builder()
            .name("place-delay")
            .description("Ticks between placing crystals.")
            .defaultValue(0.0)
            .min(0.0)
            .max(20.0)
            .sliderRange(0.0, 20.0)
            .build()
      );
   private final Setting<Double> minCps = this.sgGeneral
      .add(
         new DoubleSetting.Builder().name("min-cps").description("Slowest breaking speed.").defaultValue(8.0).min(1.0).max(20.0).sliderRange(1.0, 20.0).build()
      );
   private final Setting<Double> maxCps = this.sgGeneral
      .add(
         new DoubleSetting.Builder()
            .name("max-cps")
            .description("Fastest breaking speed.")
            .defaultValue(12.0)
            .min(1.0)
            .max(20.0)
            .sliderRange(1.0, 20.0)
            .build()
      );
   private final Setting<Boolean> placeObsidian = this.sgObsidian
      .add(
         new BoolSetting.Builder()
            .name("place-obsidian")
            .description("Puts obsidian down first when you aim at something that isn't obsidian or bedrock.")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Double> obsidianSwitchDelay = this.sgObsidian
      .add(
         new DoubleSetting.Builder()
            .name("switch-delay")
            .description("Ticks to wait after swapping to obsidian before placing it.")
            .defaultValue(0.0)
            .min(0.0)
            .max(20.0)
            .sliderRange(0.0, 20.0)
            .visible(this.placeObsidian::get)
            .build()
      );
   private final Setting<Double> obsidianCooldown = this.sgObsidian
      .add(
         new DoubleSetting.Builder()
            .name("place-cooldown")
            .description("Seconds before it's allowed to place obsidian again.")
            .defaultValue(1.0)
            .min(0.0)
            .max(10.0)
            .sliderRange(0.0, 10.0)
            .visible(this.placeObsidian::get)
            .build()
      );
   private final Setting<Boolean> stopOnKill = this.sgStopOnKill
      .add(
         new BoolSetting.Builder()
            .name("stop-on-kill")
            .description("Pause when someone dies nearby so you don't blow their loot up.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Double> stopTime = this.sgStopOnKill
      .add(
         new DoubleSetting.Builder()
            .name("stop-time")
            .description("Seconds to stay paused.")
            .defaultValue(3.0)
            .min(0.0)
            .max(15.0)
            .sliderRange(0.0, 15.0)
            .visible(this.stopOnKill::get)
            .build()
      );
   private final Setting<Double> stopRange = this.sgStopOnKill
      .add(
         new DoubleSetting.Builder()
            .name("stop-range")
            .description("How close the death has to be to count.")
            .defaultValue(18.0)
            .min(4.0)
            .max(48.0)
            .sliderRange(4.0, 48.0)
            .visible(this.stopOnKill::get)
            .build()
      );
   private static final double LOOT_RADIUS = 10.0;
   private final Random random = new Random();
   private int placeDelayCounter;
   private int breakDelayCounter;
   private int switchDelayCounter;
   private int cooldownCounter;
   private int nextBreakDelay;
   private boolean placingObsidian;
   private BlockHitResult pendingObsidian;
   private boolean useWasHeld;
   private long pausedUntil;

   public CrystalMacro() {
      super(GlazedAddon.pvp, "crystal-macro", "Places and breaks crystals while you hold right click.");
   }

   @Override
   public void onActivate() {
      this.reset();
      this.rollBreakDelay();
   }

   @Override
   public void onDeactivate() {
      this.reset();
   }

   private void reset() {
      this.placeDelayCounter = 0;
      this.breakDelayCounter = 0;
      this.switchDelayCounter = 0;
      this.cooldownCounter = 0;
      this.placingObsidian = false;
      this.pendingObsidian = null;
      this.useWasHeld = false;
      this.pausedUntil = 0L;
   }

   private void rollBreakDelay() {
      double min = this.minCps.get();
      double max = this.maxCps.get();
      if (min > max) {
         double swap = min;
         min = max;
         max = swap;
      }

      double cps = min + (max - min) * this.random.nextDouble();
      this.nextBreakDelay = Math.max(1, (int)(20.0 / cps));
   }

   @EventHandler
   private void onPacket(PacketEvent.Receive event) {
      if (this.stopOnKill.get()) {
         if (event.packet instanceof ClientboundEntityEventPacket packet) {
            if (packet.getEventId() == 3) {
               if (this.mc.level != null && this.mc.player != null) {
                  Entity dead = packet.getEntity(this.mc.level);
                  if (dead != null && dead != this.mc.player) {
                     if (!((double)dead.distanceTo(this.mc.player) > this.stopRange.get())) {
                        this.pausedUntil = System.currentTimeMillis() + (long)(this.stopTime.get() * 1000.0);
                     }
                  }
               }
            }
         }
      }
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.gui.screen() == null) {
         this.tickCounters();
         if (!this.stopOnKill.get() || System.currentTimeMillis() >= this.pausedUntil) {
            if (!this.mc.player.isUsingItem()) {
               boolean useHeld = this.mc.options.keyUse.isDown();
               if (!useHeld) {
                  this.useWasHeld = false;
                  this.cooldownCounter = 0;
               } else {
                  if (!this.useWasHeld) {
                     this.useWasHeld = true;
                     this.cooldownCounter = 0;
                  }

                  if (this.placingObsidian && this.switchDelayCounter <= 0 && this.pendingObsidian != null) {
                     this.finishObsidian();
                  } else if (this.mc.player.getMainHandItem().is(Items.END_CRYSTAL)) {
                     HitResult target = this.mc.hitResult;
                     if (target instanceof BlockHitResult blockHit) {
                        this.onBlock(blockHit);
                     } else if (target instanceof EntityHitResult entityHit) {
                        this.onEntity(entityHit);
                     }
                  }
               }
            }
         }
      }
   }

   private void tickCounters() {
      if (this.placeDelayCounter > 0) {
         this.placeDelayCounter--;
      }

      if (this.breakDelayCounter > 0) {
         this.breakDelayCounter--;
      }

      if (this.switchDelayCounter > 0) {
         this.switchDelayCounter--;
      }

      if (this.cooldownCounter > 0) {
         this.cooldownCounter--;
      }
   }

   private void onBlock(BlockHitResult blockHit) {
      if (blockHit.getType() == Type.BLOCK) {
         if (this.placeDelayCounter <= 0 && !this.placingObsidian) {
            BlockPos pos = blockHit.getBlockPos();
            boolean solidEnough = BlockUtil.isBlockAtPosition(pos, Blocks.OBSIDIAN) || BlockUtil.isBlockAtPosition(pos, Blocks.BEDROCK);
            if (!solidEnough) {
               if (this.placeObsidian.get() && this.cooldownCounter <= 0) {
                  this.startObsidian(blockHit);
               }
            } else if (this.canPlaceCrystal(pos)) {
               if (!this.lootNearby(pos.above())) {
                  BlockUtil.interactWithBlock(blockHit, true);
                  this.placeDelayCounter = this.placeDelay.get().intValue();
               }
            }
         }
      }
   }

   private void startObsidian(BlockHitResult blockHit) {
      if (this.mc.player != null && this.mc.level != null) {
         int slot = this.hotbarSlot(Items.OBSIDIAN);
         if (slot != -1) {
            this.mc.player.getInventory().setSelectedSlot(slot);
            this.placingObsidian = true;
            this.pendingObsidian = blockHit;
            this.switchDelayCounter = this.obsidianSwitchDelay.get().intValue();
         }
      }
   }

   private void finishObsidian() {
      if (this.pendingObsidian == null) {
         this.placingObsidian = false;
      } else {
         BlockUtil.interactWithBlock(this.pendingObsidian, true);
         int crystal = this.hotbarSlot(Items.END_CRYSTAL);
         if (crystal != -1) {
            this.mc.player.getInventory().setSelectedSlot(crystal);
         }

         BlockPos pos = this.pendingObsidian.getBlockPos();
         if (this.canPlaceCrystal(pos) && !this.lootNearby(pos.above())) {
            BlockUtil.interactWithBlock(this.pendingObsidian, true);
            this.placeDelayCounter = this.placeDelay.get().intValue();
         }

         this.cooldownCounter = (int)(this.obsidianCooldown.get() * 20.0);
         this.placingObsidian = false;
         this.pendingObsidian = null;
      }
   }

   private void onEntity(EntityHitResult entityHit) {
      if (this.breakDelayCounter <= 0 && !this.placingObsidian) {
         if (this.mc.player != null && this.mc.gameMode != null) {
            Entity entity = entityHit.getEntity();
            if (entity != null && !entity.isRemoved() && entity.isAlive()) {
               if (entity instanceof EndCrystal || entity instanceof Slime) {
                  if (!this.lootNearby(entity.blockPosition())) {
                     this.mc.gameMode.attack(this.mc.player, entity);
                     this.mc.player.swing(InteractionHand.MAIN_HAND);
                     this.breakDelayCounter = this.nextBreakDelay;
                     this.rollBreakDelay();
                  }
               }
            }
         }
      }
   }

   private boolean canPlaceCrystal(BlockPos pos) {
      if (this.mc.level == null) {
         return false;
      } else {
         BlockPos above = pos.above();
         if (!this.mc.level.isEmptyBlock(above)) {
            return false;
         } else {
            int x = above.getX();
            int y = above.getY();
            int z = above.getZ();
            return this.mc.level.getEntities(null, new AABB((double)x, (double)y, (double)z, (double)x + 1.0, (double)y + 2.0, (double)z + 1.0)).isEmpty();
         }
      }
   }

   private boolean lootNearby(BlockPos pos) {
      if (this.mc.level != null && pos != null) {
         AABB area = new AABB(
            (double)pos.getX() - 10.0,
            (double)pos.getY() - 10.0,
            (double)pos.getZ() - 10.0,
            (double)pos.getX() + 10.0,
            (double)pos.getY() + 10.0,
            (double)pos.getZ() + 10.0
         );

         for (Entity entity : this.mc.level.getEntities(null, area)) {
            if (entity instanceof ItemEntity) {
               ItemEntity item = (ItemEntity)entity;
               ItemStack stack = item.getItem();
               if (!stack.isEmpty()) {
                  if (stack.is(Items.ELYTRA)) {
                     return true;
                  }

                  if (stack.is(ItemTags.SWORDS)) {
                     return true;
                  }

                  if (stack.is(ItemTags.HEAD_ARMOR) || stack.is(ItemTags.CHEST_ARMOR) || stack.is(ItemTags.LEG_ARMOR) || stack.is(ItemTags.FOOT_ARMOR)) {
                     return true;
                  }
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private int hotbarSlot(Item item) {
      if (this.mc.player == null) {
         return -1;
      } else {
         for (int i = 0; i < 9; i++) {
            if (this.mc.player.getInventory().getItem(i).is(item)) {
               return i;
            }
         }

         return -1;
      }
   }
}
