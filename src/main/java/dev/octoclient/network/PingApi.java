package dev.octoclient.network;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import dev.octoclient.module.hud.PingMarkers;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Shares ping markers through the same HTTP service the cosmetics API uses.
 *
 * <p>The Minecraft server never learns about pings: every client publishes its
 * own to the relay and polls the markers of its dimension, so pings work on any
 * server without a server side install. Configured by the existing
 * {@code config/octoclient_api.json}: {@code pingUrl} is its own endpoint, so
 * the once-a-second marker traffic can sit on an unmetered relay while the
 * cosmetics keep using the fast one in {@code url}. A missing or empty
 * {@code pingUrl} means the two share {@code url}.</p>
 */
public final class PingApi {
    /** Ping relay used when the config names none: request-count free. */
    public static final String DEFAULT_PING_URL = "https://pingsystem.pythonanywhere.com";
    private static final Gson GSON = new Gson();
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir()
            .resolve("octoclient_api.json");
    /** Overlap on the cursor so a ping created between two polls is not lost. */
    private static final long POLL_OVERLAP_MS = 2_000L;

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private static final AtomicBoolean POLLING = new AtomicBoolean();

    private static boolean loaded;
    private static boolean enabled;
    private static String pingBase = "";
    /** Where the pings go right now: the configured relay, or the cosmetics one. */
    private static volatile String relayBase = "";
    /** Cosmetics endpoint, used when the ping relay has no /v1/pings. */
    private static String fallbackBase = "";
    private static String token = "";
    private static int pollSeconds = 1;

    private static String lastDimension = "";
    private static long lastPollAt;
    private static long lastWarnAt;

    private PingApi() {
    }

    /** Called once per client tick; polls only while a world is loaded. */
    public static void tick(Minecraft client) {
        load();
        if (!enabled || relayBase.isEmpty() || client.player == null || client.level == null) {
            lastDimension = "";
            return;
        }
        String dimension = dimension(client.level);
        if (!dimension.equals(lastDimension)) {
            lastDimension = dimension;
            lastPollAt = 0L;
            PingStore.clear();
        }
        long now = System.currentTimeMillis();
        if (now - lastPollAt < Math.max(1, pollSeconds) * 1000L) {
            return;
        }
        lastPollAt = now;
        poll(client, dimension, now);
    }

