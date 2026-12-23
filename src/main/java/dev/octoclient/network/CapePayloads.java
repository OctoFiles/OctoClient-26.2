package dev.octoclient.network;

import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public final class CapePayloads {
   private static final Identifier UPDATE_ID = Identifier.fromNamespaceAndPath("octoclient", "cape_update");
   private static final Identifier STATE_ID = Identifier.fromNamespaceAndPath("octoclient", "cape_state");
   public static final Type<CapePayloads.CapeUpdatePayload> UPDATE_TYPE = new Type<>(UPDATE_ID);
   public static final Type<CapePayloads.CapeStatePayload> STATE_TYPE = new Type<>(STATE_ID);
   private static final StreamCodec<RegistryFriendlyByteBuf, CapePayloads.CapeUpdatePayload> UPDATE_CODEC = StreamCodec.of((buf, payload) -> {
      buf.writeUtf(payload.capeId(), 64);
      writeSettings(buf, payload.settings());
   }, buf -> new CapePayloads.CapeUpdatePayload(buf.readUtf(64), readSettings(buf)));
   private static final StreamCodec<RegistryFriendlyByteBuf, CapePayloads.CapeStatePayload> STATE_CODEC = StreamCodec.of((buf, payload) -> {
      buf.writeUUID(payload.playerId());
      buf.writeUtf(payload.capeId(), 64);
      writeSettings(buf, payload.settings());
   }, buf -> new CapePayloads.CapeStatePayload(buf.readUUID(), buf.readUtf(64), readSettings(buf)));

   private static void writeSettings(RegistryFriendlyByteBuf buf, CapeSettings settings) {
      buf.writeUtf((settings == null ? CapeSettings.DEFAULT : settings).encode(), 128);
   }

   private static CapeSettings readSettings(RegistryFriendlyByteBuf buf) {
      return CapeSettings.decode(buf.readUtf(128));
   }

   private CapePayloads() {
   }

   public static void registerTypes() {
      PayloadTypeRegistry.serverboundPlay().register(UPDATE_TYPE, UPDATE_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(STATE_TYPE, STATE_CODEC);
   }

   public static record CapeStatePayload(UUID playerId, String capeId, CapeSettings settings) implements CustomPacketPayload {
      public CapeStatePayload(UUID playerId, String capeId) {
         this(playerId, capeId, CapeSettings.DEFAULT);
      }

      @Override
      public Type<? extends CustomPacketPayload> type() {
         return CapePayloads.STATE_TYPE;
      }
   }

   public static record CapeUpdatePayload(String capeId, CapeSettings settings) implements CustomPacketPayload {
      public CapeUpdatePayload(String capeId) {
         this(capeId, CapeSettings.DEFAULT);
      }

      @Override
      public Type<? extends CustomPacketPayload> type() {
         return CapePayloads.UPDATE_TYPE;
      }
   }
}
