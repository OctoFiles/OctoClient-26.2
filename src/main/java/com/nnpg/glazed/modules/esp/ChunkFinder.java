package com.nnpg.glazed.modules.esp;

import com.nnpg.glazed.GlazedAddon;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.BlockUpdateEvent;
import meteordevelopment.meteorclient.events.world.ChunkDataEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.render.MeteorToast;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.polarbear.PolarBear;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ChunkFinder extends Module {
   private static final int MAGIC_NEIGHBOUR_LIGHT = 4;
   private static final int GEODE_MIN_Y = -64;
   private static final int GEODE_MAX_Y = 48;
   private static final int GEODE_HEIGHT = 113;
   private static final byte CELL_CRYSTAL = 1;
   private static final byte CELL_CALCITE = 2;
   private static final byte CELL_BASALT = 3;
   private static final byte CELL_AIR = 4;
   private static final byte CELL_SOLID = 5;
   private static final int[] NEIGHBOUR_X = new int[]{1, -1, 0, 0, 0, 0};
   private static final int[] NEIGHBOUR_Y = new int[]{0, 0, 1, -1, 0, 0};
   private static final int[] NEIGHBOUR_Z = new int[]{0, 0, 0, 0, 1, -1};
   private final SettingGroup sgDetection = this.settings.createGroup("Detection");
   private final SettingGroup sgAmethyst = this.settings.createGroup("Amethyst");
   private final SettingGroup sgRender = this.settings.createGroup("Render");
   private final SettingGroup sgBlockHighlight = this.settings.createGroup("Block Highlighting");
   private final SettingGroup sgPerformance = this.settings.createGroup("Performance");
   private final SettingGroup sgNotifications = this.settings.createGroup("Notifications");
   private final Setting<Boolean> detectDeepslate = this.sgDetection
      .add(new BoolSetting.Builder().name("detect-deepslate").description("Find deepslate blocks").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> detectCobbledDeepslate = this.sgDetection
      .add(new BoolSetting.Builder().name("detect-cobbled-deepslate").description("Find cobbled deepslate blocks").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> detectRotatedDeepslate = this.sgDetection
      .add(new BoolSetting.Builder().name("detect-rotated-deepslate").description("Find rotated deepslate blocks").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> detectEndStone = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("detect-end-stone")
            .description("Find end stone blocks (disabled in The End dimension)")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> ignoreExposed = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("ignore-exposed")
            .description("Ignore suspicious blocks that are exposed to air or fluid (treats water/lava like air)")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> ignoreTrialChambers = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("ignore-trial-chambers")
            .description("Ignore chunks containing trial chambers (based on waxed copper blocks and tuff bricks)")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> trialChamberThreshold = this.sgDetection
      .add(
         new IntSetting.Builder()
            .name("trial-chamber-threshold")
            .description("Minimum waxed copper or tuff brick blocks to identify a trial chamber")
            .defaultValue(Integer.valueOf(50))
            .range(1, 50)
            .sliderRange(1, 50)
            .visible(this.ignoreTrialChambers::get)
            .build()
      );
   private final Setting<Integer> deepslateThreshold = this.sgDetection
      .add(
         new IntSetting.Builder()
            .name("deepslate-threshold")
            .description("Min deepslate to flag chunk")
            .defaultValue(Integer.valueOf(1))
            .range(1, 15)
            .sliderRange(1, 15)
            .visible(this.detectDeepslate::get)
            .build()
      );
   private final Setting<Integer> cobbledDeepslateThreshold = this.sgDetection
      .add(
         new IntSetting.Builder()
            .name("cobbled-deepslate-threshold")
            .description("Min cobbled deepslate to flag chunk")
            .defaultValue(Integer.valueOf(4))
            .range(1, 15)
            .sliderRange(1, 15)
            .visible(this.detectCobbledDeepslate::get)
            .build()
      );
   private final Setting<Integer> rotatedDeepslateThreshold = this.sgDetection
      .add(
         new IntSetting.Builder()
            .name("rotated-threshold")
            .description("Min rotated deepslate to flag chunk")
            .defaultValue(Integer.valueOf(3))
            .range(1, 20)
            .sliderRange(1, 20)
            .visible(this.detectRotatedDeepslate::get)
            .build()
      );
   private final Setting<Integer> endStoneThreshold = this.sgDetection
      .add(
         new IntSetting.Builder()
            .name("end-stone-threshold")
            .description("Min end stone count to flag chunk")
            .defaultValue(Integer.valueOf(2))
            .range(1, 15)
            .sliderRange(1, 15)
            .visible(this.detectEndStone::get)
            .build()
      );
   private final Setting<Boolean> baseDetectors = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("base-detectors")
            .description("Score chunks against the player-activity detectors below.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> minScore = this.sgDetection
      .add(
         new IntSetting.Builder()
            .name("min-score")
            .description("Combined detector score needed to flag a chunk.")
            .defaultValue(Integer.valueOf(5))
            .min(1)
            .sliderRange(1, 30)
            .visible(this.baseDetectors::get)
            .build()
      );
   private final Setting<SettingColor> baseChunkColor = this.sgDetection
      .add(
         new ColorSetting.Builder()
            .name("base-chunk-color")
            .description("Colour for chunks flagged by the detectors.")
            .defaultValue(new SettingColor(0, 255, 80, 60))
            .visible(this.baseDetectors::get)
            .build()
      );
   private final Setting<Boolean> detCobble = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("cobble-lines")
            .description("Runs of cobblestone below y=0.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.baseDetectors::get)
            .build()
      );
   private final Setting<Boolean> detDeepslateBand = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("deepslate-band")
            .description("Polished/brick/tile/chiselled deepslate below y=0.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.baseDetectors::get)
            .build()
      );
   private final Setting<Boolean> detObsidian = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("obsidian-backbone")
            .description("Obsidian below y=20.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.baseDetectors::get)
            .build()
      );
   private final Setting<Boolean> detVeinInt = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("vein-integrity")
            .description("Valuable ore sitting next to storage.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.baseDetectors::get)
            .build()
      );
   private final Setting<Boolean> detVertVein = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("vertical-vein")
            .description("Ore stacked several deep in one column.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.baseDetectors::get)
            .build()
      );
   private final Setting<Boolean> detNeedle = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("needle-hole")
            .description("1x1 shafts mined straight down.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.baseDetectors::get)
            .build()
      );
   private final Setting<Boolean> detHiddenOre = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("hidden-ore")
            .description("Ore walled in on five of six sides.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.baseDetectors::get)
            .build()
      );
   private final Setting<Boolean> detPiston = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("piston-array")
            .description("Pistons below y=20.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.baseDetectors::get)
            .build()
      );
   private final Setting<Boolean> detMobCluster = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("mob-cluster")
            .description("Unusually dense mob counts.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.baseDetectors::get)
            .build()
      );
   private final Setting<Boolean> detDropped = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("dropped-items")
            .description("Item entities below y=0.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.baseDetectors::get)
            .build()
      );
   private final Setting<Boolean> detAirPocket = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("air-pocket")
            .description("Large hollowed-out cavities.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.baseDetectors::get)
            .build()
      );
   private final Setting<Boolean> detStair = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("synthetic-stair")
            .description("Crafted stair blocks below y=0.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.baseDetectors::get)
            .build()
      );
   private final Setting<Boolean> detPolarBear = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("polar-bear")
            .description("Polar bears, which do not spawn underground naturally.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.baseDetectors::get)
            .build()
      );
   private final Setting<Boolean> detChestCluster = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("chest-cluster")
            .description("Ten or more chests stacked below y=0.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.baseDetectors::get)
            .build()
      );
   private final Setting<Boolean> detectAmethyst = this.sgAmethyst
      .add(
         new BoolSetting.Builder()
            .name("detect-amethyst")
            .description("Flag geodes that have already been stripped of their budding amethyst.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> amethystSmartCheck = this.sgAmethyst
      .add(
         new BoolSetting.Builder()
            .name("smart-check")
            .description("Also require geode shape: dense, tightly clustered, wrapped in calcite and not open to air.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.detectAmethyst::get)
            .build()
      );
   private final Setting<Integer> amethystSensitivity = this.sgAmethyst
      .add(
         new IntSetting.Builder()
            .name("sensitivity")
            .description("Higher looses every amethyst threshold at once. 1 is strict, 10 catches almost anything.")
            .defaultValue(Integer.valueOf(5))
            .range(1, 10)
            .sliderRange(1, 10)
            .visible(this.detectAmethyst::get)
            .build()
      );
   private final Setting<SettingColor> amethystChunkColor = this.sgAmethyst
      .add(
         new ColorSetting.Builder()
            .name("amethyst-chunk-color")
            .description("Colour for chunks holding a stripped geode.")
            .defaultValue(new SettingColor(180, 100, 255, 60))
            .visible(this.detectAmethyst::get)
            .build()
      );
   private final Setting<Boolean> magicAmethyst = this.sgAmethyst
      .add(
         new BoolSetting.Builder()
            .name("magic-amthyst-detector-ig")
            .description("Flag chunks where a geode has unlit spawnable space around it.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> magicThreshold = this.sgAmethyst
      .add(
         new IntSetting.Builder()
            .name("magic-threshold")
            .description("Unlit spawnable spots a geode needs before the chunk is flagged.")
            .defaultValue(Integer.valueOf(12))
            .min(1)
            .max(100)
            .sliderRange(1, 100)
            .visible(this.magicAmethyst::get)
            .build()
      );
   private final Setting<Integer> magicScanRadius = this.sgAmethyst
      .add(
         new IntSetting.Builder()
            .name("magic-scan-radius")
            .description("How far around the middle of a geode to look.")
            .defaultValue(Integer.valueOf(8))
            .min(1)
            .max(24)
            .sliderRange(1, 24)
            .visible(this.magicAmethyst::get)
            .build()
      );
   private final Setting<Boolean> detectStructure = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("detect-structure")
            .description("Score chunks on redstone, farms and storage, and report a base chance.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> baseChanceThreshold = this.sgDetection
      .add(
         new IntSetting.Builder()
            .name("min-base-chance")
            .description("Base chance percent needed before a chunk is reported.")
            .defaultValue(Integer.valueOf(45))
            .range(20, 99)
            .sliderRange(20, 99)
            .visible(this.detectStructure::get)
            .build()
      );
   private final Setting<Boolean> structRepeater = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("powered-repeaters")
            .description("Powered repeaters, the strongest single signal.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.detectStructure::get)
            .build()
      );
   private final Setting<Boolean> structBeehive = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("occupied-beehives")
            .description("Beehives and bee nests that still hold bees.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.detectStructure::get)
            .build()
      );
   private final Setting<Boolean> structDeepslateFloor = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("cobbled-deepslate-floor")
            .description("Large cobbled deepslate spreads between y=0 and y=20.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.detectStructure::get)
            .build()
      );
   private final Setting<Boolean> structVines = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("vine-farm")
            .description("Dense vine growth.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.detectStructure::get)
            .build()
      );
   private final Setting<Boolean> structSeagrass = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("seagrass-farm")
            .description("Dense seagrass at or below y=70.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.detectStructure::get)
            .build()
      );
   private final Setting<Boolean> structFlowers = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("flower-farm")
            .description("Planted flowers at or below y=70.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.detectStructure::get)
            .build()
      );
   private final Setting<Boolean> structStorage = this.sgDetection
      .add(
         new BoolSetting.Builder()
            .name("crafting-storage")
            .description("Chests, barrels, furnaces, anvils and enchanting tables.")
            .defaultValue(Boolean.valueOf(true))
            .visible(this.detectStructure::get)
            .build()
      );
   private final Setting<SettingColor> structureChunkColor = this.sgDetection
      .add(
         new ColorSetting.Builder()
            .name("structure-chunk-color")
            .description("Colour for chunks flagged by the structure score.")
            .defaultValue(new SettingColor(255, 120, 0, 60))
            .visible(this.detectStructure::get)
            .build()
      );
   private final Setting<Double> renderY = this.sgRender
      .add(
         new DoubleSetting.Builder()
            .name("render-height")
            .description("Height to render chunk highlights")
            .defaultValue(64.0)
            .range(-64.0, 320.0)
            .sliderRange(-64.0, 320.0)
            .build()
      );
   private final Setting<ShapeMode> renderMode = this.sgRender
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("render-mode"))
                  .description("How to render highlighted chunks"))
               .defaultValue(ShapeMode.Both))
            .build()
      );
   private final Setting<SettingColor> chunkColor = this.sgRender
      .add(new ColorSetting.Builder().name("chunk-color").description("Color for suspicious chunks").defaultValue(new SettingColor(255, 215, 0, 120)).build());
   private final Setting<Double> thickness = this.sgRender
      .add(
         new DoubleSetting.Builder()
            .name("thickness")
            .description("Thickness of highlight box")
            .defaultValue(0.3)
            .range(0.1, 2.0)
            .sliderRange(0.1, 2.0)
            .build()
      );
   private final Setting<Integer> maxChunksToRender = this.sgRender
      .add(
         new IntSetting.Builder()
            .name("max-chunks-render")
            .description("Maximum highlighted chunks drawn per category")
            .defaultValue(Integer.valueOf(50))
            .range(10, 400)
            .sliderRange(10, 400)
            .build()
      );
   private final Setting<Boolean> highlightBlocks = this.sgBlockHighlight
      .add(new BoolSetting.Builder().name("highlight-blocks").description("Highlight individual suspicious blocks").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Integer> maxBlocksToRender = this.sgBlockHighlight
      .add(
         new IntSetting.Builder()
            .name("max-blocks-render")
            .description("Maximum number of blocks to highlight (performance)")
            .defaultValue(Integer.valueOf(200))
            .range(50, 1000)
            .sliderRange(50, 1000)
            .visible(this.highlightBlocks::get)
            .build()
      );
   private final Setting<ShapeMode> blockRenderMode = this.sgBlockHighlight
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("block-render-mode"))
                     .description("How to render individual blocks"))
                  .defaultValue(ShapeMode.Lines))
               .visible(this.highlightBlocks::get))
            .build()
      );
   private final Setting<SettingColor> deepslateBlockColor = this.sgBlockHighlight
      .add(
         new ColorSetting.Builder()
            .name("deepslate-color")
            .description("Color for deepslate blocks")
            .defaultValue(new SettingColor(100, 100, 100, 200))
            .visible(this.highlightBlocks::get)
            .build()
      );
   private final Setting<SettingColor> cobbledDeepslateBlockColor = this.sgBlockHighlight
      .add(
         new ColorSetting.Builder()
            .name("cobbled-deepslate-color")
            .description("Color for cobbled deepslate blocks")
            .defaultValue(new SettingColor(80, 80, 80, 200))
            .visible(this.highlightBlocks::get)
            .build()
      );
   private final Setting<SettingColor> rotatedDeepslateBlockColor = this.sgBlockHighlight
      .add(
         new ColorSetting.Builder()
            .name("rotated-deepslate-color")
            .description("Color for rotated deepslate blocks")
            .defaultValue(new SettingColor(120, 0, 120, 200))
            .visible(this.highlightBlocks::get)
            .build()
      );
   private final Setting<SettingColor> endStoneBlockColor = this.sgBlockHighlight
      .add(
         new ColorSetting.Builder()
            .name("end-stone-color")
            .description("Color for end stone blocks")
            .defaultValue(new SettingColor(255, 255, 200, 200))
            .visible(this.highlightBlocks::get)
            .build()
      );
   private final Setting<Boolean> useMultiThreading = this.sgPerformance
      .add(new BoolSetting.Builder().name("threading").description("Use background threads for scanning").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Integer> threadCount = this.sgPerformance
      .add(
         new IntSetting.Builder()
            .name("thread-count")
            .description("Number of worker threads")
            .defaultValue(Integer.valueOf(Math.max(1, Runtime.getRuntime().availableProcessors() / 2)))
            .range(1, 4)
            .sliderRange(1, 4)
            .visible(this.useMultiThreading::get)
            .build()
      );
   private final Setting<Integer> scanInterval = this.sgPerformance
      .add(
         new IntSetting.Builder()
            .name("scan-delay")
            .description("Milliseconds between scans")
            .defaultValue(Integer.valueOf(100))
            .range(50, 2000)
            .sliderRange(50, 2000)
            .build()
      );
   private final Setting<Integer> maxConcurrentScans = this.sgPerformance
      .add(
         new IntSetting.Builder()
            .name("max-concurrent-scans")
            .description("Max chunks scanned simultaneously")
            .defaultValue(Integer.valueOf(3))
            .range(1, 8)
            .sliderRange(1, 8)
            .build()
      );
   private final Setting<Integer> entityScanInterval = this.sgPerformance
      .add(
         new IntSetting.Builder()
            .name("entity-scan-ticks")
            .description("Ticks between entity sweeps for the mob, item and polar bear detectors")
            .defaultValue(Integer.valueOf(20))
            .range(5, 200)
            .sliderRange(5, 200)
            .visible(this.baseDetectors::get)
            .build()
      );
   private final Setting<Integer> cleanupInterval = this.sgPerformance
      .add(
         new IntSetting.Builder()
            .name("cleanup-interval")
            .description("Seconds between distant chunk cleanup")
            .defaultValue(Integer.valueOf(30))
            .range(15, 300)
            .sliderRange(15, 300)
            .build()
      );
   private final Setting<ChunkFinder.Mode> notificationMode = this.sgNotifications
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("notification-mode"))
                  .description("How to notify when suspicious chunks are detected"))
               .defaultValue(ChunkFinder.Mode.Both))
            .build()
      );
   private final Setting<Boolean> playSound = this.sgNotifications
      .add(
         new BoolSetting.Builder()
            .name("sound-alerts")
            .description("Play sound when suspicious chunks or blocks are found")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> chatAlerts = this.sgNotifications
      .add(
         new BoolSetting.Builder()
            .name("chat-alerts")
            .description("Send chat notifications for suspicious chunks or blocks")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> trialChamberAlerts = this.sgNotifications
      .add(
         new BoolSetting.Builder()
            .name("trial-chamber-alerts")
            .description("Send chat notifications for trial chambers")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> maxAlerts = this.sgNotifications
      .add(
         new IntSetting.Builder()
            .name("max-alerts")
            .description("Max alerts per minute")
            .defaultValue(Integer.valueOf(5))
            .range(1, 20)
            .sliderRange(1, 20)
            .build()
      );
   private final Set<ChunkPos> flaggedChunks = ConcurrentHashMap.newKeySet();
   private final Set<ChunkPos> baseFlaggedChunks = ConcurrentHashMap.newKeySet();
   private final Set<ChunkPos> amethystChunks = ConcurrentHashMap.newKeySet();
   private final Set<ChunkPos> structureChunks = ConcurrentHashMap.newKeySet();
   private final Set<ChunkPos> scannedChunks = ConcurrentHashMap.newKeySet();
   private final Set<ChunkPos> pendingChunks = ConcurrentHashMap.newKeySet();
   private final Map<ChunkPos, ChunkFinder.ChunkAnalysis> chunkData = new ConcurrentHashMap<>();
   private final Map<ChunkPos, ChunkFinder.EntitySignals> entitySignals = new ConcurrentHashMap<>();
   private final Map<ChunkPos, Long> notificationTimes = new ConcurrentHashMap<>();
   private final Map<BlockPos, ChunkFinder.BlockKind> suspiciousBlocks = new ConcurrentHashMap<>();
   private final Queue<Long> recentAlerts = new ConcurrentLinkedQueue<>();
   private final AtomicLong activeScanCount = new AtomicLong(0L);
   private ExecutorService scannerPool;
   private volatile boolean shouldScan = false;
   private long lastCleanup = 0L;
   private int entityTicks = 0;

   public ChunkFinder() {
      super(GlazedAddon.esp, "chunk-finder", "ChunkFinderV5");
   }

   @Override
   public void onActivate() {
      if (this.mc.level != null) {
         this.clearAll();
         this.shouldScan = true;
         this.lastCleanup = System.currentTimeMillis();
         if (this.useMultiThreading.get()) {
            this.scannerPool = Executors.newFixedThreadPool(this.threadCount.get(), r -> {
               Thread t = new Thread(r, "ChunkFinder-Worker");
               t.setDaemon(true);
               t.setPriority(4);
               return t;
            });
         }

         this.startInitialScan();
      }
   }

   @Override
   public void onDeactivate() {
      this.shouldScan = false;
      if (this.scannerPool != null) {
         this.scannerPool.shutdownNow();
         this.scannerPool = null;
      }

      this.clearAll();
   }

   private void clearAll() {
      this.flaggedChunks.clear();
      this.baseFlaggedChunks.clear();
      this.amethystChunks.clear();
      this.structureChunks.clear();
      this.scannedChunks.clear();
      this.pendingChunks.clear();
      this.chunkData.clear();
      this.entitySignals.clear();
      this.notificationTimes.clear();
      this.suspiciousBlocks.clear();
      this.recentAlerts.clear();
      this.activeScanCount.set(0L);
      this.entityTicks = 0;
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.level != null && this.mc.player != null) {
         long now = System.currentTimeMillis();

         while (!this.recentAlerts.isEmpty() && now - this.recentAlerts.peek() > 60000L) {
            this.recentAlerts.poll();
         }

         if (this.baseDetectors.get() && ++this.entityTicks >= this.entityScanInterval.get()) {
            this.entityTicks = 0;
            this.refreshEntitySignals();
         }

         this.drainPending();
         if (now - this.lastCleanup > (long)this.cleanupInterval.get().intValue() * 1000L) {
            this.performCleanup();
            this.lastCleanup = now;
         }
      }
   }

   private void refreshEntitySignals() {
      Map<ChunkPos, ChunkFinder.EntitySignals> tally = new HashMap<>();

      for (Entity entity : this.mc.level.entitiesForRendering()) {
         ChunkPos pos = new ChunkPos(entity.blockPosition().getX() >> 4, entity.blockPosition().getZ() >> 4);
         ChunkFinder.EntitySignals signals = tally.computeIfAbsent(pos, key -> new ChunkFinder.EntitySignals());
         if (entity instanceof ItemEntity && entity.getY() < 0.0) {
            signals.droppedItems++;
         }

         if (entity instanceof PolarBear) {
            signals.polarBears += 3;
         }

         if (!(entity instanceof Player)) {
            signals.mobs++;
         }
      }

      this.entitySignals.keySet().retainAll(tally.keySet());
      this.entitySignals.putAll(tally);
   }

   private void drainPending() {
      if (!this.pendingChunks.isEmpty() && this.mc.level != null) {
         for (ChunkPos pos : List.copyOf(this.pendingChunks)) {
            if (this.activeScanCount.get() >= (long)this.maxConcurrentScans.get().intValue()) {
               return;
            }

            this.pendingChunks.remove(pos);
            ChunkAccess chunk = this.mc.level.getChunkSource().getChunk(pos.x(), pos.z(), false);
            if (chunk instanceof LevelChunk levelChunk) {
               this.submit(levelChunk, false);
            }
         }
      }
   }

   @EventHandler
   private void onChunkLoad(ChunkDataEvent event) {
      if (this.shouldScan) {
         ChunkPos pos = event.chunk().getPos();
         if (!this.scannedChunks.contains(pos)) {
            LevelChunk var4 = event.chunk();
            if (var4 instanceof LevelChunk) {
               this.submit(var4, true);
            }
         }
      }
   }

   @EventHandler
   private void onBlockUpdate(BlockUpdateEvent event) {
      if (this.shouldScan && this.mc.level != null) {
         BlockPos blockPos = event.pos;
         if (blockPos.getY() >= -64 && blockPos.getY() <= 128) {
            BlockState newState = event.newState;
            if (this.isRelevantBlock(newState) || newState.isAir()) {
               ChunkPos chunkPos = new ChunkPos(blockPos.getX() >> 4, blockPos.getZ() >> 4);
               this.scannedChunks.remove(chunkPos);
               this.pendingChunks.add(chunkPos);
            }
         }
      }
   }

   private boolean isRelevantBlock(BlockState state) {
      Block block = state.getBlock();
      return block == Blocks.DEEPSLATE
         || block == Blocks.COBBLED_DEEPSLATE
         || block == Blocks.POLISHED_DEEPSLATE
         || block == Blocks.DEEPSLATE_BRICKS
         || block == Blocks.DEEPSLATE_TILES
         || block == Blocks.CHISELED_DEEPSLATE
         || block == Blocks.END_STONE
         || block == Blocks.COPPER_BLOCK.waxed().unaffected()
         || block == Blocks.COPPER_BLOCK.waxed().oxidized()
         || block == Blocks.TUFF_BRICKS
         || block == Blocks.REPEATER
         || block == Blocks.AMETHYST_BLOCK
         || block == Blocks.BUDDING_AMETHYST;
   }

   private void startInitialScan() {
      Runnable task = () -> {
         try {
            for (ChunkAccess chunk : Utils.chunks()) {
               if (!this.shouldScan) {
                  break;
               }

               if (chunk instanceof LevelChunk levelChunk) {
                  this.submit(levelChunk, true);
                  Thread.sleep((long)this.scanInterval.get().intValue());
               }
            }
         } catch (InterruptedException var4) {
            Thread.currentThread().interrupt();
         }
      };
      if (this.useMultiThreading.get() && this.scannerPool != null) {
         this.scannerPool.submit(task);
      } else {
         new Thread(task, "ChunkFinder-Initial").start();
      }
   }

   private void submit(LevelChunk chunk, boolean queueIfBusy) {
      if (this.shouldScan) {
         if (this.activeScanCount.get() >= (long)this.maxConcurrentScans.get().intValue()) {
            if (queueIfBusy) {
               this.pendingChunks.add(chunk.getPos());
            }
         } else {
            Runnable task = () -> this.analyzeChunk(chunk);
            if (this.useMultiThreading.get() && this.scannerPool != null) {
               this.scannerPool.submit(task);
            } else {
               Thread worker = new Thread(task, "ChunkFinder-Scan");
               worker.setDaemon(true);
               worker.start();
            }
         }
      }
   }

   private void analyzeChunk(LevelChunk chunk) {
      if (this.shouldScan && chunk != null) {
         ChunkPos pos = chunk.getPos();
         if (this.scannedChunks.add(pos)) {
            this.activeScanCount.incrementAndGet();

            try {
               ChunkFinder.ChunkAnalysis analysis = new ChunkFinder.ChunkAnalysis();
               this.scanBlockSignals(chunk, analysis);
               if (this.baseDetectors.get()) {
                  this.scanBaseSignals(chunk, analysis);
               }

               if (this.detectAmethyst.get()) {
                  analysis.geode = this.scanGeode(chunk);
               }

               if (this.magicAmethyst.get()) {
                  analysis.magicSpots = this.scanMagicAmethyst(chunk);
               }

               if (this.detectStructure.get()) {
                  this.scanStructure(chunk, analysis);
               }

               this.chunkData.put(pos, analysis);
               this.evaluate(pos, analysis);
            } finally {
               this.activeScanCount.decrementAndGet();
            }
         }
      }
   }

   private void scanBlockSignals(LevelChunk chunk, ChunkFinder.ChunkAnalysis analysis) {
      LevelChunkSection[] sections = chunk.getSections();
      int originX = chunk.getPos().getMinBlockX();
      int originZ = chunk.getPos().getMinBlockZ();
      int bottom = chunk.getMinY();
      boolean inEnd = this.mc.level != null && this.mc.level.dimension() == Level.END;

      for (int index = 0; index < sections.length; index++) {
         if (!this.shouldScan) {
            return;
         }

         LevelChunkSection section = sections[index];
         if (section != null && !section.hasOnlyAir()) {
            int sectionBottom = bottom + index * 16;
            if (sectionBottom <= 128 && sectionBottom + 15 >= 0) {
               for (int y = 0; y < 16; y++) {
                  int worldY = sectionBottom + y;
                  if (worldY >= 0 && worldY <= 128) {
                     for (int x = 0; x < 16; x++) {
                        for (int z = 0; z < 16; z++) {
                           BlockState state = section.getBlockState(x, y, z);
                           if (!state.isAir()) {
                              this.classifyBlock(new BlockPos(originX + x, worldY, originZ + z), state, analysis, inEnd);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void classifyBlock(BlockPos blockPos, BlockState state, ChunkFinder.ChunkAnalysis analysis, boolean inEnd) {
      if (this.ignoreTrialChambers.get() && isTrialChamberBlock(state)) {
         analysis.trialChamber++;
      }

      boolean exposed = this.ignoreExposed.get() && this.isExposed(blockPos);
      if (!exposed) {
         ChunkFinder.BlockKind kind = null;
         if (this.detectDeepslate.get() && isPlainDeepslate(state) && !this.isInLongDeepslateRun(blockPos, blockPos.getY())) {
            analysis.deepslate++;
            kind = ChunkFinder.BlockKind.DEEPSLATE;
         }

         if (this.detectRotatedDeepslate.get() && isRotatedDeepslate(state)) {
            analysis.rotatedDeepslate++;
            kind = ChunkFinder.BlockKind.ROTATED_DEEPSLATE;
         }

         if (this.detectCobbledDeepslate.get() && state.is(Blocks.COBBLED_DEEPSLATE)) {
            analysis.cobbledDeepslate++;
            kind = ChunkFinder.BlockKind.COBBLED_DEEPSLATE;
         }

         if (this.detectEndStone.get() && state.is(Blocks.END_STONE) && !inEnd) {
            analysis.endStone++;
            kind = ChunkFinder.BlockKind.END_STONE;
         }

         if (kind != null && this.highlightBlocks.get()) {
            this.suspiciousBlocks.put(blockPos, kind);
         }
      }
   }

   private boolean isExposed(BlockPos pos) {
      if (this.mc.level == null) {
         return false;
      } else {
         for (Direction dir : Direction.values()) {
            BlockPos offset = pos.relative(dir);
            if (offset.getY() >= this.mc.level.getMinY() && offset.getY() < this.mc.level.getHeight()) {
               BlockState neighbour = this.mc.level.getBlockState(offset);
               if (neighbour.isAir()) {
                  return true;
               }

               FluidState fluid = neighbour.getFluidState();
               if (fluid != null && !fluid.isEmpty()) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   private boolean isInLongDeepslateRun(BlockPos pos, int worldY) {
      if (this.mc.level == null) {
         return false;
      } else {
         int limit = worldY > -8 ? 50 : 20;
         if (this.runLength(pos, Direction.EAST, Direction.WEST, limit) >= limit) {
            return true;
         } else {
            return this.runLength(pos, Direction.SOUTH, Direction.NORTH, limit) >= limit
               ? true
               : worldY > 0 && this.runLength(pos, Direction.UP, Direction.DOWN, limit) >= limit;
         }
      }
   }

   private int runLength(BlockPos pos, Direction forward, Direction back, int limit) {
      int total = 1;

      for (Direction dir : new Direction[]{forward, back}) {
         for (int i = 1; i < limit; i++) {
            BlockPos next = pos.relative(dir, i);
            if (next.getY() < this.mc.level.getMinY() || next.getY() >= this.mc.level.getHeight() || !isPlainDeepslate(this.mc.level.getBlockState(next))) {
               break;
            }

            total++;
         }
      }

      return total;
   }

   private void scanBaseSignals(LevelChunk chunk, ChunkFinder.ChunkAnalysis analysis) {
      ChunkPos pos = chunk.getPos();
      int originX = pos.getMinBlockX();
      int originZ = pos.getMinBlockZ();
      int bottom = chunk.getMinY();
      int top = Math.min(chunk.getMinY() + chunk.getHeight() - 1, 60);
      MutableBlockPos cursor = new MutableBlockPos();

      for (int x = 0; x < 16; x++) {
         for (int z = 0; z < 16; z++) {
            if (!this.shouldScan) {
               return;
            }

            int worldX = originX + x;
            int worldZ = originZ + z;
            int airRun = 0;
            int deepAirRun = 0;
            int oreColumn = 0;

            for (int y = bottom; y <= top; y++) {
               cursor.set(worldX, y, worldZ);
               BlockState state = chunk.getBlockState(cursor);
               Block block = state.getBlock();
               if (block != Blocks.AIR && block != Blocks.CAVE_AIR) {
                  if (airRun >= 12 && y < 20) {
                     analysis.airPocket += airRun / 4;
                  }

                  airRun = 0;
                  if (y < 0) {
                     deepAirRun = 0;
                  }
               } else {
                  airRun++;
                  if (y < 0) {
                     deepAirRun++;
                  }
               }

               if (y < 0) {
                  if (block == Blocks.COBBLESTONE || block == Blocks.COBBLED_DEEPSLATE || block == Blocks.MOSSY_COBBLESTONE) {
                     cursor.set(worldX + 1, y, worldZ);
                     if (worldX + 1 < originX + 16 && chunk.getBlockState(cursor).getBlock() == block) {
                        analysis.cobbleLines++;
                     }

                     cursor.set(worldX, y, worldZ);
                  }

                  if (block == Blocks.POLISHED_DEEPSLATE
                     || block == Blocks.DEEPSLATE_BRICKS
                     || block == Blocks.DEEPSLATE_TILES
                     || block == Blocks.CHISELED_DEEPSLATE) {
                     analysis.deepslateBand++;
                  }

                  if (isStair(block)) {
                     analysis.stairs++;
                  }
               }

               if (y < 20) {
                  if (block == Blocks.OBSIDIAN) {
                     analysis.obsidian++;
                  }

                  if (isPiston(block)) {
                     analysis.pistons++;
                  }
               }

               if (y < 0 && (block == Blocks.CHEST || block == Blocks.TRAPPED_CHEST)) {
                  analysis.deepChests++;
               }

               if (isOre(block)) {
                  oreColumn++;
                  if (block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE || block == Blocks.ANCIENT_DEBRIS) {
                     analysis.valuableOre++;
                  }

                  if (this.isHiddenOre(chunk, worldX, y, worldZ)) {
                     analysis.hiddenOre += 2;
                  }
               } else {
                  oreColumn = 0;
               }

               if (oreColumn == 4) {
                  analysis.vertVeins++;
               }
            }

            if (deepAirRun >= 10) {
               analysis.needles++;
            }
         }
      }

      for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
         if (blockEntity instanceof ChestBlockEntity || blockEntity instanceof HopperBlockEntity) {
            analysis.storage++;
         }
      }

      ChunkFinder.EntitySignals signals = this.entitySignals.get(pos);
      if (signals != null) {
         analysis.droppedItems = signals.droppedItems;
         analysis.polarBears = signals.polarBears;
         if (signals.mobs > 20) {
            analysis.mobCluster = signals.mobs / 5;
         }
      }
   }

   private int scanMagicAmethyst(LevelChunk chunk) {
      Level level = this.mc.level;
      if (level == null) {
         return 0;
      } else {
         ChunkPos pos = chunk.getPos();
         int originX = pos.getMinBlockX();
         int originZ = pos.getMinBlockZ();
         int bottom = Math.max(-64, chunk.getMinY());
         int top = Math.min(48, chunk.getMinY() + chunk.getHeight() - 1);
         long sumX = 0L;
         long sumY = 0L;
         long sumZ = 0L;
         int count = 0;
         MutableBlockPos cursor = new MutableBlockPos();

         for (int y = bottom; y <= top; y++) {
            for (int x = 0; x < 16; x++) {
               for (int z = 0; z < 16; z++) {
                  cursor.set(originX + x, y, originZ + z);
                  BlockState state = chunk.getBlockState(cursor);
                  if (state.is(Blocks.AMETHYST_BLOCK) || state.is(Blocks.BUDDING_AMETHYST)) {
                     sumX += (long)cursor.getX();
                     sumY += (long)cursor.getY();
                     sumZ += (long)cursor.getZ();
                     count++;
                  }
               }
            }
         }

         if (count == 0) {
            return 0;
         } else {
            int centreX = (int)(sumX / (long)count);
            int centreY = (int)(sumY / (long)count);
            int centreZ = (int)(sumZ / (long)count);
            int radius = this.magicScanRadius.get();
            int spots = 0;
            MutableBlockPos neighbour = new MutableBlockPos();

            for (int dx = -radius; dx <= radius; dx++) {
               for (int dy = -radius; dy <= radius; dy++) {
                  for (int dz = -radius; dz <= radius; dz++) {
                     if (!this.shouldScan) {
                        return spots;
                     }

                     cursor.set(centreX + dx, centreY + dy, centreZ + dz);
                     BlockState state = level.getBlockState(cursor);
                     if ((state.is(Blocks.AIR) || state.is(Blocks.AMETHYST_CLUSTER)) && level.getBrightness(LightLayer.BLOCK, cursor) == 0) {
                        BlockPos darkAir = null;
                        boolean lit = false;

                        for (Direction direction : Direction.values()) {
                           neighbour.set(cursor.getX() + direction.getStepX(), cursor.getY() + direction.getStepY(), cursor.getZ() + direction.getStepZ());
                           int light = level.getBrightness(LightLayer.BLOCK, neighbour);
                           if (light > 4) {
                              lit = true;
                              break;
                           }

                           if (darkAir == null && light == 0 && level.getBlockState(neighbour).is(Blocks.AIR)) {
                              darkAir = neighbour.immutable();
                           }
                        }

                        if (!lit && darkAir != null) {
                           for (Direction direction : Direction.values()) {
                              neighbour.set(darkAir.getX() + direction.getStepX(), darkAir.getY() + direction.getStepY(), darkAir.getZ() + direction.getStepZ());
                              if (level.getBrightness(LightLayer.BLOCK, neighbour) > 4) {
                                 lit = true;
                                 break;
                              }
                           }

                           if (!lit) {
                              spots++;
                           }
                        }
                     }
                  }
               }
            }

            return spots;
         }
      }
   }

   private ChunkFinder.GeodeResult scanGeode(LevelChunk chunk) {
      LevelChunkSection[] sections = chunk.getSections();
      int bottom = chunk.getMinY();
      byte[] cells = new byte[28928];
      List<int[]> crystals = new ArrayList<>();
      int matrix = 0;
      long sumX = 0L;
      long sumY = 0L;
      long sumZ = 0L;

      for (int index = 0; index < sections.length; index++) {
         LevelChunkSection section = sections[index];
         if (section != null && !section.hasOnlyAir()) {
            int sectionBottom = bottom + index * 16;
            if (sectionBottom <= 48 && sectionBottom + 15 >= -64) {
               for (int y = 0; y < 16; y++) {
                  int worldY = sectionBottom + y;
                  if (worldY >= -64 && worldY <= 48) {
                     int cellY = worldY - -64;

                     for (int x = 0; x < 16; x++) {
                        for (int z = 0; z < 16; z++) {
                           BlockState state = section.getBlockState(x, y, z);
                           if (state.is(Blocks.BUDDING_AMETHYST)) {
                              return ChunkFinder.GeodeResult.intact();
                           }

                           byte cell;
                           if (isCrystal(state)) {
                              cell = 1;
                              crystals.add(new int[]{x, worldY, z});
                              sumX += (long)x;
                              sumY += (long)worldY;
                              sumZ += (long)z;
                           } else if (state.is(Blocks.CALCITE)) {
                              cell = 2;
                              matrix++;
                           } else if (state.is(Blocks.SMOOTH_BASALT)) {
                              cell = 3;
                              matrix++;
                           } else if (state.isAir()) {
                              cell = 4;
                           } else {
                              cell = 5;
                           }

                           cells[cellIndex(x, cellY, z)] = cell;
                        }
                     }
                  }
               }
            }
         }
      }

      int count = crystals.size();
      if (count == 0) {
         return ChunkFinder.GeodeResult.none();
      } else if (!this.amethystSmartCheck.get()) {
         return new ChunkFinder.GeodeResult(count >= this.minCrystals(), count);
      } else {
         int lowest = Integer.MAX_VALUE;
         int highest = Integer.MIN_VALUE;

         for (int[] crystal : crystals) {
            lowest = Math.min(lowest, crystal[1]);
            highest = Math.max(highest, crystal[1]);
         }

         double density = (double)count / (256.0 * (double)Math.max(1, highest - lowest + 1));
         double centreX = (double)sumX / (double)count;
         double centreY = (double)sumY / (double)count;
         double centreZ = (double)sumZ / (double)count;
         double spread = 0.0;

         for (int[] crystal : crystals) {
            double dx = (double)crystal[0] - centreX;
            double dy = (double)crystal[1] - centreY;
            double dz = (double)crystal[2] - centreZ;
            spread += Math.sqrt(dx * dx + dy * dy + dz * dz);
         }

         spread /= (double)count;
         int openFaces = 0;
         int buriedFaces = 0;

         for (int[] crystal : crystals) {
            int cx = crystal[0];
            int cy = crystal[1] - -64;
            int cz = crystal[2];

            for (int face = 0; face < 6; face++) {
               int nx = cx + NEIGHBOUR_X[face];
               int ny = cy + NEIGHBOUR_Y[face];
               int nz = cz + NEIGHBOUR_Z[face];
               if (nx >= 0 && nx <= 15 && nz >= 0 && nz <= 15 && ny >= 0 && ny < 113) {
                  byte cell = cells[cellIndex(nx, ny, nz)];
                  if (cell == 4) {
                     openFaces++;
                  } else if (cell >= 2) {
                     buriedFaces++;
                  }
               }
            }
         }

         int faces = openFaces + buriedFaces;
         double exposure = faces > 0 ? (double)openFaces / (double)faces : 0.0;
         boolean hit = count >= this.minCrystals()
            && density >= this.minDensity()
            && matrix >= this.minMatrix()
            && spread <= this.maxSpread()
            && exposure <= this.maxExposure();
         return new ChunkFinder.GeodeResult(hit, count);
      }
   }

   private static int cellIndex(int x, int y, int z) {
      return (y * 16 + x) * 16 + z;
   }

   private int minCrystals() {
      return (int)(40.0 - (double)(this.amethystSensitivity.get() - 1) * 3.5555555555555554);
   }

   private double minDensity() {
      return 0.015 - (double)(this.amethystSensitivity.get() - 1) * 0.0013333333;
   }

   private int minMatrix() {
      return (int)(15.0 - (double)(this.amethystSensitivity.get() - 1) * 1.3333333333333333);
   }

   private double maxExposure() {
      return 0.08 + (double)(this.amethystSensitivity.get() - 1) * 0.027;
   }

   private double maxSpread() {
      return 6.0 + (double)(this.amethystSensitivity.get() - 1) * 0.44444445;
   }

   private void scanStructure(LevelChunk chunk, ChunkFinder.ChunkAnalysis analysis) {
      for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
         BlockState state = chunk.getBlockState(blockEntity.getBlockPos());
         if (state.is(Blocks.BEEHIVE) || state.is(Blocks.BEE_NEST)) {
            analysis.hives++;
            if (blockEntity instanceof BeehiveBlockEntity hive) {
               analysis.bees = analysis.bees + Math.max(0, hive.getOccupantCount());
            }
         } else if (isWorkstation(state.getBlock())) {
            analysis.workstations++;
         }
      }

      LevelChunkSection[] sections = chunk.getSections();
      int bottom = chunk.getMinY();

      for (int index = 0; index < sections.length; index++) {
         if (!this.shouldScan) {
            return;
         }

         LevelChunkSection section = sections[index];
         if (section != null && !section.hasOnlyAir() && section.maybeHas(ChunkFinder::isStructureBlock)) {
            int sectionBottom = bottom + index * 16;

            for (int y = 0; y < 16; y++) {
               int worldY = sectionBottom + y;

               for (int x = 0; x < 16; x++) {
                  for (int z = 0; z < 16; z++) {
                     BlockState state = section.getBlockState(x, y, z);
                     if (state.is(Blocks.REPEATER)) {
                        analysis.repeaters++;
                        if (state.hasProperty(BlockStateProperties.POWERED) && state.getValue(BlockStateProperties.POWERED)) {
                           analysis.poweredRepeaters++;
                        }
                     } else if (state.is(Blocks.VINE)) {
                        analysis.vines++;
                     } else if (state.is(Blocks.COBBLED_DEEPSLATE)) {
                        if (worldY >= 0 && worldY <= 20) {
                           analysis.deepslateFloor++;
                        }
                     } else if (!state.is(Blocks.SEAGRASS) && !state.is(Blocks.TALL_SEAGRASS)) {
                        if (state.is(BlockTags.FLOWERS)) {
                           if (worldY <= 70) {
                              analysis.flowers++;
                           }
                        } else if (isWorkstation(state.getBlock())) {
                           analysis.workstations++;
                        }
                     } else if (worldY <= 70) {
                        analysis.seagrass++;
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean isStructureBlock(BlockState state) {
      return state.is(Blocks.REPEATER)
         || state.is(Blocks.VINE)
         || state.is(Blocks.COBBLED_DEEPSLATE)
         || state.is(Blocks.SEAGRASS)
         || state.is(Blocks.TALL_SEAGRASS)
         || state.is(BlockTags.FLOWERS)
         || isWorkstation(state.getBlock());
   }

   private int structureScore(ChunkFinder.ChunkAnalysis a) {
      int score = 0;
      if (this.structBeehive.get()) {
         score += Math.min(90, a.hives * 22 + a.bees * 10);
      }

      if (this.structDeepslateFloor.get()) {
         score += Math.min(65, a.deepslateFloor / 2);
      }

      if (this.structVines.get()) {
         score += Math.min(55, a.vines / 4);
      }

      if (this.structSeagrass.get()) {
         score += Math.min(70, a.seagrass);
      }

      if (this.structFlowers.get()) {
         score += Math.min(75, a.flowers * 12);
      }

      if (this.structRepeater.get()) {
         score += Math.min(90, a.repeaters * 16 + a.poweredRepeaters * 28);
      }

      if (this.structStorage.get()) {
         score += Math.min(100, a.workstations * 18);
      }

      return score;
   }

   private static int baseChance(int score) {
      return Math.max(20, Math.min(99, 25 + score / 2));
   }

   private boolean isHiddenOre(LevelChunk chunk, int x, int y, int z) {
      MutableBlockPos cursor = new MutableBlockPos();
      ChunkPos pos = chunk.getPos();
      int enclosed = 0;

      for (Direction direction : Direction.values()) {
         cursor.set(x + direction.getStepX(), y + direction.getStepY(), z + direction.getStepZ());
         if (cursor.getX() >= pos.getMinBlockX()
            && cursor.getX() <= pos.getMaxBlockX()
            && cursor.getZ() >= pos.getMinBlockZ()
            && cursor.getZ() <= pos.getMaxBlockZ()) {
            Block neighbour = chunk.getBlockState(cursor).getBlock();
            if (neighbour == Blocks.COBBLESTONE
               || neighbour == Blocks.COBBLED_DEEPSLATE
               || neighbour == Blocks.STONE
               || neighbour == Blocks.DEEPSLATE
               || neighbour == Blocks.OBSIDIAN
               || neighbour == Blocks.NETHERRACK) {
               enclosed++;
            }
         }
      }

      return enclosed >= 5;
   }

   private static boolean isCrystal(BlockState state) {
      return state.is(Blocks.AMETHYST_CLUSTER)
         || state.is(Blocks.LARGE_AMETHYST_BUD)
         || state.is(Blocks.MEDIUM_AMETHYST_BUD)
         || state.is(Blocks.SMALL_AMETHYST_BUD)
         || state.is(Blocks.AMETHYST_BLOCK);
   }

   private static boolean isWorkstation(Block block) {
      return block == Blocks.CHEST
         || block == Blocks.TRAPPED_CHEST
         || block == Blocks.BARREL
         || block == Blocks.ENDER_CHEST
         || block == Blocks.FURNACE
         || block == Blocks.BLAST_FURNACE
         || block == Blocks.SMOKER
         || block == Blocks.CRAFTING_TABLE
         || block == Blocks.ENCHANTING_TABLE
         || block == Blocks.ANVIL
         || block == Blocks.CHIPPED_ANVIL
         || block == Blocks.DAMAGED_ANVIL;
   }

   private static boolean isPiston(Block block) {
      return block == Blocks.PISTON || block == Blocks.STICKY_PISTON || block == Blocks.MOVING_PISTON || block == Blocks.PISTON_HEAD;
   }

   private static boolean isOre(Block block) {
      return block == Blocks.DIAMOND_ORE
         || block == Blocks.DEEPSLATE_DIAMOND_ORE
         || block == Blocks.IRON_ORE
         || block == Blocks.DEEPSLATE_IRON_ORE
         || block == Blocks.GOLD_ORE
         || block == Blocks.DEEPSLATE_GOLD_ORE
         || block == Blocks.EMERALD_ORE
         || block == Blocks.DEEPSLATE_EMERALD_ORE
         || block == Blocks.LAPIS_ORE
         || block == Blocks.DEEPSLATE_LAPIS_ORE
         || block == Blocks.REDSTONE_ORE
         || block == Blocks.DEEPSLATE_REDSTONE_ORE
         || block == Blocks.COAL_ORE
         || block == Blocks.DEEPSLATE_COAL_ORE
         || block == Blocks.COPPER_ORE
         || block == Blocks.DEEPSLATE_COPPER_ORE
         || block == Blocks.ANCIENT_DEBRIS;
   }

   private static boolean isStair(Block block) {
      return block == Blocks.STONE_STAIRS
         || block == Blocks.COBBLESTONE_STAIRS
         || block == Blocks.DEEPSLATE_BRICK_STAIRS
         || block == Blocks.POLISHED_DEEPSLATE_STAIRS
         || block == Blocks.OAK_STAIRS
         || block == Blocks.SPRUCE_STAIRS
         || block == Blocks.DARK_OAK_STAIRS
         || block == Blocks.COBBLED_DEEPSLATE_STAIRS;
   }

   private static boolean isPlainDeepslate(BlockState state) {
      return state.is(Blocks.DEEPSLATE) && state.hasProperty(BlockStateProperties.AXIS) ? state.getValue(BlockStateProperties.AXIS) == Axis.Y : false;
   }

   private static boolean isRotatedDeepslate(BlockState state) {
      return state.is(Blocks.DEEPSLATE) && state.hasProperty(BlockStateProperties.AXIS) ? state.getValue(BlockStateProperties.AXIS) != Axis.Y : false;
   }

   private static boolean isTrialChamberBlock(BlockState state) {
      return state.is(Blocks.COPPER_BLOCK.waxed().unaffected()) || state.is(Blocks.COPPER_BLOCK.waxed().oxidized()) || state.is(Blocks.TUFF_BRICKS);
   }

   private int scoreBaseSignals(ChunkFinder.ChunkAnalysis a, List<String> tags) {
      int score = 0;
      if (this.detCobble.get() && a.cobbleLines >= 3) {
         score += Math.min(a.cobbleLines, 6);
         tags.add("CobbleLine(" + a.cobbleLines + ")");
      }

      if (this.detDeepslateBand.get() && a.deepslateBand >= 4) {
         score += Math.min(a.deepslateBand / 2, 5);
         tags.add("Deepslate(" + a.deepslateBand + ")");
      }

      if (this.detObsidian.get() && a.obsidian >= 3) {
         score += Math.min(a.obsidian, 6);
         tags.add("Obsidian(" + a.obsidian + ")");
      }

      if (this.detVeinInt.get() && a.valuableOre >= 1 && a.storage >= 1) {
         score += 4;
         tags.add("VeinInt");
      }

      if (this.detVertVein.get() && a.vertVeins >= 2) {
         score += a.vertVeins;
         tags.add("VertVein(" + a.vertVeins + ")");
      }

      if (this.detNeedle.get() && a.needles >= 2) {
         score += a.needles * 2;
         tags.add("Needle(" + a.needles + ")");
      }

      if (this.detHiddenOre.get() && a.hiddenOre >= 2) {
         score += a.hiddenOre;
         tags.add("HiddenOre(" + a.hiddenOre + ")");
      }

      if (this.detPiston.get() && a.pistons >= 3) {
         score += Math.min(a.pistons, 8);
         tags.add("PistonArray(" + a.pistons + ")");
      }

      if (this.detMobCluster.get() && a.mobCluster >= 2) {
         score += a.mobCluster;
         tags.add("MobCluster(" + a.mobCluster * 5 + ")");
      }

      if (this.detDropped.get() && a.droppedItems >= 2) {
         score += a.droppedItems * 2;
         tags.add("Dropped(" + a.droppedItems + ")");
      }

      if (this.detAirPocket.get() && a.airPocket >= 5) {
         score += a.airPocket / 3;
         tags.add("AirPocket(" + a.airPocket + ")");
      }

      if (this.detStair.get() && a.stairs >= 5) {
         score += a.stairs / 3;
         tags.add("Stairs(" + a.stairs + ")");
      }

      if (this.detPolarBear.get() && a.polarBears > 0) {
         score += a.polarBears;
         tags.add("PolarBear");
      }

      if (this.detChestCluster.get() && a.deepChests >= 10) {
         score += Math.min(a.deepChests, 12);
         tags.add("ChestCluster(" + a.deepChests + ")");
      }

      if (a.storage >= 3) {
         score += a.storage;
         tags.add("Storage(" + a.storage + ")");
      }

      return score;
   }

   private void evaluate(ChunkPos pos, ChunkFinder.ChunkAnalysis analysis) {
      if (this.ignoreTrialChambers.get() && analysis.trialChamber >= this.trialChamberThreshold.get()) {
         if (this.trialChamberAlerts.get()) {
            this.notify(pos, String.format("Trial chamber - Copper/Tuff blocks: %d", analysis.trialChamber), true);
         }

         this.forget(pos);
      } else {
         StringBuilder reasons = new StringBuilder();
         if (this.detectDeepslate.get() && analysis.deepslate >= this.deepslateThreshold.get()) {
            reasons.append("Deepslate[").append(analysis.deepslate).append("] ");
         }

         if (this.detectCobbledDeepslate.get() && analysis.cobbledDeepslate >= this.cobbledDeepslateThreshold.get()) {
            reasons.append("CobbledDeepslate[").append(analysis.cobbledDeepslate).append("] ");
         }

         if (this.detectRotatedDeepslate.get() && analysis.rotatedDeepslate >= this.rotatedDeepslateThreshold.get()) {
            reasons.append("RotatedDeepslate[").append(analysis.rotatedDeepslate).append("] ");
         }

         if (this.detectEndStone.get() && analysis.endStone >= this.endStoneThreshold.get()) {
            reasons.append("EndStone[").append(analysis.endStone).append("] ");
         }

         if (!reasons.isEmpty()) {
            if (this.flaggedChunks.add(pos)) {
               this.notify(pos, reasons.toString().trim(), false);
            }
         } else {
            this.flaggedChunks.remove(pos);
            this.notificationTimes.remove(pos);
         }

         if (this.baseDetectors.get()) {
            List<String> tags = new ArrayList<>();
            int score = this.scoreBaseSignals(analysis, tags);
            if (score >= this.minScore.get()) {
               if (this.baseFlaggedChunks.add(pos)) {
                  this.notify(pos, "BOII we MAYY Be RICHHH S:" + score + " [" + String.join(", ", tags) + "]", false);
               }
            } else {
               this.baseFlaggedChunks.remove(pos);
            }
         } else {
            this.baseFlaggedChunks.remove(pos);
         }

         boolean strippedGeode = this.detectAmethyst.get() && analysis.geode.hit();
         boolean magicGeode = this.magicAmethyst.get() && analysis.magicSpots >= this.magicThreshold.get();
         if (!strippedGeode && !magicGeode) {
            this.amethystChunks.remove(pos);
         } else if (this.amethystChunks.add(pos)) {
            String tag = strippedGeode ? "StrippedGeode[" + analysis.geode.crystals() + "]" : "";
            if (magicGeode) {
               tag = (tag.isEmpty() ? "" : tag + " ") + "MagicAmethyst[" + analysis.magicSpots + "]";
            }

            this.notify(pos, tag, false);
         }

         if (this.detectStructure.get()) {
            int score = this.structureScore(analysis);
            int chance = baseChance(score);
            if (chance < this.baseChanceThreshold.get() || score <= 0) {
               this.structureChunks.remove(pos);
            } else if (this.structureChunks.add(pos)) {
               String tag = analysis.poweredRepeaters >= 3 ? "Repeater chunk" : "Base chance " + chance + "%";
               this.notify(pos, tag + " (score " + score + ")", false);
            }
         } else {
            this.structureChunks.remove(pos);
         }
      }
   }

   private void forget(ChunkPos pos) {
      this.flaggedChunks.remove(pos);
      this.baseFlaggedChunks.remove(pos);
      this.amethystChunks.remove(pos);
      this.structureChunks.remove(pos);
      this.notificationTimes.remove(pos);
   }

   private void notify(ChunkPos pos, String details, boolean trialChamber) {
      long now = System.currentTimeMillis();
      if (this.recentAlerts.size() < this.maxAlerts.get()) {
         Long last = this.notificationTimes.get(pos);
         if (trialChamber || last == null || now - last >= 45000L) {
            String message = String.format("ChunkFinder [%d, %d] - %s", pos.x(), pos.z(), details);
            boolean allowChat = trialChamber ? this.trialChamberAlerts.get() : this.chatAlerts.get();
            this.mc.execute(() -> {
               ChunkFinder.Mode mode = this.notificationMode.get();
               if ((mode == ChunkFinder.Mode.Chat || mode == ChunkFinder.Mode.Both) && allowChat && this.mc.player != null) {
                  this.mc.player.sendSystemMessage(Component.literal(message));
               }

               if (mode == ChunkFinder.Mode.Toast || mode == ChunkFinder.Mode.Both) {
                  this.mc.gui.toastManager().addToast(new MeteorToast.Builder("ChunkFinder").text(message).icon(Items.CHEST).build());
               }

               if (this.playSound.get()) {
                  this.mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.5F));
               }

               this.recentAlerts.offer(now);
               this.notificationTimes.put(pos, now);
            });
         }
      }
   }

   private void performCleanup() {
      if (this.mc.player != null) {
         int viewDist = this.mc.options.renderDistance().get();
         ChunkPos centre = this.mc.player.chunkPosition();
         this.flaggedChunks.removeIf(pos -> beyond(pos, centre, viewDist + 5));
         this.baseFlaggedChunks.removeIf(pos -> beyond(pos, centre, viewDist + 5));
         this.amethystChunks.removeIf(pos -> beyond(pos, centre, viewDist + 5));
         this.structureChunks.removeIf(pos -> beyond(pos, centre, viewDist + 5));
         this.pendingChunks.removeIf(pos -> beyond(pos, centre, viewDist + 5));
         this.scannedChunks.removeIf(pos -> beyond(pos, centre, viewDist + 3));
         this.chunkData.keySet().removeIf(pos -> beyond(pos, centre, viewDist + 5));
         this.entitySignals.keySet().removeIf(pos -> beyond(pos, centre, viewDist + 5));
         this.notificationTimes.keySet().removeIf(pos -> beyond(pos, centre, viewDist + 5));
         this.suspiciousBlocks.keySet().removeIf(pos -> this.mc.player.position().distanceTo(Vec3.atCenterOf(pos)) > (double)(viewDist * 16 + 80));
      }
   }

   private static boolean beyond(ChunkPos pos, ChunkPos centre, int radius) {
      return Math.abs(pos.x() - centre.x()) > radius || Math.abs(pos.z() - centre.z()) > radius;
   }

   @EventHandler
   private void onRender3D(Render3DEvent event) {
      if (this.mc.player != null) {
         this.drawChunks(event, this.flaggedChunks, new Color(this.chunkColor.get()));
         this.drawChunks(event, this.baseFlaggedChunks, new Color(this.baseChunkColor.get()));
         this.drawChunks(event, this.amethystChunks, new Color(this.amethystChunkColor.get()));
         this.drawChunks(event, this.structureChunks, new Color(this.structureChunkColor.get()));
         if (this.highlightBlocks.get()) {
            this.drawBlocks(event);
         }
      }
   }

   private void drawChunks(Render3DEvent event, Set<ChunkPos> chunks, Color color) {
      if (!chunks.isEmpty()) {
         int limit = this.maxChunksToRender.get();
         int drawn = 0;
         double y = this.renderY.get();
         double h = this.thickness.get();

         for (ChunkPos pos : chunks) {
            if (drawn++ >= limit) {
               break;
            }

            AABB box = new AABB(
               (double)pos.getMinBlockX(), y, (double)pos.getMinBlockZ(), (double)(pos.getMaxBlockX() + 1), y + h, (double)(pos.getMaxBlockZ() + 1)
            );
            event.renderer.box(box, color, color, this.renderMode.get(), 0);
         }
      }
   }

   private void drawBlocks(Render3DEvent event) {
      int limit = this.maxBlocksToRender.get();
      int drawn = 0;
      double maxDistance = (double)this.mc.options.renderDistance().get().intValue() * 16.0;

      for (Entry<BlockPos, ChunkFinder.BlockKind> entry : this.suspiciousBlocks.entrySet()) {
         if (drawn >= limit) {
            break;
         }

         BlockPos pos = entry.getKey();
         if (!(this.mc.player.position().distanceTo(Vec3.atCenterOf(pos)) > maxDistance)) {
            Color color = this.colorFor(entry.getValue());
            event.renderer.box(new AABB(pos), color, color, this.blockRenderMode.get(), 0);
            drawn++;
         }
      }
   }

   private Color colorFor(ChunkFinder.BlockKind kind) {
      return switch (kind) {
         case DEEPSLATE -> new Color(this.deepslateBlockColor.get());
         case COBBLED_DEEPSLATE -> new Color(this.cobbledDeepslateBlockColor.get());
         case ROTATED_DEEPSLATE -> new Color(this.rotatedDeepslateBlockColor.get());
         case END_STONE -> new Color(this.endStoneBlockColor.get());
      };
   }

   @Override
   public String getInfoString() {
      int chunks = this.flaggedChunks.size() + this.baseFlaggedChunks.size() + this.amethystChunks.size() + this.structureChunks.size();
      return this.highlightBlocks.get() ? String.format("C:%d B:%d", chunks, this.suspiciousBlocks.size()) : String.valueOf(chunks);
   }

   private static enum BlockKind {
      DEEPSLATE,
      COBBLED_DEEPSLATE,
      ROTATED_DEEPSLATE,
      END_STONE;
   }

   private static final class ChunkAnalysis {
      int deepslate;
      int cobbledDeepslate;
      int rotatedDeepslate;
      int endStone;
      int trialChamber;
      int cobbleLines;
      int deepslateBand;
      int obsidian;
      int pistons;
      int stairs;
      int airPocket;
      int needles;
      int hiddenOre;
      int vertVeins;
      int valuableOre;
      int storage;
      int mobCluster;
      int droppedItems;
      int polarBears;
      int deepChests;
      int hives;
      int bees;
      int deepslateFloor;
      int vines;
      int seagrass;
      int flowers;
      int repeaters;
      int poweredRepeaters;
      int workstations;
      ChunkFinder.GeodeResult geode = ChunkFinder.GeodeResult.none();
      int magicSpots;
   }

   private static final class EntitySignals {
      int droppedItems;
      int polarBears;
      int mobs;
   }

   private static record GeodeResult(boolean hit, int crystals) {
      static ChunkFinder.GeodeResult none() {
         return new ChunkFinder.GeodeResult(false, 0);
      }

      static ChunkFinder.GeodeResult intact() {
         return new ChunkFinder.GeodeResult(false, 0);
      }
   }

   public static enum Mode {
      Chat,
      Toast,
      Both;
   }
}
