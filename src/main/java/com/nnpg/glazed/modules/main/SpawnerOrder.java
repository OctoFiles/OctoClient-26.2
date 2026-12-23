package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.GlazedSell;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SpawnerBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class SpawnerOrder extends Module {
   private SpawnerOrder.State currentState = SpawnerOrder.State.INVENTORY_CHECK;
   private int tickCounter = 0;
   private int waitCounter = 0;
   private BlockPos targetSpawner = null;
   private final List<BlockPos> spawners = new ArrayList<>();
   private int spawnerIndex = 0;
   private int itemIndex = 0;
   private final List<String> itemsToSellReference = Arrays.asList("bones", "arrows");
   private int currentSpawnerPageCounter = 0;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<String> dropDelayMinutes = this.sgGeneral
      .add(new StringSetting.Builder().name("drop-delay-minutes").description("Minutes between cycles.").defaultValue("5").build());
   private final Setting<Integer> actionDelaySetting = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("action-delay-ticks")
            .description("Delay between each action.")
            .defaultValue(Integer.valueOf(20))
            .min(1)
            .max(200)
            .build()
      );
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show notifications").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Integer> spawnerPagesToProcess = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("spawner-pages-to-process")
            .description("Number of pages to proces.")
            .defaultValue(Integer.valueOf(1))
            .min(1)
            .max(10)
            .build()
      );
   private long lastDropTime = 0L;

   public SpawnerOrder() {
      super(GlazedAddon.CATEGORY, "spawner-order", "Order All Spawner Loot.");
   }

   private boolean isGreenGlass(ItemStack stack) {
      return stack.getItem() == Items.STAINED_GLASS_PANE.lime() || stack.getItem() == Items.STAINED_GLASS_PANE.green();
   }

   private int getDropDelayMinutes() {
      try {
         return Integer.parseInt(this.dropDelayMinutes.get());
      } catch (NumberFormatException var2) {
         return 5;
      }
   }

   private List<String> getAvailableItemsToSell() {
      List<String> availableItems = new ArrayList<>();
      boolean hasBones = false;
      boolean hasArrows = false;

      for (int i = 0; i < this.mc.player.getInventory().getContainerSize(); i++) {
         ItemStack stack = this.mc.player.getInventory().getItem(i);
         if (!stack.isEmpty()) {
            String itemName = stack.getHoverName().getString().toLowerCase();
            if (itemName.contains("bone")) {
               hasBones = true;
            }

            if (itemName.contains("arrow")) {
               hasArrows = true;
            }
         }
      }

      if (hasBones) {
         availableItems.add("bones");
      }

      if (hasArrows) {
         availableItems.add("arrows");
      }

      return availableItems;
   }

   @Override
   public void onActivate() {
      this.currentState = SpawnerOrder.State.INVENTORY_CHECK;
      this.tickCounter = 0;
      this.lastDropTime = System.currentTimeMillis();
      this.spawners.clear();
      this.spawnerIndex = 0;
      this.itemIndex = 0;
      this.targetSpawner = null;
      this.currentSpawnerPageCounter = 0;
      if (this.notifications.get()) {
         ChatUtils.info("SpawnerOrder activated");
      }
   }

   @Override
   public void onDeactivate() {
      if (this.mc.gui.screen() != null) {
         this.mc.player.closeContainer();
      }

      this.mc.player.setXRot(0.0F);
      if (this.notifications.get()) {
         ChatUtils.info("SpawnerOrder deactivated");
      }
   }

   @EventHandler
   private void onTick(TickEvent.Post event) {
      if (this.mc.player != null && this.mc.level != null && this.mc.gameMode != null) {
         this.tickCounter++;
         this.waitCounter++;
         if (this.tickCounter >= this.actionDelaySetting.get()
            && this.hasItemsToSell()
            && this.currentState != SpawnerOrder.State.ORDER_COMMAND
            && this.currentState != SpawnerOrder.State.OPENING_ORDER
            && this.currentState != SpawnerOrder.State.CLICKING_SLOT0
            && this.currentState != SpawnerOrder.State.DEPOSITING_ITEMS
            && this.currentState != SpawnerOrder.State.WAITING_CONFIRM_GUI
            && this.currentState != SpawnerOrder.State.CONFIRMING_SALE
            && this.currentState != SpawnerOrder.State.CLOSING_ORDER) {
            if (this.notifications.get()) {
               ChatUtils.info("");
            }

            this.currentState = SpawnerOrder.State.ORDER_COMMAND;
            this.itemIndex = 0;
            this.tickCounter = 0;
         } else if (this.shouldStartNewCycle()) {
            this.startNewCycle();
         } else {
            if (this.tickCounter >= this.actionDelaySetting.get()) {
               this.executeCurrentState();
               this.tickCounter = 0;
            }
         }
      }
   }

   private boolean shouldStartNewCycle() {
      if (this.currentState != SpawnerOrder.State.WAITING_CYCLE) {
         return false;
      } else {
         long currentTime = System.currentTimeMillis();
         long timeSinceLastDrop = currentTime - this.lastDropTime;
         long dropInterval = (long)(this.getDropDelayMinutes() * 60) * 1000L;
         return timeSinceLastDrop >= dropInterval;
      }
   }

   private void startNewCycle() {
      this.currentState = SpawnerOrder.State.INVENTORY_CHECK;
      this.tickCounter = 0;
      this.waitCounter = 0;
      this.spawners.clear();
      this.spawnerIndex = 0;
      this.itemIndex = 0;
      this.targetSpawner = null;
      this.lastDropTime = System.currentTimeMillis();
      this.currentSpawnerPageCounter = 0;
      if (this.notifications.get()) {
         ChatUtils.info("Starting new spawner cycle...");
      }
   }

   private void executeCurrentState() {
      switch (this.currentState) {
         case INVENTORY_CHECK:
            this.handleInventoryCheck();
            break;
         case SCANNING:
            this.handleScanning();
            break;
         case MOVING:
            this.handleMoving();
            break;
         case OPENING:
            this.handleOpening();
            break;
         case DROPPING:
            this.handleDropping();
            break;
         case WAITING_CLOSE:
            this.handleWaitingClose();
            break;
         case CLOSING_GUI:
            this.handleClosingGui();
            break;
         case ORDER_COMMAND:
            this.handleOrderCommand();
            break;
         case OPENING_ORDER:
            this.handleOpeningOrder();
            break;
         case CLICKING_SLOT0:
            this.handleClickingSlot0();
            break;
         case DEPOSITING_ITEMS:
            this.handleDepositingItems();
            break;
         case WAITING_CONFIRM_GUI:
            this.handleWaitingConfirmGui();
            break;
         case CONFIRMING_SALE:
            this.handleConfirmingSale();
            break;
         case CLOSING_ORDER:
            this.handleClosingOrder();
            break;
         case WAITING_CYCLE:
            this.handleWaitingCycle();
      }
   }

   private void handleInventoryCheck() {
      if (this.hasItemsToSell()) {
         this.currentState = SpawnerOrder.State.ORDER_COMMAND;
         if (this.notifications.get()) {
            ChatUtils.info("");
         }
      } else {
         this.currentState = SpawnerOrder.State.SCANNING;
         if (this.notifications.get()) {
            ChatUtils.info("");
         }
      }
   }

   private boolean hasItemsToSell() {
      for (int i = 0; i < this.mc.player.getInventory().getContainerSize(); i++) {
         ItemStack stack = this.mc.player.getInventory().getItem(i);
         if (!stack.isEmpty()) {
            String itemName = stack.getHoverName().getString().toLowerCase();
            if (itemName.contains("bone") || itemName.contains("arrow")) {
               return true;
            }
         }
      }

      return false;
   }

   private void handleScanning() {
      this.scanForSpawners();
      if (this.spawners.isEmpty()) {
         if (this.notifications.get()) {
            ChatUtils.error("No spawners found.");
         }

         if (this.hasItemsToSell()) {
            this.currentState = SpawnerOrder.State.ORDER_COMMAND;
         } else {
            this.currentState = SpawnerOrder.State.WAITING_CYCLE;
         }
      } else {
         this.targetSpawner = this.spawners.get(0);
         this.spawnerIndex = 0;
         this.currentState = SpawnerOrder.State.MOVING;
         if (this.notifications.get()) {
            ChatUtils.info("");
         }
      }
   }

   private void handleMoving() {
      if (this.targetSpawner == null) {
         this.currentState = SpawnerOrder.State.SCANNING;
      } else {
         double distance = this.mc.player.position().distanceTo(Vec3.atCenterOf(this.targetSpawner));
         if (distance <= 4.5) {
            this.currentState = SpawnerOrder.State.OPENING;
            if (this.notifications.get()) {
               ChatUtils.info("");
            }
         }
      }
   }

   private void handleOpening() {
      if (this.mc.gui.screen() instanceof ContainerScreen) {
         this.currentState = SpawnerOrder.State.DROPPING;
         this.currentSpawnerPageCounter = 0;
         if (this.notifications.get()) {
            ChatUtils.info("");
         }
      } else {
         if (this.targetSpawner != null) {
            this.interactWithBlock(this.targetSpawner);
         }
      }
   }

   private void handleDropping() {
      if (this.mc.gui.screen() instanceof ContainerScreen screen) {
         this.mc.player.setXRot(90.0F);
         AbstractContainerMenu handler = screen.getMenu();
         if (handler.slots.size() > 50) {
            this.mc.gameMode.handleContainerInput(handler.containerId, 50, 0, ContainerInput.PICKUP, this.mc.player);
            this.currentSpawnerPageCounter++;
            if (this.notifications.get()) {
               ChatUtils.info("");
            }

            if (this.currentSpawnerPageCounter < this.spawnerPagesToProcess.get()) {
               if (handler.slots.size() > 53) {
                  this.mc.gameMode.handleContainerInput(handler.containerId, 53, 0, ContainerInput.PICKUP, this.mc.player);
                  if (this.notifications.get()) {
                     ChatUtils.info("");
                  }

                  this.currentState = SpawnerOrder.State.DROPPING;
                  this.waitCounter = 0;
               } else {
                  if (this.notifications.get()) {
                     ChatUtils.warning("");
                  }

                  this.currentState = SpawnerOrder.State.CLOSING_GUI;
                  this.waitCounter = 0;
               }
            } else {
               if (this.notifications.get()) {
                  ChatUtils.info("");
               }

               this.currentState = SpawnerOrder.State.WAITING_CLOSE;
               this.waitCounter = 0;
            }
         } else {
            if (this.notifications.get()) {
               ChatUtils.warning("");
            }

            this.currentState = SpawnerOrder.State.CLOSING_GUI;
            this.waitCounter = 0;
         }
      } else {
         this.currentState = SpawnerOrder.State.OPENING;
      }
   }

   private void handleWaitingClose() {
      if (this.waitCounter >= 10) {
         this.currentState = SpawnerOrder.State.CLOSING_GUI;
      }
   }

   private void handleClosingGui() {
      if (this.mc.gui.screen() != null) {
         this.mc.player.closeContainer();
      }

      this.mc.player.setXRot(0.0F);
      this.spawnerIndex++;
      if (this.spawnerIndex < this.spawners.size()) {
         this.targetSpawner = this.spawners.get(this.spawnerIndex);
         this.currentState = SpawnerOrder.State.MOVING;
         this.waitCounter = 0;
         if (this.notifications.get()) {
            ChatUtils.info("");
         }
      } else {
         this.currentState = SpawnerOrder.State.ORDER_COMMAND;
         this.waitCounter = 0;
         if (this.notifications.get()) {
            ChatUtils.info("");
         }
      }
   }

   private void handleOrderCommand() {
      List<String> currentItemsToSell = this.getAvailableItemsToSell();
      if (this.itemIndex >= currentItemsToSell.size()) {
         if (this.hasItemsToSell()) {
            this.itemIndex = 0;
            ChatUtils.info("");
         } else {
            this.currentState = SpawnerOrder.State.WAITING_CYCLE;
            if (this.notifications.get()) {
               ChatUtils.info("Cycle completed! Next cycle in " + this.dropDelayMinutes.get() + " minutes");
            }
         }
      } else {
         GlazedSell.openSell();
         this.currentState = SpawnerOrder.State.OPENING_ORDER;
         this.waitCounter = 0;
         if (this.notifications.get()) {
            ChatUtils.info("");
         }
      }
   }

   private void handleOpeningOrder() {
      if (this.mc.gui.screen() instanceof ContainerScreen) {
         this.currentState = SpawnerOrder.State.CLICKING_SLOT0;
         if (this.notifications.get()) {
            ChatUtils.info("");
         }
      }
   }

   private void handleClickingSlot0() {
      if (this.mc.gui.screen() instanceof ContainerScreen screen) {
         AbstractContainerMenu handler = screen.getMenu();
         if (handler instanceof ChestMenu container) {
            if (GlazedSell.clickConfirm(container)) {
               return;
            }

            if (GlazedSell.depositNext(container)) {
               return;
            }
         }

         if (handler.slots.size() > 0) {
            this.mc.gameMode.handleContainerInput(handler.containerId, 0, 0, ContainerInput.PICKUP, this.mc.player);
            this.currentState = SpawnerOrder.State.DEPOSITING_ITEMS;
            this.waitCounter = 0;
            if (this.notifications.get()) {
               ChatUtils.info("");
            }
         }
      } else {
         this.currentState = SpawnerOrder.State.ORDER_COMMAND;
      }
   }

   private void handleDepositingItems() {
      if (this.mc.gui.screen() instanceof ContainerScreen screen) {
         AbstractContainerMenu var10 = screen.getMenu();
         List<String> currentItemsToSell = this.getAvailableItemsToSell();
         String item = currentItemsToSell.get(this.itemIndex);
         String itemSingular = item.replace("s", "");
         boolean depositedItems = false;
         int itemsDeposited = 0;

         for (int i = 0; i < var10.slots.size(); i++) {
            Slot slot = var10.slots.get(i);
            if (slot.container == this.mc.player.getInventory()
               && !slot.getItem().isEmpty()
               && slot.getItem().getHoverName().getString().toLowerCase().contains(itemSingular)) {
               this.mc.gameMode.handleContainerInput(var10.containerId, i, 0, ContainerInput.QUICK_MOVE, this.mc.player);
               depositedItems = true;
               itemsDeposited++;
            }
         }

         if (depositedItems) {
            if (this.notifications.get()) {
               ChatUtils.info("");
            }

            this.mc.player.closeContainer();
            this.currentState = SpawnerOrder.State.WAITING_CONFIRM_GUI;
            this.waitCounter = 0;
         } else if (this.waitCounter > 40) {
            if (this.notifications.get()) {
               ChatUtils.info("");
            }

            this.mc.player.closeContainer();
            this.currentState = SpawnerOrder.State.WAITING_CONFIRM_GUI;
            this.waitCounter = 0;
         }
      } else {
         if (this.waitCounter > 20) {
            this.currentState = SpawnerOrder.State.WAITING_CONFIRM_GUI;
         }
      }
   }

   private void handleWaitingConfirmGui() {
      if (this.mc.gui.screen() instanceof ContainerScreen screen) {
         AbstractContainerMenu handler = screen.getMenu();
         if (handler.slots.size() > 15) {
            ItemStack stack = handler.getSlot(15).getItem();
            if (this.isGreenGlass(stack)) {
               this.currentState = SpawnerOrder.State.CONFIRMING_SALE;
               if (this.notifications.get()) {
                  ChatUtils.info("");
               }

               return;
            }
         }
      }

      if (this.waitCounter > 100) {
         if (this.notifications.get()) {
            ChatUtils.info("");
         }

         this.currentState = SpawnerOrder.State.CLOSING_ORDER;
      }
   }

   private void handleConfirmingSale() {
      if (this.mc.gui.screen() instanceof ContainerScreen screen) {
         AbstractContainerMenu handler = screen.getMenu();
         if (handler.slots.size() > 15) {
            ItemStack stack = handler.getSlot(15).getItem();
            if (this.isGreenGlass(stack)) {
               this.mc.gameMode.handleContainerInput(handler.containerId, 15, 0, ContainerInput.PICKUP, this.mc.player);
               if (this.notifications.get()) {
                  ChatUtils.info("");
               }

               this.currentState = SpawnerOrder.State.CLOSING_ORDER;
               this.waitCounter = 0;
               return;
            }
         }

         if (this.notifications.get()) {
            ChatUtils.warning("");
         }

         this.currentState = SpawnerOrder.State.CLOSING_ORDER;
      } else {
         this.currentState = SpawnerOrder.State.CLOSING_ORDER;
      }
   }

   private void handleClosingOrder() {
      if (this.mc.gui.screen() != null) {
         this.mc.player.closeContainer();
      }

      List<String> currentItemsToSell = this.getAvailableItemsToSell();
      if (this.itemIndex < currentItemsToSell.size()) {
         String completedItem = currentItemsToSell.get(this.itemIndex);
         ChatUtils.info("");
      }

      this.itemIndex++;
      if (this.itemIndex < currentItemsToSell.size()) {
         this.currentState = SpawnerOrder.State.ORDER_COMMAND;
         if (this.notifications.get()) {
            ChatUtils.info("");
         }
      } else if (this.hasItemsToSell()) {
         this.itemIndex = 0;
         this.currentState = SpawnerOrder.State.ORDER_COMMAND;
         if (this.notifications.get()) {
            ChatUtils.info("");
         }
      } else {
         this.currentState = SpawnerOrder.State.WAITING_CYCLE;
         if (this.notifications.get()) {
            ChatUtils.info("Cycle completed! Next cycle in " + this.dropDelayMinutes.get() + " minutes");
         }

         if (this.mc.gui.screen() != null) {
            this.mc.player.closeContainer();
            this.mc.player.closeContainer();
            if (this.notifications.get()) {
               ChatUtils.info("");
            }
         }
      }
   }

   private void handleWaitingCycle() {
      if (this.mc.gui.screen() != null) {
         this.mc.player.closeContainer();
         this.mc.player.closeContainer();
         if (this.notifications.get()) {
            ChatUtils.info("");
         }
      }
   }

   private void scanForSpawners() {
      this.spawners.clear();
      BlockPos playerPos = this.mc.player.blockPosition();
      int radius = 5;

      for (int x = -radius; x <= radius; x++) {
         for (int y = -radius; y <= radius; y++) {
            for (int z = -radius; z <= radius; z++) {
               BlockPos pos = playerPos.offset(x, y, z);
               Block block = this.mc.level.getBlockState(pos).getBlock();
               if (block instanceof SpawnerBlock) {
                  this.spawners.add(pos);
               }
            }
         }
      }
   }

   private void interactWithBlock(BlockPos pos) {
      try {
         BlockHitResult hitResult = new BlockHitResult(Vec3.atCenterOf(pos), this.mc.player.getDirection().getOpposite(), pos, false);
         this.mc.gameMode.useItemOn(this.mc.player, InteractionHand.MAIN_HAND, hitResult);
      } catch (Exception var3) {
      }
   }

   @Override
   public String getInfoString() {
      if (!this.isActive()) {
         return null;
      } else {
         long timeRemainingSeconds = ((long)(this.getDropDelayMinutes() * 60) * 1000L - (System.currentTimeMillis() - this.lastDropTime)) / 1000L;
         if (timeRemainingSeconds < 0L) {
            timeRemainingSeconds = 0L;
         }

         String spawnerInfo = "";
         if (this.currentState == SpawnerOrder.State.DROPPING
            || this.currentState == SpawnerOrder.State.OPENING
            || this.currentState == SpawnerOrder.State.MOVING
            || this.currentState == SpawnerOrder.State.WAITING_CLOSE) {
            spawnerInfo = " | Spawner Page: " + this.currentSpawnerPageCounter + "/" + this.spawnerPagesToProcess.get();
         }

         return this.currentState.name().replace("_", " ") + spawnerInfo + " | Next cycle in: " + timeRemainingSeconds + "s";
      }
   }

   private static enum State {
      INVENTORY_CHECK,
      SCANNING,
      MOVING,
      OPENING,
      DROPPING,
      WAITING_CLOSE,
      CLOSING_GUI,
      ORDER_COMMAND,
      OPENING_ORDER,
      CLICKING_SLOT0,
      DEPOSITING_ITEMS,
      WAITING_CONFIRM_GUI,
      CONFIRMING_SALE,
      CLOSING_ORDER,
      WAITING_CYCLE;
   }
}
