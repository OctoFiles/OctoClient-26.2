package dev.beli.skylyrics.gui;

import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

final class MessageNarration {
   private int shown;
   private int given;
   private boolean otherSlot;

   void shown() {
      this.shown++;
   }

   void add(NarrationElementOutput output, String message) {
      if (!message.isEmpty()) {
         if (this.given != this.shown) {
            this.given = this.shown;
            this.otherSlot = !this.otherSlot;
         }

         NarrationElementOutput line = output.nest().nest();
         (this.otherSlot ? line.nest() : line).add(NarratedElementType.TITLE, Component.literal(message));
      }
   }
}
