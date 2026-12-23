package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;

public class AutoPearlChain extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> switchBack = this.sgGeneral
      .add(
         new BoolSetting.Builder().name("switch-back").description("Switch back to previous slot after throwing.").defaultValue(Boolean.valueOf(true)).build()
      );
   private final Setting<Integer> switchDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("switch-delay")
            .description("Delay before switching back (ticks).")
            .defaultValue(Integer.valueOf(4))
            .min(0)
            .sliderMax(20)
            .build()
      );
   private final Setting<Double> teleportThreshold = this.sgGeneral
      .add(
         new DoubleSetting.Builder()
            .name("teleport-threshold")
            .description("Minimum distance change to detect teleport.")
            .defaultValue(5.0)
            .min(0.1)
            .sliderMax(20.0)
            .build()
      );
   private int prevSlot = -1;
   private int switchCooldown = 0;
   private boolean waitingForTeleport = false;
   private double lastX;
   private double lastY;
   private double lastZ;

   public AutoPearlChain() {
      super(GlazedAddon.CATEGORY, "auto-pearl-chain", "Chains pearls after teleport detection.");
   }

   @Override
   public void onActivate() {
      this.reset();
      if (this.mc.player != null) {
         this.lastX = this.mc.player.getX();
         this.lastY = this.mc.player.getY();
         this.lastZ = this.mc.player.getZ();
      }
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.gameMode != null) {
         if (!this.waitingForTeleport) {
            int pearlSlot = this.findPearlSlot();
            if (pearlSlot == -1) {
               return;
            }

            this.prevSlot = this.mc.player.getInventory().getSelectedSlot();
            this.mc.player.getInventory().setSelectedSlot(pearlSlot);
            this.mc.gameMode.useItem(this.mc.player, InteractionHand.MAIN_HAND);
            this.mc.player.swing(InteractionHand.MAIN_HAND);
            this.waitingForTeleport = true;
            this.switchCooldown = 0;
         } else {
            double dx = this.mc.player.getX() - this.lastX;
            double dy = this.mc.player.getY() - this.lastY;
            double dz = this.mc.player.getZ() - this.lastZ;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist >= this.teleportThreshold.get()) {
               if (this.switchBack.get()) {
                  if (this.switchCooldown < this.switchDelay.get()) {
                     this.switchCooldown++;
                     return;
                  }

                  if (this.prevSlot != -1) {
                     this.mc.player.getInventory().setSelectedSlot(this.prevSlot);
                  }
               }

               this.lastX = this.mc.player.getX();
               this.lastY = this.mc.player.getY();
               this.lastZ = this.mc.player.getZ();
               this.waitingForTeleport = false;
            }
         }
      }
   }

   private int findPearlSlot() {
      for (int i = 0; i < 9; i++) {
         if (this.mc.player.getInventory().getItem(i).getItem() == Items.ENDER_PEARL) {
            return i;
         }
      }

      return -1;
   }

   private void reset() {
      this.waitingForTeleport = false;
      this.switchCooldown = 0;
      this.prevSlot = -1;
   }
}
