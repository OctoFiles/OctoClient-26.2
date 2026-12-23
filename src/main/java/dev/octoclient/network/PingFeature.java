package dev.octoclient.network;

import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.hud.PingMarkers;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class PingFeature {
   private static final double REACH = 100.0;
   private static final double ITEM_PICK_PADDING = 0.35;
   private static final double FRAME_PICK_PADDING = 0.15;
   private static final double INFINITE_REACH = 4096.0;
   private static boolean initialized;

   private PingFeature() {
   }

   public static void initialize() {
      if (!initialized) {
         initialized = true;
         ClientTickEvents.END_CLIENT_TICK.register(PingApi::tick);
         ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> PingStore.clear());
      }
   }

   public static boolean onMiddleClick() {
      initialize();
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.player != null && client.level != null && client.gui.screen() == null) {
         PingMarkers markers = ModuleManager.get().byName("Pings", PingMarkers.class).filter(module -> module.isEnabled()).orElse(null);
         if (markers == null) {
            return false;
         } else {
            Vec3 from = client.player.getEyePosition();
            Vec3 direction = client.player.getViewVector(1.0F);
            double reach = PingMarkers.infiniteRange() ? 4096.0 : 100.0;
            Vec3 to = from.add(direction.scale(reach));
            BlockHitResult blockHit = client.level.clip(new ClipContext(from, to, Block.OUTLINE, Fluid.NONE, client.player));
            double limit = reach;
            if (blockHit != null && blockHit.getType() == Type.BLOCK) {
               limit = Math.min(reach, from.distanceTo(blockHit.getLocation()));
            }

            Vec3 end = from.add(direction.scale(limit));
            EntityHitResult entityHit = pickEntity(client, from, end);
            String icon = "";
            Vec3 position;
            String kind;
            String label;
            if (entityHit != null) {
               Entity entity = entityHit.getEntity();
               position = entityHit.getLocation();
               kind = kindOf(entity);
               label = labelOf(entity);
               icon = iconOf(entity);
            } else {
               if (blockHit == null || blockHit.getType() != Type.BLOCK) {
                  return false;
               }

               position = blockHit.getLocation();
               kind = "block";
               BlockState state = client.level.getBlockState(blockHit.getBlockPos());
               label = state.getBlock().getName().getString();
               icon = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
            }

            LocalPlayer player = client.player;
            Ping ping = new Ping(
               player.getUUID().toString(),
               player.getGameProfile().name(),
               PingApi.dimension(client.level),
               position.x,
               position.y,
               position.z,
               kind,
               label,
               icon,
               System.currentTimeMillis()
            );
            PingStore.add(ping);
            PingApi.send(ping);
            PingMarkers.playPlaced(position);
            return true;
         }
      } else {
         return false;
      }
   }

   private static EntityHitResult pickEntity(Minecraft client, Vec3 from, Vec3 end) {
      AABB search = new AABB(from, end).inflate(1.35);
      Entity closest = null;
      Vec3 closestHit = null;
      double closestDistance = Double.MAX_VALUE;

      for (Entity entity : client.level
         .getEntities(client.player, search, candidate -> candidate != client.player && candidate.isPickable() && !candidate.isSpectator())) {
         AABB box = entity.getBoundingBox();
         if (entity instanceof ItemEntity) {
            box = box.inflate(0.35);
         } else if (entity instanceof ItemFrame) {
            box = box.inflate(0.15);
         }

         Optional<Vec3> hit = box.clip(from, end);
         if (!hit.isEmpty()) {
            double distance = from.distanceToSqr(hit.get());
            if (distance < closestDistance) {
               closestDistance = distance;
               closest = entity;
               closestHit = hit.get();
            }
         }
      }

      if (closest == null) {
         return null;
      } else {
         Vec3 location = !(closest instanceof ItemEntity) && !(closest instanceof ItemFrame) ? closestHit : closest.getBoundingBox().getCenter();
         return new EntityHitResult(closest, location);
      }
   }

   private static String kindOf(Entity entity) {
      if (entity instanceof Player) {
         return "player";
      } else {
         return !(entity instanceof ItemEntity) && !(entity instanceof ItemFrame) ? "entity" : "item";
      }
   }

   private static String iconOf(Entity entity) {
      if (entity instanceof ItemEntity item) {
         return itemId(item.getItem());
      } else {
         return entity instanceof ItemFrame frame ? itemId(frame.getItem()) : "";
      }
   }

   private static String itemId(ItemStack stack) {
      return stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
   }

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
      } else if (entity instanceof ItemFrame frame) {
         return frame.getItem().isEmpty() ? "Item Frame" : stackLabel(frame.getItem());
      } else {
         return entity.getDisplayName().getString();
      }
   }
}