    public static void send(Ping ping) {
        load();
        if (!enabled || relayBase.isEmpty()) {
            return;
        }
        JsonObject body = new JsonObject();
        body.addProperty("uuid", ping.uuid());
        body.addProperty("name", ping.name());
        body.addProperty("dimension", ping.dimension());
        body.addProperty("x", ping.x());
        body.addProperty("y", ping.y());
        body.addProperty("z", ping.z());
        body.addProperty("kind", ping.kind());
        body.addProperty("label", ping.label() == null ? "" : ping.label());
        body.addProperty("icon", ping.icon() == null ? "" : ping.icon());

        HttpRequest.Builder request;
        try {
            request = HttpRequest.newBuilder(URI.create(relayBase + "/v1/pings"))
                    .timeout(Duration.ofSeconds(6))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8));
        } catch (IllegalArgumentException exception) {
            warn("invalid ping url: " + relayBase);
            return;
        }
        authorize(request);
        HTTP.sendAsync(request.build(), HttpResponse.BodyHandlers.discarding())
                .whenComplete((response, error) -> {
                    if (error != null) {
                        warn("ping upload failed: " + error.getMessage());
                    } else if (response.statusCode() == 404) {
                        // A relay that is not deployed yet must not swallow the
                        // markers: fall back to the cosmetics endpoint once.
                        fallBack("ping upload");
                    } else if (response.statusCode() / 100 != 2) {
                        warn("ping upload rejected with HTTP " + response.statusCode());
                    }
                });
    }

    public static String dimension(Level level) {
        return level.dimension().identifier().toString();
    }

    private static void poll(Minecraft client, String dimension, long now) {
        if (!POLLING.compareAndSet(false, true)) {
            return;
        }
        double since = Math.max(0L, now - POLL_OVERLAP_MS) / 1000.0;
        HttpRequest.Builder builder;
        try {
            builder = HttpRequest.newBuilder(URI.create(relayBase + "/v1/pings?dimension="
                            + URLEncoder.encode(dimension, StandardCharsets.UTF_8)
                            + "&since=" + String.format(Locale.ROOT, "%.3f", since)))
                    .timeout(Duration.ofSeconds(6))
                    .GET();
        } catch (IllegalArgumentException exception) {
            POLLING.set(false);
            warn("invalid ping url: " + relayBase);
            return;
        }
        authorize(builder);
        String ownId = client.player.getUUID().toString();
        HTTP.sendAsync(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .whenComplete((response, error) -> {
                    POLLING.set(false);
                    if (error != null) {
                        warn("ping lookup failed: " + error.getMessage());
                        return;
                    }
                    if (response.statusCode() == 404) {
                        fallBack("ping lookup");
                        return;
                    }
                    if (response.statusCode() / 100 != 2) {
                        warn("ping lookup rejected with HTTP " + response.statusCode());
                        return;
                    }
                    apply(response.body(), ownId);
                });
    }

    private static void apply(String body, String ownId) {
        try {
            JsonObject root = JsonParser.parseString(body).getAsJsonObject();
            JsonArray pings = root.getAsJsonArray("pings");
            if (pings == null) {
                return;
            }
            for (JsonElement element : pings) {
                if (!element.isJsonObject()) {
                    continue;
                }
                JsonObject object = element.getAsJsonObject();
                String uuid = string(object, "uuid");
                // Our own ping is already in the store; the relay echo is not a new one.
                if (uuid.isEmpty() || uuid.equalsIgnoreCase(ownId)) {
                    continue;
                }
                String dimension = string(object, "dimension");
                String kind = string(object, "kind");
                if (dimension.isEmpty() || kind.isEmpty()) {
                    continue;
                }
                long createdAt = Math.round(number(object, "created", 0.0) * 1000.0);
                double x = number(object, "x", 0.0);
                double y = number(object, "y", 0.0);
                double z = number(object, "z", 0.0);
                boolean added = PingStore.add(new Ping(uuid, string(object, "name"), dimension,
                        x, y, z, kind, string(object, "label"), string(object, "icon"),
                        createdAt <= 0L ? System.currentTimeMillis() : createdAt));
                if (added) {
                    PingMarkers.playReceived(x, y, z);
                }
            }
        } catch (RuntimeException exception) {
            warn("bad ping response: " + exception.getMessage());
        }
    }

    private static String string(JsonObject object, String key) {
        return object.has(key) && object.get(key).isJsonPrimitive()
                ? object.get(key).getAsString() : "";
    }

    private static double number(JsonObject object, String key, double fallback) {
        try {
            return object.has(key) ? object.get(key).getAsDouble() : fallback;
        } catch (RuntimeException exception) {
            return fallback;
        }
    }

    private static void authorize(HttpRequest.Builder request) {
        if (!token.isEmpty()) {
            request.header("Authorization", "Bearer " + token);
        }
    }

    /**
     * The configured ping relay has no /v1/pings (not deployed yet, or the
     * address is wrong). Pings move to the cosmetics endpoint, which carries
     * them as well, so the feature keeps working instead of going silent.
     */
    private static void fallBack(String what) {
        if (fallbackBase.isEmpty() || relayBase.equals(fallbackBase)) {
            return;
        }
        relayBase = fallbackBase;
        warn(what + ": no ping route on the ping relay, using " + fallbackBase);
    }

    private static void warn(String message) {
        long now = System.currentTimeMillis();
        if (now - lastWarnAt < 60_000L) {
            return;
        }
        lastWarnAt = now;
        System.err.println("[OctoClient] Ping API: " + message);
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        try {
            if (!Files.exists(CONFIG)) {
                return;
            }
            JsonObject root = GSON.fromJson(Files.readString(CONFIG), JsonObject.class);
            if (root == null) {
                return;
            }
            enabled = !root.has("enabled") || root.get("enabled").getAsBoolean();
            String cosmetics = normalize(root.has("url") ? root.get("url").getAsString() : "");
            // Pings have their own relay. An empty pingUrl explicitly shares the
            // cosmetics endpoint, which is what a self-hosted server wants.
            String pings = root.has("pingUrl")
                    ? root.get("pingUrl").getAsString() : DEFAULT_PING_URL;
            pingBase = normalize(pings);
            fallbackBase = "";
            if (pingBase.isEmpty()) {
                pingBase = cosmetics;
            } else if (!cosmetics.isEmpty() && !cosmetics.equals(pingBase)) {
                fallbackBase = cosmetics;
            }
            relayBase = pingBase;
            token = root.has("token") ? root.get("token").getAsString().trim() : "";
            pollSeconds = root.has("pollSeconds") ? root.get("pollSeconds").getAsInt() : 1;
        } catch (IOException | RuntimeException exception) {
            enabled = false;
        }
    }

    private static String normalize(String url) {
        String value = url == null ? "" : url.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }
}
