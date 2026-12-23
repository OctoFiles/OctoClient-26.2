package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class SpawnerDropper extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Integer> delay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("delay")
            .description("Delay between clicks in ticks.")
            .defaultValue(Integer.valueOf(5))
            .min(1)
            .max(20)
            .sliderMax(20)
            .build()
      );
   private final Setting<Boolean> boneOnly = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("bone-only")
            .description("Only drop bones. Stops when arrows are detected in slots 0-44.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> autoReopenInterval = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("auto-reopen-interval")
            .description("Time in minutes to auto-reopen spawner.")
            .defaultValue(Integer.valueOf(10))
            .min(1)
            .max(600)
            .sliderMax(600)
            .build()
      );
   private int tickCounter = 0;
   private int currentStep = 0;
   private int checkDelayCounter = 0;
   private int reopenTimer = 0;
   private BlockPos spawnerPos = null;
   private boolean waitingForInterval = false;
   private static final int CHECK_DELAY = 3;

   public SpawnerDropper() {
      super(GlazedAddon.CATEGORY, "spawner-dropper", "Drops all items from spawners");
   }

   private boolean hasArrowsInInventory(AbstractContainerScreen<?> screen) {
      for (int i = 0; i <= 44; i++) {
         if (!screen.getMenu().getSlot(i).getItem().isEmpty() && screen.getMenu().getSlot(i).getItem().getItem() == Items.ARROW) {
            return true;
         }
      }

      return false;
   }

   private BlockPos findNearbySpawner() {
      if (this.mc.player != null && this.mc.level != null) {
         BlockPos playerPos = this.mc.player.blockPosition();

         for (int x = -6; x <= 6; x++) {
            for (int y = -6; y <= 6; y++) {
               for (int z = -6; z <= 6; z++) {
                  BlockPos pos = playerPos.offset(x, y, z);
                  if (this.mc.level.getBlockState(pos).getBlock() == Blocks.SPAWNER) {
                     return pos;
                  }
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private void openSpawner() {
      if (this.spawnerPos == null) {
         this.spawnerPos = this.findNearbySpawner();
      }

      if (this.spawnerPos != null && this.mc.gameMode != null && this.mc.player != null) {
         BlockHitResult hitResult = new BlockHitResult(Vec3.atCenterOf(this.spawnerPos), Direction.UP, this.spawnerPos, false);
         this.mc.gameMode.useItemOn(this.mc.player, InteractionHand.MAIN_HAND, hitResult);
         this.currentStep = 0;
         this.checkDelayCounter = 0;
         this.tickCounter = 0;
         this.waitingForInterval = false;
      }
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.gameMode != null && this.mc.level != null) {
         if (this.spawnerPos == null) {
            this.spawnerPos = this.findNearbySpawner();
            if (this.spawnerPos != null && this.notifications.get()) {
               this.info("Spawner detected nearby!", new Object[0]);
            }
         }

         this.reopenTimer++;
         int reopenIntervalTicks = this.autoReopenInterval.get() * 60 * 20;
         if (this.waitingForInterval) {
            if (this.reopenTimer >= reopenIntervalTicks) {
               if (this.notifications.get()) {
                  this.info("Interval reached - opening spawner.", new Object[0]);
               }

               this.openSpawner();
               this.reopenTimer = 0;
            }
         } else if (this.mc.gui.screen() instanceof AbstractContainerScreen) {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>)this.mc.gui.screen();
            if (this.boneOnly.get() && this.hasArrowsInInventory(screen)) {
               if (this.notifications.get()) {
                  this.info("Arrows detected - closing spawner and waiting for interval.", new Object[0]);
               }

               this.mc.gui.screen().onClose();
               this.waitingForInterval = true;
               this.reopenTimer = 0;
            } else if (this.currentStep != 2 && this.currentStep != 5) {
               this.tickCounter++;
               if (this.tickCounter >= this.delay.get()) {
                  this.tickCounter = 0;
                  switch (this.currentStep) {
                     case 0:
                        this.mc.gameMode.handleContainerInput(screen.getMenu().containerId, 50, 0, ContainerInput.PICKUP, this.mc.player);
                        this.currentStep = 1;
                        break;
                     case 1:
                        this.mc.gameMode.handleContainerInput(screen.getMenu().containerId, 53, 0, ContainerInput.PICKUP, this.mc.player);
                        this.currentStep = 2;
                        this.checkDelayCounter = 0;
                     case 2:
                     default:
                        break;
                     case 3:
                        this.mc.gameMode.handleContainerInput(screen.getMenu().containerId, 50, 0, ContainerInput.PICKUP, this.mc.player);
                        this.currentStep = 4;
                        break;
                     case 4:
                        this.mc.gameMode.handleContainerInput(screen.getMenu().containerId, 53, 0, ContainerInput.PICKUP, this.mc.player);
                        this.currentStep = 5;
                        this.checkDelayCounter = 0;
                  }
               }
            } else {
               this.checkDelayCounter++;
               if (this.checkDelayCounter >= 3) {
                  if (screen.getMenu().getSlot(0).getItem().isEmpty()) {
                     if (this.notifications.get()) {
                        this.info("All bones dropped - closing and waiting for interval.", new Object[0]);
                     }

                     this.mc.gui.screen().onClose();
                     this.waitingForInterval = true;
                     this.reopenTimer = 0;
                     return;
                  }

                  if (this.currentStep == 2) {
                     this.currentStep = 3;
                  } else if (this.currentStep == 5) {
                     this.currentStep = 0;
                  }

                  this.checkDelayCounter = 0;
               }
            }
         } else {
            if ((this.reopenTimer >= reopenIntervalTicks || this.reopenTimer == 20) && this.spawnerPos != null) {
               this.openSpawner();
               this.reopenTimer = 0;
            }
         }
      }
   }

   @Override
   public void onActivate() {
      this.tickCounter = 0;
      this.currentStep = 0;
      this.checkDelayCounter = 0;
      this.reopenTimer = 0;
      this.spawnerPos = null;
      this.waitingForInterval = false;
      if (this.notifications.get()) {
         this.info("SpawnerDropper activated - will auto-open spawner.", new Object[0]);
      }
   }

   @Override
   public void onDeactivate() {
      this.currentStep = 0;
      this.checkDelayCounter = 0;
      this.reopenTimer = 0;
      this.spawnerPos = null;
      this.waitingForInterval = false;
      if (this.mc.gui.screen() != null) {
         this.mc.gui.setScreen(null);
      }
   }
}
