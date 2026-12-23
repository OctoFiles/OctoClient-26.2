package com.nnpg.glazed.modules.main;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.GlazedSell;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class AutoSpawnerSell extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Integer> dropDelay = this.sgGeneral
      .add(new IntSetting.Builder().name("drop-delay").description("Delay in ticks between drops").defaultValue(Integer.valueOf(20)).min(0).max(2400).build());
   private final Setting<Integer> pageAmount = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("page-amount")
            .description("Number of pages to drop before selling")
            .defaultValue(Integer.valueOf(2))
            .min(1)
            .max(10)
            .build()
      );
   private final Setting<Integer> pageSwitchDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("page-switch-delay")
            .description("Delay between page switches (ticks)")
            .defaultValue(Integer.valueOf(80))
            .min(0)
            .max(7200)
            .build()
      );
   private int delayCounter = 0;
   private int pageCounter = 0;
   private boolean isProcessing = false;
   private boolean isSelling = false;
   private boolean isPageSwitching = false;

   public AutoSpawnerSell() {
      super(GlazedAddon.CATEGORY, "auto-spawner-sell", "Automatically drops bones from spawner and sells them");
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.gameMode != null) {
         if (this.delayCounter > 0) {
            this.delayCounter--;
         } else {
            AbstractContainerMenu handler = this.mc.player.containerMenu;
            if (this.pageCounter >= this.pageAmount.get()) {
               this.isSelling = true;
               this.pageCounter = 0;
               this.delayCounter = 40;
            } else {
               if (this.isSelling) {
                  this.handleSelling(handler);
               } else {
                  this.handleDropping(handler);
               }
            }
         }
      }
   }

   private void handleSelling(AbstractContainerMenu handler) {
      if (handler instanceof ChestMenu container) {
         if (GlazedSell.clickConfirm(container)) {
            this.delayCounter = 10;
         } else if (GlazedSell.depositNext(container)) {
            this.delayCounter = 3;
         } else {
            GlazedSell.close();
            this.isSelling = false;
            this.delayCounter = 20;
         }
      } else {
         GlazedSell.openSell();
         this.delayCounter = 20;
      }
   }

   private void handleDropping(AbstractContainerMenu handler) {
      if (!(handler instanceof ChestMenu)) {
         KeyMapping.click(Type.MOUSE.getOrCreate(1));
         this.delayCounter = 20;
      } else {
         NonNullList<ItemStack> stacks = handler.getItems();
         boolean allBones = true;

         for (ItemStack stack : stacks) {
            if (!stack.isEmpty() && stack.getItem() != Items.BONE) {
               allBones = false;
               break;
            }
         }

         if (allBones) {
            this.mc.gameMode.handleContainerInput(handler.containerId, 52, 1, ContainerInput.THROW, this.mc.player);
            this.isProcessing = true;
            this.delayCounter = this.pageSwitchDelay.get();
            this.pageCounter++;
         } else if (this.isProcessing) {
            this.isProcessing = false;
            this.mc.gameMode.handleContainerInput(handler.containerId, 50, 0, ContainerInput.PICKUP, this.mc.player);
            this.delayCounter = 20;
         } else {
            this.isProcessing = false;
            if (this.pageCounter != 0) {
               this.pageCounter = 0;
               this.isSelling = true;
               this.delayCounter = 40;
               return;
            }

            this.mc.gameMode.handleContainerInput(handler.containerId, 45, 1, ContainerInput.THROW, this.mc.player);
            this.delayCounter = this.dropDelay.get();
         }
      }
   }

   private Item getInventoryItem() {
      for (int i = 0; i < this.mc.player.getInventory().getContainerSize(); i++) {
         ItemStack stack = this.mc.player.getInventory().getItem(i);
         if (!stack.isEmpty()) {
            return stack.getItem();
         }
      }

      return Items.AIR;
   }

   private String getOrderCommand() {
      Item item = this.getInventoryItem();
      return item == Items.BONE ? "Bones" : item.getName(new ItemStack(item)).getString();
   }
}
