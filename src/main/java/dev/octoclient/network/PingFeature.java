package dev.octoclient.network;

import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.hud.PingMarkers;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Places ping markers with the middle mouse button and keeps them in the API. */
public final class PingFeature {
    /** A ping may land this far away; the vanilla reach is too short to call things out. */
    private static final double REACH = 100.0;
    /**
     * Dropped items are a few pixels tall, so their pick box is grown to about a
     * block: a stack on the floor can be called out without pixel hunting.
     */
    private static final double ITEM_PICK_PADDING = 0.35;
    /** Item frames are thin plates, so they get a smaller, still generous margin. */
    private static final double FRAME_PICK_PADDING = 0.15;
    /** With the marker module's infinite range on, the ray reaches across the loaded world. */
    private static final double INFINITE_REACH = 4096.0;
    private static boolean initialized;

    private PingFeature() {
    }

    /** Registers the tick and disconnect hooks; safe to call more than once. */
    public static void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;
        ClientTickEvents.END_CLIENT_TICK.register(PingApi::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> PingStore.clear());
    }

    /** Handles a middle click: true when a ping was placed and the click is used up. */
    public static boolean onMiddleClick() {
        initialize();
        Minecraft client = Minecraft.getInstance();
        if (client == null || client.player == null || client.level == null
                || client.gui.screen() != null) {
            return false;
        }
        PingMarkers markers = ModuleManager.get().byName("Pings", PingMarkers.class)
                .filter(module -> module.isEnabled()).orElse(null);
        if (markers == null) {
            return false;
        }

        // The ray starts at the player's eyes, not at the camera: both point the
        // same way, but the player rotation is already current in this tick.
        Vec3 from = client.player.getEyePosition();
        Vec3 direction = client.player.getViewVector(1.0f);
        double reach = PingMarkers.infiniteRange() ? INFINITE_REACH : REACH;
        Vec3 to = from.add(direction.scale(reach));

        BlockHitResult blockHit = client.level.clip(new ClipContext(from, to,
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, client.player));
        // An entity behind a wall must not be pinged: the ray stops at the block.
        double limit = reach;
        if (blockHit != null && blockHit.getType() == HitResult.Type.BLOCK) {
            limit = Math.min(limit, from.distanceTo(blockHit.getLocation()));
        }
        Vec3 end = from.add(direction.scale(limit));
        EntityHitResult entityHit = pickEntity(client, from, end);

        Vec3 position;
        String kind;
        String label;
        String icon = "";
        if (entityHit != null) {
            Entity entity = entityHit.getEntity();
            position = entityHit.getLocation();
            kind = kindOf(entity);
            label = labelOf(entity);
            icon = iconOf(entity);
        } else if (blockHit != null && blockHit.getType() == HitResult.Type.BLOCK) {
            position = blockHit.getLocation();
            kind = "block";
            BlockState state = client.level.getBlockState(blockHit.getBlockPos());
            label = state.getBlock().getName().getString();
            icon = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        } else {
            return false;
        }

        LocalPlayer player = client.player;
        Ping ping = new Ping(player.getUUID().toString(), player.getGameProfile().name(),
                PingApi.dimension(client.level), position.x, position.y, position.z,
                kind, label, icon, System.currentTimeMillis());
        PingStore.add(ping);
        PingApi.send(ping);
        PingMarkers.playPlaced(position);
        return true;
    }

    /**
     * The closest pingable entity along the ray.
     *
     * <p>Vanilla's projectile picker uses one tiny margin for every entity, which
     * makes a dropped item on the floor almost impossible to hit. Each kind gets
     * its own pick box here instead, so small items are easy to call out while
     * players and mobs keep their own silhouette.</p>
     */
    private static EntityHitResult pickEntity(Minecraft client, Vec3 from, Vec3 end) {
        AABB search = new AABB(from, end).inflate(ITEM_PICK_PADDING + 1.0);
        Entity closest = null;
        Vec3 closestHit = null;
        double closestDistance = Double.MAX_VALUE;
        for (Entity entity : client.level.getEntities(client.player, search,
                candidate -> candidate != client.player && candidate.isPickable()
                        && !candidate.isSpectator())) {
            AABB box = entity.getBoundingBox();
            if (entity instanceof ItemEntity) {
                box = box.inflate(ITEM_PICK_PADDING);
            } else if (entity instanceof ItemFrame) {
                box = box.inflate(FRAME_PICK_PADDING);
            }
            Optional<Vec3> hit = box.clip(from, end);
            if (hit.isEmpty()) {
                continue;
            }
            double distance = from.distanceToSqr(hit.get());
            if (distance < closestDistance) {
                closestDistance = distance;
                closest = entity;
                closestHit = hit.get();
            }
        }
        if (closest == null) {
            return null;
        }
        // Items sit low on the floor; marking their middle reads better than the
        // exact entry point of the ray, which is usually the top of the pile.
        Vec3 location = closest instanceof ItemEntity || closest instanceof ItemFrame
                ? closest.getBoundingBox().getCenter() : closestHit;
        return new EntityHitResult(closest, location);
    }

    private static String kindOf(Entity entity) {
        if (entity instanceof Player) {
            return "player";
        }
        if (entity instanceof ItemEntity || entity instanceof ItemFrame) {
            return "item";
        }
        return "entity";
    }

    /** The registry id of the pinged item, so the marker can draw its picture. */
    private static String iconOf(Entity entity) {
        if (entity instanceof ItemEntity item) {
            return itemId(item.getItem());
        }
        if (entity instanceof ItemFrame frame) {
            return itemId(frame.getItem());
        }
        return "";
    }

    private static String itemId(ItemStack stack) {
        return stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /** Item name plus stack size, because a pile of 64 is worth calling out as such. */
    private static String stackLabel(ItemStack stack) {
        String name = stack.getHoverName().getString();
        int count = stack.getCount();
        return count > 1 ? name + " x" + count : name;
    }

    private static String labelOf(Entity entity) {
        if (entity instanceof Player player && player.getGameProfile() != null) {
            return player.getGameProfile().name();
        }
        if (entity instanceof ItemEntity item) {
            return stackLabel(item.getItem());
        }
        if (entity instanceof ItemFrame frame) {
            return frame.getItem().isEmpty() ? "Item Frame" : stackLabel(frame.getItem());
        }
        return entity.getDisplayName().getString();
    }
}
