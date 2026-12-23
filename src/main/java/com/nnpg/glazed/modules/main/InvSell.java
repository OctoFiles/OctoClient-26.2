package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.VersionUtil;
import com.nnpg.glazed.utils.GlazedSell;
import java.util.Random;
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
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class InvSell extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgTiming = this.settings.createGroup("Timing");
   private final Setting<String> sellPrice = this.sgGeneral
      .add(new StringSetting.Builder().name("sell-price").description("The price to list each item for. Supports K/M/B.").defaultValue("30k").build());
   private final Setting<Boolean> openInventory = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("open-inventory")
            .description(
               "Open the inventory screen before moving items, the way a player would. Off sends the slot clicks with no screen open, which no real client does."
            )
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> enableFilter = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("enable-item-filter")
            .description("Only sell the selected item type. Leave this off to sell everything.")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Item> filterItem = this.sgGeneral
      .add(new ItemSetting.Builder().name("filter-item").description("Only this item will be sold when filter is enabled.").defaultValue(Items.DIAMOND).build());
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show chat notifications.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> verifySales = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("verify-sales")
            .description("After each sale, check the item actually left your inventory. Stops the module if it comes back.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> timingJitter = this.sgTiming
      .add(
         new IntSetting.Builder()
            .name("timing-jitter")
            .description("Randomly varies every delay by up to this percent, so the intervals are not identical every cycle.")
            .defaultValue(Integer.valueOf(25))
            .min(0)
            .max(60)
            .sliderMax(50)
            .build()
      );
   private final Setting<Integer> verifyDelay = this.sgTiming
      .add(
         new IntSetting.Builder()
            .name("verify-delay")
            .description("Ticks to wait after a sale before checking the item left, so a refund has time to arrive.")
            .defaultValue(Integer.valueOf(15))
            .min(1)
            .max(100)
            .sliderMax(40)
            .build()
      );
   private final Setting<Integer> slotDelay = this.sgTiming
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
   private final Setting<Integer> confirmDelay = this.sgTiming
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
   private final Setting<Integer> confirmTimeout = this.sgTiming
      .add(
         new IntSetting.Builder()
            .name("confirm-timeout")
            .description("Give up waiting for the confirm screen after this many ticks and move on.")
            .defaultValue(Integer.valueOf(60))
            .min(10)
            .max(200)
            .sliderMax(100)
            .build()
      );
   private final Setting<Integer> gapDelay = this.sgTiming
      .add(
         new IntSetting.Builder()
            .name("gap-delay")
            .description("Ticks to wait after a sale completes before starting the next slot.")
            .defaultValue(Integer.valueOf(5))
            .min(0)
            .max(40)
            .sliderMax(20)
            .build()
      );
   private final Setting<Integer> screenDelay = this.sgTiming
      .add(
         new IntSetting.Builder()
            .name("screen-delay")
            .description("Ticks to wait after opening or closing the inventory screen before doing anything with it.")
            .defaultValue(Integer.valueOf(4))
            .min(1)
            .max(40)
            .sliderMax(20)
            .build()
      );
   private final Setting<Integer> refillDelay = this.sgTiming
      .add(
         new IntSetting.Builder()
            .name("refill-delay")
            .description("Ticks between each item moved down from the main inventory into the hotbar.")
            .defaultValue(Integer.valueOf(3))
            .min(1)
            .max(40)
            .sliderMax(20)
            .build()
      );
   private InvSell.State state = InvSell.State.SELECT;
   private int delayCounter = 0;
   private int currentSlot = 0;
   private int waited = 0;
   private int sold = 0;
   private int refilled = 0;
   private int stalledRefills = 0;
   private boolean finishAfterClose = false;
   private final Random random = new Random();
   private ItemStack soldRef = ItemStack.EMPTY;
   private int countBeforeSale = 0;

   public InvSell() {
      super(GlazedAddon.CATEGORY, "inv-sell", "Sells your entire inventory on the ah, pulling items down into the hotbar as it goes.");
   }

   @Override
   public void onActivate() {
      if (this.parsePrice(this.sellPrice.get()) <= 0.0) {
         if (this.notifications.get()) {
            this.error("Invalid price format: " + this.sellPrice.get(), new Object[0]);
         }

         this.toggle();
      } else if (!this.hasSellableItem(0, 36)) {
         if (this.notifications.get()) {
            this.error("No sellable items found in inventory.", new Object[0]);
         }

         this.toggle();
      } else {
         this.currentSlot = 0;
         this.sold = 0;
         this.refilled = 0;
         this.stalledRefills = 0;
         this.waited = 0;
         this.delayCounter = 0;
         this.finishAfterClose = false;
         this.soldRef = ItemStack.EMPTY;
         this.countBeforeSale = 0;
         this.state = InvSell.State.SELECT;
      }
   }

   @Override
   public void onDeactivate() {
      this.closeInventoryScreen();
      this.state = InvSell.State.SELECT;
      this.delayCounter = 0;
      this.waited = 0;
      this.finishAfterClose = false;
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
               case VERIFY:
                  this.tickVerify();
                  break;
               case GAP:
                  this.currentSlot++;
                  this.state = InvSell.State.SELECT;
                  break;
               case REFILL_OPEN:
                  this.tickRefillOpen();
                  break;
               case REFILL:
                  this.tickRefill();
                  break;
               case REFILL_CLOSE:
                  this.tickRefillClose();
            }
         }
      }
   }

   private void tickSelect() {
      if (this.currentSlot > 8) {
         this.state = InvSell.State.REFILL_OPEN;
      } else if (this.isInventoryScreenOpen()) {
         this.closeInventoryScreen();
         this.delayCounter = this.jitter(this.screenDelay.get(), 1);
      } else {
         ItemStack stack = this.mc.player.getInventory().getItem(this.currentSlot);
         if (!this.shouldSell(stack)) {
            this.currentSlot++;
         } else {
            VersionUtil.setSelectedSlot(this.mc.player, this.currentSlot);
            this.delayCounter = this.jitter(this.slotDelay.get(), 1);
            this.state = InvSell.State.SEND;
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
      } else if (!this.shouldSell(this.mc.player.getInventory().getItem(this.currentSlot))) {
         this.currentSlot++;
         this.state = InvSell.State.SELECT;
      } else {
         this.soldRef = this.mc.player.getInventory().getItem(this.currentSlot).copy();
         this.countBeforeSale = this.countMatching(this.soldRef);
         if (this.notifications.get()) {
            this.info("Sending /ah sell %s for slot %d", new Object[]{this.formatPrice(parsedPrice), this.currentSlot});
         }

         this.mc.getConnection().sendCommand("ah sell " + price);
         this.delayCounter = this.jitter(this.confirmDelay.get(), 0);
         this.waited = 0;
         this.state = InvSell.State.AWAIT_CONFIRM;
      }
   }

   private void tickAwaitConfirm() {
      if (GlazedSell.isDialogOpen()) {
         if (GlazedSell.clickDialogYes()) {
            this.afterSale();
         }
      } else {
         if (this.mc.player.containerMenu instanceof ChestMenu handler && handler.getRowCount() == 3 && GlazedSell.clickConfirm(handler)) {
            this.afterSale();
            return;
         }

         if (++this.waited >= this.confirmTimeout.get()) {
            if (this.notifications.get()) {
               this.warning("No confirm screen for slot " + this.currentSlot + ", skipping.", new Object[0]);
            }

            GlazedSell.close();
            this.delayCounter = this.jitter(this.gapDelay.get(), 0);
            this.state = InvSell.State.GAP;
         }
      }
   }

   private void tickRefillOpen() {
      if (this.mc.player.containerMenu != this.mc.player.inventoryMenu) {
         GlazedSell.close();
         this.delayCounter = this.jitter(this.screenDelay.get(), 1);
      } else if (!this.openInventory.get()) {
         this.state = InvSell.State.REFILL;
      } else if (this.isInventoryScreenOpen()) {
         this.state = InvSell.State.REFILL;
      } else {
         this.mc.gui.setScreen(new InventoryScreen(this.mc.player));
         this.delayCounter = this.jitter(this.screenDelay.get(), 1);
         this.state = InvSell.State.REFILL;
      }
   }

   private void tickRefill() {
      if (this.mc.player.containerMenu != this.mc.player.inventoryMenu) {
         this.state = InvSell.State.REFILL_OPEN;
      } else if (this.openInventory.get() && !this.isInventoryScreenOpen()) {
         this.state = InvSell.State.REFILL_OPEN;
      } else {
         int source = this.firstSellable(9, 36);
         if (source < 0) {
            this.finishAfterClose = !this.hasSellableItem(0, 9);
            this.state = InvSell.State.REFILL_CLOSE;
         } else {
            int target = this.firstEmptyHotbarSlot();
            if (target < 0) {
               this.finishAfterClose = false;
               this.state = InvSell.State.REFILL_CLOSE;
            } else {
               ItemStack before = this.mc.player.getInventory().getItem(source).copy();
               this.mc.gameMode.handleContainerInput(this.mc.player.inventoryMenu.containerId, source, target, ContainerInput.SWAP, this.mc.player);
               if (ItemStack.matches(before, this.mc.player.getInventory().getItem(source))) {
                  if (++this.stalledRefills >= 3) {
                     if (this.notifications.get()) {
                        this.warning("Could not move items out of the inventory, stopping.", new Object[0]);
                     }

                     this.finishAfterClose = true;
                     this.state = InvSell.State.REFILL_CLOSE;
                     return;
                  }
               } else {
                  this.stalledRefills = 0;
                  this.refilled++;
               }

               this.delayCounter = this.jitter(this.refillDelay.get(), 1);
            }
         }
      }
   }

   private void tickRefillClose() {
      this.closeInventoryScreen();
      this.delayCounter = this.jitter(this.screenDelay.get(), 1);
      if (this.finishAfterClose) {
         this.finish();
      } else {
         this.currentSlot = 0;
         this.state = InvSell.State.SELECT;
      }
   }

   private void afterSale() {
      this.sold++;
      if (this.notifications.get()) {
         this.info("Sold item in hotbar slot " + this.currentSlot + ".", new Object[0]);
      }

      if (this.verifySales.get() && !this.soldRef.isEmpty()) {
         this.delayCounter = this.jitter(this.verifyDelay.get(), 1);
         this.state = InvSell.State.VERIFY;
      } else {
         this.delayCounter = this.jitter(this.gapDelay.get(), 0);
         this.state = InvSell.State.GAP;
      }
   }

   private void tickVerify() {
      int after = this.countMatching(this.soldRef);
      if (after >= this.countBeforeSale) {
         if (this.notifications.get()) {
            this.warning("Item from slot %d came back to your inventory (%d -> %d), stopping.", new Object[]{this.currentSlot, this.countBeforeSale, after});
         }

         this.soldRef = ItemStack.EMPTY;
         this.toggle();
      } else {
         this.soldRef = ItemStack.EMPTY;
         this.delayCounter = this.jitter(this.gapDelay.get(), 0);
         this.state = InvSell.State.GAP;
      }
   }

   private int countMatching(ItemStack ref) {
      if (ref.isEmpty()) {
         return 0;
      } else {
         int total = 0;
         int size = this.mc.player.getInventory().getContainerSize();

         for (int slot = 0; slot < 36 && slot < size; slot++) {
            ItemStack stack = this.mc.player.getInventory().getItem(slot);
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, ref)) {
               total += stack.getCount();
            }
         }

         return total;
      }
   }

   private int jitter(int ticks, int floor) {
      int pct = this.timingJitter.get();
      if (pct <= 0) {
         return Math.max(floor, ticks);
      } else {
         double factor = 1.0 + (this.random.nextDouble() * 2.0 - 1.0) * ((double)pct / 100.0);
         return Math.max(floor, (int)Math.round((double)ticks * factor));
      }
   }

   private boolean isInventoryScreenOpen() {
      return this.mc.gui.screen() instanceof InventoryScreen;
   }

   private void closeInventoryScreen() {
      if (this.mc.gui.screen() instanceof InventoryScreen screen) {
         screen.onClose();
      }
   }

   private void finish() {
      if (this.notifications.get()) {
         this.info("Finished. Sold %d item(s), pulled %d down from the inventory.", new Object[]{this.sold, this.refilled});
      }

      this.toggle();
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

   private boolean shouldSell(ItemStack stack) {
      return stack.isEmpty() ? false : !this.enableFilter.get() || stack.is(this.filterItem.get());
   }

   private int firstSellable(int from, int to) {
      for (int slot = from; slot < to && slot < this.mc.player.getInventory().getContainerSize(); slot++) {
         if (this.shouldSell(this.mc.player.getInventory().getItem(slot))) {
            return slot;
         }
      }

      return -1;
   }

   private boolean hasSellableItem(int from, int to) {
      return this.firstSellable(from, to) >= 0;
   }

   private int firstEmptyHotbarSlot() {
      for (int slot = 0; slot <= 8; slot++) {
         if (this.mc.player.getInventory().getItem(slot).isEmpty()) {
            return slot;
         }
      }

      return -1;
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
      VERIFY,
      GAP,
      REFILL_OPEN,
      REFILL,
      REFILL_CLOSE;
   }
}
