package dev.octoclient.network;

/**
 * One ping marker: who called out what, on which spot in which dimension.
 *
 * <p>Pings are ephemeral, so nothing about them is persisted; {@code createdAt}
 * is what the marker fades out by and what makes two pings of the same player
 * distinct. {@code icon} is the registry id of the pinged item or block, which is
 * what makes the marker show the real picture; it stays empty for players,
 * whose head is drawn from {@code uuid} and {@code name}.</p>
 */
public record Ping(String uuid, String name, String dimension, double x, double y, double z,
                   String kind, String label, String icon, long createdAt) {
    /** Store identity: same player, same moment, same spot means the same ping. */
    public String key() {
        return uuid + '@' + createdAt + '@' + Math.round(x * 8.0) + ','
                + Math.round(y * 8.0) + ',' + Math.round(z * 8.0);
    }
}
