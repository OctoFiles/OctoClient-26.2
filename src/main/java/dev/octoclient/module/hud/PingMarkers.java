package dev.octoclient.module.hud;

import com.mojang.authlib.GameProfile;
import dev.octoclient.module.ModuleManager;
import dev.octoclient.module.setting.BooleanSetting;
import dev.octoclient.module.setting.ColorSetting;
import dev.octoclient.module.setting.NumberSetting;
import dev.octoclient.network.Ping;
import dev.octoclient.network.PingStore;
import dev.octoclient.util.Draw;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;

public class PingMarkers extends HudModule {
   private final NumberSetting maxDistance = new NumberSetting("Max Distance", "Hide pings farther away than this", 96.0, 8.0, 256.0, 4.0);
   private final NumberSetting markerSize = new NumberSetting("Marker Size", "Radius of a ping marker in GUI pixels", 7.0, 3.0, 20.0, 1.0);
   private final BooleanSetting showLabels = new BooleanSetting("Labels", "Show what was pinged under the marker", true);
   private final BooleanSetting showDistance = new BooleanSetting("Distance", "Append the distance to the label", false);
   private final BooleanSetting infiniteRange = new BooleanSetting("Infinite Range", "Ping and show across the whole loaded world", false);
   private final BooleanSetting sounds = new BooleanSetting("Sounds", "Play a sound when you or someone else pings", true);
   private final NumberSetting soundVolume = new NumberSetting("Sound Volume", "Volume of the ping sound", 0.7, 0.0, 2.0, 0.05);
   private final ColorSetting playerColor = new ColorSetting("Player Color", "Marker color for players", -9053953);
   private final ColorSetting itemColor = new ColorSetting("Item Color", "Marker color for items and item frames", -11930);
   private final ColorSetting blockColor = new ColorSetting("Block Color", "Marker color for blocks", -1);
   private final ColorSetting entityColor = new ColorSetting("Entity Color", "Marker color for other entities", -28765);
   private static final Map<String, ItemStack> ICONS = new HashMap<>();
   private static final int MAX_ICONS = 96;

   public PingMarkers() {
      super("Pings", "Middle-click pings shared with other users", 'P');
      this.addSetting(this.maxDistance);
      this.addSetting(this.markerSize);
      this.addSetting(this.showLabels);
      this.addSetting(this.showDistance);
      this.addSetting(this.infiniteRange);
      this.addSetting(this.sounds);
      this.addSetting(this.soundVolume);
      this.addSetting(this.playerColor);
      this.addSetting(this.itemColor);
      this.addSetting(this.blockColor);
      this.addSetting(this.entityColor);
      this.x = 4.0F;
      this.y = 330.0F;
      this.width = 0.0F;
      this.height = 0.0F;
      this.setEnabled(true);
   }

   public static boolean infiniteRange() {
      PingMarkers markers = ModuleManager.get().byName("Pings", PingMarkers.class).filter(module -> module.isEnabled()).orElse(null);
      return markers != null && markers.infiniteRange.isEnabled();
   }

   public static void playPlaced(Vec3 position) {
      play(position, 1.5F);
   }

   public static void playReceived(double x, double y, double z) {
      play(new Vec3(x, y, z), 1.0F);
   }

   private static void play(Vec3 position, float pitch) {
      Minecraft client = Minecraft.getInstance();
      PingMarkers markers = ModuleManager.get().byName("Pings", PingMarkers.class).filter(module -> module.isEnabled()).orElse(null);
      if (markers != null && markers.sounds.isEnabled() && client.level != null) {
         float volume = markers.soundVolume.getFloat();
         if (!(volume <= 0.01F)) {
            client.level.playLocalSound(position.x, position.y, position.z, SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, volume, pitch, false);
         }
      }
   }

