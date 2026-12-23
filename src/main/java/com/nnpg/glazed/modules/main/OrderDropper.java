package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.ItemSetting;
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
import net.minecraft.world.item.Items;

public class OrderDropper extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Item> targetItem = this.sgGeneral
      .add(new ItemSetting.Builder().name("target-item").description("Item to search for and drop from orders.").defaultValue(Items.DIAMOND).build());
   private final Setting<Integer> delay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("delay")
            .description("Delay between actions in milliseconds.")
            .defaultValue(Integer.valueOf(300))
            .min(100)
            .sliderMin(100)
            .sliderMax(2000)
            .build()
      );
   private OrderDropper.Stage stage = OrderDropper.Stage.NONE;
   private long stageStart = 0L;
   private boolean foundTargetItem = false;

   public OrderDropper() {
      super(GlazedAddon.CATEGORY, "order-dropper", "Automatically processes orders and drops specified items.");
   }

   @Override
   public void onActivate() {
      if (this.targetItem.get() == null) {
         this.error("No target item selected.", new Object[0]);
         this.toggle();
      } else {
         this.stage = OrderDropper.Stage.OPEN_ORDERS;
         this.stageStart = System.currentTimeMillis();
         this.foundTargetItem = false;
      }
   }

   @Override
   public void onDeactivate() {
      this.stage = OrderDropper.Stage.NONE;
   }

   @EventHandler
   private void onTick(TickEvent.Post event) {
      if (this.mc.player != null && this.mc.level != null && this.mc.gameMode != null) {
         long now = System.currentTimeMillis();
         switch (this.stage) {
            case NONE:
            default:
               break;
            case OPEN_ORDERS:
               ChatUtils.sendPlayerMsg("/order");
               this.stage = OrderDropper.Stage.WAIT_ORDERS_GUI;
               this.stageStart = now;
               break;
            case WAIT_ORDERS_GUI:
               if (now - this.stageStart < (long)this.delay.get().intValue()) {
                  return;
               }

               if (this.mc.gui.screen() instanceof ContainerScreen) {
                  this.stage = OrderDropper.Stage.CLICK_SLOT_51;
                  this.stageStart = now;
               } else if (now - this.stageStart > 3000L) {
                  this.stage = OrderDropper.Stage.OPEN_ORDERS;
                  this.stageStart = now;
               }
               break;
            case CLICK_SLOT_51:
               if (now - this.stageStart < (long)this.delay.get().intValue()) {
                  return;
               }

               if (!(this.mc.gui.screen() instanceof ContainerScreen screen)) {
                  return;
               }

               AbstractContainerMenu handler = screen.getMenu();
               if (handler.slots.size() > 51) {
                  this.mc.gameMode.handleContainerInput(handler.containerId, 51, 0, ContainerInput.PICKUP, this.mc.player);
                  this.stage = OrderDropper.Stage.WAIT_SECOND_GUI;
                  this.stageStart = now;
               }
               break;
            case WAIT_SECOND_GUI:
               if (now - this.stageStart < (long)this.delay.get().intValue()) {
                  return;
               }

               if (this.mc.gui.screen() instanceof ContainerScreen) {
                  this.stage = OrderDropper.Stage.CLICK_TARGET_ITEM;
                  this.stageStart = now;
               } else if (now - this.stageStart > 3000L) {
                  this.stage = OrderDropper.Stage.OPEN_ORDERS;
                  this.stageStart = now;
               }
               break;
            case CLICK_TARGET_ITEM:
               if (now - this.stageStart < (long)this.delay.get().intValue()) {
                  return;
               }

               if (!(this.mc.gui.screen() instanceof ContainerScreen screen)) {
                  return;
               }

               if (this.targetItem.get() == null) {
                  this.error("Target item is null.", new Object[0]);
                  this.toggle();
                  return;
               }

               AbstractContainerMenu handler = screen.getMenu();
               this.foundTargetItem = false;

               for (int i = 0; i < handler.slots.size(); i++) {
                  Slot slot = handler.slots.get(i);
                  if (slot.hasItem() && slot.getItem().getItem() == this.targetItem.get()) {
                     this.mc.gameMode.handleContainerInput(handler.containerId, i, 0, ContainerInput.PICKUP, this.mc.player);
                     this.stage = OrderDropper.Stage.WAIT_THIRD_GUI;
                     this.stageStart = now;
                     this.foundTargetItem = true;
                     break;
                  }
               }

               if (!this.foundTargetItem && now - this.stageStart > 4000L) {
                  this.stage = OrderDropper.Stage.CYCLE_PAUSE;
                  this.stageStart = now;
               }
               break;
            case WAIT_THIRD_GUI:
               if (now - this.stageStart < (long)this.delay.get().intValue()) {
                  return;
               }

               if (this.mc.gui.screen() instanceof ContainerScreen) {
                  this.stage = OrderDropper.Stage.CLICK_SLOT_13;
                  this.stageStart = now;
               } else if (now - this.stageStart > 3000L) {
                  this.stage = OrderDropper.Stage.OPEN_ORDERS;
                  this.stageStart = now;
               }
               break;
            case CLICK_SLOT_13:
               if (now - this.stageStart < (long)this.delay.get().intValue()) {
                  return;
               }

               if (!(this.mc.gui.screen() instanceof ContainerScreen screen)) {
                  return;
               }

               AbstractContainerMenu handler = screen.getMenu();
               if (handler.slots.size() > 13) {
                  Slot slot13 = handler.slots.get(13);
                  if (slot13.hasItem() && slot13.getItem().getItem() == Items.CHEST) {
                     this.mc.gameMode.handleContainerInput(handler.containerId, 13, 0, ContainerInput.PICKUP, this.mc.player);
                  } else if (handler.slots.size() > 15) {
                     this.mc.gameMode.handleContainerInput(handler.containerId, 15, 0, ContainerInput.PICKUP, this.mc.player);
                  }

                  this.stage = OrderDropper.Stage.WAIT_ITEMS_GUI;
                  this.stageStart = now;
               }
               break;
            case WAIT_ITEMS_GUI:
               if (now - this.stageStart < (long)this.delay.get().intValue()) {
                  return;
               }

               if (this.mc.gui.screen() instanceof ContainerScreen) {
                  this.stage = OrderDropper.Stage.CLICK_SLOT_52;
                  this.stageStart = now;
               } else if (now - this.stageStart > 3000L) {
                  this.stage = OrderDropper.Stage.OPEN_ORDERS;
                  this.stageStart = now;
               }
               break;
            case CLICK_SLOT_52:
               if (now - this.stageStart < (long)this.delay.get().intValue()) {
                  return;
               }

               if (!(this.mc.gui.screen() instanceof ContainerScreen screen)) {
                  return;
               }

               AbstractContainerMenu handler = screen.getMenu();
               if (handler.slots.size() > 52) {
                  this.mc.gameMode.handleContainerInput(handler.containerId, 52, 0, ContainerInput.PICKUP, this.mc.player);
                  this.stage = OrderDropper.Stage.CLICK_SLOT_53;
                  this.stageStart = now;
               }
               break;
            case CLICK_SLOT_53:
               if (now - this.stageStart < (long)this.delay.get().intValue()) {
                  return;
               }

               if (!(this.mc.gui.screen() instanceof ContainerScreen screen)) {
                  this.toggle();
                  return;
               }

               AbstractContainerMenu handler = screen.getMenu();
               if (handler.slots.size() > 53) {
                  Slot nextPageSlot = handler.slots.get(53);
                  if (nextPageSlot.hasItem() && nextPageSlot.getItem().getItem() == Items.ARROW) {
                     this.mc.gameMode.handleContainerInput(handler.containerId, 53, 0, ContainerInput.PICKUP, this.mc.player);
                     this.stage = OrderDropper.Stage.CLICK_SLOT_52;
                     this.stageStart = now;
                  } else {
                     if (handler.slots.size() > 52) {
                        this.mc.gameMode.handleContainerInput(handler.containerId, 52, 0, ContainerInput.PICKUP, this.mc.player);
                     }

                     this.toggle();
                  }
               }
               break;
            case CYCLE_PAUSE:
               if (now - this.stageStart > 2000L) {
                  this.stage = OrderDropper.Stage.OPEN_ORDERS;
                  this.stageStart = now;
               }
         }
      }
   }

   @Override
   public String getInfoString() {
      return this.stage.toString().toLowerCase().replace("_", " ");
   }

   private static enum Stage {
      NONE,
      OPEN_ORDERS,
      WAIT_ORDERS_GUI,
      CLICK_SLOT_51,
      WAIT_SECOND_GUI,
      CLICK_TARGET_ITEM,
      WAIT_THIRD_GUI,
      CLICK_SLOT_13,
      WAIT_ITEMS_GUI,
      CLICK_SLOT_52,
      CLICK_SLOT_53,
      CYCLE_PAUSE;
   }
}
