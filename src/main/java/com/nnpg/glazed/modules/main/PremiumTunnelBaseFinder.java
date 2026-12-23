package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.GlazedScheduler;
import com.nnpg.glazed.utils.GlazedWebhook;
import java.io.File;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PremiumTunnelBaseFinder extends Module {
   private static final Logger LOG = LoggerFactory.getLogger("Glazed");
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgPickaxe = this.settings.createGroup("Pickaxe");
   private final SettingGroup sgMining = this.settings.createGroup("Mining");
   private final SettingGroup sgAntiStuck = this.settings.createGroup("Anti-Stuck");
   private final SettingGroup sgSafety = this.settings.createGroup("Safety");
   private final SettingGroup sgLavaDetection = this.settings.createGroup("Enhanced Lava Detection");
   private final SettingGroup sgPearlThrough = this.settings.createGroup("Pearl-Through");
   private final SettingGroup sgYLevel = this.settings.createGroup("Y-Level Control");
   private final SettingGroup sgRender = this.settings.createGroup("Render");
   private final SettingGroup sgWebhook = this.settings.createGroup("Webhook");
   private final SettingGroup sgPlayerDetection = this.settings.createGroup("Player Detection");
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Boolean> infiniteTunnel = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("infinite-tunnel")
            .description("Tunnel infinitely until manually stopped.")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Integer> tunnelLength = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("tunnel-length")
            .description("How many blocks to tunnel before stopping.")
            .defaultValue(Integer.valueOf(100))
            .min(1)
            .max(10000)
            .visible(() -> !this.infiniteTunnel.get())
            .build()
      );
   private final Setting<PremiumTunnelBaseFinder.PickaxeType> pickaxeType = this.sgPickaxe
      .add(
         ((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name("pickaxe-type"))
                  .description("Type of pickaxe being used."))
               .defaultValue(PremiumTunnelBaseFinder.PickaxeType.NORMAL))
            .build()
      );
   private final Setting<Double> lookSmoothnessFactor = this.sgPickaxe
      .add(
         new DoubleSetting.Builder()
            .name("look-smoothness-factor")
            .description("Multiplier for look smoothness (higher = smoother/slower movement).")
            .defaultValue(1.5)
            .min(0.1)
            .max(5.0)
            .sliderMin(0.1)
            .sliderMax(3.0)
            .build()
      );
   private final Setting<Boolean> adaptiveSmoothing = this.sgPickaxe
      .add(
         new BoolSetting.Builder()
            .name("adaptive-smoothing")
            .description("Automatically adjust smoothness based on pickaxe type.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> naturalMiningLook = this.sgPickaxe
      .add(
         new BoolSetting.Builder()
            .name("natural-mining-look")
            .description("Use more natural looking patterns when mining (anti-baritone detection).")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Double> lookRandomization = this.sgPickaxe
      .add(
         new DoubleSetting.Builder()
            .name("look-randomization")
            .description("Amount of randomization in look direction (makes it more human-like).")
            .defaultValue(2.0)
            .min(0.0)
            .max(10.0)
            .visible(() -> this.naturalMiningLook.get())
            .build()
      );
   private final Setting<Integer> lavaDetectionRange = this.sgLavaDetection
      .add(
         new IntSetting.Builder()
            .name("lava-detection-range")
            .description("How far ahead to scan for lava (blocks).")
            .defaultValue(Integer.valueOf(8))
            .min(3)
            .max(20)
            .build()
      );
   private final Setting<Integer> lavaDetectionWidth = this.sgLavaDetection
      .add(
         new IntSetting.Builder()
            .name("lava-detection-width")
            .description("How many blocks to each side to scan for lava.")
            .defaultValue(Integer.valueOf(2))
            .min(1)
            .max(5)
            .build()
      );
   private final Setting<Integer> lavaDetectionHeight = this.sgLavaDetection
      .add(
         new IntSetting.Builder()
            .name("lava-detection-height")
            .description("How many blocks above and below to scan for lava.")
            .defaultValue(Integer.valueOf(3))
            .min(1)
            .max(8)
            .build()
      );
   private final Setting<Boolean> debugLavaDetection = this.sgLavaDetection
      .add(
         new BoolSetting.Builder()
            .name("debug-lava-detection")
            .description("Show detailed lava detection debug messages.")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<Boolean> enablePearlThrough = this.sgPearlThrough
      .add(
         new BoolSetting.Builder()
            .name("enable-pearl-through")
            .description("Enable pearl-through feature for empty areas (caves).")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Double> emptyAreaThreshold = this.sgPearlThrough
      .add(
         new DoubleSetting.Builder()
            .name("empty-area-threshold")
            .description("Percentage of air blocks required to activate pearl-through (0.0-1.0).")
            .defaultValue(0.7)
            .min(0.5)
            .max(0.95)
            .visible(() -> this.enablePearlThrough.get())
            .build()
      );
   private final Setting<Integer> pearlThroughCooldown = this.sgPearlThrough
      .add(
         new IntSetting.Builder()
            .name("pearl-through-cooldown")
            .description("Cooldown in ticks before resuming mining after pearl-through.")
            .defaultValue(Integer.valueOf(60))
            .min(20)
            .max(200)
            .visible(() -> this.enablePearlThrough.get())
            .build()
      );
   private final Setting<Integer> emptyAreaScanRadius = this.sgPearlThrough
      .add(
         new IntSetting.Builder()
            .name("empty-area-scan-radius")
            .description("Radius to scan around player for empty area detection.")
            .defaultValue(Integer.valueOf(3))
            .min(2)
            .max(6)
            .visible(() -> this.enablePearlThrough.get())
            .build()
      );
   private final Setting<Integer> backupStuckTimeout = this.sgAntiStuck
      .add(
         new IntSetting.Builder()
            .name("backup-stuck-timeout")
            .description("Ticks to wait before breaking blocks during backup.")
            .defaultValue(Integer.valueOf(40))
            .min(20)
            .max(100)
            .build()
      );
   private final Setting<Boolean> randomizeAvoidanceDirection = this.sgAntiStuck
      .add(
         new BoolSetting.Builder()
            .name("randomize-avoidance-direction")
            .description("Randomly choose left or right for avoidance maneuvers.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> breakBlockingStones = this.sgAntiStuck
      .add(
         new BoolSetting.Builder()
            .name("break-blocking-stones")
            .description("Automatically break blocks that block backup path.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> maintainYLevel = this.sgYLevel
      .add(
         new BoolSetting.Builder()
            .name("maintain-y-level")
            .description("Maintain the Y-level where mining started.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> autoPlaceBlocks = this.sgYLevel
      .add(
         new BoolSetting.Builder()
            .name("auto-place-blocks")
            .description("Automatically place blocks to maintain Y-level.")
            .defaultValue(Boolean.valueOf(true))
            .visible(() -> this.maintainYLevel.get())
            .build()
      );
   private final Setting<Integer> yLevelTolerance = this.sgYLevel
      .add(
         new IntSetting.Builder()
            .name("y-level-tolerance")
            .description("How many blocks above/below start Y-level is acceptable.")
            .defaultValue(Integer.valueOf(1))
            .min(0)
            .max(5)
            .visible(() -> this.maintainYLevel.get())
            .build()
      );
   private final Setting<Boolean> avoidLava = this.sgSafety
      .add(
         new BoolSetting.Builder()
            .name("avoid-lava")
            .description("Detect and avoid lava by backing up and going around.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> detectLavaVertical = this.sgSafety
      .add(
         new BoolSetting.Builder()
            .name("detect-lava-vertical")
            .description("Detect lava above and below player position.")
            .defaultValue(Boolean.valueOf(true))
            .visible(() -> this.avoidLava.get())
            .build()
      );
   private final Setting<Integer> verticalLavaRange = this.sgSafety
      .add(
         new IntSetting.Builder()
            .name("vertical-lava-range")
            .description("How many blocks above/below to check for lava.")
            .defaultValue(Integer.valueOf(3))
            .min(1)
            .max(10)
            .visible(() -> this.avoidLava.get() && this.detectLavaVertical.get())
            .build()
      );
   private final Setting<Boolean> avoidGravel = this.sgSafety
      .add(
         new BoolSetting.Builder()
            .name("avoid-gravel")
            .description("Detect and avoid falling blocks (gravel/sand).")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> safetyBackupDistance = this.sgSafety
      .add(
         new IntSetting.Builder()
            .name("safety-backup-distance")
            .description("How many blocks to back up when lava/gravel detected.")
            .defaultValue(Integer.valueOf(4))
            .min(2)
            .max(10)
            .visible(() -> this.avoidLava.get() || this.avoidGravel.get())
            .build()
      );
   private final Setting<Integer> lavaAvoidanceDistance = this.sgSafety
      .add(
         new IntSetting.Builder()
            .name("lava-avoidance-distance")
            .description("How many blocks to mine sideways when avoiding lava.")
            .defaultValue(Integer.valueOf(6))
            .min(3)
            .max(15)
            .visible(() -> this.avoidLava.get())
            .build()
      );
   private final Setting<Boolean> avoidCaves = this.sgSafety
      .add(new BoolSetting.Builder().name("avoid-caves").description("Avoid large air pockets (caves).").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<Boolean> enableWebhook = this.sgWebhook
      .add(
         new BoolSetting.Builder()
            .name("enable-webhook")
            .description("Enable Discord webhook notifications with screenshots.")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<String> webhookUrl = this.sgWebhook
      .add(
         new StringSetting.Builder()
            .name("webhook-url")
            .description("Discord webhook URL for notifications.")
            .defaultValue("YOUR_WEBHOOK_URL_HERE")
            .visible(() -> this.enableWebhook.get())
            .onChanged(this::validateWebhookUrl)
            .build()
      );
   private final Setting<Boolean> screenshotOnStuck = this.sgWebhook
      .add(
         new BoolSetting.Builder()
            .name("screenshot-on-stuck")
            .description("Take screenshot when stuck and send to webhook.")
            .defaultValue(Boolean.valueOf(true))
            .visible(() -> this.enableWebhook.get())
            .build()
      );
   private final Setting<Boolean> screenshotOnDanger = this.sgWebhook
      .add(
         new BoolSetting.Builder()
            .name("screenshot-on-danger")
            .description("Take screenshot when lava/gravel detected.")
            .defaultValue(Boolean.valueOf(true))
            .visible(() -> this.enableWebhook.get())
            .build()
      );
   private final Setting<Boolean> screenshotOnComplete = this.sgWebhook
      .add(
         new BoolSetting.Builder()
            .name("screenshot-on-complete")
            .description("Take screenshot when tunneling completes.")
            .defaultValue(Boolean.valueOf(true))
            .visible(() -> this.enableWebhook.get())
            .build()
      );
   private final Setting<Boolean> testWebhook = this.sgWebhook
      .add(
         new BoolSetting.Builder()
            .name("test-webhook")
            .description("Test webhook with screenshot (automatically resets).")
            .defaultValue(Boolean.valueOf(false))
            .visible(() -> this.enableWebhook.get())
            .onChanged(this::onTestWebhookChanged)
            .build()
      );
   private final Setting<Boolean> debugMode = this.sgWebhook
      .add(
         new BoolSetting.Builder()
            .name("debug-mode")
            .description("Enable debug messages for webhook operations.")
            .defaultValue(Boolean.valueOf(false))
            .visible(() -> this.enableWebhook.get())
            .build()
      );
   private final Setting<Boolean> enablePlayerDetection = this.sgPlayerDetection
      .add(
         new BoolSetting.Builder()
            .name("enable-player-detection")
            .description("Enable detection of staff members and suspicious players.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> detectGreenNames = this.sgPlayerDetection
      .add(
         new BoolSetting.Builder()
            .name("detect-green-names")
            .description("Detect players with green names (usually mods).")
            .defaultValue(Boolean.valueOf(true))
            .visible(() -> this.enablePlayerDetection.get())
            .build()
      );
   private final Setting<Boolean> detectGoldNames = this.sgPlayerDetection
      .add(
         new BoolSetting.Builder()
            .name("detect-gold-names")
            .description("Detect players with gold/yellow names (usually admins).")
            .defaultValue(Boolean.valueOf(true))
            .visible(() -> this.enablePlayerDetection.get())
            .build()
      );
   private final Setting<Boolean> detectPurpleNames = this.sgPlayerDetection
      .add(
         new BoolSetting.Builder()
            .name("detect-purple-names")
            .description("Detect players with purple names (usually owners/high staff).")
            .defaultValue(Boolean.valueOf(true))
            .visible(() -> this.enablePlayerDetection.get())
            .build()
      );
   private final Setting<Boolean> ignorePlusRankers = this.sgPlayerDetection
      .add(
         new BoolSetting.Builder()
            .name("ignore-plus-rankers")
            .description("Ignore blue names with + symbols (plus rank holders).")
            .defaultValue(Boolean.valueOf(true))
            .visible(() -> this.enablePlayerDetection.get())
            .build()
      );
   private final Setting<Double> detectionRange = this.sgPlayerDetection
      .add(
         new DoubleSetting.Builder()
            .name("detection-range")
            .description("Range in blocks to detect suspicious players.")
            .defaultValue(50.0)
            .min(10.0)
            .max(200.0)
            .visible(() -> this.enablePlayerDetection.get())
            .build()
      );
   private final Setting<Integer> randomLookDuration = this.sgPlayerDetection
      .add(
         new IntSetting.Builder()
            .name("random-look-duration")
            .description("How long to look around randomly before staring (in ticks).")
            .defaultValue(Integer.valueOf(60))
            .min(20)
            .max(200)
            .visible(() -> this.enablePlayerDetection.get())
            .build()
      );
   private final Setting<Integer> directStareDuration = this.sgPlayerDetection
      .add(
         new IntSetting.Builder()
            .name("direct-stare-duration")
            .description("How long to stare directly at the detected player (in ticks).")
            .defaultValue(Integer.valueOf(100))
            .min(40)
            .max(300)
            .visible(() -> this.enablePlayerDetection.get())
            .build()
      );
   private final Setting<Boolean> pauseMiningOnDetection = this.sgPlayerDetection
      .add(
         new BoolSetting.Builder()
            .name("pause-mining-on-detection")
            .description("Pause mining when a suspicious player is detected.")
            .defaultValue(Boolean.valueOf(true))
            .visible(() -> this.enablePlayerDetection.get())
            .build()
      );
   private final Setting<Boolean> moveAwayOnDetection = this.sgPlayerDetection
      .add(
         new BoolSetting.Builder()
            .name("move-away-on-detection")
            .description("Automatically move away from detected players.")
            .defaultValue(Boolean.valueOf(true))
            .visible(() -> this.enablePlayerDetection.get())
            .build()
      );
   private final Setting<Integer> moveAwayDistance = this.sgPlayerDetection
      .add(
         new IntSetting.Builder()
            .name("move-away-distance")
            .description("How many blocks to move away from detected players.")
            .defaultValue(Integer.valueOf(20))
            .min(5)
            .max(50)
            .visible(() -> this.enablePlayerDetection.get() && this.moveAwayOnDetection.get())
            .build()
      );
   private final Setting<Boolean> screenshotOnPlayerDetection = this.sgPlayerDetection
      .add(
         new BoolSetting.Builder()
            .name("screenshot-on-player-detection")
            .description("Take screenshot when suspicious player detected.")
            .defaultValue(Boolean.valueOf(true))
            .visible(() -> this.enablePlayerDetection.get() && this.enableWebhook.get())
            .build()
      );
   private final Setting<Boolean> debugPlayerDetection = this.sgPlayerDetection
      .add(
         new BoolSetting.Builder()
            .name("debug-player-detection")
            .description("Show debug messages for player detection.")
            .defaultValue(Boolean.valueOf(false))
            .visible(() -> this.enablePlayerDetection.get())
            .build()
      );
   private final Setting<Integer> lookSmoothness = this.sgPlayerDetection
      .add(
         new IntSetting.Builder()
            .name("look-smoothness")
            .description("How smooth head movement is (1=fastest, 10=smoothest/most human-like).")
            .defaultValue(Integer.valueOf(7))
            .min(1)
            .max(10)
            .visible(() -> this.enablePlayerDetection.get())
            .build()
      );
   private final Setting<Boolean> holdLeftClick = this.sgMining
      .add(
         new BoolSetting.Builder()
            .name("hold-left-click")
            .description("Hold left mouse button to mine continuously.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Double> mineDelay = this.sgMining
      .add(new DoubleSetting.Builder().name("mine-delay").description("Delay between mining actions in ticks.").defaultValue(1.0).min(0.0).max(20.0).build());
   private final Setting<Boolean> autoRightClick = this.sgMining
      .add(
         new BoolSetting.Builder()
            .name("auto-right-click")
            .description("Automatically right-click to fix ghost blocks based on ping.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> rightClickInterval = this.sgMining
      .add(
         new IntSetting.Builder()
            .name("right-click-interval")
            .description("Ticks between right-clicks (lower = more frequent for higher ping).")
            .defaultValue(Integer.valueOf(40))
            .min(5)
            .max(200)
            .visible(() -> this.autoRightClick.get())
            .build()
      );
   private final Setting<Integer> stuckThreshold = this.sgAntiStuck
      .add(
         new IntSetting.Builder()
            .name("stuck-threshold")
            .description("Ticks without progress before considering stuck.")
            .defaultValue(Integer.valueOf(100))
            .min(20)
            .max(500)
            .build()
      );
   private final Setting<Boolean> antiStuckMovement = this.sgAntiStuck
      .add(
         new BoolSetting.Builder()
            .name("anti-stuck-movement")
            .description("Move left/right when stuck to avoid obstacles.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Integer> antiStuckDistance = this.sgAntiStuck
      .add(
         new IntSetting.Builder()
            .name("anti-stuck-distance")
            .description("How many blocks to move sideways when stuck.")
            .defaultValue(Integer.valueOf(3))
            .min(1)
            .max(10)
            .visible(() -> this.antiStuckMovement.get())
            .build()
      );
   private final Setting<Boolean> improvedBackupLogic = this.sgAntiStuck
      .add(
         new BoolSetting.Builder()
            .name("improved-backup-logic")
            .description("Use improved backup logic that checks for obstacles.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> renderTargetBlock = this.sgRender
      .add(
         new BoolSetting.Builder()
            .name("render-target-block")
            .description("Renders the blocks being targeted for mining.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<SettingColor> targetBlockColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("target-block-color")
            .description("Color of the target block render.")
            .defaultValue(new SettingColor(255, 0, 0, 100))
            .build()
      );
   private final Setting<Boolean> renderPath = this.sgRender
      .add(new BoolSetting.Builder().name("render-path").description("Show the planned tunnel path.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<SettingColor> pathColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("path-color")
            .description("Color of the path render.")
            .defaultValue(new SettingColor(0, 255, 0, 50))
            .visible(() -> this.renderPath.get())
            .build()
      );
   private final Setting<Boolean> renderYLevel = this.sgRender
      .add(
         new BoolSetting.Builder()
            .name("render-y-level")
            .description("Show the target Y-level line.")
            .defaultValue(Boolean.valueOf(true))
            .visible(() -> this.maintainYLevel.get())
            .build()
      );
   private final Setting<SettingColor> yLevelColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("y-level-color")
            .description("Color of the Y-level render.")
            .defaultValue(new SettingColor(255, 255, 0, 80))
            .visible(() -> this.maintainYLevel.get() && this.renderYLevel.get())
            .build()
      );
   private final Setting<Boolean> renderLavaDetection = this.sgRender
      .add(new BoolSetting.Builder().name("render-lava-detection").description("Show lava detection scan area.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<SettingColor> lavaDetectionColor = this.sgRender
      .add(
         new ColorSetting.Builder()
            .name("lava-detection-color")
            .description("Color of the lava detection area render.")
            .defaultValue(new SettingColor(255, 100, 0, 30))
            .visible(() -> this.renderLavaDetection.get())
            .build()
      );
   private BlockPos startPos;
   private int startYLevel;
   private Direction originalDirection;
   private Direction currentDirection;
   private int blocksMined;
   private boolean isStuck = false;
   private boolean isAvoiding = false;
   private boolean isBackingUp = false;
   private boolean shouldDisable = false;
   private boolean isLavaAvoidance = false;
   private int lavaAvoidancePhase = 0;
   private Direction lavaAvoidanceDirection = null;
   private BlockPos lavaAvoidanceStartPos = null;
   private int lavaAvoidanceSteps = 0;
   private BlockPos detectedLavaPos = null;
   private boolean rightSideChecked = false;
   private boolean leftSideChecked = false;
   private boolean rightSideSafe = false;
   private boolean leftSideSafe = false;
   private boolean tryingBackward = false;
   private boolean turning180 = false;
   private BlockPos backwardBlockToBreak = null;
   private int backwardBreakAttempts = 0;
   private boolean isPearlThroughActive = false;
   private int pearlThroughCooldownTicks = 0;
   private boolean emptyAreaDetected = false;
   private long lastMiddleClickTime = 0L;
   private boolean isBreakingBlockingStones = false;
   private int backupStuckTicks = 0;
   private BlockPos backupBlockingStone = null;
   private boolean hasRandomizedAvoidanceDirection = false;
   private boolean isAdjustingYLevel = false;
   private int yLevelAdjustmentSteps = 0;
   private boolean needsBlockPlacement = false;
   private BlockPos blockPlacementTarget = null;
   private long lastMineTime = 0L;
   private long lastRightClickTime = 0L;
   private long lastMovementTime = 0L;
   private long lastLookChangeTime = 0L;
   private int ticksStuck = 0;
   private BlockPos lastPlayerPos;
   private int lastBlocksMined = 0;
   private boolean alreadyReportedStuck = false;
   private int consecutiveBackupAttempts = 0;
   private int avoidanceSteps = 0;
   private int backupSteps = 0;
   private BlockPos dangerousBlockPos = null;
   private String dangerType = "";
   private BlockPos backupStartPos = null;
   private List<BlockPos> blocksToMine = new ArrayList<>();
   private BlockPos currentTarget = null;
   private BlockPos lastTargetBlock = null;
   private boolean playerDetected = false;
   private String detectedPlayerName = "";
   private Vec3 detectedPlayerPos = null;
   private int randomLookTicks = 0;
   private int directStareTicks = 0;
   private boolean isRandomLooking = false;
   private boolean isDirectStaring = false;
   private boolean isMovingAway = false;
   private int moveAwaySteps = 0;
   private Direction moveAwayDirection = null;
   private BlockPos playerDetectionStartPos = null;
   private float originalYaw = 0.0F;
   private float originalPitch = 0.0F;
   private float randomYaw = 0.0F;
   private float randomPitch = 0.0F;
   private long lastPlayerDetectionTime = 0L;
   private boolean wasAdaptiveSmoothingEnabled = true;
   private float currentYaw = 0.0F;
   private float currentPitch = 0.0F;
   private float targetYaw = 0.0F;
   private float targetPitch = 0.0F;
   private boolean isSmoothLooking = false;
   private boolean isMiningLook = false;
   private float lastLookYaw = 0.0F;
   private float lastLookPitch = 0.0F;
   private int naturalLookTimer = 0;
   private String webhookStatus = "Not configured";
   private boolean isValidWebhook = false;

   public PremiumTunnelBaseFinder() {
      super(
         GlazedAddon.CATEGORY,
         "premium-tunnel-base-finder",
         "Advanced tunnel mining with enhanced lava detection, pearl-through feature, and improved safety systems."
      );
   }

   @Override
   public void onActivate() {
      if (this.mc.player != null && this.mc.level != null) {
         this.startPos = this.mc.player.blockPosition();
         this.startYLevel = this.startPos.getY();
         this.originalDirection = this.mc.player.getDirection();
         this.currentDirection = this.originalDirection;
         this.blocksMined = 0;
         this.resetAllStates();
         this.wasAdaptiveSmoothingEnabled = this.adaptiveSmoothing.get();
         this.validateWebhookUrl(this.webhookUrl.get());
         this.releaseAllKeys();
         String pickaxeInfo = this.pickaxeType.get() == PremiumTunnelBaseFinder.PickaxeType.AMETHYST
            ? " (á´€á´\u008dá´‡á´›ÊœÊ\u008fÑ•á´› mode - 3x3 mining)"
            : " (Normal mode - 2x2 tunnel)";
         String yLevelInfo = this.maintainYLevel.get() ? " | Y-Level: " + this.startYLevel : "";
         String enhancedFeaturesInfo = " | Enhanced: "
            + (this.avoidLava.get() ? "Lava" : "")
            + (this.enablePearlThrough.get() ? "+Pearl" : "")
            + (this.enablePlayerDetection.get() ? "+Players" : "");
         if (this.notifications.get()) {
            this.info(
               "TunnelBaseFinder activated"
                  + pickaxeInfo
                  + yLevelInfo
                  + enhancedFeaturesInfo
                  + ". "
                  + (this.infiniteTunnel.get() ? "Infinite tunnel mode" : "Target: " + this.tunnelLength.get() + " blocks"),
               new Object[0]
            );
         }
      }
   }

   @Override
   public void onDeactivate() {
      this.releaseAllKeys();
      this.adaptiveSmoothing.set(this.wasAdaptiveSmoothingEnabled);
      if (this.enableWebhook.get() && this.screenshotOnComplete.get() && this.blocksMined > 0) {
         this.takeScreenshotAndSend(
            "ðŸ\u008f\u0081 Tunneling Complete",
            "Successfully mined "
               + this.blocksMined
               + " blocks"
               + (this.infiniteTunnel.get() ? "" : "/" + this.tunnelLength.get())
               + " using "
               + this.pickaxeType.get().toString()
               + (this.maintainYLevel.get() ? " at Y-level " + this.startYLevel : "")
         );
      }

      if (this.notifications.get()) {
         this.info("PremiumTunnelBaseFinder deactivated. Mined " + this.blocksMined + " blocks using " + this.pickaxeType.get().toString() + ".", new Object[0]);
      }
   }

   private void resetAllStates() {
      this.isStuck = false;
      this.isAvoiding = false;
      this.isBackingUp = false;
      this.shouldDisable = false;
      this.isLavaAvoidance = false;
      this.lavaAvoidancePhase = 0;
      this.lavaAvoidanceDirection = null;
      this.lavaAvoidanceStartPos = null;
      this.lavaAvoidanceSteps = 0;
      this.detectedLavaPos = null;
      this.rightSideChecked = false;
      this.leftSideChecked = false;
      this.rightSideSafe = false;
      this.leftSideSafe = false;
      this.tryingBackward = false;
      this.turning180 = false;
      this.backwardBlockToBreak = null;
      this.backwardBreakAttempts = 0;
      this.isPearlThroughActive = false;
      this.pearlThroughCooldownTicks = 0;
      this.emptyAreaDetected = false;
      this.lastMiddleClickTime = 0L;
      this.isBreakingBlockingStones = false;
      this.backupStuckTicks = 0;
      this.backupBlockingStone = null;
      this.hasRandomizedAvoidanceDirection = false;
      this.isAdjustingYLevel = false;
      this.yLevelAdjustmentSteps = 0;
      this.needsBlockPlacement = false;
      this.blockPlacementTarget = null;
      this.lastMineTime = 0L;
      this.lastRightClickTime = 0L;
      this.lastMovementTime = 0L;
      this.lastLookChangeTime = 0L;
      this.ticksStuck = 0;
      this.lastPlayerPos = this.mc.player.blockPosition();
      this.lastBlocksMined = 0;
      this.alreadyReportedStuck = false;
      this.consecutiveBackupAttempts = 0;
      this.avoidanceSteps = 0;
      this.backupSteps = 0;
      this.dangerousBlockPos = null;
      this.dangerType = "";
      this.backupStartPos = null;
      this.blocksToMine.clear();
      this.currentTarget = null;
      this.lastTargetBlock = null;
      this.playerDetected = false;
      this.detectedPlayerName = "";
      this.detectedPlayerPos = null;
      this.randomLookTicks = 0;
      this.directStareTicks = 0;
      this.isRandomLooking = false;
      this.isDirectStaring = false;
      this.isMovingAway = false;
      this.moveAwaySteps = 0;
      this.moveAwayDirection = null;
      this.playerDetectionStartPos = null;
      this.originalYaw = 0.0F;
      this.originalPitch = 0.0F;
      this.randomYaw = 0.0F;
      this.randomPitch = 0.0F;
      this.lastPlayerDetectionTime = 0L;
      this.currentYaw = this.mc.player != null ? this.mc.player.getYRot() : 0.0F;
      this.currentPitch = this.mc.player != null ? this.mc.player.getXRot() : 0.0F;
      this.targetYaw = this.currentYaw;
      this.targetPitch = this.currentPitch;
      this.isSmoothLooking = false;
      this.isMiningLook = false;
      this.lastLookYaw = this.currentYaw;
      this.lastLookPitch = this.currentPitch;
      this.naturalLookTimer = 0;
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.shouldDisable) {
         this.toggle();
      } else if (this.mc.player != null && this.mc.level != null) {
         if (!this.infiniteTunnel.get() && this.blocksMined >= this.tunnelLength.get()) {
            if (this.notifications.get()) {
               this.info("Tunnel length reached! Mined " + this.blocksMined + " blocks.", new Object[0]);
            }

            this.shouldDisable = true;
         } else if (this.isPearlThroughActive) {
            this.handlePearlThroughCooldown();
         } else {
            this.updateDirection();
            if (this.maintainYLevel.get()) {
               this.handleYLevelMaintenance();
            }

            if (this.enablePlayerDetection.get()) {
               this.checkForSuspiciousPlayers();
               this.handlePlayerDetection();
            }

            if (!this.playerDetected || !this.pauseMiningOnDetection.get() && !this.isMovingAway) {
               if (this.isAdjustingYLevel || this.needsBlockPlacement) {
                  this.handleYLevelAdjustment();
               } else if (this.isLavaAvoidance) {
                  this.handleLavaAvoidance();
               } else if (this.detectLavaEnhanced3D()) {
                  this.initiateLavaAvoidance();
               } else {
                  if (this.enablePearlThrough.get() && !this.isPearlThroughActive) {
                     this.checkForEmptyArea();
                  }

                  if (this.detectOtherDangers()) {
                     this.handleDangerAvoidance();
                  } else {
                     this.checkStuckCondition();
                     if (this.isBackingUp) {
                        this.handleBackupEnhanced();
                     } else if (this.isAvoiding) {
                        this.handleAvoidance();
                     } else if (this.isStuck && this.antiStuckMovement.get()) {
                        this.handleStuckMovement();
                     } else {
                        this.handleNormalMining();
                     }

                     this.handleAutoRightClick();
                     if (!this.isRandomLooking && !this.isDirectStaring && !this.isMovingAway) {
                        this.updateSmoothLookingEnhanced();
                     }

                     if (this.naturalMiningLook.get()) {
                        this.handleNaturalLookBehavior();
                     }

                     this.handleMiddleClickDetection();
                  }
               }
            }
         }
      }
   }

   private boolean detectLavaEnhanced3D() {
      if (!this.avoidLava.get()) {
         return false;
      } else {
         assert this.mc.player != null;

         BlockPos playerPos = this.mc.player.blockPosition();
         int scanRange = this.lavaDetectionRange.get();
         int scanWidth = this.lavaDetectionWidth.get();
         int scanHeight = this.lavaDetectionHeight.get();
         if (this.debugLavaDetection.get() && this.notifications.get()) {
            this.info("ðŸ”\u008d Scanning for lava: Range=" + scanRange + ", Width=" + scanWidth + ", Height=" + scanHeight, new Object[0]);
         }

         for (int distance = 1; distance <= scanRange; distance++) {
            for (int side = -scanWidth; side <= scanWidth; side++) {
               for (int vertical = -scanHeight; vertical <= scanHeight; vertical++) {
                  BlockPos scanPos = this.calculateScanPosition(playerPos, distance, side, vertical);
                  if (this.isLava(this.mc.level.getBlockState(scanPos))) {
                     this.detectedLavaPos = scanPos;
                     this.dangerousBlockPos = scanPos;
                     this.dangerType = "lava (3D scan at " + scanPos.toShortString() + ")";
                     if (this.debugLavaDetection.get() && this.notifications.get()) {
                        this.warning(
                           "\ud83d\udd25 LAVA DETECTED at "
                              + scanPos.toShortString()
                              + " (distance="
                              + distance
                              + ", side="
                              + side
                              + ", vertical="
                              + vertical
                              + ")",
                           new Object[0]
                        );
                     }

                     return true;
                  }
               }
            }
         }

         return this.detectLavaVertical.get() ? this.detectLavaVerticalLegacy() : false;
      }
   }

   private BlockPos calculateScanPosition(BlockPos playerPos, int distance, int side, int vertical) {
      BlockPos basePos = playerPos.relative(this.currentDirection, distance);

      return switch (this.currentDirection) {
         case NORTH, SOUTH -> basePos.offset(side, vertical, 0);
         case EAST, WEST -> basePos.offset(0, vertical, side);
         default -> basePos.offset(side, vertical, 0);
      };
   }

   private boolean detectLavaVerticalLegacy() {
      if (!this.detectLavaVertical.get()) {
         return false;
      } else {
         BlockPos playerPos = this.mc.player.blockPosition();
         int range = this.verticalLavaRange.get();

         for (int y = 1; y <= range; y++) {
            for (int x = -1; x <= 1; x++) {
               for (int z = -1; z <= 1; z++) {
                  BlockPos checkPos = playerPos.offset(x, y, z);
                  if (this.isLava(this.mc.level.getBlockState(checkPos))) {
                     this.detectedLavaPos = checkPos;
                     this.dangerousBlockPos = checkPos;
                     this.dangerType = "lava (above, legacy)";
                     return true;
                  }
               }
            }
         }

         for (int y = 1; y <= range; y++) {
            for (int x = -1; x <= 1; x++) {
               for (int zx = -1; zx <= 1; zx++) {
                  BlockPos checkPos = playerPos.offset(x, -y, zx);
                  if (this.isLava(this.mc.level.getBlockState(checkPos))) {
                     this.detectedLavaPos = checkPos;
                     this.dangerousBlockPos = checkPos;
                     this.dangerType = "lava (below, legacy)";
                     return true;
                  }
               }
            }
         }

         return false;
      }
   }

   private void checkForEmptyArea() {
      BlockPos playerPos = this.mc.player.blockPosition();
      int radius = this.emptyAreaScanRadius.get();
      int totalBlocks = 0;
      int airBlocks = 0;

      for (int x = -radius; x <= radius; x++) {
         for (int y = -radius; y <= radius; y++) {
            for (int z = -radius; z <= radius; z++) {
               BlockPos checkPos = playerPos.offset(x, y, z);
               totalBlocks++;
               if (this.mc.level.getBlockState(checkPos).isAir()) {
                  airBlocks++;
               }
            }
         }
      }

      double airPercentage = (double)airBlocks / (double)totalBlocks;
      boolean wasEmptyArea = this.emptyAreaDetected;
      this.emptyAreaDetected = airPercentage >= this.emptyAreaThreshold.get();
      if (this.emptyAreaDetected && !wasEmptyArea) {
         if (this.notifications.get()) {
            this.info(
               "\ud83d\udd73ï¸\u008f Empty area detected! Air percentage: "
                  + String.format("%.1f%%", airPercentage * 100.0)
                  + " (threshold: "
                  + String.format("%.1f%%", this.emptyAreaThreshold.get() * 100.0)
                  + ")",
               new Object[0]
            );
         }

         if (this.enableWebhook.get()) {
            this.takeScreenshotAndSend(
               "\ud83d\udd73ï¸\u008f Empty Area Detected - Pearl-Through Available",
               "**Air Percentage:** "
                  + String.format("%.1f%%", airPercentage * 100.0)
                  + "\n**Threshold:** "
                  + String.format("%.1f%%", this.emptyAreaThreshold.get() * 100.0)
                  + "\n**Position:** "
                  + playerPos.toShortString()
                  + "\n**Action:** Middle-click to activate pearl-through"
            );
         }
      } else if (!this.emptyAreaDetected && wasEmptyArea && this.notifications.get()) {
         this.info("✅ Left empty area. Air percentage: " + String.format("%.1f%%", airPercentage * 100.0), new Object[0]);
      }
   }

   private void handleMiddleClickDetection() {
      if (this.enablePearlThrough.get() && this.emptyAreaDetected && !this.isPearlThroughActive) {
         boolean middlePressed = this.mc.options.keyPickItem.isDown();
         long currentTime = System.currentTimeMillis();
         if (middlePressed && currentTime - this.lastMiddleClickTime > 500L) {
            this.lastMiddleClickTime = currentTime;
            this.activatePearlThrough();
         }
      }
   }

   private void activatePearlThrough() {
      this.isPearlThroughActive = true;
      this.pearlThroughCooldownTicks = this.pearlThroughCooldown.get();
      this.stopAllMovement();
      if (this.notifications.get()) {
         this.info("\ud83c\udf1f Pearl-through activated! Cooldown: " + this.pearlThroughCooldownTicks + " ticks", new Object[0]);
      }

      if (this.enableWebhook.get()) {
         this.takeScreenshotAndSend(
            "\ud83c\udf1f Pearl-Through Activated",
            "**Cooldown:** "
               + this.pearlThroughCooldownTicks
               + " ticks ("
               + (double)this.pearlThroughCooldownTicks / 20.0
               + " seconds)\n**Position:** "
               + this.mc.player.blockPosition().toShortString()
               + "\n**Action:** Pausing mining until cooldown expires"
         );
      }
   }

   private void handlePearlThroughCooldown() {
      this.pearlThroughCooldownTicks--;
      if (this.pearlThroughCooldownTicks % 20 == 0 && this.notifications.get()) {
         this.info("\ud83c\udf1f Pearl-through cooldown: " + this.pearlThroughCooldownTicks / 20 + " seconds remaining", new Object[0]);
      }

      if (this.pearlThroughCooldownTicks <= 0) {
         this.isPearlThroughActive = false;
         if (this.notifications.get()) {
            this.info("✅ Pearl-through cooldown complete. Resuming mining.", new Object[0]);
         }
      }
   }

   private void handleBackupEnhanced() {
      this.backupStuckTicks++;
      if (this.improvedBackupLogic.get()) {
         this.handleImprovedBackupWithStoneBreaking();
      } else {
         this.handleBasicBackup();
      }
   }

   private void handleImprovedBackupWithStoneBreaking() {
      BlockPos currentPos = this.mc.player.blockPosition();
      int actualBackupDistance = (int)Math.abs(this.getDistanceInDirection(this.backupStartPos, currentPos, this.currentDirection.getOpposite()));
      if (this.backupStuckTicks >= this.backupStuckTimeout.get()
         && actualBackupDistance < 1
         && !this.isBreakingBlockingStones
         && this.breakBlockingStones.get()) {
         this.initiateStoneBreaking();
      } else if (this.isBreakingBlockingStones) {
         this.handleStoneBreaking();
      } else {
         BlockPos behindPos = currentPos.relative(this.currentDirection.getOpposite());
         boolean obstacleBehind = !this.mc.level.getBlockState(behindPos).isAir() || !this.mc.level.getBlockState(behindPos.above()).isAir();
         if (obstacleBehind && actualBackupDistance < 2) {
            if (!this.mc.level.getBlockState(behindPos).isAir()) {
               this.smoothLookAtBlock(behindPos);
               this.performMiningAction();
               this.backupSteps++;
               return;
            }

            if (!this.mc.level.getBlockState(behindPos.above()).isAir()) {
               this.smoothLookAtBlock(behindPos.above());
               this.performMiningAction();
               this.backupSteps++;
               return;
            }
         }

         if (actualBackupDistance < this.safetyBackupDistance.get() && !obstacleBehind) {
            this.moveBackward();
            this.backupSteps++;
         } else {
            if (this.notifications.get()) {
               this.info("Enhanced backup complete (" + actualBackupDistance + " blocks). Starting avoidance maneuver...", new Object[0]);
            }

            this.completeBackup();
         }

         if (this.backupSteps > this.safetyBackupDistance.get() * 4 || this.backupStuckTicks > this.backupStuckTimeout.get() * 3) {
            if (this.notifications.get()) {
               this.warning("Backup timeout after " + this.backupSteps + " attempts. Proceeding to avoidance.", new Object[0]);
            }

            this.completeBackup();
         }
      }
   }

   private void initiateStoneBreaking() {
      this.isBreakingBlockingStones = true;
      BlockPos currentPos = this.mc.player.blockPosition();
      BlockPos behindPos = currentPos.relative(this.currentDirection.getOpposite());
      if (!this.mc.level.getBlockState(behindPos).isAir()) {
         this.backupBlockingStone = behindPos;
      } else if (!this.mc.level.getBlockState(behindPos.above()).isAir()) {
         this.backupBlockingStone = behindPos.above();
      } else {
         Direction sideDir = this.randomizeAvoidanceDirection.get()
            ? (Math.random() > 0.5 ? this.currentDirection.getClockWise() : this.currentDirection.getCounterClockWise())
            : this.currentDirection.getClockWise();
         this.backupBlockingStone = currentPos.relative(sideDir);
      }

      if (this.notifications.get()) {
         this.info("\ud83d\udd28 Breaking blocking stone at " + this.backupBlockingStone.toShortString(), new Object[0]);
      }

      if (this.enableWebhook.get()) {
         this.takeScreenshotAndSend(
            "\ud83d\udd28 Breaking Blocking Stone",
            "**Backup stuck for:** "
               + this.backupStuckTicks
               + " ticks\n**Breaking stone at:** "
               + this.backupBlockingStone.toShortString()
               + "\n**Action:** Clearing backup path"
         );
      }
   }

   private void handleStoneBreaking() {
      if (this.backupBlockingStone == null) {
         this.isBreakingBlockingStones = false;
      } else {
         this.smoothLookAtBlock(this.backupBlockingStone);
         this.performMiningAction();
         if (this.mc.level.getBlockState(this.backupBlockingStone).isAir()) {
            if (this.notifications.get()) {
               this.info("✅ Blocking stone cleared. Resuming backup.", new Object[0]);
            }

            this.isBreakingBlockingStones = false;
            this.backupBlockingStone = null;
            this.backupStuckTicks = 0;
         }
      }
   }

   private void completeBackup() {
      this.isBackingUp = false;
      this.isAvoiding = true;
      this.avoidanceSteps = 0;
      this.consecutiveBackupAttempts = 0;
      this.backupStuckTicks = 0;
      this.isBreakingBlockingStones = false;
      this.backupBlockingStone = null;
      this.stopAllMovement();
      if (this.randomizeAvoidanceDirection.get() && !this.hasRandomizedAvoidanceDirection) {
         this.currentDirection = Math.random() > 0.5 ? this.originalDirection.getClockWise() : this.originalDirection.getCounterClockWise();
         this.hasRandomizedAvoidanceDirection = true;
         if (this.notifications.get()) {
            this.info(
               "\ud83c\udfb2 Randomly chose "
                  + (this.currentDirection == this.originalDirection.getClockWise() ? "right" : "left")
                  + " direction for avoidance",
               new Object[0]
            );
         }
      } else {
         this.currentDirection = this.originalDirection.getClockWise();
      }

      this.lookInDirection(this.currentDirection);
   }

   private void updateDirection() {
      if (!this.isAvoiding
         && !this.isBackingUp
         && !this.isRandomLooking
         && !this.isDirectStaring
         && !this.isLavaAvoidance
         && !this.isMovingAway
         && !this.isAdjustingYLevel
         && !this.isPearlThroughActive) {
         this.currentDirection = this.mc.player.getDirection();
      }
   }

   private void handleYLevelMaintenance() {
      if (this.maintainYLevel.get()) {
         int currentY = this.mc.player.blockPosition().getY();
         int yDifference = currentY - this.startYLevel;
         if (Math.abs(yDifference) > this.yLevelTolerance.get() && !this.isAdjustingYLevel) {
            if (this.notifications.get()) {
               this.info("Y-level deviation detected: " + yDifference + " blocks. Starting adjustment...", new Object[0]);
            }

            this.isAdjustingYLevel = true;
            this.yLevelAdjustmentSteps = 0;
            if (yDifference < 0 && this.autoPlaceBlocks.get()) {
               this.needsBlockPlacement = true;
               this.blockPlacementTarget = this.mc.player.blockPosition().below();
            }
         }
      }
   }

   private void handleYLevelAdjustment() {
      int currentY = this.mc.player.blockPosition().getY();
      int yDifference = currentY - this.startYLevel;
      if (this.needsBlockPlacement && yDifference < 0) {
         if (this.tryPlaceBlock()) {
            this.needsBlockPlacement = false;
            if (this.notifications.get()) {
               this.info("Block placed to maintain Y-level.", new Object[0]);
            }
         } else {
            this.yLevelAdjustmentSteps++;
            if (this.yLevelAdjustmentSteps > 100) {
               if (this.notifications.get()) {
                  this.warning("Failed to place blocks for Y-level adjustment after 100 attempts.", new Object[0]);
               }

               this.needsBlockPlacement = false;
               this.isAdjustingYLevel = false;
            }
         }
      } else if (yDifference > 0) {
         BlockPos targetPos = this.mc.player.blockPosition().below();
         if (!this.mc.level.getBlockState(targetPos).isAir()) {
            this.smoothLookAtBlock(targetPos);
            this.performMiningAction();
         } else {
            this.moveInDirection(Direction.DOWN);
         }

         this.yLevelAdjustmentSteps++;
      }

      if (Math.abs(currentY - this.startYLevel) <= this.yLevelTolerance.get()) {
         if (this.notifications.get()) {
            this.info("Y-level adjustment complete. Current Y: " + currentY, new Object[0]);
         }

         this.isAdjustingYLevel = false;
         this.yLevelAdjustmentSteps = 0;
         this.needsBlockPlacement = false;
      }

      if (this.yLevelAdjustmentSteps > 200) {
         if (this.notifications.get()) {
            this.warning("Y-level adjustment timeout. Resuming normal mining.", new Object[0]);
         }

         this.isAdjustingYLevel = false;
         this.yLevelAdjustmentSteps = 0;
         this.needsBlockPlacement = false;
      }
   }

   private boolean tryPlaceBlock() {
      if (this.blockPlacementTarget == null) {
         return false;
      } else {
         ItemStack blockStack = this.findBlockInInventory();
         if (blockStack.isEmpty()) {
            if (this.debugMode.get() && this.notifications.get()) {
               this.info("No blocks found in inventory for placement.", new Object[0]);
            }

            return false;
         } else {
            int blockSlot = this.findBlockSlot();
            if (blockSlot == -1) {
               return false;
            } else {
               int currentSlot = this.mc.player.getInventory().getSelectedSlot();
               this.mc.player.getInventory().setSelectedSlot(blockSlot);

               try {
                  this.smoothLookAtBlock(this.blockPlacementTarget);
                  BlockHitResult hitResult = new BlockHitResult(Vec3.atCenterOf(this.blockPlacementTarget), Direction.UP, this.blockPlacementTarget, false);
                  this.mc.gameMode.useItemOn(this.mc.player, InteractionHand.MAIN_HAND, hitResult);
                  if (currentSlot != blockSlot && !this.isPickaxeSlot(currentSlot)) {
                     this.mc.player.getInventory().setSelectedSlot(currentSlot);
                  }

                  return true;
               } catch (Exception var5) {
                  if (this.debugMode.get() && this.notifications.get()) {
                     this.error("Failed to place block: " + var5.getMessage(), new Object[0]);
                  }

                  return false;
               }
            }
         }
      }
   }

   private ItemStack findBlockInInventory() {
      for (int i = 0; i < 36; i++) {
         ItemStack stack = this.mc.player.getInventory().getItem(i);
         if (!stack.isEmpty() && stack.getItem() instanceof BlockItem && !this.isPickaxeItem(stack) && !this.isFoodItem(stack)) {
            return stack;
         }
      }

      return ItemStack.EMPTY;
   }

   private int findBlockSlot() {
      for (int i = 0; i < 9; i++) {
         ItemStack stack = this.mc.player.getInventory().getItem(i);
         if (!stack.isEmpty() && stack.getItem() instanceof BlockItem && !this.isPickaxeItem(stack) && !this.isFoodItem(stack)) {
            return i;
         }
      }

      for (int ix = 9; ix < 36; ix++) {
         ItemStack stack = this.mc.player.getInventory().getItem(ix);
         if (!stack.isEmpty() && stack.getItem() instanceof BlockItem && !this.isPickaxeItem(stack) && !this.isFoodItem(stack)) {
            int emptySlot = this.findEmptyHotbarSlot();
            if (emptySlot != -1) {
               this.mc.gameMode.handleContainerInput(0, ix, 0, ContainerInput.PICKUP, this.mc.player);
               this.mc.gameMode.handleContainerInput(0, emptySlot, 0, ContainerInput.PICKUP, this.mc.player);
               return emptySlot;
            }
         }
      }

      return -1;
   }

   private int findEmptyHotbarSlot() {
      for (int i = 0; i < 9; i++) {
         if (this.mc.player.getInventory().getItem(i).isEmpty()) {
            return i;
         }
      }

      return -1;
   }

   private boolean isPickaxeItem(ItemStack stack) {
      return stack.getItem().toString().toLowerCase().contains("pickaxe");
   }

   private boolean isFoodItem(ItemStack stack) {
      return stack.getItem().components() != null;
   }

   private boolean isPickaxeSlot(int slot) {
      ItemStack stack = this.mc.player.getInventory().getItem(slot);
      return this.isPickaxeItem(stack);
   }

   private void checkForSuspiciousPlayers() {
      if (this.mc.level != null && this.mc.player != null) {
         long currentTime = System.currentTimeMillis();
         if (currentTime - this.lastPlayerDetectionTime >= 500L) {
            this.lastPlayerDetectionTime = currentTime;

            for (AbstractClientPlayer player : this.mc.level.players()) {
               if (player != this.mc.player) {
                  double distance = (double)this.mc.player.distanceTo(player);
                  if (!(distance > this.detectionRange.get())) {
                     String playerName = player.getName().getString();
                     String displayName = player.getDisplayName().getString();
                     if (this.debugPlayerDetection.get() && this.notifications.get()) {
                        this.info(
                           "Checking player: " + playerName + " | Display: " + displayName + " | Distance: " + String.format("%.1f", distance), new Object[0]
                        );
                     }

                     if (this.isSuspiciousPlayer(displayName, playerName)) {
                        if (!this.playerDetected) {
                           this.wasAdaptiveSmoothingEnabled = this.adaptiveSmoothing.get();
                           if (this.wasAdaptiveSmoothingEnabled) {
                              this.adaptiveSmoothing.set(false);
                              if (this.debugPlayerDetection.get() && this.notifications.get()) {
                                 this.info("\ud83d\udea8 DISABLED adaptive smoothing for fast player detection response", new Object[0]);
                              }
                           }

                           this.playerDetected = true;
                           this.detectedPlayerName = playerName;
                           this.detectedPlayerPos = player.position();
                           this.isRandomLooking = true;
                           this.isDirectStaring = false;
                           this.isMovingAway = false;
                           this.randomLookTicks = 0;
                           this.directStareTicks = 0;
                           this.moveAwaySteps = 0;
                           this.playerDetectionStartPos = this.mc.player.blockPosition();
                           this.originalYaw = this.mc.player.getYRot();
                           this.originalPitch = this.mc.player.getXRot();
                           this.generateAndApplyRandomLookFast();
                           if (this.notifications.get()) {
                              this.warning(
                                 "\ud83d\udea8 SUSPICIOUS PLAYER DETECTED: " + playerName + " at distance " + String.format("%.1f", distance), new Object[0]
                              );
                           }

                           if (this.enableWebhook.get() && this.screenshotOnPlayerDetection.get()) {
                              this.takeScreenshotAndSend(
                                 "\ud83d\udea8 Suspicious Player Detected",
                                 "**Player:** "
                                    + playerName
                                    + "\n**Distance:** "
                                    + String.format("%.1f", distance)
                                    + " blocks\n**Display Name:** "
                                    + displayName
                                    + "\n**Action:** "
                                    + (this.moveAwayOnDetection.get() ? "Moving away " + this.moveAwayDistance.get() + " blocks" : "Pausing mining")
                              );
                           }
                        } else if (this.detectedPlayerName.equals(playerName)) {
                           this.detectedPlayerPos = player.position();
                        }

                        return;
                     }
                  }
               }
            }

            if (this.playerDetected) {
               if (this.notifications.get()) {
                  this.info("Suspicious player left detection range. Resuming normal operation.", new Object[0]);
               }

               this.resetPlayerDetectionAndRestoreSmoothing();
            }
         }
      }
   }

   private boolean isSuspiciousPlayer(String displayName, String playerName) {
      String cleanName = displayName.replaceAll("§[0-9a-fk-or]", "");
      boolean hasGreen = displayName.contains("§a") || displayName.contains("§2");
      boolean hasGold = displayName.contains("§6") || displayName.contains("§e");
      boolean hasPurple = displayName.contains("§5") || displayName.contains("§d");
      boolean hasBlue = displayName.contains("§9") || displayName.contains("§b") || displayName.contains("§3");
      boolean hasPlus = cleanName.contains("+");
      if (this.debugPlayerDetection.get() && this.notifications.get()) {
         this.info(
            "Player analysis - Name: "
               + playerName
               + " | Green: "
               + hasGreen
               + " | Gold: "
               + hasGold
               + " | Purple: "
               + hasPurple
               + " | Blue: "
               + hasBlue
               + " | Plus: "
               + hasPlus,
            new Object[0]
         );
      }

      if (this.ignorePlusRankers.get() && hasBlue && hasPlus) {
         if (this.debugPlayerDetection.get() && this.notifications.get()) {
            this.info("Ignoring plus ranker: " + playerName, new Object[0]);
         }

         return false;
      } else if (this.detectGreenNames.get() && hasGreen) {
         return true;
      } else {
         return this.detectGoldNames.get() && hasGold ? true : this.detectPurpleNames.get() && hasPurple;
      }
   }

   private void handlePlayerDetection() {
      if (this.playerDetected) {
         if (this.isRandomLooking) {
            this.randomLookTicks++;
            if (this.randomLookTicks % 8 == 0) {
               this.generateAndApplyRandomLookFast();
            }

            if (this.randomLookTicks >= this.randomLookDuration.get()) {
               this.isRandomLooking = false;
               this.isDirectStaring = true;
               this.directStareTicks = 0;
               if (this.debugPlayerDetection.get() && this.notifications.get()) {
                  this.info("Switching to direct stare at " + this.detectedPlayerName, new Object[0]);
               }
            }
         } else if (this.isDirectStaring) {
            this.directStareTicks++;
            if (this.detectedPlayerPos != null) {
               this.fastLookAtPosition(this.detectedPlayerPos);
            }

            if (this.directStareTicks >= this.directStareDuration.get()) {
               if (this.moveAwayOnDetection.get()) {
                  this.initiateMoveAway();
               } else {
                  if (this.notifications.get()) {
                     this.info("Finished analyzing " + this.detectedPlayerName + ". Resuming normal operation.", new Object[0]);
                  }

                  this.resetPlayerDetectionAndRestoreSmoothing();
               }
            }
         } else if (this.isMovingAway) {
            this.handleMoveAway();
         }
      }
   }

   private void generateAndApplyRandomLookFast() {
      float newRandomYaw = (float)(Math.random() * 360.0);
      float newRandomPitch = (float)((Math.random() - 0.5) * 60.0);
      this.mc.player.setYRot(newRandomYaw);
      this.mc.player.setXRot(newRandomPitch);
      if (this.debugPlayerDetection.get() && this.notifications.get()) {
         this.info("Applied FAST random look: Yaw=" + String.format("%.1f", newRandomYaw) + " Pitch=" + String.format("%.1f", newRandomPitch), new Object[0]);
      }
   }

   private void fastLookAtPosition(Vec3 targetPos) {
      Vec3 playerPos = this.mc.player.getEyePosition();
      double diffX = targetPos.x - playerPos.x;
      double diffY = targetPos.y - playerPos.y;
      double diffZ = targetPos.z - playerPos.z;
      double distXZ = Math.sqrt(diffX * diffX + diffZ * diffZ);
      float yaw = (float)Math.toDegrees(Math.atan2(diffZ, diffX)) - 90.0F;
      float pitch = (float)Math.toDegrees(-Math.atan2(diffY, distXZ));
      yaw += (float)((Math.random() - 0.5) * 3.0);
      pitch += (float)((Math.random() - 0.5) * 2.0);
      this.mc.player.setYRot(yaw);
      this.mc.player.setXRot(pitch);
      if (this.debugPlayerDetection.get() && this.notifications.get()) {
         this.info("Applied FAST look at player: Yaw=" + String.format("%.1f", yaw) + " Pitch=" + String.format("%.1f", pitch), new Object[0]);
      }
   }

   private void resetPlayerDetectionAndRestoreSmoothing() {
      this.playerDetected = false;
      this.detectedPlayerName = "";
      this.detectedPlayerPos = null;
      this.randomLookTicks = 0;
      this.directStareTicks = 0;
      this.isRandomLooking = false;
      this.isDirectStaring = false;
      this.isMovingAway = false;
      this.moveAwaySteps = 0;
      this.moveAwayDirection = null;
      this.playerDetectionStartPos = null;
      if (this.wasAdaptiveSmoothingEnabled) {
         this.adaptiveSmoothing.set(true);
         if (this.debugPlayerDetection.get() && this.notifications.get()) {
            this.info("✅ RESTORED adaptive smoothing for normal mining operations", new Object[0]);
         }
      }

      this.setTargetLook(this.originalYaw, this.originalPitch, false);
   }

   private void initiateMoveAway() {
      this.isDirectStaring = false;
      this.isMovingAway = true;
      this.moveAwaySteps = 0;
      if (this.detectedPlayerPos != null && this.mc.player != null) {
         Vec3 playerPos = this.mc.player.position();
         Vec3 directionAway = playerPos.subtract(this.detectedPlayerPos).normalize();
         double angle = Math.atan2(directionAway.z, directionAway.x);
         angle = Math.toDegrees(angle);
         if (angle >= -45.0 && angle < 45.0) {
            this.moveAwayDirection = Direction.EAST;
         } else if (angle >= 45.0 && angle < 135.0) {
            this.moveAwayDirection = Direction.SOUTH;
         } else if (!(angle >= 135.0) && !(angle < -135.0)) {
            this.moveAwayDirection = Direction.NORTH;
         } else {
            this.moveAwayDirection = Direction.WEST;
         }

         if (this.moveAwayDirection == null) {
            this.moveAwayDirection = this.currentDirection.getOpposite();
         }
      } else {
         this.moveAwayDirection = this.currentDirection.getOpposite();
      }

      if (this.notifications.get()) {
         this.info("Moving away from " + this.detectedPlayerName + " in direction: " + this.moveAwayDirection, new Object[0]);
      }

      if (this.debugPlayerDetection.get() && this.notifications.get()) {
         this.info("Starting move away sequence: " + this.moveAwayDistance.get() + " blocks in direction " + this.moveAwayDirection, new Object[0]);
      }
   }

   private void handleMoveAway() {
      if (this.moveAwaySteps < this.moveAwayDistance.get()) {
         if (this.moveAwayDirection == this.currentDirection.getOpposite()) {
            this.moveBackward();
         } else {
            this.fastLookInDirection(this.moveAwayDirection);
            this.moveInDirection(this.moveAwayDirection);
         }

         BlockPos currentPos = this.mc.player.blockPosition();
         int actualDistance = (int)Math.abs(this.getDistanceInDirection(this.playerDetectionStartPos, currentPos, this.moveAwayDirection));
         if (actualDistance > this.moveAwaySteps) {
            this.moveAwaySteps = actualDistance;
         } else {
            this.moveAwaySteps++;
         }

         if (this.debugPlayerDetection.get() && this.notifications.get() && this.moveAwaySteps % 10 == 0) {
            this.info("Move away progress: " + this.moveAwaySteps + "/" + this.moveAwayDistance.get() + " blocks", new Object[0]);
         }
      } else {
         if (this.notifications.get()) {
            this.info("✅ Moved away " + this.moveAwaySteps + " blocks from " + this.detectedPlayerName + ". Resuming normal operation.", new Object[0]);
         }

         this.resetPlayerDetectionAndRestoreSmoothing();
         this.stopAllMovement();
      }
   }

   private void fastLookInDirection(Direction direction) {
      if (this.mc.player != null) {
         float yaw = switch (direction) {
            case NORTH -> 180.0F;
            case SOUTH -> 0.0F;
            case EAST -> -90.0F;
            case WEST -> 90.0F;
            default -> this.mc.player.getYRot();
         };
         this.mc.player.setYRot(yaw);
         this.mc.player.setXRot(0.0F);
         if (this.debugPlayerDetection.get() && this.notifications.get()) {
            this.info("Applied FAST directional look: " + direction + " (Yaw=" + yaw + ")", new Object[0]);
         }
      }
   }

   private void handleBasicBackup() {
      if (this.backupSteps < this.safetyBackupDistance.get()) {
         BlockPos currentPos = this.mc.player.blockPosition();
         int actualBackupDistance = (int)Math.abs(this.getDistanceInDirection(this.backupStartPos, currentPos, this.currentDirection.getOpposite()));
         if (actualBackupDistance < this.safetyBackupDistance.get()) {
            this.moveBackward();
            this.backupSteps++;
         } else {
            if (this.notifications.get()) {
               this.info("Backup complete (" + actualBackupDistance + " blocks). Starting avoidance maneuver...", new Object[0]);
            }

            this.completeBackup();
         }
      } else {
         if (this.notifications.get()) {
            this.info("Backup steps limit reached. Starting avoidance maneuver...", new Object[0]);
         }

         this.completeBackup();
      }
   }

   private void handleNaturalLookBehavior() {
      if (this.naturalMiningLook.get()) {
         this.naturalLookTimer++;
         if (this.naturalLookTimer % 60 == 0) {
            this.addNaturalLookVariation();
         }

         if (this.naturalLookTimer % (100 + (int)(Math.random() * 100.0)) == 0) {
            this.addBriefLookAround();
         }
      }
   }

   private void addNaturalLookVariation() {
      if (!this.isSmoothLooking && !this.isRandomLooking && !this.isDirectStaring && !this.isMovingAway) {
         float currentYaw = this.mc.player.getYRot();
         float currentPitch = this.mc.player.getXRot();
         float yawVariation = (float)((Math.random() - 0.5) * this.lookRandomization.get());
         float pitchVariation = (float)((Math.random() - 0.5) * this.lookRandomization.get() * 0.5);
         this.setTargetLook(currentYaw + yawVariation, currentPitch + pitchVariation, true);
      }
   }

   private void addBriefLookAround() {
      if (!this.isSmoothLooking && !this.isRandomLooking && !this.isDirectStaring && !this.isMovingAway) {
         float currentYaw = this.mc.player.getYRot();
         float currentPitch = this.mc.player.getXRot();
         float lookDirection = Math.random() > 0.5 ? 1.0F : -1.0F;
         float yawChange = (float)((double)lookDirection * (15.0 + Math.random() * 30.0));
         float pitchChange = (float)((Math.random() - 0.5) * 20.0);
         this.setTargetLook(currentYaw + yawChange, currentPitch + pitchChange, true);
      }
   }

   private void updateSmoothLookingEnhanced() {
      if (this.isSmoothLooking) {
         if (!this.isRandomLooking && !this.isDirectStaring && !this.isMovingAway) {
            float baseSpeed = 0.15F;
            if (this.isMiningLook && this.adaptiveSmoothing.get()) {
               double smoothnessFactor = this.getAdaptiveSmoothnessFactor();
               baseSpeed = (float)((double)baseSpeed * smoothnessFactor);
            } else if (this.isMiningLook && !this.adaptiveSmoothing.get()) {
               baseSpeed = 0.8F;
            } else {
               baseSpeed = 0.15F - (float)this.lookSmoothness.get().intValue() * 0.01F;
            }

            if (this.naturalMiningLook.get()) {
               baseSpeed = (float)((double)baseSpeed + (Math.random() - 0.5) * 0.02F);
            }

            baseSpeed = Math.max(0.02F, Math.min(0.9F, baseSpeed));
            float yawDiff = this.targetYaw - this.currentYaw;
            if (yawDiff > 180.0F) {
               yawDiff -= 360.0F;
            }

            if (yawDiff < -180.0F) {
               yawDiff += 360.0F;
            }

            if (Math.abs(yawDiff) > 0.5F) {
               this.currentYaw += yawDiff * baseSpeed;
               if (this.currentYaw > 360.0F) {
                  this.currentYaw -= 360.0F;
               }

               if (this.currentYaw < 0.0F) {
                  this.currentYaw += 360.0F;
               }
            }

            float pitchDiff = this.targetPitch - this.currentPitch;
            if (Math.abs(pitchDiff) > 0.5F) {
               this.currentPitch += pitchDiff * baseSpeed;
               this.currentPitch = Math.max(-90.0F, Math.min(90.0F, this.currentPitch));
            }

            this.mc.player.setYRot(this.currentYaw);
            this.mc.player.setXRot(this.currentPitch);
            if (Math.abs(yawDiff) <= 0.5F && Math.abs(pitchDiff) <= 0.5F) {
               this.isSmoothLooking = false;
               this.isMiningLook = false;
               if (this.debugPlayerDetection.get() && this.notifications.get()) {
                  this.info("Smooth look completed", new Object[0]);
               }
            }

            this.lastLookYaw = this.currentYaw;
            this.lastLookPitch = this.currentPitch;
         } else {
            this.isSmoothLooking = false;
            this.isMiningLook = false;
         }
      }
   }

   private double getAdaptiveSmoothnessFactor() {
      switch ((PremiumTunnelBaseFinder.PickaxeType)this.pickaxeType.get()) {
         case NORMAL:
         default:
            return 0.6 * this.lookSmoothnessFactor.get();
         case AMETHYST:
            return 0.3 * this.lookSmoothnessFactor.get();
      }
   }

   private void setTargetLook(float yaw, float pitch, boolean isMining) {
      this.targetYaw = yaw;
      this.targetPitch = pitch;
      this.isSmoothLooking = true;
      this.isMiningLook = isMining;
      if (this.debugPlayerDetection.get() && this.notifications.get()) {
         this.info("Setting target look: Yaw=" + String.format("%.1f", yaw) + " Pitch=" + String.format("%.1f", pitch) + " Mining=" + isMining, new Object[0]);
      }
   }

   private void smoothLookAtPosition(Vec3 targetPos, boolean isMining) {
      Vec3 playerPos = this.mc.player.getEyePosition();
      double diffX = targetPos.x - playerPos.x;
      double diffY = targetPos.y - playerPos.y;
      double diffZ = targetPos.z - playerPos.z;
      double distXZ = Math.sqrt(diffX * diffX + diffZ * diffZ);
      float yaw = (float)Math.toDegrees(Math.atan2(diffZ, diffX)) - 90.0F;
      float pitch = (float)Math.toDegrees(-Math.atan2(diffY, distXZ));
      if (this.naturalMiningLook.get() && isMining) {
         yaw += (float)((Math.random() - 0.5) * this.lookRandomization.get());
         pitch += (float)((Math.random() - 0.5) * this.lookRandomization.get() * 0.5);
      }

      this.setTargetLook(yaw, pitch, isMining);
   }

   private boolean detectOtherDangers() {
      BlockPos playerPos = this.mc.player.blockPosition();

      for (int i = 1; i <= 5; i++) {
         BlockPos checkPos = playerPos.relative(this.currentDirection, i);
         BlockState state = this.mc.level.getBlockState(checkPos);
         BlockState stateAbove = this.mc.level.getBlockState(checkPos.above());
         if (this.avoidGravel.get() && (state.getBlock() instanceof FallingBlock || stateAbove.getBlock() instanceof FallingBlock)) {
            this.dangerousBlockPos = checkPos;
            this.dangerType = "falling blocks";
            return true;
         }

         if (this.avoidCaves.get() && this.isLargeAirPocket(checkPos)) {
            this.dangerousBlockPos = checkPos;
            this.dangerType = "cave";
            return true;
         }
      }

      return false;
   }

   private void initiateLavaAvoidance() {
      if (!this.isLavaAvoidance) {
         if (this.notifications.get()) {
            this.warning("\ud83d\udd25 LAVA/GRAVEL DETECTED (" + this.dangerType + ")! Initiating improved avoidance maneuver...", new Object[0]);
         }

         if (this.enableWebhook.get() && this.screenshotOnDanger.get()) {
            this.takeScreenshotAndSend(
               "\ud83d\udd25 Danger Detected - Improved Avoidance",
               "**Danger Type:** "
                  + this.dangerType
                  + "\n**Position:** "
                  + (this.detectedLavaPos != null ? this.detectedLavaPos.toShortString() : "Unknown")
                  + "\n**Detection Range:** "
                  + this.lavaDetectionRange.get()
                  + " blocks\n**Action:** Check both sides → choose safe side → backup if needed → turn 180 if blocked"
            );
         }

         this.isLavaAvoidance = true;
         this.lavaAvoidancePhase = 0;
         this.lavaAvoidanceStartPos = this.mc.player.blockPosition();
         this.lavaAvoidanceSteps = 0;
         this.rightSideChecked = false;
         this.leftSideChecked = false;
         this.rightSideSafe = false;
         this.leftSideSafe = false;
         this.tryingBackward = false;
         this.turning180 = false;
         this.backwardBlockToBreak = null;
         this.backwardBreakAttempts = 0;
         if (this.notifications.get()) {
            this.info("Phase 0: Backing up " + this.safetyBackupDistance.get() + " blocks, then checking both sides...", new Object[0]);
         }
      }
   }

   private void handleLavaAvoidance() {
      switch (this.lavaAvoidancePhase) {
         case 0:
            this.handleLavaBackup();
            break;
         case 1:
            this.chooseLavaAvoidanceDirection();
            break;
         case 2:
            this.handleLavaSidewaysMining();
            break;
         case 3:
            this.handleLavaReturn();
            break;
         case 4:
            this.handleLavaBackwardAttempt();
            break;
         case 5:
            this.handleLava180TurnAndBreak();
      }
   }

   private void handleLavaBackup() {
      BlockPos currentPos = this.mc.player.blockPosition();
      int backupDistance = (int)Math.abs(this.getDistanceInDirection(this.lavaAvoidanceStartPos, currentPos, this.currentDirection.getOpposite()));
      if (backupDistance < this.safetyBackupDistance.get()) {
         this.moveBackward();
         this.lavaAvoidanceSteps++;
      } else {
         if (this.notifications.get()) {
            this.info("Lava backup complete (" + backupDistance + " blocks). Choosing avoidance direction...", new Object[0]);
         }

         this.lavaAvoidancePhase = 1;
         this.lavaAvoidanceSteps = 0;
         this.stopAllMovement();
      }
   }

   private void chooseLavaAvoidanceDirection() {
      BlockPos currentPos = this.mc.player.blockPosition();
      Direction rightDir = this.originalDirection.getClockWise();
      Direction leftDir = this.originalDirection.getCounterClockWise();
      if (!this.rightSideChecked) {
         this.rightSideSafe = this.isPathSafeForDistance(currentPos, rightDir, this.lavaAvoidanceDistance.get());
         this.rightSideChecked = true;
         if (this.notifications.get()) {
            this.info("Checked right side: " + (this.rightSideSafe ? "SAFE" : "UNSAFE (lava/gravel detected)"), new Object[0]);
         }
      }

      if (!this.leftSideChecked) {
         this.leftSideSafe = this.isPathSafeForDistance(currentPos, leftDir, this.lavaAvoidanceDistance.get());
         this.leftSideChecked = true;
         if (this.notifications.get()) {
            this.info("Checked left side: " + (this.leftSideSafe ? "SAFE" : "UNSAFE (lava/gravel detected)"), new Object[0]);
         }
      }

      if (this.rightSideSafe && this.leftSideSafe) {
         this.lavaAvoidanceDirection = Math.random() > 0.5 ? rightDir : leftDir;
         if (this.notifications.get()) {
            this.info("Both sides safe. Randomly chose " + (this.lavaAvoidanceDirection == rightDir ? "right" : "left") + " direction.", new Object[0]);
         }

         this.lavaAvoidancePhase = 2;
         this.lavaAvoidanceSteps = 0;
         this.currentDirection = this.lavaAvoidanceDirection;
      } else if (this.rightSideSafe) {
         this.lavaAvoidanceDirection = rightDir;
         if (this.notifications.get()) {
            this.info("Right side safe. Going right.", new Object[0]);
         }

         this.lavaAvoidancePhase = 2;
         this.lavaAvoidanceSteps = 0;
         this.currentDirection = this.lavaAvoidanceDirection;
      } else if (this.leftSideSafe) {
         this.lavaAvoidanceDirection = leftDir;
         if (this.notifications.get()) {
            this.info("Left side safe. Going left.", new Object[0]);
         }

         this.lavaAvoidancePhase = 2;
         this.lavaAvoidanceSteps = 0;
         this.currentDirection = this.lavaAvoidanceDirection;
      } else {
         if (this.notifications.get()) {
            this.info("Both sides blocked by lava/gravel. Trying backward...", new Object[0]);
         }

         this.tryingBackward = true;
         this.lavaAvoidancePhase = 4;
      }
   }

   private void handleLavaSidewaysMining() {
      if (this.lavaAvoidanceSteps < this.lavaAvoidanceDistance.get()) {
         this.moveForward(this.lavaAvoidanceDirection);
         this.updateBlocksToMine();
         this.performMining();
         BlockPos currentPos = this.mc.player.blockPosition();
         int actualDistance = (int)Math.abs(this.getDistanceInDirection(this.lavaAvoidanceStartPos, currentPos, this.lavaAvoidanceDirection));
         if (actualDistance > this.lavaAvoidanceSteps) {
            this.lavaAvoidanceSteps = actualDistance;
         }
      } else {
         if (this.notifications.get()) {
            this.info("Sideways mining complete (" + this.lavaAvoidanceSteps + " blocks). Checking original path...", new Object[0]);
         }

         BlockPos currentPos = this.mc.player.blockPosition();
         BlockPos checkPos = currentPos.relative(this.originalDirection, 5);
         if (!this.detectDangerAt(checkPos) && !this.detectLavaInArea(checkPos)) {
            this.lavaAvoidancePhase = 3;
            this.lavaAvoidanceSteps = 0;
            this.currentDirection = this.originalDirection;
            if (this.notifications.get()) {
               this.info("Phase 3: Original path clear. Returning to original direction...", new Object[0]);
            }
         } else {
            if (this.notifications.get()) {
               this.warning("Original path still blocked by lava. Continuing sideways mining...", new Object[0]);
            }

            this.lavaAvoidanceSteps = this.lavaAvoidanceDistance.get() - 2;
         }
      }
   }

   private void handleLavaReturn() {
      this.moveForward(this.originalDirection);
      this.updateBlocksToMine();
      this.performMining();
      this.lavaAvoidanceSteps++;
      if (this.lavaAvoidanceSteps >= 3) {
         if (this.notifications.get()) {
            this.info("✅ Enhanced lava avoidance maneuver complete! Resuming normal tunneling.", new Object[0]);
         }

         this.isLavaAvoidance = false;
         this.lavaAvoidancePhase = 0;
         this.lavaAvoidanceDirection = null;
         this.lavaAvoidanceStartPos = null;
         this.lavaAvoidanceSteps = 0;
         this.dangerousBlockPos = null;
         this.dangerType = "";
         this.detectedLavaPos = null;
         this.rightSideChecked = false;
         this.leftSideChecked = false;
         this.rightSideSafe = false;
         this.leftSideSafe = false;
         this.tryingBackward = false;
         this.turning180 = false;
         this.backwardBlockToBreak = null;
         this.backwardBreakAttempts = 0;
         this.currentDirection = this.originalDirection;
         this.stopAllMovement();
      }
   }

   private void handleLavaBackwardAttempt() {
      BlockPos currentPos = this.mc.player.blockPosition();
      Direction backwardDir = this.originalDirection.getOpposite();
      boolean backwardSafe = this.isPathSafeForDistance(currentPos, backwardDir, this.safetyBackupDistance.get());
      if (backwardSafe) {
         if (this.notifications.get()) {
            this.info("Backward path is safe. Going backward...", new Object[0]);
         }

         this.moveBackward();
         this.lavaAvoidanceSteps++;
         if (this.lavaAvoidanceSteps >= this.safetyBackupDistance.get()) {
            if (this.notifications.get()) {
               this.info("Backed up enough. Checking sides again...", new Object[0]);
            }

            this.rightSideChecked = false;
            this.leftSideChecked = false;
            this.lavaAvoidancePhase = 1;
            this.lavaAvoidanceSteps = 0;
         }
      } else {
         BlockPos behindPos = currentPos.relative(backwardDir);
         BlockState behindState = this.mc.level.getBlockState(behindPos);
         BlockState behindStateUp = this.mc.level.getBlockState(behindPos.above());
         boolean hasBlocksBehind = !behindState.isAir() && this.isBlockSafeToBreak(behindPos)
            || !behindStateUp.isAir() && this.isBlockSafeToBreak(behindPos.above());
         if (hasBlocksBehind) {
            if (this.notifications.get()) {
               this.info("Cannot go backward (lava/gravel), but blocks behind detected. Turning 180 degrees to break blocks...", new Object[0]);
            }

            this.turning180 = true;
            this.lavaAvoidancePhase = 5;
            this.backwardBreakAttempts = 0;
            if (!behindState.isAir() && this.isBlockSafeToBreak(behindPos)) {
               this.backwardBlockToBreak = behindPos;
            } else if (!behindStateUp.isAir() && this.isBlockSafeToBreak(behindPos.above())) {
               this.backwardBlockToBreak = behindPos.above();
            }
         } else {
            if (this.notifications.get()) {
               this.warning("Cannot go backward and no blocks to break. Stuck! Trying random direction...", new Object[0]);
            }

            Direction randomDir = Math.random() > 0.5 ? this.originalDirection.getClockWise() : this.originalDirection.getCounterClockWise();
            this.lavaAvoidanceDirection = randomDir;
            this.lavaAvoidancePhase = 2;
            this.currentDirection = randomDir;
            if (this.notifications.get()) {
               this.info("Attempting random direction: " + (randomDir == this.originalDirection.getClockWise() ? "right" : "left"), new Object[0]);
            }
         }
      }
   }

   private void handleLava180TurnAndBreak() {
      if (this.backwardBlockToBreak == null) {
         if (this.notifications.get()) {
            this.info("No blocks to break. Resuming original direction...", new Object[0]);
         }

         this.lavaAvoidancePhase = 3;
         this.currentDirection = this.originalDirection;
         this.turning180 = false;
      } else {
         Direction backwardDir = this.originalDirection.getOpposite();
         this.lookInDirection(backwardDir);
         this.smoothLookAtBlock(this.backwardBlockToBreak);
         this.performMiningAction();
         if (this.mc.level.getBlockState(this.backwardBlockToBreak).isAir()) {
            if (this.notifications.get()) {
               this.info("✅ Block behind cleared. Checking for more blocks or resuming...", new Object[0]);
            }

            this.backwardBreakAttempts = 0;
            BlockPos currentPos = this.mc.player.blockPosition();
            BlockPos nextBehind = currentPos.relative(backwardDir);
            BlockState nextBehindState = this.mc.level.getBlockState(nextBehind);
            BlockState nextBehindStateUp = this.mc.level.getBlockState(nextBehind.above());
            if (!nextBehindState.isAir() && this.isBlockSafeToBreak(nextBehind)) {
               this.backwardBlockToBreak = nextBehind;
            } else if (!nextBehindStateUp.isAir() && this.isBlockSafeToBreak(nextBehind.above())) {
               this.backwardBlockToBreak = nextBehind.above();
            } else {
               boolean backwardNowSafe = this.isPathSafeForDistance(currentPos, backwardDir, this.safetyBackupDistance.get());
               if (backwardNowSafe) {
                  if (this.notifications.get()) {
                     this.info("Backward path now clear. Going backward...", new Object[0]);
                  }

                  this.tryingBackward = true;
                  this.lavaAvoidancePhase = 4;
                  this.backwardBlockToBreak = null;
               } else {
                  if (this.notifications.get()) {
                     this.info("Backward path still blocked. Checking sides again...", new Object[0]);
                  }

                  this.rightSideChecked = false;
                  this.leftSideChecked = false;
                  this.lavaAvoidancePhase = 1;
                  this.backwardBlockToBreak = null;
                  this.turning180 = false;
               }
            }
         } else {
            this.backwardBreakAttempts++;
            if (this.backwardBreakAttempts > 100) {
               if (this.notifications.get()) {
                  this.warning("Failed to break block after 100 attempts. Trying different approach...", new Object[0]);
               }

               this.rightSideChecked = false;
               this.leftSideChecked = false;
               this.lavaAvoidancePhase = 1;
               this.backwardBlockToBreak = null;
               this.turning180 = false;
            }
         }
      }
   }

   private boolean isPathSafeForDistance(BlockPos startPos, Direction direction, int distance) {
      for (int i = 1; i <= distance; i++) {
         BlockPos checkPos = startPos.relative(direction, i);
         if (this.detectDangerAt(checkPos) || this.detectDangerAt(checkPos.above()) || this.detectLavaInArea(checkPos)) {
            return false;
         }
      }

      return true;
   }

   private boolean detectLavaInArea(BlockPos center) {
      for (int x = -1; x <= 1; x++) {
         for (int y = -1; y <= 1; y++) {
            for (int z = -1; z <= 1; z++) {
               BlockPos checkPos = center.offset(x, y, z);
               if (this.isLava(this.mc.level.getBlockState(checkPos))) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   private boolean isLava(BlockState state) {
      return state.getBlock() == Blocks.LAVA || state.getBlock() instanceof LiquidBlock && state.getBlock() == Blocks.LAVA;
   }

   private boolean isLargeAirPocket(BlockPos center) {
      int airBlocks = 0;

      for (int x = -1; x <= 1; x++) {
         for (int y = -1; y <= 1; y++) {
            for (int z = -1; z <= 1; z++) {
               BlockPos checkPos = center.offset(x, y, z);
               if (this.mc.level.getBlockState(checkPos).isAir()) {
                  airBlocks++;
               }
            }
         }
      }

      return airBlocks > 15;
   }

   private void handleDangerAvoidance() {
      if (!this.isBackingUp) {
         if (this.notifications.get()) {
            this.warning("âš ï¸\u008f " + this.dangerType + " detected ahead! Backing up " + this.safetyBackupDistance.get() + " blocks...", new Object[0]);
         }

         if (this.enableWebhook.get() && this.screenshotOnDanger.get()) {
            this.takeScreenshotAndSend(
               "âš ï¸\u008f Danger Detected",
               "Found "
                  + this.dangerType
                  + " at "
                  + this.dangerousBlockPos.toShortString()
                  + ". Backing up "
                  + this.safetyBackupDistance.get()
                  + " blocks for safety."
            );
         }

         this.isBackingUp = true;
         this.backupSteps = 0;
         this.backupStuckTicks = 0;
         this.backupStartPos = this.mc.player.blockPosition();
      }
   }

   private void handleAvoidance() {
      if (this.avoidanceSteps < this.antiStuckDistance.get() + 2) {
         Direction avoidanceDir = this.randomizeAvoidanceDirection.get() && !this.hasRandomizedAvoidanceDirection
            ? (Math.random() > 0.5 ? this.originalDirection.getClockWise() : this.originalDirection.getCounterClockWise())
            : this.originalDirection.getClockWise();
         if (this.randomizeAvoidanceDirection.get() && !this.hasRandomizedAvoidanceDirection) {
            this.hasRandomizedAvoidanceDirection = true;
            if (this.notifications.get()) {
               this.info(
                  "\ud83c\udfb2 Randomly chose " + (avoidanceDir == this.originalDirection.getClockWise() ? "right" : "left") + " for avoidance", new Object[0]
               );
            }
         }

         this.moveForward(avoidanceDir);
         this.avoidanceSteps++;
      } else {
         BlockPos checkPos = this.mc.player.blockPosition().relative(this.originalDirection, 3);
         if (!this.detectDangerAt(checkPos) && !this.detectLavaInArea(checkPos)) {
            if (this.notifications.get()) {
               this.info("Danger avoided. Returning to original direction.", new Object[0]);
            }

            this.isAvoiding = false;
            this.hasRandomizedAvoidanceDirection = false;
            this.currentDirection = this.originalDirection;
            this.lookInDirection(this.currentDirection);
            this.dangerousBlockPos = null;
            this.dangerType = "";
            this.avoidanceSteps = 0;
            this.backupStartPos = null;
            this.stopAllMovement();
         } else {
            this.currentDirection = this.randomizeAvoidanceDirection.get()
               ? (Math.random() > 0.5 ? this.originalDirection.getClockWise() : this.originalDirection.getCounterClockWise())
               : this.originalDirection.getCounterClockWise();
            this.avoidanceSteps = 0;
         }
      }
   }

   private boolean detectDangerAt(BlockPos pos) {
      BlockState state = this.mc.level.getBlockState(pos);
      BlockState stateAbove = this.mc.level.getBlockState(pos.above());
      return this.avoidLava.get() && this.isLava(state)
         || this.avoidGravel.get() && (state.getBlock() instanceof FallingBlock || stateAbove.getBlock() instanceof FallingBlock)
         || this.avoidCaves.get() && this.isLargeAirPocket(pos);
   }

   private boolean isBlockSafeToBreak(BlockPos pos) {
      if (pos != null && this.mc.level != null) {
         BlockState state = this.mc.level.getBlockState(pos);
         Block block = state.getBlock();
         if (block == Blocks.AIR) {
            return false;
         } else if (block == Blocks.BEDROCK) {
            return false;
         } else if (this.isLava(state)) {
            return false;
         } else if (block instanceof FallingBlock) {
            return false;
         } else {
            String blockName = block.getDescriptionId().toLowerCase();
            return !blockName.contains("water") && !blockName.contains("lava");
         }
      } else {
         return false;
      }
   }

   private boolean isLavaOrGravelNearby(BlockPos pos) {
      if (pos != null && this.mc.level != null) {
         for (Direction dir : Direction.values()) {
            BlockPos checkPos = pos.relative(dir);
            BlockState state = this.mc.level.getBlockState(checkPos);
            if (this.isLava(state)) {
               return true;
            }

            if (state.getBlock() instanceof FallingBlock) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private void checkStuckCondition() {
      BlockPos currentPos = this.mc.player.blockPosition();
      if (currentPos.equals(this.lastPlayerPos) && this.blocksMined == this.lastBlocksMined) {
         this.ticksStuck++;
      } else {
         this.ticksStuck = 0;
         this.isStuck = false;
         this.alreadyReportedStuck = false;
      }

      if (this.ticksStuck >= this.stuckThreshold.get() && !this.isStuck) {
         this.isStuck = true;
         if (!this.alreadyReportedStuck) {
            this.alreadyReportedStuck = true;
            if (this.notifications.get()) {
               this.warning("\ud83d\udeab Stuck detected! No progress for " + this.ticksStuck + " ticks.", new Object[0]);
            }

            if (this.enableWebhook.get() && this.screenshotOnStuck.get()) {
               this.takeScreenshotAndSend(
                  "\ud83d\udeab Mining Stuck - Enhanced Detection",
                  "**Stuck Duration:** "
                     + this.ticksStuck
                     + " ticks ("
                     + (double)this.ticksStuck / 20.0
                     + " seconds)\n**Position:** "
                     + currentPos.toShortString()
                     + "\n**Blocks Mined:** "
                     + this.blocksMined
                     + (this.infiniteTunnel.get() ? "" : "/" + this.tunnelLength.get())
                     + "\n**Pearl-Through Available:** "
                     + (this.emptyAreaDetected ? "Yes (middle-click)" : "No")
                     + "\n**Action:** "
                     + (this.antiStuckMovement.get() ? "Anti-stuck movement" : "Manual intervention needed")
               );
            }
         }
      }

      this.lastPlayerPos = currentPos;
      this.lastBlocksMined = this.blocksMined;
   }

   private void handleStuckMovement() {
      if (this.avoidanceSteps < this.antiStuckDistance.get()) {
         Direction sideDirection = this.randomizeAvoidanceDirection.get() && !this.hasRandomizedAvoidanceDirection
            ? (Math.random() > 0.5 ? this.originalDirection.getClockWise() : this.originalDirection.getCounterClockWise())
            : (this.avoidanceSteps % 2 == 0 ? this.originalDirection.getClockWise() : this.originalDirection.getCounterClockWise());
         if (this.randomizeAvoidanceDirection.get() && !this.hasRandomizedAvoidanceDirection) {
            this.hasRandomizedAvoidanceDirection = true;
            if (this.notifications.get()) {
               this.info(
                  "\ud83c\udfb2 Randomly chose " + (sideDirection == this.originalDirection.getClockWise() ? "right" : "left") + " for stuck movement",
                  new Object[0]
               );
            }
         }

         this.lookInDirection(sideDirection);
         this.moveInDirection(sideDirection);
         this.avoidanceSteps++;
      } else {
         this.isStuck = false;
         this.hasRandomizedAvoidanceDirection = false;
         this.avoidanceSteps = 0;
         this.currentDirection = this.originalDirection;
         this.lookInDirection(this.currentDirection);
         if (this.notifications.get()) {
            this.info("Anti-stuck movement complete. Resuming normal mining.", new Object[0]);
         }
      }
   }

   private void handleNormalMining() {
      this.updateBlocksToMine();
      this.performMining();
      this.handleMovement();
   }

   private void updateBlocksToMine() {
      this.blocksToMine.clear();
      BlockPos playerPos = this.mc.player.blockPosition();
      if (this.pickaxeType.get() == PremiumTunnelBaseFinder.PickaxeType.AMETHYST) {
         BlockPos centerBlock = playerPos.relative(this.currentDirection).above();
         if (!this.mc.level.getBlockState(centerBlock).isAir()) {
            this.blocksToMine.add(centerBlock);
         }
      } else {
         BlockPos base = playerPos.relative(this.currentDirection);
         if (!this.mc.level.getBlockState(base).isAir()) {
            this.blocksToMine.add(base);
         }

         if (!this.mc.level.getBlockState(base.above()).isAir()) {
            this.blocksToMine.add(base.above());
         }
      }

      if (!this.blocksToMine.isEmpty()) {
         BlockPos newTarget = this.blocksToMine.get(0);
         if (this.currentTarget == null || !this.currentTarget.equals(newTarget)) {
            this.currentTarget = newTarget;
            this.lastTargetBlock = newTarget;
         }
      } else {
         this.currentTarget = null;
      }
   }

   private void performMining() {
      if (this.currentTarget != null) {
         long currentTime = System.currentTimeMillis();
         if (!((double)(currentTime - this.lastMineTime) < this.mineDelay.get() * 50.0)) {
            if (!this.isRandomLooking && !this.isDirectStaring && !this.isMovingAway) {
               this.smoothLookAtBlock(this.currentTarget);
            }

            this.performMiningAction();
            if (this.mc.level.getBlockState(this.currentTarget).isAir()) {
               this.blocksMined++;
               this.blocksToMine.remove(this.currentTarget);
               this.currentTarget = null;
               this.lastMineTime = currentTime;
            }
         }
      }
   }

   private void performMiningAction() {
      if (this.holdLeftClick.get() && this.mc.options != null && this.mc.options.keyAttack != null) {
         this.mc.options.keyAttack.setDown(true);
      }
   }

   private void handleAutoRightClick() {
      if (this.autoRightClick.get()) {
         long currentTime = System.currentTimeMillis();
         if (currentTime - this.lastRightClickTime >= (long)(this.rightClickInterval.get() * 50)) {
            if (this.mc.options != null && this.mc.options.keyUse != null) {
               this.mc.options.keyUse.setDown(true);
               GlazedScheduler.schedule(() -> {
                  if (this.mc.options != null && this.mc.options.keyUse != null) {
                     this.mc.options.keyUse.setDown(false);
                  }
               }, 50L, TimeUnit.MILLISECONDS);
            }

            this.lastRightClickTime = currentTime;
         }
      }
   }

   private void handleMovement() {
      BlockPos playerPos = this.mc.player.blockPosition();
      BlockPos frontBottom = playerPos.relative(this.currentDirection);
      BlockPos frontTop = frontBottom.above();
      boolean canMoveForward = this.mc.level.getBlockState(frontBottom).isAir() && this.mc.level.getBlockState(frontTop).isAir();
      if (canMoveForward) {
         this.moveInDirection(this.currentDirection);
      }
   }

   private void stopAllMovement() {
      if (this.mc.options != null) {
         this.mc.options.keyUp.setDown(false);
         this.mc.options.keyDown.setDown(false);
         this.mc.options.keyLeft.setDown(false);
         this.mc.options.keyRight.setDown(false);
      }
   }

   private void moveBackward() {
      if (this.mc.options != null) {
         this.mc.options.keyDown.setDown(true);
         this.mc.options.keyUp.setDown(false);
         this.mc.options.keyLeft.setDown(false);
         this.mc.options.keyRight.setDown(false);
      }
   }

   private void moveForward(Direction direction) {
      this.lookInDirection(direction);
      if (this.mc.options != null) {
         this.mc.options.keyUp.setDown(true);
         this.mc.options.keyDown.setDown(false);
         this.mc.options.keyLeft.setDown(false);
         this.mc.options.keyRight.setDown(false);
      }
   }

   private void moveInDirection(Direction direction) {
      if (this.mc.options != null) {
         this.mc.options.keyUp.setDown(false);
         this.mc.options.keyDown.setDown(false);
         this.mc.options.keyLeft.setDown(false);
         this.mc.options.keyRight.setDown(false);
         Direction playerFacing = this.mc.player.getDirection();
         if (direction == playerFacing) {
            this.lookInDirection(direction);
            this.mc.options.keyUp.setDown(true);
         } else if (direction == playerFacing.getOpposite()) {
            this.lookInDirection(direction);
            this.mc.options.keyUp.setDown(true);
         } else {
            this.lookInDirection(direction);
            this.mc.options.keyUp.setDown(true);
         }

         if (direction == Direction.DOWN) {
         }
      }
   }

   private void lookInDirection(Direction direction) {
      if (!this.isRandomLooking && !this.isDirectStaring && !this.isMovingAway) {
         if (!this.isSmoothLooking || !this.isMiningLook) {
            if (this.mc.player != null) {
               float yaw = switch (direction) {
                  case NORTH -> 180.0F;
                  case SOUTH -> 0.0F;
                  case EAST -> -90.0F;
                  case WEST -> 90.0F;
                  default -> this.mc.player.getYRot();
               };
               if (this.adaptiveSmoothing.get()) {
                  this.setTargetLook(yaw, 0.0F, true);
               } else {
                  this.mc.player.setYRot(yaw);
                  this.mc.player.setXRot(0.0F);
               }
            }
         }
      }
   }

   private void lookAtBlock(BlockPos targetBlock) {
      if (!this.isRandomLooking && !this.isDirectStaring && !this.isMovingAway) {
         Vec3 playerVec = this.mc.player.getEyePosition();
         Vec3 targetVec = Vec3.atCenterOf(targetBlock);
         double diffX = targetVec.x - playerVec.x;
         double diffY = targetVec.y - playerVec.y;
         double diffZ = targetVec.z - playerVec.z;
         double distXZ = Math.sqrt(diffX * diffX + diffZ * diffZ);
         float yaw = (float)Math.toDegrees(Math.atan2(diffZ, diffX)) - 90.0F;
         float pitch = (float)Math.toDegrees(-Math.atan2(diffY, distXZ));
         this.mc.player.setYRot(yaw);
         this.mc.player.setXRot(pitch);
      }
   }

   private void smoothLookAtBlock(BlockPos targetBlock) {
      if (!this.isRandomLooking && !this.isDirectStaring && !this.isMovingAway) {
         if (!this.isSmoothLooking || !this.isMiningLook) {
            if (!this.adaptiveSmoothing.get()) {
               this.lookAtBlock(targetBlock);
            } else {
               Vec3 playerVec = this.mc.player.getEyePosition();
               Vec3 targetVec = Vec3.atCenterOf(targetBlock);
               this.smoothLookAtPosition(targetVec, true);
            }
         }
      }
   }

   private double getDistanceInDirection(BlockPos from, BlockPos to, Direction direction) {
      return switch (direction) {
         case NORTH -> (double)(from.getZ() - to.getZ());
         case SOUTH -> (double)(to.getZ() - from.getZ());
         case EAST -> (double)(to.getX() - from.getX());
         case WEST -> (double)(from.getX() - to.getX());
         default -> 0.0;
      };
   }

   private void releaseAllKeys() {
      if (this.mc.options != null) {
         this.mc.options.keyAttack.setDown(false);
         this.mc.options.keyUse.setDown(false);
         this.mc.options.keyUp.setDown(false);
         this.mc.options.keyDown.setDown(false);
         this.mc.options.keyLeft.setDown(false);
         this.mc.options.keyRight.setDown(false);
         if (this.mc.gameMode != null) {
            this.mc.gameMode.stopDestroyBlock();
         }
      }
   }

   private void takeScreenshotAndSend(String title, String description) {
      if (this.enableWebhook.get() && this.isValidWebhook) {
         if (this.debugMode.get() && this.notifications.get()) {
            this.info("Taking screenshot for webhook: " + title, new Object[0]);
         }

         CompletableFuture.runAsync(() -> {
            try {
               Screenshot.grab(this.mc.gameDirectory, this.mc.gameRenderer.mainRenderTarget(), text -> {
                  try {
                     File screenshotsDir = new File(this.mc.gameDirectory, "screenshots");
                     File[] screenshots = screenshotsDir.listFiles((dir, name) -> name.endsWith(".png"));
                     if (screenshots != null && screenshots.length > 0) {
                        File latestScreenshot = screenshots[0];

                        for (File screenshot : screenshots) {
                           if (screenshot.lastModified() > latestScreenshot.lastModified()) {
                              latestScreenshot = screenshot;
                           }
                        }

                        if (this.debugMode.get() && this.notifications.get()) {
                           this.info("Screenshot saved: " + latestScreenshot.getName(), new Object[0]);
                        }

                        this.sendWebhookWithImage(title, description, latestScreenshot);
                     } else if (this.notifications.get()) {
                        this.error("No screenshot files found", new Object[0]);
                     }
                  } catch (Exception var11) {
                     if (this.notifications.get()) {
                        this.error("Failed to process screenshot: " + var11.getMessage(), new Object[0]);
                     }

                     if (this.debugMode.get()) {
                        LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var11);
                     }
                  }
               });
            } catch (Exception var4) {
               if (this.notifications.get()) {
                  this.error("Failed to take screenshot: " + var4.getMessage(), new Object[0]);
               }

               if (this.debugMode.get()) {
                  LOG.error("Unhandled error in " + this.getClass().getSimpleName(), var4);
               }
            }
         });
      } else {
         if (this.debugMode.get() && this.notifications.get()) {
            this.warning("Webhook not enabled or invalid. Status: " + this.webhookStatus, new Object[0]);
         }
      }
   }

   private void sendWebhookWithImage(String title, String description, File imageFile) {
      String playerName = this.mc.player != null ? this.mc.player.getName().getString() : "Unknown";
      String position = this.mc.player != null ? this.mc.player.blockPosition().toShortString() : "Unknown";
      String timestamp = Instant.now().toString();
      GlazedWebhook.to(this.webhookUrl.get())
         .title(title)
         .description(
            String.format(
               "%s\n\n**Player:** %s\n**Position:** %s\n**Pickaxe:** %s\n**Time:** %s",
               description,
               playerName,
               position,
               this.pickaxeType.get().toString(),
               timestamp
            )
         )
         .color(16711680)
         .footer("TunnelBaseFinder v3.0 Enhanced")
         .image(imageFile.toPath())
         .onError(message -> {
            this.webhookStatus = "Last sent: Error - " + message;
            if (this.notifications.get()) {
               this.error("Failed to send webhook: " + message, new Object[0]);
            }
         })
         .send()
         .thenAccept(ok -> this.webhookStatus = ok ? "Last sent: Success" : "Last sent: Failed");
   }

   private String escapeJson(String input) {
      return input == null ? "" : input.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
   }

   private void validateWebhookUrl(String url) {
      if (url == null || url.isEmpty() || url.equals("YOUR_WEBHOOK_URL_HERE")) {
         this.webhookStatus = "Not configured";
         this.isValidWebhook = false;
      } else if (!url.startsWith("https://discord.com/api/webhooks/") && !url.startsWith("https://discordapp.com/api/webhooks/")) {
         this.webhookStatus = "Invalid URL format";
         this.isValidWebhook = false;
         if (this.notifications.get()) {
            this.warning("Invalid webhook URL format. Must be a Discord webhook URL.", new Object[0]);
         }
      } else {
         this.webhookStatus = "Configured (not tested)";
         this.isValidWebhook = true;
         if (this.debugMode.get() && this.notifications.get()) {
            this.info("Webhook URL validated: " + url.substring(0, Math.min(50, url.length())) + "...", new Object[0]);
         }
      }
   }

   private void onTestWebhookChanged(Boolean value) {
      if (value && this.enableWebhook.get()) {
         if (this.notifications.get()) {
            this.info("Testing webhook...", new Object[0]);
         }

         this.takeScreenshotAndSend(
            "\ud83e\uddea Enhanced Webhook Test",
            "This is a test message from TunnelBaseFinder v3.0 to verify webhook functionality.\n**Enhanced Features:**\n• Enhanced 3D Lava Detection: Range="
               + this.lavaDetectionRange.get()
               + ", Width="
               + this.lavaDetectionWidth.get()
               + ", Height="
               + this.lavaDetectionHeight.get()
               + "\n• Pearl-Through Feature: "
               + (this.enablePearlThrough.get() ? "Enabled (threshold=" + String.format("%.0f%%", this.emptyAreaThreshold.get() * 100.0) + ")" : "Disabled")
               + "\n• Enhanced Backup System: "
               + (this.breakBlockingStones.get() ? "Stone breaking enabled" : "Basic backup")
               + "\n• Random Avoidance: "
               + (this.randomizeAvoidanceDirection.get() ? "Enabled" : "Disabled")
               + "\n• Pickaxe Type: "
               + this.pickaxeType.get().toString()
               + "\n• Adaptive Smoothing: "
               + (this.adaptiveSmoothing.get() ? "Enabled" : "Disabled")
               + "\n• Player Detection: "
               + (this.enablePlayerDetection.get() ? "Enabled" : "Disabled")
         );
         GlazedScheduler.scheduleSeconds(() -> this.testWebhook.set(false), 1L);
      }
   }

   @EventHandler
   private void onRender3D(Render3DEvent event) {
      if (this.mc.player != null && this.mc.level != null) {
         if (this.renderTargetBlock.get() && this.currentTarget != null) {
            event.renderer.box(this.currentTarget, this.targetBlockColor.get(), this.targetBlockColor.get(), ShapeMode.Both, 0);
         }

         if (this.renderLavaDetection.get() && this.avoidLava.get()) {
            this.renderLavaDetectionArea(event);
         }

         if (this.renderPath.get() && this.startPos != null) {
            BlockPos currentPos = this.mc.player.blockPosition();
            int pathLength = this.infiniteTunnel.get() ? 20 : Math.min(20, this.tunnelLength.get() - this.blocksMined);

            for (int i = 1; i <= pathLength; i++) {
               BlockPos pathBlock = currentPos.relative(this.currentDirection, i);
               if (this.pickaxeType.get() != PremiumTunnelBaseFinder.PickaxeType.AMETHYST) {
                  event.renderer.box(pathBlock, this.pathColor.get(), this.pathColor.get(), ShapeMode.Lines, 0);
                  event.renderer.box(pathBlock.above(), this.pathColor.get(), this.pathColor.get(), ShapeMode.Lines, 0);
               } else {
                  for (int x = -1; x <= 1; x++) {
                     for (int y = 0; y <= 2; y++) {
                        BlockPos renderPos = pathBlock.offset(
                           this.currentDirection != Direction.NORTH && this.currentDirection != Direction.SOUTH ? 0 : x,
                           y,
                           this.currentDirection != Direction.EAST && this.currentDirection != Direction.WEST ? 0 : x
                        );
                        event.renderer.box(renderPos, this.pathColor.get(), this.pathColor.get(), ShapeMode.Lines, 0);
                     }
                  }
               }
            }
         }

         if (this.renderYLevel.get() && this.maintainYLevel.get()) {
            BlockPos playerPos = this.mc.player.blockPosition();

            for (int x = -10; x <= 10; x++) {
               for (int z = -10; z <= 10; z++) {
                  BlockPos yPos = new BlockPos(playerPos.getX() + x, this.startYLevel, playerPos.getZ() + z);
                  if (Math.abs(x) == 10 || Math.abs(z) == 10) {
                     event.renderer.box(yPos, this.yLevelColor.get(), this.yLevelColor.get(), ShapeMode.Lines, 0);
                  }
               }
            }
         }
      }
   }

   private void renderLavaDetectionArea(Render3DEvent event) {
      if (this.mc.player != null) {
         BlockPos playerPos = this.mc.player.blockPosition();
         int scanRange = this.lavaDetectionRange.get();
         int scanWidth = this.lavaDetectionWidth.get();
         int scanHeight = this.lavaDetectionHeight.get();

         for (int distance = 1; distance <= scanRange; distance++) {
            for (int side = -scanWidth; side <= scanWidth; side++) {
               for (int vertical = -scanHeight; vertical <= scanHeight; vertical++) {
                  BlockPos scanPos = this.calculateScanPosition(playerPos, distance, side, vertical);
                  if (Math.abs(side) == scanWidth || Math.abs(vertical) == scanHeight || distance == scanRange) {
                     event.renderer.box(scanPos, this.lavaDetectionColor.get(), this.lavaDetectionColor.get(), ShapeMode.Lines, 0);
                  }
               }
            }
         }

         if (this.detectedLavaPos != null) {
            event.renderer.box(this.detectedLavaPos, new SettingColor(255, 0, 0, 200), new SettingColor(255, 0, 0, 200), ShapeMode.Both, 0);
         }
      }
   }

   @Override
   public String getInfoString() {
      String pickaxeInfo = this.pickaxeType.get() == PremiumTunnelBaseFinder.PickaxeType.AMETHYST ? "á´€á´\u008dá´‡á´›ÊœÊ\u008fÑ•á´›" : "Normal";
      String statusInfo = "";
      if (this.isPearlThroughActive) {
         statusInfo = " | \ud83c\udf1f Pearl-Through (" + this.pearlThroughCooldownTicks / 20 + "s)";
      } else if (this.playerDetected) {
         if (this.isMovingAway) {
            statusInfo = " | \ud83c\udfc3 Moving Away (" + this.moveAwaySteps + "/" + this.moveAwayDistance.get() + ")";
         } else {
            statusInfo = " | \ud83d\udea8 PLAYER DETECTED!";
         }
      } else if (this.isLavaAvoidance) {
         statusInfo = " | \ud83d\udd25 3D Lava Avoid (Phase " + this.lavaAvoidancePhase + ")";
      } else if (this.isBreakingBlockingStones) {
         statusInfo = " | \ud83d\udd28 Breaking Stones";
      } else if (this.isBackingUp) {
         statusInfo = " | â¬…ï¸\u008f Enhanced Backup";
      } else if (this.isAvoiding) {
         statusInfo = " | \ud83d\udd04 Avoiding " + this.dangerType;
      } else if (this.isSmoothLooking) {
         statusInfo = " | ðŸ‘\u0081 Smooth Look";
      } else if (this.emptyAreaDetected && this.enablePearlThrough.get()) {
         statusInfo = " | \ud83d\udd73ï¸\u008f Empty Area (M-Click)";
      }

      String enhancedFeatures = "";
      if (this.avoidLava.get()) {
         enhancedFeatures = enhancedFeatures
            + " | 3D-Lava("
            + this.lavaDetectionRange.get()
            + ":"
            + this.lavaDetectionWidth.get()
            + ":"
            + this.lavaDetectionHeight.get()
            + ")";
      }

      if (this.enablePearlThrough.get()) {
         enhancedFeatures = enhancedFeatures + " | Pearl-Through";
      }

      return "Blocks: "
         + this.blocksMined
         + (this.infiniteTunnel.get() ? "" : "/" + this.tunnelLength.get())
         + " | "
         + pickaxeInfo
         + enhancedFeatures
         + statusInfo;
   }

   public static enum PickaxeType {
      NORMAL("Normal Pickaxe", "Mines 2x2 tunnel"),
      AMETHYST("á´€á´\u008dá´‡á´›ÊœÊ\u008fÑ•á´› á´˜Éªá´„á´‹á´€Ñ…á´‡", "Mines 3x3 area (only target center block)");

      private final String displayName;
      private final String description;

      private PickaxeType(String displayName, String description) {
         this.displayName = displayName;
         this.description = description;
      }

      @Override
      public String toString() {
         return this.displayName;
      }
   }
}
