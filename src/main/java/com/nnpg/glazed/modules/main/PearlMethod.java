package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;

public class PearlMethod extends Module {
   private static final long LOOK_UP_DURATION_NANOS = 500000000L;
   private static final long SELECT_PEARL_DELAY_NANOS = 500000000L;
   private static final long THROW_PEARL_DELAY_NANOS = 500000000L;
   private static final long RTP_DELAY_NANOS = 100000000L;
   private PearlMethod.Step step = PearlMethod.Step.DONE;
   private long stepStartedAt;
   private float initialPitch;

   public PearlMethod() {
      super(GlazedAddon.CATEGORY, "pearl-method", "Looks up, throws an ender pearl, then runs /rtp.");
   }

   @Override
   public void onActivate() {
      this.step = PearlMethod.Step.LOOK_UP;
      this.stepStartedAt = 0L;
   }

   @Override
   public void onDeactivate() {
      this.step = PearlMethod.Step.DONE;
      this.stepStartedAt = 0L;
   }

   @EventHandler
   private void onTick(TickEvent.Post event) {
      if (this.step != PearlMethod.Step.DONE) {
         if (this.mc.player != null && this.mc.level != null && this.mc.gameMode != null && this.mc.player.connection != null) {
            if (this.step == PearlMethod.Step.WAIT_SELECT_PEARL || this.step == PearlMethod.Step.WAIT_THROW) {
               this.mc.player.setXRot(-90.0F);
            }

            switch (this.step) {
               case LOOK_UP:
                  this.initialPitch = this.mc.player.getXRot();
                  this.startStep(PearlMethod.Step.RAISE_CAMERA);
                  break;
               case RAISE_CAMERA:
                  double progress = Math.min(1.0, (double)(System.nanoTime() - this.stepStartedAt) / 5.0E8);
                  double easedProgress = progress * progress * (3.0 - 2.0 * progress);
                  this.mc.player.setXRot((float)((double)this.initialPitch + (-90.0 - (double)this.initialPitch) * easedProgress));
                  if (progress >= 1.0) {
                     this.startStep(PearlMethod.Step.WAIT_SELECT_PEARL);
                  }
                  break;
               case WAIT_SELECT_PEARL:
                  if (this.delayDone(500000000L)) {
                     int pearlSlot = this.findPearlSlot();
                     if (pearlSlot == -1) {
                        this.error("No ender pearl in the hotbar.", new Object[0]);
                        this.toggle();
                        return;
                     }

                     if (!InvUtils.swap(pearlSlot, false)) {
                        this.error("Could not select the ender pearl.", new Object[0]);
                        this.toggle();
                        return;
                     }

                     this.startStep(PearlMethod.Step.WAIT_THROW);
                  }
                  break;
               case WAIT_THROW:
                  if (this.delayDone(500000000L)) {
                     if (!this.mc.player.getMainHandItem().is(Items.ENDER_PEARL)) {
                        this.error("The ender pearl is no longer in your main hand.", new Object[0]);
                        this.toggle();
                        return;
                     }

                     if (!this.mc.gameMode.useItem(this.mc.player, InteractionHand.MAIN_HAND).consumesAction()) {
                        this.error("Could not throw the ender pearl. Check its cooldown.", new Object[0]);
                        this.toggle();
                        return;
                     }

                     this.mc.player.swing(InteractionHand.MAIN_HAND);
                     this.startStep(PearlMethod.Step.WAIT_RTP);
                  }
                  break;
               case WAIT_RTP:
                  if (this.delayDone(100000000L)) {
                     this.mc.player.connection.sendCommand("rtp");
                     this.toggle();
                  }
               case DONE:
            }
         } else {
            this.toggle();
         }
      }
   }

   private int findPearlSlot() {
      for (int slot = 0; slot < 9; slot++) {
         if (this.mc.player.getInventory().getItem(slot).is(Items.ENDER_PEARL)) {
            return slot;
         }
      }

      return -1;
   }

   private void startStep(PearlMethod.Step nextStep) {
      this.step = nextStep;
      this.stepStartedAt = System.nanoTime();
   }

   private boolean delayDone(long delayNanos) {
      return System.nanoTime() - this.stepStartedAt >= delayNanos;
   }

   private static enum Step {
      LOOK_UP,
      RAISE_CAMERA,
      WAIT_SELECT_PEARL,
      WAIT_THROW,
      WAIT_RTP,
      DONE;
   }
}