   @Override
   public void render(HudDrawContext ctx, float tickDelta) {
      this.width = 0.0F;
      this.height = 0.0F;
      if (ctx.mc.level != null && ctx.player() != null) {
         List<Ping> pings = PingStore.snapshot(ctx.mc.level.dimension().identifier().toString());
         if (!pings.isEmpty()) {
            Camera camera = ctx.mc.gameRenderer.mainCamera();
            Vec3 eye = camera.position();
            double yaw = Math.toRadians((double)camera.yaw());
            double pitch = Math.toRadians((double)camera.xRot());
            double cosYaw = Math.cos(yaw);
            double sinYaw = Math.sin(yaw);
            double cosPitch = Math.cos(pitch);
            double sinPitch = Math.sin(pitch);
            double fx = -sinYaw * cosPitch;
            double fy = -sinPitch;
            double fz = cosYaw * cosPitch;
            double rx = -cosYaw;
            double rz = -sinYaw;
            double ux = -rz * fy;
            double uy = rz * fx - rx * fz;
            double uz = rx * fy;
            double tanV = Math.tan(Math.toRadians((double)camera.getFov()) * 0.5);
            double tanH = tanV * ((double)ctx.screenWidth / (double)Math.max(1, ctx.screenHeight));
            long now = System.currentTimeMillis();
            double max = this.infiniteRange.isEnabled() ? Double.MAX_VALUE : (double)this.maxDistance.getFloat();
            float size = this.markerSize.getFloat();

            for (Ping ping : pings) {
               double dx = ping.x() - eye.x;
               double dy = ping.y() - eye.y;
               double dz = ping.z() - eye.z;
               double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
               if (!(distance > max)) {
                  double depth = dx * fx + dy * fy + dz * fz;
                  if (!(depth <= 0.05)) {
                     double ndcX = (dx * rx + dz * rz) / (depth * tanH);
                     double ndcY = (dx * ux + dy * uy + dz * uz) / (depth * tanV);
                     if (!(ndcX < -1.1) && !(ndcX > 1.1) && !(ndcY < -1.1) && !(ndcY > 1.1)) {
                        float screenX = (float)((ndcX * 0.5 + 0.5) * (double)ctx.screenWidth);
                        float screenY = (float)((0.5 - ndcY * 0.5) * (double)ctx.screenHeight);
                        float fade = Math.min(1.0F, Math.max(0.0F, (float)(8000L - (now - ping.createdAt())) / 1500.0F));
                        int color = withAlpha(this.colorFor(ping.kind()), fade);
                        Draw.circle(ctx.gfx, screenX, screenY, size, color);
                        this.drawIcon(ctx, ping, screenX, screenY, size, fade);
                        if (this.showLabels.isEnabled()) {
                           String label = ping.label() != null && !ping.label().isEmpty() ? ping.label() : ping.kind();
                           if (label.length() > 26) {
                              label = label.substring(0, 26) + "…";
                           }

                           if (this.showDistance.isEnabled()) {
                              label = label + " " + Math.round(distance) + "m";
                           }

                           int textWidth = ctx.textWidth(label);
                           float labelX = screenX - (float)textWidth / 2.0F;
                           float labelY = screenY + size + 3.0F;
                           Draw.shapeF(
                              ctx.gfx, labelX - 5.0F, labelY - 2.0F, (float)textWidth + 10.0F, 13.0F, 6.5F, withAlpha(PX_PANEL_TINT, fade * 0.85F)
                           );
                           pxText(ctx, label, labelX, labelY, withAlpha(PX_TEXT, fade));
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void drawIcon(HudDrawContext ctx, Ping ping, float screenX, float screenY, float radius, float fade) {
      ItemStack stack = iconStack(ping);
      if (!stack.isEmpty()) {
         float iconSize = radius * 2.5F;
         Matrix3x2fStack pose = ctx.gfx.pose();
         pose.pushMatrix();
         pose.translate(screenX - iconSize / 2.0F, screenY - iconSize / 2.0F);
         pose.scale(iconSize / 16.0F, iconSize / 16.0F);
         if (fade < 0.3F) {
            pose.popMatrix();
         } else {
            ctx.gfx.item(stack, 0, 0);
            pose.popMatrix();
         }
      }
   }

   private static ItemStack iconStack(Ping ping) {
      String key;
      if ("player".equals(ping.kind())) {
         key = "head:" + ping.uuid() + "|" + ping.name();
      } else {
         key = ping.icon();
         if (key == null || key.isEmpty()) {
            return ItemStack.EMPTY;
         }
      }

      ItemStack cached = ICONS.get(key);
      if (cached != null) {
         return cached;
      } else {
         ItemStack stack = buildIcon(ping, key);
         if (ICONS.size() >= 96) {
            ICONS.clear();
         }

         ICONS.put(key, stack);
         return stack;
      }
   }

   private static ItemStack buildIcon(Ping ping, String key) {
      try {
         if ("player".equals(ping.kind())) {
            GameProfile profile = new GameProfile(UUID.fromString(ping.uuid()), ping.name());
            ItemStack stack = new ItemStack(Items.PLAYER_HEAD);
            stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(profile));
            return stack;
         } else {
            Identifier id = Identifier.tryParse(key);
            if (id == null) {
               return ItemStack.EMPTY;
            } else {
               Item item = BuiltInRegistries.ITEM.getValue(id);
               if (item == Items.AIR) {
                  Block block = BuiltInRegistries.BLOCK.getValue(id);
                  if (block != Blocks.AIR) {
                     item = block.asItem();
                  }
               }

               return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
            }
         }
      } catch (RuntimeException var5) {
         return ItemStack.EMPTY;
      }
   }

   private int colorFor(String kind) {
      String var2 = kind == null ? "" : kind;

      return switch (var2) {
         case "player" -> this.playerColor.getValue();
         case "item" -> this.itemColor.getValue();
         case "entity" -> this.entityColor.getValue();
         default -> this.blockColor.getValue();
      };
   }

   private static int withAlpha(int argb, float alpha) {
      int value = Math.round((float)(argb >>> 24 & 0xFF) * Math.max(0.0F, Math.min(1.0F, alpha)));
      return value << 24 | argb & 16777215;
   }
}
