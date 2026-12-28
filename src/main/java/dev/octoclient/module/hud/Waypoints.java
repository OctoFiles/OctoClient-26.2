package dev.octoclient.module.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import dev.octoclient.config.ConfigManager;
import dev.octoclient.module.Module;
import dev.octoclient.module.setting.ActionSetting;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.KeybindSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.module.setting.TextSetting;
import dev.octoclient.ui.WaypointScreen;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo.Style;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class Waypoints extends HudModule implements Module.Tickable, Module.WorldRenderable {
   private static final double BEAM_HEIGHT = 2.5;
   private final KeybindSetting createKey = new KeybindSetting("Create Waypoint Key", "Create a waypoint at your current position", 0);
   private final ActionSetting openButton = new ActionSetting(
      "Open Waypoints",
      "Manage saved waypoints",
      "Open List",
      () -> Minecraft.getInstance().setScreenAndShow(new WaypointScreen(Minecraft.getInstance().gui.screen(), this))
   );
   private final BooleanSetting autoOnDeath = new BooleanSetting("Switch to Auto on Death", "Create and select a deathpoint after dying", true);
   private final BooleanSetting deathpoints = new BooleanSetting("Deathpoints", "Automatically save death locations", true);
   private final BooleanSetting oldDeathpoints = new BooleanSetting("Old Deathpoints", "Keep and display deathpoints from earlier sessions", true);
   private final BooleanSetting deleteReached = new BooleanSetting("Delete Reached Deathpoints", "Delete a deathpoint within two blocks", false);
   private final TextSetting worlds = new TextSetting("Worlds", "Filter waypoints by dimension; blank shows all", "", 128);
   private final BooleanSetting showInWorld = new BooleanSetting("World Markers", "Draw saved waypoints in the world", true);
   private final NumberSetting worldDistance = new NumberSetting("Marker Distance", "Hide world markers farther away than this", 256.0, 16.0, 2048.0, 16.0);
   private final ColorSetting waypointColor = new ColorSetting("Waypoint Color", "Marker color of a normal waypoint", -9053953);
   private final ColorSetting deathColor = new ColorSetting("Death Color", "Marker color of a deathpoint", -34953);
   private final TextSetting waypointName = new TextSetting("Waypoint Name", "Name used by the Create button and key", "Waypoint", 32);
   private final ActionSetting createButton = new ActionSetting("Create", "Save a waypoint at your current position", "+ Create", this::createWaypoint);
   private final List<Waypoints.Entry> entries = new ArrayList<>();
   private int nextId = 1;
   private int targetId = -1;
   private boolean createKeyWasDown;
   private boolean wasAlive = true;
   private final long sessionStartedAt = System.currentTimeMillis();

   public Waypoints() {
      super("Waypoints", "Save and navigate to locations in each world", 'W');
      this.addSetting(this.createKey);
      this.addSetting(this.openButton);
      this.addSetting(this.autoOnDeath);
      this.addSetting(this.deathpoints);
      this.addSetting(this.oldDeathpoints);
      this.addSetting(this.deleteReached);
      this.addSetting(this.worlds);
      this.addSetting(this.showInWorld);
      this.addSetting(this.worldDistance);
      this.addSetting(this.waypointColor);
      this.addSetting(this.deathColor);
      this.addSetting(this.waypointName);
      this.addSetting(this.createButton);
      this.x = 8.0F;
      this.y = 235.0F;
   }

   @Override
   public void onTick(Minecraft client) {
      boolean canInput = client.player != null && client.level != null && client.gui.screen() == null;
      int key = this.createKey.getKeyCode();
      boolean down = canInput && key != 0 && InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key);
      if (down && !this.createKeyWasDown) {
         this.createWaypoint();
      }

      this.createKeyWasDown = down;
      boolean alive = client.player != null && !client.player.isDeadOrDying();
      if (this.wasAlive && !alive && this.deathpoints.isEnabled() && client.player != null) {
         Waypoints.Entry death = this.add(this.waypointName.getValue() + " Death", client, true);
         if (this.autoOnDeath.isEnabled()) {
            this.targetId = death.id();
            ConfigManager.save();
         }
      }

      this.wasAlive = alive;
      if (this.deleteReached.isEnabled() && client.player != null) {
         Waypoints.Entry target = this.target();
         if (target != null && target.deathpoint() && client.player.distanceToSqr(target.x(), target.y(), target.z()) <= 4.0) {
            this.remove(target.id());
         }
      }
   }

   private void createWaypoint() {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && client.level != null) {
         this.add(this.waypointName.getValue(), client, false);
      }
   }

   private Waypoints.Entry add(String name, Minecraft client, boolean deathpoint) {
      Waypoints.Entry entry = new Waypoints.Entry(
         this.nextId++,
         name.isBlank() ? "Waypoint" : name,
         client.level.dimension().identifier().toString(),
         client.player.getX(),
         client.player.getY(),
         client.player.getZ(),
         deathpoint,
         System.currentTimeMillis()
      );
      this.entries.add(entry);
      ConfigManager.save();
      return entry;
   }

   private boolean shows(Waypoints.Entry entry) {
      return this.oldDeathpoints.isEnabled() || !entry.deathpoint() || entry.createdAt() >= this.sessionStartedAt;
   }

   public List<Waypoints.Entry> entries() {
      String worldFilter = this.worlds.getValue().trim().toLowerCase(Locale.ROOT);
      return this.entries
         .stream()
         .filter(this::shows)
         .filter(entry -> worldFilter.isEmpty() || entry.world().toLowerCase(Locale.ROOT).contains(worldFilter))
         .toList();
   }

   public Waypoints.Entry target() {
      return this.entries.stream().filter(entry -> entry.id() == this.targetId).findFirst().orElse(null);
   }

   public void select(int id) {
      if (this.entries.stream().anyMatch(entry -> entry.id() == id)) {
         this.targetId = id;
         ConfigManager.save();
      }
   }

   public void remove(int id) {
      if (this.entries.removeIf(entry -> entry.id() == id)) {
         if (this.targetId == id) {
            this.targetId = -1;
         }

         ConfigManager.save();
      }
   }

   public JsonArray saveEntries() {
      JsonArray array = new JsonArray();

      for (Waypoints.Entry entry : this.entries) {
         JsonObject object = new JsonObject();
         object.addProperty("id", entry.id());
         object.addProperty("name", entry.name());
         object.addProperty("world", entry.world());
         object.addProperty("x", entry.x());
         object.addProperty("y", entry.y());
         object.addProperty("z", entry.z());
         object.addProperty("deathpoint", entry.deathpoint());
         object.addProperty("createdAt", entry.createdAt());
         object.addProperty("target", entry.id() == this.targetId);
         array.add(object);
      }

      return array;
   }

   public void loadEntries(JsonArray array) {
      this.entries.clear();
      this.nextId = 1;
      this.targetId = -1;

      for (JsonElement element : array) {
         JsonObject object = element.getAsJsonObject();
         Waypoints.Entry entry = new Waypoints.Entry(
            object.get("id").getAsInt(),
            object.get("name").getAsString(),
            object.get("world").getAsString(),
            object.get("x").getAsDouble(),
            object.get("y").getAsDouble(),
            object.get("z").getAsDouble(),
            object.has("deathpoint") && object.get("deathpoint").getAsBoolean(),
            object.has("createdAt") ? object.get("createdAt").getAsLong() : 0L
         );
         this.entries.add(entry);
         this.nextId = Math.max(this.nextId, entry.id() + 1);
         if (object.has("target") && object.get("target").getAsBoolean()) {
            this.targetId = entry.id();
         }
      }
   }

   @Override
   public void onRenderWorld(Minecraft client) {
      if (this.showInWorld.isEnabled() && client.level != null && client.player != null) {
         String dimension = client.level.dimension().identifier().toString();
         double limit = (double)this.worldDistance.getFloat();

         for (Waypoints.Entry entry : this.entries) {
            if (this.shows(entry) && entry.world().equals(dimension)) {
               double distance = Math.sqrt(client.player.distanceToSqr(entry.x(), entry.y(), entry.z()));
               if (!(distance > limit)) {
                  boolean focused = entry.id() == this.targetId;
                  int color = entry.deathpoint() ? this.deathColor.getValue() : this.waypointColor.getValue();
                  Vec3 base = new Vec3(entry.x(), entry.y(), entry.z());
                  Vec3 top = base.add(0.0, 2.5, 0.0);
                  Gizmos.line(base, top, focused ? -1 : color, focused ? 2.5F : 1.5F);
                  Gizmos.cuboid(
                     new AABB(base.x - 0.2, base.y - 0.05, base.z - 0.2, base.x + 0.2, base.y + 0.35, base.z + 0.2),
                     GizmoStyle.strokeAndFill(color, 1.5F, withAlpha(color, 90))
                  );
                  Gizmos.billboardText(
                        entry.name() + "  " + Math.round(distance) + "m",
                        top.add(0.0, 0.35, 0.0),
                        Style.forColorAndCentered(focused ? -1 : color).withScale(focused ? 0.5F : 0.42F)
                     )
                     .setAlwaysOnTop();
               }
            }
         }
      }
   }

   private static int withAlpha(int argb, int alpha) {
      return (alpha & 0xFF) << 24 | argb & 16777215;
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      Waypoints.Entry target = this.target();
      if (target != null && ctx.player() != null) {
         double distance = Math.sqrt(ctx.player().distanceToSqr(target.x(), target.y(), target.z()));
         String label = target.name() + " " + Math.round(distance) + "m";
         this.pxStat(ctx, target.deathpoint() ? "target" : "compass", label, target.deathpoint() ? "death" : "waypoint", target.deathpoint() ? PX_PINK : PX_TEXT);
      } else {
         this.width = 90.0F;
         this.height = 20.0F;
      }
   }

   public static record Entry(int id, String name, String world, double x, double y, double z, boolean deathpoint, long createdAt) {
   }
}
