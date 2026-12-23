package com.nnpg.glazed.modules.esp;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.GlazedWebhook;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.ChunkDataEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BlockListSetting;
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
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

public class BlockNotifier extends Module {
   private final SettingGroup sg_general = this.settings.getDefaultGroup();
   private final SettingGroup sg_notifications = this.settings.createGroup("Notifications");
   private final SettingGroup sg_webhook = this.settings.createGroup("Webhook");
   private final SettingGroup sg_render = this.settings.createGroup("Render");
   private final Setting<List<Block>> blocks_to_find = this.sg_general
      .add(new BlockListSetting.Builder().name("blocks-to-find").description("Blocks to notify when found.").defaultValue(Collections.emptyList()).build());
   private final Setting<BlockNotifier.Mode> notification_mode = this.sg_notifications
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("notification-mode"))
                  .description("The mode to use for notifications."))
               .defaultValue(BlockNotifier.Mode.Both))
            .build()
      );
   private final Setting<Boolean> disconnect_on_find = this.sg_notifications
      .add(new BoolSetting.Builder().name("disconnect-on-find").description("Disconnect when a block is found.").defaultValue(Boolean.valueOf(false)).build());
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
            .description("Ping yourself in the webhook message.")
            .defaultValue(Boolean.valueOf(false))
            .visible(() -> this.webhook_enabled.get())
            .build()
      );
   private final Setting<String> discord_id = this.sg_webhook
      .add(
         new StringSetting.Builder()
            .name("discord-id")
            .description("Your Discord user ID for pinging.")
            .defaultValue("")
            .visible(() -> this.webhook_enabled.get() && this.self_ping.get())
            .build()
      );
   private final Setting<Boolean> show_esp = this.sg_render
      .add(new BoolSetting.Builder().name("show-esp").description("Highlight found blocks with ESP boxes.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<SettingColor> esp_color = this.sg_render
      .add(
         new ColorSetting.Builder()
            .name("esp-color")
            .description("Color for the ESP boxes")
            .defaultValue(new SettingColor(255, 165, 0, 100))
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
      .add(new BoolSetting.Builder().name("show-tracers").description("Draw tracer lines to found blocks").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<SettingColor> tracer_color = this.sg_render
      .add(
         new ColorSetting.Builder()
            .name("tracer-color")
            .description("Color for the tracer lines")
            .defaultValue(new SettingColor(255, 165, 0, 200))
            .visible(() -> this.show_tracers.get())
            .build()
      );
   private final Setting<Boolean> only_render_new = this.sg_render
      .add(
         new BoolSetting.Builder()
            .name("only-render-new")
            .description("Only render ESP/tracers for newly discovered blocks")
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
   private final Set<BlockPos> found_block_positions = new HashSet<>();
   private final Set<BlockPos> new_found_blocks = new HashSet<>();
   private final Map<BlockPos, Block> block_type_map = new HashMap<>();
   private int prune_ticks = 0;
   private int total_blocks_found = 0;

   public BlockNotifier() {
      super(GlazedAddon.esp, "block-notifier", "Notifies when specific blocks are detected with multiple notification options and visual ESP.");
   }

   @Override
   public void onActivate() {
      this.processed_chunks.clear();
      this.found_block_positions.clear();
      this.new_found_blocks.clear();
      this.block_type_map.clear();
      this.total_blocks_found = 0;
      if (this.notifications.get()) {
         this.info("BlockNotifier activated!", new Object[0]);
      }
   }

   @Override
   public void onDeactivate() {
      if (this.notifications.get()) {
         this.info("BlockNotifier deactivated. Found %d blocks total this session.", new Object[]{this.total_blocks_found});
      }
   }

   @EventHandler
   private void on_prune_tick(TickEvent.Post event) {
      if (this.mc.player != null && ++this.prune_ticks >= 60) {
         this.prune_ticks = 0;
         int chunkRadius = this.mc.options.renderDistance().get() + 4;
         long blockRadiusSq = (long)(chunkRadius * 16) * (long)(chunkRadius * 16);
         int playerChunkX = this.mc.player.chunkPosition().x();
         int playerChunkZ = this.mc.player.chunkPosition().z();
         double px = this.mc.player.getX();
         double pz = this.mc.player.getZ();
         this.processed_chunks.removeIf(pos -> Math.abs(pos.x() - playerChunkX) > chunkRadius || Math.abs(pos.z() - playerChunkZ) > chunkRadius);
         this.found_block_positions.removeIf(pos -> {
            double dx = (double)pos.getX() + 0.5 - px;
            double dz = (double)pos.getZ() + 0.5 - pz;
            return dx * dx + dz * dz > (double)blockRadiusSq;
         });
         this.new_found_blocks.retainAll(this.found_block_positions);
         this.block_type_map.keySet().retainAll(this.found_block_positions);
      }
   }

   @EventHandler
   private void on_chunk_data(ChunkDataEvent event) {
      if (this.mc.player != null && this.mc.level != null) {
         ChunkPos chunk_pos = event.chunk().getPos();
         if (!this.processed_chunks.contains(chunk_pos)) {
            Map<Block, Integer> found_blocks = new HashMap<>();
            Map<Block, List<BlockPos>> block_positions = new HashMap<>();
            boolean has_target_blocks = false;

            for (int x = 0; x < 16; x++) {
               for (int z = 0; z < 16; z++) {
                  for (int y = this.mc.level.getMinY(); y < this.mc.level.getHeight(); y++) {
                     BlockPos pos = new BlockPos(chunk_pos.getMinBlockX() + x, y, chunk_pos.getMinBlockZ() + z);
                     Block block = this.mc.level.getBlockState(pos).getBlock();
                     if (this.blocks_to_find.get().contains(block)) {
                        found_blocks.put(block, found_blocks.getOrDefault(block, 0) + 1);
                        block_positions.computeIfAbsent(block, k -> new ArrayList<>()).add(pos);
                        if (!this.found_block_positions.contains(pos)) {
                           this.found_block_positions.add(pos);
                           this.new_found_blocks.add(pos);
                           this.block_type_map.put(pos, block);
                        }

                        has_target_blocks = true;
                        this.total_blocks_found++;
                     }
                  }
               }
            }

            if (has_target_blocks) {
               this.processed_chunks.add(chunk_pos);
               this.handle_blocks_found(chunk_pos, found_blocks);
            }
         }
      }
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.mc.player != null && (this.show_esp.get() || this.show_tracers.get())) {
         Vec3 playerPos = this.mc.player.getPosition(event.tickDelta);
         Color sideColor = new Color(this.esp_color.get());
         Color lineColor = new Color(this.esp_color.get());
         Color tracerColorValue = new Color(this.tracer_color.get());
         double maxDistance = this.render_distance.get();

         for (BlockPos pos : this.found_block_positions) {
            if (!this.only_render_new.get() || this.new_found_blocks.contains(pos)) {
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

   private void handle_blocks_found(ChunkPos chunk_pos, Map<Block, Integer> found_blocks) {
      String message = this.build_notification_message(chunk_pos, found_blocks);
      String detection_reason = this.build_detection_reason(found_blocks);
      switch ((BlockNotifier.Mode)this.notification_mode.get()) {
         case Chat:
            if (this.notifications.get()) {
               this.info(message, new Object[0]);
            }
            break;
         case Toast:
            this.show_toast_notification(message, found_blocks);
            break;
         case Both:
            if (this.notifications.get()) {
               this.info(message, new Object[0]);
            }

            this.show_toast_notification(message, found_blocks);
      }

      if (this.webhook_enabled.get() && !this.webhook_url.get().trim().isEmpty()) {
         this.send_webhook_notification(chunk_pos, found_blocks, detection_reason);
      }

      if (this.disconnect_on_find.get()) {
         this.handle_disconnection(chunk_pos, found_blocks);
      }
   }

   private String build_notification_message(ChunkPos chunk_pos, Map<Block, Integer> found_blocks) {
      StringBuilder msg = new StringBuilder();
      if (found_blocks.size() == 1) {
         Entry<Block, Integer> entry = found_blocks.entrySet().iterator().next();
         Block block = entry.getKey();
         int count = entry.getValue();
         if (count == 1) {
            msg.append("Target block found: ").append(block.getName().getString());
         } else {
            msg.append("Target blocks found: ").append(block.getName().getString()).append(" x").append(count);
         }
      } else {
         msg.append("Target blocks found: ");
         List<String> block_list = new ArrayList<>();
         int total = 0;

         for (Entry<Block, Integer> entry : found_blocks.entrySet()) {
            Block block = entry.getKey();
            int count = entry.getValue();
            total += count;
            if (count == 1) {
               block_list.add(block.getName().getString());
            } else {
               block_list.add(String.format("%s x%d", block.getName().getString(), count));
            }
         }

         msg.append(String.join(", ", block_list));
         msg.append(String.format(" (%d total)", total));
      }

      int center_x = chunk_pos.x() * 16 + 8;
      int center_z = chunk_pos.z() * 16 + 8;
      msg.append(" at chunk ").append(center_x).append(", ").append(center_z);
      return msg.toString();
   }

   private String build_detection_reason(Map<Block, Integer> found_blocks) {
      if (found_blocks.size() == 1) {
         Entry<Block, Integer> entry = found_blocks.entrySet().iterator().next();
         return String.format("%s detected in chunk", entry.getKey().getName().getString());
      } else {
         return String.format("%d different target block types found", found_blocks.size());
      }
   }

   private void show_toast_notification(String message, Map<Block, Integer> found_blocks) {
      try {
         Block first_block = found_blocks.keySet().iterator().next();
         MeteorToast toast = new MeteorToast.Builder(this.title).text(message).icon(first_block.asItem()).build();
         this.mc.gui.toastManager().addToast(toast);
      } catch (Exception var5) {
         if (this.notifications.get()) {
            this.info(message, new Object[0]);
         }
      }
   }

   private void send_webhook_notification(ChunkPos chunk_pos, Map<Block, Integer> found_blocks, String detection_reason) {
      if (this.webhook_url.get().trim().isEmpty()) {
         if (this.notifications.get()) {
            this.warning("Webhook URL not configured!", new Object[0]);
         }
      } else {
         String server_info = this.mc.getCurrentServer() != null ? this.mc.getCurrentServer().ip : "Unknown Server";
         int center_x = chunk_pos.x() * 16 + 8;
         int center_z = chunk_pos.z() * 16 + 8;
         StringBuilder items_breakdown = new StringBuilder();
         int total_items = 0;

         for (Entry<Block, Integer> entry : found_blocks.entrySet()) {
            String block_name = entry.getKey().getName().getString();
            int count = entry.getValue();
            items_breakdown.append(String.format("• %s: x%d\n", block_name, count));
            total_items += count;
         }

         GlazedWebhook.to(this.webhook_url.get())
            .username("Block Notifier")
            .ping(this.self_ping.get() ? this.discord_id.get() : null)
            .title("\ud83c\udfaf Block Notifier Alert")
            .description(String.format("Target blocks detected in chunk at %d, %d!", center_x, center_z))
            .color(3447003)
            .field("Detection Reason", detection_reason, false)
            .field("Total Items Found", String.valueOf(total_items), false)
            .field("Items Breakdown", items_breakdown.toString(), false)
            .field("Coordinates", center_x + ", " + center_z, true)
            .field("Server", server_info, true)
            .field("Time", "<t:" + System.currentTimeMillis() / 1000L + ":R>", true)
            .footer("Block Notifier")
            .onError(message -> {
               if (this.notifications.get()) {
                  this.error("Failed to send webhook: " + message, new Object[0]);
               }
            })
            .send();
      }
   }

   private void handle_disconnection(ChunkPos chunk_pos, Map<Block, Integer> found_blocks) {
      int center_x = chunk_pos.x() * 16 + 8;
      int center_z = chunk_pos.z() * 16 + 8;
      if (this.notifications.get()) {
         this.info("TARGET BLOCKS FOUND! Disconnecting...", new Object[0]);
      }

      this.toggle();
      if (this.mc.player != null) {
         String first_block_name = found_blocks.keySet().iterator().next().getName().getString();
         this.mc
            .player
            .connection
            .handleDisconnect(
               new ClientboundDisconnectPacket(Component.literal(String.format("TARGET BLOCKS FOUND: %s at %d, %d!", first_block_name, center_x, center_z)))
            );
      }
   }

   @Override
   public String getInfoString() {
      return String.valueOf(this.total_blocks_found);
   }

   public int get_detected_block_count() {
      return this.total_blocks_found;
   }

   public Set<ChunkPos> get_processed_chunks() {
      return new HashSet<>(this.processed_chunks);
   }

   public Set<BlockPos> get_found_block_positions() {
      return new HashSet<>(this.found_block_positions);
   }

   public Set<BlockPos> get_new_found_blocks() {
      return new HashSet<>(this.new_found_blocks);
   }

   public static enum Mode {
      Chat,
      Toast,
      Both;
   }
}
