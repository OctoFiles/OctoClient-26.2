package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.antivanish.ShardTracker;
import com.nnpg.glazed.antivanish.StaffAlarm;
import com.nnpg.glazed.antivanish.StaffPanel;
import com.nnpg.glazed.antivanish.StaffRoster;
import com.nnpg.glazed.antivanish.WatchingEffect;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringListSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.GameType;

public class AdminHud extends Module {
   private static final String PRIORITY = "DrDonutt";
   private static final Pattern ACCOUNT_NAME = Pattern.compile("[.*]?[A-Za-z0-9_]{1,16}");
   private static final int MAX_ROWS = 8;
   private static final int SCAN_TICKS = 10;
   private static final int GROUP_THRESHOLD = 3;
   private static final int ALERT_GATHER_TICKS = 5;
   private static final int SWITCH_ECHO_TICKS = 20;
   private static final int VANISH_CONFIRM_SCANS = 2;
   private static final long ALERT_HIGHLIGHT_MS = 4000L;
   private static final long ALERT_COOLDOWN_MS = 120000L;
   private static final long SERVER_MARK_MS = 600000L;
   private static final long SHARED_ALARM_MS = 5000L;
   private static final long UNTRACKED_PRUNE_MS = 10000L;
   private static final long NEARBY_GRACE_MS = 10000L;
   private static final long TEST_ROW_MS = 20000L;
   private static final float ALARM_SECONDS = 3.0F;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgAlert = this.settings.createGroup("Alerts");
   private final SettingGroup sgHud = this.settings.createGroup("HUD");
   private final Setting<AdminHud.DetectionMethod> detectionMethod = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("detection-method"))
                  .description("Auto finds staff by the star in front of their tab name. Names only watches the names you list."))
               .defaultValue(AdminHud.DetectionMethod.Auto))
            .build()
      );
   private final Setting<List<String>> watchNames = this.sgGeneral
      .add(
         new StringListSetting.Builder()
            .name("names")
            .description("Staff names. Detection by names uses this list, and anti vanish treats these players as staff.")
            .defaultValue(StaffRoster.DEFAULT_NAMES)
            .build()
      );
   private final Setting<Boolean> soundAlert = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("sound")
            .description("Plays a sound whenever a staff member joins, leaves or changes visibility.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> chatNotify = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("chat-notify")
            .description("Sends a chat line whenever a staff member joins, leaves, vanishes or goes spectator.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> regionAlert = this.sgAlert
      .add(
         new BoolSetting.Builder()
            .name("region-alert")
            .description("Marks staff as on your goliath when their game mode change reaches you or you see them nearby, then raises the alarm.")
            .defaultValue(Boolean.valueOf(true))
            .onChanged(value -> {
               if (!value) {
                  this.forgetShard();
               }
            })
            .build()
      );
   private final Setting<Boolean> alarmSound = this.sgAlert
      .add(
         new BoolSetting.Builder()
            .name("alarm-sound")
            .description("Plays the elder guardian siren when a staff member is proven to be on your goliath.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> showPanel = this.sgHud
      .add(
         new BoolSetting.Builder()
            .name("show-panel")
            .description("Draws the admin list on screen. Drag the title bar while chat is open to move it.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> posX = this.sgHud
      .add(
         new IntSetting.Builder()
            .name("pos-x")
            .description("Horizontal position of the panel. -1 snaps it to the top right.")
            .visible(() -> false)
            .defaultValue(Integer.valueOf(-1))
            .min(-1)
            .sliderRange(-1, 4000)
            .build()
      );
   private final Setting<Integer> posY = this.sgHud
      .add(
         new IntSetting.Builder()
            .name("pos-y")
            .description("Vertical position of the panel. -1 snaps it to the top right.")
            .visible(() -> false)
            .defaultValue(Integer.valueOf(-1))
            .min(-1)
            .sliderRange(-1, 4000)
            .build()
      );
   private final Setting<Integer> opacity = this.sgHud
      .add(
         new IntSetting.Builder()
            .name("opacity")
            .description("How see-through the panel is. Text and heads stay solid.")
            .defaultValue(Integer.valueOf(91))
            .min(0)
            .max(100)
            .sliderRange(0, 100)
            .build()
      );
   private final Setting<Integer> scale = this.sgHud
      .add(
         new IntSetting.Builder()
            .name("scale")
            .description("Overall size of the panel.")
            .defaultValue(Integer.valueOf(100))
            .range(70, 150)
            .sliderRange(70, 150)
            .build()
      );
   private final StaffPanel panel = new StaffPanel();
   private final Map<UUID, AdminHud.Staff> staff = new LinkedHashMap<>();
   private final Map<UUID, AdminHud.Sighting> sightings = new HashMap<>();
   private final Map<UUID, AdminHud.TestStaff> testStaff = new LinkedHashMap<>();
   private final Queue<AdminHud.GameModeSwitch> switches = new ConcurrentLinkedQueue<>();
   private final Map<UUID, String> pendingAlerts = new LinkedHashMap<>();
   private final StaffAlarm alarm = new StaffAlarm();
   private final ShardTracker shard = new ShardTracker();
   private List<AdminHud.Staff> sorted = List.of();
   private ClientPacketListener connection;
   private boolean resort;
   private boolean primed;
   private boolean panelSeeded;
   private int ticksToScan;
   private int settleTicks;
   private int alertGather;
   private int tickCount;

   public AdminHud() {
      super(GlazedAddon.CATEGORY, "admin-hud", "Shows which staff members are online, vanished or watching you.");
   }

   @Override
   public void onActivate() {
      this.forget();
      this.connection = this.mc.getConnection();
      this.shard.clear();
      this.settleTicks = 0;
      this.ticksToScan = 0;
      this.primed = false;
   }

   @Override
   public void onDeactivate() {
      this.forget();
      this.testStaff.clear();
      this.connection = null;
      this.shard.clear();
   }

   @Override
   public String getInfoString() {
      return this.sorted.isEmpty() ? "none" : this.sorted.size() + " staff";
   }

   public static AdminHud instance() {
      return Modules.get().get(AdminHud.class);
   }

   public static List<String> sharedNames() {
      AdminHud module = instance();
      return module == null ? StaffRoster.DEFAULT_NAMES : module.watchNames.get();
   }

   public static boolean namesOnly() {
      AdminHud module = instance();
      return module != null && module.detectionMethod.get() == AdminHud.DetectionMethod.Names;
   }

   public static boolean isInYourRegion(UUID id) {
      AdminHud module = instance();
      if (module != null && module.isActive() && id != null) {
         AdminHud.Sighting seen = module.sightings.get(id);
         return seen != null && seen.marked(System.currentTimeMillis());
      } else {
         return false;
      }
   }

   public static boolean isPresent(UUID id, String name) {
      AdminHud module = instance();
      if (module != null && module.isActive()) {
         long now = System.currentTimeMillis();
         if (id != null) {
            AdminHud.Sighting seen = module.sightings.get(id);
            if (seen != null && seen.marked(now)) {
               return true;
            }
         }

         if (name == null) {
            return false;
         } else {
            for (AdminHud.TestStaff test : module.testStaff.values()) {
               if (test.name.equalsIgnoreCase(name) && test.expiresAt > now) {
                  return true;
               }
            }

            AdminHud.Staff real = module.findStaff(name);
            if (real == null) {
               return false;
            } else {
               AdminHud.Sighting seen = module.sightings.get(real.id);
               return seen != null && seen.marked(now);
            }
         }
      } else {
         return false;
      }
   }

   public static boolean alarmedRecently(UUID id) {
      AdminHud module = instance();
      if (module != null && module.isActive() && id != null) {
         AdminHud.Sighting seen = module.sightings.get(id);
         return seen != null && seen.alertedAt != 0L && System.currentTimeMillis() - seen.alertedAt < 5000L;
      } else {
         return false;
      }
   }

   public void fireTest(UUID id, String name) {
      if (name != null && !name.isBlank()) {
         long now = System.currentTimeMillis();
         AdminHud.Staff real = this.findStaff(name);
         if (real != null) {
            this.markTest(real, now);
            if (this.alarmSound.get()) {
               this.alarm.start(3.0F, 1.0F);
            }
         } else {
            UUID key = id != null ? id : testId(name);
            this.testStaff.put(key, new AdminHud.TestStaff(key, name.trim(), now, now + 4000L, now + 20000L));
            this.resort = true;
            if (this.alarmSound.get()) {
               this.alarm.start(3.0F, 1.0F);
            }
         }
      }
   }

   private AdminHud.Staff findStaff(String name) {
      for (AdminHud.Staff s : this.staff.values()) {
         if (s.name.equalsIgnoreCase(name.trim())) {
            return s;
         }
      }

      return null;
   }

   private void markTest(AdminHud.Staff real, long now) {
      AdminHud.Sighting seen = this.sightings.computeIfAbsent(real.id, key -> new AdminHud.Sighting());
      seen.testStart = now;
      seen.testUntil = now + 20000L;
      seen.highlightUntil = now + 4000L;
      this.resort = true;
   }

   private static UUID testId(String name) {
      return UUID.nameUUIDFromBytes(("glazed-test:" + name.toLowerCase(Locale.ROOT)).getBytes(StandardCharsets.UTF_8));
   }

   private void forget() {
      this.staff.clear();
      this.sorted = List.of();
      this.panel.clear();
      this.panelSeeded = false;
      this.forgetShard();
   }

   private void forgetShard() {
      this.switches.clear();
      this.sightings.clear();
      this.pendingAlerts.clear();
      this.alarm.stop();
      this.resort = true;
   }

   @EventHandler
   private void onPacket(PacketEvent.Receive event) {
      if (this.regionAlert.get()) {
         Packet<?> packet = event.packet;
         if (packet instanceof ClientboundPlayerInfoUpdatePacket info) {
            this.queueSwitches(info);
         } else if (packet instanceof ClientboundBundlePacket bundle) {
            for (Packet<?> sub : bundle.subPackets()) {
               if (sub instanceof ClientboundPlayerInfoUpdatePacket info) {
                  this.queueSwitches(info);
               }
            }
         }
      }
   }

   private void queueSwitches(ClientboundPlayerInfoUpdatePacket info) {
      EnumSet<Action> actions = info.actions();
      if (actions.contains(Action.UPDATE_GAME_MODE) && !actions.contains(Action.ADD_PLAYER)) {
         for (net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Entry entry : info.entries()) {
            if (entry != null && entry.profileId() != null) {
               this.switches.offer(new AdminHud.GameModeSwitch(entry.profileId(), entry.gameMode()));
            }
         }
      }
   }

   @EventHandler
   private void onTick(TickEvent.Post event) {
      this.alarm.tick();
      ClientPacketListener conn = this.mc.getConnection();
      if (conn != null && this.mc.player != null && this.mc.level != null) {
         boolean moved = this.shard.moved(this.mc);
         if (conn != this.connection) {
            this.connection = conn;
            this.forget();
            this.settleTicks = 60;
            this.primed = false;
         } else if (moved) {
            this.forgetShard();
         }

         if (this.settleTicks > 0) {
            this.settleTicks--;
         }

         this.tickCount++;
         long now = System.currentTimeMillis();
         if (this.regionAlert.get()) {
            this.drainSwitches(conn, this.mc.player.getUUID(), now);
            this.trackBodies(now);
         }

         if (--this.ticksToScan <= 0) {
            this.ticksToScan = 10;
            AdminHud.Changes changes = this.scan(conn, now);
            if (this.primed) {
               this.announce(changes);
            } else if (this.settleTicks == 0) {
               this.primed = true;
            }
         }

         if (!this.pendingAlerts.isEmpty() && --this.alertGather <= 0) {
            this.raise();
         }

         this.testStaff.values().removeIf(test -> test.expiresAt <= now);
         if (this.resort) {
            this.sortView(now);
         }

         this.syncPanel(now);
      } else {
         if (this.connection != null || !this.staff.isEmpty() || !this.sightings.isEmpty()) {
            this.forget();
         }

         this.switches.clear();
         this.connection = null;
         this.shard.clear();
         this.primed = false;
      }
   }

   @EventHandler
   private void onRender2D(Render2DEvent event) {
      if (this.showPanel.get() && this.mc.player != null) {
         this.panel.handleDrag(this.posX, this.posY, this.scale);
         this.panel.render(event.graphics, this.posX, this.posY, this.scale, this.opacity.get());
      }
   }

   private void syncPanel(long now) {
      List<StaffPanel.Row> rows = new ArrayList<>();

      for (AdminHud.TestStaff test : this.testStaff.values()) {
         rows.add(new StaffPanel.Row(test.id, test.name, StaffPanel.Presence.ONLINE, true, test.startedAt, false, 0.0F, test.highlightUntil));
      }

      for (AdminHud.Staff s : this.sorted) {
         AdminHud.Sighting seen = this.sightings.get(s.id);
         boolean marked = seen != null && seen.marked(now);
         boolean nearby = seen != null && seen.nearby;
         rows.add(
            new StaffPanel.Row(
               s.id,
               s.name,
               s.presence,
               marked,
               marked ? (now < seen.testUntil ? seen.testStart : seen.provenAt) : 0L,
               nearby,
               nearby ? seen.distance : 0.0F,
               seen == null ? 0L : seen.highlightUntil
            )
         );
      }

      int more = 0;
      if (rows.size() > 8) {
         more = rows.size() - 7;
         rows = new ArrayList<>(rows.subList(0, 7));
      }

      boolean initial = !this.panelSeeded && (this.primed || this.settleTicks == 0 && !rows.isEmpty());
      if (initial) {
         this.panelSeeded = true;
      }

      this.panel.sync(rows, more, initial);
   }

   private AdminHud.Changes scan(ClientPacketListener conn, long now) {
      UUID self = this.mc.player.getUUID();
      Set<UUID> listed = new HashSet<>();

      for (PlayerInfo info : conn.getListedOnlinePlayers()) {
         listed.add(info.getProfile().id());
      }

      Set<String> names = new HashSet<>();
      if (this.detectionMethod.get() == AdminHud.DetectionMethod.Names) {
         for (String name : this.watchNames.get()) {
            if (name != null && !name.isBlank()) {
               names.add(name.trim().toLowerCase(Locale.ROOT));
            }
         }
      }

      AdminHud.Changes changes = new AdminHud.Changes();
      Set<UUID> inTab = new HashSet<>();

      for (PlayerInfo info : conn.getOnlinePlayers()) {
         UUID id = info.getProfile().id();
         String namex = info.getProfile().name();
         if (id != null && !id.equals(self) && isAccount(id, namex) && this.isStaffEntry(info, id, namex, names)) {
            inTab.add(id);
            StaffPanel.Presence presence = info.getGameMode() == GameType.SPECTATOR
               ? StaffPanel.Presence.SPECTATOR
               : (listed.contains(id) ? StaffPanel.Presence.ONLINE : StaffPanel.Presence.VANISHED);
            AdminHud.Staff tracked = this.staff.get(id);
            if (tracked == null) {
               tracked = new AdminHud.Staff(id);
               this.staff.put(id, tracked);
               tracked.update(namex, presence);
               changes.joined.add(tracked);
            } else {
               StaffPanel.Presence before = tracked.presence;
               tracked.update(namex, presence);
               tracked.offTabScans = 0;
               if (before != presence) {
                  changes.changed.add(tracked);
               }
            }
         }
      }

      Iterator<AdminHud.Staff> it = this.staff.values().iterator();

      while (it.hasNext()) {
         AdminHud.Staff tracked = it.next();
         if (!inTab.contains(tracked.id)) {
            if (this.mc.level.getPlayerByUUID(tracked.id) != null) {
               if (++tracked.offTabScans >= 2 && tracked.presence != StaffPanel.Presence.VANISHED) {
                  tracked.presence = StaffPanel.Presence.VANISHED;
                  changes.changed.add(tracked);
               }
            } else {
               it.remove();
               changes.left.add(tracked);
            }
         }
      }

      this.pruneSightings(now);
      this.sortView(now);
      return changes;
   }

   private boolean isStaffEntry(PlayerInfo info, UUID id, String name, Set<String> names) {
      if (!name.equalsIgnoreCase("DrDonutt") && !this.staff.containsKey(id)) {
         if (this.detectionMethod.get() == AdminHud.DetectionMethod.Names) {
            return names.contains(name.toLowerCase(Locale.ROOT));
         } else {
            Component display = info.getTabListDisplayName();
            return display != null && StaffRoster.hasLeadingStar(display.getString());
         }
      } else {
         return true;
      }
   }

   private static boolean isAccount(UUID id, String name) {
      return name != null && id.version() != 2 && ACCOUNT_NAME.matcher(name).matches();
   }

   private void sortView(long now) {
      List<AdminHud.Staff> view = new ArrayList<>(this.staff.values());
      view.sort(
         Comparator.<AdminHud.Staff>comparingInt(s -> this.group(s, now))
            .thenComparingInt(s -> s.name.equalsIgnoreCase("DrDonutt") ? 0 : 1)
            .thenComparing(s -> s.name, String.CASE_INSENSITIVE_ORDER)
      );
      this.sorted = List.copyOf(view);
      this.resort = false;
   }

   private int group(AdminHud.Staff s, long now) {
      AdminHud.Sighting seen = this.sightings.get(s.id);
      if (seen != null && seen.nearby) {
         return 0;
      } else if (seen != null && seen.marked(now)) {
         return 1;
      } else {
         return s.presence != StaffPanel.Presence.ONLINE ? 2 : 3;
      }
   }

   private void drainSwitches(ClientPacketListener conn, UUID self, long now) {
      AdminHud.GameModeSwitch change;
      while ((change = this.switches.poll()) != null) {
         UUID id = change.id();
         if (!id.equals(self)) {
            AdminHud.Staff tracked = this.staff.get(id);
            String name;
            if (tracked != null) {
               name = tracked.name;
            } else {
               PlayerInfo info = conn.getPlayerInfo(id);
               name = info == null ? null : info.getProfile().name();
               if (name == null || !isAccount(id, name) || !this.knownStaffName(name)) {
                  continue;
               }
            }

            AdminHud.Sighting seen = this.sightings.computeIfAbsent(id, key -> new AdminHud.Sighting());
            if (!seen.marked(now)) {
               this.resort = true;
            }

            seen.provenAt = now;
            if (!seen.coolingDown(now)) {
               seen.switchAlertTick = this.tickCount;
               seen.switchedToSpectator = change.mode() == GameType.SPECTATOR;
               this.alert(id, seen, now, name);
            }
         }
      }
   }

   private boolean knownStaffName(String name) {
      if (name.equalsIgnoreCase("DrDonutt")) {
         return true;
      } else {
         String key = name.toLowerCase(Locale.ROOT);

         for (String listed : this.watchNames.get()) {
            if (listed != null && listed.trim().toLowerCase(Locale.ROOT).equals(key)) {
               return true;
            }
         }

         for (String listedx : StaffRoster.DEFAULT_NAMES) {
            if (listedx.toLowerCase(Locale.ROOT).equals(key)) {
               return true;
            }
         }

         return false;
      }
   }

   private void trackBodies(long now) {
      for (AbstractClientPlayer body : this.mc.level.players()) {
         if (body != this.mc.player) {
            AdminHud.Staff tracked = this.staff.get(body.getUUID());
            if (tracked != null) {
               AdminHud.Sighting seen = this.sightings.computeIfAbsent(tracked.id, key -> new AdminHud.Sighting());
               seen.provenAt = now;
               seen.bodyTick = this.tickCount;
               seen.distance = this.mc.player.distanceTo(body);
               if (!seen.nearby) {
                  seen.nearby = true;
                  this.resort = true;
                  boolean newAppearance = seen.bodyLostAt == 0L || now - seen.bodyLostAt > 10000L;
                  if (newAppearance) {
                     this.alert(tracked.id, seen, now, tracked.name);
                  }
               }
            }
         }
      }

      for (AdminHud.Sighting seen : this.sightings.values()) {
         if (seen.nearby && seen.bodyTick != this.tickCount) {
            seen.nearby = false;
            seen.bodyLostAt = now;
            this.resort = true;
         }
      }
   }

   private void pruneSightings(long now) {
      Iterator<Entry<UUID, AdminHud.Sighting>> it = this.sightings.entrySet().iterator();

      while (it.hasNext()) {
         Entry<UUID, AdminHud.Sighting> entry = it.next();
         AdminHud.Sighting seen = entry.getValue();
         if (this.staff.containsKey(entry.getKey())) {
            seen.untrackedSince = 0L;
         } else if (seen.untrackedSince == 0L) {
            seen.untrackedSince = now;
         } else if (now - seen.untrackedSince > 10000L) {
            it.remove();
            this.resort = true;
         }
      }
   }

   private void alert(UUID id, AdminHud.Sighting seen, long now, String name) {
      seen.alertedAt = now;
      seen.highlightUntil = now + 4000L;
      if (this.pendingAlerts.isEmpty()) {
         this.alertGather = 5;
      }

      this.pendingAlerts.put(id, name);
   }

   private void raise() {
      Entry<UUID, String> first = this.pendingAlerts.entrySet().iterator().next();
      UUID id = first.getKey();
      String name = first.getValue();
      int others = this.pendingAlerts.size() - 1;
      this.pendingAlerts.clear();
      if (this.alarmSound.get()) {
         this.alarm.start(3.0F, 1.0F);
      }

      WatchingEffect.get().play(id, name, others);
   }

   private void announce(AdminHud.Changes changes) {
      changes.changed.removeIf(this::echoesSwitchAlert);
      if (!changes.isEmpty()) {
         List<MutableComponent> lines = new ArrayList<>();
         describe(lines, changes.joined, "joined", (linex, s) -> {
            linex.append(Component.literal("joined").withStyle(ChatFormatting.YELLOW));
            String note = note(s);
            if (note != null) {
               linex.append(Component.literal(" ")).append(Component.literal(note).withStyle(ChatFormatting.RED));
            }
         });
         describe(
            lines,
            changes.changed,
            "changed visibility",
            (linex, s) -> {
               switch (s.presence) {
                  case VANISHED:
                     linex.append(Component.literal("vanished").withStyle(ChatFormatting.RED))
                        .append(Component.literal(s.offTabScans > 0 ? " (off TAB, still nearby)" : " (hidden from TAB)"));
                     break;
                  case SPECTATOR:
                     linex.append(Component.literal("switched to ")).append(Component.literal(GameType.SPECTATOR.getName()).withStyle(ChatFormatting.RED));
                     break;
                  case ONLINE:
                     linex.append(Component.literal("is ")).append(Component.literal("visible again").withStyle(ChatFormatting.GREEN));
               }
            }
         );
         describe(lines, changes.left, "left", (linex, s) -> {
            if (s.presence == StaffPanel.Presence.VANISHED) {
               linex.append(Component.literal("is ")).append(Component.literal("out of sight").withStyle(ChatFormatting.YELLOW));
            } else {
               linex.append(Component.literal("left").withStyle(ChatFormatting.GREEN));
            }
         });
         if (this.chatNotify.get()) {
            for (MutableComponent line : lines) {
               this.info(line);
            }
         }

         boolean urgent = !changes.joined.isEmpty()
            || !changes.left.isEmpty()
            || changes.changed.stream().anyMatch(s -> s.presence != StaffPanel.Presence.ONLINE);
         if (urgent && this.soundAlert.get() && this.mc.getSoundManager() != null) {
            this.mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ARROW_HIT_PLAYER, 1.25F));
         }
      }
   }

   private boolean echoesSwitchAlert(AdminHud.Staff s) {
      AdminHud.Sighting seen = this.sightings.get(s.id);
      if (seen != null && seen.switchAlertTick >= 0 && this.tickCount - seen.switchAlertTick <= 20) {
         return s.presence == StaffPanel.Presence.SPECTATOR ? seen.switchedToSpectator : s.presence == StaffPanel.Presence.ONLINE && !seen.switchedToSpectator;
      } else {
         return false;
      }
   }

   private static void describe(List<MutableComponent> lines, List<AdminHud.Staff> group, String groupVerb, BiConsumer<MutableComponent, AdminHud.Staff> verb) {
      if (!group.isEmpty()) {
         if (group.size() > 3) {
            MutableComponent line = Component.literal(group.size() + " staff " + groupVerb + ": ");

            for (int i = 0; i < group.size(); i++) {
               if (i > 0) {
                  line.append(Component.literal(", "));
               }

               line.append(Component.literal(group.get(i).name).withStyle(ChatFormatting.AQUA));
            }

            lines.add(line);
         } else {
            for (AdminHud.Staff s : group) {
               MutableComponent line = Component.literal(s.name).withStyle(ChatFormatting.AQUA).append(Component.literal(" "));
               verb.accept(line, s);
               lines.add(line);
            }
         }
      }
   }

   private static String note(AdminHud.Staff s) {
      return switch (s.presence) {
         case VANISHED -> "vanished";
         case SPECTATOR -> "spectating";
         case ONLINE -> null;
      };
   }

   private static final class Changes {
      final List<AdminHud.Staff> joined = new ArrayList<>();
      final List<AdminHud.Staff> changed = new ArrayList<>();
      final List<AdminHud.Staff> left = new ArrayList<>();

      boolean isEmpty() {
         return this.joined.isEmpty() && this.changed.isEmpty() && this.left.isEmpty();
      }
   }

   public static enum DetectionMethod {
      Auto,
      Names;
   }

   private static record GameModeSwitch(UUID id, GameType mode) {
   }

   private static final class Sighting {
      long provenAt;
      long alertedAt;
      long highlightUntil;
      boolean nearby;
      float distance;
      long bodyLostAt;
      int bodyTick;
      int switchAlertTick = -1;
      boolean switchedToSpectator;
      long untrackedSince;
      long testStart;
      long testUntil;

      boolean marked(long now) {
         return this.nearby || now < this.testUntil || this.provenAt != 0L && now - this.provenAt < 600000L;
      }

      boolean coolingDown(long now) {
         return this.alertedAt != 0L && now - this.alertedAt < 120000L;
      }
   }

   private static final class Staff {
      final UUID id;
      String name = "";
      StaffPanel.Presence presence = StaffPanel.Presence.ONLINE;
      int offTabScans;

      Staff(UUID id) {
         this.id = id;
      }

      void update(String name, StaffPanel.Presence presence) {
         this.name = name;
         this.presence = presence;
      }
   }

   private static record TestStaff(UUID id, String name, long startedAt, long highlightUntil, long expiresAt) {
   }
}
