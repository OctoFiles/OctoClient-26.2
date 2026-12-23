package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.VersionUtil;
import com.nnpg.glazed.utils.GlazedSell;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ItemListSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class EmergencySeller extends Module {
   private final SettingGroup sg = this.settings.getDefaultGroup();
   private final Setting<List<Item>> itemsToSell = this.sg
      .add(new ItemListSetting.Builder().name("items-to-sell").description("Items to sell.").defaultValue(List.of(Items.ELYTRA, Items.NETHERITE_SWORD)).build());
   private final Setting<Boolean> notifications = this.sg
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> sellSlot0 = this.sg
      .add(
         new BoolSetting.Builder()
            .name("sell-hotbar-slot-1")
            .description("Sell Sells any item that occupies slot 1 (leave it ON)")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final List<Integer> targets = new ArrayList<>();
   private final Map<Integer, Integer> retries = new HashMap<>();
   private int index = 0;
   private int ticksSinceCommand = 0;
   private boolean commandSent = false;
   private final int maxRetries = 3;
   private final int timeoutTicks = 30;
   private Item currentItem;

   public EmergencySeller() {
      super(GlazedAddon.CATEGORY, "emergency-seller", "Panic sell selected items.");
   }

   @Override
   public void onActivate() {
      if (this.mc.player != null && this.mc.player.getInventory() != null) {
         this.targets.clear();
         this.retries.clear();
         this.index = 0;
         this.commandSent = false;
         this.ticksSinceCommand = 0;

         for (int i = 0; i < 40; i++) {
            ItemStack stack = this.mc.player.getInventory().getItem(i);
            if (i == 0 && this.sellSlot0.get() && !stack.isEmpty()) {
               this.targets.add(i);
            } else if (i != 0 && !stack.isEmpty() && this.itemsToSell.get().contains(stack.getItem())) {
               this.targets.add(i);
            }
         }

         if (this.targets.isEmpty()) {
            ChatUtils.warning("No items to sell.");
            this.toggle();
         } else if (this.notifications.get()) {
            ChatUtils.info("Found " + this.targets.size() + " items to sell.");
         }
      } else {
         this.toggle();
      }
   }

   @EventHandler
   private void onTick(TickEvent.Post event) {
      if (this.mc.player != null && this.mc.gameMode != null && this.index < this.targets.size()) {
         int slot = this.targets.get(this.index);
         ItemStack stack = this.mc.player.getInventory().getItem(slot);
         this.currentItem = stack.getItem();
         int retry = this.retries.getOrDefault(slot, 0);
         if (!this.commandSent) {
            if (slot != 0 && this.mc.player.containerMenu != null) {
               int realId = this.getSlotId(slot);
               this.mc.gameMode.handleContainerInput(this.mc.player.containerMenu.containerId, realId, 0, ContainerInput.SWAP, this.mc.player);
            }

            VersionUtil.setSelectedSlot(this.mc.player, 0);
            if (this.mc.player.getMainHandItem().is(this.currentItem)) {
               this.ticksSinceCommand++;
               if (this.ticksSinceCommand >= 5) {
                  this.mc.player.connection.sendCommand("ah sell 1b");
                  this.mc.gui.setScreen(null);
                  this.commandSent = true;
                  this.ticksSinceCommand = 0;
               }
            } else {
               this.ticksSinceCommand = 0;
            }
         }

         if (this.commandSent) {
            this.ticksSinceCommand++;
            if (GlazedSell.isDialogOpen()) {
               if (GlazedSell.clickDialogYes()) {
                  if (this.notifications.get()) {
                     ChatUtils.info("Sold " + this.currentItem.getName(ItemStack.EMPTY).getString());
                  }

                  this.nextItem();
               }

               return;
            }

            if (this.mc.gui.screen() instanceof ContainerScreen screen) {
               AbstractContainerMenu handler = screen.getMenu();
               if (this.confirmClick(handler, 15)) {
                  return;
               }

               for (int i = 0; i < handler.slots.size(); i++) {
                  if (this.confirmClick(handler, i)) {
                     return;
                  }
               }
            }

            if (this.ticksSinceCommand > 30) {
               this.retries.put(slot, retry + 1);
               if (retry + 1 >= 3) {
                  if (this.notifications.get()) {
                     ChatUtils.warning("Timeout for item %s.", this.currentItem.getName(ItemStack.EMPTY).getString());
                  }

                  this.nextItem();
               } else {
                  if (this.notifications.get()) {
                     ChatUtils.info("Retrying item", this.currentItem.getName(ItemStack.EMPTY).getString(), retry + 2, 3);
                  }

                  this.commandSent = false;
                  this.ticksSinceCommand = 0;
               }
            }
         }
      } else {
         this.toggle();
      }
   }

   private boolean confirmClick(AbstractContainerMenu handler, int slotId) {
      if (slotId >= handler.slots.size()) {
         return false;
      } else {
         Slot slot = handler.getSlot(slotId);
         if (slot != null && !slot.getItem().isEmpty() && GlazedSell.isConfirmButton(slot.getItem())) {
            this.mc.gameMode.handleContainerInput(handler.containerId, slot.index, 0, ContainerInput.PICKUP, this.mc.player);
            if (this.notifications.get()) {
               ChatUtils.info("Sold " + this.currentItem.getName(ItemStack.EMPTY).getString());
            }

            this.nextItem();
            return true;
         } else {
            return false;
         }
      }
   }

   private void nextItem() {
      this.index++;
      this.commandSent = false;
      this.ticksSinceCommand = 0;
   }

   private boolean isGreenGlass(ItemStack stack) {
      return stack.getItem() == Items.STAINED_GLASS_PANE.lime() || stack.getItem() == Items.STAINED_GLASS_PANE.green();
   }

   private int getSlotId(int invIndex) {
      if (this.mc.player.containerMenu != null) {
         for (Slot slot : this.mc.player.containerMenu.slots) {
            if (slot.container == this.mc.player.getInventory() && slot.getContainerSlot() == invIndex) {
               return slot.index;
            }
         }
      }

      return invIndex;
   }

   @Override
   public void onDeactivate() {
      this.targets.clear();
      this.retries.clear();
      this.index = 0;
      this.commandSent = false;
      this.ticksSinceCommand = 0;
      this.currentItem = null;
   }
}
