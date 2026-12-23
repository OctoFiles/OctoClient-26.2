package dev.octoclient.module.secret;

import dev.octoclient.module.Module;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

public class ChestStealer extends Module implements Module.Tickable {
   private final NumberSetting delay = new NumberSetting("delay", "Ticks between two stacks.", 2.0, 0.0, 20.0, 1.0);
   private final NumberSetting maxStacks = new NumberSetting("max-stacks", "How many stacks to move per screen.", 27.0, 1.0, 64.0, 1.0);
   private final BooleanSetting stopWhenFull = new BooleanSetting("stop-when-full", "Stops when the inventory has no free slot.", true);
   private int timer;
   private int moved;

   public ChestStealer() {
      super("ChestStealer", "Empties containers into your inventory.", 'C');
      this.addSetting(this.delay);
      this.addSetting(this.maxStacks);
      this.addSetting(this.stopWhenFull);
   }

   @Override
   protected void onDisable() {
      this.timer = 0;
      this.moved = 0;
   }

   @Override
   public void onTick(Minecraft client) {
      if (client.player == null || !(client.gui.screen() instanceof AbstractContainerScreen<?> screen)) {
         this.timer = 0;
         this.moved = 0;
      } else if (this.timer > 0) {
         this.timer--;
      } else if (this.moved < this.maxStacks.getInt()) {
         AbstractContainerMenu menu = screen.getMenu();

         for (int index = 0; index < menu.slots.size(); index++) {
            Slot slot = menu.slots.get(index);
            if (slot.container != client.player.getInventory() && slot.hasItem()) {
               if (this.stopWhenFull.isEnabled() && client.player.getInventory().getFreeSlot() < 0) {
                  return;
               }

               client.gameMode.handleContainerInput(menu.containerId, index, 0, ContainerInput.QUICK_MOVE, client.player);
               this.moved++;
               this.timer = Math.max(0, this.delay.getInt());
               return;
            }
         }
      }
   }
}
