package dev.beli.skylyrics.render;

final class LineClock {
   static final int NONE = Integer.MIN_VALUE;
   static final long FLASH_OVER_NS = 1000000000L;
   private int last = Integer.MIN_VALUE;
   private int previous = Integer.MIN_VALUE;
   private long changedAt;
   private long flashAt;

   void note(int index, long now, long settleNs) {
      if (index != this.last) {
         this.previous = this.last;
         this.last = index;
         this.changedAt = this.previous == Integer.MIN_VALUE ? now - settleNs : now;
         if (this.previous == Integer.MIN_VALUE) {
            this.flashAt = now - Math.max(settleNs, 1000000000L);
         } else if (Calm.flashDue(this.flashAt, now)) {
            this.flashAt = now;
         }
      }
   }

   void frame(boolean shown, boolean instrumental, int index, long now, long settleNs) {
      if (shown && !instrumental) {
         this.note(index, now, settleNs);
      }
   }

   void follow(int index, long now, long settleNs) {
      if (this.last != Integer.MIN_VALUE && index != this.last) {
         this.previous = index;
         this.last = index;
         this.changedAt = now - settleNs;
         this.flashAt = now - Math.max(settleNs, 1000000000L);
      }
   }

   void reset() {
      this.last = Integer.MIN_VALUE;
   }

   int last() {
      return this.last;
   }

   int previous() {
      return this.previous;
   }

   long changedAt() {
      return this.changedAt;
   }

   float secondsSince(long now) {
      return (float)(now - this.changedAt) / 1.0E9F;
   }

   float flashSince(long now) {
      return (float)(now - this.flashAt) / 1.0E9F;
   }
}
