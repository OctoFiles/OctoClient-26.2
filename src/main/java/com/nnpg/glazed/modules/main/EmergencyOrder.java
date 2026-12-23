package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.ItemSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringListSetting;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class EmergencyOrder extends Module {
   private static final int TIMEOUT_TICKS = 400;
   private static final int RETRY_TICKS = 2;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgTrigger = this.settings.createGroup("Trigger");
   private final SettingGroup sgOrder = this.settings.createGroup("Order");
   private final Setting<Item> item = this.sgGeneral
      .add(new ItemSetting.Builder().name("item").description("What to hand over.").defaultValue(Items.AIR).build());
   private final Setting<Integer> minCount = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("min-count")
            .description("Don't bother unless you're holding at least this many.")
            .defaultValue(Integer.valueOf(1))
            .min(1)
            .max(2304)
            .sliderRange(1, 64)
            .build()
      );
   private final Setting<String> recipient = this.sgGeneral
      .add(
         new StringSetting.Builder()
            .name("recipient")
            .description("Who gets the order. Leave blank to send it to whoever set this off.")
            .defaultValue("")
            .build()
      );
   private final Setting<Boolean> notify = this.sgGeneral
      .add(new BoolSetting.Builder().name("notify").description("Say something in chat when it fires.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<List<String>> triggerNames = this.sgTrigger
      .add(
         new StringListSetting.Builder()
            .name("names")
            .description("Players that set this off when they get close.")
            .defaultValue(
               Arrays.asList(
                  "archivePedro",
                  "Frwost",
                  "W1zoX_",
                  "Fluffymaster07",
                  "bautiedgar",
                  "Showered",
                  "PastaGamer08",
                  "Itszdeath",
                  "0Gsummer",
                  "aepmiro",
                  "Munkerlich"
               )
            )
            .build()
      );
   private final Setting<Integer> range = this.sgTrigger
      .add(
         new IntSetting.Builder()
            .name("range")
            .description("How close they have to be.")
            .defaultValue(Integer.valueOf(64))
            .min(1)
            .max(128)
            .sliderRange(1, 128)
            .build()
      );
   private final Setting<Integer> cooldown = this.sgOrder
      .add(
         new IntSetting.Builder()
            .name("cooldown")
            .description("Ticks before it's allowed to order again.")
            .defaultValue(Integer.valueOf(40))
            .min(0)
            .max(200)
            .sliderRange(0, 200)
            .build()
      );
   private final Setting<Boolean> swapHotbar = this.sgOrder
      .add(new BoolSetting.Builder().name("swap-hotbar").description("Hold the item before typing the command.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> autoDeliver = this.sgOrder
      .add(
         new BoolSetting.Builder()
            .name("auto-deliver")
            .description("Click through the order screens too, not just send the command.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> guiDelay = this.sgOrder
      .add(
         new IntSetting.Builder()
            .name("gui-delay")
            .description("Ticks between clicks in the order screens.")
            .defaultValue(Integer.valueOf(4))
            .min(0)
            .max(40)
            .sliderRange(0, 40)
            .visible(this.autoDeliver::get)
            .build()
      );
   private EmergencyOrder.Step step = EmergencyOrder.Step.IDLE;
   private int waitTicks;
   private int stepTicks;
   private int cooldownTicks;
   private String triggeredBy = "";

   public EmergencyOrder() {
      super(GlazedAddon.CATEGORY, "emergency-order", "Dumps an item into /order the moment a watched player gets close.");
   }

   @Override
   public void onActivate() {
      this.clear();
   }

   @Override
   public void onDeactivate() {
      if (this.mc.player != null && this.mc.gui.screen() != null) {
         this.mc.player.closeContainer();
      }

      this.clear();
   }

   private void clear() {
      this.step = EmergencyOrder.Step.IDLE;
      this.waitTicks = 0;
      this.stepTicks = 0;
      this.cooldownTicks = 0;
      this.triggeredBy = "";
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.level != null) {
         if (this.step != EmergencyOrder.Step.IDLE) {
            this.driveScreens();
         } else if (this.cooldownTicks > 0) {
            this.cooldownTicks--;
         } else {
            Item wanted = this.wantedItem();
            if (wanted != Items.AIR) {
               if (this.countOf(wanted) >= this.minCount.get()) {
                  String spotted = this.spotSomeone();
                  if (spotted != null) {
                     this.fire(wanted, spotted);
                  }
               }
            }
         }
      }
   }

   private void fire(Item wanted, String spotted) {
      this.triggeredBy = spotted;
      if (this.swapHotbar.get()) {
         this.holdItem(wanted);
      }

      String target = this.recipient.get().isBlank() ? this.triggeredBy : this.recipient.get().trim();
      ChatUtils.sendPlayerMsg("/order " + target);
      if (this.notify.get()) {
         this.info("%s is close. Ordering %s to %s.", new Object[]{this.triggeredBy, wanted.getName(new ItemStack(wanted)).getString(), target});
      }

      this.cooldownTicks = this.cooldown.get();
      if (this.autoDeliver.get()) {
         this.step = EmergencyOrder.Step.OPENING;
         this.waitTicks = this.guiDelay.get();
         this.stepTicks = 0;
      }
   }

   private void driveScreens() {
      if (this.waitTicks > 0) {
         this.waitTicks--;
      } else {
         Item wanted = this.wantedItem();
         if (wanted == Items.AIR) {
            this.clear();
         } else if (++this.stepTicks > 400) {
            if (this.notify.get()) {
               this.warning("Order screens never showed up, giving up.", new Object[0]);
            }

            if (this.mc.player != null) {
               this.mc.player.closeContainer();
            }

            this.clear();
         } else if (this.mc.gui.screen() instanceof AbstractContainerScreen<?> screen) {
            AbstractContainerMenu var5 = screen.getMenu();
            String title = strip(screen.getTitle().getString());
            switch (this.step) {
               case OPENING:
                  this.step = this.isConfirm(title)
                     ? EmergencyOrder.Step.CONFIRM
                     : (this.isDelivery(title) ? EmergencyOrder.Step.FILL_DELIVERY : EmergencyOrder.Step.PICK_ITEM);
                  this.waitTicks = this.guiDelay.get();
                  break;
               case PICK_ITEM:
                  this.pickItem(var5, title, wanted);
                  break;
               case FILL_DELIVERY:
                  this.fillDelivery(var5, title, wanted);
                  break;
               case CLOSE_DELIVERY:
                  if (this.mc.player != null) {
                     this.mc.player.closeContainer();
                  }

                  this.step = EmergencyOrder.Step.CONFIRM;
                  this.waitTicks = this.guiDelay.get();
                  break;
               case CONFIRM:
                  this.confirm(var5, title);
                  break;
               default:
                  this.clear();
            }
         } else {
            if (this.step == EmergencyOrder.Step.CLOSE_DELIVERY) {
               this.step = EmergencyOrder.Step.CONFIRM;
               this.waitTicks = this.guiDelay.get();
            } else {
               this.waitTicks = 2;
            }
         }
      }
   }

   private void pickItem(AbstractContainerMenu handler, String title, Item wanted) {
      if (!this.jumpedAhead(title)) {
         int slot = this.containerSlotOf(handler, wanted);
         if (slot == -1) {
            this.waitTicks = 2;
         } else {
            this.click(handler, slot, ContainerInput.PICKUP);
            this.step = EmergencyOrder.Step.OPENING;
            this.waitTicks = this.guiDelay.get();
         }
      }
   }

   private void fillDelivery(AbstractContainerMenu handler, String title, Item wanted) {
      if (this.isConfirm(title)) {
         this.step = EmergencyOrder.Step.CONFIRM;
         this.waitTicks = this.guiDelay.get();
      } else if (!this.isDelivery(title)) {
         this.step = EmergencyOrder.Step.CONFIRM;
         this.waitTicks = this.guiDelay.get();
      } else if (this.containerSlotOf(handler, wanted) != -1) {
         this.step = EmergencyOrder.Step.CLOSE_DELIVERY;
         this.waitTicks = this.guiDelay.get();
      } else {
         ItemStack cursor = handler.getCarried();
         if (!cursor.isEmpty() && cursor.is(wanted)) {
            int empty = this.emptyContainerSlot(handler);
            if (empty != -1) {
               this.click(handler, empty, ContainerInput.PICKUP);
               this.waitTicks = this.guiDelay.get();
            }
         } else {
            int mine = this.playerSlotOf(handler, wanted);
            if (mine == -1) {
               this.waitTicks = 2;
            } else {
               this.click(handler, mine, ContainerInput.QUICK_MOVE);
               this.waitTicks = this.guiDelay.get();
            }
         }
      }
   }

   private void confirm(AbstractContainerMenu handler, String title) {
      if (this.isDelivery(title)) {
         this.step = EmergencyOrder.Step.FILL_DELIVERY;
         this.waitTicks = this.guiDelay.get();
      } else if (!this.isConfirm(title)) {
         this.waitTicks = 2;
      } else {
         int button = this.confirmSlot(handler);
         if (button == -1) {
            this.waitTicks = 2;
         } else {
            this.click(handler, button, ContainerInput.PICKUP);
            this.clear();
         }
      }
   }

   private boolean jumpedAhead(String title) {
      if (this.isConfirm(title)) {
         this.step = EmergencyOrder.Step.CONFIRM;
         this.waitTicks = this.guiDelay.get();
         return true;
      } else if (this.isDelivery(title)) {
         this.step = EmergencyOrder.Step.FILL_DELIVERY;
         this.waitTicks = this.guiDelay.get();
         return true;
      } else {
         return false;
      }
   }

   private void click(AbstractContainerMenu handler, int slotId, ContainerInput action) {
      if (this.mc.gameMode != null && this.mc.player != null) {
         this.mc.gameMode.handleContainerInput(handler.containerId, slotId, 0, action, this.mc.player);
      }
   }

   private int containerSize(AbstractContainerMenu handler) {
      return Math.max(0, handler.slots.size() - 36);
   }

   private int containerSlotOf(AbstractContainerMenu handler, Item wanted) {
      int size = this.containerSize(handler);

      for (Slot slot : handler.slots) {
         if (slot.index < size && slot.getItem().is(wanted) && !slot.getItem().isEmpty()) {
            return slot.index;
         }
      }

      return -1;
   }

   private int playerSlotOf(AbstractContainerMenu handler, Item wanted) {
      int size = this.containerSize(handler);

      for (Slot slot : handler.slots) {
         if (slot.index >= size && slot.getItem().is(wanted) && !slot.getItem().isEmpty()) {
            return slot.index;
         }
      }

      return -1;
   }

   private int emptyContainerSlot(AbstractContainerMenu handler) {
      int size = this.containerSize(handler);

      for (Slot slot : handler.slots) {
         if (slot.index < size && slot.getItem().isEmpty()) {
            return slot.index;
         }
      }

      return -1;
   }

   private int confirmSlot(AbstractContainerMenu handler) {
      int size = this.containerSize(handler);
      int fallback = -1;

      for (Slot slot : handler.slots) {
         if (slot.index < size) {
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty()) {
               if (stack.is(Items.STAINED_GLASS_PANE.lime())) {
                  return slot.index;
               }

               if (fallback == -1) {
                  if (stack.is(Items.STAINED_GLASS_PANE.green())) {
                     fallback = slot.index;
                  } else {
                     String name = strip(stack.getHoverName().getString());
                     if (name.contains("confirm") || name.contains("accept") || name.contains("yes")) {
                        fallback = slot.index;
                     }
                  }
               }
            }
         }
      }

      return fallback;
   }

   private boolean isDelivery(String title) {
      return title.contains("deliver") && !title.contains("confirm");
   }

   private boolean isConfirm(String title) {
      return title.contains("confirm");
   }

   private Item wantedItem() {
      Item chosen = this.item.get();
      return chosen == null ? Items.AIR : chosen;
   }

   private int countOf(Item wanted) {
      int total = 0;

      for (int slot = 0; slot < 36; slot++) {
         ItemStack stack = this.mc.player.getInventory().getItem(slot);
         if (!stack.isEmpty() && stack.is(wanted)) {
            total += stack.getCount();
         }
      }

      return total;
   }

   private void holdItem(Item wanted) {
      for (int slot = 0; slot < 9; slot++) {
         if (this.mc.player.getInventory().getItem(slot).is(wanted)) {
            InvUtils.swap(slot, false);
            return;
         }
      }

      for (int slotx = 9; slotx < 36; slotx++) {
         if (this.mc.player.getInventory().getItem(slotx).is(wanted)) {
            InvUtils.move().from(slotx).toHotbar(0);
            InvUtils.swap(0, false);
            return;
         }
      }
   }

   private String spotSomeone() {
      List<String> watching = this.triggerNames.get();
      if (watching.isEmpty()) {
         return null;
      } else {
         for (Player player : this.mc.level.players()) {
            if (player != this.mc.player && !(this.mc.player.distanceTo(player) > (float)this.range.get().intValue())) {
               String name = player.getName().getString();

               for (String watched : watching) {
                  if (watched != null && watched.equalsIgnoreCase(name)) {
                     return name;
                  }
               }
            }
         }

         return null;
      }
   }

   private static String strip(String text) {
      return text.replaceAll("§.", "").toLowerCase(Locale.ROOT);
   }

   private static enum Step {
      IDLE,
      OPENING,
      PICK_ITEM,
      FILL_DELIVERY,
      CLOSE_DELIVERY,
      CONFIRM;
   }
}
