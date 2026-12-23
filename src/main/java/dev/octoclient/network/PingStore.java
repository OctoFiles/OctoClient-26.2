package dev.octoclient.network;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class PingStore {
   public static final long LIFETIME_MS = 8000L;
   private static final int MAX_PINGS = 64;
   private static final Map<String, Ping> PINGS = new ConcurrentHashMap<>();

   private PingStore() {
   }

   public static boolean add(Ping ping) {
      boolean added = PINGS.put(ping.key(), ping) == null;
      if (PINGS.size() > 64) {
         trim();
      }

      return added;
   }

   public static void clear() {
      PINGS.clear();
   }

   public static List<Ping> snapshot(String dimension) {
      long now = System.currentTimeMillis();
      List<Ping> alive = new ArrayList<>();

      for (Ping ping : PINGS.values()) {
         if (now - ping.createdAt() >= 8000L) {
            PINGS.remove(ping.key());
         } else if (dimension.equals(ping.dimension())) {
            alive.add(ping);
         }
      }

      alive.sort(Comparator.comparingLong(Ping::createdAt));
      return alive;
   }

   private static void trim() {
      List<Ping> all = new ArrayList<>(PINGS.values());
      all.sort(Comparator.comparingLong(Ping::createdAt));

      for (int i = 0; i < all.size() - 64; i++) {
         PINGS.remove(all.get(i).key());
      }
   }
}
