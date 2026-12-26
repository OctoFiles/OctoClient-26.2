package dev.octoclient.module.render;

import dev.octoclient.module.Module;
import dev.octoclient.module.ModuleCategory;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import java.awt.Color;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Hitbox Plus+ style hitboxes. Replaces the vanilla F3+B hitbox renderer while enabled. */
public class CustomHitboxes extends Module {
   private static CustomHitboxes instance;

   public enum Section {
      PLAYERS, PROJECTILES, HOSTILE, PASSIVE, VEHICLES, OTHER
   }

   private final BooleanSetting showPlayers = new BooleanSetting("Show Players", "Render hitboxes for other players", true);
   private final BooleanSetting showProjectiles = new BooleanSetting("Show Projectiles", "Render hitboxes for arrows, pearls, tridents and more", true);
   private final BooleanSetting showHostileMobs = new BooleanSetting("Show Hostile Mobs", "Render hitboxes for monsters that attack you", true);
   private final BooleanSetting showPassiveMobs = new BooleanSetting("Show Passive Mobs", "Render hitboxes for animals, villagers and neutral mobs", true);
   private final BooleanSetting showVehicles = new BooleanSetting("Show Vehicles", "Render hitboxes for boats and minecarts", true);
   private final BooleanSetting showOtherEntities = new BooleanSetting("Show Other Entities", "Render hitboxes for items, armor stands, displays and the rest", true);

   private final BooleanSetting renderEntities = new BooleanSetting("Players + Projectiles Only", "Hide every other hitbox, keep players and projectiles", false);
   private final BooleanSetting renderOnlyWhenElytraEquipped = new BooleanSetting("Elytra Players Only", "Only show player hitboxes when that player has an Elytra equipped", false);
   private final BooleanSetting onlyHostileMobs = new BooleanSetting("Only Hostile Mobs", "Hide passive and neutral mobs, keep monsters", false);
   private final BooleanSetting noStuckArrows = new BooleanSetting("Hide Stuck Arrows", "Skip hitboxes for arrows that landed and are no longer flying", true);
   private final NumberSetting disableHitboxesAfterBlocks = new NumberSetting("Hide Far Hitboxes", "Hitboxes farther than this many blocks are hidden entirely", 300.0, 1.0, 300.0, 1.0);
   private final BooleanSetting selfHitbox = new BooleanSetting("Self Hitbox", "Render your own hitbox in third person", false);
   private final TextSetting hiddenEntities = new TextSetting("Hidden Entities", "Entity ids to hide, separated by commas (e.g. minecraft:villager, minecraft:item)", "", 512);

   private final BooleanSetting renderHitboxBox = new BooleanSetting("Render Hitbox Box", "Show the hitbox box (players only)", true);
   private final BooleanSetting lookingDirection = new BooleanSetting("Looking Direction Line", "Draw a line showing where each entity is facing", false);
   private final BooleanSetting removeDirectionArrow = new BooleanSetting("Remove Direction Arrow", "Hide the arrow tip and keep only the direction line", true);
   private final BooleanSetting foreheadLine = new BooleanSetting("Forehead Line", "Show the small eye-level line on hitboxes", false);

   private final BooleanSetting hoverColorHitbox = new BooleanSetting("Hover Highlight", "Recolor hitboxes when your crosshair is over a hittable target", true);
   private final BooleanSetting hitColorHitbox = new BooleanSetting("Hurt Highlight", "Flash the hit color after you damage an entity", true);

   private final NumberSetting hitboxWidth = new NumberSetting("Player Hitbox Width", "Line width for player hitboxes", 2.5, 0.1, 20.0, 0.05);
   private final NumberSetting nonPlayerHitboxWidth = new NumberSetting("Non-Player Hitbox Width", "Line width for mobs, animals and other entities", 2.3, 0.1, 20.0, 0.05);
   private final NumberSetting distanceHitboxBlocks = new NumberSetting("Far Player Distance", "Players more than this many blocks away use the far width", 30.0, 1.0, 300.0, 1.0);
   private final NumberSetting distanceHitboxWidth = new NumberSetting("Far Player Hitbox Width", "Line width used for players that are far away", 1.0, 0.1, 20.0, 0.05);

