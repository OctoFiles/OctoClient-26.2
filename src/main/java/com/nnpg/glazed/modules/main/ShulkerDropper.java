package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.GlazedShop;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;

public class ShulkerDropper extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Integer> delay = this.sgGeneral
      .add(new IntSetting.Builder().name("delay").description("Delay between actions in ticks.").defaultValue(Integer.valueOf(1)).min(0).max(20).build());
   private final Setting<Integer> clicksPerBuy = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("clicks-per-buy")
            .description("How many times to click the shulker each pass.")
            .defaultValue(Integer.valueOf(8))
            .min(1)
            .sliderMax(32)
            .build()
      );
   private final Setting<Integer> reopenDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("reopen-delay")
            .description("Ticks to wait after sending /shop before looking for the menu.")
            .defaultValue(Integer.valueOf(20))
            .min(1)
            .sliderMax(60)
            .build()
      );
   private final Setting<Boolean> dropBought = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("drop-bought")
            .description("Throw the shulkers on the floor after buying them.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private int delayCounter = 0;

   public ShulkerDropper() {
      super(GlazedAddon.CATEGORY, "shulker-dropper", "Automatically buys shulkers from shop and drops them.");
   }

   @Override
   public void onActivate() {
      this.delayCounter = 0;
   }

   @Override
   public void onDeactivate() {
      this.delayCounter = 0;
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.gameMode != null) {
         if (this.delayCounter > 0) {
            this.delayCounter--;
         } else {
            ChestMenu handler = GlazedShop.openContainer();
            if (handler == null) {
               ChatUtils.sendPlayerMsg("/shop");
               this.delayCounter = this.reopenDelay.get();
            } else {
               int shulkerSlot = GlazedShop.findItemSlot(handler, Items.SHULKER_BOX);
               if (shulkerSlot < 0) {
                  this.delayCounter = Math.max(1, this.delay.get());
               } else {
                  GlazedShop.spamClick(handler, shulkerSlot, this.clicksPerBuy.get());
                  this.delayCounter = Math.max(1, this.delay.get());
                  if (this.dropBought.get()) {
                     this.dropShulkers(handler);
                  }
               }
            }
         }
      }
   }

   private void dropShulkers(ChestMenu handler) {
      int containerSlots = GlazedShop.containerSlotCount(handler);

      for (int slot = containerSlots; slot < handler.slots.size(); slot++) {
         if (handler.getSlot(slot).getItem().is(Items.SHULKER_BOX)) {
            this.mc.gameMode.handleContainerInput(handler.containerId, slot, 1, ContainerInput.THROW, this.mc.player);
         }
      }
   }
}
