package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.GlazedWebhook;
import java.util.Objects;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.gui.widgets.WLabel;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.biome.Biome;

public class RTPer extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgCoordinates = this.settings.createGroup("Coordinates");
   private final SettingGroup sgBiome = this.settings.createGroup("Biome");
   private final SettingGroup sgWebhook = this.settings.createGroup("Webhook");
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<RTPer.RTPMode> rtpMode = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("rtp-mode"))
                  .description("RTP mode: Coordinates or Biome."))
               .defaultValue(RTPer.RTPMode.COORDINATES))
            .build()
      );
   private final Setting<Integer> targetX = this.sgCoordinates
      .add(
         new IntSetting.Builder()
            .name("target-x")
            .description("Target X coordinate.")
            .defaultValue(Integer.valueOf(0))
            .visible(() -> this.rtpMode.get() == RTPer.RTPMode.COORDINATES)
            .build()
      );
   private final Setting<Integer> targetZ = this.sgCoordinates
      .add(
         new IntSetting.Builder()
            .name("target-z")
            .description("Target Z coordinate.")
            .defaultValue(Integer.valueOf(0))
            .visible(() -> this.rtpMode.get() == RTPer.RTPMode.COORDINATES)
            .build()
      );
   private final Setting<String> distance = this.sgCoordinates
      .add(
         new StringSetting.Builder()
            .name("distance")
            .description("Distance to get within (supports k/m, e.g., 10k = 10000, 1.5m = 1500000).")
            .defaultValue("1000")
            .visible(() -> this.rtpMode.get() == RTPer.RTPMode.COORDINATES)
            .build()
      );
   private final Setting<RTPer.MinecraftBiome> targetBiome = this.sgBiome
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("target-biome"))
                     .description("Target biome to find."))
                  .defaultValue(RTPer.MinecraftBiome.PLAINS))
               .visible(() -> false))
            .build()
      );
   private final Setting<RTPer.RTPRegion> rtpRegion = this.sgGeneral
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("rtp-region")).description("RTP region to use."))
               .defaultValue(RTPer.RTPRegion.WEST))
            .build()
      );
   private final Setting<Boolean> disconnectOnReach = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("disconnect-on-reach")
            .description("Disconnect when reaching the target coordinates or finding the target biome.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> rtpDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("rtp-delay")
            .description("Delay between RTP attempts in seconds.")
            .defaultValue(Integer.valueOf(15))
            .min(1)
            .max(20)
            .sliderMin(11)
            .sliderMax(20)
            .build()
      );
   private final Setting<Boolean> webhookEnabled = this.sgWebhook
      .add(new BoolSetting.Builder().name("webhook-enabled").description("Enable webhook notifications.").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<String> webhookUrl = this.sgWebhook
      .add(new StringSetting.Builder().name("webhook-url").description("Discord webhook URL.").defaultValue("").visible(this.webhookEnabled::get).build());
   private final Setting<Boolean> selfPing = this.sgWebhook
      .add(
         new BoolSetting.Builder()
            .name("self-ping")
            .description("Ping yourself in the webhook message.")
            .defaultValue(Boolean.valueOf(false))
            .visible(this.webhookEnabled::get)
            .build()
      );
   private final Setting<String> discordId = this.sgWebhook
      .add(
         new StringSetting.Builder()
            .name("discord-id")
            .description("Your Discord user ID for pinging.")
            .defaultValue("")
            .visible(() -> this.webhookEnabled.get() && this.selfPing.get())
            .build()
      );
   private int tickTimer = 0;
   private boolean isRtping = false;
   private int rtpAttempts = 0;
   private BlockPos lastRtpPos = null;
   private double lastReportedDistance = -1.0;
   private int targetDistanceBlocks = 1000;
   private boolean biomeFound = false;

   public RTPer() {
      super(GlazedAddon.CATEGORY, "rtper", "RTP to specific coordinates or find specific biomes.");
   }

   @Override
   public void onActivate() {
      this.tickTimer = 0;
      this.isRtping = false;
      this.rtpAttempts = 0;
      this.lastRtpPos = null;
      this.lastReportedDistance = -1.0;
      this.biomeFound = false;
      if (this.rtpMode.get() == RTPer.RTPMode.COORDINATES) {
         this.targetDistanceBlocks = this.parseDistance();
      }

      if (this.mc.player != null) {
         if (this.rtpMode.get() == RTPer.RTPMode.COORDINATES) {
            double currentDist = this.getCurrentDistance();
            if (this.notifications.get()) {
               this.info("RTPer started - target: (%d, %d)", new Object[]{this.targetX.get(), this.targetZ.get()});
            }

            if (this.notifications.get()) {
               this.info("Distance: %s -> %d blocks", new Object[]{this.distance.get(), this.targetDistanceBlocks});
            }

            if (this.notifications.get()) {
               this.info("Current: %.1f blocks away", new Object[]{currentDist});
            }

            if (currentDist <= (double)this.targetDistanceBlocks) {
               if (this.notifications.get()) {
                  this.info("Already close enough!", new Object[0]);
               }

               this.toggle();
            }
         } else {
            if (this.notifications.get()) {
               this.info("RTPer started - Biome Finder mode", new Object[0]);
            }

            if (this.notifications.get()) {
               this.info("Target biome: %s", new Object[]{this.targetBiome.get().getDisplayName()});
            }
         }

         if (this.rtpMode.get() == RTPer.RTPMode.COORDINATES
            && (this.rtpRegion.get() == RTPer.RTPRegion.NETHER || this.rtpRegion.get() == RTPer.RTPRegion.END)
            && this.notifications.get()) {
            this.warning(
               "Using %s region with coordinate mode - make sure your coordinates are valid for this dimension!",
               new Object[]{this.rtpRegion.get().getCommandPart()}
            );
         }
      }
   }

   @Override
   public void onDeactivate() {
      if (this.rtpMode.get() == RTPer.RTPMode.COORDINATES) {
         if (this.notifications.get()) {
            this.info("Stopped after %d attempts", new Object[]{this.rtpAttempts});
         }
      } else if (this.notifications.get()) {
         this.info("Biome finder stopped after %d attempts", new Object[]{this.rtpAttempts});
      }

      this.isRtping = false;
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.level != null) {
         if (this.rtpMode.get() == RTPer.RTPMode.COORDINATES) {
            this.handleCoordinatesMode();
         } else {
            this.handleBiomeMode();
         }

         this.tickTimer++;
         if (this.isRtping && this.tickTimer >= this.rtpDelay.get() * 20) {
            this.isRtping = false;
         }

         if (this.tickTimer >= this.rtpDelay.get() * 20 && !this.isRtping) {
            this.performRTP();
            this.tickTimer = 0;
         }
      }
   }

   private void handleCoordinatesMode() {
      double currentDistance = this.getCurrentDistance();
      if (this.isNearTarget(currentDistance)) {
         if (this.notifications.get()) {
            this.info("Done! %.1f blocks away (target: %d)", new Object[]{currentDistance, this.targetDistanceBlocks});
         }

         if (this.webhookEnabled.get()) {
            this.sendWebhook(
               "Target Reached!",
               String.format(
                  "Got to %d, %d in %s\\nDistance: %.1f/%d blocks\\nAttempts: %d",
                  this.targetX.get(),
                  this.targetZ.get(),
                  this.rtpRegion.get().getCommandPart(),
                  currentDistance,
                  this.targetDistanceBlocks,
                  this.rtpAttempts
               ),
               65280
            );
         }

         if (this.disconnectOnReach.get()) {
            if (this.notifications.get()) {
               this.info("Disconnecting...", new Object[0]);
            }

            if (this.mc.level != null) {
               this.mc.level.disconnect(Component.empty());
            }
         }

         this.toggle();
      } else {
         if (this.tickTimer % 100 == 0 && Math.abs(currentDistance - this.lastReportedDistance) > 100.0) {
            if (this.notifications.get()) {
               this.info("Distance: %.1f blocks", new Object[]{currentDistance});
            }

            this.lastReportedDistance = currentDistance;
         }
      }
   }

   private void handleBiomeMode() {
      if (this.biomeFound) {
         if (this.notifications.get()) {
            this.info("Target biome found: %s", new Object[]{this.targetBiome.get().getDisplayName()});
         }

         if (this.webhookEnabled.get()) {
            this.sendWebhook(
               "Biome Found!",
               String.format(
                  "Found %s biome in %s!\\nAttempts: %d\\nPosition: %d, %d, %d",
                  this.targetBiome.get().getDisplayName(),
                  this.rtpRegion.get().getCommandPart(),
                  this.rtpAttempts,
                  this.mc.player.blockPosition().getX(),
                  this.mc.player.blockPosition().getY(),
                  this.mc.player.blockPosition().getZ()
               ),
               65280
            );
         }

         if (this.disconnectOnReach.get()) {
            if (this.notifications.get()) {
               this.info("Disconnecting...", new Object[0]);
            }

            this.disconnectWithMessage("Glazed: found requested biome");
         }

         this.toggle();
      } else if (this.isInTargetBiome()) {
         this.biomeFound = true;
      } else {
         if (this.tickTimer % 100 == 0) {
            String currentBiome = this.getCurrentBiome();
            if (this.notifications.get()) {
               this.info("Current biome: %s", new Object[]{currentBiome});
            }
         }
      }
   }

   private boolean isInTargetBiome() {
      if (this.mc.level != null && this.mc.player != null) {
         BlockPos pos = this.mc.player.blockPosition();
         String biomeId = this.getBiomeIdAt(pos);
         return biomeId == null ? false : biomeId.equals(this.targetBiome.get().getId());
      } else {
         return false;
      }
   }

   private String getCurrentBiome() {
      if (this.mc.level != null && this.mc.player != null) {
         BlockPos pos = this.mc.player.blockPosition();
         String biomeId = this.getBiomeIdAt(pos);
         if (biomeId == null) {
            return "Unknown";
         } else {
            for (RTPer.MinecraftBiome minecraftBiome : RTPer.MinecraftBiome.values()) {
               if (minecraftBiome.getId().equals(biomeId)) {
                  return minecraftBiome.getDisplayName();
               }
            }

            return this.toDisplayName(biomeId);
         }
      } else {
         return "Unknown";
      }
   }

   private String getBiomeIdAt(BlockPos pos) {
      if (this.mc.level == null) {
         return null;
      } else {
         Biome biome = this.mc.level.getBiome(pos).value();
         if (biome == null) {
            return null;
         } else {
            Identifier id = this.mc.level.registryAccess().lookupOrThrow(Registries.BIOME).getKey(biome);
            return id != null ? id.toString() : null;
         }
      }
   }

   private String toDisplayName(String id) {
      if (id != null && !id.isEmpty()) {
         String raw = id.contains(":") ? id.substring(id.indexOf(":") + 1) : id;
         String[] parts = raw.split("_");
         StringBuilder b = new StringBuilder();

         for (int i = 0; i < parts.length; i++) {
            String p = parts[i];
            if (!p.isEmpty()) {
               b.append(Character.toUpperCase(p.charAt(0)));
               if (p.length() > 1) {
                  b.append(p.substring(1));
               }

               if (i < parts.length - 1) {
                  b.append(' ');
               }
            }
         }

         return b.toString();
      } else {
         return "Unknown";
      }
   }

   private void disconnectWithMessage(String message) {
      try {
         if (this.mc != null) {
            if (this.mc.getConnection() != null && this.mc.getConnection().getConnection() != null) {
               this.mc.getConnection().getConnection().disconnect(Component.literal(message));
               return;
            }

            if (this.mc.player != null && this.mc.player.connection != null && this.mc.player.connection.getConnection() != null) {
               this.mc.player.connection.getConnection().disconnect(Component.literal(message));
               return;
            }

            if (this.mc.level != null) {
               this.mc.level.disconnect(Component.empty());
            }
         }
      } catch (Exception var3) {
         if (this.mc != null && this.mc.level != null) {
            this.mc.level.disconnect(Component.empty());
         }
      }
   }

   @EventHandler
   private void onPacketReceive(PacketEvent.Receive event) {
      if (event.packet instanceof ClientboundPlayerPositionPacket && this.mc.player != null) {
         this.isRtping = false;
         BlockPos currentPos = this.mc.player.blockPosition();
         if (this.lastRtpPos == null || !currentPos.equals(this.lastRtpPos)) {
            this.rtpAttempts++;
            this.lastRtpPos = currentPos;
            if (this.rtpMode.get() == RTPer.RTPMode.COORDINATES) {
               double distance = this.getCurrentDistance();
               if (this.notifications.get()) {
                  this.info(
                     "RTP %d done - pos: (%d, %d, %d) dist: %.1f",
                     new Object[]{this.rtpAttempts, currentPos.getX(), currentPos.getY(), currentPos.getZ(), distance}
                  );
               }

               if (this.lastReportedDistance > 0.0) {
                  double diff = this.lastReportedDistance - distance;
                  if (diff > 0.0) {
                     if (this.notifications.get()) {
                        this.info("Better by %.1f blocks", new Object[]{diff});
                     }
                  } else if (diff < -1000.0 && this.notifications.get()) {
                     this.info("Worse by %.1f blocks", new Object[]{Math.abs(diff)});
                  }
               }

               this.lastReportedDistance = distance;
            } else {
               String biome = this.getCurrentBiome();
               if (this.notifications.get()) {
                  this.info(
                     "RTP %d done - pos: (%d, %d, %d) biome: %s",
                     new Object[]{this.rtpAttempts, currentPos.getX(), currentPos.getY(), currentPos.getZ(), biome}
                  );
               }

               if (this.isInTargetBiome()) {
                  this.biomeFound = true;
               }
            }
         }
      }
   }

   private void performRTP() {
      if (this.mc.player != null) {
         this.isRtping = true;
         ChatUtils.sendPlayerMsg("/rtp " + this.rtpRegion.get().getCommandPart());
         if (this.rtpMode.get() == RTPer.RTPMode.COORDINATES) {
            double currentDistance = this.getCurrentDistance();
            if (this.notifications.get()) {
               this.info("Attempting RTP (%s) - current: %.1f blocks", new Object[]{this.rtpRegion.get().getCommandPart(), currentDistance});
            }
         } else if (this.notifications.get()) {
            this.info(
               "Attempting RTP (%s) - searching for %s biome", new Object[]{this.rtpRegion.get().getCommandPart(), this.targetBiome.get().getDisplayName()}
            );
         }
      }
   }

   private boolean isNearTarget() {
      return this.isNearTarget(this.getCurrentDistance());
   }

   private boolean isNearTarget(double currentDistance) {
      return currentDistance <= (double)this.targetDistanceBlocks;
   }

   private double getCurrentDistance() {
      if (this.mc.player == null) {
         return Double.MAX_VALUE;
      } else {
         BlockPos pos = this.mc.player.blockPosition();
         double dx = (double)(pos.getX() - this.targetX.get());
         double dz = (double)(pos.getZ() - this.targetZ.get());
         return Math.sqrt(dx * dx + dz * dz);
      }
   }

   private int parseDistance() {
      String dist = this.distance.get().toLowerCase().trim();
      if (dist.isEmpty()) {
         if (this.notifications.get()) {
            this.error("Empty distance, using 1000", new Object[0]);
         }

         return 1000;
      } else {
         try {
            if (dist.endsWith("k")) {
               String num = dist.substring(0, dist.length() - 1).trim();
               if (num.isEmpty()) {
                  if (this.notifications.get()) {
                     this.error("Bad format: '%s', using 1000", new Object[]{dist});
                  }

                  return 1000;
               } else {
                  double val = Double.parseDouble(num);
                  return (int)(val * 1000.0);
               }
            } else if (dist.endsWith("m")) {
               String num = dist.substring(0, dist.length() - 1).trim();
               if (num.isEmpty()) {
                  if (this.notifications.get()) {
                     this.error("Bad format: '%s', using 1000", new Object[]{dist});
                  }

                  return 1000;
               } else {
                  double val = Double.parseDouble(num);
                  return (int)(val * 1000000.0);
               }
            } else {
               return Integer.parseInt(dist);
            }
         } catch (NumberFormatException var5) {
            if (this.notifications.get()) {
               this.error("Can't parse '%s': %s, using 1000", new Object[]{dist, var5.getMessage()});
            }

            return 1000;
         }
      }
   }

   private void sendWebhook(String title, String description, int color) {
      if (this.webhookEnabled.get() && !this.webhookUrl.get().isEmpty()) {
         String serverInfo = this.mc.getCurrentServer() != null ? this.mc.getCurrentServer().ip : "Unknown Server";
         GlazedWebhook.to(this.webhookUrl.get())
            .username("RTPer Webhook")
            .ping(this.selfPing.get() ? this.discordId.get() : null)
            .title("\ud83c\udfaf RTPer Alert")
            .description(description)
            .color(color)
            .field("Status", title, true)
            .field("Server", serverInfo, true)
            .field("Time", "<t:" + System.currentTimeMillis() / 1000L + ":R>", true)
            .footer("RTPer by Glazed")
            .onError(message -> {
               if (this.notifications.get()) {
                  this.error("Webhook error: %s", new Object[]{message});
               }
            })
            .send();
      }
   }

   @Override
   public WWidget getWidget(GuiTheme theme) {
      WTable table = theme.table();
      table.add(theme.label("Biome Picker:"));
      WLabel current = table.add(theme.label(this.targetBiome.get().getDisplayName())).expandX().widget();
      WButton open = table.add(theme.button("Select")).widget();
      open.action = () -> {
         if (this.rtpMode.get() == RTPer.RTPMode.BIOME) {
            this.mc.gui.setScreen(new RTPer.BiomePickerScreen(theme, current));
         }
      };
      table.row();
      return table;
   }

   private class BiomePickerScreen extends WindowScreen {
      private WTable listTable;
      private WTextBox searchBox;
      private final WLabel currentLabel;

      public BiomePickerScreen(GuiTheme theme, WLabel currentLabel) {
         Objects.requireNonNull(RTPer.this);
         super(theme, "Select Biome");
         this.currentLabel = currentLabel;
      }

      @Override
      public void initWidgets() {
         this.searchBox = this.<WTextBox>add(this.theme.textBox("")).expandX().widget();
         this.searchBox.setFocused(true);
         this.searchBox.action = this::reloadList;
         this.add(this.theme.horizontalSeparator()).expandX();
         this.listTable = this.<WTable>add(this.theme.table()).expandX().widget();
         this.reloadList();
      }

      private void reloadList() {
         this.listTable.clear();
         String query = this.searchBox.get().trim().toLowerCase();

         for (RTPer.MinecraftBiome biome : RTPer.MinecraftBiome.values()) {
            String name = biome.getDisplayName();
            if (query.isEmpty() || name.toLowerCase().contains(query)) {
               this.listTable.add(this.theme.label(name)).expandX();
               WButton select = this.listTable.add(this.theme.button("Use")).widget();
               select.action = () -> {
                  RTPer.this.targetBiome.set(biome);
                  if (this.currentLabel != null) {
                     this.currentLabel.set(biome.getDisplayName());
                  }

                  RTPer.this.mc.gui.setScreen(null);
               };
               this.listTable.row();
            }
         }
      }
   }

   public static enum MinecraftBiome {
      PLAINS("Plains", "minecraft:plains"),
      SUNFLOWER_PLAINS("Sunflower Plains", "minecraft:sunflower_plains"),
      SNOWY_PLAINS("Snowy Plains", "minecraft:snowy_plains"),
      FOREST("Forest", "minecraft:forest"),
      FLOWER_FOREST("Flower Forest", "minecraft:flower_forest"),
      BIRCH_FOREST("Birch Forest", "minecraft:birch_forest"),
      OLD_GROWTH_BIRCH_FOREST("Old Growth Birch Forest", "minecraft:old_growth_birch_forest"),
      DARK_FOREST("Dark Forest", "minecraft:dark_forest"),
      OAK_AND_BIRCH_FOREST("Oak and Birch Forest", "minecraft:oak_and_birch_forest"),
      TAIGA("Taiga", "minecraft:taiga"),
      SNOWY_TAIGA("Snowy Taiga", "minecraft:snowy_taiga"),
      OLD_GROWTH_SPRUCE_TAIGA("Old Growth Spruce Taiga", "minecraft:old_growth_spruce_taiga"),
      OLD_GROWTH_PINE_TAIGA("Old Growth Pine Taiga", "minecraft:old_growth_pine_taiga"),
      JUNGLE("Jungle", "minecraft:jungle"),
      SPARSE_JUNGLE("Sparse Jungle", "minecraft:sparse_jungle"),
      BAMBOO_JUNGLE("Bamboo Jungle", "minecraft:bamboo_jungle"),
      DESERT("Desert", "minecraft:desert"),
      SAVANNA("Savanna", "minecraft:savanna"),
      SAVANNA_PLATEAU("Savanna Plateau", "minecraft:savanna_plateau"),
      WINDSWEPT_SAVANNA("Windswept Savanna", "minecraft:windswept_savanna"),
      BADLANDS("Badlands", "minecraft:badlands"),
      ERODED_BADLANDS("Eroded Badlands", "minecraft:eroded_badlands"),
      WOODED_BADLANDS("Wooded Badlands", "minecraft:wooded_badlands"),
      SWAMP("Swamp", "minecraft:swamp"),
      MANGROVE_SWAMP("Mangrove Swamp", "minecraft:mangrove_swamp"),
      BEACH("Beach", "minecraft:beach"),
      SNOWY_SLOPES("Snowy Slopes", "minecraft:snowy_slopes"),
      JAGGED_PEAKS("Jagged Peaks", "minecraft:jagged_peaks"),
      FROZEN_PEAKS("Frozen Peaks", "minecraft:frozen_peaks"),
      STONY_PEAKS("Stony Peaks", "minecraft:stony_peaks"),
      OCEAN("Ocean", "minecraft:ocean"),
      WARM_OCEAN("Warm Ocean", "minecraft:warm_ocean"),
      LUKEWARM_OCEAN("Lukewarm Ocean", "minecraft:lukewarm_ocean"),
      COLD_OCEAN("Cold Ocean", "minecraft:cold_ocean"),
      FROZEN_OCEAN("Frozen Ocean", "minecraft:frozen_ocean"),
      DEEP_OCEAN("Deep Ocean", "minecraft:deep_ocean"),
      DEEP_WARM_OCEAN("Deep Warm Ocean", "minecraft:deep_warm_ocean"),
      DEEP_LUKEWARM_OCEAN("Deep Lukewarm Ocean", "minecraft:deep_lukewarm_ocean"),
      DEEP_COLD_OCEAN("Deep Cold Ocean", "minecraft:deep_cold_ocean"),
      DEEP_FROZEN_OCEAN("Deep Frozen Ocean", "minecraft:deep_frozen_ocean"),
      RIVER("River", "minecraft:river"),
      FROZEN_RIVER("Frozen River", "minecraft:frozen_river"),
      MUSHROOM_FIELDS("Mushroom Fields", "minecraft:mushroom_fields"),
      DRIPSTONE_CAVES("Dripstone Caves", "minecraft:dripstone_caves"),
      LUSH_CAVES("Lush Caves", "minecraft:lush_caves"),
      DEEP_DARK("Deep Dark", "minecraft:deep_dark"),
      NETHER_WASTES("Nether Wastes", "minecraft:nether_wastes"),
      SOUL_SAND_VALLEY("Soul Sand Valley", "minecraft:soul_sand_valley"),
      CRIMSON_FOREST("Crimson Forest", "minecraft:crimson_forest"),
      WARPED_FOREST("Warped Forest", "minecraft:warped_forest"),
      BASALT_DELTAS("Basalt Deltas", "minecraft:basalt_deltas"),
      THE_END("The End", "minecraft:the_end"),
      END_HIGHLANDS("End Highlands", "minecraft:end_highlands"),
      END_MIDLANDS("End Midlands", "minecraft:end_midlands"),
      SMALL_END_ISLANDS("Small End Islands", "minecraft:small_end_islands"),
      END_BARRENS("End Barrens", "minecraft:end_barrens"),
      CAVES("Caves", "minecraft:caves"),
      GROVE("Grove", "minecraft:grove"),
      MEADOW("Meadow", "minecraft:meadow"),
      CHERRY_GROVE("Cherry Grove", "minecraft:cherry_grove");

      private final String displayName;
      private final String id;

      private MinecraftBiome(String displayName, String id) {
         this.displayName = displayName;
         this.id = id;
      }

      public String getDisplayName() {
         return this.displayName;
      }

      public String getId() {
         return this.id;
      }

      @Override
      public String toString() {
         return this.displayName;
      }
   }

   public static enum RTPMode {
      COORDINATES("Coordinates"),
      BIOME("Biome");

      private final String displayName;

      private RTPMode(String displayName) {
         this.displayName = displayName;
      }

      public String getDisplayName() {
         return this.displayName;
      }
   }

   public static enum RTPRegion {
      ASIA("asia"),
      EAST("east"),
      EU_CENTRAL("eu central"),
      EU_WEST("eu west"),
      OCEANIA("oceania"),
      WEST("west"),
      NETHER("nether"),
      END("end");

      private final String commandPart;

      private RTPRegion(String commandPart) {
         this.commandPart = commandPart;
      }

      public String getCommandPart() {
         return this.commandPart;
      }
   }
}
