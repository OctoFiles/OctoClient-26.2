package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.GlazedScheduler;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import meteordevelopment.meteorclient.events.world.ChunkDataEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StorageBlockListSetting;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.render.MeteorToast;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.phys.Vec3;

public class RTPEndBaseFinder extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgWebhook = this.settings.createGroup("Webhook");
   private final Setting<List<BlockEntityType<?>>> storageBlocks = this.sgGeneral
      .add(
         new StorageBlockListSetting.Builder()
            .name("storage-blocks")
            .description("Select the storage blocks to search for.")
            .defaultValue(StorageBlockListSetting.STORAGE_BLOCKS)
            .build()
      );
   private final Setting<Integer> minimumStorageCount = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("minimum-storage-count")
            .description("The minimum amount of storage blocks in a chunk to record the chunk (spawners ignore this limit).")
            .defaultValue(Integer.valueOf(4))
            .min(1)
            .sliderMin(1)
            .sliderMax(100)
            .build()
      );
   private final Setting<Boolean> criticalSpawner = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("critical-spawner")
            .description("Mark chunk as stash even if only a single spawner is found.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> rtpInterval = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("rtp-interval")
            .description("Interval between RTP commands in seconds.")
            .defaultValue(Integer.valueOf(10))
            .min(5)
            .sliderMin(5)
            .sliderMax(60)
            .build()
      );
   private final Setting<Boolean> disconnectOnBaseFind = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("disconnect-on-base-find")
            .description("Automatically disconnect when a base is found.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> sendNotifications = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("notifications")
            .description("Sends Minecraft notifications when new stashes are found.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<RTPEndBaseFinder.Mode> notificationMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("notification-mode"))
                     .description("The mode to use for notifications."))
                  .defaultValue(RTPEndBaseFinder.Mode.Both))
               .visible(this.sendNotifications::get))
            .build()
      );
   private final Setting<Boolean> enableWebhook = this.sgWebhook
      .add(
         new BoolSetting.Builder()
            .name("webhook")
            .description("Send webhook notifications when stashes are found")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<String> webhookUrl = this.sgWebhook
      .add(new StringSetting.Builder().name("webhook-url").description("Discord webhook URL").defaultValue("").visible(this.enableWebhook::get).build());
   private final Setting<Boolean> selfPing = this.sgWebhook
      .add(
         new BoolSetting.Builder()
            .name("self-ping")
            .description("Ping yourself in the webhook message")
            .defaultValue(Boolean.valueOf(false))
            .visible(this.enableWebhook::get)
            .build()
      );
   private final Setting<String> discordId = this.sgWebhook
      .add(
         new StringSetting.Builder()
            .name("discord-id")
            .description("Your Discord user ID for pinging")
            .defaultValue("")
            .visible(() -> this.enableWebhook.get() && this.selfPing.get())
            .build()
      );
   public List<RTPEndBaseFinder.EndStashChunk> foundStashes = new ArrayList<>();
   private final Set<ChunkPos> processedChunks = new HashSet<>();
   private int pruneTicks = 0;
   private long lastRtpTime = 0L;
   private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).build();

   public RTPEndBaseFinder() {
      super(GlazedAddon.CATEGORY, "rtp-end-base-finder", "Continuously RTPs to the End and searches for stashes.");
   }

   @Override
   public void onActivate() {
      this.foundStashes.clear();
      this.processedChunks.clear();
      this.lastRtpTime = 0L;
      this.info("Started RTP End Base Finder", new Object[0]);
   }

   @Override
   public void onDeactivate() {
      this.processedChunks.clear();
   }

   @EventHandler
   private void onPruneTick(TickEvent.Post event) {
      if (this.mc.player != null && ++this.pruneTicks >= 100) {
         this.pruneTicks = 0;
         int radius = this.mc.options.renderDistance().get() + 6;
         int centreX = this.mc.player.chunkPosition().x();
         int centreZ = this.mc.player.chunkPosition().z();
         this.processedChunks.removeIf(pos -> Math.abs(pos.x() - centreX) > radius || Math.abs(pos.z() - centreZ) > radius);
      }
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.level != null) {
         long currentTime = System.currentTimeMillis();
         if (currentTime - this.lastRtpTime >= (long)this.rtpInterval.get().intValue() * 1000L) {
            ChatUtils.sendPlayerMsg("/rtp end");
            this.lastRtpTime = currentTime;
         }
      } else {
         if (this.isActive()) {
            this.toggle();
         }
      }
   }

   private boolean angleCheck(EnderMan entity) {
      Vec3 vec3d = this.mc.player.getViewVector(1.0F).normalize();
      Vec3 vec3d2 = new Vec3(entity.getX() - this.mc.player.getX(), entity.getEyeY() - this.mc.player.getEyeY(), entity.getZ() - this.mc.player.getZ());
      double d = vec3d2.length();
      vec3d2 = vec3d2.normalize();
      double e = vec3d.dot(vec3d2);
      return e > 1.0 - 0.025 / d;
   }

   @EventHandler
   private void onChunkData(ChunkDataEvent event) {
      if (this.mc.player != null) {
         ChunkPos chunkPos = event.chunk().getPos();
         if (!this.processedChunks.contains(chunkPos)) {
            RTPEndBaseFinder.EndStashChunk chunk = new RTPEndBaseFinder.EndStashChunk(chunkPos);
            boolean hasSpawner = false;

            for (int x = 0; x < 16; x++) {
               for (int z = 0; z < 16; z++) {
                  for (int y = 0; y < 80; y++) {
                     if (this.mc.level.getBlockState(new BlockPos(chunkPos.getMinBlockX() + x, y, chunkPos.getMinBlockZ() + z)).getBlock() == Blocks.SPAWNER) {
                        chunk.spawners++;
                        hasSpawner = true;
                     }
                  }
               }
            }

            for (BlockEntity blockEntity : event.chunk().getBlockEntities().values()) {
               BlockEntityType<?> type = blockEntity.getType();
               if (this.storageBlocks.get().contains(type)) {
                  if (blockEntity instanceof ChestBlockEntity) {
                     chunk.chests++;
                  } else if (blockEntity instanceof BarrelBlockEntity) {
                     chunk.barrels++;
                  } else if (blockEntity instanceof ShulkerBoxBlockEntity) {
                     chunk.shulkers++;
                  } else if (blockEntity instanceof EnderChestBlockEntity) {
                     chunk.enderChests++;
                  } else if (blockEntity instanceof AbstractFurnaceBlockEntity) {
                     chunk.furnaces++;
                  } else if (blockEntity instanceof DispenserBlockEntity) {
                     chunk.dispensersDroppers++;
                  } else if (blockEntity instanceof HopperBlockEntity) {
                     chunk.hoppers++;
                  }
               }
            }

            boolean isStash = false;
            boolean isCriticalSpawner = false;
            String detectionReason = "";
            if (this.criticalSpawner.get() && hasSpawner) {
               isStash = true;
               isCriticalSpawner = true;
               detectionReason = "Spawner(s) detected (Critical mode)";
            } else if (chunk.getTotalNonSpawner() >= this.minimumStorageCount.get()) {
               isStash = true;
               detectionReason = "Storage threshold reached (" + chunk.getTotalNonSpawner() + " blocks)";
            }

            if (isStash) {
               this.processedChunks.add(chunkPos);
               RTPEndBaseFinder.EndStashChunk prevChunk = null;
               int existingIndex = this.foundStashes.indexOf(chunk);
               if (existingIndex < 0) {
                  this.foundStashes.add(chunk);
               } else {
                  prevChunk = this.foundStashes.set(existingIndex, chunk);
               }

               if (this.sendNotifications.get() && (!chunk.equals(prevChunk) || !chunk.countsEqual(prevChunk))) {
                  String stashType = isCriticalSpawner ? "End spawner base" : "End stash";
                  switch ((RTPEndBaseFinder.Mode)this.notificationMode.get()) {
                     case Chat:
                        this.info("Found %s at (highlight)%s(default), (highlight)%s(default). %s", new Object[]{stashType, chunk.x, chunk.z, detectionReason});
                        break;
                     case Toast: {
                        MeteorToast toast = new MeteorToast.Builder(this.title)
                           .text("Found " + stashType.substring(0, 1).toUpperCase() + stashType.substring(1) + "!")
                           .icon(Items.ENDER_CHEST)
                           .build();
                        this.mc.gui.toastManager().addToast(toast);
                        break;
                     }
                     case Both: {
                        this.info("Found %s at (highlight)%s(default), (highlight)%s(default). %s", new Object[]{stashType, chunk.x, chunk.z, detectionReason});
                        MeteorToast toast = new MeteorToast.Builder(this.title)
                           .text("Found " + stashType.substring(0, 1).toUpperCase() + stashType.substring(1) + "!")
                           .icon(Items.ENDER_CHEST)
                           .build();
                        this.mc.gui.toastManager().addToast(toast);
                     }
                  }
               }

               if (this.enableWebhook.get() && (!chunk.equals(prevChunk) || !chunk.countsEqual(prevChunk))) {
                  this.sendWebhookNotification(chunk, isCriticalSpawner, detectionReason);
               }

               if (this.disconnectOnBaseFind.get()) {
                  String stashTypeForDisconnect = isCriticalSpawner ? "End spawner base" : "End stash";
                  this.disconnectPlayer(stashTypeForDisconnect, chunk);
               }
            }
         }
      }
   }

   private void disconnectPlayer(String stashType, RTPEndBaseFinder.EndStashChunk chunk) {
      this.info("Disconnecting due to " + stashType + " found at " + chunk.x + ", " + chunk.z, new Object[0]);
      this.toggle();
      GlazedScheduler.scheduleSeconds(
         () -> {
            if (this.mc.player != null) {
               this.mc
                  .player
                  .connection
                  .handleDisconnect(new ClientboundDisconnectPacket(Component.literal("END STASH FOUND AT " + chunk.x + ", " + chunk.z + "!")));
            }
         },
         1L
      );
   }

   private void sendWebhookNotification(RTPEndBaseFinder.EndStashChunk chunk, boolean isCriticalSpawner, String detectionReason) {
      String url = this.webhookUrl.get().trim();
      if (url.isEmpty()) {
         this.warning("Webhook URL not configured!", new Object[0]);
      } else {
         CompletableFuture.runAsync(
            () -> {
               try {
                  String serverInfo = this.mc.getCurrentServer() != null ? this.mc.getCurrentServer().ip : "Unknown Server";
                  String messageContent = "";
                  if (this.selfPing.get() && !this.discordId.get().trim().isEmpty()) {
                     messageContent = String.format("<@%s>", this.discordId.get().trim());
                  }

                  String stashType = isCriticalSpawner ? "End Spawner Base" : "End Stash";
                  String description = String.format("%s found at End coordinates %d, %d!", stashType, chunk.x, chunk.z);
                  StringBuilder itemsFound = new StringBuilder();
                  int totalItems = 0;
                  if (chunk.chests > 0) {
                     itemsFound.append("Chests: ").append(chunk.chests).append("\\n");
                     totalItems += chunk.chests;
                  }

                  if (chunk.barrels > 0) {
                     itemsFound.append("Barrels: ").append(chunk.barrels).append("\\n");
                     totalItems += chunk.barrels;
                  }

                  if (chunk.shulkers > 0) {
                     itemsFound.append("Shulker Boxes: ").append(chunk.shulkers).append("\\n");
                     totalItems += chunk.shulkers;
                  }

                  if (chunk.enderChests > 0) {
                     itemsFound.append("Ender Chests: ").append(chunk.enderChests).append("\\n");
                     totalItems += chunk.enderChests;
                  }

                  if (chunk.furnaces > 0) {
                     itemsFound.append("Furnaces: ").append(chunk.furnaces).append("\\n");
                     totalItems += chunk.furnaces;
                  }

                  if (chunk.dispensersDroppers > 0) {
                     itemsFound.append("Dispensers/Droppers: ").append(chunk.dispensersDroppers).append("\\n");
                     totalItems += chunk.dispensersDroppers;
                  }

                  if (chunk.hoppers > 0) {
                     itemsFound.append("Hoppers: ").append(chunk.hoppers).append("\\n");
                     totalItems += chunk.hoppers;
                  }

                  if (isCriticalSpawner) {
                     itemsFound.append("Spawners: Present\\n");
                  }

                  String jsonPayload = String.format(
                     "{\"content\":\"%s\",\"username\":\"RTP End-Stashfinder\",\"avatar_url\":\"https://i.imgur.com/OL2y1cr.png\",\"embeds\":[{\"title\":\"\ud83c\udf0c End Stashfinder Alert\",\"description\":\"%s\",\"color\":%d,\"fields\":[{\"name\":\"Detection Reason\",\"value\":\"%s\",\"inline\":false},{\"name\":\"Total Items Found\",\"value\":\"%d\",\"inline\":false},{\"name\":\"Items Breakdown\",\"value\":\"%s\",\"inline\":false},{\"name\":\"End Coordinates\",\"value\":\"%d, %d\",\"inline\":true},{\"name\":\"Server\",\"value\":\"%s\",\"inline\":true},{\"name\":\"Time\",\"value\":\"<t:%d:R>\",\"inline\":true}],\"footer\":{\"text\":\"RTP End-Stashfinder\"}}]}",
                     messageContent.replace("\"", "\\\""),
                     description.replace("\"", "\\\""),
                     isCriticalSpawner ? 9830144 : 8388736,
                     detectionReason.replace("\"", "\\\""),
                     totalItems,
                     itemsFound.toString().replace("\"", "\\\""),
                     chunk.x,
                     chunk.z,
                     serverInfo.replace("\"", "\\\""),
                     System.currentTimeMillis() / 1000L
                  );
                  HttpRequest request = HttpRequest.newBuilder()
                     .uri(URI.create(url))
                     .header("Content-Type", "application/json")
                     .POST(BodyPublishers.ofString(jsonPayload))
                     .timeout(Duration.ofSeconds(30L))
                     .build();
                  HttpResponse<String> response = this.httpClient.send(request, BodyHandlers.ofString());
                  if (response.statusCode() == 204) {
                     this.info("Webhook notification sent successfully", new Object[0]);
                  } else {
                     this.error("Webhook failed with status: " + response.statusCode(), new Object[0]);
                  }
               } catch (InterruptedException | IOException var14) {
                  this.error("Failed to send webhook: " + var14.getMessage(), new Object[0]);
               }
            }
         );
      }
   }

   @Override
   public String getInfoString() {
      return String.valueOf(this.foundStashes.size());
   }

   public static class EndStashChunk {
      public ChunkPos chunkPos;
      public transient int x;
      public transient int z;
      public int chests;
      public int barrels;
      public int shulkers;
      public int enderChests;
      public int furnaces;
      public int dispensersDroppers;
      public int hoppers;
      public int spawners;

      public EndStashChunk(ChunkPos chunkPos) {
         this.chunkPos = chunkPos;
         this.calculatePos();
      }

      public void calculatePos() {
         this.x = this.chunkPos.x() * 16 + 8;
         this.z = this.chunkPos.z() * 16 + 8;
      }

      public int getTotal() {
         return this.chests + this.barrels + this.shulkers + this.enderChests + this.furnaces + this.dispensersDroppers + this.hoppers + this.spawners;
      }

      public int getTotalNonSpawner() {
         return this.chests + this.barrels + this.shulkers + this.enderChests + this.furnaces + this.dispensersDroppers + this.hoppers;
      }

      public boolean countsEqual(RTPEndBaseFinder.EndStashChunk c) {
         return c == null
            ? false
            : this.chests == c.chests
               && this.barrels == c.barrels
               && this.shulkers == c.shulkers
               && this.enderChests == c.enderChests
               && this.furnaces == c.furnaces
               && this.dispensersDroppers == c.dispensersDroppers
               && this.hoppers == c.hoppers
               && this.spawners == c.spawners;
      }

      @Override
      public boolean equals(Object o) {
         if (this == o) {
            return true;
         } else if (o != null && this.getClass() == o.getClass()) {
            RTPEndBaseFinder.EndStashChunk chunk = (RTPEndBaseFinder.EndStashChunk)o;
            return Objects.equals(this.chunkPos, chunk.chunkPos);
         } else {
            return false;
         }
      }

      @Override
      public int hashCode() {
         return Objects.hash(this.chunkPos);
      }
   }

   private static class EndStashScreen extends WindowScreen {
      private final RTPEndBaseFinder.EndStashChunk chunk;

      public EndStashScreen(GuiTheme theme, RTPEndBaseFinder.EndStashChunk chunk) {
         super(theme, "End Stash at " + chunk.x + ", " + chunk.z);
         this.chunk = chunk;
      }

      @Override
      public void initWidgets() {
         WTable t = this.add(this.theme.table()).expandX().widget();
         t.add(this.theme.label("Total:"));
         t.add(this.theme.label(this.chunk.getTotal() + ""));
         t.row();
         t.add(this.theme.horizontalSeparator()).expandX();
         t.row();
         t.add(this.theme.label("Chests:"));
         t.add(this.theme.label(this.chunk.chests + ""));
         t.row();
         t.add(this.theme.label("Barrels:"));
         t.add(this.theme.label(this.chunk.barrels + ""));
         t.row();
         t.add(this.theme.label("Shulkers:"));
         t.add(this.theme.label(this.chunk.shulkers + ""));
         t.row();
         t.add(this.theme.label("Ender Chests:"));
         t.add(this.theme.label(this.chunk.enderChests + ""));
         t.row();
         t.add(this.theme.label("Spawners:"));
         t.add(this.theme.label(this.chunk.spawners + ""));
         t.row();
         t.add(this.theme.label("Furnaces:"));
         t.add(this.theme.label(this.chunk.furnaces + ""));
         t.row();
         t.add(this.theme.label("Dispensers/Droppers:"));
         t.add(this.theme.label(this.chunk.dispensersDroppers + ""));
         t.row();
         t.add(this.theme.label("Hoppers:"));
         t.add(this.theme.label(this.chunk.hoppers + ""));
      }
   }

   public static enum Mode {
      Chat,
      Toast,
      Both;
   }
}
