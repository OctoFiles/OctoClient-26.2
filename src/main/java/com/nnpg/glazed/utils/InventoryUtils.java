package com.nnpg.glazed.utils;

import net.minecraft.world.entity.player.Inventory;

public final class InventoryUtils {
   private InventoryUtils() {
   }

   public static int getSelectedSlot(Inventory inv) {
      return inv.getSelectedSlot();
   }

   public static void setSelectedSlot(Inventory inv, int slot) {
      inv.setSelectedSlot(slot);
   }
}
