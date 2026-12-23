package com.nnpg.glazed.modules.pvp;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.mixins.HandledScreenMixin;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;

public class HoverTotem extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> hotbarTotem = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("hotbar-totem")
            .description("Also places a totem in your preferred hotbar slot.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> hotbarSlot = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("hotbar-slot")
            .description("Your preferred hotbar slot for totem (1-9).")
            .defaultValue(Integer.valueOf(1))
            .min(1)
            .max(9)
            .sliderMin(1)
            .sliderMax(9)
            .build()
      );
   private final Setting<Boolean> autoSwitchToTotem = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("auto-switch-to-totem")
            .description("Automatically switches to totem slot when inventory is opened.")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Boolean> autoInvOpen = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("auto-inv-open")
            .description("Opens your inventory by itself when the offhand totem is gone, then closes it once a new one is equipped.")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private boolean shouldOpenInv;
   private boolean totemEquipped;
   private boolean wasAutoOpened;

   public HoverTotem() {
      super(GlazedAddon.pvp, "hover-totem", "Equips a totem in offhand and optionally hotbar when hovering over one in inventory.");
   }

   @Override
   public void onActivate() {
      this.resetState();
   }

   @Override
   public void onDeactivate() {
      this.resetState();
   }

   @EventHandler
   private void onPacket(PacketEvent.Receive event) {
      if (this.autoInvOpen.get() && this.mc.player != null && this.mc.level != null) {
         if (event.packet instanceof ClientboundEntityEventPacket packet) {
            if (packet.getEventId() == 35 && packet.getEntity(this.mc.level) == this.mc.player) {
               if (this.mc.gui.screen() == null && this.hasTotemInInventory()) {
                  this.shouldOpenInv = true;
                  this.totemEquipped = false;
                  this.wasAutoOpened = true;
               }
            }
         }
      }
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.gameMode != null) {
         if (this.autoInvOpen.get()
            && this.mc.gui.screen() == null
            && !this.mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)
            && this.hasTotemInInventory()) {
            this.shouldOpenInv = true;
         }

         if (this.shouldOpenInv && this.mc.gui.screen() == null) {
            if (this.hasTotemInInventory()) {
               this.mc.execute(() -> {
                  if (this.mc.player != null) {
                     this.mc.gui.setScreen(new InventoryScreen(this.mc.player));
                     this.shouldOpenInv = false;
                     this.totemEquipped = false;
                     this.wasAutoOpened = true;
                  }
               });
            } else {
               this.shouldOpenInv = false;
            }
         } else if (this.mc.gui.screen() instanceof InventoryScreen inventoryScreen) {
            if (this.autoInvOpen.get() && !this.totemEquipped && this.mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
               this.totemEquipped = true;
               this.wasAutoOpened = false;
               this.mc.execute(() -> {
                  if (this.mc.player != null) {
                     this.mc.player.closeContainer();
                  }
               });
            } else {
               Slot focusedSlot = this.getFocusedSlotSafe(inventoryScreen);
               if (focusedSlot != null && focusedSlot.getContainerSlot() <= 35) {
                  if (this.autoSwitchToTotem.get()) {
                     this.mc.player.getInventory().setSelectedSlot(this.hotbarSlot.get() - 1);
                  }

                  if (focusedSlot.getItem().is(Items.TOTEM_OF_UNDYING)) {
                     int slotIndex = focusedSlot.getContainerSlot();
                     int syncId = inventoryScreen.getMenu().containerId;
                     if (!this.mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
                        this.equipOffhandTotem(syncId, slotIndex);
                     } else {
                        if (this.hotbarTotem.get()) {
                           int hotbarIndex = this.hotbarSlot.get() - 1;
                           if (!this.mc.player.getInventory().getItem(hotbarIndex).is(Items.TOTEM_OF_UNDYING)) {
                              this.equipHotbarTotem(syncId, slotIndex, hotbarIndex);
                           }
                        }
                     }
                  }
               }
            }
         } else {
            if (this.wasAutoOpened && !this.totemEquipped && this.mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
               this.totemEquipped = true;
               this.wasAutoOpened = false;
            }

            if (this.wasAutoOpened && !this.totemEquipped) {
               this.shouldOpenInv = true;
            }
         }
      }
   }

   private boolean hasTotemInInventory() {
      if (this.mc.player == null) {
         return false;
      } else {
         for (int i = 0; i < 36; i++) {
            if (this.mc.player.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) {
               return true;
            }
         }

         return false;
      }
   }

   private void equipOffhandTotem(int syncId, int slotIndex) {
      this.mc.gameMode.handleContainerInput(syncId, slotIndex, 40, ContainerInput.SWAP, this.mc.player);
   }

   private void equipHotbarTotem(int syncId, int slotIndex, int hotbarIndex) {
      this.mc.gameMode.handleContainerInput(syncId, slotIndex, hotbarIndex, ContainerInput.SWAP, this.mc.player);
   }

   private void resetState() {
      this.shouldOpenInv = false;
      this.totemEquipped = false;
      this.wasAutoOpened = false;
   }

   private Slot getFocusedSlotSafe(InventoryScreen screen) {
      return screen instanceof HandledScreenMixin mixin ? mixin.glazed$getFocusedSlot() : null;
   }
}
