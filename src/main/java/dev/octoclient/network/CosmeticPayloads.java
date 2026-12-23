package dev.octoclient.network;

import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public final class CosmeticPayloads {
   private static final Identifier UPDATE_ID = Identifier.fromNamespaceAndPath("octoclient", "cosmetic_update");
   private static final Identifier STATE_ID = Identifier.fromNamespaceAndPath("octoclient", "cosmetic_state");
   private static final int MAX_LENGTH = 1024;
   public static final Type<CosmeticPayloads.CosmeticUpdatePayload> UPDATE_TYPE = new Type<>(UPDATE_ID);
   public static final Type<CosmeticPayloads.CosmeticStatePayload> STATE_TYPE = new Type<>(STATE_ID);
   private static final StreamCodec<RegistryFriendlyByteBuf, CosmeticPayloads.CosmeticUpdatePayload> UPDATE_CODEC = StreamCodec.of(
      (buf, payload) -> buf.writeUtf(payload.loadout(), 1024), buf -> new CosmeticPayloads.CosmeticUpdatePayload(buf.readUtf(1024))
   );
   private static final StreamCodec<RegistryFriendlyByteBuf, CosmeticPayloads.CosmeticStatePayload> STATE_CODEC = StreamCodec.of((buf, payload) -> {
      buf.writeUUID(payload.playerId());
      buf.writeUtf(payload.loadout(), 1024);
   }, buf -> new CosmeticPayloads.CosmeticStatePayload(buf.readUUID(), buf.readUtf(1024)));

   private CosmeticPayloads() {
   }

   public static void registerTypes() {
      PayloadTypeRegistry.serverboundPlay().register(UPDATE_TYPE, UPDATE_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(STATE_TYPE, STATE_CODEC);
   }

   public static record CosmeticStatePayload(UUID playerId, String loadout) implements CustomPacketPayload {
      @Override
      public Type<? extends CustomPacketPayload> type() {
         return CosmeticPayloads.STATE_TYPE;
      }
   }

   public static record CosmeticUpdatePayload(String loadout) implements CustomPacketPayload {
      @Override
      public Type<? extends CustomPacketPayload> type() {
         return CosmeticPayloads.UPDATE_TYPE;
      }
   }
}
