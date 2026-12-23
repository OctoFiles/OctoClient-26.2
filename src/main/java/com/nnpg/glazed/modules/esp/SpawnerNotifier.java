package com.nnpg.glazed.modules.esp;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.GlazedWebhook;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.ChunkDataEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.MeteorToast;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.phys.Vec3;

public class SpawnerNotifier extends Module {
   private final SettingGroup sg_general = this.settings.getDefaultGroup();
   private final SettingGroup sg_notifications = this.settings.createGroup("Notifications");
   private final SettingGroup sg_webhook = this.settings.createGroup("Webhook");
   private final SettingGroup sg_render = this.settings.createGroup("Render");
   private final Setting<Boolean> show_coordinates = this.sg_general
      .add(
         new BoolSetting.Builder()
            .name("show-coordinates")
            .description("Show spawner coordinates in notifications.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> show_distance = this.sg_general
      .add(
         new BoolSetting.Builder().name("show-distance").description("Show distance to spawner in notifications.").defaultValue(Boolean.valueOf(true)).build()
      );
   private final Setting<SpawnerNotifier.Mode> notification_mode = this.sg_notifications
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("notification-mode"))
                  .description("The mode to use for notifications."))
               .defaultValue(SpawnerNotifier.Mode.Both))
            .build()
      );
   private final Setting<Boolean> disconnect_on_find = this.sg_notifications
      .add(new BoolSetting.Builder().name("disconnect-on-find").description("Disconnect when a spawner is found.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> notifications = this.sg_notifications
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> webhook_enabled = this.sg_webhook
      .add(new BoolSetting.Builder().name("webhook-enabled").description("Enable webhook notifications.").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<String> webhook_url = this.sg_webhook
      .add(
         new StringSetting.Builder().name("webhook-url").description("Discord webhook URL.").defaultValue("").visible(() -> this.webhook_enabled.get()).build()
      );
   private final Setting<Boolean> self_ping = this.sg_webhook
      .add(
         new BoolSetting.Builder()
            .name("self-ping")
            .description("Ping yourself in the webhook message")
            .defaultValue(Boolean.valueOf(false))
            .visible(() -> this.webhook_enabled.get())
            .build()
      );
   private final Setting<String> discord_id = this.sg_webhook
      .add(
         new StringSetting.Builder()
            .name("discord-id")
            .description("Your Discord user ID for pinging")
            .defaultValue("")
            .visible(() -> this.webhook_enabled.get() && this.self_ping.get())
            .build()
      );
   private final Setting<Boolean> show_esp = this.sg_render
      .add(new BoolSetting.Builder().name("show-esp").description("Highlight spawners with ESP boxes.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<SettingColor> esp_color = this.sg_render
      .add(
         new ColorSetting.Builder()
            .name("esp-color")
            .description("Color for the ESP boxes")
            .defaultValue(new SettingColor(255, 0, 0, 100))
            .visible(() -> this.show_esp.get())
            .build()
      );
   private final Setting<ShapeMode> shape_mode = this.sg_render
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("shape-mode"))
                     .description("Rendering mode for the ESP boxes"))
                  .defaultValue(ShapeMode.Both))
               .visible(() -> this.show_esp.get()))
            .build()
      );
   private final Setting<Boolean> show_tracers = this.sg_render
      .add(new BoolSetting.Builder().name("show-tracers").description("Draw tracer lines to spawners").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<SettingColor> tracer_color = this.sg_render
      .add(
         new ColorSetting.Builder()
            .name("tracer-color")
            .description("Color for the tracer lines")
            .defaultValue(new SettingColor(255, 0, 0, 200))
            .visible(() -> this.show_tracers.get())
            .build()
      );
   private final Setting<Boolean> only_render_new = this.sg_render
      .add(
         new BoolSetting.Builder()
            .name("only-render-new")
            .description("Only render ESP/tracers for newly discovered spawners")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Double> render_distance = this.sg_render
      .add(
         new DoubleSetting.Builder()
            .name("render-distance")
            .description("Maximum distance to render ESP/tracers (0 = unlimited)")
            .defaultValue(0.0)
            .min(0.0)
            .max(500.0)
            .sliderMax(200.0)
            .build()
      );
   private final Set<ChunkPos> processed_chunks = new HashSet<>();
   private final Set<BlockPos> found_spawner_positions = new HashSet<>();
   private final Set<BlockPos> new_found_spawners = new HashSet<>();
   private int prune_ticks = 0;
   private int total_spawners_found = 0;

   public SpawnerNotifier() {
      super(GlazedAddon.esp, "spawner-notifier", "Notifies when spawners are detected with multiple notification options and visual ESP");
   }

   @Override
   public void onActivate() {
      this.processed_chunks.clear();
      this.found_spawner_positions.clear();
      this.new_found_spawners.clear();
      this.total_spawners_found = 0;
      if (this.notifications.get()) {
         this.info("SpawnerNotifier activated!", new Object[0]);
      }
   }

   @Override
   public void onDeactivate() {
      if (this.notifications.get()) {
         this.info("SpawnerNotifier deactivated. Found %d spawners total this session.", new Object[]{this.total_spawners_found});
      }
   }

   @EventHandler
   private void on_chunk_data(ChunkDataEvent event) {
      if (this.mc.player != null && this.mc.level != null) {
         ChunkPos chunk_pos = event.chunk().getPos();
         if (!this.processed_chunks.contains(chunk_pos)) {
            List<BlockPos> chunk_spawners = new ArrayList<>();
            boolean has_spawners = false;

            for (BlockEntity block_entity : event.chunk().getBlockEntities().values()) {
               if (block_entity instanceof SpawnerBlockEntity) {
                  BlockPos pos = block_entity.getBlockPos();
                  chunk_spawners.add(pos);
                  if (!this.found_spawner_positions.contains(pos)) {
                     this.found_spawner_positions.add(pos);
                     this.new_found_spawners.add(pos);
                  }

                  has_spawners = true;
                  this.total_spawners_found++;
               }
            }

            if (has_spawners) {
               this.processed_chunks.add(chunk_pos);
               this.handle_spawners_found(chunk_pos, chunk_spawners);
            }
         }
      }
   }

   @EventHandler
   private void on_tick(TickEvent.Post event) {
      if (this.mc.player != null && ++this.prune_ticks >= 60) {
         this.prune_ticks = 0;
         this.prune_distant();
      }
   }

   private void prune_distant() {
      int chunkRadius = this.mc.options.renderDistance().get() + 4;
      int blockRadius = chunkRadius * 16;
      long blockRadiusSq = (long)blockRadius * (long)blockRadius;
      int playerChunkX = this.mc.player.chunkPosition().x();
      int playerChunkZ = this.mc.player.chunkPosition().z();
      double px = this.mc.player.getX();
      double pz = this.mc.player.getZ();
      this.processed_chunks.removeIf(pos -> Math.abs(pos.x() - playerChunkX) > chunkRadius || Math.abs(pos.z() - playerChunkZ) > chunkRadius);
      this.found_spawner_positions.removeIf(pos -> {
         double dx = (double)pos.getX() + 0.5 - px;
         double dz = (double)pos.getZ() + 0.5 - pz;
         return dx * dx + dz * dz > (double)blockRadiusSq;
      });
      this.new_found_spawners.retainAll(this.found_spawner_positions);
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.mc.player != null && (this.show_esp.get() || this.show_tracers.get())) {
         Vec3 playerPos = this.mc.player.getPosition(event.tickDelta);
         Color sideColor = new Color(this.esp_color.get());
         Color lineColor = new Color(this.esp_color.get());
         Color tracerColorValue = new Color(this.tracer_color.get());
         double maxDistance = this.render_distance.get();

         for (BlockPos pos : this.found_spawner_positions) {
            if (!this.only_render_new.get() || this.new_found_spawners.contains(pos)) {
               if (maxDistance > 0.0) {
                  double dx = (double)pos.getX() + 0.5 - playerPos.x;
                  double dy = (double)pos.getY() + 0.5 - playerPos.y;
                  double dz = (double)pos.getZ() + 0.5 - playerPos.z;
                  if (dx * dx + dy * dy + dz * dz > maxDistance * maxDistance) {
                     continue;
                  }
               }

               if (this.show_esp.get()) {
                  event.renderer.box(pos, sideColor, lineColor, this.shape_mode.get(), 0);
               }

               if (this.show_tracers.get()) {
                  Vec3 blockCenter = Vec3.atCenterOf(pos);
                  Vec3 startPos;
                  if (this.mc.options.getCameraType().isFirstPerson()) {
                     Vec3 lookDirection = this.mc.player.getLookAngle();
                     startPos = new Vec3(
                        playerPos.x + lookDirection.x * 0.5,
                        playerPos.y + (double)this.mc.player.getEyeHeight(this.mc.player.getPose()) + lookDirection.y * 0.5,
                        playerPos.z + lookDirection.z * 0.5
                     );
                  } else {
                     startPos = new Vec3(playerPos.x, playerPos.y + (double)this.mc.player.getEyeHeight(this.mc.player.getPose()), playerPos.z);
                  }

                  event.renderer.line(startPos.x, startPos.y, startPos.z, blockCenter.x, blockCenter.y, blockCenter.z, tracerColorValue);
               }
            }
         }
      }
   }

   private void handle_spawners_found(ChunkPos chunk_pos, List<BlockPos> spawner_positions) {
      String message = this.build_notification_message(chunk_pos, spawner_positions.size());
      switch ((SpawnerNotifier.Mode)this.notification_mode.get()) {
         case Chat:
            if (this.notifications.get()) {
               this.info(message, new Object[0]);
            }
            break;
         case Toast:
            this.show_toast_notification(message);
            break;
         case Both:
            if (this.notifications.get()) {
               this.info(message, new Object[0]);
            }

            this.show_toast_notification(message);
      }

      if (this.webhook_enabled.get() && !this.webhook_url.get().trim().isEmpty()) {
         this.send_webhook_notification(chunk_pos, spawner_positions);
      }

      if (this.disconnect_on_find.get()) {
         this.handle_disconnection(chunk_pos, spawner_positions);
      }
   }

   private String build_notification_message(ChunkPos chunk_pos, int spawner_count) {
      StringBuilder msg = new StringBuilder();
      if (spawner_count == 1) {
         msg.append("Spawner found");
      } else {
         msg.append("Spawners found: x").append(spawner_count);
      }

      if (this.show_coordinates.get()) {
         int center_x = chunk_pos.x() * 16 + 8;
         int center_z = chunk_pos.z() * 16 + 8;
         msg.append(" at chunk ").append(center_x).append(", ").append(center_z);
      }

      if (this.show_distance.get() && this.mc.player != null) {
         int center_x = chunk_pos.x() * 16 + 8;
         int center_z = chunk_pos.z() * 16 + 8;
         double distance = this.mc.player.position().distanceTo(new Vec3((double)center_x, this.mc.player.getY(), (double)center_z));
         msg.append(" (").append(String.format("%.1f", distance)).append("m away)");
      }

      return msg.toString();
   }

   private void show_toast_notification(String message) {
      try {
         MeteorToast toast = new MeteorToast.Builder(this.title).text(message).icon(Items.SPAWNER).build();
         this.mc.gui.toastManager().addToast(toast);
      } catch (Exception var3) {
         if (this.notifications.get()) {
            this.info(message, new Object[0]);
         }
      }
   }

   private void send_webhook_notification(ChunkPos chunk_pos, List<BlockPos> spawner_positions) {
      if (this.webhook_url.get().trim().isEmpty()) {
         if (this.notifications.get()) {
            this.warning("Webhook URL not configured!", new Object[0]);
         }
      } else {
         String server_info = this.mc.getCurrentServer() != null ? this.mc.getCurrentServer().ip : "Unknown Server";
         int center_x = chunk_pos.x() * 16 + 8;
         int center_z = chunk_pos.z() * 16 + 8;
         StringBuilder spawners_breakdown = new StringBuilder();

         for (int i = 0; i < spawner_positions.size(); i++) {
            BlockPos pos = spawner_positions.get(i);
            spawners_breakdown.append(String.format("• Spawner %d: %d, %d, %d\n", i + 1, pos.getX(), pos.getY(), pos.getZ()));
         }

         String detection_reason = spawner_positions.size() == 1
            ? "Single spawner detected"
            : String.format("%d spawners found in same chunk", spawner_positions.size());
         GlazedWebhook.to(this.webhook_url.get())
            .username("Spawner Notifier")
            .ping(this.self_ping.get() ? this.discord_id.get() : null)
            .title("\ud83d\udd25 Spawner Alert")
            .description(String.format("Spawner%s detected in chunk at %d, %d!", spawner_positions.size() > 1 ? "s" : "", center_x, center_z))
            .color(15158332)
            .field("Detection Reason", detection_reason, false)
            .field("Total Spawners Found", String.valueOf(spawner_positions.size()), false)
            .field("Spawner Positions", spawners_breakdown.toString(), false)
            .field("Chunk Coordinates", center_x + ", " + center_z, true)
            .field("Server", server_info, true)
            .field("Time", "<t:" + System.currentTimeMillis() / 1000L + ":R>", true)
            .footer("Spawner Notifier")
            .onError(message -> {
               if (this.notifications.get()) {
                  this.error("Failed to send webhook: " + message, new Object[0]);
               }
            })
            .send();
      }
   }

   private void handle_disconnection(ChunkPos chunk_pos, List<BlockPos> spawner_positions) {
      int center_x = chunk_pos.x() * 16 + 8;
      int center_z = chunk_pos.z() * 16 + 8;
      if (this.notifications.get()) {
         this.info("SPAWNER%s FOUND! Disconnecting and disabling module...", new Object[]{spawner_positions.size() > 1 ? "S" : ""});
      }

      this.toggle();
      if (this.mc.player != null) {
         String disconnect_message = spawner_positions.size() == 1
            ? String.format("SPAWNER FOUND AT %d, %d, %d!", spawner_positions.get(0).getX(), spawner_positions.get(0).getY(), spawner_positions.get(0).getZ())
            : String.format("SPAWNERS FOUND IN CHUNK %d, %d!", center_x, center_z);
         this.mc.player.connection.handleDisconnect(new ClientboundDisconnectPacket(Component.literal(disconnect_message)));
      }
   }

   @Override
   public String getInfoString() {
      return String.valueOf(this.total_spawners_found);
   }

   public int get_detected_spawner_count() {
      return this.total_spawners_found;
   }

   public Set<ChunkPos> get_processed_chunks() {
      return new HashSet<>(this.processed_chunks);
   }

   public Set<BlockPos> get_found_spawner_positions() {
      return new HashSet<>(this.found_spawner_positions);
   }

   public Set<BlockPos> get_new_found_spawners() {
      return new HashSet<>(this.new_found_spawners);
   }

   public static enum Mode {
      Chat,
      Toast,
      Both;
   }
}