   private final ColorSetting hitboxMainColor = new ColorSetting("Hitbox Main Color", "Main color for regular hitboxes", 0xFFFFFFFF);
   private final BooleanSetting rainbowMain = new BooleanSetting("Rainbow Main", "Rainbow color for the main hitbox color", false);
   private final ColorSetting hoverColor = new ColorSetting("Hover Color", "Shown when your crosshair is over a valid target", 0xFF00FF00);
   private final BooleanSetting rainbowHover = new BooleanSetting("Rainbow Hover", "Rainbow color for the hover color", false);
   private final ColorSetting hitColor = new ColorSetting("Hit Color", "Flashes briefly after you deal real damage", 0xFFFF0000);
   private final BooleanSetting rainbowHit = new BooleanSetting("Rainbow Hit", "Rainbow color for the hit color", false);
   private final ColorSetting hoverColorMobs = new ColorSetting("Hover Color Mobs", "Shown when your crosshair is over a mob or hostile", 0xFFFFA500);
   private final BooleanSetting rainbowHoverMobs = new BooleanSetting("Rainbow Hover Mobs", "Rainbow color for the mob hover color", false);
   private final ColorSetting lookingDirectionColor = new ColorSetting("Looking Direction Color", "Color of the looking direction line", 0xFF0000FF);
   private final BooleanSetting rainbowLooking = new BooleanSetting("Rainbow Looking", "Rainbow color for the looking direction line", false);
   private final ColorSetting foreheadLineColor = new ColorSetting("Forehead Line Color", "Color of the eye-level guide line", 0xFF00FFFF);
   private final BooleanSetting rainbowForehead = new BooleanSetting("Rainbow Forehead", "Rainbow color for the forehead line", false);
   private final ColorSetting projectilesColor = new ColorSetting("Projectiles Color", "Color used for projectile hitboxes only", 0xFF0000FF);
   private final BooleanSetting rainbowProjectiles = new BooleanSetting("Rainbow Projectiles", "Rainbow color for projectile hitboxes", false);
   private final ColorSetting playersColor = new ColorSetting("Player Color", "Color for player hitboxes; -1 shares the main color", -1);
   private final ColorSetting hostileMobsColor = new ColorSetting("Hostile Mobs Color", "Color for hostile mob hitboxes; -1 shares the main color", -1);
   private final ColorSetting passiveMobsColor = new ColorSetting("Passive Mobs Color", "Color for passive mob hitboxes; -1 shares the main color", -1);
   private final ColorSetting vehiclesColor = new ColorSetting("Vehicles Color", "Color for vehicle hitboxes; -1 shares the main color", -1);
   private final ColorSetting otherEntitiesColor = new ColorSetting("Other Entities Color", "Color for other entity hitboxes; -1 shares the main color", -1);

   private final BooleanSetting teamColorEnabled = new BooleanSetting("Show Team Color", "Give the players on your team their own hitbox color", true);
   private final ColorSetting teamColor = new ColorSetting("Teammate Color", "The hitbox color used for your teammates", 0xFF3B82F6);
   private final BooleanSetting rainbowTeam = new BooleanSetting("Rainbow Team", "Rainbow color for your teammates", false);
   private final TextSetting teamPlayers = new TextSetting("Team Players", "Player names on your team, separated by commas", "", 256);
   private final TextSetting rainbowPlayers = new TextSetting("Rainbow Players", "Player names that always get a rainbow hitbox, separated by commas", "", 256);

