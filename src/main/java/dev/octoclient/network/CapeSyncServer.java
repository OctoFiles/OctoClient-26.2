package dev.octoclient.network;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class CapeSyncServer {
   private static final Set<String> ALLOWED_CAPES = Set.of(
      "68f25dab817305fac760fc8e.gif",
      "68f25e6a817305fac760fed9.gif",
      "68f2800084c544a757d23ea1.gif",
      "68f30a718ac4a645dc51ccaf.png",
      "68fe6fbe8ac4a645dc529ee7.gif",
      "6a236be691b47a1fbef95266.gif",
      "skinmc-cape.png"
   );
   private static final Map<UUID, CapePayloads.CapeStatePayload> CAPES = new HashMap<>();
   private static boolean initialized;

   private CapeSyncServer() {
   }

   public static void initialize() {
      if (!initialized) {
         initialized = true;
         ServerPlayNetworking.registerGlobalReceiver(
            CapePayloads.UPDATE_TYPE, (payload, context) -> context.server().execute(() -> update(context.server(), context.player(), payload))
         );
         ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> {
            for (CapePayloads.CapeStatePayload payload : CAPES.values()) {
               send(handler.player, payload);
            }
         });
         ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> {
            UUID playerId = handler.player.getUUID();
            if (CAPES.remove(playerId) != null) {
               broadcast(server, new CapePayloads.CapeStatePayload(playerId, "", CapeSettings.DEFAULT));
            }
         });
         ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)server -> CAPES.clear());
         ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> CAPES.clear());
      }
   }

   private static void update(MinecraftServer server, ServerPlayer player, CapePayloads.CapeUpdatePayload payload) {
      String capeId = payload.capeId();
      if (!capeId.isEmpty() && !ALLOWED_CAPES.contains(capeId)) {
         System.err.println("[OctoClient] Rejected invalid cape sync id from " + player.getGameProfile().name());
      } else {
         UUID playerId = player.getUUID();
         if (capeId.isEmpty()) {
            CAPES.remove(playerId);
         } else {
            CAPES.put(playerId, new CapePayloads.CapeStatePayload(playerId, capeId, payload.settings()));
         }

         broadcast(server, new CapePayloads.CapeStatePayload(playerId, capeId, payload.settings()));
      }
   }

   private static void broadcast(MinecraftServer server, CapePayloads.CapeStatePayload payload) {
      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         send(player, payload);
      }
   }

   private static void send(ServerPlayer player, CapePayloads.CapeStatePayload payload) {
      if (ServerPlayNetworking.canSend(player, CapePayloads.STATE_TYPE)) {
         ServerPlayNetworking.send(player, payload);
      }
   }
}
