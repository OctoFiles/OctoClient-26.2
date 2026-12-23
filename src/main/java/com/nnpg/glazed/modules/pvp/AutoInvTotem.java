package com.nnpg.glazed.modules.pvp;

import com.nnpg.glazed.GlazedAddon;
import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.events.game.OpenScreenEvent;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class AutoInvTotem extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Integer> delay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("delay")
            .description("Delay in ticks before moving totem (1-20 ticks)")
            .defaultValue(Integer.valueOf(3))
            .min(1)
            .max(20)
            .sliderMin(1)
            .sliderMax(20)
            .build()
      );
   private final Setting<Boolean> moveFromHotbar = this.sgGeneral
      .add(new BoolSetting.Builder().name("move-from-hotbar").description("Also move totems from hotbar slots").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> disableLogs = this.sgGeneral
      .add(
         new BoolSetting.Builder().name("disable-logs").description("Disable chat messages about totem movements").defaultValue(Boolean.valueOf(true)).build()
      );
   private final Setting<Boolean> openInv = this.sgGeneral
      .add(new BoolSetting.Builder().name("open-inv").description("Automatically open inventory when totem pops").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<Integer> invOpenDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("inv-open-delay")
            .description("Ticks to wait before opening inventory after totem pop (1-10 ticks)")
            .defaultValue(Integer.valueOf(2))
            .min(1)
            .max(10)
            .sliderMin(1)
            .sliderMax(10)
            .visible(() -> this.openInv.get())
            .build()
      );
   private final Setting<Integer> invCloseDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("inv-close-delay")
            .description("Ticks to wait before closing inventory after opening (5-20 ticks)")
            .defaultValue(Integer.valueOf(8))
            .min(5)
            .max(20)
            .sliderMin(5)
            .sliderMax(20)
            .visible(() -> this.openInv.get())
            .build()
      );
   private boolean needsTotem = false;
   private int delayTicks = 0;
   private boolean hadTotemInOffhand = false;
   private boolean shouldOpenInv = false;
   private int invOpenTicks = 0;
   private int invCloseTicks = 0;
   private boolean invAutoOpened = false;

   public AutoInvTotem() {
      super(GlazedAddon.pvp, "auto-inv-totem", "Automatically moves totems to offhand when inventory is opened after totem pop.");
   }

   @Override
   public void onActivate() {
      this.resetState();
   }

   @Override
   public void onDeactivate() {
      this.resetInvAutoState();
   }

   private void resetState() {
      if (this.mc.player != null) {
         this.hadTotemInOffhand = this.hasTotemInOffhand();
         this.needsTotem = false;
         this.delayTicks = 0;
         this.resetInvAutoState();
      }
   }

   private void resetInvAutoState() {
      this.shouldOpenInv = false;
      this.invOpenTicks = 0;
      this.invCloseTicks = 0;
      this.invAutoOpened = false;
   }

   @EventHandler
   private void onGameJoined(GameJoinedEvent event) {
      this.resetState();
      if (!this.disableLogs.get()) {
         this.info("Auto Inv Totem state reset for new world/reconnection", new Object[0]);
      }
   }

   @EventHandler
   private void onPacketReceive(PacketEvent.Receive event) {
      if (event.packet instanceof ClientboundEntityEventPacket packet
         && packet.getEventId() == 35
         && this.mc.player != null
         && packet.getEntity(this.mc.level) == this.mc.player
         && this.openInv.get()
         && this.mc.gui.screen() == null) {
         this.shouldOpenInv = true;
         this.invOpenTicks = this.invOpenDelay.get();
         if (!this.disableLogs.get()) {
            this.info("Player totem pop detected! Will auto-open inventory in %d ticks.", new Object[]{this.invOpenTicks});
         }
      }
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.gameMode != null) {
         this.handleAutoInventory();
         boolean currentlyHasTotem = this.hasTotemInOffhand();
         if (this.hadTotemInOffhand && !currentlyHasTotem) {
            this.needsTotem = true;
            if (!this.disableLogs.get()) {
               this.info("Totem popped! Open inventory to auto-equip a new one.", new Object[0]);
            }

            if (this.mc.gui.screen() instanceof InventoryScreen) {
               if (!this.disableLogs.get()) {
                  this.info("Inventory already open - moving totem immediately!", new Object[0]);
               }

               this.delayTicks = this.delay.get();
            }
         }

         this.hadTotemInOffhand = currentlyHasTotem;
         if (currentlyHasTotem && this.needsTotem) {
            this.needsTotem = false;
            this.delayTicks = 0;
         }
      }
   }

   private void handleAutoInventory() {
      if (this.shouldOpenInv && this.invOpenTicks > 0) {
         this.invOpenTicks--;
         if (this.invOpenTicks == 0 && this.mc.gui.screen() == null) {
            this.mc.gui.setScreen(new InventoryScreen(this.mc.player));
            this.invAutoOpened = true;
            this.invCloseTicks = this.invCloseDelay.get();
            this.shouldOpenInv = false;
            if (!this.disableLogs.get()) {
               this.info("Auto-opened inventory, will close in %d ticks.", new Object[]{this.invCloseTicks});
            }
         }
      }

      if (this.invAutoOpened && this.invCloseTicks > 0) {
         this.invCloseTicks--;
         if (this.invCloseTicks == 0 && this.mc.gui.screen() instanceof InventoryScreen) {
            this.mc.gui.setScreen(null);
            this.invAutoOpened = false;
            if (!this.disableLogs.get()) {
               this.info("Auto-closed inventory.", new Object[0]);
            }
         }
      }

      if (this.invAutoOpened && !(this.mc.gui.screen() instanceof InventoryScreen)) {
         this.invAutoOpened = false;
         this.invCloseTicks = 0;
      }
   }

   @EventHandler
   private void onOpenScreen(OpenScreenEvent event) {
      if (event.screen instanceof InventoryScreen && this.needsTotem && this.mc.player != null) {
         this.delayTicks = this.delay.get();
      }
   }

   @EventHandler
   private void onTickDelayed(TickEvent.Post event) {
      if (this.delayTicks > 0 && this.mc.player != null) {
         this.delayTicks--;
         if (this.delayTicks == 0) {
            this.moveTotemToOffhand();
         }
      }
   }

   private void moveTotemToOffhand() {
      int totemSlot = this.findTotemSlot();
      if (totemSlot == -1) {
         if (!this.disableLogs.get()) {
            this.info("No totem found in inventory!", new Object[0]);
         }
      } else {
         try {
            int containerSlot = totemSlot;
            if (totemSlot < 9) {
               containerSlot = totemSlot + 36;
            }

            if (!this.disableLogs.get()) {
               this.info("Found totem in slot %d (container slot %d)", new Object[]{totemSlot, containerSlot});
            }

            ItemStack offhandStack = this.mc.player.getOffhandItem();
            if (offhandStack.isEmpty()) {
               this.mc.gameMode.handleContainerInput(0, containerSlot, 40, ContainerInput.SWAP, this.mc.player);
               if (!this.disableLogs.get()) {
                  this.info("Swapped totem to empty offhand", new Object[0]);
               }
            } else {
               this.mc.gameMode.handleContainerInput(0, containerSlot, 0, ContainerInput.PICKUP, this.mc.player);
               this.mc.gameMode.handleContainerInput(0, 45, 0, ContainerInput.PICKUP, this.mc.player);
               this.mc.gameMode.handleContainerInput(0, containerSlot, 0, ContainerInput.PICKUP, this.mc.player);
               if (!this.disableLogs.get()) {
                  this.info("3-click swapped totem to offhand", new Object[0]);
               }
            }

            this.needsTotem = false;
         } catch (Exception var4) {
            if (!this.disableLogs.get()) {
               this.error("Failed to move totem: " + var4.getMessage(), new Object[0]);
            }
         }
      }
   }

   private int findTotemSlot() {
      for (int i = 9; i < 36; i++) {
         if (this.mc.player.getInventory().getItem(i).getItem() == Items.TOTEM_OF_UNDYING) {
            return i;
         }
      }

      if (this.moveFromHotbar.get()) {
         for (int ix = 0; ix < 9; ix++) {
            if (this.mc.player.getInventory().getItem(ix).getItem() == Items.TOTEM_OF_UNDYING) {
               return ix;
            }
         }
      }

      return -1;
   }

   private boolean hasTotemInOffhand() {
      if (this.mc.player == null) {
         return false;
      } else {
         ItemStack offhandStack = this.mc.player.getOffhandItem();
         return !offhandStack.isEmpty() && offhandStack.getItem() == Items.TOTEM_OF_UNDYING;
      }
   }
}
