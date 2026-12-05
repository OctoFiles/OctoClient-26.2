package dev.octoclient.module.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.Module;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import dev.octoclient.ui.WaypointScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Persistent world waypoints, deathpoints, and a compact target HUD.
 *
 * <p>A waypoint belongs to the dimension it was created in, so the list, the
 * world markers and the target chip only ever show what belongs to the place
 * the player is in. Markers are drawn in the world with the client's gizmo
 * renderer, which gives them real depth: a waypoint behind the camera or out of
 * view costs nothing, and one behind a hill is hidden by the hill.</p>
 */
public class Waypoints extends HudModule implements Module.Tickable, Module.WorldRenderable {
    /** Height of the beam above a marker, in blocks. */
    private static final double BEAM_HEIGHT = 2.5;

    public record Entry(int id, String name, String world, double x, double y, double z,
                        boolean deathpoint, long createdAt) {
    }

    private final KeybindSetting createKey =
            new KeybindSetting("Create Waypoint Key", "Create a waypoint at your current position", 0);
    private final ActionSetting openButton = new ActionSetting("Open Waypoints", "Manage saved waypoints",
            "Open List", () -> Minecraft.getInstance().setScreenAndShow(
                    new WaypointScreen(Minecraft.getInstance().gui.screen(), this)));
    private final BooleanSetting autoOnDeath =
            new BooleanSetting("Switch to Auto on Death", "Create and select a deathpoint after dying", true);
    private final BooleanSetting deathpoints =
            new BooleanSetting("Deathpoints", "Automatically save death locations", true);
    private final BooleanSetting oldDeathpoints =
            new BooleanSetting("Old Deathpoints", "Keep and display deathpoints from earlier sessions", true);
    private final BooleanSetting deleteReached =
            new BooleanSetting("Delete Reached Deathpoints", "Delete a deathpoint within two blocks", false);
    private final TextSetting worlds = new TextSetting("Worlds", "Filter waypoints by dimension; blank shows all", "", 128);
    private final BooleanSetting showInWorld =
            new BooleanSetting("World Markers", "Draw saved waypoints in the world", true);
    private final NumberSetting worldDistance = new NumberSetting("Marker Distance",
            "Hide world markers farther away than this", 256, 16, 2048, 16);
    private final ColorSetting waypointColor = new ColorSetting("Waypoint Color",
            "Marker color of a normal waypoint", 0xFF75D8FF);
    private final ColorSetting deathColor = new ColorSetting("Death Color",
            "Marker color of a deathpoint", 0xFFFF7777);
    private final TextSetting waypointName =
            new TextSetting("Waypoint Name", "Name used by the Create button and key", "Waypoint", 32);
    private final ActionSetting createButton =
            new ActionSetting("Create", "Save a waypoint at your current position", "+ Create", this::createWaypoint);

    private final List<Entry> entries = new ArrayList<>();
    private int nextId = 1;
    private int targetId = -1;
    private boolean createKeyWasDown;
    private boolean wasAlive = true;
    private final long sessionStartedAt = System.currentTimeMillis();

    public Waypoints() {
        super("Waypoints", "Save and navigate to locations in each world", 'W');
        addSetting(createKey);
        addSetting(openButton);
        addSetting(autoOnDeath);
        addSetting(deathpoints);
        addSetting(oldDeathpoints);
        addSetting(deleteReached);
        addSetting(worlds);
        addSetting(showInWorld);
        addSetting(worldDistance);
        addSetting(waypointColor);
        addSetting(deathColor);
        addSetting(waypointName);
        addSetting(createButton);
        x = 8;
        y = 235;
    }

    @Override
    public void onTick(Minecraft client) {
        boolean canInput = client.player != null && client.level != null && client.gui.screen() == null;
        int key = createKey.getKeyCode();
        boolean down = canInput && key != 0
                && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key);
        if (down && !createKeyWasDown) {
            createWaypoint();
        }
        createKeyWasDown = down;

        boolean alive = client.player != null && !client.player.isDeadOrDying();
        if (wasAlive && !alive && deathpoints.isEnabled() && client.player != null) {
            Entry death = add(waypointName.getValue() + " Death", client, true);
            if (autoOnDeath.isEnabled()) {
                targetId = death.id();
                ConfigManager.save();
            }
        }
        wasAlive = alive;

