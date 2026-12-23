package dev.octoclient.util;

import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;

public final class ClickCounter {
   private static final ClickCounter INSTANCE = new ClickCounter();
   private final ArrayDeque<Long> leftClicks = new ArrayDeque<>();
   private final ArrayDeque<Long> rightClicks = new ArrayDeque<>();
   private boolean leftWasDown;
   private boolean rightWasDown;

   private ClickCounter() {
   }

   public static ClickCounter get() {
      return INSTANCE;
   }

   public void sample() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.gui.screen() == null) {
         long now = System.currentTimeMillis();
         boolean left = mc.mouseHandler.isLeftPressed();
         boolean right = mc.mouseHandler.isRightPressed();
         if (left && !this.leftWasDown) {
            this.leftClicks.addLast(now);
         }

         if (right && !this.rightWasDown) {
            this.rightClicks.addLast(now);
         }

         this.leftWasDown = left;
         this.rightWasDown = right;
         this.prune(now);
      }
   }

   private void prune(long now) {
      while (!this.leftClicks.isEmpty() && now - this.leftClicks.peekFirst() > 1000L) {
         this.leftClicks.removeFirst();
      }

      while (!this.rightClicks.isEmpty() && now - this.rightClicks.peekFirst() > 1000L) {
         this.rightClicks.removeFirst();
      }
   }

   public int getLeftCps() {
      this.prune(System.currentTimeMillis());
      return this.leftClicks.size();
   }

   public int getRightCps() {
      this.prune(System.currentTimeMillis());
      return this.rightClicks.size();
   }
}
