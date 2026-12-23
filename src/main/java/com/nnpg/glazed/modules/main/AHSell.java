package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.VersionUtil;
import com.nnpg.glazed.utils.GlazedSell;
import meteordevelopment.meteorclient.events.game.ReceiveMessageEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.ItemSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class AHSell extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<String> sellPrice = this.sgGeneral
      .add(new StringSetting.Builder().name("sell-price").description("The price to list each hotbar item for. Supports K/M/B.").defaultValue("30k").build());
   private final Setting<Integer> slotDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("slot-delay")
            .description("Ticks to wait after switching hotbar slot before sending /ah sell. Must be at least 1 so the server sees the slot change first.")
            .defaultValue(Integer.valueOf(2))
            .min(1)
            .max(20)
            .sliderMax(10)
            .build()
      );
   private final Setting<Integer> confirmDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("confirm-delay")
            .description("Delay in ticks before clicking the confirm button.")
            .defaultValue(Integer.valueOf(10))
            .min(0)
            .max(100)
            .sliderMax(20)
            .build()
      );
   private final Setting<Integer> confirmTimeout = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("confirm-timeout")
            .description("Give up waiting for the confirm screen after this many ticks and move to the next slot.")
            .defaultValue(Integer.valueOf(60))
            .min(10)
            .max(200)
            .sliderMax(100)
            .build()
      );
   private final Setting<Integer> gapDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("gap-delay")
            .description("Ticks to wait after a sale completes before starting the next slot, so the previous menu can close.")
            .defaultValue(Integer.valueOf(5))
            .min(0)
            .max(40)
            .sliderMax(20)
            .build()
      );
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show chat notifications.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> enableFilter = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("enable-item-filter")
            .description("Only sell selected item type from the hotbar.")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Item> filterItem = this.sgGeneral
      .add(new ItemSetting.Builder().name("filter-item").description("Only this item will be sold when filter is enabled.").defaultValue(Items.DIAMOND).build());
   private AHSell.State state = AHSell.State.SELECT;
   private int delayCounter = 0;
   private int currentSlot = 0;
   private int waited = 0;
   private int sold = 0;

   public AHSell() {
      super(GlazedAddon.CATEGORY, "ah-sell", "Automatically sells all hotbar items using /ah sell.");
   }

   @Override
   public void onActivate() {
      if (!this.isValidPrice(this.sellPrice.get())) {
         if (this.notifications.get()) {
            this.error("Invalid price format: " + this.sellPrice.get(), new Object[0]);
         }

         this.toggle();
      } else if (!this.hasSellableItemsInHotbar()) {
         if (this.notifications.get()) {
            this.error("No sellable items found in hotbar.", new Object[0]);
         }

         this.toggle();
      } else {
         this.currentSlot = 0;
         this.sold = 0;
         this.waited = 0;
         this.delayCounter = 0;
         this.state = AHSell.State.SELECT;
      }
   }

   @Override
   public void onDeactivate() {
      this.state = AHSell.State.SELECT;
      this.delayCounter = 0;
      this.waited = 0;
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.gameMode != null && this.mc.getConnection() != null) {
         if (this.delayCounter > 0) {
            this.delayCounter--;
         } else {
            switch (this.state) {
               case SELECT:
                  this.tickSelect();
                  break;
               case SEND:
                  this.tickSend();
                  break;
               case AWAIT_CONFIRM:
                  this.tickAwaitConfirm();
                  break;
               case GAP:
                  this.currentSlot++;
                  this.state = AHSell.State.SELECT;
            }
         }
      }
   }

   private void tickSelect() {
      if (this.currentSlot > 8) {
         if (this.notifications.get()) {
            this.info("Finished processing hotbar. Sold %d item(s).", new Object[]{this.sold});
         }

         this.toggle();
      } else {
         ItemStack stack = this.mc.player.getInventory().getItem(this.currentSlot);
         if (stack.isEmpty()) {
            this.currentSlot++;
         } else if (this.enableFilter.get() && !stack.is(this.filterItem.get())) {
            if (this.notifications.get()) {
               this.info("Skipping slot " + this.currentSlot + " (does not match filter).", new Object[0]);
            }

            this.currentSlot++;
         } else {
            VersionUtil.setSelectedSlot(this.mc.player, this.currentSlot);
            this.delayCounter = this.slotDelay.get();
            this.state = AHSell.State.SEND;
         }
      }
   }

   private void tickSend() {
      String price = this.sellPrice.get().trim();
      double parsedPrice = this.parsePrice(price);
      if (parsedPrice <= 0.0) {
         if (this.notifications.get()) {
            this.error("Invalid price format: " + price, new Object[0]);
         }

         this.toggle();
      } else {
         ItemStack stack = this.mc.player.getInventory().getItem(this.currentSlot);
         if (stack.isEmpty()) {
            this.currentSlot++;
            this.state = AHSell.State.SELECT;
         } else {
            if (this.notifications.get()) {
               this.info("Sending /ah sell %s for slot %d", new Object[]{this.formatPrice(parsedPrice), this.currentSlot});
            }

            this.mc.getConnection().sendCommand("ah sell " + price);
            this.delayCounter = this.confirmDelay.get();
            this.waited = 0;
            this.state = AHSell.State.AWAIT_CONFIRM;
         }
      }
   }

   private void tickAwaitConfirm() {
      if (GlazedSell.isDialogOpen()) {
         if (GlazedSell.clickDialogYes()) {
            this.sold++;
            if (this.notifications.get()) {
               this.info("Sold item in hotbar slot " + this.currentSlot + ".", new Object[0]);
            }

            this.delayCounter = this.gapDelay.get();
            this.state = AHSell.State.GAP;
         }
      } else {
         if (this.mc.player.containerMenu instanceof ChestMenu handler && handler.getRowCount() == 3 && GlazedSell.clickConfirm(handler)) {
            this.sold++;
            if (this.notifications.get()) {
               this.info("Sold item in hotbar slot " + this.currentSlot + ".", new Object[0]);
            }

            this.delayCounter = this.gapDelay.get();
            this.state = AHSell.State.GAP;
            return;
         }

         if (++this.waited >= this.confirmTimeout.get()) {
            if (this.notifications.get()) {
               this.warning("No confirm screen for slot " + this.currentSlot + ", skipping.", new Object[0]);
            }

            GlazedSell.close();
            this.delayCounter = this.gapDelay.get();
            this.state = AHSell.State.GAP;
         }
      }
   }

   @EventHandler
   private void onChatMessage(ReceiveMessageEvent event) {
      String msg = event.getMessage().getString();
      if (!msg.contains("[Meteor]")) {
         if (msg.contains("You have too many listed items.")) {
            if (this.notifications.get()) {
               this.warning("Sell cap reached, disabling module.", new Object[0]);
            }

            this.toggle();
         }
      }
   }

   private boolean hasSellableItemsInHotbar() {
      for (int slot = 0; slot <= 8; slot++) {
         ItemStack stack = this.mc.player.getInventory().getItem(slot);
         if (!stack.isEmpty()) {
            if (!this.enableFilter.get()) {
               return true;
            }

            if (stack.is(this.filterItem.get())) {
               return true;
            }
         }
      }

      return false;
   }

   private boolean isValidPrice(String priceStr) {
      return this.parsePrice(priceStr) > 0.0;
   }

   private double parsePrice(String priceStr) {
      if (priceStr != null && !priceStr.isEmpty()) {
         String cleaned = priceStr.trim().toUpperCase();
         double multiplier = 1.0;
         if (cleaned.endsWith("B")) {
            multiplier = 1.0E9;
            cleaned = cleaned.substring(0, cleaned.length() - 1);
         } else if (cleaned.endsWith("M")) {
            multiplier = 1000000.0;
            cleaned = cleaned.substring(0, cleaned.length() - 1);
         } else if (cleaned.endsWith("K")) {
            multiplier = 1000.0;
            cleaned = cleaned.substring(0, cleaned.length() - 1);
         }

         try {
            return Double.parseDouble(cleaned) * multiplier;
         } catch (NumberFormatException var6) {
            return -1.0;
         }
      } else {
         return -1.0;
      }
   }

   private String formatPrice(double price) {
      if (price >= 1.0E9) {
         return String.format("%.2fB", price / 1.0E9);
      } else if (price >= 1000000.0) {
         return String.format("%.2fM", price / 1000000.0);
      } else {
         return price >= 1000.0 ? String.format("%.2fK", price / 1000.0) : String.format("%.2f", price);
      }
   }

   private static enum State {
      SELECT,
      SEND,
      AWAIT_CONFIRM,
      GAP;
   }
}