        if (deleteReached.isEnabled() && client.player != null) {
            Entry target = target();
            if (target != null && target.deathpoint()
                    && client.player.distanceToSqr(target.x(), target.y(), target.z()) <= 4.0) {
                remove(target.id());
            }
        }
    }

    private void createWaypoint() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null) {
            return;
        }
        add(waypointName.getValue(), client, false);
    }

    private Entry add(String name, Minecraft client, boolean deathpoint) {
        Entry entry = new Entry(nextId++, name.isBlank() ? "Waypoint" : name,
                client.level.dimension().identifier().toString(),
                client.player.getX(), client.player.getY(), client.player.getZ(), deathpoint,
                System.currentTimeMillis());
        entries.add(entry);
        ConfigManager.save();
        return entry;
    }

    /**
     * Session filter shared by the list and the world markers: an old deathpoint
     * stays saved but is only shown again when that setting is on.
     */
    private boolean shows(Entry entry) {
        return oldDeathpoints.isEnabled() || !entry.deathpoint()
                || entry.createdAt() >= sessionStartedAt;
    }

    public List<Entry> entries() {
        String worldFilter = worlds.getValue().trim().toLowerCase(Locale.ROOT);
        return entries.stream()
                .filter(this::shows)
                .filter(entry -> worldFilter.isEmpty()
                        || entry.world().toLowerCase(Locale.ROOT).contains(worldFilter))
                .toList();
    }

    public Entry target() {
        return entries.stream().filter(entry -> entry.id() == targetId).findFirst().orElse(null);
    }

    public void select(int id) {
        if (entries.stream().anyMatch(entry -> entry.id() == id)) {
            targetId = id;
            ConfigManager.save();
        }
    }

    public void remove(int id) {
        if (entries.removeIf(entry -> entry.id() == id)) {
            if (targetId == id) {
                targetId = -1;
            }
            ConfigManager.save();
        }
    }

    public JsonArray saveEntries() {
        JsonArray array = new JsonArray();
        for (Entry entry : entries) {
            JsonObject object = new JsonObject();
            object.addProperty("id", entry.id());
            object.addProperty("name", entry.name());
            object.addProperty("world", entry.world());
            object.addProperty("x", entry.x());
            object.addProperty("y", entry.y());
            object.addProperty("z", entry.z());
            object.addProperty("deathpoint", entry.deathpoint());
            object.addProperty("createdAt", entry.createdAt());
            // The selected target used to live in memory only, so the HUD chip and
            // the highlight were empty again after every restart.
            object.addProperty("target", entry.id() == targetId);
            array.add(object);
        }
        return array;
    }

    public void loadEntries(JsonArray array) {
        entries.clear();
        nextId = 1;
        targetId = -1;
        for (var element : array) {
            JsonObject object = element.getAsJsonObject();
            Entry entry = new Entry(object.get("id").getAsInt(), object.get("name").getAsString(),
                    object.get("world").getAsString(), object.get("x").getAsDouble(),
                    object.get("y").getAsDouble(), object.get("z").getAsDouble(),
                    object.has("deathpoint") && object.get("deathpoint").getAsBoolean(),
                    object.has("createdAt") ? object.get("createdAt").getAsLong() : 0L);
            entries.add(entry);
            nextId = Math.max(nextId, entry.id() + 1);
            if (object.has("target") && object.get("target").getAsBoolean()) {
                targetId = entry.id();
            }
        }
    }

    /**
     * Draws every waypoint of the current dimension as a world marker: a small
     * box at the spot, a beam above it and its name with the live distance.
     * Entries of other dimensions and markers past the configured distance are
     * skipped before anything is submitted.
     */
    @Override
    public void onRenderWorld(Minecraft client) {
        if (!showInWorld.isEnabled() || client.level == null || client.player == null) {
            return;
        }
        String dimension = client.level.dimension().identifier().toString();
        double limit = worldDistance.getFloat();
        for (Entry entry : entries) {
            if (!shows(entry) || !entry.world().equals(dimension)) {
                continue;
            }
            double distance = Math.sqrt(client.player.distanceToSqr(entry.x(), entry.y(), entry.z()));
            if (distance > limit) {
                continue;
            }
            boolean focused = entry.id() == targetId;
            int color = entry.deathpoint() ? deathColor.getValue() : waypointColor.getValue();
            Vec3 base = new Vec3(entry.x(), entry.y(), entry.z());
            Vec3 top = base.add(0.0, BEAM_HEIGHT, 0.0);
            Gizmos.line(base, top, focused ? 0xFFFFFFFF : color, focused ? 2.5f : 1.5f);
            Gizmos.cuboid(new AABB(base.x - 0.2, base.y - 0.05, base.z - 0.2,
                            base.x + 0.2, base.y + 0.35, base.z + 0.2),
                    GizmoStyle.strokeAndFill(color, 1.5f, withAlpha(color, 90)));
            Gizmos.billboardText(entry.name() + "  " + Math.round(distance) + "m",
                            top.add(0.0, 0.35, 0.0),
                            TextGizmo.Style.forColorAndCentered(focused ? 0xFFFFFFFF : color)
                                    .withScale(focused ? 0.5f : 0.42f))
                    // The name stays readable over a hill; the marker itself keeps
                    // its real depth.
                    .setAlwaysOnTop();
        }
    }

    private static int withAlpha(int argb, int alpha) {
        return ((alpha & 0xFF) << 24) | (argb & 0xFFFFFF);
    }

    @Override
    public void render(HudDrawContext ctx, float tickDelta) {
        Entry target = target();
        if (target == null || ctx.player() == null) {
            width = 90;
            height = 20;
            return;
        }
        double distance = Math.sqrt(ctx.player().distanceToSqr(target.x(), target.y(), target.z()));
        String label = target.name() + " " + Math.round(distance) + "m";
        chip(ctx, label, target.deathpoint() ? 0xFFFF7777 : 0xFF75D8FF);
    }
}
