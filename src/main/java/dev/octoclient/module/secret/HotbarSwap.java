package dev.octoclient.module.secret;

import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class HotbarSwap {
   private int previous = -1;
   private int taken = -1;

   boolean ensure(Minecraft client, Predicate<ItemStack> predicate) {
      LocalPlayer player = client.player;
      if (player == null) {
         return false;
      } else if (predicate.test(player.getMainHandItem())) {
         return true;
      } else {
         int slot = AuraUtil.slotOf(client, predicate);
         if (slot < 0) {
            return false;
         } else {
            if (this.previous < 0) {
               this.previous = player.getInventory().getSelectedSlot();
            }

            this.taken = slot;
            if (player.getInventory().getSelectedSlot() != slot) {
               player.getInventory().setSelectedSlot(slot);
            }

            return true;
         }
      }
   }

   boolean ensure(Minecraft client, Item item) {
      return this.ensure(client, stack -> !stack.isEmpty() && stack.is(item));
   }

   boolean select(Minecraft client, int slot) {
      LocalPlayer player = client.player;
      if (player != null && slot >= 0 && slot <= 8) {
         if (this.previous < 0) {
            this.previous = player.getInventory().getSelectedSlot();
         }

         this.taken = slot;
         if (player.getInventory().getSelectedSlot() != slot) {
            player.getInventory().setSelectedSlot(slot);
         }

         return true;
      } else {
         return false;
      }
   }

   boolean owns(Minecraft client) {
      return this.previous >= 0 && client.player != null && client.player.getInventory().getSelectedSlot() == this.taken;
   }

   void respectManualChoice(Minecraft client) {
      if (this.previous >= 0 && client.player != null && client.player.getInventory().getSelectedSlot() != this.taken) {
         this.previous = -1;
         this.taken = -1;
      }
   }

   void release(Minecraft client, boolean restore) {
      if (restore && this.previous >= 0 && client.player != null) {
         client.player.getInventory().setSelectedSlot(this.previous);
      }

      this.previous = -1;
      this.taken = -1;
   }

   boolean swapped() {
      return this.previous >= 0;
   }
}
