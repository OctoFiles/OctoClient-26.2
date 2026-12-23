package dev.octoclient.integration.oneconfig

import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.SnapshotIntStateKt
import androidx.compose.runtime.internal.StabilityInferred

@StabilityInferred(parameters = 1)
object HomeStats private constructor() {
   @JvmStatic
   public HomeStats INSTANCE = new HomeStats();
   @JvmField
   @JvmStatic
   public int $stable;

   public final val frame: MutableIntState = SnapshotIntStateKt.mutableIntStateOf(0)
   private const val HISTORY: Int = 64
   private final val history: IntArray = new int[64]
   private final var count: Int
   private final var writeIndex: Int
   private final var lastSampleMs: Long
   private final val sessionStartMs: Long = System.currentTimeMillis()


   @JvmStatic
   public fun onTick() {
      var now: Long = System.currentTimeMillis();
      if (now - lastSampleMs >= 500L) {
         lastSampleMs = now;
         history[writeIndex] = HomePageKt.access$currentFps();
         writeIndex = (writeIndex + 1) % 64;
         if (count < 64) {
            var var2: Int = count++;
         }

         frame.setIntValue(frame.getIntValue() + 1);
      }
   }

   @JvmStatic
   public fun fpsSamples(): IntArray {
      var out: IntArray = new int[count];
      var i: Int = 0;

      for (int var2 = count; i < var2; i++) {
         out[i] = history[(writeIndex - count + i + 64) % 64];
      }

      return out;
   }

   @JvmStatic
   public fun sessionSeconds(): Long {
      return (System.currentTimeMillis() - sessionStartMs) / 1000L;
   }
}