   public CustomHitboxes() {
      super("Custom Hitboxes", "Hitbox Plus+ style hitboxes: widths, colors, hover and hurt highlight", ModuleCategory.RENDER, 'H');
      this.addSetting(this.showPlayers);
      this.addSetting(this.showProjectiles);
      this.addSetting(this.showHostileMobs);
      this.addSetting(this.showPassiveMobs);
      this.addSetting(this.showVehicles);
      this.addSetting(this.showOtherEntities);
      this.addSetting(this.renderEntities);
      this.addSetting(this.renderOnlyWhenElytraEquipped);
      this.addSetting(this.onlyHostileMobs);
      this.addSetting(this.noStuckArrows);
      this.addSetting(this.disableHitboxesAfterBlocks);
      this.addSetting(this.selfHitbox);
      this.addSetting(this.hiddenEntities);
      this.addSetting(this.renderHitboxBox);
      this.addSetting(this.lookingDirection);
      this.addSetting(this.removeDirectionArrow);
      this.addSetting(this.foreheadLine);
      this.addSetting(this.hoverColorHitbox);
      this.addSetting(this.hitColorHitbox);
      this.addSetting(this.hitboxWidth);
      this.addSetting(this.nonPlayerHitboxWidth);
      this.addSetting(this.distanceHitboxBlocks);
      this.addSetting(this.distanceHitboxWidth);
      this.addSetting(this.hitboxMainColor);
      this.addSetting(this.rainbowMain);
      this.addSetting(this.hoverColor);
      this.addSetting(this.rainbowHover);
      this.addSetting(this.hitColor);
      this.addSetting(this.rainbowHit);
      this.addSetting(this.hoverColorMobs);
      this.addSetting(this.rainbowHoverMobs);
      this.addSetting(this.lookingDirectionColor);
      this.addSetting(this.rainbowLooking);
      this.addSetting(this.foreheadLineColor);
      this.addSetting(this.rainbowForehead);
      this.addSetting(this.projectilesColor);
      this.addSetting(this.rainbowProjectiles);
      this.addSetting(this.playersColor);
      this.addSetting(this.hostileMobsColor);
      this.addSetting(this.passiveMobsColor);
      this.addSetting(this.vehiclesColor);
      this.addSetting(this.otherEntitiesColor);
      this.addSetting(this.teamColorEnabled);
      this.addSetting(this.teamColor);
      this.addSetting(this.rainbowTeam);
      this.addSetting(this.teamPlayers);
      this.addSetting(this.rainbowPlayers);
      instance = this;
      this.setEnabled(true);
   }

   /** Called from the EntityHitboxDebugRenderer mixin. Returns true when the vanilla renderer must be cancelled. */
   public static boolean submitWorldHitboxes(Minecraft client, double camX, double camY, double camZ, Frustum frustum, float tickDelta) {
      CustomHitboxes module = instance;
      if (module == null || !module.isEnabled() || client == null || client.level == null || client.player == null) {
         return false;
      }

      LocalPlayer localPlayer = client.player;
      boolean allowSelf = module.selfHitbox.isEnabled() && client.options != null && !client.options.getCameraType().isFirstPerson();
      Set<String> hidden = parseCsv(module.hiddenEntities.getValue());
      Set<String> rainbowSpecific = parseCsvLower(module.rainbowPlayers.getValue());
      Set<String> teamPlayers = module.teamColorEnabled.isEnabled() ? parseCsvLower(module.teamPlayers.getValue()) : Set.of();
      Set<Entity> hovered = HoverPicker.findAttackTargets(client);
      DrawnHitboxes.beginFrame();
      boolean renderedLocal = false;

      for (Entity entity : client.level.entitiesForRendering()) {
         if (entity == localPlayer) {
            renderedLocal = true;
         }
         if (entity.isInvisible()) {
            continue;
         }
         if (entity != localPlayer && !client.levelExtractor.isEntityVisible(entity, frustum, camX, camY, camZ)) {
            continue;
         }
         if (!module.shouldRenderEntity(entity, localPlayer, frustum, false, allowSelf, hidden)) {
            continue;
         }
         module.emitEntityGizmos(entity, localPlayer, hovered, rainbowSpecific, teamPlayers, tickDelta);
      }

      if (allowSelf && !renderedLocal && !localPlayer.isInvisible() && module.shouldRenderEntity(localPlayer, localPlayer, frustum, true, true, hidden)) {
         module.emitEntityGizmos(localPlayer, localPlayer, hovered, rainbowSpecific, teamPlayers, tickDelta);
      }

      return true;
   }

   public static void recordAttackAttempt(int entityId) {
      HitTracker.recordAttackAttempt(entityId);
   }

   public static Set<Entity> findAttackTargets(Minecraft client) {
      return HoverPicker.findAttackTargets(client);
   }

