package com.nnpg.glazed.antivanish;

import com.mojang.brigadier.suggestion.Suggestion;
import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.modules.main.AdminHud;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundCommandSuggestionsPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundCommandSuggestionPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Entry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class AntiVanish extends Module {
   private static final String PROBE_COMMAND = "minecraft:msg";
   private static final long SIGNAL_WINDOW_MS = 15000L;
   private static final long DETECTION_TTL_MS = 20000L;
   private static final long CRITICAL_COOLDOWN_MS = 12000L;
   private static final long ANNOUNCE_COOLDOWN_MS = 1500L;
   private static final long ANNOUNCE_WINDOW_MS = 4000L;
   private static final int MAX_ANNOUNCE_PER_WINDOW = 6;
   private static final int MAX_OBSERVATIONS_PER_TICK = 512;
   private static final int CRITICAL_SCORE = 35;
   private static final long SELF_PLACE_TTL_MS = 6000L;
   private static final long CONTAINER_SELF_GRACE_MS = 2500L;
   private static final long RECENT_MESSAGE_TTL_MS = 8000L;
   private static final long TRUSTED_LISTED_MS = 1500L;
   private static final double SENSOR_RANGE = 64.0;
   private final StaffRoster roster = new StaffRoster();
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgDisplay = this.settings.createGroup("Display");
   private final Setting<Boolean> completionProbe = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("completion-probe")
            .description("Asks the server for the /msg name list every few seconds to find staff that are hidden from tab but still targetable.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> chatNotify = this.sgDisplay
      .add(new BoolSetting.Builder().name("chat-notify").description("Prints detections in chat.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> showHud = this.sgDisplay
      .add(new BoolSetting.Builder().name("show-hud").description("Draws the active detections in the top left.").defaultValue(Boolean.valueOf(true)).build());
   private final ConcurrentLinkedQueue<AntiVanish.Observation> observations = new ConcurrentLinkedQueue<>();
   private final Map<UUID, AntiVanish.KnownPlayer> knownPlayers = new HashMap<>();
   private final Map<String, AntiVanish.Detection> detections = new LinkedHashMap<>();
   private final Map<String, Long> signalCooldowns = new HashMap<>();
   private final Map<String, Long> announceCooldowns = new HashMap<>();
   private final Deque<Long> announceTimes = new ArrayDeque<>();
   private final Map<Long, Long> selfPlacedBlocks = new ConcurrentHashMap<>();
   private final Map<UUID, Long> confirmedDepartures = new HashMap<>();
   private final Map<Long, Long> automatedMechanisms = new HashMap<>();
   private final Map<String, Deque<Long>> weakParticleBursts = new HashMap<>();
   private final Deque<AntiVanish.Signal> signals = new ArrayDeque<>();
   private final Deque<AntiVanish.ExplosionEvent> recentExplosions = new ArrayDeque<>();
   private final Deque<AntiVanish.PendingVanish> pendingVanishes = new ArrayDeque<>();
   private final Map<String, AntiVanish.HiddenSpell> hiddenSpells = new LinkedHashMap<>();
   private final Deque<AntiVanish.RecentMessage> recentMessages = new ArrayDeque<>();
   private final Map<UUID, Long> listedSinceMs = new HashMap<>();
   private final Set<Integer> completionRequestIds = ConcurrentHashMap.newKeySet();
   private final Set<UUID> pendingChimes = new HashSet<>();
   private final ShardTracker shard = new ShardTracker();
   private volatile List<String> pendingCompletionNames;
   private volatile long lastLocalActionMs;
   private boolean serverSendsLeaveMessages;
   private int nextCompletionId = 30000;
   private int tickCounter;
   private long lastContainerActivityMs;
   private long lastCriticalMs;
   private long criticalUntilMs;
   private String criticalWatcher = "";
   private UUID ghostId;
   private String ghostName;

   public AntiVanish() {
      super(GlazedAddon.CATEGORY, "glazed-anti-vanish", "Tells you when a vanished staff member is watching you.");
   }

   @Override
   public String getInfoString() {
      long now = System.currentTimeMillis();
      int live = 0;

      for (AntiVanish.Detection detection : this.detections.values()) {
         if (detection.expiresAt > now && detectionWorthShowing(detection)) {
            live++;
         }
      }

      return live == 0 ? null : Integer.toString(live);
   }

   @Override
   public void onActivate() {
      this.resetRuntime();
      this.refreshRoster();
      if (this.mc.player != null && this.mc.level != null) {
         this.trackListedPlayers();
      }
   }

   private void refreshRoster() {
      this.roster.setNames(AdminHud.sharedNames());
      this.roster.setStarsEnabled(!AdminHud.namesOnly());
   }

   @Override
   public void onDeactivate() {
      this.resetRuntime();
      this.roster.clearLearned();
   }

   @EventHandler
   private void onTick(TickEvent.Post event) {
      if (this.mc.player != null && this.mc.level != null && this.mc.getConnection() != null) {
         if (this.shard.moved(this.mc)) {
            this.resetRuntime();
         }

         this.playPendingChime();
         this.tickCounter++;
         if (this.mc.player.containerMenu != this.mc.player.inventoryMenu) {
            this.lastContainerActivityMs = System.currentTimeMillis();
         }

         this.drainObservations();
         this.processPendingVanishes();
         this.processCompletionProbe();
         if (this.completionProbe.get() && this.tickCounter % 100 == 0) {
            this.sendCompletionProbe();
         }

         if (this.tickCounter % 10 == 0) {
            this.trackListedPlayers();
            this.reviewSpells();
         }

         if (this.tickCounter % 5 == 0) {
            this.scanInvisiblePlayers();
         }

         this.pruneState();
      } else {
         this.resetRuntime();
      }
   }

   @EventHandler
   private void onRender2D(Render2DEvent event) {
      if (this.showHud.get() && this.mc.player != null) {
         List<AntiVanish.HudEntry> entries = this.hudSnapshot();
         if (!entries.isEmpty()) {
            double gs = (double)this.mc.getWindow().getGuiScale();
            TextRenderer text = TextRenderer.get();
            text.begin(event.graphics, 0.9 * gs);
            double x = 8.0 * gs;
            double y = 8.0 * gs;
            double lineHeight = text.getHeight(true) + 3.0 * gs;
            text.render("ANTI VANISH", x, y, new Color(160, 164, 172, 255), true);
            y += lineHeight;

            for (AntiVanish.HudEntry entry : entries) {
               boolean alert = "CRITICAL".equalsIgnoreCase(entry.name());
               Color tagColor = alert ? new Color(255, 85, 85, 255) : new Color(255, 170, 0, 255);
               String tag = hudTag(entry);
               text.render(tag, x, y, tagColor, true);
               text.render(hudValue(entry), x + text.getWidth(tag + "  ", true), y, new Color(255, 255, 255, 255), true);
               y += lineHeight;
            }

            text.end();
         }
      }
   }

   @EventHandler
   private void onPacketSend(PacketEvent.Send event) {
      this.handleOutbound(event.packet);
   }

   @EventHandler
   private void onPacketReceive(PacketEvent.Receive event) {
      if (this.handleInbound(event.packet)) {
         event.cancel();
      }
   }

   private void handleOutbound(Packet<?> packet) {
      if (packet != null) {
         if (packet instanceof ServerboundUseItemOnPacket useOn) {
            this.lastLocalActionMs = System.currentTimeMillis();
            BlockHitResult hitResult = useOn.getHitResult();
            if (hitResult != null && hitResult.getBlockPos() != null) {
               long until = System.currentTimeMillis() + 6000L;
               BlockPos hit = hitResult.getBlockPos();
               BlockPos adjacent = hit.relative(hitResult.getDirection());
               this.selfPlacedBlocks.put(hit.asLong(), until);
               this.selfPlacedBlocks.put(adjacent.asLong(), until);
               String itemPath = "";
               if (this.mc.player != null && useOn.getHand() != null) {
                  Identifier itemId = BuiltInRegistries.ITEM.getKey(this.mc.player.getItemInHand(useOn.getHand()).getItem());
                  itemPath = AntiVanishHeuristics.path(itemId == null ? "" : itemId.toString());
               }

               markSelfMultiBlockFootprint(hit, itemPath, this.selfPlacedBlocks, until);
               markSelfMultiBlockFootprint(adjacent, itemPath, this.selfPlacedBlocks, until);
            }
         } else {
            if (packet instanceof ServerboundPlayerActionPacket
               || packet instanceof ServerboundUseItemPacket
               || packet instanceof ServerboundInteractPacket
               || packet instanceof ServerboundSwingPacket) {
               this.lastLocalActionMs = System.currentTimeMillis();
            }
         }
      }
   }

   static void markSelfMultiBlockFootprint(BlockPos pos, String path, Map<Long, Long> targets, long until) {
      if (pos != null && targets != null) {
         targets.put(pos.asLong(), until);
         String id = path == null ? "" : path;
         boolean vertical = id.endsWith("_door") && !id.endsWith("trapdoor")
            || id.contains("sunflower")
            || id.contains("lilac")
            || id.contains("rose_bush")
            || id.contains("peony")
            || id.contains("tall_grass")
            || id.contains("large_fern")
            || id.contains("pitcher_plant");
         if (vertical) {
            targets.put(pos.above().asLong(), until);
            targets.put(pos.below().asLong(), until);
         }

         if (id.endsWith("_bed")) {
            targets.put(pos.offset(1, 0, 0).asLong(), until);
            targets.put(pos.offset(-1, 0, 0).asLong(), until);
            targets.put(pos.offset(0, 0, 1).asLong(), until);
            targets.put(pos.offset(0, 0, -1).asLong(), until);
         }
      }
   }

   private boolean handleInbound(Packet<?> packet) {
      if (packet instanceof ClientboundBundlePacket bundle) {
         for (Packet<?> sub : bundle.subPackets()) {
            this.handleInbound(sub);
         }

         return false;
      } else {
         if (packet instanceof ClientboundPlayerInfoRemovePacket remove) {
            if (remove.profileIds().size() < 4) {
               for (UUID id : remove.profileIds()) {
                  this.observations.offer(AntiVanish.Observation.tabRemove(id));
               }
            }
         } else {
            if (packet instanceof ClientboundPlayerInfoUpdatePacket info && info.actions().contains(Action.UPDATE_LISTED)) {
               int unlisted = 0;

               for (Entry entry : info.entries()) {
                  if (entry != null && !entry.listed()) {
                     unlisted++;
                  }
               }

               if (unlisted > 0 && unlisted < 4) {
                  for (Entry entryx : info.entries()) {
                     if (entryx != null && !entryx.listed()) {
                        this.observations.offer(AntiVanish.Observation.tabHide(entryx.profileId()));
                     }
                  }
               }

               return false;
            }

            if (packet instanceof ClientboundPlayerInfoUpdatePacket info && info.actions().contains(Action.UPDATE_GAME_MODE)) {
               this.queueGamemodeUpdates(info);
               return false;
            }

            if (packet instanceof ClientboundSystemChatPacket chat) {
               String text = chat.content() == null ? "" : chat.content().getString();
               if (!text.isBlank()) {
                  this.observations.offer(AntiVanish.Observation.systemChat(text));
               }

               String departedName = departedPlayerName(chat.content());
               if (!departedName.isBlank()) {
                  this.observations.offer(AntiVanish.Observation.playerLeft(departedName));
               }
            } else {
               if (packet instanceof ClientboundCommandSuggestionsPacket suggestions && this.completionRequestIds.remove(suggestions.id())) {
                  List<String> names = new ArrayList<>();

                  for (Suggestion suggestion : suggestions.toSuggestions().getList()) {
                     String textx = suggestion.getText();
                     if (textx != null && !textx.isBlank()) {
                        names.add(textx.trim());
                     }
                  }

                  this.pendingCompletionNames = names;
                  return true;
               }

               if (packet instanceof ClientboundSetEntityDataPacket metadata) {
                  this.observations.offer(AntiVanish.Observation.entityMetadata(metadata.id()));
               } else if (packet instanceof ClientboundExplodePacket explosion) {
                  this.observations.offer(AntiVanish.Observation.explosion(explosion.center(), explosion.radius()));
               } else if (packet instanceof ClientboundSoundEntityPacket sound) {
                  this.observations.offer(AntiVanish.Observation.entitySound(sound.getId(), soundId(sound.getSound().value().location())));
               } else if (packet instanceof ClientboundLevelParticlesPacket particles) {
                  Identifier id = BuiltInRegistries.PARTICLE_TYPE.getKey(particles.getParticle().getType());
                  this.observations
                     .offer(
                        AntiVanish.Observation.position(
                           AntiVanish.ObservationType.PARTICLE, particles.getX(), particles.getY(), particles.getZ(), id == null ? "" : id.toString()
                        )
                     );
               } else if (packet instanceof ClientboundSoundPacket sound) {
                  this.observations
                     .offer(
                        AntiVanish.Observation.position(
                           AntiVanish.ObservationType.POSITIONAL_SOUND, sound.getX(), sound.getY(), sound.getZ(), soundId(sound.getSound().value().location())
                        )
                     );
               }
            }
         }

         return false;
      }
   }

   private List<AntiVanish.HudEntry> hudSnapshot() {
      long now = System.currentTimeMillis();
      List<AntiVanish.HudEntry> out = new ArrayList<>();
      if (now < this.criticalUntilMs) {
         out.add(new AntiVanish.HudEntry("CRITICAL", this.criticalWatcher));
      }

      Set<String> seenRows = new HashSet<>();
      List<AntiVanish.Detection> sorted = new ArrayList<>();

      for (AntiVanish.Detection detection : this.detections.values()) {
         if (detection.expiresAt > now && detectionWorthShowing(detection)) {
            sorted.add(detection);
         }
      }

      sorted.sort(Comparator.<AntiVanish.Detection>comparingInt(d -> d.score).reversed().thenComparing(d -> d.name, String.CASE_INSENSITIVE_ORDER));
      int added = 0;

      for (AntiVanish.Detection detectionx : sorted) {
         if (added >= 4) {
            break;
         }

         AntiVanish.HudEntry entry = new AntiVanish.HudEntry(detectionx.name, detectionx.reason);
         if (seenRows.add(hudTag(entry) + "\u0000" + hudValue(entry))) {
            out.add(entry);
            added++;
         }
      }

      return out;
   }

   private static boolean detectionWorthShowing(AntiVanish.Detection detection) {
      if (detection == null) {
         return false;
      } else {
         String name = detection.name == null ? "" : detection.name.trim();
         return !name.isBlank() && !"Unknown".equalsIgnoreCase(name) && !"You".equalsIgnoreCase(name) && !"CRITICAL".equalsIgnoreCase(name);
      }
   }

   private static String hudTag(AntiVanish.HudEntry entry) {
      if (entry == null) {
         return "WATCH";
      } else if ("CRITICAL".equalsIgnoreCase(entry.name())) {
         return "ALERT";
      } else {
         String lower = entry.reason() == null ? "" : entry.reason().toLowerCase(Locale.ROOT);
         if (lower.startsWith("vanish event")) {
            return "VANISH";
         } else if (lower.startsWith("invisible entity")) {
            return "INVIS";
         } else if (lower.startsWith("suspicious sound")) {
            return "SOUND";
         } else {
            return lower.startsWith("ghost particle") ? "PARTICLE" : "WATCH";
         }
      }
   }

   private static String hudValue(AntiVanish.HudEntry entry) {
      if (entry == null) {
         return "Staff";
      } else if ("CRITICAL".equalsIgnoreCase(entry.name())) {
         return shortName(entry.reason());
      } else {
         String name = entry.name() == null ? "" : entry.name().trim();
         return !name.isBlank() && !"Unknown".equalsIgnoreCase(name) && !"You".equalsIgnoreCase(name) ? shortName(name) : "Staff";
      }
   }

   private static String shortName(String name) {
      String shown = name == null ? "" : name.trim();
      return shown.length() <= 16 ? shown : shown.substring(0, 16);
   }

   private void drainObservations() {
      AntiVanish.Observation observation;
      for (int i = 0; i < 512 && (observation = this.observations.poll()) != null; i++) {
         this.processObservation(observation);
      }

      while (this.observations.size() > 4096) {
         this.observations.poll();
      }
   }

   private void processObservation(AntiVanish.Observation observation) {
      switch (observation.type) {
         case TAB_REMOVE:
            this.handleTabRemoval(observation.profileId);
            break;
         case TAB_HIDE:
            this.handleTabHidden(observation.profileId);
            break;
         case PLAYER_LEFT:
            this.serverSendsLeaveMessages = true;
            this.confirmDeparture(observation.detail);
            break;
         case SYSTEM_CHAT:
            this.cacheRecentMessage(observation.detail);
            break;
         case ENTITY_METADATA:
            this.inspectInvisibleEntity(observation.entityId);
            break;
         case POSITIONAL_SOUND:
            this.inspectPositionalSound(observation);
            break;
         case ENTITY_SOUND:
            this.inspectEntitySound(observation);
            break;
         case PARTICLE:
            this.inspectParticle(observation);
            break;
         case EXPLOSION:
            this.rememberExplosion(observation);
            break;
         case GAMEMODE:
            this.announceGamemode(observation.profileId, observation.detail);
      }
   }

   private void trackListedPlayers() {
      if (this.mc.getConnection() != null) {
         this.refreshRoster();
         long now = System.currentTimeMillis();

         for (PlayerInfo info : this.mc.getConnection().getListedOnlinePlayers()) {
            if (info != null && info.getProfile() != null && info.getProfile().id() != null) {
               UUID uuid = info.getProfile().id();
               if (this.mc.player == null || !this.mc.player.getUUID().equals(uuid)) {
                  this.listedSinceMs.putIfAbsent(uuid, now);
                  String name = info.getProfile().name();
                  if (name != null) {
                     this.roster.learnFromTab(name, info.getTabListDisplayName());
                  }

                  if (name != null && !this.knownPlayers.containsKey(uuid)) {
                     this.knownPlayers.put(uuid, new AntiVanish.KnownPlayer(uuid, name));
                  }

                  if (name != null && !this.hiddenSpells.isEmpty()) {
                     this.endSpell(name, false, 1000L);
                  }
               }
            }
         }

         if (this.listedSinceMs.size() > 1024 || this.knownPlayers.size() > 1024) {
            Set<UUID> connected = new HashSet<>();

            for (PlayerInfo infox : this.mc.getConnection().getOnlinePlayers()) {
               if (infox != null && infox.getProfile() != null) {
                  connected.add(infox.getProfile().id());
               }
            }

            this.listedSinceMs.keySet().retainAll(connected);
            this.knownPlayers.keySet().retainAll(connected);
         }
      }
   }

   private boolean trustedListed(UUID uuid) {
      Long since = uuid == null ? null : this.listedSinceMs.get(uuid);
      return since != null && System.currentTimeMillis() - since >= 1500L;
   }

   private boolean credibleSubject(UUID uuid, String name) {
      return uuid != null && AntiVanishText.isUsername(name) && this.roster.isStaffName(name) && this.trustedListed(uuid);
   }

   private void handleTabRemoval(UUID uuid) {
      if (uuid != null && !this.mc.player.getUUID().equals(uuid)) {
         String name = this.knownName(uuid);
         if (this.credibleSubject(uuid, name) && AntiVanishText.isPlausiblePlayerName(name)) {
            this.pendingVanishes.removeIf(pending -> pending.uuid.equals(uuid));
            this.pendingVanishes.addLast(new AntiVanish.PendingVanish(uuid, name, this.tickCounter + 20));
         }
      }
   }

   private void handleTabHidden(UUID uuid) {
      if (uuid != null && !this.mc.player.getUUID().equals(uuid)) {
         AntiVanish.KnownPlayer known = this.knownPlayers.get(uuid);
         String name = known != null && known.name != null ? known.name : this.knownName(uuid);
         if (this.credibleSubject(uuid, name) && AntiVanishText.isPlausiblePlayerName(name)) {
            if (!this.recentMessageNames(name)) {
               this.reportHidden(uuid, name, false, "Vanish Event: hidden from TAB", "hidden from TAB", 100);
            }
         }
      }
   }

   private String knownName(UUID uuid) {
      AntiVanish.KnownPlayer known = this.knownPlayers.get(uuid);
      if (known != null && known.name != null && !known.name.isBlank()) {
         return known.name;
      } else {
         if (this.mc.getConnection() != null) {
            PlayerInfo info = this.mc.getConnection().getPlayerInfo(uuid);
            if (info != null && info.getProfile() != null) {
               return info.getProfile().name();
            }
         }

         return null;
      }
   }

   private UUID knownUuid(String name) {
      for (AntiVanish.KnownPlayer known : this.knownPlayers.values()) {
         if (known.name.equalsIgnoreCase(name)) {
            return known.uuid;
         }
      }

      return null;
   }

   private void confirmDeparture(String displayedName) {
      long now = System.currentTimeMillis();

      for (AntiVanish.KnownPlayer known : this.knownPlayers.values()) {
         if (AntiVanishText.containsPlayerName(displayedName, known.name)) {
            this.confirmedDepartures.put(known.uuid, now + 5000L);
            this.pendingVanishes.removeIf(pending -> pending.uuid.equals(known.uuid));
            this.hiddenSpells.remove(spellKey(known.name));
            AntiVanish.Detection detection = this.detections.get(known.uuid.toString());
            if (detection != null && tabDepartureReason(detection.reason)) {
               this.detections.remove(known.uuid.toString());
            }

            this.signals
               .removeIf(
                  signal -> signal.type == AntiVanish.SignalType.VANISH && signal.subject.equalsIgnoreCase(known.name) && tabDepartureReason(signal.reason)
               );
         }
      }
   }

   private void processPendingVanishes() {
      while (!this.pendingVanishes.isEmpty() && this.pendingVanishes.peekFirst().dueTick <= this.tickCounter) {
         AntiVanish.PendingVanish pending = this.pendingVanishes.removeFirst();
         if (this.mc.getConnection().getPlayerInfo(pending.uuid) == null) {
            long now = System.currentTimeMillis();
            if (this.confirmedDepartures.getOrDefault(pending.uuid, 0L) <= now) {
               if (this.recentMessageNames(pending.name)) {
                  this.serverSendsLeaveMessages = true;
               } else {
                  Player remaining = this.mc.level.getPlayerByUUID(pending.uuid);
                  if (remaining != null && !remaining.isRemoved()) {
                     this.reportHidden(pending.uuid, pending.name, false, "Vanish Event: entity remained", "off TAB, still nearby", 100);
                  } else {
                     String reason = "Vanish Event: silent TAB disappearance";
                     int score = silentTabRemovalScore(this.serverSendsLeaveMessages);
                     if (this.serverSendsLeaveMessages) {
                        this.reportHidden(pending.uuid, pending.name, false, reason, "left TAB silently", score);
                     } else {
                        AntiVanish.RegionProof proof = this.regionProof(pending.uuid);
                        if (proof != null) {
                           this.signals.addLast(new AntiVanish.Signal(AntiVanish.SignalType.VANISH, pending.name, proof, reason, score, now));
                           this.evaluateCritical();
                        }
                     }
                  }
               }
            }
         }
      }
   }

   static int silentTabRemovalScore(boolean serverSendsLeaveMessages) {
      return serverSendsLeaveMessages ? 100 : 30;
   }

   static boolean tabDepartureReason(String reason) {
      if (reason == null) {
         return false;
      } else {
         String lower = reason.toLowerCase(Locale.ROOT);
         return lower.startsWith("vanish event:") && (lower.contains("tab") || lower.contains("entity remained") || lower.contains("no leave packet"));
      }
   }

   private void cacheRecentMessage(String text) {
      if (text != null && !text.isBlank()) {
         long now = System.currentTimeMillis();
         this.recentMessages.addLast(new AntiVanish.RecentMessage(text, now));

         while (!this.recentMessages.isEmpty() && (now - this.recentMessages.peekFirst().atMs > 8000L || this.recentMessages.size() > 64)) {
            this.recentMessages.removeFirst();
         }
      }
   }

   private boolean recentMessageNames(String name) {
      if (name != null && !name.isBlank()) {
         long now = System.currentTimeMillis();

         for (AntiVanish.RecentMessage message : this.recentMessages) {
            if (now - message.atMs <= 8000L && AntiVanishText.looksLikeLeaveMessage(message.text, name)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private void sendCompletionProbe() {
      if (this.mc.getConnection() != null) {
         int id = this.nextCompletionId++;
         if (this.nextCompletionId > 40000) {
            this.nextCompletionId = 30000;
         }

         this.completionRequestIds.add(id);

         while (this.completionRequestIds.size() > 8) {
            this.completionRequestIds.remove(this.completionRequestIds.iterator().next());
         }

         try {
            this.mc.getConnection().send(new ServerboundCommandSuggestionPacket(id, "minecraft:msg "));
         } catch (Throwable var3) {
         }
      }
   }

   private void processCompletionProbe() {
      List<String> current = this.pendingCompletionNames;
      if (current != null) {
         this.pendingCompletionNames = null;
         if (this.mc.getConnection() != null && this.mc.player != null) {
            Set<String> tabNames = new HashSet<>();

            for (PlayerInfo info : this.mc.getConnection().getOnlinePlayers()) {
               if (info != null && info.getProfile() != null && info.getProfile().name() != null) {
                  tabNames.add(info.getProfile().name().toLowerCase(Locale.ROOT));
               }
            }

            String self = this.mc.player.getName().getString();
            List<String> hidden = new ArrayList<>();

            for (String name : current) {
               if (this.roster.isStaffName(name)
                  && AntiVanishText.isPlausiblePlayerName(name)
                  && !name.equalsIgnoreCase(self)
                  && !tabNames.contains(name.toLowerCase(Locale.ROOT))
                  && !this.recentMessageNames(name)) {
                  hidden.add(name);
               }
            }

            if (!hidden.isEmpty() && hidden.size() <= 3) {
               for (String namex : hidden) {
                  this.reportHidden(this.knownUuid(namex), namex, false, "Vanish Event: hidden but targetable", "off TAB, still targetable", 90);
               }
            }
         }
      }
   }

   private static String departedPlayerName(Component component) {
      if (component == null || !(component.getContents() instanceof TranslatableContents translated)) {
         return "";
      } else if (!"multiplayer.player.left".equals(translated.getKey())) {
         return "";
      } else {
         Object[] args = translated.getArgs();
         if (args.length != 0 && args[0] != null) {
            return args[0] instanceof Component name ? name.getString() : String.valueOf(args[0]);
         } else {
            return "";
         }
      }
   }

   private void reportHidden(UUID uuid, String name, boolean spectator, String reason, String detail, int score) {
      this.upsertDetection(detectionKey(uuid, name), name, reason, score, System.currentTimeMillis() + 20000L);
      AntiVanish.HiddenSpell spell = this.hiddenSpells.get(spellKey(name));
      if (spell == null || spell.spectator != spectator) {
         this.hiddenSpells.put(spellKey(name), new AntiVanish.HiddenSpell(uuid, name, spectator, detail, this.regionProof(uuid), this.tickCounter));
      }
   }

   private void reviewSpells() {
      Iterator<AntiVanish.HiddenSpell> it = this.hiddenSpells.values().iterator();

      while (it.hasNext()) {
         AntiVanish.HiddenSpell spell = it.next();
         if (spell.spectator && this.mc.getConnection().getPlayerInfo(spell.uuid) == null) {
            it.remove();
         } else if (!spell.watched && spell.sinceTick < this.tickCounter) {
            AntiVanish.RegionProof proof = this.regionProof(spell.uuid);
            if (proof == null && !spell.told) {
               proof = spell.proof;
            }

            if (proof != null) {
               spell.told = true;
               spell.watched = true;
               this.watchingYou(spell.name, proof);
            } else if (!spell.told) {
               spell.told = true;
               this.news(spell.name, spell.how(), spell.detail);
            }
         }
      }
   }

   private boolean endSpell(String name, boolean spectator, long settleMs) {
      AntiVanish.HiddenSpell spell = this.hiddenSpells.get(spellKey(name));
      if (spell != null && spell.spectator == spectator && System.currentTimeMillis() - spell.sinceMs >= settleMs) {
         this.hiddenSpells.remove(spellKey(name));
         this.detections.remove(detectionKey(spell.uuid, spell.name));
         if (spell.told) {
            this.news(spell.name, Component.literal("is ").append(Component.literal("visible again").withStyle(ChatFormatting.GREEN)), "");
         }

         return true;
      } else {
         return false;
      }
   }

   private AntiVanish.RegionProof regionProof(UUID uuid) {
      if (uuid == null) {
         return null;
      } else {
         Player body = this.mc.level.getPlayerByUUID(uuid);
         if (body != null && body != this.mc.player) {
            return new AntiVanish.RegionProof(uuid, Math.round(body.distanceTo(this.mc.player)));
         } else {
            return AdminHud.isInYourRegion(uuid) ? new AntiVanish.RegionProof(uuid, -1) : null;
         }
      }
   }

   private static String spellKey(String name) {
      return name.toLowerCase(Locale.ROOT);
   }

   private static String detectionKey(UUID uuid, String name) {
      return uuid != null ? uuid.toString() : name;
   }

   private void scanInvisiblePlayers() {
      double rangeSq = this.sensorRangeSq();

      for (Player player : this.mc.level.players()) {
         if (player != null && player != this.mc.player && player.isInvisible() && !(player.distanceToSqr(this.mc.player) > rangeSq) && this.realPlayer(player)
            )
          {
            this.triggerSensor(AntiVanish.SignalType.INVISIBLE, player, "Invisible Entity: metadata flag", 35, 5000L);
         }
      }
   }

   private void inspectInvisibleEntity(int entityId) {
      if (!(this.mc.level.getEntity(entityId) instanceof Player player) || player == this.mc.player || !player.isInvisible()) {
         return;
      }

      if (!(player.distanceToSqr(this.mc.player) > this.sensorRangeSq())) {
         if (this.realPlayer(player)) {
            this.triggerSensor(AntiVanish.SignalType.INVISIBLE, player, "Invisible Entity: metadata flag", 35, 5000L);
         }
      }
   }

   private boolean realPlayer(Player player) {
      return this.credibleSubject(player.getUUID(), profileName(player));
   }

   private static String profileName(Player player) {
      return player.getGameProfile() == null ? player.getName().getString() : player.getGameProfile().name();
   }

   private void inspectPositionalSound(AntiVanish.Observation observation) {
      if (AntiVanishHeuristics.suspiciousSound(observation.detail)) {
         Vec3 source = observation.position();
         long now = System.currentTimeMillis();
         if (this.nearPlayer(source)
            && !this.hasVisibleCause(source)
            && !this.isExplosionRelated(source)
            && !this.isPoweredMechanism(source, observation.detail)
            && now - this.lastLocalActionMs >= 1000L
            && !this.recentlySelfPlaced(source)
            && !this.villagerToggledDoor(observation.detail, source)
            && (!this.selfContainerActive() || !isContainerSignal(observation.detail))) {
            this.triggerSensor(AntiVanish.SignalType.SOUND, this.locatedSubject(source), "Suspicious Sound: " + shortId(observation.detail), 14, 3000L);
         }
      }
   }

   private void inspectEntitySound(AntiVanish.Observation observation) {
      if (AntiVanishHeuristics.suspiciousSound(observation.detail)) {
         if (this.mc.level.getEntity(observation.entityId) instanceof Player player
            && player != this.mc.player
            && player.isInvisible()
            && player.distanceToSqr(this.mc.player) <= this.sensorRangeSq()
            && this.realPlayer(player)) {
            this.triggerSensor(AntiVanish.SignalType.SOUND, player, "Suspicious Sound: invisible source", 16, 3000L);
         }
      }
   }

   private void inspectParticle(AntiVanish.Observation observation) {
      if (AntiVanishHeuristics.suspiciousParticle(observation.detail)) {
         Vec3 source = observation.position();
         long now = System.currentTimeMillis();
         if (this.nearPlayer(source)
            && !this.hasVisibleCause(source)
            && !this.isExplosionRelated(source)
            && now - this.lastLocalActionMs >= 900L
            && !this.hasAmbientParticleSource(source, observation.detail)) {
            String particle = shortId(observation.detail);
            if (!particle.equals("block") && !particle.contains("smoke") || !this.nearSelf(source, 6.25)) {
               if (!particle.equals("block") && !particle.contains("smoke") || this.particleBurstReady(particle, now)) {
                  this.triggerSensor(AntiVanish.SignalType.PARTICLE, this.locatedSubject(source), "Ghost Particle: " + shortId(observation.detail), 16, 3000L);
               }
            }
         }
      }
   }

   private boolean villagerToggledDoor(String blockId, Vec3 source) {
      String path = AntiVanishHeuristics.path(blockId);
      boolean doorLike = path.contains("door") && !path.contains("trapdoor") || path.contains("fence_gate");
      if (doorLike && source != null && this.mc.level != null) {
         for (Entity entity : this.mc.level.entitiesForRendering()) {
            if (entity.getType() == EntityTypes.VILLAGER && entity.position().distanceToSqr(source) <= 9.0) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private boolean recentlySelfPlaced(Vec3 source) {
      if (source == null) {
         return false;
      } else {
         Long until = this.selfPlacedBlocks.get(BlockPos.containing(source).asLong());
         return until != null && until > System.currentTimeMillis();
      }
   }

   private void rememberExplosion(AntiVanish.Observation observation) {
      long now = System.currentTimeMillis();
      this.recentExplosions.addLast(new AntiVanish.ExplosionEvent(observation.position(), Math.max(2.0, parseDouble(observation.detail, 4.0) + 4.0), now));

      while (this.recentExplosions.size() > 8) {
         this.recentExplosions.removeFirst();
      }
   }

   private boolean particleBurstReady(String particle, long now) {
      Deque<Long> burst = this.weakParticleBursts.computeIfAbsent(particle, ignored -> new ArrayDeque<>());
      burst.addLast(now);

      while (!burst.isEmpty() && now - burst.peekFirst() > 2000L) {
         burst.removeFirst();
      }

      if (burst.size() < 2) {
         return false;
      } else {
         burst.clear();
         return true;
      }
   }

   private void triggerSensor(AntiVanish.SignalType type, String where, String reason, int weight, long cooldownMs) {
      this.addSignal(type, where, null, reason, weight, cooldownMs);
   }

   private void triggerSensor(AntiVanish.SignalType type, Player player, String reason, int weight, long cooldownMs) {
      this.addSignal(type, profileName(player), this.regionProof(player.getUUID()), reason, weight, cooldownMs);
   }

   private void addSignal(AntiVanish.SignalType type, String subject, AntiVanish.RegionProof proof, String reason, int weight, long cooldownMs) {
      long now = System.currentTimeMillis();
      String cooldownKey = type.name() + "|" + subject.toLowerCase(Locale.ROOT);
      long last = this.signalCooldowns.getOrDefault(cooldownKey, 0L);
      if (now - last >= cooldownMs) {
         this.signalCooldowns.put(cooldownKey, now);
         this.signals.addLast(new AntiVanish.Signal(type, subject, proof, reason, weight, now));
         this.upsertDetection("signal:" + cooldownKey, subject, reason, weight, now + 20000L);
         this.announceTrigger(cooldownKey, subject, proof != null, reason);
         this.evaluateCritical();
      }
   }

   private void evaluateCritical() {
      long now = System.currentTimeMillis();
      this.pruneSignals(now);
      EnumMap<AntiVanish.SignalType, Integer> strongest = new EnumMap<>(AntiVanish.SignalType.class);
      AntiVanish.Signal watcher = null;

      for (AntiVanish.Signal signal : this.signals) {
         strongest.merge(signal.type, Integer.valueOf(signal.weight), Math::max);
         if (signal.proof != null) {
            watcher = signal;
         }
      }

      int score = strongest.values().stream().mapToInt(Integer::intValue).sum();
      if (watcher != null && strongest.size() >= 2 && score >= 35) {
         if (now - this.lastCriticalMs >= 12000L) {
            this.watchingYou(watcher.subject, watcher.proof);
         }
      }
   }

   public static boolean isWatching(String name) {
      AntiVanish module = Modules.get().get(AntiVanish.class);
      if (module != null && module.isActive() && name != null) {
         long now = System.currentTimeMillis();
         if (module.criticalUntilMs > now && name.equalsIgnoreCase(module.criticalWatcher)) {
            return true;
         } else {
            for (AntiVanish.Detection detection : module.detections.values()) {
               if (detection.expiresAt > now && name.equalsIgnoreCase(detection.name) && detectionWorthShowing(detection)) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private void watchingYou(String name, AntiVanish.RegionProof proof) {
      long now = System.currentTimeMillis();
      this.lastCriticalMs = now;
      this.criticalUntilMs = now + 7000L;
      this.criticalWatcher = name;
      this.pendingChimes.add(proof.id());
      this.ghostId = proof.id();
      this.ghostName = name;
   }

   private void playPendingChime() {
      if (!this.pendingChimes.isEmpty()) {
         boolean sirenCovers = this.pendingChimes.stream().allMatch(AdminHud::alarmedRecently);
         this.pendingChimes.clear();
         if (!sirenCovers) {
            StaffAlarm.stinger(1.0F);
            WatchingEffect.get().play(this.ghostId, this.ghostName, 0);
         }
      }
   }

   private void news(String name, Component what, String detail) {
      if (this.chatNotify.get()) {
         MutableComponent line = Component.literal(name).withStyle(ChatFormatting.AQUA).append(Component.literal(" ")).append(what);
         if (!detail.isEmpty()) {
            line.append(Component.literal(" (" + detail + ")"));
         }

         this.info(line);
      }
   }

   private void queueGamemodeUpdates(ClientboundPlayerInfoUpdatePacket info) {
      if (!info.actions().contains(Action.ADD_PLAYER)) {
         for (Entry entry : info.entries()) {
            if (entry != null && entry.gameMode() != null && entry.profileId() != null) {
               this.observations.offer(AntiVanish.Observation.gamemode(entry.profileId(), entry.gameMode().getName()));
            }
         }
      }
   }

   private void announceGamemode(UUID uuid, String gameMode) {
      if (uuid != null && (this.mc.player == null || !this.mc.player.getUUID().equals(uuid))) {
         AntiVanish.KnownPlayer known = this.knownPlayers.get(uuid);
         if (known != null && this.roster.isStaffName(known.name)) {
            if (GameType.SPECTATOR.getName().equals(gameMode)) {
               if (this.credibleSubject(uuid, known.name)) {
                  this.reportHidden(uuid, known.name, true, "Vanish Event: switched to spectator", "", 100);
                  return;
               }
            } else if (this.endSpell(known.name, true, 0L)) {
               return;
            }

            if (this.chatNotify.get()) {
               this.info(switchedTo(Component.literal(known.name).withStyle(ChatFormatting.AQUA).append(Component.literal(" ")), gameMode));
            }
         }
      }
   }

   private static MutableComponent switchedTo(MutableComponent body, String mode) {
      if (mode == null) {
         return body.append(Component.literal("switched game mode"));
      } else {
         body.append(Component.literal("switched to "));
         if (GameType.SPECTATOR.getName().equals(mode)) {
            return body.append(Component.literal(mode).withStyle(ChatFormatting.RED));
         } else {
            return GameType.CREATIVE.getName().equals(mode)
               ? body.append(Component.literal(mode).withStyle(ChatFormatting.YELLOW))
               : body.append(Component.literal(mode).withStyle(ChatFormatting.AQUA));
         }
      }
   }

   private void announceTrigger(String eventKey, String subject, boolean named, String reason) {
      long now = System.currentTimeMillis();
      Long last = this.announceCooldowns.get(eventKey);
      if (last == null || now - last >= 1500L) {
         while (!this.announceTimes.isEmpty() && now - this.announceTimes.peekFirst() > 4000L) {
            this.announceTimes.removeFirst();
         }

         if (this.announceTimes.size() < 6) {
            this.announceCooldowns.put(eventKey, now);
            this.announceTimes.addLast(now);
            if (this.chatNotify.get()) {
               int colon = reason.indexOf(": ");
               MutableComponent line = colon < 0
                  ? Component.literal(reason).withStyle(ChatFormatting.YELLOW)
                  : Component.literal(reason.substring(0, colon)).withStyle(ChatFormatting.YELLOW).append(Component.literal(reason.substring(colon)));
               boolean located = subject != null && !subject.isBlank() && !"Unknown".equalsIgnoreCase(subject) && !"CRITICAL".equalsIgnoreCase(subject);
               if (located) {
                  line.append(Component.literal(" ("));
                  line.append(Component.literal(subject).withStyle(named ? ChatFormatting.AQUA : ChatFormatting.GRAY));
                  line.append(Component.literal(")"));
               }

               this.info(line);
            }
         }
      }
   }

   private void upsertDetection(String key, String name, String reason, int score, long expiresAt) {
      AntiVanish.Detection existing = this.detections.get(key);
      if (existing == null) {
         this.detections.put(key, new AntiVanish.Detection(name, reason, score, expiresAt));
      } else {
         existing.name = name;
         existing.expiresAt = Math.max(existing.expiresAt, expiresAt);
         if (score >= existing.score) {
            existing.reason = reason;
            existing.score = score;
         }
      }
   }

   private void pruneState() {
      long now = System.currentTimeMillis();
      this.detections.entrySet().removeIf(entry -> entry.getValue().expiresAt <= now);
      this.signalCooldowns.entrySet().removeIf(entry -> now - entry.getValue() > 60000L);
      this.announceCooldowns.entrySet().removeIf(entry -> now - entry.getValue() > 60000L);
      this.selfPlacedBlocks.entrySet().removeIf(entry -> entry.getValue() <= now);
      this.confirmedDepartures.entrySet().removeIf(entry -> entry.getValue() <= now);
      this.automatedMechanisms.entrySet().removeIf(entry -> entry.getValue() <= now);
      this.weakParticleBursts.values().removeIf(burst -> {
         while (!burst.isEmpty() && now - burst.peekFirst() > 2000L) {
            burst.removeFirst();
         }

         return burst.isEmpty();
      });

      while (!this.recentExplosions.isEmpty() && now - this.recentExplosions.peekFirst().timeMs > 3000L) {
         this.recentExplosions.removeFirst();
      }

      this.pruneSignals(now);
   }

   private void pruneSignals(long now) {
      while (!this.signals.isEmpty() && now - this.signals.peekFirst().timeMs > 15000L) {
         this.signals.removeFirst();
      }
   }

   private boolean nearPlayer(Vec3 source) {
      return source != null && source.distanceToSqr(this.mc.player.position()) <= this.sensorRangeSq();
   }

   private boolean nearSelf(Vec3 source, double maxDistSq) {
      return source != null && this.mc.player != null && source.distanceToSqr(this.mc.player.position()) < maxDistSq;
   }

   private boolean selfContainerActive() {
      return System.currentTimeMillis() - this.lastContainerActivityMs < 2500L;
   }

   private static boolean isContainerSignal(String id) {
      String path = AntiVanishHeuristics.path(id);
      return path.contains("chest") || path.contains("barrel") || path.contains("shulker");
   }

   private String locatedSubject(Vec3 source) {
      if (source != null && this.mc.player != null) {
         Vec3 me = this.mc.player.position();
         double dx = source.x - me.x;
         double dy = source.y - me.y;
         double dz = source.z - me.z;
         long dist = Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
         String dir = compass(dx, dz);
         return dir.isEmpty() ? dist + "m" : dist + "m " + dir;
      } else {
         return "nearby";
      }
   }

   private static String compass(double dx, double dz) {
      String ns = dz < -1.0 ? "N" : (dz > 1.0 ? "S" : "");
      String ew = dx > 1.0 ? "E" : (dx < -1.0 ? "W" : "");
      return ns + ew;
   }

   private boolean hasVisibleCause(Vec3 source) {
      if (source == null) {
         return true;
      } else {
         for (Entity entity : this.mc.level.entitiesForRendering()) {
            if (entity != this.mc.player) {
               boolean cause = entity instanceof Player player
                  ? !player.isInvisible() && entity.position().distanceToSqr(source) <= 16.0
                  : entity instanceof Projectile && entity.position().distanceToSqr(source) <= 16.0;
               if (cause) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   private boolean isExplosionRelated(Vec3 source) {
      if (source == null) {
         return false;
      } else {
         long now = System.currentTimeMillis();

         while (!this.recentExplosions.isEmpty() && now - this.recentExplosions.peekFirst().timeMs > 3000L) {
            this.recentExplosions.removeFirst();
         }

         for (AntiVanish.ExplosionEvent explosion : this.recentExplosions) {
            if (explosion.center.distanceToSqr(source) <= explosion.radius * explosion.radius) {
               return true;
            }
         }

         return false;
      }
   }

   private boolean hasAmbientParticleSource(Vec3 source, String particleId) {
      if (source != null && shortId(particleId).contains("smoke")) {
         BlockPos center = BlockPos.containing(source);

         for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
               for (int dz = -2; dz <= 2; dz++) {
                  BlockPos pos = center.offset(dx, dy, dz);
                  Identifier id = BuiltInRegistries.BLOCK.getKey(this.mc.level.getBlockState(pos).getBlock());
                  String path = shortId(id == null ? "" : id.toString());
                  if (path.contains("campfire")
                     || path.contains("furnace")
                     || path.contains("smoker")
                     || path.contains("torch")
                     || path.contains("fire")
                     || path.contains("candle")
                     || path.contains("respawn_anchor")) {
                     return true;
                  }
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private boolean isPoweredMechanism(Vec3 source, String soundId) {
      String path = shortId(soundId);
      if (!path.contains("door") && !path.contains("trapdoor")) {
         return false;
      } else {
         BlockPos center = BlockPos.containing(source);
         long now = System.currentTimeMillis();

         for (int dy = -1; dy <= 1; dy++) {
            BlockPos pos = center.offset(0, dy, 0);
            BlockState state = this.mc.level.getBlockState(pos);
            long key = pos.asLong();
            boolean powered = state.hasProperty(BlockStateProperties.POWERED) && state.getValue(BlockStateProperties.POWERED);
            if (powered || this.mc.level.hasNeighborSignal(pos)) {
               this.automatedMechanisms.put(key, now + 5000L);
               return true;
            }

            if (this.automatedMechanisms.getOrDefault(key, 0L) > now) {
               return true;
            }
         }

         return false;
      }
   }

   private double sensorRangeSq() {
      double r = 64.0;
      return r * r;
   }

   private static double parseDouble(String value, double fallback) {
      try {
         return Double.parseDouble(value);
      } catch (Exception var4) {
         return fallback;
      }
   }

   private static String soundId(Identifier id) {
      return id == null ? "" : id.toString();
   }

   private static String shortId(String id) {
      return AntiVanishHeuristics.path(id);
   }

   private void resetRuntime() {
      this.observations.clear();
      this.knownPlayers.clear();
      this.detections.clear();
      this.signalCooldowns.clear();
      this.announceCooldowns.clear();
      this.announceTimes.clear();
      this.selfPlacedBlocks.clear();
      this.confirmedDepartures.clear();
      this.automatedMechanisms.clear();
      this.weakParticleBursts.clear();
      this.signals.clear();
      this.recentExplosions.clear();
      this.pendingVanishes.clear();
      this.hiddenSpells.clear();
      this.recentMessages.clear();
      this.listedSinceMs.clear();
      this.completionRequestIds.clear();
      this.pendingChimes.clear();
      this.shard.clear();
      this.pendingCompletionNames = null;
      this.lastLocalActionMs = 0L;
      this.serverSendsLeaveMessages = false;
      this.nextCompletionId = 30000;
      this.tickCounter = 0;
      this.lastContainerActivityMs = 0L;
      this.lastCriticalMs = 0L;
      this.criticalUntilMs = 0L;
      this.criticalWatcher = "";
      this.ghostId = null;
      this.ghostName = null;
   }

   private static final class Detection {
      String name;
      String reason;
      int score;
      long expiresAt;

      Detection(String name, String reason, int score, long expiresAt) {
         this.name = name;
         this.reason = reason;
         this.score = score;
         this.expiresAt = expiresAt;
      }
   }

   private static record ExplosionEvent(Vec3 center, double radius, long timeMs) {
   }

   private static final class HiddenSpell {
      final UUID uuid;
      final String name;
      final boolean spectator;
      final String detail;
      final AntiVanish.RegionProof proof;
      final int sinceTick;
      final long sinceMs = System.currentTimeMillis();
      boolean told;
      boolean watched;

      HiddenSpell(UUID uuid, String name, boolean spectator, String detail, AntiVanish.RegionProof proof, int sinceTick) {
         this.uuid = uuid;
         this.name = name;
         this.spectator = spectator;
         this.detail = detail;
         this.proof = proof;
         this.sinceTick = sinceTick;
      }

      Component how() {
         return this.spectator
            ? AntiVanish.switchedTo(Component.literal(""), GameType.SPECTATOR.getName())
            : Component.literal("vanished").withStyle(ChatFormatting.RED);
      }
   }

   private static record HudEntry(String name, String reason) {
   }

   private static record KnownPlayer(UUID uuid, String name) {
   }

   private static record Observation(AntiVanish.ObservationType type, UUID profileId, int entityId, double x, double y, double z, String detail) {
      static AntiVanish.Observation tabRemove(UUID id) {
         return new AntiVanish.Observation(AntiVanish.ObservationType.TAB_REMOVE, id, -1, 0.0, 0.0, 0.0, "");
      }

      static AntiVanish.Observation tabHide(UUID id) {
         return new AntiVanish.Observation(AntiVanish.ObservationType.TAB_HIDE, id, -1, 0.0, 0.0, 0.0, "");
      }

      static AntiVanish.Observation gamemode(UUID id, String mode) {
         return new AntiVanish.Observation(AntiVanish.ObservationType.GAMEMODE, id, -1, 0.0, 0.0, 0.0, mode);
      }

      static AntiVanish.Observation playerLeft(String name) {
         return new AntiVanish.Observation(AntiVanish.ObservationType.PLAYER_LEFT, null, -1, 0.0, 0.0, 0.0, name);
      }

      static AntiVanish.Observation systemChat(String text) {
         return new AntiVanish.Observation(AntiVanish.ObservationType.SYSTEM_CHAT, null, -1, 0.0, 0.0, 0.0, text);
      }

      static AntiVanish.Observation entityMetadata(int id) {
         return new AntiVanish.Observation(AntiVanish.ObservationType.ENTITY_METADATA, null, id, 0.0, 0.0, 0.0, "");
      }

      static AntiVanish.Observation explosion(Vec3 center, float radius) {
         return new AntiVanish.Observation(AntiVanish.ObservationType.EXPLOSION, null, -1, center.x, center.y, center.z, Float.toString(radius));
      }

      static AntiVanish.Observation entitySound(int id, String sound) {
         return new AntiVanish.Observation(AntiVanish.ObservationType.ENTITY_SOUND, null, id, 0.0, 0.0, 0.0, sound);
      }

      static AntiVanish.Observation position(AntiVanish.ObservationType type, double x, double y, double z, String detail) {
         return new AntiVanish.Observation(type, null, -1, x, y, z, detail);
      }

      Vec3 position() {
         return new Vec3(this.x, this.y, this.z);
      }
   }

   private static enum ObservationType {
      TAB_REMOVE,
      TAB_HIDE,
      PLAYER_LEFT,
      SYSTEM_CHAT,
      ENTITY_METADATA,
      POSITIONAL_SOUND,
      ENTITY_SOUND,
      PARTICLE,
      EXPLOSION,
      GAMEMODE;
   }

   private static record PendingVanish(UUID uuid, String name, int dueTick) {
   }

   private static record RecentMessage(String text, long atMs) {
   }

   private static record RegionProof(UUID id, int distance) {
   }

   private static record Signal(AntiVanish.SignalType type, String subject, AntiVanish.RegionProof proof, String reason, int weight, long timeMs) {
   }

   private static enum SignalType {
      VANISH,
      INVISIBLE,
      PARTICLE,
      SOUND;
   }
}
