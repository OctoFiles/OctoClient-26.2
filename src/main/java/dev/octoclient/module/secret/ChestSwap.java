package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ModeSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ChestSwap extends Module {
   private final ModeSetting chestplate = new ModeSetting(
      "chestplate", "Which type of chestplate to swap to.", "PreferNetherite", List.of("Diamond", "Netherite", "PreferDiamond", "PreferNetherite")
   );
   private final BooleanSetting stayOn = new BooleanSetting("stay-on", "Stays on and activates when you turn it off.", false);
   private final BooleanSetting closeInventory = new BooleanSetting("close-inventory", "Sends inventory close after swap.", true);
   private static final int CHEST_MENU_SLOT = 6;

   public ChestSwap() {
      super("ChestSwap", "Automatically swaps between a chestplate and an elytra.", 'E');
      this.addSetting(this.chestplate);
      this.addSetting(this.stayOn);
      this.addSetting(this.closeInventory);
   }

   @Override
   protected void onEnable() {
      this.swap();
      if (!this.stayOn.isEnabled()) {
         this.setEnabled(false);
      }
   }

   @Override
   protected void onDisable() {
      if (this.stayOn.isEnabled()) {
         this.swap();
      }
   }

   public void swap() {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null) {
         ItemStack current = client.player.getItemBySlot(EquipmentSlot.CHEST);
         if (current.has(DataComponents.GLIDER)) {
            this.equipChestplate(client);
         } else if (current.has(DataComponents.EQUIPPABLE)
            && current.get(DataComponents.EQUIPPABLE) != null
            && current.get(DataComponents.EQUIPPABLE).slot() == EquipmentSlot.CHEST) {
            this.equipElytra(client);
         } else if (!this.equipChestplate(client)) {
            this.equipElytra(client);
         }
      }
   }

   private boolean equipChestplate(Minecraft client) {
      int bestSlot = -1;
      boolean breakLoop = false;
      NonNullList<ItemStack> items = client.player.getInventory().getNonEquipmentItems();

      for (int i = 0; i < items.size(); i++) {
         Item item = items.get(i).getItem();
         String var7 = this.chestplate.getValue();
         switch (var7) {
            case "Diamond":
               if (item == Items.DIAMOND_CHESTPLATE) {
                  bestSlot = i;
                  breakLoop = true;
               }
               break;
            case "Netherite":
               if (item == Items.NETHERITE_CHESTPLATE) {
                  bestSlot = i;
                  breakLoop = true;
               }
               break;
            case "PreferDiamond":
               if (item == Items.DIAMOND_CHESTPLATE) {
                  bestSlot = i;
                  breakLoop = true;
               } else if (item == Items.NETHERITE_CHESTPLATE) {
                  bestSlot = i;
               }
               break;
            case "PreferNetherite":
               if (item == Items.DIAMOND_CHESTPLATE) {
                  bestSlot = i;
               } else if (item == Items.NETHERITE_CHESTPLATE) {
                  bestSlot = i;
                  breakLoop = true;
               }
         }

         if (breakLoop) {
            break;
         }
      }

      if (bestSlot == -1) {
         return false;
      } else {
         this.equip(client, bestSlot);
         return true;
      }
   }

   private void equipElytra(Minecraft client) {
      NonNullList<ItemStack> items = client.player.getInventory().getNonEquipmentItems();

      for (int i = 0; i < items.size(); i++) {
         if (items.get(i).has(DataComponents.GLIDER)) {
            this.equip(client, i);
            return;
         }
      }
   }

   private void equip(Minecraft client, int inventorySlot) {
      if (client.gameMode != null && client.player != null) {
         int menuSlot = inventorySlot < 9 ? 36 + inventorySlot : inventorySlot;
         client.gameMode.handleContainerInput(0, menuSlot, 0, ContainerInput.PICKUP, client.player);
         client.gameMode.handleContainerInput(0, 6, 0, ContainerInput.PICKUP, client.player);
         client.gameMode.handleContainerInput(0, menuSlot, 0, ContainerInput.PICKUP, client.player);
         if (this.closeInventory.isEnabled()) {
            client.player.closeContainer();
         }
      }
   }
}