   private boolean shouldRenderEntity(Entity entity, Player localPlayer, Frustum frustum, boolean bypassFrustum, boolean allowSelf, Set<String> hidden) {
      if (!bypassFrustum && entity != localPlayer && !frustum.isVisible(entity.getBoundingBox())) {
         return false;
      }
      if (entity == localPlayer && !allowSelf) {
         return false;
      }
      if (!this.isShown(entity, hidden)) {
         return false;
      }
      if (this.noStuckArrows.isEnabled() && entity instanceof AbstractArrow arrow && arrow.getDeltaMovement().lengthSqr() == 0.0) {
         return false;
      }
      if (this.renderOnlyWhenElytraEquipped.isEnabled()
         && entity instanceof Player target
         && target != localPlayer
         && !target.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
         return false;
      }
      if (localPlayer != null && entity != localPlayer) {
         double maxDistance = Math.max(1, this.disableHitboxesAfterBlocks.getInt());
         if (localPlayer.distanceToSqr(entity) > maxDistance * maxDistance) {
            return false;
         }
      }
      return true;
   }

   private boolean isShown(Entity entity, Set<String> hidden) {
      Section section = sectionOf(entity);
      if (!this.isSectionShown(section)) {
         return false;
      }
      String id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
      if (hidden.contains(id)) {
         return false;
      }
      if (this.renderEntities.isEnabled() && section != Section.PLAYERS && section != Section.PROJECTILES) {
         return false;
      }
      return !this.onlyHostileMobs.isEnabled() || section != Section.PASSIVE;
   }

   private boolean isSectionShown(Section section) {
      return switch (section) {
         case PLAYERS -> this.showPlayers.isEnabled();
         case PROJECTILES -> this.showProjectiles.isEnabled();
         case HOSTILE -> this.showHostileMobs.isEnabled();
         case PASSIVE -> this.showPassiveMobs.isEnabled();
         case VEHICLES -> this.showVehicles.isEnabled();
         case OTHER -> this.showOtherEntities.isEnabled();
      };
   }

   private static Section sectionOf(Entity entity) {
      if (entity instanceof Player) {
         return Section.PLAYERS;
      }
      if (entity instanceof Projectile) {
         return Section.PROJECTILES;
      }
      if (entity instanceof VehicleEntity) {
         return Section.VEHICLES;
      }
      if (entity instanceof Mob) {
         boolean hostile = entity instanceof Enemy || entity.getType().getCategory() == MobCategory.MONSTER;
         return hostile ? Section.HOSTILE : Section.PASSIVE;
      }
      return Section.OTHER;
   }

   private void emitEntityGizmos(Entity entity, Player localPlayer, Set<Entity> hovered, Set<String> rainbowSpecific, Set<String> teamPlayers, float tickDelta) {
      HitTracker.confirmDamageState(entity);
      DrawnHitboxes.add(entity.getId());
      int resolvedColor = this.resolveColor(entity, hovered, rainbowSpecific, teamPlayers);
      float lineWidth = this.resolveLineWidth(entity, localPlayer);
      int argbColor = withFullAlpha(resolvedColor);
      AABB box = getLerpedBox(entity, tickDelta);
      GizmoStyle style = GizmoStyle.stroke(argbColor, lineWidth);
      boolean isPlayer = entity instanceof Player;
      if (!isPlayer || this.renderHitboxBox.isEnabled()) {
         Gizmos.cuboid(box, style, false);
      }

      if (this.lookingDirection.isEnabled()) {
         int dirColor = this.rainbowLooking.isEnabled() ? rainbow() : this.lookingDirectionColor.getRgb();
         int dirArgb = withFullAlpha(dirColor);
         Vec3 lookVec = entity.getViewVector(tickDelta);
         Vec3 basePos = entity.getPosition(tickDelta);
         Vec3 start = basePos.add(0.0, entity.getEyeHeight(), 0.0);
         Vec3 end = start.add(lookVec.scale(2.0));
         if (!this.removeDirectionArrow.isEnabled()) {
            Gizmos.arrow(start, end, dirArgb, lineWidth);
         } else {
            Gizmos.line(start, end, dirArgb, lineWidth);
         }
      }

      if (this.foreheadLine.isEnabled() && entity instanceof LivingEntity) {
         int foreColor = this.rainbowForehead.isEnabled() ? rainbow() : this.foreheadLineColor.getRgb();
         int foreArgb = withFullAlpha(foreColor);
         Vec3 basePos = entity.getPosition(tickDelta);
         double y = basePos.y + entity.getEyeHeight();
         AABB foreheadBox = new AABB(box.minX, y - 0.01, box.minZ, box.maxX, y + 0.01, box.maxZ);
         Gizmos.cuboid(foreheadBox, GizmoStyle.stroke(foreArgb, lineWidth), false);
      }
   }

