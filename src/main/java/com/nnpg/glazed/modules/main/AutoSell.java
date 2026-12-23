package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.GlazedSell;
import java.util.List;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.ItemListSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class AutoSell extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<AutoSell.SellMode> mode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("mode"))
                  .description("Whether to whitelist or blacklist the selected items."))
               .defaultValue(AutoSell.SellMode.Whitelist))
            .build()
      );
   private final Setting<List<Item>> itemList = this.sgGeneral
      .add(new ItemListSetting.Builder().name("items").description("Items to sell.").defaultValue(List.of(Items.SEA_PICKLE)).build());
   private final Setting<Integer> delay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("delay")
            .description("Ticks between batches. Zero sells as fast as the game ticks.")
            .defaultValue(Integer.valueOf(0))
            .min(0)
            .max(20)
            .sliderMax(20)
            .build()
      );
   private final Setting<Integer> batchSize = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("stacks-per-tick")
            .description("How many stacks to shift-click in a single tick. Higher empties the inventory in one go but sends that many packets at once.")
            .defaultValue(Integer.valueOf(36))
            .min(1)
            .max(36)
            .sliderRange(1, 36)
            .build()
      );
   private final Setting<Integer> openDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("open-delay")
            .description("Ticks to wait for the sell menu to open before trying again.")
            .defaultValue(Integer.valueOf(10))
            .min(1)
            .max(40)
            .sliderRange(1, 40)
            .build()
      );
   private final Setting<Boolean> continuous = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("continuous")
            .description("Keep running after the inventory is empty and sell anything new that shows up, until you turn the module off.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> idleDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("idle-delay")
            .description("Ticks between inventory checks while there is nothing to sell.")
            .defaultValue(Integer.valueOf(20))
            .min(1)
            .max(200)
            .sliderRange(1, 200)
            .visible(this.continuous::get)
            .build()
      );
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private int delayCounter;
   private boolean needsReopen;

   public AutoSell() {
      super(GlazedAddon.CATEGORY, "auto-sell", "Automatically sells items.");
   }

   @Override
   public void onActivate() {
      this.delayCounter = this.openDelay.get();
      this.needsReopen = false;
   }

   @Override
   public void onDeactivate() {
      this.needsReopen = false;
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.gameMode != null) {
         if (this.delayCounter > 0) {
            this.delayCounter--;
         } else if (this.needsReopen) {
            GlazedSell.openSell();
            this.needsReopen = false;
            this.delayCounter = this.openDelay.get();
         } else {
            ChestMenu container = GlazedSell.container();
            if (container == null) {
               if (this.continuous.get() && !this.hasSellableInInventory()) {
                  this.delayCounter = this.idleDelay.get();
               } else {
                  GlazedSell.openSell();
                  this.delayCounter = this.openDelay.get();
               }
            } else if (GlazedSell.firstEmptyUsableSlot(container) < 0) {
               GlazedSell.close();
               this.needsReopen = this.hasMatchingItems(container);
               if (this.needsReopen) {
                  this.delayCounter = this.delay.get();
               } else {
                  this.finish();
               }
            } else if (this.sellBatch(container) > 0) {
               this.delayCounter = this.delay.get();
            } else {
               GlazedSell.close();
               this.finish();
            }
         }
      }
   }

   private void finish() {
      if (this.continuous.get()) {
         this.delayCounter = this.idleDelay.get();
      } else {
         if (this.notifications.get()) {
            this.info("All items sold.", new Object[0]);
         }

         this.toggle();
      }
   }

   private boolean hasSellableInInventory() {
      if (this.mc.player == null) {
         return false;
      } else {
         for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = this.mc.player.getInventory().getItem(slot);
            if (!stack.isEmpty() && this.shouldSellItem(stack.getItem())) {
               return true;
            }
         }

         return false;
      }
   }

   private int sellBatch(ChestMenu container) {
      int containerSlots = GlazedSell.containerSlots(container);
      int budget = this.batchSize.get();
      int moved = 0;

      for (int slot = containerSlots; slot < container.slots.size() && moved < budget && GlazedSell.firstEmptyUsableSlot(container) >= 0; slot++) {
         ItemStack stack = container.getSlot(slot).getItem();
         if (!stack.isEmpty() && this.shouldSellItem(stack.getItem())) {
            this.mc.gameMode.handleContainerInput(container.containerId, slot, 0, ContainerInput.QUICK_MOVE, this.mc.player);
            moved++;
         }
      }

      return moved;
   }

   private boolean hasMatchingItems(ChestMenu container) {
      int containerSlots = GlazedSell.containerSlots(container);

      for (int slot = containerSlots; slot < container.slots.size(); slot++) {
         ItemStack stack = container.getSlot(slot).getItem();
         if (!stack.isEmpty() && this.shouldSellItem(stack.getItem())) {
            return true;
         }
      }

      return false;
   }

   private boolean shouldSellItem(Item item) {
      List<Item> selectedItems = this.itemList.get();
      return this.mode.get() == AutoSell.SellMode.Whitelist ? selectedItems.contains(item) : !selectedItems.contains(item);
   }

   public static enum SellMode {
      Whitelist,
      Blacklist;
   }
}
