package com.nnpg.glazed.utils;

import java.util.function.Predicate;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class GlazedShop {
   private GlazedShop() {
   }

   public static ChestMenu openContainer() {
      if (MeteorClient.mc.player == null) {
         return null;
      } else {
         return MeteorClient.mc.player.containerMenu instanceof ChestMenu handler ? handler : null;
      }
   }

   public static int containerSlotCount(ChestMenu handler) {
      return handler.getRowCount() * 9;
   }

   public static int findItemSlot(ChestMenu handler, Item item) {
      int limit = Math.min(containerSlotCount(handler), handler.slots.size());

      for (int index = 0; index < limit; index++) {
         Slot slot = handler.getSlot(index);
         if (!slot.getItem().isEmpty() && slot.getItem().is(item)) {
            return index;
         }
      }

      return -1;
   }

   public static int findSlot(ChestMenu handler, Predicate<ItemStack> test) {
      int limit = Math.min(containerSlotCount(handler), handler.slots.size());

      for (int index = 0; index < limit; index++) {
         ItemStack stack = handler.getSlot(index).getItem();
         if (!stack.isEmpty() && test.test(stack)) {
            return index;
         }
      }

      return -1;
   }

   public static void spamClick(AbstractContainerMenu handler, int slotIndex, int times) {
      if (MeteorClient.mc.gameMode != null && MeteorClient.mc.player != null) {
         if (slotIndex >= 0) {
            for (int click = 0; click < times; click++) {
               MeteorClient.mc.gameMode.handleContainerInput(handler.containerId, slotIndex, 0, ContainerInput.PICKUP, MeteorClient.mc.player);
            }
         }
      }
   }

   public static boolean isInventoryFull() {
      if (MeteorClient.mc.player == null) {
         return false;
      } else {
         for (int slot = 0; slot < 36; slot++) {
            if (MeteorClient.mc.player.getInventory().getItem(slot).isEmpty()) {
               return false;
            }
         }

         return true;
      }
   }
}