   private int resolveColor(Entity entity, Set<Entity> hovered, Set<String> rainbowSpecific, Set<String> teamPlayers) {
      int resolved = this.rainbowMain.isEnabled() ? rainbow() : this.hitboxMainColor.getRgb();
      Section section = sectionOf(entity);
      if (section == Section.PROJECTILES) {
         resolved = this.rainbowProjectiles.isEnabled() ? rainbow() : this.projectilesColor.getRgb();
      } else {
         int sectionColor = this.sectionColor(section);
         if (sectionColor != -1) {
            resolved = sectionColor;
         }
      }
      if (isTeammate(entity, teamPlayers)) {
         resolved = this.rainbowTeam.isEnabled() ? rainbow() : this.teamColor.getRgb();
      }
      if (isRainbowPlayer(entity, rainbowSpecific)) {
         resolved = rainbow();
      }
      if (this.hoverColorHitbox.isEnabled() && hovered.contains(entity)) {
         if (entity instanceof Player) {
            resolved = this.rainbowHover.isEnabled() ? rainbow() : this.hoverColor.getRgb();
         } else if (entity instanceof LivingEntity) {
            resolved = this.rainbowHoverMobs.isEnabled() ? rainbow() : this.hoverColorMobs.getRgb();
         }
      }
      if (this.hitColorHitbox.isEnabled() && entity instanceof Player && HitTracker.wasRecentlyHit(entity.getId())) {
         resolved = this.rainbowHit.isEnabled() ? rainbow() : this.hitColor.getRgb();
      }
      return resolved;
   }

   private int sectionColor(Section section) {
      ColorSetting setting = switch (section) {
         case PLAYERS -> this.playersColor;
         case PROJECTILES -> this.projectilesColor;
         case HOSTILE -> this.hostileMobsColor;
         case PASSIVE -> this.passiveMobsColor;
         case VEHICLES -> this.vehiclesColor;
         case OTHER -> this.otherEntitiesColor;
      };
      Integer value = setting.getValue();
      if (value == null || value == -1) {
         return -1;
      }
      return value & 0xFFFFFF;
   }

   private float resolveLineWidth(Entity entity, Player localPlayer) {
      if (!(entity instanceof Player) || entity == localPlayer || localPlayer == null) {
         return entity instanceof Player ? this.hitboxWidth.getFloat() : this.nonPlayerHitboxWidth.getFloat();
      }
      double threshold = this.distanceHitboxBlocks.getInt();
      if (localPlayer.distanceToSqr(entity) > threshold * threshold) {
         return this.distanceHitboxWidth.getFloat();
      }
      return this.hitboxWidth.getFloat();
   }

   private static boolean isTeammate(Entity entity, Set<String> teamPlayers) {
      if (teamPlayers.isEmpty() || !(entity instanceof Player player)) {
         return false;
      }
      String name = player.getGameProfile().name();
      return name != null && teamPlayers.contains(name.toLowerCase(Locale.ROOT));
   }

   private static boolean isRainbowPlayer(Entity entity, Set<String> rainbowSpecific) {
      if (rainbowSpecific.isEmpty() || !(entity instanceof Player player)) {
         return false;
      }
      String name = player.getGameProfile().name();
      return name != null && !name.isBlank() && rainbowSpecific.contains(name.toLowerCase(Locale.ROOT));
   }

   private static Set<String> parseCsv(String csv) {
      if (csv == null || csv.isBlank()) {
         return Set.of();
      }
      Set<String> out = new HashSet<>();
      for (String part : csv.split(",")) {
         String value = part.trim();
         if (!value.isEmpty()) {
            out.add(value);
         }
      }
      return out;
   }

   private static Set<String> parseCsvLower(String csv) {
      if (csv == null || csv.isBlank()) {
         return Set.of();
      }
      Set<String> out = new HashSet<>();
      for (String part : csv.split(",")) {
         String value = part.trim().toLowerCase(Locale.ROOT);
         if (!value.isEmpty()) {
            out.add(value);
         }
      }
      return out;
   }

