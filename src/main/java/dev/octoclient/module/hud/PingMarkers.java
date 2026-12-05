package dev.octoclient.module.hud;

import com.mojang.authlib.GameProfile;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.network.Ping;
import dev.octoclient.network.PingStore;
import dev.octoclient.util.Draw;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Draws the ping markers of the current dimension over the world.
 *
 * <p>Every marker is a world point projected through the camera, so it sticks to
 * the spot that was pinged and is hidden as soon as it leaves the view or ends
 * up behind the camera. Each kind shows its own picture: the player head of who
 * pinged, the item's icon or the block's icon, so the marker says what it points
 * at without reading the label.</p>
 */
public class PingMarkers extends HudModule {
    private final NumberSetting maxDistance = new NumberSetting("Max Distance",
            "Hide pings farther away than this", 96, 8, 256, 4);
    private final NumberSetting markerSize = new NumberSetting("Marker Size",
            "Radius of a ping marker in GUI pixels", 7, 3, 20, 1);
    private final BooleanSetting showLabels = new BooleanSetting("Labels",
            "Show what was pinged under the marker", true);
    private final BooleanSetting showDistance = new BooleanSetting("Distance",
            "Append the distance to the label", false);
    private final BooleanSetting infiniteRange = new BooleanSetting("Infinite Range",
            "Ping and show across the whole loaded world", false);
    private final BooleanSetting sounds = new BooleanSetting("Sounds",
            "Play a sound when you or someone else pings", true);
    private final NumberSetting soundVolume = new NumberSetting("Sound Volume",
            "Volume of the ping sound", 0.7, 0, 2, 0.05);
    private final ColorSetting playerColor = new ColorSetting("Player Color",
            "Marker color for players", 0xFF75D8FF);
    private final ColorSetting itemColor = new ColorSetting("Item Color",
            "Marker color for items and item frames", 0xFFFFD166);
    private final ColorSetting blockColor = new ColorSetting("Block Color",
            "Marker color for blocks", 0xFFFFFFFF);
    private final ColorSetting entityColor = new ColorSetting("Entity Color",
            "Marker color for other entities", 0xFFFF8FA3);

    public PingMarkers() {
        super("Pings", "Middle-click pings shared with other users", 'P');
        addSetting(maxDistance);
        addSetting(markerSize);
        addSetting(showLabels);
        addSetting(showDistance);
        addSetting(infiniteRange);
        addSetting(sounds);
        addSetting(soundVolume);
        addSetting(playerColor);
        addSetting(itemColor);
        addSetting(blockColor);
        addSetting(entityColor);
        this.x = 4;
        this.y = 330;
        this.width = 0;
        this.height = 0;
        // Middle-click pings are the feature itself, so it starts switched on.
        setEnabled(true);
    }

    /** True when a ping may be placed and shown anywhere in the loaded world. */
    public static boolean infiniteRange() {
        PingMarkers markers = ModuleManager.get().byName("Pings", PingMarkers.class)
                .filter(module -> module.isEnabled()).orElse(null);
        return markers != null && markers.infiniteRange.isEnabled();
    }

    /** Plays the ping sound where the local player placed a ping. */
    public static void playPlaced(Vec3 position) {
        play(position, 1.5f);
    }

    /** Plays the quieter sound for a ping that arrived from another user. */
    public static void playReceived(double x, double y, double z) {
        play(new Vec3(x, y, z), 1.0f);
    }

    private static void play(Vec3 position, float pitch) {
        Minecraft client = Minecraft.getInstance();
        PingMarkers markers = ModuleManager.get().byName("Pings", PingMarkers.class)
                .filter(module -> module.isEnabled()).orElse(null);
        if (markers == null || !markers.sounds.isEnabled() || client.level == null) {
            return;
        }
        float volume = markers.soundVolume.getFloat();
        if (volume <= 0.01f) {
            return;
        }
        client.level.playLocalSound(position.x, position.y, position.z,
                SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, volume, pitch, false);
    }

