package dev.octoclient.network;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Thread-safe store of ping markers, fed by the local player and the API. */
public final class PingStore {
    /** How long a marker stays visible before it is dropped. */
    public static final long LIFETIME_MS = 8_000L;
    private static final int MAX_PINGS = 64;
    private static final Map<String, Ping> PINGS = new ConcurrentHashMap<>();

    private PingStore() {
    }

    /** Stores a ping; true when it is new, so the caller can announce it once. */
    public static boolean add(Ping ping) {
        boolean added = PINGS.put(ping.key(), ping) == null;
        if (PINGS.size() > MAX_PINGS) {
            trim();
        }
        return added;
    }

    public static void clear() {
        PINGS.clear();
    }

    /** Markers of one dimension that are still alive, oldest first. */
    public static List<Ping> snapshot(String dimension) {
        long now = System.currentTimeMillis();
        List<Ping> alive = new ArrayList<>();
        for (Ping ping : PINGS.values()) {
            if (now - ping.createdAt() >= LIFETIME_MS) {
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
        for (int i = 0; i < all.size() - MAX_PINGS; i++) {
            PINGS.remove(all.get(i).key());
        }
    }
}
