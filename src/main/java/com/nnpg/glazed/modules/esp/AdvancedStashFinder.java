package com.nnpg.glazed.modules.esp;

import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.GlazedWebhook;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.world.ChunkDataEvent;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.widgets.pressable.WMinus;
import meteordevelopment.meteorclient.pathing.PathManagers;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StorageBlockListSetting;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.render.MeteorToast;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AdvancedStashFinder extends Module {
   private static final Logger LOG = LoggerFactory.getLogger("Glazed");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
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
            .description("The minimum amount of storage blocks in a chunk to record the chunk.")
            .defaultValue(Integer.valueOf(4))
            .min(1)
            .sliderMin(1)
            .sliderMax(100)
            .build()
      );
   private final Setting<Integer> minimumDistance = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("minimum-distance")
            .description("The minimum distance you must be from spawn to record a certain chunk.")
            .defaultValue(Integer.valueOf(0))
            .min(0)
            .sliderMax(10000)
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
   private final Setting<Boolean> disconnectOnFind = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("disconnect-on-base-find")
            .description("Automatically disconnect from the server when a base is found.")
            .defaultValue(Boolean.valueOf(false))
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
   private final Setting<AdvancedStashFinder.Mode> notificationMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("notification-mode"))
                     .description("The mode to use for notifications."))
                  .defaultValue(AdvancedStashFinder.Mode.Both))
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
   public List<AdvancedStashFinder.Chunk> chunks = new ArrayList<>();

   public AdvancedStashFinder() {
      super(GlazedAddon.esp, "advanced-stash-finder", "Advanced stash finder with webhook support and auto-disconnect.");
   }

   @Override
   public void onActivate() {
      this.load();
   }

   @EventHandler
   private void onChunkData(ChunkDataEvent event) {
      double chunkXAbs = (double)Math.abs(event.chunk().getPos().x() * 16);
      double chunkZAbs = (double)Math.abs(event.chunk().getPos().z() * 16);
      if (!(Math.sqrt(chunkXAbs * chunkXAbs + chunkZAbs * chunkZAbs) < (double)this.minimumDistance.get().intValue())) {
         AdvancedStashFinder.Chunk chunk = new AdvancedStashFinder.Chunk(event.chunk().getPos());

         for (BlockEntity blockEntity : event.chunk().getBlockEntities().values()) {
            BlockEntityType<?> type = blockEntity.getType();
            if (blockEntity instanceof SpawnerBlockEntity) {
               chunk.spawners++;
            } else if (this.storageBlocks.get().contains(type)) {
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
         if (this.criticalSpawner.get() && chunk.spawners > 0) {
            isStash = true;
            isCriticalSpawner = true;
            detectionReason = "Spawner(s) detected (Critical mode)";
         } else if (chunk.getTotal() >= this.minimumStorageCount.get()) {
            isStash = true;
            detectionReason = "Storage threshold reached (" + chunk.getTotal() + " blocks)";
         }

         if (isStash) {
            AdvancedStashFinder.Chunk prevChunk = null;
            int i = this.chunks.indexOf(chunk);
            if (i < 0) {
               this.chunks.add(chunk);
            } else {
               prevChunk = this.chunks.set(i, chunk);
            }

            this.saveJson();
            this.saveCsv();
            boolean isNewOrUpdated = !chunk.equals(prevChunk) || !chunk.countsEqual(prevChunk);
            if (this.sendNotifications.get() && isNewOrUpdated) {
               String stashType = isCriticalSpawner ? "spawner base" : "stash";
               switch ((AdvancedStashFinder.Mode)this.notificationMode.get()) {
                  case Chat:
                     this.info("Found %s at (highlight)%s(default), (highlight)%s(default). %s", new Object[]{stashType, chunk.x, chunk.z, detectionReason});
                     break;
                  case Toast: {
                     MeteorToast toast = new MeteorToast.Builder(this.title)
                        .text("Found " + stashType.substring(0, 1).toUpperCase() + stashType.substring(1) + "!")
                        .icon(Items.CHEST)
                        .build();
                     this.mc.gui.toastManager().addToast(toast);
                     break;
                  }
                  case Both: {
                     this.info("Found %s at (highlight)%s(default), (highlight)%s(default). %s", new Object[]{stashType, chunk.x, chunk.z, detectionReason});
                     MeteorToast toast = new MeteorToast.Builder(this.title)
                        .text("Found " + stashType.substring(0, 1).toUpperCase() + stashType.substring(1) + "!")
                        .icon(Items.CHEST)
                        .build();
                     this.mc.gui.toastManager().addToast(toast);
                  }
               }
            }

            if (this.enableWebhook.get() && isNewOrUpdated) {
               this.sendWebhookNotification(chunk, isCriticalSpawner, detectionReason);
            }

            if (this.disconnectOnFind.get() && isNewOrUpdated) {
               this.toggle();
               if (this.mc.level != null) {
                  this.mc.level.disconnect(Component.empty());
               }
            }
         }
      }
   }

   private void sendWebhookNotification(AdvancedStashFinder.Chunk chunk, boolean isCriticalSpawner, String detectionReason) {
      if (this.webhookUrl.get().trim().isEmpty()) {
         this.warning("Webhook URL not configured!", new Object[0]);
      } else {
         String serverInfo = this.mc.getCurrentServer() != null ? this.mc.getCurrentServer().ip : "Unknown Server";
         String stashType = isCriticalSpawner ? "Spawner Base" : "Stash";
         StringBuilder itemsFound = new StringBuilder();
         int totalItems = 0;
         if (chunk.spawners > 0) {
            itemsFound.append("Spawners: ").append(chunk.spawners).append("\n");
            totalItems += chunk.spawners;
         }

         if (chunk.chests > 0) {
            itemsFound.append("Chests: ").append(chunk.chests).append("\n");
            totalItems += chunk.chests;
         }

         if (chunk.barrels > 0) {
            itemsFound.append("Barrels: ").append(chunk.barrels).append("\n");
            totalItems += chunk.barrels;
         }

         if (chunk.shulkers > 0) {
            itemsFound.append("Shulker Boxes: ").append(chunk.shulkers).append("\n");
            totalItems += chunk.shulkers;
         }

         if (chunk.enderChests > 0) {
            itemsFound.append("Ender Chests: ").append(chunk.enderChests).append("\n");
            totalItems += chunk.enderChests;
         }

         if (chunk.furnaces > 0) {
            itemsFound.append("Furnaces: ").append(chunk.furnaces).append("\n");
            totalItems += chunk.furnaces;
         }

         if (chunk.dispensersDroppers > 0) {
            itemsFound.append("Dispensers/Droppers: ").append(chunk.dispensersDroppers).append("\n");
            totalItems += chunk.dispensersDroppers;
         }

         if (chunk.hoppers > 0) {
            itemsFound.append("Hoppers: ").append(chunk.hoppers).append("\n");
            totalItems += chunk.hoppers;
         }

         GlazedWebhook.to(this.webhookUrl.get())
            .username("Advanced Stashfinder")
            .ping(this.selfPing.get() ? this.discordId.get() : null)
            .title("\ud83d\udce6 Advanced Stashfinder Alert")
            .description(String.format("%s found at coordinates %d, %d!", stashType, chunk.x, chunk.z))
            .color(isCriticalSpawner ? 16711680 : 3066993)
            .field("Detection Reason", detectionReason, false)
            .field("Total Items Found", String.valueOf(totalItems), false)
            .field("Items Breakdown", itemsFound.toString(), false)
            .field("Coordinates", chunk.x + ", " + chunk.z, true)
            .field("Server", serverInfo, true)
            .field("Time", "<t:" + System.currentTimeMillis() / 1000L + ":R>", true)
            .footer("Advanced Stashfinder")
            .onError(message -> this.error("Failed to send webhook: " + message, new Object[0]))
            .send();
      }
   }

   @Override
   public WWidget getWidget(GuiTheme theme) {
      this.chunks.sort(Comparator.comparingInt(value -> -value.getTotal()));
      WVerticalList list = theme.verticalList();
      WButton clear = list.add(theme.button("Clear")).widget();
      WTable table = new WTable();
      if (!this.chunks.isEmpty()) {
         list.add(table);
      }

      clear.action = () -> {
         this.chunks.clear();
         table.clear();
      };
      this.fillTable(theme, table);
      return list;
   }

   private void fillTable(GuiTheme theme, WTable table) {
      for (AdvancedStashFinder.Chunk chunk : this.chunks) {
         table.add(theme.label("Pos: " + chunk.x + ", " + chunk.z));
         table.add(theme.label("Total: " + chunk.getTotal()));
         WButton open = table.add(theme.button("Open")).widget();
         open.action = () -> this.mc.gui.setScreen(new AdvancedStashFinder.ChunkScreen(theme, chunk));
         WButton gotoBtn = table.add(theme.button("Goto")).widget();
         gotoBtn.action = () -> PathManagers.get().moveTo(new BlockPos(chunk.x, 0, chunk.z), true);
         WMinus delete = table.add(theme.minus()).widget();
         delete.action = () -> {
            if (this.chunks.remove(chunk)) {
               table.clear();
               this.fillTable(theme, table);
               this.saveJson();
               this.saveCsv();
            }
         };
         table.row();
      }
   }

   private void load() {
      boolean loaded = false;
      File file = this.getJsonFile();
      if (file.exists()) {
         try {
            FileReader reader = new FileReader(file);
            this.chunks = (List<AdvancedStashFinder.Chunk>)GSON.fromJson(reader, (new TypeToken<List<AdvancedStashFinder.Chunk>>() {
               {
                  Objects.requireNonNull(AdvancedStashFinder.this);
               }
            }).getType());
            reader.close();

            for (AdvancedStashFinder.Chunk chunk : this.chunks) {
               chunk.calculatePos();
            }

            loaded = true;
         } catch (Exception var8) {
            LOG.warn("Could not load saved stash data", var8);
            if (this.chunks == null) {
               this.chunks = new ArrayList<>();
            }
         }
      }

      file = this.getCsvFile();
      if (!loaded && file.exists()) {
         try {
            BufferedReader reader = new BufferedReader(new FileReader(file));
            reader.readLine();

            String line;
            while ((line = reader.readLine()) != null) {
               String[] values = line.split(",");
               AdvancedStashFinder.Chunk chunk = new AdvancedStashFinder.Chunk(new ChunkPos(Integer.parseInt(values[0]), Integer.parseInt(values[1])));
               chunk.chests = Integer.parseInt(values[2]);
               chunk.barrels = Integer.parseInt(values[3]);
               chunk.shulkers = Integer.parseInt(values[4]);
               chunk.enderChests = Integer.parseInt(values[5]);
               chunk.furnaces = Integer.parseInt(values[6]);
               chunk.dispensersDroppers = Integer.parseInt(values[7]);
               chunk.hoppers = Integer.parseInt(values[8]);
               if (values.length > 9) {
                  chunk.spawners = Integer.parseInt(values[9]);
               }

               this.chunks.add(chunk);
            }

            reader.close();
         } catch (Exception var7) {
            LOG.warn("Could not load saved stash data", var7);
            if (this.chunks == null) {
               this.chunks = new ArrayList<>();
            }
         }
      }
   }

   private void saveCsv() {
      try {
         File file = this.getCsvFile();
         file.getParentFile().mkdirs();
         Writer writer = new FileWriter(file);
         writer.write("X,Z,Chests,Barrels,Shulkers,EnderChests,Furnaces,DispensersDroppers,Hoppers,Spawners\n");

         for (AdvancedStashFinder.Chunk chunk : this.chunks) {
            chunk.write(writer);
         }

         writer.close();
      } catch (IOException var5) {
         LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var5);
      }
   }

   private void saveJson() {
      try {
         File file = this.getJsonFile();
         file.getParentFile().mkdirs();
         Writer writer = new FileWriter(file);
         GSON.toJson(this.chunks, writer);
         writer.close();
      } catch (IOException var3) {
         LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var3);
      }
   }

   private File getJsonFile() {
      return new File(new File(new File(MeteorClient.FOLDER, "stashes"), Utils.getFileWorldName()), "advanced-stashes.json");
   }

   private File getCsvFile() {
      return new File(new File(new File(MeteorClient.FOLDER, "stashes"), Utils.getFileWorldName()), "advanced-stashes.csv");
   }

   @Override
   public String getInfoString() {
      return String.valueOf(this.chunks.size());
   }

   public static class Chunk {
      private static final StringBuilder sb = new StringBuilder();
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

      public Chunk(ChunkPos chunkPos) {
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

      public void write(Writer writer) throws IOException {
         sb.setLength(0);
         sb.append(this.x).append(',').append(this.z).append(',');
         sb.append(this.chests)
            .append(',')
            .append(this.barrels)
            .append(',')
            .append(this.shulkers)
            .append(',')
            .append(this.enderChests)
            .append(',')
            .append(this.furnaces)
            .append(',')
            .append(this.dispensersDroppers)
            .append(',')
            .append(this.hoppers)
            .append(',')
            .append(this.spawners)
            .append('\n');
         writer.write(sb.toString());
      }

      public boolean countsEqual(AdvancedStashFinder.Chunk c) {
         return c == null
            ? false
            : this.chests != c.chests
               || this.barrels != c.barrels
               || this.shulkers != c.shulkers
               || this.enderChests != c.enderChests
               || this.furnaces != c.furnaces
               || this.dispensersDroppers != c.dispensersDroppers
               || this.hoppers != c.hoppers
               || this.spawners != c.spawners;
      }

      @Override
      public boolean equals(Object o) {
         if (this == o) {
            return true;
         } else if (o != null && this.getClass() == o.getClass()) {
            AdvancedStashFinder.Chunk chunk = (AdvancedStashFinder.Chunk)o;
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

   private static class ChunkScreen extends WindowScreen {
      private final AdvancedStashFinder.Chunk chunk;

      public ChunkScreen(GuiTheme theme, AdvancedStashFinder.Chunk chunk) {
         super(theme, "Chunk at " + chunk.x + ", " + chunk.z);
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
         t.add(this.theme.label("Dispensers and droppers:"));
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
