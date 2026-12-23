package com.nnpg.glazed.modules.main;

import com.nnpg.glazed.GlazedAddon;
import com.nnpg.glazed.utils.GlazedWebhook;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.ItemListSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringListSetting;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.misc.AutoReconnect;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class SpawnerProtect extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgWhitelist = this.settings.createGroup("Whitelist");
   private final SettingGroup sgWebhook = this.settings.createGroup("Webhook");
   private final Setting<Boolean> webhook = this.sgWebhook
      .add(new BoolSetting.Builder().name("webhook").description("Enable webhook notifications").defaultValue(Boolean.valueOf(false)).build());
   private final Setting<String> webhookUrl = this.sgWebhook
      .add(
         new StringSetting.Builder()
            .name("webhook-url")
            .description("Discord webhook URL for notifications")
            .defaultValue("")
            .visible(this.webhook::get)
            .build()
      );
   private final Setting<Boolean> selfPing = this.sgWebhook
      .add(
         new BoolSetting.Builder()
            .name("self-ping")
            .description("Ping yourself in the webhook message")
            .defaultValue(Boolean.valueOf(false))
            .visible(this.webhook::get)
            .build()
      );
   private final Setting<String> discordId = this.sgWebhook
      .add(
         new StringSetting.Builder()
            .name("discord-id")
            .description("Your Discord user ID for pinging")
            .defaultValue("")
            .visible(() -> this.webhook.get() && this.selfPing.get())
            .build()
      );
   private final Setting<Boolean> notifications = this.sgGeneral
      .add(new BoolSetting.Builder().name("notifications").description("Show chat feedback.").defaultValue(Boolean.valueOf(true)).build());
   private final Setting<Integer> spawnerRange = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("spawner-range")
            .description("Range to check for remaining spawners")
            .defaultValue(Integer.valueOf(16))
            .min(1)
            .max(50)
            .sliderMax(50)
            .build()
      );
   private final Setting<Integer> emergencyDistance = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("emergency-distance")
            .description("Distance in blocks where player triggers immediate disconnect (0 to disable).")
            .defaultValue(Integer.valueOf(7))
            .min(0)
            .max(20)
            .sliderMax(20)
            .build()
      );
   private final Setting<Integer> minDetectionRange = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("min-detection-range")
            .description("Minimum distance to detect a player (ignore players closer than this).")
            .defaultValue(Integer.valueOf(0))
            .min(0)
            .max(50)
            .sliderMax(50)
            .build()
      );
   private final Setting<Integer> maxDetectionRange = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("max-detection-range")
            .description("Maximum distance to detect a player.")
            .defaultValue(Integer.valueOf(50))
            .min(1)
            .max(100)
            .sliderMax(100)
            .build()
      );
   private final Setting<Integer> spawnerCheckDelay = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("spawner-check-delay-ms")
            .description("Delay in milliseconds before confirming all spawners are gone")
            .defaultValue(Integer.valueOf(3000))
            .min(1000)
            .max(10000)
            .sliderMax(10000)
            .build()
      );
   private final Setting<Integer> spawnerTimeout = this.sgGeneral
      .add(
         new IntSetting.Builder()
            .name("spawner-timeout-ms")
            .description("Time in milliseconds before skipping a spawner that can't be mined")
            .defaultValue(Integer.valueOf(4000))
            .min(4000)
            .max(30000)
            .sliderMax(30000)
            .build()
      );
   private final Setting<Boolean> depositToEChest = this.sgGeneral
      .add(
         new BoolSetting.Builder()
            .name("deposit-to-echest")
            .description("Deposit spawners into ender chest after mining.")
            .defaultValue(Boolean.valueOf(true))
            .build()
      );
   private final Setting<Boolean> enableWhitelist = this.sgWhitelist
      .add(
         new BoolSetting.Builder()
            .name("enable-whitelist")
            .description("Enable player whitelist (whitelisted players won't trigger protection)")
            .defaultValue(Boolean.valueOf(false))
            .build()
      );
   private final Setting<List<String>> whitelistPlayers = this.sgWhitelist
      .add(
         new StringListSetting.Builder()
            .name("whitelisted-players")
            .description("List of player names to ignore")
            .defaultValue(new ArrayList<>())
            .visible(this.enableWhitelist::get)
            .build()
      );
   private final Setting<List<Item>> depositBlacklist = this.sgGeneral
      .add(
         new ItemListSetting.Builder()
            .name("deposit-blacklist")
            .description("Items that will never be deposited into the ender chest.")
            .defaultValue(Arrays.asList(Items.ENDER_PEARL, Items.END_CRYSTAL, Items.OBSIDIAN, Items.RESPAWN_ANCHOR, Items.GLOWSTONE, Items.TOTEM_OF_UNDYING))
            .visible(this.depositToEChest::get)
            .build()
      );
   private SpawnerProtect.State currentState = SpawnerProtect.State.IDLE;
   private String detectedPlayer = "";
   private long detectionTime = 0L;
   private boolean spawnersMinedSuccessfully = false;
   private boolean itemsDepositedSuccessfully = false;
   private int tickCounter = 0;
   private int transferDelayCounter = 0;
   private int lastProcessedSlot = -1;
   private boolean sneaking = false;
   private BlockPos currentTarget = null;
   private long noSpawnerStartTime = -1L;
   private long currentTargetStartTime = -1L;
   private BlockPos targetChest = null;
   private int chestOpenAttempts = 0;
   private boolean emergencyDisconnect = false;
   private String emergencyReason = "";
   private Level trackedWorld = null;
   private int worldChangeCount = 0;
   private final int PLAYER_COUNT_THRESHOLD = 3;
   private float targetYaw;
   private float targetPitch;
   private boolean rotating = false;
   private final float ROTATION_SPEED = 8.0F;
   private long respawnWaitStart = -1L;
   private final Set<BlockPos> invalidSpawners = new HashSet<>();

   public SpawnerProtect() {
      super(GlazedAddon.CATEGORY, "spawner-protect", "Breaks spawners and puts them in your inv when a player is detected");
   }

   @Override
   public void onActivate() {
      this.resetState();
      this.configureLegitMining();
      if (this.mc.level != null) {
         this.trackedWorld = this.mc.level;
         this.worldChangeCount = 0;
         if (this.notifications.get()) {
            this.info("SpawnerProtect activated - Monitoring world: " + this.mc.level.dimension().identifier(), new Object[0]);
         }

         if (this.notifications.get()) {
            this.info("Monitoring for players...", new Object[0]);
         }
      }

      if (this.notifications.get()) {
         ChatUtils.warning("Make sure to have an empty inventory with only a silk touch pickaxe and an ender chest nearby!");
      }
   }

   private void resetState() {
      this.currentState = SpawnerProtect.State.IDLE;
      this.detectedPlayer = "";
      this.detectionTime = 0L;
      this.spawnersMinedSuccessfully = false;
      this.itemsDepositedSuccessfully = false;
      this.tickCounter = 0;
      this.transferDelayCounter = 0;
      this.lastProcessedSlot = -1;
      this.sneaking = false;
      this.currentTarget = null;
      this.noSpawnerStartTime = -1L;
      this.currentTargetStartTime = -1L;
      this.targetChest = null;
      this.chestOpenAttempts = 0;
      this.emergencyDisconnect = false;
      this.emergencyReason = "";
      this.invalidSpawners.clear();
      this.rotating = false;
   }

   private void configureLegitMining() {
      if (this.notifications.get()) {
         this.info("Manual mining mode activated", new Object[0]);
      }
   }

   private void disableAutoReconnectIfEnabled() {
      Module autoReconnect = Modules.get().get(AutoReconnect.class);
      if (autoReconnect != null && autoReconnect.isActive()) {
         autoReconnect.toggle();
         if (this.notifications.get()) {
            this.info("AutoReconnect disabled due to player detection", new Object[0]);
         }
      }
   }

   @EventHandler
   private void onTick(TickEvent.Pre event) {
      if (this.mc.player != null && this.mc.level != null) {
         if (this.rotating) {
            float yaw = this.mc.player.getYRot();
            float pitch = this.mc.player.getXRot();
            float yawDiff = this.wrapDegrees(this.targetYaw - yaw);
            float pitchDiff = this.targetPitch - pitch;
            float newYaw = yaw + Math.signum(yawDiff) * Math.min(Math.abs(yawDiff), 8.0F);
            float newPitch = pitch + Math.signum(pitchDiff) * Math.min(Math.abs(pitchDiff), 8.0F);
            this.mc.player.setYRot(newYaw);
            this.mc.player.setXRot(newPitch);
            if (Math.abs(yawDiff) < 1.0F && Math.abs(pitchDiff) < 1.0F) {
               this.rotating = false;
            }
         }

         if (this.currentState == SpawnerProtect.State.GOING_TO_SPAWNERS) {
            this.mc.options.keyShift.setDown(true);
         } else {
            this.mc.options.keyShift.setDown(this.mc.options.keyShift.isDown());
         }

         this.tickCounter++;
         if (this.mc.level != this.trackedWorld) {
            this.handleWorldChange();
         } else if (this.currentState != SpawnerProtect.State.WORLD_CHANGED_ONCE) {
            if (this.currentState == SpawnerProtect.State.WORLD_CHANGED_TWICE) {
               this.currentState = SpawnerProtect.State.IDLE;
               if (this.notifications.get()) {
                  this.info("Returned to spawner world - resuming player monitoring", new Object[0]);
               }
            }

            if (!this.checkEmergencyDisconnect()) {
               if (this.transferDelayCounter > 0) {
                  this.transferDelayCounter--;
               } else {
                  switch (this.currentState) {
                     case IDLE:
                        this.checkForPlayers();
                        break;
                     case GOING_TO_SPAWNERS:
                        this.handleGoingToSpawners();
                        break;
                     case GOING_TO_CHEST:
                        this.handleGoingToChest();
                        break;
                     case OPENING_CHEST:
                        this.handleOpeningChest();
                        break;
                     case DEPOSITING_ITEMS:
                        this.handleDepositingItems();
                        break;
                     case DISCONNECTING:
                        this.handleDisconnecting();
                     case WORLD_CHANGED_ONCE:
                     case WORLD_CHANGED_TWICE:
                  }
               }
            }
         }
      }
   }

   private void handleWorldChange() {
      this.worldChangeCount++;
      this.trackedWorld = this.mc.level;
      if (this.worldChangeCount == 1) {
         this.currentState = SpawnerProtect.State.WORLD_CHANGED_ONCE;
         if (this.notifications.get()) {
            this.info("World changed (TP to spawn) - pausing player detection until return", new Object[0]);
         }
      } else if (this.worldChangeCount == 2) {
         this.currentState = SpawnerProtect.State.WORLD_CHANGED_TWICE;
         this.worldChangeCount = 0;
         if (this.notifications.get()) {
            this.info("World changed (back to spawners) - will resume monitoring", new Object[0]);
         }
      }
   }

   private float wrapDegrees(float value) {
      value %= 360.0F;
      if (value >= 180.0F) {
         value -= 360.0F;
      }

      if (value < -180.0F) {
         value += 360.0F;
      }

      return value;
   }

   private boolean checkEmergencyDisconnect() {
      if (this.emergencyDistance.get() <= 0) {
         return false;
      } else {
         long otherPlayers = this.mc.level.players().stream().filter(p -> p != this.mc.player).count();
         if (otherPlayers >= 3L) {
            return false;
         } else {
            for (Player player : this.mc.level.players()) {
               if (player != this.mc.player && player != null && player instanceof AbstractClientPlayer) {
                  String playerName = player.getName().getString();
                  if (!this.isPlayerWhitelisted(playerName)) {
                     double distance = (double)this.mc.player.distanceTo(player);
                     if (distance <= (double)this.emergencyDistance.get().intValue()) {
                        if (this.notifications.get()) {
                           this.info("EMERGENCY: Player " + playerName + " came too close (" + String.format("%.1f", distance) + " blocks)!", new Object[0]);
                        }

                        this.emergencyDisconnect = true;
                        this.emergencyReason = "User " + playerName + " came too close";
                        this.toggle();
                        if (this.mc.level != null) {
                           this.mc.level.disconnect(Component.literal(""));
                        }

                        this.detectedPlayer = playerName;
                        this.detectionTime = System.currentTimeMillis();
                        this.disableAutoReconnectIfEnabled();
                        this.currentState = SpawnerProtect.State.DISCONNECTING;
                        return true;
                     }
                  }
               }
            }

            return false;
         }
      }
   }

   private void checkForPlayers() {
      long otherPlayers = this.mc.level.players().stream().filter(p -> p != this.mc.player).count();
      if (otherPlayers < 3L) {
         for (Player player : this.mc.level.players()) {
            if (player != this.mc.player && player != null && player instanceof AbstractClientPlayer) {
               double distance = (double)this.mc.player.distanceTo(player);
               if (!(distance < (double)this.minDetectionRange.get().intValue()) && !(distance > (double)this.maxDetectionRange.get().intValue())) {
                  String playerName = player.getName().getString();
                  if (!this.isPlayerWhitelisted(playerName)) {
                     this.detectedPlayer = playerName;
                     this.detectionTime = System.currentTimeMillis();
                     if (this.notifications.get()) {
                        this.info("SpawnerProtect: Player detected at " + String.format("%.1f", distance) + " blocks - " + this.detectedPlayer, new Object[0]);
                     }

                     this.disableAutoReconnectIfEnabled();
                     this.currentState = SpawnerProtect.State.GOING_TO_SPAWNERS;
                     if (this.notifications.get()) {
                        this.info("Player detected! Starting protection sequence...", new Object[0]);
                     }
                     break;
                  }
               }
            }
         }
      }
   }

   private boolean isPlayerWhitelisted(String playerName) {
      AdminList adminList = Modules.get().get(AdminList.class);
      if (adminList != null && adminList.isActive() && adminList.isAdmin(playerName)) {
         return true;
      } else {
         return this.enableWhitelist.get() && !this.whitelistPlayers.get().isEmpty()
            ? this.whitelistPlayers.get().stream().anyMatch(whitelistedName -> whitelistedName.equalsIgnoreCase(playerName))
            : false;
      }
   }

   private FindItemResult findSilkTouchPickaxe() {
      return InvUtils.find(stack -> {
         if (!stack.is(ItemTags.PICKAXES)) {
            return false;
         } else {
            ItemEnchantments enchantments = stack.getEnchantments();

            for (Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
               if (((Holder)entry.getKey()).is(Enchantments.SILK_TOUCH)) {
                  return true;
               }
            }

            return false;
         }
      });
   }

   private void handleGoingToSpawners() {
      this.mc.options.keyShift.setDown(true);
      if (this.currentTarget != null && this.mc.level.getBlockState(this.currentTarget).getBlock() != Blocks.SPAWNER) {
         this.currentTarget = null;
         this.currentTargetStartTime = -1L;
         this.stopBreaking();
         this.noSpawnerStartTime = -1L;
      } else {
         if (this.currentTarget == null) {
            this.currentTarget = this.findNearestSpawner();
            if (this.currentTarget == null) {
               if (this.noSpawnerStartTime == -1L) {
                  this.noSpawnerStartTime = System.currentTimeMillis();
                  if (this.notifications.get()) {
                     this.info("No spawners found, waiting " + this.spawnerCheckDelay.get() + "ms to confirm...", new Object[0]);
                  }

                  return;
               }

               long elapsed = System.currentTimeMillis() - this.noSpawnerStartTime;
               if (elapsed < (long)this.spawnerCheckDelay.get().intValue()) {
                  return;
               }

               this.invalidSpawners.clear();
               this.stopBreaking();
               this.currentState = SpawnerProtect.State.GOING_TO_CHEST;
               this.noSpawnerStartTime = -1L;
               if (this.notifications.get()) {
                  this.info("No more spawners in range after delay, moving to ender chest...", new Object[0]);
               }

               return;
            }

            this.currentTargetStartTime = System.currentTimeMillis();
            if (this.notifications.get()) {
               this.info(
                  "Found spawner at "
                     + this.currentTarget
                     + ", distance: "
                     + String.format(
                        "%.1f", Math.sqrt(this.currentTarget.distToLowCornerSqr(this.mc.player.getX(), this.mc.player.getY(), this.mc.player.getZ()))
                     ),
                  new Object[0]
               );
            }
         }

         this.noSpawnerStartTime = -1L;
         if (this.currentTargetStartTime != -1L) {
            long timeTrying = System.currentTimeMillis() - this.currentTargetStartTime;
            if (timeTrying > (long)this.spawnerTimeout.get().intValue()) {
               if (this.notifications.get()) {
                  this.info("Timeout mining spawner at " + this.currentTarget + " after " + this.spawnerTimeout.get() + "ms, skipping...", new Object[0]);
               }

               this.invalidSpawners.add(this.currentTarget);
               this.currentTarget = null;
               this.currentTargetStartTime = -1L;
               this.stopBreaking();
               return;
            }
         }

         Direction side = this.getExposedFaceSide(this.currentTarget);
         this.lookAtBlock(this.currentTarget, side);
         if (this.mc.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(this.currentTarget)) {
            FindItemResult pickaxe = this.findSilkTouchPickaxe();
            if (!pickaxe.found()) {
               this.stopBreaking();
               this.currentState = SpawnerProtect.State.GOING_TO_CHEST;
               if (this.notifications.get()) {
                  this.info("No silk touch pickaxe found, moving to ender chest...", new Object[0]);
               }

               return;
            }

            InvUtils.swap(pickaxe.slot(), true);
            this.mc.options.keyAttack.setDown(true);
            this.mc.gameMode.continueDestroyBlock(this.currentTarget, hit.getDirection());
         }
      }
   }

   private BlockPos findNearestSpawner() {
      BlockPos playerPos = this.mc.player.blockPosition();
      BlockPos nearest = null;
      double nearestDistance = Double.MAX_VALUE;
      double maxDistanceSq = (double)(this.spawnerRange.get() * this.spawnerRange.get());

      for (BlockPos pos : BlockPos.betweenClosed(
         playerPos.offset(-this.spawnerRange.get(), -this.spawnerRange.get(), -this.spawnerRange.get()),
         playerPos.offset(this.spawnerRange.get(), this.spawnerRange.get(), this.spawnerRange.get())
      )) {
         if (this.mc.level.getBlockState(pos).getBlock() == Blocks.SPAWNER && !this.invalidSpawners.contains(pos)) {
            double distanceSq = pos.distToLowCornerSqr(this.mc.player.getX(), this.mc.player.getY(), this.mc.player.getZ());
            if (!(distanceSq > maxDistanceSq) && distanceSq < nearestDistance) {
               nearestDistance = distanceSq;
               nearest = pos.immutable();
            }
         }
      }

      return nearest;
   }

   private boolean hasLineOfSight(BlockPos pos, Direction side) {
      Vec3 eyePos = this.mc.player.getEyePosition();
      Vec3 targetPos = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(side.getUnitVec3i()).scale(0.5));
      BlockHitResult result = this.mc.level.clip(new ClipContext(eyePos, targetPos, Block.COLLIDER, Fluid.NONE, this.mc.player));
      if (result == null) {
         return true;
      } else if (result.getType() == Type.BLOCK && result.getBlockPos().equals(pos)) {
         return true;
      } else {
         if (result.getType() == Type.BLOCK) {
            BlockPos hitPos = result.getBlockPos();
            if (this.mc.level.getBlockState(hitPos).isAir()) {
               return true;
            }

            if (!this.mc.level.getBlockState(hitPos).isCollisionShapeFullBlock(this.mc.level, hitPos)) {
               return true;
            }

            if (hitPos.equals(this.mc.player.blockPosition()) || hitPos.equals(this.mc.player.blockPosition().below())) {
               return true;
            }
         }

         return false;
      }
   }

   private void lookAtBlock(BlockPos pos) {
      this.lookAtBlock(pos, Direction.UP);
   }

   private void lookAtBlock(BlockPos pos, Direction side) {
      Vec3 targetPos = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(side.getUnitVec3i()).scale(0.5));
      Vec3 playerPos = this.mc.player.getEyePosition();
      Vec3 dir = targetPos.subtract(playerPos).normalize();
      this.targetYaw = (float)Math.toDegrees(Math.atan2(-dir.x, dir.z));
      this.targetPitch = (float)Math.toDegrees(-Math.asin(dir.y));
      this.rotating = true;
   }

   private Direction getExposedFaceSide(BlockPos pos) {
      BlockPos playerBlockPos = this.mc.player.blockPosition();
      if (pos.equals(playerBlockPos.below())) {
      }

      for (Direction side : Direction.values()) {
         BlockPos neighbor = pos.relative(side);
         if (this.mc.level.getBlockState(neighbor).isAir() || !this.mc.level.getBlockState(neighbor).isCollisionShapeFullBlock(this.mc.level, neighbor)) {
            return side;
         }
      }

      return Direction.UP;
   }

   private void stopBreaking() {
      this.mc.options.keyAttack.setDown(false);
   }

   private void handleGoingToChest() {
      if (!this.depositToEChest.get()) {
         this.currentState = SpawnerProtect.State.DISCONNECTING;
         if (this.notifications.get()) {
            this.info("Deposit to ender chest disabled, disconnecting...", new Object[0]);
         }
      } else {
         if (this.targetChest == null) {
            this.targetChest = this.findNearestEnderChest();
            if (this.targetChest == null) {
               if (this.notifications.get()) {
                  this.info("No ender chest found nearby!", new Object[0]);
               }

               this.currentState = SpawnerProtect.State.DISCONNECTING;
               return;
            }

            if (this.notifications.get()) {
               this.info("Found ender chest at " + this.targetChest, new Object[0]);
            }
         }

         this.moveTowardsBlock(this.targetChest);
         if (this.mc.player.blockPosition().distSqr(this.targetChest) <= 9.0) {
            this.currentState = SpawnerProtect.State.OPENING_CHEST;
            this.chestOpenAttempts = 0;
            if (this.notifications.get()) {
               this.info("Reached ender chest. Attempting to open...", new Object[0]);
            }
         }

         if (this.tickCounter > 600) {
            if (this.notifications.get()) {
               ChatUtils.error("Timed out trying to reach ender chest!");
            }

            this.currentState = SpawnerProtect.State.DISCONNECTING;
         }
      }
   }

   private BlockPos findNearestEnderChest() {
      BlockPos playerPos = this.mc.player.blockPosition();
      BlockPos nearestChest = null;
      double nearestDistance = Double.MAX_VALUE;

      for (BlockPos pos : BlockPos.betweenClosed(playerPos.offset(-16, -8, -16), playerPos.offset(16, 8, 16))) {
         if (this.mc.level.getBlockState(pos).getBlock() == Blocks.ENDER_CHEST) {
            double distance = pos.distToLowCornerSqr(this.mc.player.getX(), this.mc.player.getY(), this.mc.player.getZ());
            if (distance < nearestDistance) {
               nearestDistance = distance;
               nearestChest = pos.immutable();
            }
         }
      }

      return nearestChest;
   }

   private void moveTowardsBlock(BlockPos target) {
      Vec3 playerPos = new Vec3(this.mc.player.getX(), this.mc.player.getY(), this.mc.player.getZ());
      Vec3 targetPos = Vec3.atCenterOf(target);
      Vec3 direction = targetPos.subtract(playerPos).normalize();
      double yaw = Math.toDegrees(Math.atan2(-direction.x, direction.z));
      this.mc.player.setYRot((float)yaw);
      KeyMapping.set(this.mc.options.keyUp.getDefaultKey(), true);
   }

   private void handleOpeningChest() {
      if (this.targetChest == null) {
         this.currentState = SpawnerProtect.State.GOING_TO_CHEST;
      } else {
         if (this.sneaking) {
         }

         this.mc.options.keyShift.setDown(false);
         KeyMapping.set(this.mc.options.keyUp.getDefaultKey(), false);
         KeyMapping.set(this.mc.options.keyJump.getDefaultKey(), true);
         if (this.chestOpenAttempts < 20) {
            this.lookAtBlock(this.targetChest);
         }

         if (this.chestOpenAttempts % 5 == 0 && this.mc.gameMode != null && this.mc.player != null) {
            this.mc
               .gameMode
               .useItemOn(
                  this.mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(this.targetChest), Direction.UP, this.targetChest, false)
               );
            if (this.notifications.get()) {
               this.info("Right-clicking ender chest... (attempt " + (this.chestOpenAttempts / 5 + 1) + ")", new Object[0]);
            }
         }

         this.chestOpenAttempts++;
         if (this.mc.player.containerMenu instanceof ChestMenu) {
            KeyMapping.set(this.mc.options.keyJump.getDefaultKey(), false);
            this.currentState = SpawnerProtect.State.DEPOSITING_ITEMS;
            this.lastProcessedSlot = -1;
            this.tickCounter = 0;
            if (this.notifications.get()) {
               this.info("Ender chest opened successfully! Made by GLZD ", new Object[0]);
            }
         }

         if (this.chestOpenAttempts > 200) {
            KeyMapping.set(this.mc.options.keyJump.getDefaultKey(), false);
            if (this.notifications.get()) {
               ChatUtils.error("Failed to open ender chest after multiple attempts!");
            }

            this.currentState = SpawnerProtect.State.DISCONNECTING;
         }
      }
   }

   private void handleDepositingItems() {
      if (!this.depositToEChest.get()) {
         this.currentState = SpawnerProtect.State.DISCONNECTING;
         if (this.notifications.get()) {
            this.info("Deposit to ender chest disabled, skipping deposit.", new Object[0]);
         }
      } else {
         this.mc.options.keyShift.setDown(false);
         if (this.mc.player.containerMenu instanceof ChestMenu handler) {
            if (!this.hasItemsToDeposit()) {
               this.itemsDepositedSuccessfully = true;
               if (this.notifications.get()) {
                  this.info("All items deposited successfully!", new Object[0]);
               }

               this.mc.player.closeContainer();
               this.transferDelayCounter = 10;
               this.currentState = SpawnerProtect.State.DISCONNECTING;
               return;
            }

            this.transferItemsToChest(handler);
         } else {
            this.currentState = SpawnerProtect.State.OPENING_CHEST;
            this.chestOpenAttempts = 0;
         }

         if (this.tickCounter > 900) {
            if (this.notifications.get()) {
               ChatUtils.error("Timed out depositing items!");
            }

            this.currentState = SpawnerProtect.State.DISCONNECTING;
         }
      }
   }

   private boolean isVitalItem(ItemStack stack) {
      if (stack.isEmpty() || stack.getItem() == Items.AIR) {
         return true;
      } else {
         return this.depositBlacklist.get().contains(stack.getItem()) ? true : stack.getItem() == Items.ENDER_CHEST;
      }
   }

   private boolean hasItemsToDeposit() {
      for (int i = 0; i < 36; i++) {
         ItemStack stack = this.mc.player.getInventory().getItem(i);
         if (!stack.isEmpty() && !this.isVitalItem(stack)) {
            return true;
         }
      }

      return false;
   }

   private void transferItemsToChest(ChestMenu handler) {
      int totalSlots = handler.slots.size();
      int chestSlots = totalSlots - 36;
      int playerInventoryStart = chestSlots;
      if (this.isChestFull(handler, chestSlots)) {
         if (this.notifications.get()) {
            this.error("Ender chest is full! Disconnecting for safety.", new Object[0]);
         }

         this.currentState = SpawnerProtect.State.DISCONNECTING;
      } else {
         for (int i = 0; i < 36; i++) {
            int slotId = playerInventoryStart + i;
            ItemStack stack = handler.getSlot(slotId).getItem();
            if (!stack.isEmpty() && stack.getItem() == Items.SPAWNER) {
               this.depositSlot(handler, slotId, stack);
               return;
            }
         }

         for (int ix = 0; ix < 36; ix++) {
            int slotId = playerInventoryStart + ix;
            ItemStack stack = handler.getSlot(slotId).getItem();
            if (!stack.isEmpty() && !this.isVitalItem(stack)) {
               this.depositSlot(handler, slotId, stack);
               return;
            }
         }

         if (this.lastProcessedSlot >= playerInventoryStart) {
            this.lastProcessedSlot = playerInventoryStart - 1;
            this.transferDelayCounter = 3;
         }
      }
   }

   private void depositSlot(ChestMenu handler, int slotId, ItemStack stack) {
      if (this.notifications.get()) {
         this.info("Transferring item from slot " + slotId + ": " + stack.getItem().toString(), new Object[0]);
      }

      if (this.mc.gameMode != null) {
         this.mc.gameMode.handleContainerInput(handler.containerId, slotId, 0, ContainerInput.QUICK_MOVE, this.mc.player);
      }

      this.lastProcessedSlot = slotId;
      this.transferDelayCounter = 2;
   }

   private boolean isChestFull(ChestMenu handler, int chestSlots) {
      for (int i = 0; i < chestSlots; i++) {
         if (handler.getSlot(i).getItem().isEmpty()) {
            return false;
         }
      }

      return true;
   }

   private void handleDisconnecting() {
      KeyMapping.set(this.mc.options.keyUp.getDefaultKey(), false);
      KeyMapping.set(this.mc.options.keyJump.getDefaultKey(), false);
      this.sendWebhookNotification();
      if (this.emergencyDisconnect) {
         if (this.notifications.get()) {
            this.info("SpawnerProtect: " + this.emergencyReason + ". Successfully disconnected.", new Object[0]);
         }
      } else if (this.notifications.get()) {
         this.info("SpawnerProtect: " + this.detectedPlayer + " detected. Successfully disconnected.", new Object[0]);
      }

      if (this.mc.level != null) {
         this.mc.level.disconnect(Component.literal(""));
      }

      if (this.notifications.get()) {
         this.info("Disconnected due to player detection.", new Object[0]);
      }

      this.toggle();
   }

   private void sendWebhookNotification() {
      if (this.webhook.get() && this.webhookUrl.get() != null && !this.webhookUrl.get().trim().isEmpty()) {
         long discordTimestamp = this.detectionTime / 1000L;
         GlazedWebhook.to(this.webhookUrl.get())
            .username("Glazed Webhook")
            .ping(this.selfPing.get() ? this.discordId.get() : null)
            .title(this.emergencyDisconnect ? "SpawnerProtect Emergency Alert" : "SpawnerProtect Alert")
            .description(this.buildDescription(discordTimestamp))
            .color(this.emergencyDisconnect ? 16711680 : 16766720)
            .onError(message -> {
               if (this.notifications.get()) {
                  this.error("Failed to send webhook notification: " + message, new Object[0]);
               }
            })
            .send();
      } else {
         if (this.notifications.get()) {
            this.info("Webhook disabled or URL not configured.", new Object[0]);
         }
      }
   }

   private String buildDescription(long discordTimestamp) {
      return this.emergencyDisconnect
         ? String.format(
            "**Player Detected:** %s\n**Detection Time:** <t:%d:R>\n**Reason:** %s\n**Disconnected:** Yes",
            this.detectedPlayer,
            discordTimestamp,
            this.emergencyReason
         )
         : String.format(
            "**Player Detected:** %s\n**Detection Time:** <t:%d:R>\n**Spawners Mined:** %s\n**Items Deposited:** %s\n**Disconnected:** Yes",
            this.detectedPlayer,
            discordTimestamp,
            this.spawnersMinedSuccessfully ? "✅ Success" : "❌ Failed",
            this.itemsDepositedSuccessfully ? "✅ Success" : "❌ Failed"
         );
   }

   @Override
   public void onDeactivate() {
      this.stopBreaking();
      KeyMapping.set(this.mc.options.keyUp.getDefaultKey(), false);
      KeyMapping.set(this.mc.options.keyJump.getDefaultKey(), false);
   }

   private static enum State {
      IDLE,
      GOING_TO_SPAWNERS,
      GOING_TO_CHEST,
      OPENING_CHEST,
      DEPOSITING_ITEMS,
      DISCONNECTING,
      WORLD_CHANGED_ONCE,
      WORLD_CHANGED_TWICE;
   }
}
