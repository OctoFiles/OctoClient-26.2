package dev.octoclient.network;

import dev.octoclient.module.cosmetics.AccessoryDesigns;
import dev.octoclient.module.cosmetics.AuraDesigns;
import dev.octoclient.module.cosmetics.BandanaDesigns;
import dev.octoclient.module.cosmetics.CosmeticCatalog;
import dev.octoclient.module.cosmetics.HatDesigns;
import dev.octoclient.module.cosmetics.WingDesigns;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class CosmeticSyncServer {
   private static final Map<UUID, CosmeticLoadout> LOADOUTS = new HashMap<>();
   private static boolean initialized;

   private CosmeticSyncServer() {
   }

   public static void initialize() {
      if (!initialized) {
         initialized = true;
         ServerPlayNetworking.registerGlobalReceiver(
            CosmeticPayloads.UPDATE_TYPE, (payload, context) -> context.server().execute(() -> update(context.server(), context.player(), payload.loadout()))
         );
         ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> {
            for (Entry<UUID, CosmeticLoadout> entry : LOADOUTS.entrySet()) {
               send(handler.player, new CosmeticPayloads.CosmeticStatePayload(entry.getKey(), entry.getValue().encode()));
            }
         });
         ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> {
            UUID playerId = handler.player.getUUID();
            if (LOADOUTS.remove(playerId) != null) {
               broadcast(server, new CosmeticPayloads.CosmeticStatePayload(playerId, ""));
            }
         });
         ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)server -> LOADOUTS.clear());
         ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> LOADOUTS.clear());
      }
   }

   private static void update(MinecraftServer server, ServerPlayer player, String rawLoadout) {
      CosmeticLoadout loadout = CosmeticLoadout.decode(rawLoadout);
      if (!isValid(loadout)) {
         System.err.println("[OctoClient] Rejected invalid cosmetic sync from " + player.getGameProfile().name());
      } else {
         UUID playerId = player.getUUID();
         if (loadout.isEmpty()) {
            if (LOADOUTS.remove(playerId) == null) {
               return;
            }
         } else {
            LOADOUTS.put(playerId, loadout);
         }

         broadcast(server, new CosmeticPayloads.CosmeticStatePayload(playerId, loadout.isEmpty() ? "" : loadout.encode()));
      }
   }

   private static boolean isValid(CosmeticLoadout loadout) {
      if (!loadout.bandana().isEmpty() && !BandanaDesigns.names().contains(loadout.bandana())) {
         return false;
      } else if (!loadout.wings().isEmpty() && !WingDesigns.names().contains(loadout.wings())) {
         return false;
      } else if (!loadout.accessory().isEmpty() && !AccessoryDesigns.names().contains(loadout.accessory())) {
         return false;
      } else if (!loadout.hatDesign().isEmpty() && !HatDesigns.names().contains(loadout.hatDesign())) {
         return false;
      } else if (!CosmeticCatalog.isValidSelection(loadout.catalogSelection())) {
         return false;
      } else {
         return loadout.minimeSkinUser().isEmpty()
               || loadout.minimeSkinUser().matches("[A-Za-z0-9_]{1,16}") && AccessoryDesigns.usesMinecraftSkin(loadout.accessory())
            ? !loadout.aura() || AuraDesigns.isValid(loadout.auraShape())
            : false;
      }
   }

   private static void broadcast(MinecraftServer server, CosmeticPayloads.CosmeticStatePayload payload) {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         send(player, payload);
      }
   }

   private static void send(ServerPlayer player, CosmeticPayloads.CosmeticStatePayload payload) {
      if (ServerPlayNetworking.canSend(player, CosmeticPayloads.STATE_TYPE)) {
         ServerPlayNetworking.send(player, payload);
      }
   }
}
