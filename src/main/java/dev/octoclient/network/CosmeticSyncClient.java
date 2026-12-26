package dev.octoclient.network;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.cosmetics.Accessory;
import dev.octoclient.module.cosmetics.Aura;
import dev.octoclient.module.cosmetics.Bandana;
import dev.octoclient.module.cosmetics.Cape;
import dev.octoclient.module.cosmetics.CatalogCosmetic;
import dev.octoclient.module.cosmetics.CosmeticCatalog;
import dev.octoclient.module.cosmetics.CosmeticPart;
import dev.octoclient.module.cosmetics.Halo;
import dev.octoclient.module.cosmetics.Hat;
import dev.octoclient.module.cosmetics.HatDesign;
import dev.octoclient.module.cosmetics.Wings;
import dev.octoclient.module.render.Nametags;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Join;
import net.minecraft.client.Minecraft;

public final class CosmeticSyncClient {
   private static final Map<UUID, CosmeticLoadout> REMOTE = new ConcurrentHashMap<>();
   private static volatile CosmeticLoadout local = CosmeticLoadout.EMPTY;
   private static CosmeticLoadout lastSent;
   private static boolean initialized;
   private static boolean buildFailureLogged;

   private CosmeticSyncClient() {
   }

   public static void initialize() {
      if (!initialized) {
         initialized = true;
         ClientPlayNetworking.registerGlobalReceiver(CosmeticPayloads.STATE_TYPE, (payload, context) -> context.client().execute(() -> updateRemote(payload)));
         ClientPlayConnectionEvents.JOIN.register((Join)(handler, sender, client) -> {
            lastSent = null;
            CosmeticApi.reset();
         });
         ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
            REMOTE.clear();
            lastSent = null;
            CosmeticApi.reset();
         });
         ClientTickEvents.END_CLIENT_TICK.register(CosmeticSyncClient::tick);
      }
   }

   public static CosmeticLoadout localLoadout() {
      return local;
   }

   public static CosmeticLoadout remoteLoadout(UUID playerId) {
      CosmeticLoadout relayed = REMOTE.get(playerId);
      if (relayed != null) {
         return relayed;
      } else {
         CosmeticLoadout shared = CosmeticApi.cached(playerId);
         return shared == null ? CosmeticLoadout.EMPTY : shared;
      }
   }

   private static void tick(Minecraft client) {
      CosmeticLoadout previous = local;
      CosmeticLoadout built = null;

      try {
         built = buildLocalLoadout();
      } catch (RuntimeException var4) {
         if (!buildFailureLogged) {
            buildFailureLogged = true;
            System.out.println("[OctoClient] Kosmetik-Loadout konnte nicht gebaut werden: " + var4);
            var4.printStackTrace();
         }
      }

      if (built != null) {
         local = built;
         if (!local.equals(previous)) {
            logActiveCosmetics();
         }
      }

      CosmeticApi.tick(client);
      if (client.player == null || client.getConnection() == null) {
         lastSent = null;
      } else if (!local.equals(lastSent)) {
         if (ClientPlayNetworking.canSend(CosmeticPayloads.UPDATE_TYPE)) {
            ClientPlayNetworking.send(new CosmeticPayloads.CosmeticUpdatePayload(local.encode()));
         }

         lastSent = local;
      }
   }

   private static void logActiveCosmetics() {
      StringBuilder enabled = new StringBuilder();

      for (Module module : ModuleManager.get().getModules()) {
         if (module.isEnabled() && (module instanceof CosmeticPart || module instanceof CatalogCosmetic)) {
            enabled.append(module.getName()).append("; ");
         }
      }

      System.out.println("[OctoClient] Kosmetik aktiv: " + (enabled.length() == 0 ? "nichts" : enabled.toString()) + "=> " + local.encode());
   }

   private static CosmeticLoadout buildLocalLoadout() {
      ModuleManager manager = ModuleManager.get();
      List<Module> modules = manager.getModules();
      List<CosmeticCatalog.Entry> catalogEntries = new ArrayList<>();
      Cape selectedCape = null;
      Bandana selectedBandana = null;
      Wings selectedWings = null;
      Accessory selectedAccessory = null;
      HatDesign selectedHatDesign = null;
      Aura selectedAura = null;

      for (Module module : modules) {
         if (module instanceof CatalogCosmetic cosmetic) {
            if (cosmetic.isEnabled()) {
               catalogEntries.add(cosmetic.entry());
            }
         } else if (selectedCape == null && module instanceof Cape cape && cape.isEnabled()) {
            selectedCape = cape;
         } else if (selectedBandana == null && module instanceof Bandana bandana && bandana.isEnabled()) {
            selectedBandana = bandana;
         } else if (selectedWings == null && module instanceof Wings wings && wings.isEnabled()) {
            selectedWings = wings;
         } else if (selectedAccessory == null && module instanceof Accessory accessory && accessory.isEnabled()) {
            selectedAccessory = accessory;
         } else if (selectedHatDesign == null && module instanceof HatDesign design && design.isEnabled()) {
            selectedHatDesign = design;
         } else if (selectedAura == null && module instanceof Aura aura && aura.isEnabled()) {
            selectedAura = aura;
         }
      }

      String catalogSelection = CosmeticCatalog.encodeSelection(catalogEntries);
      String cape = selectedCape == null ? "" : selectedCape.fileName();
      String capeSettings = selectedCape == null ? "" : CapeSettings.from(selectedCape).encode();
      String bandana = selectedBandana == null ? "" : selectedBandana.getName();
      String wings = selectedWings == null ? "" : selectedWings.designName();
      String accessory = selectedAccessory == null ? "" : selectedAccessory.designName();
      String minimeSkinUser = selectedAccessory == null ? "" : selectedAccessory.minecraftUser();
      Hat hat = manager.byName("Hat", Hat.class).orElse(null);
      String hatDesign = selectedHatDesign == null ? "" : selectedHatDesign.designName();
      Halo halo = manager.byName("Halo", Halo.class).orElse(null);
      return new CosmeticLoadout(
         bandana,
         wings,
         hat != null && hat.isEnabled() || selectedHatDesign != null,
         hat == null ? 0 : hat.color.getValue(),
         halo != null && halo.isEnabled(),
         halo == null ? 0 : halo.color.getValue(),
         selectedAura != null,
         selectedAura == null ? 0 : selectedAura.color.getValue(),
         selectedAura == null ? "Ring" : selectedAura.designName(),
         cape,
         accessory,
         hatDesign,
         minimeSkinUser,
         catalogSelection,
         Nametags.isEnabledForSync(),
         Nametags.showHealthForSync(),
         Nametags.showDistanceForSync(),
         Nametags.colorForSync(),
         Nametags.animationForSync(),
         Nametags.animationHeightForSync(),
         capeSettings
      );
   }

   private static void updateRemote(CosmeticPayloads.CosmeticStatePayload payload) {
      if (payload.loadout().isEmpty()) {
         REMOTE.remove(payload.playerId());
      } else {
         CosmeticLoadout loadout = CosmeticLoadout.decode(payload.loadout());
         if (loadout.isEmpty()) {
            REMOTE.remove(payload.playerId());
         } else {
            REMOTE.put(payload.playerId(), loadout);
         }
      }
   }
}