   private static AABB getLerpedBox(Entity entity, float tickDelta) {
      AABB base = entity.getBoundingBox();
      Vec3 lerped = entity.getPosition(tickDelta);
      Vec3 delta = lerped.subtract(entity.getX(), entity.getY(), entity.getZ());
      return base.move(delta.x, delta.y, delta.z);
   }

   private static int withFullAlpha(int rgb) {
      return 0xFF000000 | (rgb & 0xFFFFFF);
   }

   private static int rainbow() {
      float hue = (float)(System.currentTimeMillis() % 2000L) / 2000.0f;
      return Color.HSBtoRGB(hue, 1.0f, 1.0f);
   }

   /** Finds the entities under the crosshair that the held weapon can hit right now. */
   private static final class HoverPicker {
      private HoverPicker() {
      }

      static Set<Entity> findAttackTargets(Minecraft client) {
         LocalPlayer player = client.player;
         Entity camera = client.getCameraEntity();
         if (player == null || camera == null || client.level == null || player.isSpectator()) {
            return Set.of();
         }
         ItemStack stack = player.getMainHandItem();
         if (stack.get(DataComponents.PIERCING_WEAPON) != null) {
            AttackRange range = player.getAttackRangeWith(stack);
            var either = ProjectileUtil.getHitEntitiesAlong(player, range, target -> PiercingWeapon.canHitEntity(player, target), ClipContext.Block.COLLIDER);
            if (either.left().isPresent()) {
               return Set.of();
            }
            Collection<EntityHitResult> hits = either.right().orElse(List.of());
            Set<Entity> targets = new HashSet<>();
            for (EntityHitResult hit : hits) {
               targets.add(hit.getEntity());
            }
            return targets;
         }
         HitResult hit = player.raycastHitResult(1.0f, camera);
         if (!(hit instanceof EntityHitResult entityHit)) {
            return Set.of();
         }
         AttackRange range = stack.get(DataComponents.ATTACK_RANGE);
         if (range != null && !range.isInRange(player, hit.getLocation())) {
            return Set.of();
         }
         return Set.of(entityHit.getEntity());
      }
   }

   /** Confirms a real hit when the attacked entity actually took damage shortly after the attack. */
   private static final class HitTracker {
      private static final long ATTACK_CONFIRMATION_WINDOW_MS = 900L;
      private static final long HIT_HIGHLIGHT_DURATION_MS = 1000L;
      private static final long STALE_ENTRY_MS = 5000L;
      private static final Map<Integer, Long> ATTACK_ATTEMPTS = new HashMap<>();
      private static final Map<Integer, Long> CONFIRMED_HITS = new HashMap<>();

      private HitTracker() {
      }

      static void recordAttackAttempt(int entityId) {
         long now = System.currentTimeMillis();
         ATTACK_ATTEMPTS.values().removeIf(time -> now - time > STALE_ENTRY_MS);
         CONFIRMED_HITS.values().removeIf(time -> now - time > STALE_ENTRY_MS);
         ATTACK_ATTEMPTS.put(entityId, now);
      }

      static void confirmDamageState(Entity entity) {
         if (!(entity instanceof LivingEntity living)) {
            return;
         }
         Long attemptTime = ATTACK_ATTEMPTS.get(entity.getId());
         if (attemptTime == null) {
            return;
         }
         long now = System.currentTimeMillis();
         if (now - attemptTime > ATTACK_CONFIRMATION_WINDOW_MS) {
            return;
         }
         if (living.hurtTime > 0) {
            CONFIRMED_HITS.put(entity.getId(), now);
         }
      }

      static boolean wasRecentlyHit(int entityId) {
         Long hitTime = CONFIRMED_HITS.get(entityId);
         return hitTime != null && System.currentTimeMillis() - hitTime <= HIT_HIGHLIGHT_DURATION_MS;
      }
   }

   private static final class DrawnHitboxes {
      private static final Set<Integer> CURRENT = new HashSet<>();
      private static Set<Integer> last = Set.of();

      private DrawnHitboxes() {
      }

      static void beginFrame() {
         last = Set.copyOf(CURRENT);
         CURRENT.clear();
      }

      static void add(int entityId) {
         CURRENT.add(entityId);
      }

      static boolean wasDrawn(int entityId) {
         return last.contains(entityId) || CURRENT.contains(entityId);
      }
   }
}
