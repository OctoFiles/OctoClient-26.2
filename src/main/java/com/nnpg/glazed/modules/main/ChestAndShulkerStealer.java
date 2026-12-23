package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.ItemStack;

public class ChestAndShulkerStealer extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Integer> delay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("steal-delay")
            .description("Delay in ticks between stealing items.")
            .defaultValue(Integer.valueOf(4))
            .min(1)
            .sliderMax(20)
            .build()
      );
   private int tickCounter = 0;
   private int currentSlot = 0;
   private int activeSyncId = -1;

   public ChestAndShulkerStealer() {
      super(GlazedAddon.CATEGORY, "storage-stealer", "Steals items from chests and shulkers.");
   }

   @Override
   public void onActivate() {
      this.tickCounter = 0;
      this.currentSlot = 0;
      this.activeSyncId = -1;
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.gameMode != null && this.mc.gui.screen() != null) {
         int containerSize = 0;
         if (this.mc.player.containerMenu instanceof ShulkerBoxMenu) {
            containerSize = 27;
         } else {
            if (!(this.mc.player.containerMenu instanceof ChestMenu handler)) {
               return;
            }

            containerSize = handler.getContainer().getContainerSize();
         }

         if (this.mc.player.containerMenu.containerId != this.activeSyncId) {
            this.activeSyncId = this.mc.player.containerMenu.containerId;
            this.currentSlot = 0;
         }

         if (++this.tickCounter >= Math.max(1, this.delay.get())) {
            for (this.tickCounter = 0; this.currentSlot < containerSize; this.currentSlot++) {
               ItemStack stack = this.mc.player.containerMenu.getSlot(this.currentSlot).getItem();
               if (!stack.isEmpty()) {
                  this.mc
                     .gameMode
                     .handleContainerInput(this.mc.player.containerMenu.containerId, this.currentSlot, 0, ContainerInput.QUICK_MOVE, this.mc.player);
                  this.currentSlot++;
                  return;
               }
            }

            this.currentSlot = 0;
         }
      }
   }
}
