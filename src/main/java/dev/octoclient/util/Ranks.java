package dev.octoclient.util;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Ranks shown under the account name in the dashboard profile card.
 *
 * <p>Matched by UUID first and by account name second, like the name badges,
 * so offline or migrated accounts still show their rank.</p>
 */
public final class Ranks {
    private static final UUID DOCTOFROG = UUID.fromString("da2ef042-b12c-4da4-9605-17a17bb89ae3");
    private static final UUID VOIDWALKER120 = UUID.fromString("b50d1174-36fa-4390-bb78-d9204a200806");
    private static final UUID DOCTOCAPYBARA = UUID.fromString("cab4836d-c40c-4c9d-b6c6-9c6dd51aaad8");

    /** One rank: the label shown in the card and the colour it is drawn in. */
    public record Rank(String label, int color) {
    }

    /** Warm gold: the client's top rank. */
    private static final Rank HEAD_DEV_OWNER = new Rank("HeadDev/Owner", 0xFFFFC24A);
    /** Blue as the client's secondary role colour. */
    private static final Rank DEV_OWNER = new Rank("Dev/Owner", 0xFF64B4FF);
    /** Soft red that matches the octopus mark. */
    private static final Rank OWNER = new Rank("Owner", 0xFFFF6B6B);
    /** Staff and support ranks, so the rest of the team reads apart too. */
    private static final Rank ADMIN = new Rank("Admin", 0xFFB388FF);
    private static final Rank DEV = new Rank("Dev", 0xFF4DD8C0);
    private static final Rank STAFF = new Rank("Staff", 0xFF8ED66B);

    private static final Map<UUID, Rank> BY_ID = Map.of(
            DOCTOFROG, HEAD_DEV_OWNER,
            DOCTOCAPYBARA, DEV_OWNER,
            VOIDWALKER120, OWNER);
    private static final Map<String, Rank> BY_NAME = Map.of(
            "doctofrog", HEAD_DEV_OWNER,
            "doctocapybara", DEV_OWNER,
            "voidwalker120", OWNER);
    /** Everyone not named here still gets a coloured rank chip by role name. */
    private static final Map<String, Rank> BY_ROLE = Map.of(
            "owner", OWNER,
            "headdev", HEAD_DEV_OWNER,
            "dev", DEV,
            "developer", DEV,
            "admin", ADMIN,
            "staff", STAFF);

    private Ranks() {
    }

    /** The player's rank, or {@code null} when they have none. */
    public static Rank of(UUID playerId, String playerName) {
        Rank rank = playerId == null ? null : BY_ID.get(playerId);
        if (rank == null && playerName != null && !playerName.isEmpty()) {
            rank = BY_NAME.get(playerName.toLowerCase(Locale.ROOT));
        }
        return rank;
    }

    /** Rank for a player known only by name. */
    public static Rank of(String playerName) {
        return of(null, playerName);
    }

    /**
     * Rank for a role name reported by a server or the launcher ("Owner",
     * "Admin", "Dev"…), so untracked members still get a coloured chip.
     * Returns {@code null} for anything unknown.
     */
    public static Rank byRole(String role) {
        if (role == null || role.isBlank()) {
            return null;
        }
        String key = role.trim().toLowerCase(Locale.ROOT).replace(" ", "").replace("/", "");
        if (key.contains("owner")) {
            return key.contains("head") || key.contains("dev") ? HEAD_DEV_OWNER
                    : key.contains("developer") ? DEV_OWNER : OWNER;
        }
        return BY_ROLE.get(key);
    }
}
