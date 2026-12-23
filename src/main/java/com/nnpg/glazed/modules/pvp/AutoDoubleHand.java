package com.nnpg.glazed.modules.pvp;

import com.nnpg.glazed.GlazedAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.item.Items;

public class AutoDoubleHand extends Module {
   private boolean wasHoldingTotem = true;

   public AutoDoubleHand() {
      super(GlazedAddon.pvp, "auto-double-hand", "After pop, switches to totem");
   }

   @Override
   public void onActivate() {
      this.wasHoldingTotem = this.mc.player != null && this.mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
   }

   @EventHandler
   private void onTick(TickEvent.Post event) {
      if (this.mc.player != null && this.mc.gameMode != null) {
         boolean holdingNow = this.mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
         if (this.wasHoldingTotem && !holdingNow) {
            int slot = this.findHotbarTotem();
            if (slot != -1) {
               this.mc.player.getInventory().setSelectedSlot(slot);
               this.mc.player.connection.send(new ServerboundSetCarriedItemPacket(slot));
            }
         }

         this.wasHoldingTotem = holdingNow;
      }
   }

   private int findHotbarTotem() {
      for (int i = 0; i < 9; i++) {
         if (this.mc.player.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) {
            return i;
         }
      }

      return -1;
   }
}
