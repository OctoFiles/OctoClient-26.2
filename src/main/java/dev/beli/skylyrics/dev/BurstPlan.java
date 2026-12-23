package dev.beli.skylyrics.dev;

import java.util.Locale;

final class BurstPlan {
   static final int MAX_COUNT = 60;
   static final long WAIT_NS = 10000000000L;
   private static final float FRESH_SECONDS = 0.25F;

   private BurstPlan() {
   }

   static BurstPlan.Burst parse(String arg) {
      String[] words = arg.strip().split("\\s+");
      if (words.length != 3) {
         throw new IllegalArgumentException("expected: <name> <count> <everyMs>");
      } else {
         String name = words[0];
         if (!name.contains("/") && !name.contains("\\") && !name.contains("..")) {
            int count;
            int everyMs;
            try {
               count = Integer.parseInt(words[1]);
               everyMs = Integer.parseInt(words[2]);
            } catch (NumberFormatException var6) {
               throw new IllegalArgumentException("count and everyMs must be whole numbers", var6);
            }

            if (count < 1 || count > 60) {
               throw new IllegalArgumentException("count must be 1 to 60");
            } else if (everyMs < 0) {
               throw new IllegalArgumentException("everyMs must be 0 or more");
            } else {
               return new BurstPlan.Burst(name, count, everyMs);
            }
         } else {
            throw new IllegalArgumentException("bad name " + name);
         }
      }
   }

   static boolean due(int taken, long elapsedNs, int everyMs) {
      return elapsedNs >= (long)taken * (long)everyMs * 1000000L;
   }

   static String fileName(String name, int index) {
      return String.format(Locale.ROOT, "%s_%02d", name, index);
   }

   static boolean lineChanged(float before, float now) {
      return now < before && now < 0.25F;
   }

   static boolean gaveUp(long waitedNs) {
      return waitedNs >= 10000000000L;
   }

   static record Burst(String name, int count, int everyMs) {
   }
}
