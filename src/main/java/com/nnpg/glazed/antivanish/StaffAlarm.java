package com.nnpg.glazed.antivanish;

import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvents;

public final class StaffAlarm {
   private static final int GUARDIAN_INTERVAL = 60;
   private static final int MAX_RINGING = 8;
   private float volume;
   private int ticksLeft;
   private int step;
   private final ArrayDeque<SoundInstance> ringing = new ArrayDeque<>(8);

   public void start(float seconds, float volume) {
      if (!(volume <= 0.0F) && !(seconds <= 0.0F)) {
         int ticks = Math.max(1, Math.round(seconds * 20.0F));
         this.volume = Math.min(1.0F, volume);
         if (this.isPlaying()) {
            this.ticksLeft = Math.max(this.ticksLeft, ticks);
         } else {
            this.stop();
            this.ticksLeft = ticks;
            this.step = 0;
         }
      }
   }

   public void tick() {
      if (this.ticksLeft > 0) {
         if (this.step % 60 == 0) {
            this.play();
         }

         this.step++;
         if (--this.ticksLeft == 0) {
            this.step = 0;
         }
      }
   }

   public void stop() {
      this.ticksLeft = 0;
      this.step = 0;
      if (!this.ringing.isEmpty()) {
         SoundManager sounds = Minecraft.getInstance().getSoundManager();
         if (sounds != null) {
            this.ringing.forEach(sounds::stop);
         }

         this.ringing.clear();
      }
   }

   public boolean isPlaying() {
      return this.ticksLeft > 0;
   }

   private void play() {
      SoundManager sounds = Minecraft.getInstance().getSoundManager();
      if (sounds != null) {
         SoundInstance beat = SimpleSoundInstance.forUI(SoundEvents.WARDEN_HEARTBEAT, 0.85F, this.volume);
         SoundInstance charge = SimpleSoundInstance.forUI(SoundEvents.WARDEN_SONIC_CHARGE, 1.4F, this.volume * 0.5F);

         for (SoundInstance instance : new SoundInstance[]{beat, charge}) {
            if (this.ringing.size() >= 8) {
               this.ringing.removeFirst();
            }

            this.ringing.addLast(instance);
            sounds.play(instance);
         }
      }
   }

   public static void stinger(float volume) {
      SoundManager sounds = Minecraft.getInstance().getSoundManager();
      if (sounds != null) {
         sounds.play(SimpleSoundInstance.forUI(SoundEvents.WARDEN_HEARTBEAT, 0.85F, volume));
         sounds.play(SimpleSoundInstance.forUI(SoundEvents.WARDEN_SONIC_CHARGE, 1.4F, volume * 0.5F));
      }
   }
}