    @Override
    public void render(HudDrawContext ctx, float tickDelta) {
        width = 0;
        height = 0;
        if (ctx.mc.level == null || ctx.player() == null) {
            return;
        }
        List<Ping> pings = PingStore.snapshot(ctx.mc.level.dimension().identifier().toString());
        if (pings.isEmpty()) {
            return;
        }
        Camera camera = ctx.mc.gameRenderer.mainCamera();
        Vec3 eye = camera.position();
        double yaw = Math.toRadians(camera.yaw());
        double pitch = Math.toRadians(camera.xRot());
        double cosYaw = Math.cos(yaw);
        double sinYaw = Math.sin(yaw);
        double cosPitch = Math.cos(pitch);
        double sinPitch = Math.sin(pitch);
        // Camera basis: forward from yaw/pitch, right level with the horizon, up as their cross.
        double fx = -sinYaw * cosPitch;
        double fy = -sinPitch;
        double fz = cosYaw * cosPitch;
        double rx = -cosYaw;
        double rz = -sinYaw;
        double ux = -rz * fy;
        double uy = rz * fx - rx * fz;
        double uz = rx * fy;
        double tanV = Math.tan(Math.toRadians(camera.getFov()) * 0.5);
        double tanH = tanV * ((double) ctx.screenWidth / Math.max(1, ctx.screenHeight));

        long now = System.currentTimeMillis();
        double max = infiniteRange.isEnabled() ? Double.MAX_VALUE : maxDistance.getFloat();
        float size = markerSize.getFloat();
        for (Ping ping : pings) {
            double dx = ping.x() - eye.x;
            double dy = ping.y() - eye.y;
            double dz = ping.z() - eye.z;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance > max) {
                continue;
            }
            double depth = dx * fx + dy * fy + dz * fz;
            if (depth <= 0.05) {
                continue;
            }
            double ndcX = (dx * rx + dz * rz) / (depth * tanH);
            double ndcY = (dx * ux + dy * uy + dz * uz) / (depth * tanV);
            if (ndcX < -1.1 || ndcX > 1.1 || ndcY < -1.1 || ndcY > 1.1) {
                continue;
            }
            float screenX = (float) ((ndcX * 0.5 + 0.5) * ctx.screenWidth);
            float screenY = (float) ((0.5 - ndcY * 0.5) * ctx.screenHeight);
            float fade = Math.min(1f,
                    Math.max(0f, (PingStore.LIFETIME_MS - (now - ping.createdAt())) / 1500f));
            int color = withAlpha(colorFor(ping.kind()), fade);
            Draw.circle(ctx.gfx, screenX, screenY, size, color);
            drawIcon(ctx, ping, screenX, screenY, size, fade);
            if (!showLabels.isEnabled()) {
                continue;
            }
            String label = ping.label() == null || ping.label().isEmpty()
                    ? ping.kind() : ping.label();
            // Item labels carry a stack size now, so the cap leaves room for a
            // longer name plus " x64" before it is cut.
            if (label.length() > 26) {
                label = label.substring(0, 26) + "…";
            }
            if (showDistance.isEnabled()) {
                label = label + " " + Math.round(distance) + "m";
            }
            int textWidth = ctx.textWidth(label);
            ctx.drawText(label, screenX - textWidth / 2f, screenY + size + 3f,
                    withAlpha(0xFFFFFFFF, fade * 0.9f), false);
        }
    }

    /** The marker's picture: the head of who pinged, or the item's or block's own icon. */
    private void drawIcon(HudDrawContext ctx, Ping ping, float screenX, float screenY,
                          float radius, float fade) {
        ItemStack stack = iconStack(ping);
        if (stack.isEmpty()) {
            return;
        }
        float iconSize = radius * 2.5f;
        Matrix3x2fStack pose = ctx.gfx.pose();
        pose.pushMatrix();
        pose.translate(screenX - iconSize / 2f, screenY - iconSize / 2f);
        pose.scale(iconSize / 16f, iconSize / 16f);
        // The picture fades with the marker by drawing it over the panel text layer;
        // items ignore the alpha of the circle, so it is dropped on the last frames.
        if (fade < 0.3f) {
            pose.popMatrix();
            return;
        }
        ctx.gfx.item(stack, 0, 0);
        pose.popMatrix();
    }

    /** Built icon stacks, because a marker is drawn every frame of its lifetime. */
    private static final Map<String, ItemStack> ICONS = new HashMap<>();
    private static final int MAX_ICONS = 96;

    private static ItemStack iconStack(Ping ping) {
        String key;
        if ("player".equals(ping.kind())) {
            key = "head:" + ping.uuid() + "|" + ping.name();
        } else {
            key = ping.icon();
            if (key == null || key.isEmpty()) {
                return ItemStack.EMPTY;
            }
        }
        ItemStack cached = ICONS.get(key);
        if (cached != null) {
            return cached;
        }
        ItemStack stack = buildIcon(ping, key);
        if (ICONS.size() >= MAX_ICONS) {
            ICONS.clear();
        }
        ICONS.put(key, stack);
        return stack;
    }

    private static ItemStack buildIcon(Ping ping, String key) {
        try {
            if ("player".equals(ping.kind())) {
                GameProfile profile = new GameProfile(UUID.fromString(ping.uuid()), ping.name());
                ItemStack stack = new ItemStack(Items.PLAYER_HEAD);
                stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(profile));
                return stack;
            }
            Identifier id = Identifier.tryParse(key);
            if (id == null) {
                return ItemStack.EMPTY;
            }
            Item item = BuiltInRegistries.ITEM.getValue(id);
            if (item == Items.AIR) {
                Block block = BuiltInRegistries.BLOCK.getValue(id);
                if (block != Blocks.AIR) {
                    item = block.asItem();
                }
            }
            return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
        } catch (RuntimeException notResolved) {
            // A head needs the profile components, which are not bound on the title
            // screen; the circle alone still marks the ping there.
            return ItemStack.EMPTY;
        }
    }

    private int colorFor(String kind) {
        return switch (kind == null ? "" : kind) {
            case "player" -> playerColor.getValue();
            case "item" -> itemColor.getValue();
            case "entity" -> entityColor.getValue();
            default -> blockColor.getValue();
        };
    }

    private static int withAlpha(int argb, float alpha) {
        int value = Math.round(((argb >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, alpha)));
        return (value << 24) | (argb & 0xFFFFFF);
    }
}
